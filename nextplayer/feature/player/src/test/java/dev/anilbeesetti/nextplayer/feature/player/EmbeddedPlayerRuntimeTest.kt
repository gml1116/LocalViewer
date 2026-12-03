package dev.anilbeesetti.nextplayer.feature.player

import android.app.Application
import dev.anilbeesetti.nextplayer.core.data.repository.MediaRepository
import dev.anilbeesetti.nextplayer.core.data.repository.PreferencesRepository
import dev.anilbeesetti.nextplayer.feature.player.service.PlayerService
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.core.context.GlobalContext
import org.koin.core.context.stopKoin
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(
    manifest = Config.NONE,
    sdk = [36],
    application = Application::class,
)
class EmbeddedPlayerRuntimeTest {
    @Test
    fun `host application can initialize the complete playback graph`() {
        try {
            initializeEmbeddedPlayer(RuntimeEnvironment.getApplication())
            val koin = GlobalContext.get()
            assertNotNull(koin.get<PreferencesRepository>())
            assertNotNull(koin.get<MediaRepository>())
            // Exercise the actual service's lazy dependencies, including network sessions.
            val service = Robolectric.buildService(PlayerService::class.java).create()
            service.destroy()
        } finally {
            stopKoin()
        }
    }
}
