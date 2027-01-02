package com.nuvio.tv.ui.screens.player

import androidx.media3.common.Format
import androidx.media3.datasource.HttpDataSource
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.ExoPlayer
import com.nuvio.tv.core.health.ArcCandidateHealth

/** Safe diagnostic fields only: no URL, exception message, request headers or credentials. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal object ArcSyncDiagnostics {
    private fun safe(value: String?): String =
        value?.takeIf { it.length <= 120 && it.all { ch -> ch.isLetterOrDigit() && ch.code < 128 || ch in "/._-+, " } } ?: "bilinmiyor"

    private fun describe(f: Format) = "container=${safe(f.containerMimeType)} sample=${safe(f.sampleMimeType)} codec=${safe(f.codecs)} channels=${f.channelCount}"

    fun httpStatus(error: Throwable): Int? =
        generateSequence(error) { it.cause }.take(12)
            .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
            .map { it.responseCode }.firstOrNull { it in 100..599 }

    private fun stage(e: PlaybackException, http: Int?): String = when {
        http != null -> "http"
        e.errorCode in 2000..2999 -> "io"
        e.errorCode == 3002 || e.errorCode == 3004 -> "manifest"
        e.errorCode == 3001 || e.errorCode == 3003 -> "container/extractor"
        e.errorCode in 4000..4999 -> "decoder"
        e.errorCode in 5000..5999 -> "audio-output"
        else -> "unknown"
    }

    fun error(player: ExoPlayer, e: PlaybackException, role: String = "unknown"): String {
        val chain = generateSequence<Throwable>(e) { it.cause }.take(12).joinToString(" > ") { it.javaClass.name }
        val renderer = (e as? ExoPlaybackException)?.rendererFormat
        val selected = player.currentTracks.groups.flatMap { group ->
            (0 until group.length).filter { group.isTrackSelected(it) }.map { group.getTrackFormat(it) }
        }
        val facts = (listOfNotNull(renderer) + selected).distinct().take(6).joinToString(" | ") { describe(it) }
        val http = httpStatus(e)
        val safeRole = if (role in setOf("video", "external-audio", "merged", "unknown")) role else "unknown"
        val kind = ArcCandidateHealth.failureKind(e.errorCode, http)
        return "role=$safeRole kind=${kind.name} stage=${stage(e, http)} http=${http ?: "unknown"} code=${e.errorCode} name=${e.errorCodeName} chain=$chain · ${facts.ifBlank { "container=bilinmiyor sample=bilinmiyor codec=bilinmiyor" }}"
    }

    fun engine(owner: PlayerRuntimeController): String {
        val merged = owner.arcLocalAudio.engineLabel(owner._exoPlayer)
        return when {
        owner.isUsingMpvEngine() -> "MPV"
        owner._exoPlayer == null -> "Oynatıcı hazır değil"
        merged != null -> merged
        owner.arcDubLab.externalActive() -> "ExoPlayer · iki oynatıcı (harici ses)"
        else -> "ExoPlayer · normal (${owner.currentInternalPlayerEngine.name})"
        }
    }
}
