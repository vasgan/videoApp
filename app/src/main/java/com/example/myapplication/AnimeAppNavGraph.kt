package com.example.myapplication

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.session.MediaController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.navigation
import androidx.navigation.compose.rememberNavController
import com.example.myapplication.AnimeDestinations.ABOUT_SCREEN_ROUTE
import com.example.myapplication.AnimeDestinations.CALENDAR_SCREEN_ROUTE
import com.example.myapplication.AnimeDestinations.FAVORITE_SCREEN_ROUTE
import com.example.myapplication.AnimeDestinations.HISTORY_SCREEN_ROUTE
import com.example.myapplication.AnimeDestinations.MAIN_SCREEN_ROUTE
import com.example.myapplication.AnimeDestinations.PLAYER_SCREEN_ROUTE
import com.example.myapplication.AnimeDestinations.PROFILE_HISTORY_SCREEN_ROUTE
import com.example.myapplication.AnimeDestinations.PROFILE_SCREEN_ROUTE
import com.example.myapplication.AnimeDestinations.SEARCH_SCREEN_ROUTE
import com.example.myapplication.AnimeDestinations.SETTINGS_SCREEN_ROUTE
import com.example.myapplication.AnimeDestinations.WILL_WATCH_SCREEN_ROUTE
import com.example.myapplication.AnimeDestinationsArgs.DOUBERS
import com.example.myapplication.AnimeDestinationsArgs.DREAMCAST_RELEASE_EPISODE
import com.example.myapplication.AnimeDestinationsArgs.DREAMCAST_RELEASE_ID
import com.example.myapplication.AnimeDestinationsArgs.DREAMCAST_RELEASE_URL
import com.example.myapplication.AnimeDestinationsArgs.GENRE_ID_ARG
import com.example.myapplication.AnimeDestinationsArgs.PLAYER_URLS
import com.example.myapplication.AnimeDestinationsArgs.RELEASE_EPISODE
import com.example.myapplication.AnimeDestinationsArgs.RELEASE_ID_ARG
import com.example.myapplication.calendar_screen.CalendarScreen
import com.example.myapplication.calendar_screen.CalendarViewModel
import com.example.myapplication.data.ReleaseSource
import com.example.myapplication.data.parse.dreamcast.DreamCastReleaseElement
import com.example.myapplication.data.parse.dreamcast.mapToRelease
import com.example.myapplication.data.ui_data.Release
import com.example.myapplication.favorite_screen.FavoriteScreen
import com.example.myapplication.favorite_screen.FavoriteScreenViewModel
import com.example.myapplication.history_screen.HistoryScreen
import com.example.myapplication.history_screen.HistoryViewModel
import com.example.myapplication.main_screen.ListScreen
import com.example.myapplication.main_screen.MainViewModel
import com.example.myapplication.player.PlayerViewModel
import com.example.myapplication.player.PlayerScreen
import com.example.myapplication.profile_screen.AboutScreen
import com.example.myapplication.profile_screen.ProfileScreen
import com.example.myapplication.release_dreamcast.ReleaseDreamCastScreen
import com.example.myapplication.release_dreamcast.ReleaseDreamCastViewModel
import com.example.myapplication.release_screen.ReleaseAnilibertyScreen
import com.example.myapplication.release_screen.ReleaseScreenViewModel
import com.example.myapplication.search_screen.SearchScreen
import com.example.myapplication.search_screen.SearchScreenViewModel
import com.example.myapplication.settings.SettingsScreen
import com.example.myapplication.settings.SettingsViewModel
import com.example.myapplication.watch.WatchScreen
import com.example.myapplication.watch.WatchScreenViewModel

