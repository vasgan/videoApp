package com.example.myapplication.di.module

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.myapplication.calendar_screen.CalendarViewModel
import com.example.myapplication.di.ViewModelFactory
import com.example.myapplication.di.ViewModelKey
import com.example.myapplication.favorite_screen.FavoriteScreenViewModel
import com.example.myapplication.history_screen.HistoryViewModel
import com.example.myapplication.main_screen.MainViewModel
import com.example.myapplication.player.PlayerViewModel
import com.example.myapplication.release_dreamcast.ReleaseDreamCastViewModel
import com.example.myapplication.release_screen.ReleaseScreenViewModel
import com.example.myapplication.search_screen.SearchScreenViewModel
import com.example.myapplication.settings.SettingsViewModel
import com.example.myapplication.watch.WatchScreenViewModel
import dagger.Binds
import dagger.Module
import dagger.multibindings.IntoMap

@Module
abstract class ViewModelModule {

    @Binds
    @IntoMap
    @ViewModelKey(MainViewModel::class)
    abstract fun bindMainViewModel(mainViewModel: MainViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(ReleaseScreenViewModel::class)
    abstract fun bindReleaseScreenViewModel(mainViewModel: ReleaseScreenViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(SearchScreenViewModel::class)
    abstract fun bindSearchScreenViewModel(searchScreenViewModel: SearchScreenViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(CalendarViewModel::class)
    abstract fun bindCalendarViewModel(viewModel: CalendarViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(FavoriteScreenViewModel::class)
    abstract fun bindFavoriteViewModel(favoriteScreenViewModel: FavoriteScreenViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(WatchScreenViewModel::class)
    abstract fun bindWatchScreenViewModel(watchScreenViewModel: WatchScreenViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(PlayerViewModel::class)
    abstract fun bindPlayerScreenViewModel(playerScreenViewModel: PlayerViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(HistoryViewModel::class)
    abstract fun bindHistoryViewModel(historyViewModel: HistoryViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(SettingsViewModel::class)
    abstract fun bindSettingViewModel(settingsViewModel: SettingsViewModel): ViewModel

    @Binds
    @IntoMap
    @ViewModelKey(ReleaseDreamCastViewModel::class)
    abstract fun bindReleaseDreamCastViewModel(dreamCastViewModel: ReleaseDreamCastViewModel): ViewModel

    @Binds
    abstract fun bindViewModelFactory(factory: ViewModelFactory): ViewModelProvider.Factory
}
