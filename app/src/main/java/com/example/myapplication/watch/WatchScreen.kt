package com.example.myapplication.watch

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.data.ReleaseSource
import com.example.myapplication.helpers.htmlToAnnotatedString
import com.example.myapplication.ui.CenterScreenProgressIndicator
import com.example.myapplication.ui.EmptyState
import com.example.myapplication.ui.ReleaseSourceLogo
import com.example.myapplication.ui.ShimmerImage
import com.example.myapplication.ui.SimpleTopBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchScreen(
    viewModel: WatchScreenViewModel,
    onItemClick: (String, String, String?) -> Unit,
    onBackClick: () -> Unit
) {
    val watchListItems by viewModel.watchListUiState.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            SimpleTopBar(R.string.views_plans) { onBackClick() }
        }, content = { innerPaddingValues ->
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = viewModel::refresh,
                modifier = Modifier
                    .padding(innerPaddingValues)
                    .fillMaxSize()
            ) {
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    val currentWatchListItems = watchListItems
                    when {
                        currentWatchListItems == null -> {
                            item {
                                Box(
                                    modifier = Modifier.fillParentMaxSize(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CenterScreenProgressIndicator()
                                }
                            }
                        }

                        currentWatchListItems.isEmpty() -> {
                            item {
                                EmptyState(
                                    title = stringResource(R.string.empty_watch_letter),
                                    modifier = Modifier.fillParentMaxSize(),
                                    icon = painterResource(R.drawable.add_to_queue_24dp)
                                )
                            }
                        }

                        else -> {
                            items(currentWatchListItems.size) { i ->
                                val entry = currentWatchListItems[i]
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onItemClick(
                                                entry.id,
                                                entry.doubers,
                                                entry.url
                                            )
                                        }) {
                                    ShimmerImage(
                                        ReleaseSource.posterUrl(
                                            entry.doubers,
                                            entry.imageUrl
                                        ),
                                        Modifier
                                            .width(120.dp)
                                            .wrapContentHeight()
                                            .padding(start = 16.dp, top = 8.dp, bottom = 16.dp)
                                            .fillMaxSize(),
                                        ContentScale.FillWidth, 8
                                    )
                                    Column(Modifier.padding(start = 16.dp, top = 16.dp, end = 16.dp)) {
                                        Text(
                                            text = htmlToAnnotatedString(entry.name),
                                            style = TextStyle(fontSize = 16.sp, lineHeight = 16.sp)
                                        )
                                        ReleaseSourceLogo(
                                            source = ReleaseSource.fromValue(entry.doubers),
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    )
}
