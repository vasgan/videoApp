package com.example.myapplication.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myapplication.R
import com.example.myapplication.ui.SimpleTopBar

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit
) {
    val preferredVideoQuality by viewModel.preferredVideoQuality.collectAsStateWithLifecycle()
    var pendingVideoQuality by rememberSaveable { mutableStateOf<PreferredVideoQuality?>(null) }
    val autoPlayNextEpisode by viewModel.autoPlayNextEpisode.collectAsStateWithLifecycle()
    val autoSkipOpeningAndEnding by viewModel.autoSkipOpeningAndEnding.collectAsStateWithLifecycle()
    val autoSkipDreamCastIntro by viewModel.autoSkipDreamCastIntro.collectAsStateWithLifecycle()
    Scaffold(
        modifier = modifier,
        topBar = {
            SimpleTopBar(R.string.settings) { onBackClick() }
        }, content = { innerPaddingValues ->
            Column(
                modifier = Modifier
                    .padding(innerPaddingValues)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                SettingsHeading(R.string.player_settings)
                ListItem(
                    headlineContent = { Text(stringResource(R.string.video_quality)) },
                    supportingContent = { Text(stringResource(preferredVideoQuality.label)) },
                    modifier = Modifier.clickable { pendingVideoQuality = preferredVideoQuality }
                )
                PlaybackSetting(
                    label = R.string.auto_play_next_episode,
                    checked = autoPlayNextEpisode,
                    onCheckedChange = viewModel::setAutoPlayNextEpisode
                )
                PlaybackSetting(
                    label = R.string.auto_skip_opening_and_ending,
                    checked = autoSkipOpeningAndEnding,
                    onCheckedChange = viewModel::setAutoSkipOpeningAndEnding
                )
                SettingsHeading(R.string.dreamcast)
                PlaybackSetting(
                    label = R.string.auto_skip_dreamcast_intro,
                    checked = autoSkipDreamCastIntro,
                    onCheckedChange = viewModel::setAutoSkipDreamCastIntro
                )
            }
        }
    )
    val selectedVideoQuality = pendingVideoQuality
    if (selectedVideoQuality != null) {
        AlertDialog(
            onDismissRequest = { pendingVideoQuality = null },
            title = { Text(stringResource(R.string.video_quality)) },
            text = {
                Column(
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .selectableGroup()
                ) {
                    PreferredVideoQuality.entries.forEach { quality ->
                        val selected = quality == selectedVideoQuality
                        ListItem(
                            headlineContent = { Text(stringResource(quality.label)) },
                            leadingContent = { RadioButton(selected, onClick = null) },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            modifier = Modifier.selectable(selected, role = Role.RadioButton) {
                                pendingVideoQuality = quality
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setPreferredVideoQuality(selectedVideoQuality)
                    pendingVideoQuality = null
                }) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingVideoQuality = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

private val PreferredVideoQuality.label: Int
    get() = when (this) {
        PreferredVideoQuality.DEFAULT -> R.string.video_quality_default
        PreferredVideoQuality.LOWEST -> R.string.video_quality_lowest
        PreferredVideoQuality.HIGHEST -> R.string.video_quality_highest
    }

@Composable
private fun SettingsHeading(@StringRes label: Int) {
    ListItem(
        headlineContent = {
            Text(
                text = stringResource(label),
                style = MaterialTheme.typography.titleMedium
            )
        },
        modifier = Modifier.semantics { heading() }
    )
}

@Composable
private fun PlaybackSetting(
    @StringRes label: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    ListItem(
        headlineContent = { Text(stringResource(label)) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        modifier = Modifier.toggleable(
            value = checked,
            role = Role.Switch,
            onValueChange = onCheckedChange
        )
    )
}