sealed class Root(val route: String, @param:StringRes val label: Int, val icon: Int) {
    data object Home : Root(RootGraphs.HOME_GRAPH, R.string.nav_home, R.drawable.baseline_home_24)
    data object Search : Root(RootGraphs.SEARCH_GRAPH, R.string.nav_search, R.drawable.baseline_search_24)
    data object Calendar : Root(RootGraphs.CALENDAR_GRAPH, R.string.calendar_title, R.drawable.baseline_calendar_month_24)
    data object History : Root(RootGraphs.HISTORY_GRAPH, R.string.nav_history, R.drawable.baseline_history_24)
    data object Profile : Root(RootGraphs.PROFILE_GRAPH, R.string.nav_profile, R.drawable.baseline_person_24)
}

@Composable
fun AnimeAppNavGraph(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    startDestination: String = RootGraphs.HOME_GRAPH,
    navActions: AnimeNavigation = remember(navController) {
        AnimeNavigation(navController)
    },
    viewModelFactory: ViewModelProvider.Factory,
    isInPipMode: Boolean,
    PipCallBack: () -> Boolean,
    onPipQuickSeekChanged: (Boolean) -> Unit,
    ConnectController: (onReady: (MediaController) -> Unit) -> Unit
) {
    val items = listOf(Root.Home, Root.Search, Root.Calendar, Root.History, Root.Profile)
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val selectedDest = currentBackStackEntry?.destination
    val currentRoute = selectedDest?.route
    val noBottomBarScreens = listOf(PLAYER_SCREEN_ROUTE)
    val showBottomBar = currentRoute !in noBottomBarScreens

    Scaffold(bottomBar = {
        if (showBottomBar) {
            NavigationBar(modifier = Modifier.height(80.dp)) {
                items.forEach { item ->
                    NavigationBarItem(
                        selected = selectedDest.isTopLevelSelected(item.route),
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                painterResource(item.icon),
                                contentDescription = stringResource(item.label)
                            )
                        },
                        alwaysShowLabel = false
                    )
                }
            }
        }
    }) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = modifier
        ) {
            navigation(
                startDestination = MAIN_SCREEN_ROUTE,
                route = RootGraphs.HOME_GRAPH
            ) {
                composable(MAIN_SCREEN_ROUTE) {
                    val viewModel: MainViewModel = viewModel(factory = viewModelFactory)
                    ListScreen(
                        innerPadding,
                        viewModel,
                        { navActions.navigateToRelease(it) },
                        { navActions.navigateToDreamCastRelease(it) },
                        { episode, release, source ->
                            navActions.navigateToPlayerScreen(
                                episode,
                                release,
                                source
                            )
                        }
                    )
                }

                releaseDetailsRoutes(
                    rootGraph = RootGraphs.HOME_GRAPH,
                    innerPadding = innerPadding,
                    viewModelFactory = viewModelFactory,
                    navActions = navActions,
                    navController = navController
                )
            }

            navigation(
                startDestination = SEARCH_SCREEN_ROUTE,
                route = RootGraphs.SEARCH_GRAPH
            ) {
                composable(SEARCH_SCREEN_ROUTE) { entry ->
                    val viewModel: SearchScreenViewModel = viewModel(factory = viewModelFactory)
                    val genre = entry.arguments?.getString(GENRE_ID_ARG)
                    SearchScreen(
                        innerPadding = innerPadding,
                        viewModel = viewModel,
                        genreId = genre?.toIntOrNull(),
                        onItemClick = navActions::navigateToRelease,
                        onDreamCastItemClick = navActions::navigateToDreamCastRelease
                    )
                }

                releaseDetailsRoutes(
                    rootGraph = RootGraphs.SEARCH_GRAPH,
                    innerPadding = innerPadding,
                    viewModelFactory = viewModelFactory,
                    navActions = navActions,
                    navController = navController
                )
            }

            navigation(
                startDestination = CALENDAR_SCREEN_ROUTE,
                route = RootGraphs.CALENDAR_GRAPH
            ) {
                composable(CALENDAR_SCREEN_ROUTE) {
                    val viewModel: CalendarViewModel = viewModel(factory = viewModelFactory)
                    CalendarScreen(innerPadding, viewModel)
                }
            }

            navigation(
                startDestination = HISTORY_SCREEN_ROUTE,
                route = RootGraphs.HISTORY_GRAPH
            ) {
                composable(HISTORY_SCREEN_ROUTE) {
                    HistoryRoute(viewModelFactory, navActions, navController, false)
                }

                releaseDetailsRoutes(
                    rootGraph = RootGraphs.HISTORY_GRAPH,
                    innerPadding = innerPadding,
                    viewModelFactory = viewModelFactory,
                    navActions = navActions,
                    navController = navController
                )
            }

            navigation(
                startDestination = PROFILE_SCREEN_ROUTE,
                route = RootGraphs.PROFILE_GRAPH
            ) {
                composable(PROFILE_SCREEN_ROUTE) {
                    ProfileScreen(
                        PaddingValues(
                            0.dp,
                            innerPadding.calculateTopPadding(),
                            0.dp,
                            innerPadding.calculateBottomPadding()
                        ),
                        onFavoriteClick = {
                            navActions.navigateFromProfileToFavorite()
                        },
                        onWillWatchClick = {
                            navActions.navigateFromProfileToWillWatch()
                        },
                        onHistoryClick = {
                            navActions.navigateToHistoryWatchScreen()
                        },
                        onSettingsClick = {
                            navActions.navigateToSettingsScreen()
                        },
                        onAboutClick = navActions::navigateToAboutScreen
                    )
                }

                composable(FAVORITE_SCREEN_ROUTE) {
                    val viewModel: FavoriteScreenViewModel = viewModel(factory = viewModelFactory)
                    FavoriteScreen(
                        viewModel,
                        onItemClick = { id, doubbers, url ->
                            when (ReleaseSource.fromValue(doubbers)) {
                                ReleaseSource.Aniliberty -> navActions.navigateFromFavoriteToReleaseScreen(id)
                                ReleaseSource.DreamCast -> navActions.navigateToDreamCastReleaseFromFavorite(id, url)
                                null -> Unit
                            }
                        },
                        {
                            navController.popBackStack()
                        }
                    )
                }

                composable(WILL_WATCH_SCREEN_ROUTE) {
                    val viewModel: WatchScreenViewModel = viewModel(factory = viewModelFactory)
                    WatchScreen(
                        viewModel,
                        { id, doubbers, url ->
                            when (ReleaseSource.fromValue(doubbers)) {
                                ReleaseSource.Aniliberty -> navActions.navigateFromFavoriteToReleaseScreen(id)
                                ReleaseSource.DreamCast -> navActions.navigateToDreamCastReleaseFromFavorite(id, url)
                                null -> Unit
                            }
                        },
                        {
                            navController.popBackStack()
                        }
                    )
                }

                composable(PROFILE_HISTORY_SCREEN_ROUTE) {
                    HistoryRoute(viewModelFactory, navActions, navController, true)
                }

                composable(SETTINGS_SCREEN_ROUTE) {
                    val viewModel: SettingsViewModel = viewModel(factory = viewModelFactory)
                    SettingsScreen(
                        viewModel = viewModel,
                        modifier = Modifier
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding)
                    ) {
                        navController.popBackStack()
                    }
                }

                composable(ABOUT_SCREEN_ROUTE) {
                    AboutScreen(
                        modifier = Modifier
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding),
                        onBackClick = { navController.popBackStack() }
                    )
                }

                releaseDetailsRoutes(
                    rootGraph = RootGraphs.PROFILE_GRAPH,
                    innerPadding = innerPadding,
                    viewModelFactory = viewModelFactory,
                    navActions = navActions,
                    navController = navController
                )
            }

            composable(PLAYER_SCREEN_ROUTE) { entry ->
                val release = navController.previousBackStackEntry?.savedStateHandle?.get<Release>(
                    RELEASE_EPISODE
                )
                val doubers =
                    navController.previousBackStackEntry?.savedStateHandle?.get<String>(DOUBERS)
                val episodeId: Int? = entry.arguments?.getString(PLAYER_URLS)?.toIntOrNull()
                val viewModel: PlayerViewModel = viewModel(factory = viewModelFactory)
                release?.let {
                    doubers?.let { doubers ->
                        PlayerScreen(
                            episodeCount = episodeId ?: 0,
                            viewModel = viewModel,
                            releaseBase = release,
                            doubers = doubers,
                            isInPipMode = isInPipMode,
                            onBackClick = {
                                navController.popBackStack()
                            },
                            PipCallback = PipCallBack,
                            onPipQuickSeekChanged = onPipQuickSeekChanged,
                            ConnectController = ConnectController
                        )
                    }
                }
            }
        }
    }
}

