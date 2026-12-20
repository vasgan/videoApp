package com.example.myapplication.search_screen

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import com.example.myapplication.withoutBottom
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.myapplication.R
import com.example.myapplication.data.ReleaseSource
import com.example.myapplication.data.network.Error
import com.example.myapplication.data.network.NetworkResponseWrapper
import com.example.myapplication.data.network.Success
import com.example.myapplication.data.parse.dreamcast.DreamCastReleaseElement
import com.example.myapplication.ui.EmptyState
import com.example.myapplication.ui.ReleaseElementView
import com.example.myapplication.ui.ReleaseElementViewDreamCast
import com.example.myapplication.ui.ReleaseSourcePager

@Composable
fun SearchScreen(
    innerPadding: PaddingValues,
    viewModel: SearchScreenViewModel,
    genreId: Int?,
    onItemClick: (String) -> Unit,
    onDreamCastItemClick: (DreamCastReleaseElement) -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { ReleaseSource.items.size })
    val focusManager = LocalFocusManager.current
    val query by viewModel.query.collectAsState()
    val selectedSource = ReleaseSource.items[pagerState.settledPage]

    LaunchedEffect(viewModel, selectedSource, genreId) {
        viewModel.selectSource(selectedSource, genreId)
    }
    LaunchedEffect(selectedSource) {
        focusManager.clearFocus()
    }

    ReleaseSourcePager(
        modifier = Modifier.padding(innerPadding.withoutBottom()),
        pagerState = pagerState,
        header = {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::updateQuery,
                placeholder = { Text(stringResource(R.string.enter_name)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .fillMaxWidth()
            )
        },
        aniliberty = {
            val state by viewModel.aniliberty.collectAsState()
            val search = query.trim()
            val initialPrompt = when {
                canSearchAniliberty(search, genreId) -> null
                search.isEmpty() -> stringResource(R.string.search_enter_title)
                else -> stringResource(R.string.search_min_query_length, ANILIBERTY_MIN_QUERY_LENGTH)
            }
            ReleaseSearchPage(state.takeIf { it.query == query }?.response, initialPrompt, innerPadding) { release ->
                ReleaseElementView(release, onItemClick)
            }
        },
        dreamCast = {
            val state by viewModel.dreamCast.collectAsState()
            val initialPrompt = if (query.isBlank()) stringResource(R.string.search_enter_title) else null
            ReleaseSearchPage(state.takeIf { it.query == query }?.response, initialPrompt, innerPadding) { release ->
                ReleaseElementViewDreamCast(release) { onDreamCastItemClick(release) }
            }
        }
    )
}

@Composable
private fun <T> ReleaseSearchPage(
    response: NetworkResponseWrapper<List<T>?>?,
    initialPrompt: String?,
    innerPadding: PaddingValues,
    releaseCard: @Composable (T) -> Unit
) {
    Box(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        when {
            response is Success -> {
                val releases = response.data.orEmpty()
                if (releases.isEmpty()) {
                    EmptyState(
                        title = stringResource(R.string.nothing_found),
                        subtitle = stringResource(R.string.search_nothing_found_hint),
                        icon = painterResource(R.drawable.baseline_search_off_24)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(top = 8.dp, bottom = innerPadding.calculateBottomPadding() + 8.dp)
                    ) {
                        items(releases) { release ->
                            Box(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                releaseCard(release)
                            }
                        }
                    }
                }
            }
            response is Error -> Text(stringResource(R.string.loading_error), Modifier.padding(16.dp))
            response == null && initialPrompt != null -> EmptyState(
                title = initialPrompt,
                icon = painterResource(R.drawable.baseline_search_24)
            )
            else -> {
                Box(Modifier.fillMaxWidth().padding(top = 16.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(Modifier.size(40.dp), strokeWidth = 4.dp)
                }
            }
        }
    }
}
