package com.nuvio.tv.ui.screens.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.os.SystemClock
import kotlinx.coroutines.async
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest
import com.nuvio.tv.core.health.ArcCandidateHealth

/** An experimental opt-in, per authorized local document; no plugin, network or account lookup. */
@androidx.annotation.OptIn(UnstableApi::class)
internal class ArcTvLocalAudioSession(private val owner: PlayerRuntimeController) {
    private val ctx get() = owner.context.applicationContext
    private val prefs get() = ctx.getSharedPreferences("arc_tv_local_audio_v1_${owner.profileId}", Context.MODE_PRIVATE)
    private val policy = ArcTvLocalAudioPolicy.Session()
    private var primary: Uri? = null
    private var external: Uri? = null
    private var readyCandidate: AuthorizedLocalMergedSource.Outcome.Ready? = null
    private var attachedPlayer: ExoPlayer? by mutableStateOf(null)
    private var durationUs = 0L
    private var primaryStamp: String? = null
    private var externalStamp: String? = null
    private var auto: Job? = null
    private var budget: ArcSyncBudget? = null
    private var watchdog: Job? = null
    private var candidatePending = false
    private var lastDiagnostic by mutableStateOf("")
    private var lastFailedVideo: Uri? = null
    private var lastFailedAudio: Uri? = null
    private var lastHealthKey: String? = null
    var healthSummary by mutableStateOf("")
        private set
    private fun healthKey(video: Uri, audio: Uri, v: String, a: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(listOf(key(video), key(audio), v, a).joinToString("|").toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    private fun health(k: String): ArcCandidateHealth.Record {
        val state = runCatching {
            ArcCandidateHealth.State.valueOf(prefs.getString("health_state_$k", "UNVERIFIED") ?: "UNVERIFIED")
        }.getOrDefault(ArcCandidateHealth.State.UNVERIFIED)
        val until = prefs.getLong("health_until_$k", 0L)
            .coerceAtMost(System.currentTimeMillis() + ArcCandidateHealth.COOLDOWN_MS)
        return ArcCandidateHealth.Record(state, prefs.getInt("health_count_$k", 0), until)
    }
    private fun rememberFailure(video: Uri, audio: Uri, state: ArcCandidateHealth.State) {
        if (state == ArcCandidateHealth.State.UNVERIFIED) return
        val v = primaryStamp ?: return
        val a = externalStamp ?: return
        val k = healthKey(video, audio, v, a)
        val r = ArcCandidateHealth.failure(health(k), state, System.currentTimeMillis())
        prefs.edit().putString("health_state_$k", r.state.name)
            .putInt("health_count_$k", r.failures).putLong("health_until_$k", r.until).apply()
        lastFailedVideo = video
        lastFailedAudio = audio
        lastHealthKey = k
        healthSummary = when (r.state) {
            ArcCandidateHealth.State.PERMISSION -> "İzin gerekli · otomatik deneme yok"
            ArcCandidateHealth.State.UNSUPPORTED -> "Desteklenmeyen biçim · ${r.failures}/2"
            else -> "Geçici hata · ${r.failures}/2"
        } + if (r.until > System.currentTimeMillis()) " · 15 dk otomatik bekleme" else ""
    }
    fun canRetryHealth(): Boolean = local() && !busy &&
        lastFailedVideo?.toString() == owner.currentStreamUrl && lastFailedAudio != null
    fun retryHealth() {
        if (!canRetryHealth()) return
        // Explicit user action still goes through the document grant and full prepare checks.
        choose(lastFailedAudio)
    }
    fun confirmHealthWorking() {
        if (!canRetryHealth() || !policy.active() || external != lastFailedAudio ||
            attachedPlayer?.isPlaying != true) return
        val k = lastHealthKey ?: return
        prefs.edit().putString("health_state_$k", ArcCandidateHealth.State.WORKING.name)
            .remove("health_count_$k").remove("health_until_$k").apply()
        healthSummary = "Kullanıcı tarafından çalışıyor olarak doğrulandı"
    }
    fun undoHealth() {
        if (!canRetryHealth()) return
        val k = lastHealthKey ?: return
        prefs.edit().remove("health_state_$k").remove("health_count_$k").remove("health_until_$k").apply()
        healthSummary = "Bekleme kaldırıldı · izin ve biçim yeniden doğrulanacak"
    }
    private var timing by mutableStateOf("")

    private fun now() = SystemClock.elapsedRealtime()
    fun engineLabel(player: ExoPlayer?): String? {
        if (!modeSelected || player == null || attachedPlayer !== player || !matches(player)) return null
        return if (confirmedToken == policy.generation() && policy.active()) "ExoPlayer · deneysel MediaSource (birleşik)"
            else "ExoPlayer · deneysel MediaSource (harici iz hazırlanıyor)"
    }
    fun diagnosticReport(): String = listOf(
        "Hesaplanan ses kayması: ${policy.delayMs()} ms", timing, lastDiagnostic
    ).filter { it.isNotBlank() }.joinToString("\n")

    private fun finishBudget(end: ArcSyncBudget.End) {
        budget?.let { it.finish(end, now()); timing = it.report(now()) }
        watchdog?.cancel()
    }
    private fun startBudget(): ArcSyncBudget {
        finishBudget(ArcSyncBudget.End.CANCELLED)
        auto?.cancel()
        val current = ArcSyncBudget(now())
        budget = current
        timing = current.report(now())
        watchdog = owner.scope.launch {
            while (budget === current && current.running(now())) {
                timing = current.report(now())
                delay(minOf(250L, current.remaining(now())).coerceAtLeast(1L))
            }
            if (budget !== current || current.end() != ArcSyncBudget.End.TIMEOUT) return@launch
            timing = current.report(now())
            auto?.cancel()
            action?.cancel()
            busy = false
            if (candidatePending) {
                ++operation
                candidatePending = false
                if (policy.requested() && !policy.active() && modeSelected) {
                    val p = owner._exoPlayer
                    if (p != null && attachedPlayer === p) rollback(p, "60 sn işlem sınırı")
                    else disable("60 sn işlem sınırı · orijinal ses")
                } else status = "60 sn işlem sınırı · mevcut ses ve ayar korundu"
            } else status = "60 sn işlem sınırı · mevcut ses ve ayar korundu"
        }
        return current
    }
    // Await with an independent job: a blocked platform call cannot hold up the deadline
    // or deliver a late result. The OS may still need time to release its IO/codec.
    private suspend fun <T> within(current: ArcSyncBudget, block: suspend () -> T): T? {
        val remaining = current.remaining(now())
        if (remaining == 0L) return null
        val job = owner.scope.async { block() }
        return try { withTimeoutOrNull(remaining) { job.await() } }
        finally { job.cancel() }
    }
    private var action: Job? = null
    private var operation = 0L
    private var pendingRestore = true
    private var loadEvidence: Pair<Throwable, String>? = null
    private var attemptedSelection = false
    private var confirmedToken by mutableStateOf(-1L)

    var status by mutableStateOf("Deneysel motor kapalı")
        private set
    var busy by mutableStateOf(false)
        private set
    var modeSelected by mutableStateOf(false)
        private set

    fun local(url: String = owner.currentStreamUrl): Boolean =
        owner.contentType == AuthorizedLocalMergedSource.LOCAL_TYPE &&
            Uri.parse(url).scheme == "content" && owner.currentClearKeys == null &&
            owner.currentHeaders.isEmpty()

    private fun key(uri: Uri): String = MessageDigest.getInstance("SHA-256")
        .digest(uri.toString().toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
    private suspend fun fingerprint(uri: Uri) = withContext(Dispatchers.IO) {
        AuthorizedLocalMergedSource.fingerprint(ctx, uri)
    }
    private fun matches(player: ExoPlayer): Boolean =
        owner._exoPlayer === player && local() && primary?.toString() == owner.currentStreamUrl &&
            !owner.isReleasingPlayer

    private fun grant(uri: Uri): Boolean {
        if (!AuthorizedLocalMergedSource.readableDocument(ctx, uri)) return false
        runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        return AuthorizedLocalMergedSource.readableDocument(ctx, uri)
    }

    fun choose(uri: Uri?) {
        if (uri == null || !local()) return
        if (!grant(uri)) { status = "Yerel ses izni yok"; return }
        action?.cancel()
        val request = ++operation
        val current = startBudget()
        candidatePending = true
        val video = Uri.parse(owner.currentStreamUrl)
        busy = true
        status = "Yerel ses doğrulanıyor"
        action = owner.scope.launch {
            var handedOff = false
            try {
                // The system picker may pause/release the player. Wait for the same document to resume.
                val player = withTimeoutOrNull(20_000L) {
                    var found: ExoPlayer? = null
                    while (found == null && request == operation && owner.currentStreamUrl == video.toString()) {
                        found = owner._exoPlayer?.takeIf {
                            !owner.isInBackground && !owner.isReleasingPlayer && it.playbackState == Player.STATE_READY
                        }
                        if (found == null) delay(100L)
                    }
                    found
                }
                if (player == null || request != operation) {
                    if (request == operation) status = "Oturum hazır değil; tekrar seçin"
                    return@launch
                }
                val candidate = within(current) { AuthorizedLocalMergedSource.prepare(ctx, video, uri) }
                if (!current.running(now()) || candidate == null) return@launch
                if (request != operation || owner._exoPlayer !== player || owner.currentStreamUrl != video.toString() ||
                    owner.isInBackground || owner.isReleasingPlayer) return@launch
                if (candidate is AuthorizedLocalMergedSource.Outcome.Rejected) {
                    status = "Ses eklenmedi: ${candidate.reason.name}"
                    return@launch
                }
                val ready = candidate as AuthorizedLocalMergedSource.Outcome.Ready
                auto?.cancel()
                pendingRestore = false
                clearRecord(video)
                primary = video
                external = uri
                readyCandidate = ready
                policy.request(0, false)
                current.phase(ArcSyncBudget.Phase.BUFFER, now())
                modeSelected = true
                status = "MediaSource hazırlanıyor"
                handedOff = true
                restart(player)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { if (request == operation) status = "Yerel ses doğrulanamadı" }
            finally {
                if (request == operation) {
                    busy = false
                    if (!handedOff && current.running(now())) {
                        candidatePending = false
                        finishBudget(ArcSyncBudget.End.CANCELLED)
                    }
                }
            }
        }
    }

    /** Called by normal ExoPlayer initialization, including lifecycle rebuilds. */
    suspend fun sourceFor(player: ExoPlayer, url: String): MediaSource? {
        if (!local(url)) return null
        val video = Uri.parse(url)
        val verifying = budget?.takeIf { it.running(now()) }
        val verified = if (verifying != null) within(verifying) { AuthorizedLocalMergedSource.verifyPrimary(ctx, video) }
            else AuthorizedLocalMergedSource.verifyPrimary(ctx, video)
        check(verified == true) { "Invalid or timed-out authorized local video" }
        if (primary != video) {
            auto?.cancel()
            finishBudget(ArcSyncBudget.End.CANCELLED)
            budget = null
            candidatePending = false
            policy.stop(policy.generation())
            primary = video
            external = null
            readyCandidate = null
            modeSelected = false
            pendingRestore = true
        }
        val preparing = budget?.takeIf { it.running(now()) }
        primaryStamp = if (preparing != null) within(preparing) { fingerprint(video) } else fingerprint(video)
        if (pendingRestore) {
            pendingRestore = false
            if (prefs.contains("audio_${key(video)}")) {
                val current = startBudget()
                candidatePending = true
                within(current) { restore(video) }
                if (!policy.requested()) {
                    candidatePending = false
                    finishBudget(ArcSyncBudget.End.CANCELLED)
                }
            }
        }
        val audio = external
        if (policy.requested() && audio != null) {
            val current = readyCandidate.also { readyCandidate = null }
            val candidate = if (current != null &&
                AuthorizedLocalMergedSource.readableDocument(ctx, video) &&
                AuthorizedLocalMergedSource.readableDocument(ctx, audio)) current
            else {
                val activeBudget = budget?.takeIf { it.running(now()) }
                if (activeBudget != null) within(activeBudget) { AuthorizedLocalMergedSource.prepare(ctx, video, audio) }
                else AuthorizedLocalMergedSource.prepare(ctx, video, audio)
            }
            if (candidate is AuthorizedLocalMergedSource.Outcome.Ready) {
                // New MediaPeriods for every rebuild; keep user's delay but require track confirmation again.
                auto?.cancel()
                policy.request(policy.delayMs(), policy.manual())
                val activeBudget = budget?.takeIf { it.running(now()) }
                externalStamp = if (activeBudget != null) within(activeBudget) { fingerprint(audio) } else fingerprint(audio)
                if (!policy.requested()) return AudioDelayMediaSource(
                    AuthorizedLocalMergedSource.localVideoSource(ctx, video), owner.audioDelayUs::get)
                activeBudget?.phase(ArcSyncBudget.Phase.BUFFER, now())
                durationUs = candidate.durationUs
                attachedPlayer = player
                loadEvidence = null
                attemptedSelection = false
                confirmedToken = -1L
                owner.applyEffectiveAudioDelay()
                return AudioDelayMediaSource(candidate.merged, owner.audioDelayUs::get)
            }
            disable("Yerel ses doğrulanamadı; orijinal ses")
        }
        attachedPlayer = null
        owner.applyEffectiveAudioDelay()
        return AudioDelayMediaSource(AuthorizedLocalMergedSource.localVideoSource(ctx, video), owner.audioDelayUs::get)
    }

    fun delayOverride(): Int? = policy.delayMs().takeIf { local() && policy.requested() }

    // Existing normal audio adjustment panel calls this before device-delay persistence.
    fun manual(ms: Int): Boolean {
        if (!local() || !policy.requested()) return false
        if (policy.manual(policy.generation(), ms)) {
            if (busy) { ++operation; action?.cancel(); busy = false; candidatePending = false }
            auto?.cancel()
            if (policy.active()) finishBudget(ArcSyncBudget.End.MANUAL)
            owner.applyEffectiveAudioDelay()
            status = if (policy.active()) "Manuel: ${policy.delayMs()} ms (harici ses korunuyor)"
                else "Manuel: ${policy.delayMs()} ms · harici iz hazır olduğunda uygulanacak"
            persist()
            // Flush already timestamped samples; preserve play intent and the same source.
            attachedPlayer?.takeIf { matches(it) && policy.active() && it.isCurrentMediaItemSeekable }?.let {
                runCatching { it.seekTo(it.currentPosition.coerceAtLeast(0L)) }
            }
        }
        return true
    }

    fun tracks(player: ExoPlayer, tracks: Tracks): Boolean {
        if (attachedPlayer !== player || !matches(player) || !policy.requested() || tracks.groups.isEmpty()) return false
        val groups = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        val available = groups.sumOf { it.length }
        if (available != 1 || groups.size != 1 || !groups[0].isTrackSupported(0)) {
            rollback(player, "Birleşik kaynak: tek desteklenen harici ses doğrulanamadı")
            return true
        }
        val group = groups.single()
        if (!attemptedSelection) {
            attemptedSelection = true
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0)).build()
        }
        return player.playbackState == Player.STATE_READY && ready(player)
    }

    fun ready(player: ExoPlayer): Boolean {
        if (attachedPlayer !== player || !matches(player) || !policy.requested()) return false
        val token = policy.generation()
        val groups = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
        val available = groups.sumOf { it.length }
        val selected = groups.sumOf { g -> (0 until g.length).count { g.isTrackSelected(it) } }
        if (groups.size != 1 || available != 1 || !groups[0].isTrackSupported(0) || !policy.confirm(token, available, selected)) {
            rollback(player, "Birleşik kaynak: harici ses seçilemedi")
            return true
        }
        if (confirmedToken == token) return false
        confirmedToken = token
        candidatePending = false
        status = "Harici iz seçildi · ${policy.delayMs()} ms (cihaz çıktısı doğrulanmadı)"
        persist()
        if (policy.manual()) finishBudget(ArcSyncBudget.End.MANUAL)
        else if (budget?.running(now()) == true) measure()
        return false
    }

    fun measure(explicit: Boolean = false) {
        val player = attachedPlayer ?: return
        val video = primary ?: return
        val audio = external ?: return
        if (!matches(player) || !policy.active()) return
        val token = policy.generation()
        if (explicit) {
            if (candidatePending || auto?.isActive == true) return
            policy.allowAuto(token)
            startBudget()
        }
        if (policy.manual() || auto?.isActive == true) return
        val current = budget ?: return
        if (!current.beginAnalysis(now())) return
        val position = player.currentPosition
        status = "Otomatik gecikme ölçülüyor"
        auto = owner.scope.launch {
            val result = try {
                within(current) { ArcLocalAudioMeasure.estimate(ctx, video, audio, position, durationUs, current.deadline()) }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { null }
            if (budget !== current || !current.running(now()) || !matches(player) ||
                owner.isInBackground || !policy.current(token) || policy.manual()) return@launch
            if (policy.measured(token, result)) {
                current.phase(ArcSyncBudget.Phase.APPLY, now())
                owner.applyEffectiveAudioDelay()
                persist()
                if (player.isCurrentMediaItemSeekable) runCatching { player.seekTo(player.currentPosition.coerceAtLeast(0L)) }
                finishBudget(ArcSyncBudget.End.SUCCESS)
                status = "Hesaplanan ses kayması: ${policy.delayMs()} ms · cihazda kontrol edin"
            } else {
                finishBudget(ArcSyncBudget.End.NO_MATCH)
                status = "Güvenilir ölçüm yok; mevcut ses ve gecikme korundu"
            }
        }
    }

    fun original() {
        ++operation
        action?.cancel()
        busy = false
        val player = owner._exoPlayer
        disable("Orijinal ses seçildi")
        if (player != null && local() && !owner.isReleasingPlayer && !owner.isInBackground) restart(player)
    }

    private fun restart(player: ExoPlayer) {
        val pos = ArcTvLocalAudioPolicy.resumePosition(player.currentPosition, player.duration)
        val paused = !player.playWhenReady
        owner.initializePlayer(owner.currentStreamUrl, owner.currentHeaders,
            startPaused = paused, startPositionMs = pos, allowEngineFailover = false)
    }

    fun loadError(player: ExoPlayer, uri: Uri, error: Throwable) {
        if (attachedPlayer !== player || !matches(player)) return
        val source = when (uri) { primary -> "video"; external -> "harici ses"; else -> "birleşik kaynak" }
        loadEvidence = error to source
    }

    /** Fatal parser/renderer error: report only a provable child, otherwise merged/unknown. */
    fun error(player: ExoPlayer, error: PlaybackException): Boolean {
        if (!local() || owner._exoPlayer !== player || owner.isReleasingPlayer) return false
        if (attachedPlayer !== player || !policy.requested()) {
            lastDiagnostic = "video · " + ArcSyncDiagnostics.error(player, error, "video")
            Log.w("ArcLocalAudio", lastDiagnostic)
            return false
        }
        val mime = (error as? ExoPlaybackException)?.rendererFormat?.sampleMimeType
        val evidence = loadEvidence
        val known = if (evidence == null) null else generateSequence<Throwable>(error) { it.cause }
            .take(8).firstOrNull { it === evidence.first }?.let { evidence.second }
        val source = ArcTvLocalAudioPolicy.failureSource(true, known, mime)
        val role = when (source) {
            "video" -> "video"
            "harici ses" -> "external-audio"
            else -> "merged"
        }
        // Attribute health only to a proven child, not to the whole provider or merged ambiguity.
        if (role == "external-audio") {
            val video = primary
            val audio = external
            if (video != null && audio != null)
                rememberFailure(video, audio, ArcCandidateHealth.classify(error.errorCode, ArcSyncDiagnostics.httpStatus(error)))
        }
        val report = "$source · " + ArcSyncDiagnostics.error(player, error, role)
        lastDiagnostic = report
        Log.w("ArcLocalAudio", report)
        if (owner.isInBackground) {
            disable("$report · orijinal ses")
            return false
        }
        rollback(player, report)
        return true
    }

    private fun rollback(player: ExoPlayer, reason: String) {
        if (!policy.requested() || attachedPlayer !== player) return
        val url = owner.currentStreamUrl
        disable("$reason · orijinal sese dönülüyor")
        owner.scope.launch {
            if (owner._exoPlayer === player && owner.currentStreamUrl == url && !owner.isReleasingPlayer &&
                !owner.isInBackground && !policy.requested()) restart(player)
        }
    }

    private fun disable(message: String) {
        auto?.cancel()
        candidatePending = false
        finishBudget(ArcSyncBudget.End.CANCELLED)
        primary?.let(::clearRecord)
        policy.stop(policy.generation())
        external = null
        readyCandidate = null
        attachedPlayer = null
        externalStamp = null
        modeSelected = false
        pendingRestore = false
        status = message
        owner.applyEffectiveAudioDelay()
    }

    fun saveProgress() {
        if (!local()) return
        val player = owner._exoPlayer ?: return
        if (player.duration <= 0L || player.currentPosition < 0L) return
        val video = Uri.parse(owner.currentStreamUrl)
        val stamp = primaryStamp?.takeIf { primary == video } ?: return
        val k = key(video)
        val position = if (player.playbackState == Player.STATE_ENDED) 0L else player.currentPosition
        prefs.edit().putString("video_$k", stamp).putLong("position_$k", position).apply()
    }

    suspend fun savedPosition(url: String): Long? {
        if (!local(url)) return null
        val video = Uri.parse(url)
        val stamp = fingerprint(video) ?: return null
        val k = key(video)
        return prefs.getLong("position_$k", 0L).takeIf { prefs.getString("video_$k", null) == stamp && it > 0L }
    }

    private fun persist() {
        if (!policy.active()) return
        val video = primary ?: return
        val audio = external ?: return
        val v = primaryStamp ?: return
        val a = externalStamp ?: return
        val k = key(video)
        prefs.edit().putString("pairVideo_$k", v).putString("pairAudio_$k", a)
            .putString("audio_$k", audio.toString()).putInt("delay_$k", policy.delayMs())
            .putBoolean("manual_$k", policy.manual()).apply()
    }

    private suspend fun restore(video: Uri) {
        val current = budget ?: return
        val k = key(video)
        val audio = prefs.getString("audio_$k", null)?.let(Uri::parse) ?: return
        val v = fingerprint(video)
        val a = fingerprint(audio)
        if (budget !== current || !current.running(now())) return
        if (v == null || a == null || v != prefs.getString("pairVideo_$k", null) ||
            a != prefs.getString("pairAudio_$k", null)) {
            clearRecord(video)
            return
        }
        val kHealth = healthKey(video, audio, v, a)
        if (!ArcCandidateHealth.canAuto(health(kHealth), System.currentTimeMillis(), true)) {
            lastFailedVideo = video
            lastFailedAudio = audio
            lastHealthKey = kHealth
            healthSummary = "Yerel aday geçici olarak otomatik seçim dışında · yeniden dene veya geri al"
            return
        }
        external = audio
        policy.request(prefs.getInt("delay_$k", 0), prefs.getBoolean("manual_$k", false))
        modeSelected = true
        status = "Yerel ses yeniden doğrulanıyor"
    }

    private fun clearRecord(video: Uri) {
        val k = key(video)
        prefs.edit().remove("pairVideo_$k").remove("pairAudio_$k").remove("audio_$k")
            .remove("delay_$k").remove("manual_$k").apply()
    }
}
