package com.example.animap.ui.auth

import android.util.Patterns
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.components.OnboardingStepBar
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.OutlineSoft

@Composable
fun LoginScreen(
    isLoading: Boolean = false,
    errorMessage: String? = null,
    infoMessage: String? = null,
    onLogin: (email: String, password: String) -> Unit,
    onContinueAsGuest: () -> Unit,
    onSwitchToSignUp: () -> Unit,
    onForgotPassword: (email: String) -> Unit = {},
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var submitted by rememberSaveable { mutableStateOf(false) }

    val emailError = when {
        !submitted -> null
        email.isBlank() -> "Email is required"
        !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() -> "Enter a valid email"
        else -> null
    }
    val passwordError = if (submitted && password.isBlank()) "Password is required" else null

    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val errorColor = MaterialTheme.colorScheme.error

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        OnboardingStepBar(activeStep = 0)
        Spacer(Modifier.height(16.dp))

        AuthTabs(
            selectedSignUp = false,
            onSignUp = onSwitchToSignUp,
            onLogIn = {}
        )
        Spacer(Modifier.height(24.dp))

        Text(
            text = "Welcome back to\nyour rescue network",
            style = MaterialTheme.typography.headlineMedium,
            color = InkBrown,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Log in to keep spotting, reporting, and helping animals nearby.",
            style = MaterialTheme.typography.bodyMedium,
            color = mutedColor,
        )

        Spacer(Modifier.height(24.dp))

        FieldLabel("Email")
        AniMapTextField(
            value = email,
            onValueChange = { email = it },
            placeholder = "Enter your email",
            leading = Icons.Outlined.Email,
            keyboardType = KeyboardType.Email,
            errorText = emailError,
        )

        Spacer(Modifier.height(16.dp))

        FieldLabel("Password")
        AniMapTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = "Enter your password",
            leading = Icons.Outlined.Lock,
            keyboardType = KeyboardType.Password,
            visualTransformation = if (passwordVisible) VisualTransformation.None
            else PasswordVisualTransformation(),
            errorText = passwordError,
            trailing = {
                Icon(
                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff
                    else Icons.Outlined.Visibility,
                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                    tint = InkBrown,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { passwordVisible = !passwordVisible }
                        .padding(4.dp),
                )
            },
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Forgot password?",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = BrandOrange,
            modifier = Modifier
                .align(Alignment.End)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onForgotPassword(email.trim()) }
                .padding(horizontal = 4.dp, vertical = 4.dp),
        )

        if (errorMessage != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = errorColor,
            )
        }

        if (infoMessage != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = infoMessage,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = InkBrown,
            )
        }

        Spacer(Modifier.height(20.dp))

        AniMapButton(
            text = "Log In",
            containerColor = BrandTeal,
            enabled = !isLoading,
            loading = isLoading,
            height = 54.dp,
            onClick = {
                submitted = true
                if (email.isNotBlank() &&
                    Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() &&
                    password.isNotBlank()
                ) {
                    onLogin(email.trim(), password)
                }
            },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HorizontalDivider(Modifier.weight(1f), color = OutlineSoft.copy(alpha = 0.6f))
            Text(
                text = "or",
                modifier = Modifier.padding(horizontal = 12.dp),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = mutedColor,
            )
            HorizontalDivider(Modifier.weight(1f), color = OutlineSoft.copy(alpha = 0.6f))
        }

        AniMapButton(
            text = "Continue as Guest (Report Only)",
            containerColor = BrandOrange,
            enabled = !isLoading,
            height = 54.dp,
            onClick = onContinueAsGuest,
        )

        Spacer(Modifier.height(32.dp))

        Text(
            text = "By continuing you agree to the Terms and Privacy Policy.\n" +
                    "Guests can report in a hurry and add an account later.",
            style = MaterialTheme.typography.bodySmall,
            color = mutedColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 860)
@Composable
private fun LoginScreenPreview() {
    AniMapTheme {
        LoginScreen(
            onLogin = { _, _ -> },
            onContinueAsGuest = {},
            onSwitchToSignUp = {},
        )
    }
}