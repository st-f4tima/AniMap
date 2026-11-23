package com.example.animap.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class Role(val value: String) {
    REPORTER("reporter"), VOLUNTEER("volunteer");

    companion object {
        fun from(value: String?) = entries.firstOrNull { it.value == value } ?: REPORTER
    }
}

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val role: Role = Role.REPORTER,
    val showPassword: Boolean = false,
    val submitted: Boolean = false,
    val loading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,   // e.g. "Reset link sent"
    val signedIn: Boolean = false,
) {
    // Sign-up rules (min length applies to NEW passwords only)
    val passwordError: Boolean
        get() = (password.isNotEmpty() || submitted) && password.length < MIN_PASSWORD
    val emailError: Boolean
        get() = submitted && !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()

    companion object { const val MIN_PASSWORD = 8 }
}

class AuthViewModel(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : ViewModel() {

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    fun onEmail(v: String) = _state.update { it.copy(email = v.trim(), errorMessage = null, infoMessage = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, errorMessage = null) }
    fun onRole(r: Role) = _state.update { it.copy(role = r) }
    fun togglePassword() = _state.update { it.copy(showPassword = !it.showPassword) }

    /** Call when switching between Sign up / Log in so errors and "submitted" don't leak across. */
    fun resetForm() = _state.update { AuthUiState(role = it.role) }

    /** Call right after navigating away on success, so the flag doesn't auto-navigate next time. */
    fun consumeSignedIn() = _state.update { it.copy(signedIn = false, password = "") }

    // ---------------- Sign up (also upgrades a guest) ----------------
    fun createAccount() {
        _state.update { it.copy(submitted = true) }
        val s = _state.value
        if (s.emailError || s.passwordError) return

        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorMessage = null) }
            try {
                val current = auth.currentUser
                val user = if (current != null && current.isAnonymous) {
                    // Keeps the same uid, so the guest's earlier reports stay attached.
                    val cred = EmailAuthProvider.getCredential(s.email, s.password)
                    current.linkWithCredential(cred).await().user!!
                } else {
                    auth.createUserWithEmailAndPassword(s.email, s.password).await().user!!
                }

                db.collection("users").document(user.uid).set(
                    mapOf(
                        "email" to s.email,
                        "role" to s.role.value,
                        "isGuest" to false,
                        "createdAt" to Timestamp.now(),
                    ),
                    SetOptions.merge(),
                ).await()
                _state.update { it.copy(loading = false, signedIn = true) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, errorMessage = friendly(e)) }
            }
        }
    }

    // ---------------- Log in ----------------
    fun logIn() {
        _state.update { it.copy(submitted = true) }
        val s = _state.value
        // No min-length check here: older accounts may have shorter passwords.
        if (s.emailError || s.password.isEmpty()) return

        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorMessage = null) }
            try {
                val user = auth.signInWithEmailAndPassword(s.email, s.password).await().user!!

                // Load role so the app can route Reporter vs Volunteer.
                val role = try {
                    Role.from(db.collection("users").document(user.uid).get().await().getString("role"))
                } catch (_: Exception) {
                    Role.REPORTER // don't block login if the profile read fails
                }
                _state.update { it.copy(loading = false, role = role, signedIn = true) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, errorMessage = friendly(e)) }
            }
        }
    }

    // ---------------- Forgot password ----------------
    fun sendPasswordReset() {
        val email = _state.value.email
        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _state.update { it.copy(errorMessage = "Enter your email above first.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorMessage = null, infoMessage = null) }
            try {
                auth.sendPasswordResetEmail(email).await()
                // Generic wording: don't reveal whether the email has an account.
                _state.update {
                    it.copy(loading = false, infoMessage = "If that email has an account, a reset link is on its way.")
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, errorMessage = friendly(e)) }
            }
        }
    }

    // ---------------- Guest ----------------
    fun continueAsGuest() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorMessage = null) }
            try {
                val result = auth.signInAnonymously().await()
                db.collection("users").document(result.user!!.uid).set(
                    mapOf(
                        "role" to Role.REPORTER.value,
                        "isGuest" to true,
                        "createdAt" to Timestamp.now(),
                    )
                ).await()
                _state.update { it.copy(loading = false, role = Role.REPORTER, signedIn = true) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, errorMessage = friendly(e)) }
            }
        }
    }

    private fun friendly(e: Exception): String {
        if (e is FirebaseNetworkException) return "No internet connection. Check your network and try again."
        return when ((e as? FirebaseAuthException)?.errorCode) {
            "ERROR_EMAIL_ALREADY_IN_USE" -> "That email already has an account. Try logging in."
            "ERROR_CREDENTIAL_ALREADY_IN_USE" -> "That email already has an account. Try logging in."
            "ERROR_INVALID_EMAIL" -> "That email doesn't look right."
            "ERROR_WEAK_PASSWORD" -> "Password is too weak."
            "ERROR_INVALID_CREDENTIAL",
            "ERROR_WRONG_PASSWORD",
            "ERROR_USER_NOT_FOUND" -> "Incorrect email or password."
            "ERROR_USER_DISABLED" -> "This account has been disabled."
            "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a bit and try again."
            "ERROR_OPERATION_NOT_ALLOWED" -> "This sign-in method isn't enabled in Firebase."
            else -> e.localizedMessage ?: "Something went wrong. Please try again."
        }
    }
}