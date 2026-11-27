package com.example.animap.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.Timestamp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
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
        fun from(value: String?) = entries.firstOrNull { it.value.equals(value, ignoreCase = true) } ?: REPORTER
    }
}

data class UserProfileData(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val role: Role = Role.REPORTER,
    val isGuest: Boolean = false,
)

data class AuthUiState(
    val displayName: String = "",
    val email: String = "",
    val password: String = "",
    val role: Role = Role.REPORTER,
    val showPassword: Boolean = false,
    val submitted: Boolean = false,
    val loading: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val signedIn: Boolean = false,
    val loadedProfile: UserProfileData? = null,
) {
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

    fun onDisplayName(v: String) = _state.update { it.copy(displayName = v, errorMessage = null) }
    fun onEmail(v: String) = _state.update { it.copy(email = v.trim(), errorMessage = null, infoMessage = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, errorMessage = null) }
    fun onRole(r: Role) = _state.update { it.copy(role = r) }
    fun togglePassword() = _state.update { it.copy(showPassword = !it.showPassword) }

    fun resetForm() = _state.update { AuthUiState(role = it.role, loadedProfile = it.loadedProfile) }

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
                    val cred = EmailAuthProvider.getCredential(s.email, s.password)
                    current.linkWithCredential(cred).await().user!!
                } else {
                    auth.createUserWithEmailAndPassword(s.email, s.password).await().user!!
                }

                val resolvedName = s.displayName.trim().ifBlank {
                    s.email.substringBefore("@")
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                        .ifBlank { "Community Member" }
                }

                user.updateProfile(
                    UserProfileChangeRequest.Builder()
                        .setDisplayName(resolvedName)
                        .build()
                ).await()

                val userRef = db.collection("users").document(user.uid)
                userRef.set(
                    mapOf(
                        "displayName" to resolvedName,
                        "email" to s.email,
                        "role" to s.role.value,
                        "isGuest" to false,
                        "createdAt" to Timestamp.now(),
                    ),
                    SetOptions.merge(),
                ).await()

                userRef.collection("preferences").document("settings").set(
                    mapOf(
                        "alertRadiusKm" to 2,
                        "criticalAlertsOnly" to false,
                        "updatesOnMyReports" to true,
                        "approximateLocationPublic" to true,
                    ),
                    SetOptions.merge(),
                ).await()

                val profile = loadUserProfile(user, fallbackRole = s.role, fallbackName = resolvedName)
                _state.update {
                    it.copy(
                        loading = false,
                        role = profile.role,
                        loadedProfile = profile,
                        signedIn = true,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, errorMessage = friendly(e)) }
            }
        }
    }

    // ---------------- Log in ----------------
    fun logIn() {
        _state.update { it.copy(submitted = true) }
        val s = _state.value
        if (s.emailError || s.password.isEmpty()) return

        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorMessage = null) }
            try {
                val user = auth.signInWithEmailAndPassword(s.email, s.password).await().user!!
                val profile = loadUserProfile(user)
                _state.update {
                    it.copy(
                        loading = false,
                        role = profile.role,
                        loadedProfile = profile,
                        signedIn = true,
                    )
                }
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
                val user = result.user!!
                db.collection("users").document(user.uid).set(
                    mapOf(
                        "displayName" to "Guest Reporter",
                        "email" to "",
                        "role" to Role.REPORTER.value,
                        "isGuest" to true,
                        "createdAt" to Timestamp.now(),
                    ),
                    SetOptions.merge(),
                ).await()

                val profile = loadUserProfile(user, fallbackRole = Role.REPORTER, fallbackName = "Guest Reporter")
                _state.update {
                    it.copy(
                        loading = false,
                        role = profile.role,
                        loadedProfile = profile,
                        signedIn = true,
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, errorMessage = friendly(e)) }
            }
        }
    }

    private suspend fun loadUserProfile(
        user: FirebaseUser,
        fallbackRole: Role = Role.REPORTER,
        fallbackName: String = "",
    ): UserProfileData {
        return try {
            val snap = db.collection("users").document(user.uid).get().await()
            val name = snap.getString("displayName")?.takeIf { it.isNotBlank() }
                ?: snap.getString("fullName")?.takeIf { it.isNotBlank() }
                ?: user.displayName?.takeIf { it.isNotBlank() }
                ?: fallbackName.ifBlank {
                    user.email?.substringBefore("@")
                        ?.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                        ?: "Community Member"
                }
            val email = snap.getString("email")?.takeIf { it.isNotBlank() } ?: user.email.orEmpty()
            val role = if (snap.exists()) Role.from(snap.getString("role")) else fallbackRole
            val isGuest = snap.getBoolean("isGuest") ?: user.isAnonymous

            UserProfileData(
                uid = user.uid,
                displayName = name,
                email = email,
                role = role,
                isGuest = isGuest,
            )
        } catch (_: Exception) {
            UserProfileData(
                uid = user.uid,
                displayName = user.displayName?.takeIf { it.isNotBlank() } ?: fallbackName.ifBlank { "Community Member" },
                email = user.email.orEmpty(),
                role = fallbackRole,
                isGuest = user.isAnonymous,
            )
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