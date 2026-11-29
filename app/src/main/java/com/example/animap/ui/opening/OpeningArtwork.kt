package com.example.animap.ui.opening

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.animap.R

@Composable
fun OpeningArtwork(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.opening_pets),
        contentDescription = "Illustrated dog and cat on neighborhood map",
        contentScale = ContentScale.Crop,
        alignment = Alignment.BottomCenter,
        modifier = modifier
            .fillMaxWidth()
            .fillMaxHeight(0.62f)
    )
}