package ru.dejaview.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource

@Composable
internal fun OnboardingArtwork() {
    Image(
        painter = painterResource(R.drawable.onboarding_film_art),
        contentDescription = null,
        modifier = Modifier.fillMaxWidth().aspectRatio(372f / 328f),
    )
}
