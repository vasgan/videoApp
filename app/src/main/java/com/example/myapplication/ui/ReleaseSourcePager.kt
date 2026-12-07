package com.example.myapplication.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.myapplication.data.ReleaseSource
import kotlinx.coroutines.launch

@Composable
fun ReleaseSourcePager(
    modifier: Modifier = Modifier,
    pagerState: PagerState = rememberPagerState(pageCount = { ReleaseSource.items.size }),
    header: @Composable () -> Unit = {},
    aniliberty: @Composable () -> Unit,
    dreamCast: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()

    Column(modifier.fillMaxSize()) {
        header()
        TabRow(
            selectedTabIndex = pagerState.currentPage,
            indicator = { positions ->
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier
                        .tabIndicatorOffset(positions[pagerState.currentPage])
                        .height(2.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        ) {
            ReleaseSource.items.forEachIndexed { index, source ->
                Tab(
                    selected = pagerState.currentPage == index,
                    onClick = { scope.launch { pagerState.animateScrollToPage(index) } },
                    text = {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ReleaseSourceLogo(source, height = 16.dp, decorative = true)
                            Text(stringResource(source.nameRes))
                        }
                    }
                )
            }
        }
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            when (ReleaseSource.items[page]) {
                ReleaseSource.Aniliberty -> aniliberty()
                ReleaseSource.DreamCast -> dreamCast()
            }
        }
    }
}
