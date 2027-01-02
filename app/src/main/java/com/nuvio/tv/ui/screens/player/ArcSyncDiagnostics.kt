package com.nuvio.tv.ui.screens.player

import androidx.media3.common.Format
import androidx.media3.common.PlaybackException
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.ExoPlayer

/** Safe diagnostic fields only: no URL, exception message, request headers or credentials. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal object ArcSyncDiagnostics {
    private fun safe(value: String?): String =
        value?.takeIf { it.length <= 120 && it.all { ch -> ch.isLetterOrDigit() && ch.code < 128 || ch in "/._-+, " } } ?: "bilinmiyor"

    private fun describe(f: Format) = "container=${safe(f.containerMimeType)} sample=${safe(f.sampleMimeType)} codec=${safe(f.codecs)} channels=${f.channelCount}"

    fun error(player: ExoPlayer, e: PlaybackException): String {
        val chain = generateSequence<Throwable>(e) { it.cause }.take(12).joinToString(" > ") { it.javaClass.name }
        val renderer = (e as? ExoPlaybackException)?.rendererFormat
        val selected = player.currentTracks.groups.flatMap { group ->
            (0 until group.length).filter { group.isTrackSelected(it) }.map { group.getTrackFormat(it) }
        }
        val facts = (listOfNotNull(renderer) + selected).distinct().take(6).joinToString(" | ") { describe(it) }
        return "code=${e.errorCode} name=${e.errorCodeName} chain=$chain · ${facts.ifBlank { "container=bilinmiyor sample=bilinmiyor codec=bilinmiyor" }}"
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
