package dev.anilbeesetti.nextplayer.feature.player.state

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import dev.anilbeesetti.nextplayer.core.model.DoubleTapGesture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.mockito.ArgumentMatchers.anyFloat
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TemporaryPlaybackSpeedTest {
    @get:Rule
    val compose = createComposeRule()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private var speed = 1.25f
    private val player = mock(Player::class.java).also {
        `when`(it.isPlaying).thenReturn(true)
        `when`(it.playbackParameters).thenAnswer { PlaybackParameters(speed) }
        doAnswer { call ->
            speed = call.getArgument(0)
            null
        }.`when`(it).setPlaybackSpeed(anyFloat())
    }

    @After
    fun cleanup() = scope.cancel()

    private fun state(enabled: Boolean = true) = TapGestureState(
        player = player,
        seekIncrementMillis = 10_000,
        useLongPressGesture = enabled,
        coroutineScope = scope,
        doubleTapGesture = DoubleTapGesture.BOTH,
    )

    @Test
    fun `release and duplicate callbacks preserve the original non-unit speed`() {
        val state = state()
        state.handleLongPress(Offset.Zero)
        assertEquals(
            2f,
            speed,
        )
        state.handleLongPress(Offset.Zero)
        state.handleOnLongPressRelease()
        state.handleOnLongPressRelease()
        assertEquals(
            1.25f,
            speed,
        )
    }

    @Test
    fun `disabled and paused playback do not accelerate`() {
        state(enabled = false).handleLongPress(Offset.Zero)
        assertEquals(
            1.25f,
            speed,
        )
        `when`(player.isPlaying).thenReturn(false)
        state().handleLongPress(Offset.Zero)
        assertEquals(
            1.25f,
            speed,
        )
    }

    @Test
    fun `changing settings during a hold restores speed and updates the live gesture`() {
        val enabled = mutableStateOf(true)
        lateinit var current: TapGestureState
        compose.setContent {
            current = rememberTapGestureState(
                player,
                DoubleTapGesture.BOTH,
                10_000,
                enabled.value,
                2f,
            )
        }
        compose.runOnIdle {
            current.handleLongPress(Offset.Zero)
            assertEquals(
                2f,
                speed,
            )
            enabled.value = false
        }
        compose.waitForIdle()
        compose.runOnIdle {
            assertEquals(
                1.25f,
                speed,
            )
            current.handleLongPress(Offset.Zero)
            assertEquals(
                1.25f,
                speed,
            )
        }
    }
}
