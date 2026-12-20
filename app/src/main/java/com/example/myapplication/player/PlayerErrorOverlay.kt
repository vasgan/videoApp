package com.example.myapplication.player

import androidx.annotation.OptIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource.HttpDataSourceException
import androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException
import com.example.myapplication.R
import com.example.myapplication.data.ReleaseSource
import com.example.myapplication.ui.theme.PlayerColor

internal data class PlayerErrorDetails(
    val message: String,
    val host: String?,
    val httpStatus: Int?,
    val httpMessage: String?
)

@OptIn(UnstableApi::class)
internal fun Player.errorDetails(error: PlaybackException?): PlayerErrorDetails? {
    if (error == null) return null

    val causes = generateSequence<Throwable>(error) { it.cause }.take(8).toList()
    val httpError = causes.filterIsInstance<InvalidResponseCodeException>().firstOrNull()
    val requestError = httpError ?: causes.filterIsInstance<HttpDataSourceException>().firstOrNull()
    val host = requestError?.dataSpec?.uri?.host ?: currentMediaItem?.localConfiguration?.uri?.host
    val message = causes.asReversed().firstNotNullOfOrNull { it.message?.takeIf(String::isNotBlank) }
        ?: error.errorCodeName

    return PlayerErrorDetails(message, host, httpError?.responseCode, httpError?.responseMessage)
}

@Composable
internal fun PlayerErrorOverlay(details: PlayerErrorDetails, source: ReleaseSource?) {
    val provider = when (source) {
        ReleaseSource.Aniliberty -> stringResource(R.string.aniliberty)
        ReleaseSource.DreamCast -> stringResource(R.string.dreamcast)
        null -> null
    }
    val host = details.host
    val sourceName = when {
        provider != null && host != null -> stringResource(R.string.player_error_source_with_host, provider, host)
        else -> provider ?: host ?: stringResource(R.string.player_error_source_unknown)
    }
    val status = details.httpStatus
    val message = when {
        status == null -> details.message
        details.httpMessage.isNullOrBlank() -> stringResource(R.string.player_error_http, status)
        else -> stringResource(R.string.player_error_http_with_message, status, details.httpMessage)
    }

    Column(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 480.dp)
            .background(PlayerControlsBackgroundColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = message,
            color = PlayerColor,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.player_error_source, sourceName),
            color = PlayerColor,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = stringResource(R.string.player_error_suggestion),
            color = PlayerColor,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
    }
}
