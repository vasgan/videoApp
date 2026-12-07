package com.example.myapplication.search_screen

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.myapplication.data.ReleaseSource
import com.example.myapplication.data.network.Success
import com.example.myapplication.data.network.responses.ReleasesElementResponse
import com.example.myapplication.data.parse.dreamcast.DreamCastReleaseElement
import com.example.myapplication.repository.dreamcast.DreamCastRepository
import com.example.myapplication.repository.video.ReleaseRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.time.Duration.Companion.milliseconds

@RunWith(AndroidJUnit4::class)
class SearchScreenViewModelTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun showsSearchPromptsAndEmptyResultsForCurrentSource() {
        val viewModel = SearchScreenViewModel(RecordingAniliberty(), RecordingDreamCast())
        compose.setContent {
            SearchScreen(PaddingValues(), viewModel, genreId = null, onItemClick = {}, onDreamCastItemClick = {})
        }

        compose.onNodeWithText("Введите название для поиска").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextReplacement("abc")
        compose.onNodeWithText("Введите минимум 4 символа").assertIsDisplayed()
        compose.onNodeWithText("Ничего не найдено.").assertDoesNotExist()

        compose.onNodeWithText("DreamCast", ignoreCase = true).performClick()
        assertEmptySearchResults()

        compose.onNode(hasSetTextAction()).performTextReplacement("")
        compose.onNodeWithText("Введите название для поиска").assertIsDisplayed()
        compose.onNodeWithText("Ничего не найдено.").assertDoesNotExist()
    }

    @Test
    fun showsEmptyResultsForGenreWithoutTextQuery() {
        val viewModel = SearchScreenViewModel(RecordingAniliberty(), RecordingDreamCast())
        compose.setContent {
            SearchScreen(PaddingValues(), viewModel, genreId = 1, onItemClick = {}, onDreamCastItemClick = {})
        }

        assertEmptySearchResults()
        compose.onNodeWithText("Введите название для поиска").assertDoesNotExist()
    }

    private fun assertEmptySearchResults() {
        val title = "Ничего не найдено."
        compose.waitUntil(5_000) { compose.onAllNodesWithText(title).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(title).assertIsDisplayed()
        compose.onNodeWithText(
            "Возможно, эта команда не озвучивала этот релиз. Попробуйте поискать у других студий."
        ).assertIsDisplayed()
    }

    @Test
    fun searchesActiveSourceAndReusesItsResultsUntilQueryChanges() = runBlocking(Dispatchers.Main) {
        val aniliberty = RecordingAniliberty()
        val dreamCast = RecordingDreamCast()
        val viewModel = SearchScreenViewModel(aniliberty, dreamCast)

        withTimeout(5_000) {
            viewModel.updateQuery("Naruto")
            val firstResult = viewModel.aniliberty.first { it.response is Success }
            assertEquals(listOf(emptyList<Int>() to "Naruto"), aniliberty.requests)
            assertEquals(emptyList<String>(), dreamCast.requests)

            viewModel.selectSource(ReleaseSource.DreamCast, genreId = null)
            viewModel.dreamCast.first { it.response is Success }
            assertEquals(listOf("Naruto"), dreamCast.requests)

            viewModel.selectSource(ReleaseSource.Aniliberty, genreId = null)
            assertSame(firstResult, viewModel.aniliberty.value)

            viewModel.selectSource(ReleaseSource.DreamCast, genreId = null)
            viewModel.updateQuery("Bleach")
            viewModel.dreamCast.first { it.query == "Bleach" && it.response is Success }
            assertEquals(listOf("Naruto", "Bleach"), dreamCast.requests)
            assertEquals(listOf(emptyList<Int>() to "Naruto"), aniliberty.requests)

            viewModel.selectSource(ReleaseSource.Aniliberty, genreId = null)
            viewModel.aniliberty.first { it.query == "Bleach" && it.response is Success }
            assertEquals(listOf(emptyList<Int>() to "Naruto", emptyList<Int>() to "Bleach"), aniliberty.requests)
            assertEquals("Bleach", viewModel.query.value)
        }
    }

    @Test
    fun loadsGenreWithEmptyQueryAndRefreshesWhenGenreChanges() = runBlocking(Dispatchers.Main) {
        val aniliberty = RecordingAniliberty()
        val dreamCast = RecordingDreamCast()
        val viewModel = SearchScreenViewModel(aniliberty, dreamCast)

        withTimeout(5_000.milliseconds) {
            viewModel.selectSource(ReleaseSource.Aniliberty, genreId = 1)
            viewModel.aniliberty.first { it.response is Success }

            viewModel.selectSource(ReleaseSource.DreamCast, genreId = 1)
            assertEquals(null, viewModel.dreamCast.value.response)

            viewModel.selectSource(ReleaseSource.Aniliberty, genreId = 2)
            viewModel.aniliberty.first { it.response is Success }
            assertEquals(listOf(listOf(1) to "", listOf(2) to ""), aniliberty.requests)
            assertEquals(emptyList<String>(), dreamCast.requests)
        }
    }

    private class RecordingAniliberty : ReleaseRepository {
        val requests = mutableListOf<Pair<List<Int>, String>>()

        override fun getSearchWithTextFilter(id: List<Int>, text: String) =
            flowOf(Success(emptyList<ReleasesElementResponse>())).also { requests += id to text }

        override fun getReleases(page: Int): Nothing = error("Unexpected release list request")
        override fun getRelease(id: String): Nothing = error("Unexpected release request")
        override fun getFranchises(id: String): Nothing = error("Unexpected franchise request")
    }

    private class RecordingDreamCast : DreamCastRepository {
        val requests = mutableListOf<String>()

        override fun searchOnDreamCast(search: String, pageNumber: Int) =
            flowOf(Success(emptyList<DreamCastReleaseElement>())).also { requests += search }

        override fun getReleases(pageNumber: Int): Nothing = error("Unexpected release list request")
        override suspend fun getVideoUrls(urlRelease: String): Nothing = error("Unexpected video request")
        override suspend fun getReleaseById(urlRelease: String, id: String): Nothing = error("Unexpected release request")
    }
}
