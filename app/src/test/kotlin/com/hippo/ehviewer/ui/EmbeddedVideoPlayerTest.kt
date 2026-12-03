package com.hippo.ehviewer.ui

import android.app.Application
import android.net.Uri
import com.hippo.ehviewer.provider.EmbeddedVideoProvider
import com.hippo.ehviewer.provider.StreamDocumentRegistry
import com.hippo.ehviewer.ui.player.InternalVideoPlaylistRegistry
import com.hippo.ehviewer.ui.player.InternalVideoSource
import dev.anilbeesetti.nextplayer.feature.player.utils.PlayerApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(manifest = Config.NONE, sdk = [36], application = Application::class)
class EmbeddedVideoPlayerTest {
    private val context get() = RuntimeEnvironment.getApplication()

    @Test
    fun queueUsesOnlyComponentsInTheHostAndPreservesCrossFolderOrder() {
        val first = InternalVideoSource.Smb(7, "共享/第2季/第1集 #%.mkv")
        val selected = InternalVideoSource.Smb(7, "共享/第10季/中文 & ?.mp4")
        val created = InternalVideoPlaylistRegistry.create(selected, listOf(first, selected, first))
        try {
            val request = EmbeddedVideoPlayerActivity.intent(
                context,
                Uri.EMPTY,
                selected.displayName,
                selected.mimeType,
                "unused",
                created.session.id,
                created.initialIndex,
            )
            assertEquals(context.packageName, request.component?.packageName)
            assertEquals(EmbeddedVideoPlayerActivity::class.java.name, request.component?.className)
            assertNull(request.`package`)
            val uris = PlayerApi(request).getPlaylist().map(Uri::parse)
            assertEquals(listOf(first, selected), uris.map(EmbeddedVideoProvider::sourceOf))
            assertEquals(selected, EmbeddedVideoProvider.sourceOf(request.data!!))
            assertTrue(request.getBooleanExtra("video_list_is_explicit", false))
            assertTrue(request.getBooleanExtra(PlayerApi.EXTRA_KEEP_QUEUE_ORDER, false))
        } finally {
            InternalVideoPlaylistRegistry.remove(created.session.id)
        }
    }

    @Test
    fun largeQueueDoesNotCreateExpiringNetworkTokensAheadOfPlayback() {
        val items = (1..100).map { InternalVideoSource.Smb(7, "目录/$it.mp4") }
        val created = InternalVideoPlaylistRegistry.create(items.first(), items)
        val before = StreamDocumentRegistry.tokenCount()
        try {
            val request = EmbeddedVideoPlayerActivity.intent(
                context,
                Uri.EMPTY,
                "1.mp4",
                "video/mp4",
                "unused",
                created.session.id,
            )
            assertEquals(100, PlayerApi(request).getPlaylist().size)
            assertEquals(before, StreamDocumentRegistry.tokenCount())
        } finally {
            InternalVideoPlaylistRegistry.remove(created.session.id)
        }
    }

    @Test
    fun sourceAddressesRoundTripAllBackendsWithoutCredentials() {
        val sources = listOf(
            InternalVideoSource.Local("/storage/目录/片 #%.mp4"),
            InternalVideoSource.Smb(7, "目录/片 #%.mkv"),
            InternalVideoSource.WebDav(8, "目录/片 & ?.mp4"),
        )
        for (source in sources) {
            val uri = EmbeddedVideoProvider.uriFor(context, source)
            assertEquals(source, EmbeddedVideoProvider.sourceOf(uri))
            assertEquals("${context.packageName}.embeddedvideo", uri.authority)
            assertNull(uri.query)
            assertNull(uri.userInfo)
        }
        assertFalse(sources.map { EmbeddedVideoProvider.uriFor(context, it) }.toSet().size < 3)
        assertNull(EmbeddedVideoProvider.sourceOf(Uri.parse("content://host.embeddedvideo/smb/-1/movie.mp4")))
    }
}
