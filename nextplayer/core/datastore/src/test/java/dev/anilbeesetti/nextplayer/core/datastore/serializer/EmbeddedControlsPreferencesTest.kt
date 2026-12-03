package dev.anilbeesetti.nextplayer.core.datastore.serializer

import androidx.datastore.core.DataStoreFactory
import java.io.ByteArrayInputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class EmbeddedControlsPreferencesTest {
    @get:Rule
    val directory = TemporaryFolder()

    @Test
    fun `new and older settings without the long press field enable temporary double speed`() = runBlocking {
        assertTrue(PlayerPreferencesSerializer.defaultValue.useLongPressControls)
        val older = PlayerPreferencesSerializer.readFrom(ByteArrayInputStream("{}".toByteArray()))
        assertTrue(older.useLongPressControls)
        assertEquals(2f, older.longPressControlsSpeed)
        assertFalse(older.useMaterialYouControls)
    }

    @Test
    fun `explicit switches and normal speed survive a datastore restart`() = runBlocking {
        val file = directory.newFile("player_preferences.json")
        file.delete()
        val firstJob = SupervisorJob()
        val first = DataStoreFactory.create(
            serializer = PlayerPreferencesSerializer,
            scope = CoroutineScope(Dispatchers.IO + firstJob),
            produceFile = { file },
        )
        try {
            first.updateData {
                it.copy(useLongPressControls = false, useMaterialYouControls = true, defaultPlaybackSpeed = 1.25f)
            }
        } finally {
            firstJob.cancelAndJoin()
        }
        val secondJob = SupervisorJob()
        val reopened = DataStoreFactory.create(
            serializer = PlayerPreferencesSerializer,
            scope = CoroutineScope(Dispatchers.IO + secondJob),
            produceFile = { file },
        )
        try {
            val restored = reopened.data.first()
            assertFalse(restored.useLongPressControls)
            assertTrue(restored.useMaterialYouControls)
            assertEquals(1.25f, restored.defaultPlaybackSpeed)
        } finally {
            secondJob.cancelAndJoin()
        }
    }
}
