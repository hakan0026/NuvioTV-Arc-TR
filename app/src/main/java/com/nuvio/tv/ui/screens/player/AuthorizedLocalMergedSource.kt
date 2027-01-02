package com.nuvio.tv.ui.screens.player

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Process
import android.provider.DocumentsContract
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.ContentDataSource
import androidx.media3.datasource.DataSource
import androidx.media3.exoplayer.source.FilteringMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** No network DataSource, headers, resolver, provider search, or permission elevation.
 *  This prepares a candidate, never changes the active player or selects a track.
 */
@androidx.annotation.OptIn(UnstableApi::class)
internal object AuthorizedLocalMergedSource {
    internal sealed interface Outcome {
        data class Rejected(val reason: ArcLocalMergePolicy.Reason) : Outcome
        data class Ready(
            val merged: MediaSource,
            val original: MediaSource,
            val mime: String,
            val channels: Int,
            val durationUs: Long
        ) : Outcome
    }

    private data class Probe(
        val videoTracks: Int,
        val audioTracks: Int,
        val videoUs: Long,
        val audioUs: Long,
        val language: String?,
        val audioMime: String,
        val channels: Int,
        val decoder: Boolean,
        val drm: Boolean
    )

    internal fun readableDocument(context: Context, uri: Uri): Boolean =
        uri.scheme == "content" && uri.authority != null && uri.fragment == null &&
            uri.encodedQuery == null && uri.userInfo == null &&
            DocumentsContract.isDocumentUri(context, uri) &&
            context.checkUriPermission(
                uri, Process.myPid(), Process.myUid(), Intent.FLAG_GRANT_READ_URI_PERMISSION
            ) == PackageManager.PERMISSION_GRANTED

    private fun formatDuration(format: MediaFormat): Long =
        if (format.containsKey(MediaFormat.KEY_DURATION)) format.getLong(MediaFormat.KEY_DURATION) else -1L

    private fun probe(context: Context, uri: Uri, checkDecoder: Boolean): Probe {
        val extractor = MediaExtractor()
        try {
            extractor.setDataSource(context, uri, null)
            var videos = 0
            var audios = 0
            var videoUs = -1L
            var audioUs = -1L
            var language: String? = null
            var audioMime = ""
            var channels = 0
            var decoder = false
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/")) {
                    videos++
                    videoUs = formatDuration(format)
                } else if (mime.startsWith("audio/")) {
                    audios++
                    if (audios == 1) {
                        audioUs = formatDuration(format)
                        language = if (format.containsKey(MediaFormat.KEY_LANGUAGE)) format.getString(MediaFormat.KEY_LANGUAGE) else null
                        audioMime = mime
                        channels = if (format.containsKey(MediaFormat.KEY_CHANNEL_COUNT))
                            format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) else 0
                        decoder = channels in 1..8 && (!checkDecoder || mime == "audio/raw" ||
                            MediaCodecList(MediaCodecList.REGULAR_CODECS).findDecoderForFormat(format) != null)
                    }
                }
            }
            return Probe(videos, audios, videoUs, audioUs, language, audioMime, channels, decoder, extractor.drmInitData != null)
        } finally {
            extractor.release()
        }
    }

    internal fun progressiveDocument(context: Context, uri: Uri, video: Boolean): Boolean {
        // A document with unknown, playlist or adaptive MIME is not a progressive candidate.
        val mime = context.contentResolver.getType(uri)?.lowercase(java.util.Locale.ROOT) ?: return false
        return if (video) mime in setOf("video/mp4", "video/x-matroska", "video/webm")
        else mime in setOf("audio/mp4", "audio/x-m4a", "audio/aac", "audio/mpeg",
            "audio/wav", "audio/x-wav", "audio/flac", "audio/ogg",
            "audio/ac3", "audio/eac3", "audio/vnd.dts", "audio/vnd.dts.hd", "audio/x-matroska")
    }

    internal const val LOCAL_TYPE = "arc-local"
    internal fun localVideoSource(context: Context, uri: Uri): MediaSource {
        require(readableDocument(context, uri) && progressiveDocument(context, uri, true))
        return ProgressiveMediaSource.Factory(DataSource.Factory { ContentDataSource(context.applicationContext) })
            .createMediaSource(MediaItem.fromUri(uri))
    }

    /** Only persistent, unchanged documents can be automatically restored after exit. */
    internal fun fingerprint(context: Context, uri: Uri): String? {
        if (!readableDocument(context, uri) || context.contentResolver.persistedUriPermissions.none {
                it.uri == uri && it.isReadPermission
            }) return null
        return runCatching {
            val columns = arrayOf(DocumentsContract.Document.COLUMN_SIZE, DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            context.contentResolver.query(uri, columns, null, null, null)?.use { c ->
                if (!c.moveToFirst() || c.isNull(0) || c.isNull(1) || c.getLong(0) <= 0 || c.getLong(1) <= 0) null
                else "${c.getLong(0)}:${c.getLong(1)}"
            }
        }.getOrNull()
    }

    internal suspend fun verifyPrimary(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            if (!readableDocument(context, uri) || !progressiveDocument(context, uri, true)) return@withContext false
            val facts = probe(context, uri, false)
            facts.videoTracks == 1 && facts.audioTracks >= 1 && !facts.drm && facts.videoUs > 0L
        } catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { false }
    }

    suspend fun prepare(context: Context, primary: Uri, audio: Uri): Outcome = withContext(Dispatchers.IO) {
        val app = context.applicationContext
        try {
            if (!readableDocument(app, primary) || !readableDocument(app, audio))
                return@withContext Outcome.Rejected(ArcLocalMergePolicy.Reason.NOT_AUTHORIZED_DOCUMENT)
            if (primary == audio)
                return@withContext Outcome.Rejected(ArcLocalMergePolicy.Reason.SAME_DOCUMENT)
            if (!progressiveDocument(app, primary, true) || !progressiveDocument(app, audio, false))
                return@withContext Outcome.Rejected(ArcLocalMergePolicy.Reason.UNSUPPORTED_MEDIA)
            val video = probe(app, primary, false)
            val external = probe(app, audio, true)
            val reason = ArcLocalMergePolicy.evaluate(
                readableDocument(app, primary) && readableDocument(app, audio),
                false, video.drm || external.drm,
                video.videoTracks, video.audioTracks, external.videoTracks, external.audioTracks,
                external.language, video.videoUs, external.audioUs, external.decoder, true
            )
            if (reason != ArcLocalMergePolicy.Reason.READY) return@withContext Outcome.Rejected(reason)

            // ContentDataSource only; re-opening a revoked grant fails normally instead of bypassing it.
            fun source(uri: Uri): MediaSource = ProgressiveMediaSource.Factory(
                DataSource.Factory { ContentDataSource(app) }
            ).createMediaSource(MediaItem.fromUri(uri))
            val merged = MergingMediaSource(
                false, false,
                FilteringMediaSource(source(primary), setOf(C.TRACK_TYPE_VIDEO, C.TRACK_TYPE_TEXT)),
                FilteringMediaSource(source(audio), C.TRACK_TYPE_AUDIO)
            )
            // Separate original source for a future controlled rollback, not a shared live instance.
            Outcome.Ready(merged, source(primary), external.audioMime, external.channels, external.audioUs)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Reject without exposing URI, identity, provider or exception message.
            Outcome.Rejected(ArcLocalMergePolicy.Reason.PREFLIGHT_FAILED)
        }
    }
}
