package com.dealhunter.app.feature.home.presentation.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.crossfade
import timber.log.Timber

@Composable
fun SteamSaleBanner(
    imageUrl: String,
    modifier: Modifier = Modifier,
) {
    var hasError by remember(imageUrl) { mutableStateOf(false) }
    if (hasError) return

    AsyncImage(
        model =
            ImageRequest
                .Builder(LocalContext.current)
                .data(imageUrl)
                .crossfade(true)
                .build(),
        contentDescription = "Promoção ativa na Steam",
        contentScale = ContentScale.FillWidth,
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
        onState = { state ->
            if (state is AsyncImagePainter.State.Error) {
                Timber.w(state.result.throwable, "SteamSaleBanner falhou: %s", imageUrl)
                hasError = true
            }
        },
    )
}
