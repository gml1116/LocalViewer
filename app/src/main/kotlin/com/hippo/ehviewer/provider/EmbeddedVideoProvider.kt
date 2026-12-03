package com.hippo.ehviewer.provider

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import com.hippo.ehviewer.ui.OpenFileExternally
import com.hippo.ehviewer.ui.player.InternalVideoSource
import java.io.FileNotFoundException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking

/** Stable queue addresses; only the item opened gets a short-lived stream token. */
class EmbeddedVideoProvider : ContentProvider() {
    override fun onCreate() = true
    override fun getType(uri: Uri): String? = sourceOf(uri)?.mimeType

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor {
        val source = sourceOf(uri) ?: throw FileNotFoundException("Invalid video address")
        val columns = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE)
        return MatrixCursor(columns).apply {
            addRow(columns.map { if (it == OpenableColumns.DISPLAY_NAME) source.displayName else null })
        }
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor = openFile(uri, mode, null)

    override fun openFile(uri: Uri, mode: String, signal: CancellationSignal?): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException("Read-only video source")
        signal?.throwIfCanceled()
        val source = sourceOf(uri) ?: throw FileNotFoundException("Invalid video address")
        val streamUri = runBlocking(Dispatchers.IO) { OpenFileExternally.prepareEmbeddedVideoUri(source) }
        signal?.throwIfCanceled()
        return requireNotNull(context).contentResolver.openFileDescriptor(streamUri, "r", signal)
            ?: throw FileNotFoundException(source.displayName)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = throw UnsupportedOperationException()
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = throw UnsupportedOperationException()

    companion object {
        fun uriFor(context: Context, source: InternalVideoSource): Uri {
            val (kind, id, path) = when (source) {
                is InternalVideoSource.Local -> Triple("local", 0L, source.path)
                is InternalVideoSource.Smb -> Triple("smb", source.sourceId, source.remotePath)
                is InternalVideoSource.WebDav -> Triple("webdav", source.sourceId, source.remotePath)
            }
            return Uri.Builder().scheme("content").authority(context.packageName + ".embeddedvideo")
                .appendPath(kind).appendPath(id.toString()).appendPath(path).build()
        }

        fun sourceOf(uri: Uri): InternalVideoSource? {
            if (uri.scheme != "content" || uri.authority?.endsWith(".embeddedvideo") != true) return null
            val parts = uri.pathSegments
            if (parts.size != 3 || parts[2].isEmpty()) return null
            val id = parts[1].toLongOrNull() ?: return null
            return when (parts[0]) {
                "local" -> if (id == 0L) InternalVideoSource.Local(parts[2]) else null
                "smb" -> if (id > 0) InternalVideoSource.Smb(id, parts[2]) else null
                "webdav" -> if (id > 0) InternalVideoSource.WebDav(id, parts[2]) else null
                else -> null
            }
        }
    }
}
