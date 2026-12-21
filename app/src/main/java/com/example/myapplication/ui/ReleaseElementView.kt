package com.example.myapplication.ui

import android.graphics.Color
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.constraintlayout.compose.ConstraintLayout
import androidx.constraintlayout.compose.Dimension
import com.example.myapplication.R
import com.example.myapplication.data.network.responses.ReleasesElementResponse
import com.example.myapplication.data.parse.dreamcast.DreamCastReleaseElement
import com.example.myapplication.ui.theme.PlayerColor


@Composable
fun ReleaseElementView(
    item: ReleasesElementResponse,
    onItemClick: (String) -> Unit,
    showEpisodeCount: Boolean = false,
    descriptionMaxLines: Int = 4
) {
    ConstraintLayout(
        Modifier
            .fillMaxWidth()
            .clickable { onItemClick(item.id) }) {
        val (image, title, description, episodes) = createRefs()
        ShimmerImage(
            "https://aniliberty.top/" + item.poster.preview,
            Modifier.constrainAs(image) {
                width = Dimension.value(100.dp)
                top.linkTo(parent.top)
                start.linkTo(parent.start)
            }, ContentScale.FillWidth, 8
        )
        Text(
            text = item.name.main,
            modifier = Modifier
                .constrainAs(title) {
                    top.linkTo(parent.top)
                    start.linkTo(image.end)
                    end.linkTo(parent.end)
                    width = Dimension.fillToConstraints
                }
                .padding(PaddingValues(16.dp, 0.dp, 16.dp, 0.dp)),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge
        )
        val hasDescription = item.description != null && item.description != "null"
        if (hasDescription) {
            Text(
                text = item.description.orEmpty(),
                modifier = Modifier
                    .constrainAs(description) {
                        top.linkTo(title.bottom)
                        start.linkTo(image.end)
                        end.linkTo(parent.end)
                        width = Dimension.fillToConstraints
                    }
                    .padding(PaddingValues(16.dp, 16.dp, 16.dp, 0.dp)),
                style = MaterialTheme.typography.bodySmall,
                maxLines = descriptionMaxLines
                )
        }
        if (showEpisodeCount) {
            item.latestEpisode?.let { latestEpisode ->
                Text(
                    text = LocalContext.current.getString(
                        R.string.episodes,
                        latestEpisode.ordinal.toString(),
                        item.episodesTotal?.toString() ?: "?"
                    ),
                    modifier = Modifier
                        .constrainAs(episodes) {
                            top.linkTo(if (hasDescription) description.bottom else title.bottom)
                            start.linkTo(image.end)
                            end.linkTo(parent.end)
                            width = Dimension.fillToConstraints
                        }
                        .padding(PaddingValues(16.dp, 16.dp, 16.dp, 0.dp)),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun ReleaseElementViewDreamCast(
    item: DreamCastReleaseElement,
    compactDetails: Boolean = false,
    onItemClick: (String) -> Unit
) {
    ConstraintLayout(
        Modifier
            .fillMaxWidth()
            .clickable { onItemClick(item.id) }) {
        val (image, title, genres, episodes) = createRefs()
        ShimmerImage(
            "https://" + item.image,
            Modifier.constrainAs(image) {
                width = Dimension.value(120.dp)
                top.linkTo(parent.top)
                start.linkTo(parent.start)
            }, ContentScale.FillWidth, 8
        )
        Text(
            text = item.russian,
            modifier = Modifier
                .constrainAs(title) {
                    top.linkTo(parent.top)
                    start.linkTo(image.end)
                    end.linkTo(parent.end)
                    width = Dimension.fillToConstraints
                }
                .padding(PaddingValues(16.dp, 0.dp, 16.dp, 0.dp)),
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 3
        )
        Text(
            text = item.genres + "",
            modifier = Modifier
                .constrainAs(genres) {
                    top.linkTo(title.bottom)
                    start.linkTo(image.end)
                    end.linkTo(parent.end)
                    width = Dimension.fillToConstraints
                }
                .padding(PaddingValues(16.dp, 16.dp, 16.dp, 0.dp)),
            style = if (compactDetails) MaterialTheme.typography.bodySmall else LocalTextStyle.current,
            maxLines = 4
        )
        Text(
            text = LocalContext.current.getString(
                R.string.episodes,
                item.series,
                item.currentSeries),
            modifier = Modifier
                .constrainAs(episodes) {
                    top.linkTo(genres.bottom)
                    start.linkTo(image.end)
                    end.linkTo(parent.end)
                    width = Dimension.fillToConstraints
                }
                .padding(PaddingValues(16.dp, 16.dp, 16.dp, 0.dp)),
            style = if (compactDetails) MaterialTheme.typography.bodySmall else LocalTextStyle.current,
            maxLines = 4
        )
    }
}
