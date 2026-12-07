package com.example.myapplication.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.myapplication.R
import com.example.myapplication.data.ReleaseSource

internal val ReleaseSource.nameRes: Int
    get() = when (this) {
        ReleaseSource.Aniliberty -> R.string.aniliberty
        ReleaseSource.DreamCast -> R.string.dreamcast
    }

@Composable
internal fun ReleaseSourceLogo(
    source: ReleaseSource?,
    modifier: Modifier = Modifier,
    height: Dp = 24.dp,
    decorative: Boolean = false
) {
    val logo = when (source) {
        ReleaseSource.Aniliberty -> R.drawable.player_logo_aniliberty
        ReleaseSource.DreamCast -> R.drawable.player_logo_dream_cast
        null -> return
    }
    val width = if (source == ReleaseSource.DreamCast) height * 2 else height

    Image(
        painter = painterResource(logo),
        contentDescription = if (decorative) null else stringResource(source.nameRes),
        modifier = modifier.size(width, height)
    )
}
