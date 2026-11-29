package com.example.animap.ui.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.animap.ui.components.AniMapIconButton
import com.example.animap.ui.theme.AniMapTheme
import com.example.animap.ui.theme.Cream
import com.example.animap.ui.theme.InkBrown
import com.example.animap.ui.theme.InkBrownSoft
import com.example.animap.ui.theme.OutlineSoft
import com.example.animap.ui.theme.SurfaceWhite

@Composable
internal fun ProfileTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AniMapIconButton(
            icon = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = "Back",
            shape = RoundedCornerShape(14.dp),
            onClick = onBack,
        )

        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = InkBrown,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = InkBrownSoft,
            )
        }
    }
}

@Composable
internal fun ProfileSectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, OutlineSoft),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = InkBrown,
            )
            content()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileTopBarPreview() {
    AniMapTheme {
        Column(modifier = Modifier.background(Cream)) {
            ProfileTopBar(
                title = "Edit profile",
                subtitle = "Your public name & account info",
                onBack = {},
            )
        }
    }
}