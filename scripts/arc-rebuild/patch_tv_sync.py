"""TV-only post-generation sync fixes; the historical recipe remains immutable."""
from pathlib import Path

def patch(player_dir):
    p = player_dir / "ArcDubLab.kt"
    s = p.read_text(encoding="utf-8")
    def once(old, new):
        nonlocal s
        if s.count(old) != 1:
            raise ValueError("TV sync anchor changed: " + old[:100])
        s = s.replace(old,new,1)
    def block(start,end,new):
        nonlocal s
        if s.count(start) != 1 or s.count(end) != 1:
            raise ValueError("TV sync block anchor changed: " + start)
        a = s.index(start)
        b = s.index(end,a+len(start))
        s = s[:a] + new + s[b:]

    once("    private var nextMeasure = 0L", """    private var syncBudget: ArcSyncBudget? = null
    private var syncTiming by androidx.compose.runtime.mutableStateOf("")
    private var safeError by androidx.compose.runtime.mutableStateOf("")
    private var previousManualOffset: Long? = null
    private var lastTimingUpdate = 0L
    fun externalActive() = sound != null && main === owner._exoPlayer
    fun panelDelay(): Int? {
        // Observe the Compose label; offset itself also follows the playback clock.
        if (syncLabel.isEmpty() && !externalActive()) return null
        return offset.toInt().takeIf { externalActive() && !tone && !simulation }
    }
    fun setPanelDelay(ms: Int): Boolean {
        if (!externalActive() || tone || simulation) return false
        changeOffset(ms.toLong() - offset)
        return true
    }
    private fun budgetEnd(end: ArcSyncBudget.End) {
        syncBudget?.let {
            it.finish(end, SystemClock.elapsedRealtime())
            syncTiming = it.report(SystemClock.elapsedRealtime())
        }
    }
    private fun tickBudget(now: Long) {
        val b = syncBudget ?: return
        if (!b.running(now)) {
            if (b.end() == ArcSyncBudget.End.NO_MATCH && !manual && originalMeter.bins.enabled()) {
                cancelMeasure()
                syncLabel = "Güvenilir ölçüm yok · mevcut ses ve ayar korundu"
                syncTiming = b.report(now)
            }
            if (b.end() == ArcSyncBudget.End.TIMEOUT && !manual && !syncLabel.startsWith("60 sn")) {
                cancelMeasure()
                syncLabel = "60 sn işlem sınırı · mevcut ses ve ayar korundu"
                syncTiming = b.report(now)
            }
            return
        }
        if (now - lastTimingUpdate >= 250L) {
            lastTimingUpdate = now
            syncTiming = b.report(now)
        }
    }
    private var nextMeasure = 0L""")
    block("    fun measureAgain() {", "    fun explicitNativeTrack() {", """    fun measureAgain() {
        if (!canMeasure() || sound == null) return note("Önce bir harici ses aç")
        if (analysis?.isActive == true || syncBudget?.running(SystemClock.elapsedRealtime()) == true) return
        manual = false
        detected = false
        syncBudget = ArcSyncBudget(SystemClock.elapsedRealtime())
        if (started) beginMeasure()
        note("Senkron ölçümü başladı")
    }
    private fun beginMeasure() {
        val current = syncBudget ?: return
        val now = SystemClock.elapsedRealtime()
        if (!current.running(now) || manual || !canMeasure() || originalMeter.bins.enabled()) return
        val other = secondMeter ?: return
        originalMeter.bins.clear(true)
        other.bins.clear(true)
        current.phase(ArcSyncBudget.Phase.BUFFER, now)
        nextMeasure = now + 8000L
        syncLabel = "Ortak ses ölçümü · mevcut ayar ${offset} ms"
    }
    private fun measure(now: Long, p: ExoPlayer) {
        val other = secondMeter ?: return
        val current = syncBudget ?: return
        if (manual || !current.running(now) || !originalMeter.bins.enabled() ||
            analysis?.isActive == true || now < nextMeasure ||
            !originalMeter.bins.hasAudio() || !other.bins.hasAudio() || !current.beginAnalysis(now)) return
        val version = syncEpoch
        analysis = owner.scope.launch {
            try {
                val fit = withContext(kotlinx.coroutines.Dispatchers.Default) {
                    ArcAlign.estimateLive(originalMeter.bins, other.bins)
                }
                val movie = main ?: return@launch
                if (version != syncEpoch || manual || syncBudget !== current || !current.running(SystemClock.elapsedRealtime()) ||
                    sound !== p || movie !== owner._exoPlayer || owner.isInBackground ||
                    owner.isReleasingPlayer || !p.isPlaying || !started ||
                    reportKey != owner.currentSourceRequestKey() || stream != owner.currentStreamUrl) return@launch
                if (fit == null) return@launch
                val at = movie.currentPosition
                val lag = fit.atTime(at)
                if (abs(lag) > 600000L || at - lag < 0L ||
                    (p.duration > 0 && at - lag >= p.duration) || !p.isCurrentMediaItemSeekable) return@launch
                current.phase(ArcSyncBudget.Phase.APPLY, SystemClock.elapsedRealtime())
                val difference = lag - offset
                detected = true
                measuredBefore = true
                clockAnchor = at
                anchorDelay = lag
                clockRate = fit.ppm
                offset = lag
                savedForSession = false
                if (abs(difference) > 40L) {
                    clock.reset()
                    alignOnResume = true
                }
                syncLabel = "Hesaplanan ses kayması: ${offset} ms" + if (clockRate == 0) "" else " · Hız düzeltildi"
                audioStatus = "${pluginName ?: "Harici ses"} · ${offset} ms"
                rememberWorking()
                budgetEnd(ArcSyncBudget.End.SUCCESS)
                cancelMeasure()
            } finally {
                if (syncBudget === current && version == syncEpoch && current.running(SystemClock.elapsedRealtime())) {
                    current.miss(SystemClock.elapsedRealtime())
                    nextMeasure = SystemClock.elapsedRealtime() + 3500L
                    if (current.end() == ArcSyncBudget.End.NO_MATCH) {
                        syncLabel = "Güvenilir ölçüm yok · mevcut ses ve ayar korundu"
                        syncTiming = current.report(SystemClock.elapsedRealtime())
                        cancelMeasure()
                    }
                }
            }
        }
    }
""")
    once("        cancelMeasure()\n        secondMeter = null", """        budgetEnd(ArcSyncBudget.End.CANCELLED)
        syncBudget = null
        previousManualOffset = null
        cancelMeasure()
        secondMeter = null""")
    once("            if (canMeasure() && started && !manual) beginMeasure()", """                // Invalidate an in-flight sample across a seek, never restart its budget.
                val b = syncBudget
                val now = SystemClock.elapsedRealtime()
                if (b != null && b.running(now) && !manual && canMeasure()) {
                    if (analysis?.isActive == true) b.miss(now)
                    cancelMeasure()
                    beginMeasure()
                }""")
    once('        cancelMeasure()\n        syncLabel = "Elle kaydedildi', '        cancelMeasure()\n        budgetEnd(ArcSyncBudget.End.MANUAL)\n        syncLabel = "Elle kaydedildi')
    block("    fun changeOffset(step: Long) {","    fun stop(message:", """    fun changeOffset(step: Long) {
        val p = sound ?: return note("Önce bir harici ses başlat")
        val movie = main ?: return
        if (tone || simulation || movie !== owner._exoPlayer) return
        val requested = (offset + step).coerceIn(-600000L, 600000L)
        val desired = movie.currentPosition - requested
        // Do not release or replace a valid audio player just to adjust its clock.
        if (p.playbackState == Player.STATE_READY && !p.isCurrentMediaItemSeekable ||
            p.duration > 0L && desired >= p.duration) return note("Bu konuma ses kaydırılamıyor · mevcut ayar korundu")
        cancelMeasure()
        budgetEnd(ArcSyncBudget.End.MANUAL)
        manual = true
        clockRate = 0
        if (previousManualOffset == null) previousManualOffset = offset
        offset = requested
        syncLabel = "Manuel ses kayması: ${offset} ms"
        savedForSession = false
        clock.reset()
        alignOnResume = true
        lastSeek = 0L
        if (started && pluginName != null) audioStatus = "$pluginName · ${offset} ms"
        note("Manuel ses kayması: ${offset} ms")
    }
    private fun restoreManual(): Boolean {
        val previous = previousManualOffset ?: return false
        previousManualOffset = null
        offset = previous
        clock.reset()
        alignOnResume = true
        pendingSince = SystemClock.elapsedRealtime()
        syncLabel = "Manuel ayar uygulanamadı · önceki ${offset} ms korundu"
        return true
    }

""")
    once("    private fun playChoices(entries: List<DubOption>) {", """    private fun playChoices(entries: List<DubOption>) {
        val syncStartedAt = SystemClock.elapsedRealtime()""")
    anchor = "start(first.uri, source = first.source, more = entries.drop(1), serverFile = first.directFile)"
    if s.count(anchor) != 2:
        raise ValueError("TV candidate preparation anchor changed")
    s = s.replace(anchor, anchor[:-1] + ", syncStartedAt = syncStartedAt)")
    once("more: List<DubOption> = emptyList(), serverFile: String? = null) {",
         "more: List<DubOption> = emptyList(), serverFile: String? = null, syncStartedAt: Long = SystemClock.elapsedRealtime()) {")
    once("        beginAudioDiagnostic(movie)\n        try {", """        beginAudioDiagnostic(movie)
        syncBudget = if (!manual && !tone && !simulation) ArcSyncBudget(syncStartedAt) else null
        syncTiming = ""
        try {""")
    once("            try { follow() } catch (_: Exception) { stop(\"Ses izleme durdu\") }", """            tickBudget(SystemClock.elapsedRealtime())
            try { follow() } catch (_: Exception) {
                if (!restoreManual()) stop("Ses izleme durdu")
            }""")
    once("        val now = SystemClock.elapsedRealtime()\n        updateClock(movie.currentPosition)", """        val now = SystemClock.elapsedRealtime()
        if (!started && p.playbackState == Player.STATE_READY)
            syncBudget?.phase(ArcSyncBudget.Phase.BUFFER, now)
        updateClock(movie.currentPosition)""")
    once('if (p.duration != C.TIME_UNSET && desired >= p.duration) { stop("Harici ses bitti"); return }',
         'if (p.duration != C.TIME_UNSET && desired >= p.duration) { if (!restoreManual()) stop("Harici ses bitti"); return }')
    once('            stop(if (pluginName != null) "Zaman aşımı · $phase" else "Harici ses zaman aşımı")', '''            if (!restoreManual()) stop(if (pluginName != null) "Zaman aşımı · $phase" else "Harici ses zaman aşımı")''')
    once('} else stop("Eşitlenemedi")','} else if (!restoreManual()) stop("Eşitlenemedi")')
    once('if (!p.isCurrentMediaItemSeekable) { stop("Sarma desteklenmiyor"); return }','if (!p.isCurrentMediaItemSeekable) { if (!restoreManual()) stop("Sarma desteklenmiyor"); return }')
    once('if (!p.isCurrentMediaItemSeekable) { stop("Bu ses kaydırılamıyor"); return }','if (!p.isCurrentMediaItemSeekable) { if (!restoreManual()) stop("Bu ses kaydırılamıyor"); return }')
    once('        if (!started && canMeasure() && !manual) beginMeasure()\n        started = true', '''        if (!started && canMeasure() && !manual) beginMeasure()
        started = true
        if (previousManualOffset != null) {
            previousManualOffset = null
            savedForSession = false
            rememberWorking()
        }''')
    once("        val response = error.findInvalidResponseCodeException()\n        val prefix", """        sound?.let {
            safeError = "Harici ses · " + ArcSyncDiagnostics.error(it,error, "external-audio")
            android.util.Log.w("ArcSync",safeError)
        }
        val response = error.findInvalidResponseCodeException()
        val prefix""")
    once("        setDiagnosticScope(movie)\n        val d = ArcAudioDiagnostic()", """        setDiagnosticScope(movie)
        safeError = "Ana video · " + ArcSyncDiagnostics.error(movie,error, "video")
        android.util.Log.w("ArcSync",safeError)
        val d = ArcAudioDiagnostic()""")
    once('        return if (diagnosticScope()) report else ""', '''        val current = if (diagnosticScope()) report else ""
        return listOf("Aktif motor: " + ArcSyncDiagnostics.engine(owner),
            syncLabel, syncTiming, safeError.takeIf { diagnosticScope() }.orEmpty(), current)
            .filter { it.isNotBlank() }.joinToString("\\n")''')
    # Reset scoped error text on a different profile/content.
    once('            diagnosticText = ""\n        }\n        diagnosticMain = movie','            diagnosticText = ""\n            safeError = ""\n        }\n        diagnosticMain = movie')
    p.write_text(s, encoding="utf-8")

