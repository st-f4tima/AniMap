package com.example.animap.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class Role(val value: String) { REPORTER("reporter"), VOLUNTEER("volunteer") }

data class AuthUiState(
    val email: String = "",
    val password: String = "",
    val role: Role = Role.REPORTER,
    val showPassword: Boolean = false,
    val submitted: Boolean = false,
    val loading: Boolean = false,
    val errorMessage: String? = null,
    val signedIn: Boolean = false,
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

    fun onEmail(v: String) = _state.update { it.copy(email = v.trim(), errorMessage = null) }
    fun onPassword(v: String) = _state.update { it.copy(password = v, errorMessage = null) }
    fun onRole(r: Role) = _state.update { it.copy(role = r) }
    fun togglePassword() = _state.update { it.copy(showPassword = !it.showPassword) }

    fun createAccount() {
        _state.update { it.copy(submitted = true) }
        val s = _state.value
        if (s.emailError || s.passwordError) return

        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorMessage = null) }
            try {
                val result = auth.createUserWithEmailAndPassword(s.email, s.password).await()
                val uid = result.user!!.uid
                db.collection("users").document(uid).set(
                    mapOf(
                        "email" to s.email,
                        "role" to s.role.value,
                        "isGuest" to false,
                        "createdAt" to com.google.firebase.Timestamp.now(),
                    )
                ).await()
                _state.update { it.copy(loading = false, signedIn = true) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, errorMessage = friendly(e)) }
            }
        }
    }

    fun continueAsGuest() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorMessage = null) }
            try {
                val result = auth.signInAnonymously().await()
                db.collection("users").document(result.user!!.uid).set(
                    mapOf(
                        "role" to Role.REPORTER.value,
                        "isGuest" to true,
                        "createdAt" to com.google.firebase.Timestamp.now(),
                    )
                ).await()
                _state.update { it.copy(loading = false, signedIn = true) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, errorMessage = friendly(e)) }
            }
        }
    }

    private fun friendly(e: Exception): String =
        when ((e as? FirebaseAuthException)?.errorCode) {
            "ERROR_EMAIL_ALREADY_IN_USE" -> "That email already has an account. Try logging in."
            "ERROR_INVALID_EMAIL" -> "That email doesn't look right."
            "ERROR_WEAK_PASSWORD" -> "Password is too weak."
            "ERROR_OPERATION_NOT_ALLOWED" -> "This sign-in method isn't enabled in Firebase."
            else -> e.localizedMessage ?: "Something went wrong. Please try again."
        }
}