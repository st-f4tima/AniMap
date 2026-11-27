package com.example.animap.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

private val Cream = Color(0xFFFCF5EE)
private val Sand = Color(0xFFF3E6D6)
private val SandBorder = Color(0xFFE3D2BB)
private val Teal = Color(0xFF66BAB4)
private val TealDark = Color(0xFF4A9993)
private val TealTint = Color(0xFFC5E3E5)
private val Orange = Color(0xFFE58D3D)
private val OrangeDark = Color(0xFFC06F22)
private val Ink = Color(0xFF2B1D14)
private val Muted = Color(0xFF7A6555)
private val ErrorRed = Color(0xFFC0262D)

@Composable
fun RegisterScreen(
    onSignedIn: () -> Unit,
    onLogInTab: () -> Unit = {},
    vm: AuthViewModel = viewModel(),
) {
    val s by vm.state.collectAsStateWithLifecycle()

    LaunchedEffect(s.signedIn) { if (s.signedIn) onSignedIn() }

    Column(
        Modifier
            .fillMaxSize()
            .background(Cream)
            .statusBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
    ) {
        StepBar(activeStep = 0)
        Spacer(Modifier.height(16.dp))

        AuthTabs(selectedSignUp = true, onLogIn = onLogInTab)
        Spacer(Modifier.height(24.dp))

        Text(
            "Join your neighborhood rescue network",
            fontSize = 26.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold, color = Ink,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Pick how you'll mostly use AniMap. You can switch anytime.",
            fontSize = 15.sp, lineHeight = 21.sp, color = Muted,
        )
        Spacer(Modifier.height(20.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoleCard(
                Modifier.weight(1f), Icons.Outlined.PhotoCamera, "Reporter",
                "Spot animals, find lost pets", s.role == Role.REPORTER,
            ) { vm.onRole(Role.REPORTER) }
            RoleCard(
                Modifier.weight(1f), Icons.Outlined.FavoriteBorder, "Volunteer",
                "Respond and help rescue", s.role == Role.VOLUNTEER,
            ) { vm.onRole(Role.VOLUNTEER) }
        }

        Spacer(Modifier.height(24.dp))
        FieldLabel("Your name")
        AuthField(
            value = s.displayName,
            onValueChange = vm::onDisplayName,
            placeholder = "Enter your name",
            leading = Icons.Outlined.Person,
            isError = false,
            keyboardType = KeyboardType.Text,
            capitalization = KeyboardCapitalization.Words,
        )

        Spacer(Modifier.height(16.dp))
        FieldLabel("Email")
        AuthField(
            value = s.email, onValueChange = vm::onEmail,
            placeholder = "Enter your email",
            leading = Icons.Outlined.Email, isError = s.emailError,
            keyboardType = KeyboardType.Email,
        )

        Spacer(Modifier.height(16.dp))
        FieldLabel("Password")
        AuthField(
            value = s.password, onValueChange = vm::onPassword,
            placeholder = "Enter your password",
            leading = Icons.Outlined.Lock, isError = s.passwordError,
            keyboardType = KeyboardType.Password,
            visualTransformation = if (s.showPassword) VisualTransformation.None
            else PasswordVisualTransformation(),
            trailing = {
                Icon(
                    if (s.showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                    contentDescription = "Toggle password visibility",
                    tint = Ink,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { vm.togglePassword() }
                        .padding(4.dp),
                )
            },
        )
        if (s.passwordError) {
            Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.WarningAmber, null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Use at least 8 characters", color = ErrorRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }

        s.errorMessage?.let {
            Spacer(Modifier.height(12.dp))
            Text(it, color = ErrorRed, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }

        Spacer(Modifier.height(24.dp))
        ChunkyButton("Create account", Teal, TealDark, enabled = !s.loading, loading = s.loading) {
            vm.createAccount()
        }

        Row(
            Modifier.fillMaxWidth().padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HorizontalDivider(Modifier.weight(1f), color = SandBorder.copy(alpha = .6f))
            Text("or", Modifier.padding(horizontal = 12.dp), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Muted)
            HorizontalDivider(Modifier.weight(1f), color = SandBorder.copy(alpha = .6f))
        }

        ChunkyButton("Continue as guest (report only)", Orange, OrangeDark, enabled = !s.loading) {
            vm.continueAsGuest()
        }

        Spacer(Modifier.height(32.dp))
        Text(
            "By continuing you agree to the Terms and Privacy Policy.\nGuests can report in a hurry and add an account later.",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center, fontSize = 12.sp, lineHeight = 17.sp, color = Muted,
        )
    }
}

@Composable
private fun StepBar(activeStep: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        repeat(3) { i ->
            Box(
                Modifier.weight(1f).height(6.dp).clip(CircleShape)
                    .background(if (i <= activeStep) Teal else SandBorder)
            )
        }
    }
}

@Composable
private fun AuthTabs(selectedSignUp: Boolean, onLogIn: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Sand).padding(4.dp),
    ) {
        TabPill("Sign up", selectedSignUp, Modifier.weight(1f)) {}
        TabPill("Log in", !selectedSignUp, Modifier.weight(1f), onLogIn)
    }
}

@Composable
private fun TabPill(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) Color.White else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Ink)
    }
}

@Composable
private fun RoleCard(
    modifier: Modifier, icon: ImageVector, title: String, subtitle: String,
    selected: Boolean, onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .clip(shape)
            .background(if (selected) TealTint else Color.White)
            .border(
                BorderStroke(2.dp, if (selected) Teal else SandBorder), shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = Ink, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, fontSize = 12.sp, lineHeight = 16.sp, color = Muted, textAlign = TextAlign.Center)
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Muted, modifier = Modifier.padding(bottom = 6.dp))
}

@Composable
private fun AuthField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leading: ImageVector,
    isError: Boolean,
    keyboardType: KeyboardType,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val borderColor = when {
        isError -> ErrorRed
        focused -> Teal
        else -> SandBorder
    }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = { Text(placeholder, color = Muted.copy(alpha = 0.6f), fontSize = 17.sp) },
        leadingIcon = { Icon(leading, null, tint = Muted) },
        trailingIcon = trailing,
        visualTransformation = visualTransformation,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            capitalization = capitalization,
        ),
        shape = RoundedCornerShape(16.dp),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 17.sp, color = Ink),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = borderColor, unfocusedBorderColor = borderColor,
            errorBorderColor = ErrorRed,
            focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
            errorContainerColor = Color.White, cursorColor = Teal,
        ),
        isError = isError,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .onFocusChanged { focused = it.isFocused },
    )
}

@Composable
private fun ChunkyButton(
    text: String, color: Color, edge: Color,
    enabled: Boolean = true, loading: Boolean = false, onClick: () -> Unit,
) {
    val pill = RoundedCornerShape(50)
    Box(Modifier.fillMaxWidth().height(60.dp)) {
        Box(Modifier.fillMaxWidth().height(56.dp).align(Alignment.BottomCenter).clip(pill).background(edge))
        Box(
            Modifier
                .fillMaxWidth().height(54.dp).align(Alignment.TopCenter)
                .clip(pill)
                .background(if (enabled) color else color.copy(alpha = .6f))
                .clickable(enabled = enabled, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) CircularProgressIndicator(Modifier.size(22.dp), color = Ink, strokeWidth = 2.5.dp)
            else Text(text, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = Ink)
        }
    }
}