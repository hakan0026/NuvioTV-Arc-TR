package com.nuvio.tv.ui.screens.player

import android.content.Context
import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlin.math.ln

/** Bounded, local-only PCM envelope measurement; never retains or exports PCM. */
internal object ArcLocalAudioMeasure {
    private const val BINS = 900
    private const val BIN_US = 20_000L

    suspend fun estimate(context: Context, video: Uri, audio: Uri, positionMs: Long, durationUs: Long, deadline: Long): Int? =
        withContext(Dispatchers.IO) {
            if (!AuthorizedLocalMergedSource.readableDocument(context, video) ||
                !AuthorizedLocalMergedSource.readableDocument(context, audio) ||
                durationUs < BINS * BIN_US) return@withContext null
            val start = (positionMs.coerceAtLeast(0L) * 1000L - 3_000_000L)
                .coerceIn(0L, durationUs - BINS * BIN_US)
            if (SystemClock.elapsedRealtime() >= deadline) return@withContext null
            val a = envelope(context, video, start, deadline) ?: return@withContext null
            val b = envelope(context, audio, start, deadline) ?: return@withContext null
            ArcTvLocalAudioPolicy.estimate(a, b)
        }

    private suspend fun envelope(context: Context, uri: Uri, start: Long, deadline: Long): DoubleArray? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            if (!AuthorizedLocalMergedSource.readableDocument(context, uri)) return null
            extractor.setDataSource(context, uri, null)
            if (extractor.drmInitData != null) return null
            val index = (0 until extractor.trackCount).firstOrNull {
                extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: return null
            val format = extractor.getTrackFormat(index)
            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            extractor.selectTrack(index)
            extractor.seekTo(start, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            val decoder = MediaCodec.createDecoderByType(mime)
            codec = decoder
            decoder.configure(format, null, null, 0)
            decoder.start()
            val sum = DoubleArray(BINS)
            val count = IntArray(BINS)
            var fedEos = false
            var outEos = false
            var outputRate = 0
            var channels = 0
            var encoding = AudioFormat.ENCODING_PCM_16BIT
            val end = start + BINS * BIN_US
            val info = MediaCodec.BufferInfo()
            while (!outEos && SystemClock.elapsedRealtime() < deadline) {
                currentCoroutineContext().ensureActive()
                if (!fedEos) {
                    val i = decoder.dequeueInputBuffer(5_000)
                    if (i >= 0) {
                        val input = decoder.getInputBuffer(i) ?: return null
                        input.clear()
                        val time = extractor.sampleTime
                        val size = if (time < 0 || time >= end+250_000L) -1 else extractor.readSampleData(input, 0)
                        if (size < 0) {
                            decoder.queueInputBuffer(i, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            fedEos = true
                        } else {
                            if (extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_ENCRYPTED != 0) return null
                            decoder.queueInputBuffer(i, 0, size, time, 0)
                            extractor.advance()
                        }
                    }
                }
                val out = decoder.dequeueOutputBuffer(info, 5_000)
                if (out == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    val decoded = decoder.outputFormat
                    outputRate = decoded.getInteger(MediaFormat.KEY_SAMPLE_RATE)
                    channels = decoded.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                    encoding = if (decoded.containsKey(MediaFormat.KEY_PCM_ENCODING))
                        decoded.getInteger(MediaFormat.KEY_PCM_ENCODING) else AudioFormat.ENCODING_PCM_16BIT
                    if (outputRate !in 8000..192000 || channels !in 1..8 ||
                        encoding != AudioFormat.ENCODING_PCM_16BIT) return null
                } else if (out >= 0) {
                    try {
                        if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            if (outputRate <= 0 || channels <= 0) return null
                            val buffer = decoder.getOutputBuffer(out)?.duplicate()?.order(java.nio.ByteOrder.LITTLE_ENDIAN)
                                ?: return null
                            buffer.position(info.offset)
                            buffer.limit(info.offset + info.size)
                            val frames = info.size / (2 * channels)
                            // Sample a fixed subset of frames; use energy across all channels (no phase cancellation).
                            val stride = (outputRate / 4000).coerceAtLeast(1)
                            for (frame in 0 until frames step stride) {
                                val time = info.presentationTimeUs + frame * 1_000_000L / outputRate
                                if (time < start || time >= end) continue
                                val bin = ((time-start)/BIN_US).toInt()
                                var energy = 0.0
                                for (channel in 0 until channels) {
                                    val v = buffer.getShort(info.offset + (frame*channels+channel)*2) / 32768.0
                                    energy += v*v
                                }
                                sum[bin] += energy/channels
                                count[bin]++
                            }
                        }
                        outEos = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                    } finally {
                        decoder.releaseOutputBuffer(out, false)
                    }
                }
            }
            if (!outEos || count.any { it == 0 }) return null
            // Log-energy differences concentrate on matching events, not loudness.
            val result = DoubleArray(BINS) { ln(1e-7 + sum[it]/count[it]) }
            for (i in BINS-1 downTo 1) result[i] -= result[i-1]
            result[0] = 0.0
            return result
        } finally {
            codec?.let { runCatching { it.stop() }; runCatching { it.release() } }
            extractor.release()
        }
    }
}