private fun NavGraphBuilder.releaseDetailsRoutes(
    rootGraph: String,
    innerPadding: PaddingValues,
    viewModelFactory: ViewModelProvider.Factory,
    navActions: AnimeNavigation,
    navController: NavHostController
) {
    composable(AnimeDestinations.dreamCastReleaseRoute(rootGraph)) {
        val release =
            navController.previousBackStackEntry?.savedStateHandle?.get<DreamCastReleaseElement>(
                DREAMCAST_RELEASE_EPISODE
            )
        val viewModel: ReleaseDreamCastViewModel = viewModel(factory = viewModelFactory)
        val url = navController.previousBackStackEntry?.savedStateHandle?.get<String>(
            DREAMCAST_RELEASE_URL
        )
        val id = navController.previousBackStackEntry?.savedStateHandle?.get<String>(
            DREAMCAST_RELEASE_ID
        )
        ReleaseDreamCastScreen(
            PaddingValues(
                0.dp,
                0.dp,
                0.dp,
                innerPadding.calculateBottomPadding()
            ),
            viewModel,
            release,
            url,
            id,
            { episodeNum, dreamCastRelease, dreamCastSeries ->
                navActions.navigateToPlayerScreen(
                    episodeNum,
                    mapToRelease(dreamCastSeries, dreamCastRelease),
                    ReleaseSource.DreamCast.value
                )
            },
            { navController.popBackStack() }
        )
    }

    composable(AnimeDestinations.currentReleaseRoute(rootGraph)) { entry ->
        val viewModel: ReleaseScreenViewModel = viewModel(factory = viewModelFactory)
        val taskId = entry.arguments?.getString(RELEASE_ID_ARG)
        taskId?.let {
            ReleaseAnilibertyScreen(
                PaddingValues(
                    0.dp,
                    0.dp,
                    0.dp,
                    innerPadding.calculateBottomPadding()
                ),
                viewModel,
                it,
                ReleaseSource.Aniliberty.value,
                onReleaseClick = { releaseId ->
                    navActions.navigateFromReleaseToRelease(releaseId)
                },
                onGenreClick = { genreId ->
                    navActions.navigateFromReleaseToGenreSearch(genreId)
                },
                onEpisodeClick = { episode, release ->
                    navActions.navigateToPlayerScreen(episode, release, ReleaseSource.Aniliberty.value)
                },
                onBackClick = {
                    navController.popBackStack()
                }
            )
        }
    }
}

@Composable
private fun HistoryRoute(
    viewModelFactory: ViewModelProvider.Factory,
    navActions: AnimeNavigation,
    navController: NavHostController,
    showBackButton: Boolean
) {
    val viewModel: HistoryViewModel = viewModel(factory = viewModelFactory)
    HistoryScreen(
        viewModel,
        { id, doubbers, url ->
            when (ReleaseSource.fromValue(doubbers)) {
                ReleaseSource.Aniliberty -> navActions.navigateFromFavoriteToReleaseScreen(id)
                ReleaseSource.DreamCast -> navActions.navigateToDreamCastReleaseFromFavorite(id, url)
                null -> Unit
            }
        },
        {
            navController.popBackStack()
        },
        showBackButton
    )
}

fun NavDestination?.isTopLevelSelected(route: String): Boolean {
    return this?.hierarchy?.any { it.route == route } == true
}
