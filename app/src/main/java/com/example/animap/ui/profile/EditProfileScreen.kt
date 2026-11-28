package com.example.animap.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.animap.ui.components.AniMapButton
import com.example.animap.ui.components.AniMapIconCircle
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.BrandTeal
import com.example.animap.ui.theme.BrandTealDeep
import com.example.animap.ui.theme.BrandTealTint
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceWhite

@Composable
fun EditProfileScreen(
    state: ProfileUiState,
    onBack: () -> Unit = {},
    onSave: (ProfileUiState) -> Unit = {}
) {
    var fullName by remember(state.fullName) { mutableStateOf(state.fullName) }

    val initials = remember(fullName) {
        fullName
            .trim()
            .split(" ")
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercase() }
            .joinToString("")
            .ifEmpty { "AM" }
    }

    Scaffold(
        containerColor = Cream,
        topBar = {
            ProfileTopBar(
                title = "Edit profile",
                subtitle = "Your public name & account info",
                onBack = onBack,
            )
        },
        bottomBar = {
            Surface(
                color = Cream,
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp)
                ) {
                    AniMapButton(
                        text = "Save profile",
                        onClick = {
                            val trimmed = fullName.trim()
                            if (trimmed.isNotEmpty()) {
                                onSave(state.copy(fullName = trimmed))
                            }
                        },
                        containerColor = BrandTeal,
                        leadingIcon = Icons.Rounded.Check,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ProfileSectionCard(title = "Badge preview") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(BrandTeal),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkBrown
                        )
                    }
                    Text(
                        text = "Badge initials update automatically",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkBrownSoft
                    )
                }
            }

            ProfileSectionCard(title = "Personal details") {
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    singleLine = true,
                    label = { Text("Display name") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = InkBrownSoft
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandTealDeep,
                        focusedLabelColor = BrandTealDeep,
                        cursorColor = BrandTealDeep,
                        unfocusedBorderColor = OutlineSoft,
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Shown to volunteers and reporters when you submit or claim a report.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkBrownSoft
                )

                HorizontalDivider(color = OutlineSoft)

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AniMapIconCircle(
                        icon = Icons.Outlined.Email,
                        containerColor = BrandTealTint,
                        contentColor = BrandTealDeep,
                        size = 38.dp,
                        iconSize = 18.dp,
                    )
                    Column {
                        Text(
                            text = "Account email",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkBrownSoft
                        )
                        Text(
                            text = state.email.ifBlank { "Guest account" },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = InkBrown
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EditProfileScreenPreview() {
    AniMapTheme {
        EditProfileScreen(
            state = ProfileUiState(
                fullName = "Maya Santos",
                email = "maya.santos@example.com",
            )
        )
    }
}