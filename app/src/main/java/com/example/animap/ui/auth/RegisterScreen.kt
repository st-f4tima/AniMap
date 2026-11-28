package com.example.animap.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.components.OnboardingStepBar
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandOrange
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.ErrorRed
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkMuted
import com.example.animap.ui.theme.OutlineSoft

@Composable
fun RegisterScreen(
    onSignedIn: () -> Unit,
    onLogInTab: () -> Unit = {},
    vm: AuthViewModel = viewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(s.signedIn) {
        if (s.signedIn) {
            onSignedIn()
            vm.consumeSignedIn()
        }
    }

    RegisterContent(
        role = s.role,
        displayName = s.displayName,
        email = s.email,
        emailError = s.emailError,
        password = s.password,
        passwordError = s.passwordError,
        showPassword = s.showPassword,
        errorMessage = s.errorMessage,
        loading = s.loading,
        onRole = vm::onRole,
        onDisplayName = vm::onDisplayName,
        onEmail = vm::onEmail,
        onPassword = vm::onPassword,
        onTogglePassword = vm::togglePassword,
        onCreateAccount = vm::createAccount,
        onContinueAsGuest = vm::continueAsGuest,
        onLogInTab = {
            vm.resetForm()
            onLogInTab()
        },
    )
}

@Composable
fun RegisterContent(
    role: Role,
    displayName: String,
    email: String,
    emailError: Boolean,
    password: String,
    passwordError: Boolean,
    showPassword: Boolean,
    errorMessage: String?,
    loading: Boolean,
    onRole: (Role) -> Unit,
    onDisplayName: (String) -> Unit,
    onEmail: (String) -> Unit,
    onPassword: (String) -> Unit,
    onTogglePassword: () -> Unit,
    onCreateAccount: () -> Unit,
    onContinueAsGuest: () -> Unit,
    onLogInTab: () -> Unit = {},
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        OnboardingStepBar(activeStep = 0)
        Spacer(Modifier.height(16.dp))

        AuthTabs(selectedSignUp = true, onLogIn = onLogInTab)
        Spacer(Modifier.height(24.dp))

        Text(
            text = "Join your neighborhood rescue network",
            style = MaterialTheme.typography.headlineMedium,
            color = InkBrown,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Pick how you'll mostly use AniMap. You can switch anytime.",
            style = MaterialTheme.typography.bodyMedium,
            color = InkMuted,
        )
        Spacer(Modifier.height(20.dp))

        Row(
            modifier = Modifier.height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RoleCard(
                icon = Icons.Outlined.PhotoCamera,
                title = "Reporter",
                subtitle = "Spot animals, find lost pets",
                selected = role == Role.REPORTER,
                onClick = { onRole(Role.REPORTER) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            RoleCard(
                icon = Icons.Outlined.FavoriteBorder,
                title = "Volunteer",
                subtitle = "Respond and help rescue",
                selected = role == Role.VOLUNTEER,
                onClick = { onRole(Role.VOLUNTEER) },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }

        Spacer(Modifier.height(24.dp))
        FieldLabel("Your name")
        AniMapTextField(
            value = displayName,
            onValueChange = onDisplayName,
            placeholder = "Enter your name",
            leading = Icons.Outlined.Person,
            keyboardType = KeyboardType.Text,
            capitalization = KeyboardCapitalization.Words,
        )

        Spacer(Modifier.height(16.dp))
        FieldLabel("Email")
        AniMapTextField(
            value = email,
            onValueChange = onEmail,
            placeholder = "Enter your email",
            leading = Icons.Outlined.Email,
            isError = emailError,
            errorText = if (emailError) "Enter a valid email" else null,
            keyboardType = KeyboardType.Email,
        )

        Spacer(Modifier.height(16.dp))
        FieldLabel("Password")
        AniMapTextField(
            value = password,
            onValueChange = onPassword,
            placeholder = "Enter your password",
            leading = Icons.Outlined.Lock,
            isError = passwordError,
            keyboardType = KeyboardType.Password,
            visualTransformation = if (showPassword) VisualTransformation.None
            else PasswordVisualTransformation(),
            trailing = {
                Icon(
                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = "Toggle password visibility",
                    tint = InkBrown,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onTogglePassword)
                        .padding(4.dp),
                )
            },
        )
        if (passwordError) {
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = ErrorRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Use at least 8 characters",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = ErrorRed
                )
            }
        }

        errorMessage?.let {
            Spacer(Modifier.height(12.dp))
            Text(
                text = it,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = ErrorRed
            )
        }

        Spacer(Modifier.height(24.dp))
        AniMapButton(
            text = "Create account",
            onClick = onCreateAccount,
            containerColor = BrandTeal,
            enabled = !loading,
            loading = loading,
            height = 54.dp,
            modifier = Modifier.fillMaxWidth()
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
                color = InkMuted
            )
            HorizontalDivider(Modifier.weight(1f), color = OutlineSoft.copy(alpha = 0.6f))
        }

        AniMapButton(
            text = "Continue as guest (report only)",
            onClick = onContinueAsGuest,
            containerColor = BrandOrange,
            enabled = !loading,
            height = 54.dp,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(32.dp))
        Text(
            text = "By continuing you agree to the Terms and Privacy Policy.\nGuests can report in a hurry and add an account later.",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            color = InkMuted,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RegisterScreenPreview() {
    AniMapTheme {
        RegisterContent(
            role = Role.REPORTER,
            displayName = "Maya Santos",
            email = "maya@example.com",
            emailError = false,
            password = "",
            passwordError = false,
            showPassword = false,
            errorMessage = null,
            loading = false,
            onRole = {},
            onDisplayName = {},
            onEmail = {},
            onPassword = {},
            onTogglePassword = {},
            onCreateAccount = {},
            onContinueAsGuest = {},
        )
    }
}