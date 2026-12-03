package dev.anilbeesetti.nextplayer.feature.player.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.anilbeesetti.nextplayer.core.data.repository.fake.FakePreferencesRepository
import dev.anilbeesetti.nextplayer.core.ui.R
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EmbeddedPlayerSettingsTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `both host switches update the playback repository independently`() {
        val repository = FakePreferencesRepository()
        val context = RuntimeEnvironment.getApplication()
        compose.setContent { MaterialTheme { EmbeddedPlayerSettings(repository) } }
        assertTrue(repository.playerPreferences.value.useLongPressControls)
        compose.onNodeWithText(context.getString(R.string.embedded_long_press_title)).performClick()
        compose.waitForIdle()
        assertFalse(repository.playerPreferences.value.useLongPressControls)
        compose.onNodeWithText(context.getString(R.string.material_you_controls)).performClick()
        compose.waitForIdle()
        assertTrue(repository.playerPreferences.value.useMaterialYouControls)
        assertFalse(repository.playerPreferences.value.useLongPressControls)
        compose.onNodeWithText(context.getString(R.string.embedded_long_press_title)).performClick()
        compose.waitForIdle()
        assertTrue(repository.playerPreferences.value.useLongPressControls)
        assertTrue(repository.playerPreferences.value.useMaterialYouControls)
    }
}
