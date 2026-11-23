package com.example.animap.ui.auth

import android.util.Patterns
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------- Palette ----------
private val Cream = Color(0xFFFBF4EB)
private val TabTrack = Color(0xFFF3E6D6)
private val Sand = Color(0xFFE6D8C2)
private val InkDark = Color(0xFF2B1A10)
private val InkMuted = Color(0xFF7A6455)
private val Placeholder = Color(0xFFA89C90)
private val Teal = Color(0xFF66B9B1)
private val TealShadow = Color(0xFF4A9690)
private val Orange = Color(0xFFE58E3F)
private val OrangeShadow = Color(0xFFC9721F)
private val ErrorRed = Color(0xFFC0392B)

// ---------- Screen ----------
@Composable
fun LoginScreen(
    isLoading: Boolean = false,
    errorMessage: String? = null,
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        StepIndicator(currentStep = 0, totalSteps = 3)

        Spacer(Modifier.height(20.dp))

        AuthTabs(selectedIndex = 1, onSignUpClick = onSwitchToSignUp, onLogInClick = {})

        Spacer(Modifier.height(28.dp))

        Text(
            text = "Welcome back to\nyour rescue network",
            color = InkDark,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.ExtraBold,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Log in to keep spotting, reporting, and helping animals nearby.",
            color = InkMuted,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        )

        Spacer(Modifier.height(32.dp))

        FieldLabel("Email")
        AuthTextField(
            value = email,
            onValueChange = { email = it },
            placeholder = "Enter your email",
            leadingIcon = Icons.Outlined.Email,
            keyboardType = KeyboardType.Email,
            errorText = emailError,
        )

        Spacer(Modifier.height(20.dp))

        FieldLabel("Password")
        AuthTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = "Enter your password",
            leadingIcon = Icons.Outlined.Lock,
            keyboardType = KeyboardType.Password,
            visualTransformation = if (passwordVisible) VisualTransformation.None
            else PasswordVisualTransformation(),
            errorText = passwordError,
            trailing = {
                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff
                        else Icons.Outlined.Visibility,
                        contentDescription = if (passwordVisible) "Hide password" else "Show password",
                        tint = InkDark,
                    )
                }
            },
        )

        Spacer(Modifier.height(10.dp))

        Text(
            text = "Forgot password?",
            color = TealShadow,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier
                .align(Alignment.End)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onForgotPassword(email.trim()) }
                .padding(horizontal = 4.dp, vertical = 4.dp),
        )

        if (errorMessage != null) {
            Spacer(Modifier.height(8.dp))
            Text(text = errorMessage, color = ErrorRed, fontSize = 14.sp)
        }

        Spacer(Modifier.height(20.dp))

        ChunkyButton(
            text = "Log in",
            color = Teal,
            shadowColor = TealShadow,
            isLoading = isLoading,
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

        Spacer(Modifier.height(20.dp))
        OrDivider()
        Spacer(Modifier.height(20.dp))

        ChunkyButton(
            text = "Continue as guest (report only)",
            color = Orange,
            shadowColor = OrangeShadow,
            enabled = !isLoading,
            onClick = onContinueAsGuest,
        )

        Spacer(Modifier.height(28.dp))

        Text(
            text = "By continuing you agree to the Terms and Privacy Policy.\n" +
                    "Guests can report in a hurry and add an account later.",
            color = InkMuted,
            fontSize = 13.sp,
            lineHeight = 19.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

// ---------- Components ----------
@Composable
private fun StepIndicator(currentStep: Int, totalSteps: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        repeat(totalSteps) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (index <= currentStep) Teal else Sand),
            )
        }
    }
}

@Composable
private fun AuthTabs(
    selectedIndex: Int,
    onSignUpClick: () -> Unit,
    onLogInClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(TabTrack)
            .padding(4.dp),
    ) {
        TabItem("Sign up", selected = selectedIndex == 0, onClick = onSignUpClick, modifier = Modifier.weight(1f))
        TabItem("Log in", selected = selectedIndex == 1, onClick = onLogInClick, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun TabItem(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = InkDark,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        color = InkMuted,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun AuthTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    errorText: String? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp),
        singleLine = true,
        isError = errorText != null,
        shape = RoundedCornerShape(24.dp),
        placeholder = { Text(placeholder, color = Placeholder, fontSize = 17.sp) },
        leadingIcon = { Icon(leadingIcon, contentDescription = null, tint = InkMuted) },
        trailingIcon = trailing,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = Color.White,
            unfocusedContainerColor = Color.White,
            errorContainerColor = Color.White,
            focusedBorderColor = Teal,
            unfocusedBorderColor = Sand,
            errorBorderColor = ErrorRed,
            focusedTextColor = InkDark,
            unfocusedTextColor = InkDark,
            cursorColor = TealShadow,
        ),
    )
    if (errorText != null) {
        Text(
            text = errorText,
            color = ErrorRed,
            fontSize = 13.sp,
            modifier = Modifier.padding(start = 16.dp, top = 4.dp),
        )
    }
}

@Composable
private fun ChunkyButton(
    text: String,
    color: Color,
    shadowColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val shape = RoundedCornerShape(50)
    // Outer box shows the darker "base" for the 3D press look; inner box sits 4dp higher.
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(shape)
            .background(shadowColor)
            .clickable(enabled = enabled && !isLoading, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .clip(shape)
                .background(color),
            contentAlignment = Alignment.Center,
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = InkDark,
                    strokeWidth = 3.dp,
                )
            } else {
                Text(
                    text = text,
                    color = InkDark,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun OrDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f).height(1.dp).background(Sand))
        Text(
            text = "or",
            color = InkMuted,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Box(Modifier.weight(1f).height(1.dp).background(Sand))
    }
}

@Preview(showBackground = true, widthDp = 360, heightDp = 860)
@Composable
private fun LoginScreenPreview() {
    LoginScreen(
        onLogin = { _, _ -> },
        onContinueAsGuest = {},
        onSwitchToSignUp = {},
    )
}