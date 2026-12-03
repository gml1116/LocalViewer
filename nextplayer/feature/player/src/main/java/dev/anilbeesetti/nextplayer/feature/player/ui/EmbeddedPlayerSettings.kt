package dev.anilbeesetti.nextplayer.feature.player.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.anilbeesetti.nextplayer.core.data.repository.PreferencesRepository
import dev.anilbeesetti.nextplayer.core.ui.R
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

/** Host settings use the same persisted preferences as the embedded playback service. */
@Composable
fun EmbeddedPlayerSettings() {
    val repository = remember { GlobalContext.get().get<PreferencesRepository>() }
    EmbeddedPlayerSettings(repository)
}

@Composable
internal fun EmbeddedPlayerSettings(repository: PreferencesRepository) {
    val preferences by repository.playerPreferences.collectAsState()
    val scope = rememberCoroutineScope()
    Column {
        Text(
            text = stringResource(R.string.embedded_player_controls),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(
                horizontal = 16.dp,
                vertical = 12.dp,
            ).semantics {
                heading()
            },
        )
        PlayerSettingSwitch(
            title = stringResource(R.string.embedded_long_press_title),
            summary = stringResource(
                R.string.embedded_long_press_summary,
                preferences.longPressControlsSpeed,
            ),
            checked = preferences.useLongPressControls,
            onCheckedChange = { enabled ->
                scope.launch {
                    repository.updatePlayerPreferences { it.copy(useLongPressControls = enabled) }
                }
            },
        )
        PlayerSettingSwitch(
            title = stringResource(R.string.material_you_controls),
            summary = stringResource(R.string.material_you_controls_description),
            checked = preferences.useMaterialYouControls,
            onCheckedChange = { enabled ->
                scope.launch {
                    repository.updatePlayerPreferences { it.copy(useMaterialYouControls = enabled) }
                }
            },
        )
    }
}

@Composable
private fun PlayerSettingSwitch(
    title: String,
    summary: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(summary) },
        trailingContent = {
            Switch(
                checked = checked,
                onCheckedChange = null,
            )
        },
        modifier = Modifier.toggleable(
            value = checked,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
    )
}
