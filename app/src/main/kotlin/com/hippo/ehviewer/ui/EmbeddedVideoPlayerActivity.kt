package com.hippo.ehviewer.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.ehviewer.core.database.model.ProgressInfo
import com.hippo.ehviewer.EhDB
import com.hippo.ehviewer.provider.EmbeddedVideoProvider
import com.hippo.ehviewer.provider.StreamDocumentProvider
import com.hippo.ehviewer.provider.StreamDocumentRegistry
import com.hippo.ehviewer.ui.player.InternalVideoPlaylistRegistry
import com.hippo.ehviewer.ui.player.InternalVideoSource
import com.hippo.ehviewer.ui.player.progressGid
import dev.anilbeesetti.nextplayer.feature.player.PlayerActivity
import dev.anilbeesetti.nextplayer.feature.player.utils.PlayerApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Playback UI and controls are embedded; browser history and authentication stay in LocalViewer. */
class EmbeddedVideoPlayerActivity : PlayerActivity() {
    private var embeddedPlayer: Player? = null
    private var progressJob: Job? = null
    private val historyListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val source = mediaItem?.localConfiguration?.uri?.let(EmbeddedVideoProvider::sourceOf) ?: return
            History.record(source)
        }
    }

    override fun onEmbeddedPlayerReady(player: Player) {
        embeddedPlayer?.removeListener(historyListener)
        embeddedPlayer = player
        player.addListener(historyListener)
        progressJob?.cancel()
        progressJob = lifecycleScope.launch {
            while (isActive) {
                saveProgress()
                delay(5_000)
            }
        }
    }

    override fun onEmbeddedPlayerDetached(player: Player) {
        saveProgress()
        player.removeListener(historyListener)
        progressJob?.cancel()
        embeddedPlayer = null
    }

    override fun onStop() {
        saveProgress()
        progressJob?.cancel()
        super.onStop()
    }

    override fun onStart() {
        super.onStart()
        embeddedPlayer?.let(::onEmbeddedPlayerReady)
    }

    override fun onDestroy() {
        if (isFinishing) {
            InternalVideoPlaylistRegistry.remove(intent.getStringExtra(VideoPlayerActivity.EXTRA_PLAYLIST_SESSION))
            if (!embeddedPlaybackContinuesOnClose()) {
                intent.getStringExtra(VideoPlayerActivity.EXTRA_STREAM_TOKEN)?.let(StreamDocumentRegistry::remove)
                intent.getStringArrayExtra(VideoPlayerActivity.EXTRA_SUBTITLE_TOKENS)?.forEach(StreamDocumentRegistry::remove)
            }
        }
        super.onDestroy()
    }

    private fun saveProgress() {
        val player = embeddedPlayer ?: return
        if (player.playbackState != Player.STATE_READY || player.currentTracks.isEmpty) return
        val source = player.currentMediaItem?.localConfiguration?.uri?.let(EmbeddedVideoProvider::sourceOf) ?: return
        val position = player.currentPosition
        val duration = player.duration
        val stored = if (position < 1_000 || (duration != C.TIME_UNSET && duration - position <= 3_000)) {
            0
        } else {
            position.coerceIn(0, Int.MAX_VALUE.toLong()).toInt()
        }
        History.save(source, stored)
    }

    private object History {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val mutex = Mutex()
        fun record(source: InternalVideoSource) {
            scope.launch {
                runCatching { mutex.withLock { OpenFileExternally.recordVideoPlaybackHistory(source) } }
                    .onFailure { Log.w("EmbeddedPlayer", "History update failed", it) }
            }
        }
        fun save(source: InternalVideoSource, position: Int) {
            scope.launch {
                runCatching {
                    mutex.withLock {
                        val gid = source.progressGid()
                        if (EhDB.loadGalleryInfo(gid) == null) OpenFileExternally.recordVideoPlaybackHistory(source)
                        val old = EhDB.getVideoProgress(gid)
                        EhDB.putVideoProgress(ProgressInfo(gid, position, old?.audioTrack, old?.subtitleTrack))
                    }
                }.onFailure { Log.w("EmbeddedPlayer", "Progress update failed", it) }
            }
        }
    }

    companion object {
        fun intent(
            context: Context,
            uri: Uri,
            title: String,
            mimeType: String,
            streamToken: String,
            playlistSessionId: String? = null,
            playlistIndex: Int = 0,
            subtitleTokens: List<String> = emptyList(),
        ): Intent {
            val session = InternalVideoPlaylistRegistry.get(playlistSessionId)
            val sources = session?.items.orEmpty()
            val queue = sources.map { EmbeddedVideoProvider.uriFor(context, it) }.distinct()
            require(queue.sumOf { it.toString().length.toLong() * 2 + 100 } <= 300_000) { "Playback queue too large" }
            return Intent(context, EmbeddedVideoPlayerActivity::class.java).apply {
                action = Intent.ACTION_VIEW
                setDataAndType(queue.getOrNull(playlistIndex) ?: uri, mimeType)
                if (queue.isNotEmpty()) {
                    putParcelableArrayListExtra(PlayerApi.API_PLAYLIST, ArrayList(queue))
                    putExtra("video_list.name", sources.map { it.displayName }.toTypedArray())
                    putExtra("video_list_is_explicit", true)
                    putExtra(PlayerApi.EXTRA_KEEP_QUEUE_ORDER, true)
                }
                putExtra("title", title)
                putExtra(VideoPlayerActivity.EXTRA_PLAYLIST_SESSION, playlistSessionId)
                putExtra(VideoPlayerActivity.EXTRA_STREAM_TOKEN, streamToken)
                if (subtitleTokens.isNotEmpty()) {
                    putExtra(VideoPlayerActivity.EXTRA_SUBTITLE_TOKENS, subtitleTokens.toTypedArray())
                    putExtra("subs", subtitleTokens.map { StreamDocumentProvider.uriFor(it, "subtitle") }.toTypedArray())
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }
}
