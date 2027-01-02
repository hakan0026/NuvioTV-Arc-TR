"""Post-generation changes only; never execute or enroll a third-party source."""
from pathlib import Path

def replace(text, old, new):
    if text.count(old) != 1:
        raise ValueError("Unexpected source-safety patch anchor")
    return text.replace(old, new, 1)

def patch(root: Path):
    mgr = root / "app/src/full/java/com/nuvio/tv/core/plugin/PluginManager.kt"
    store = root / "app/src/main/java/com/nuvio/tv/data/local/PluginDataStore.kt"
    lab = root / "app/src/main/java/com/nuvio/tv/ui/screens/player/ArcDubLab.kt"
    m = mgr.read_text(encoding="utf-8")
    m = replace(m, "internal data class ArcReview(val repo: PluginRepository, val item: ScraperInfo, val pending: Boolean)",
        "internal data class ArcReview(val repo: PluginRepository, val item: ScraperInfo, val pending: Boolean, val reviewedDigest: String?)")
    m = replace(m, "ArcReview(repo, item, waiting)", """ArcReview(repo, item, waiting,
                ArcReviewedSourcePolicy.reviewedDigest(repo.url, item.id.removePrefix(repo.id + ":"), item.version,
                    dataStore.getScraperCodeFile(item.id)))""")
    m = replace(m, "dataStore.arcCommitReview(profile) { repos, all, pending ->", """dataStore.arcCommitReview(profile, selected.mapNotNull { row ->
                row.reviewedDigest?.let { digest ->
                    "${row.repo.id}|${row.item.id}|${row.item.version}|$digest|source-review|${System.currentTimeMillis()}"
                }
            }.toSet()) { repos, all, pending ->""")
    # Manifest shape gate; no execution or automatic enrollment.
    m = replace(m, "manifestAdapter.fromJson(body)", """manifestAdapter.fromJson(body)?.takeIf { manifest ->
                    val headerOk = manifest.name.isNotBlank() && manifest.version.isNotBlank()
                    val duplicates = manifest.scrapers.size - manifest.scrapers.map { it.id }.distinct().size
                    val invalid = manifest.scrapers.count {
                        !ArcReviewedSourcePolicy.manifestEntry(it.id, it.version, it.filename)
                    }
                    val valid = headerOk && manifest.scrapers.size <= 512 && duplicates == 0 && invalid == 0
                    if (!valid) android.util.Log.w("ArcReview", "Manifest rejected: entries=${manifest.scrapers.size}; headerOk=$headerOk; duplicates=$duplicates; invalidEntries=$invalid")
                    valid
                }""")
    # New installs are never implicitly enabled, including the legacy known-repo path.
    m = replace(m, "val off = providers.startOff(manifest.scrapers.size)", "val off = true")
    m = replace(m, "startOff = providers.startOff(manifest.scrapers.size)", "startOff = true")
    m = replace(m, "startOff = providers.startOff(parseResult.plugins.size)", "startOff = true")
    mgr.write_text(m,encoding="utf-8")
    s = store.read_text(encoding="utf-8")
    s = replace(s, "        profile: Int,\n        choose: (List<PluginRepository>, List<ScraperInfo>, Set<String>)", 
        "        profile: Int,\n        consentReceipts: Set<String> = emptySet(),\n        choose: (List<PluginRepository>, List<ScraperInfo>, Set<String>)")
    s = replace(s, "            val (updated, reviewed) = choose(repos, all, pending) ?: return@edit\n            prefs[scrapersKey] = adapter.toJson(updated)",
        """            val (updated, reviewed) = choose(repos, all, pending) ?: return@edit
            // Same transaction/profile as the existing enablement; no separate silent grant.
            val receiptKey = androidx.datastore.preferences.core.stringSetPreferencesKey("arc_review_receipts_v1")
            if (consentReceipts.isNotEmpty()) {
                val old = prefs[receiptKey].orEmpty().sortedBy { it.substringAfterLast('|').toLongOrNull() ?: 0L }
                prefs[receiptKey] = (old + consentReceipts).takeLast(256).toSet()
            }
            prefs[scrapersKey] = adapter.toJson(updated)""")
    store.write_text(s,encoding="utf-8")
    # Inventory diagnostics only: do not relax any admission or manifest checks.
    m = mgr.read_text(encoding="utf-8")
    m = replace(m, "        val rows = reviewRows(repositories.first(), dataStore.scrapers.first(), syncedReposToReview.first())", """        val inventory = dataStore.scrapers.first()
        val rows = reviewRows(repositories.first(), inventory, syncedReposToReview.first())
        android.util.Log.i("ArcReview", "Installed=${inventory.size}; enabled=${inventory.count { it.enabled }}; reviewRows=${rows.size}; pendingRows=${rows.count { it.pending }}; bulkEligible=${rows.count { it.reviewedDigest != null }}")""")
    mgr.write_text(m,encoding="utf-8")
    l = lab.read_text(encoding="utf-8")
    l = replace(l, "private fun arcRemoteDialog(dialog: AlertDialog, selected: BooleanArray) {",
        """private fun arcRemoteDialog(dialog: AlertDialog, selected: BooleanArray, eligible: BooleanArray? = null) {""")
    l = replace(l, "    val accent = android.graphics.Color.rgb(0, 103, 114)", """    val bulkButton = dialog.getButton(android.content.DialogInterface.BUTTON_NEUTRAL)
        ?.takeIf { eligible?.any { it } == true }
    val accent = android.graphics.Color.rgb(0, 103, 114)""")
    l = replace(l, "    for (button in listOf(applyButton, laterButton)) {",
        "    for (button in listOfNotNull(applyButton, laterButton, bulkButton)) {")
    l = replace(l, "    var cursor = 0\n    var previous = 0", """    bulkButton?.setOnClickListener {
        val mask = eligible ?: return@setOnClickListener
        val nowSelected = ArcTvReviewUi.toggle(mask, selected)
        selected.indices.forEach { list.setItemChecked(it, selected[it]) }
        bulkButton?.text = if (nowSelected) "Uygunları temizle" else "Uygunları seç"
        updateCount()
    }
    var cursor = 0
    var previous = 0""")
    l = replace(l, "        laterButton.setBackgroundColor(if (at > count) accent else android.graphics.Color.rgb(52, 58, 65))",
        """        laterButton.setBackgroundColor(if (at == count + 1) accent else android.graphics.Color.rgb(52, 58, 65))
        bulkButton?.setBackgroundColor(if (at == count + 2) accent else android.graphics.Color.rgb(52, 58, 65))""")
    l = replace(l, "            count + 1 -> laterButton.requestFocus()", """            count + 1 -> laterButton.requestFocus()
            count + 2 -> bulkButton?.requestFocus()""")
    l = replace(l, "            focus(ArcRemote.move(cursor, count, key, previous))",
        """            focus(if (bulkButton == null) ArcRemote.move(cursor, count, key, previous)
                else ArcTvReviewUi.move(cursor, count, key, previous))""")
    l = replace(l, "                count + 1 -> laterButton.performClick()", """                count + 1 -> laterButton.performClick()
                count + 2 -> bulkButton?.performClick()""")
    l = replace(l, """            val selected = BooleanArray(reviews.size)
            val dialog = AlertDialog.Builder(ctx)
                .setMultiChoiceItems(reviews.map(::arcReviewLabel).toTypedArray(), selected) { _, i, value ->""",
        """            val eligible = BooleanArray(reviews.size) { reviews[it].reviewedDigest != null }
            val bulkCount = ArcTvReviewUi.eligibleCount(eligible)
            val selected = BooleanArray(reviews.size)
            val labels = reviews.mapIndexed { i, row -> arcReviewLabel(row) +
                if (eligible[i]) " · doğrulanmış" else " · ayrı güvenlik incelemesi" }.toTypedArray()
            val dialog = AlertDialog.Builder(ctx)
                .apply { if (bulkCount > 0) setNeutralButton("Uygunları seç", null) }
                .setMultiChoiceItems(labels, selected) { _, i, value ->""")
    l = replace(l, """                text = "Dublaj sağlayıcıları · ↑ ↓ Gez · OK İşaretle · → Onayla\\n" +
                    "Seçtiğin eklentiler kod çalıştırabilir ve güncellenebilir. Yalnızca güvendiklerini aç." """.rstrip(),
        """                text = "İnceleme: ${reviews.size} · Toplu uygun: $bulkCount · Ayrı inceleme: ${reviews.size - bulkCount}\\n" +
                    (if (bulkCount == 0) "Toplu onay için doğrulanmış kaynak yok. " else "← → Düğmeler · OK Seç · Ayrı Onayla. ") +
                    "Eklentiler kod çalıştırabilir ve güncellenebilir." """.rstrip())
    l = replace(l, """            arcRemoteDialog(dialog, selected)
            dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {""",
        """            arcRemoteDialog(dialog, selected, eligible)
            dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {""")
    # Diagnostic only: actual normal TV request, not a synthetic library preview or remote resolver.
    l = replace(l, "    private fun eligible() = ArcDubChoice.supported(owner.contentType, owner.currentSeason, owner.currentEpisode)",
        """    private fun eligible() = ArcDubChoice.supported(owner.contentType, owner.currentSeason, owner.currentEpisode)
    fun metadataFlowReport(): String {
        val req = owner.currentSourceStreamsRequest()
        val type = ArcTvReviewUi.type(owner.contentType)
        val requestType = ArcTvReviewUi.type(req?.type)
        val season = req?.season
        val episode = req?.episode
        val ordinal = if (season != null && episode != null && season in 0..9999 && episode in 1..9999)
            "S$season B$episode" else "S/B belirsiz"
        val identity = when {
            req == null -> "istek yok"
            req.type == "movie" -> "film isteği"
            else -> com.nuvio.tv.data.repository.ArcIdentity.episodeStatus(req.videoId, owner.contentId, season, episode)
                ?: "bölüm kimliği biçimi geçerli"
        }
        return "Metadata · içerik $type · istek $requestType · $ordinal · $identity · " +
            if (eligible()) "mevcut tür/ordinal filtresi uygun" else "mevcut tür/ordinal filtresi uygun değil"
    }""")
    l = replace(l, '        item { PanelActionRow("Dublaj sağlayıcılarını onayla", { close(); lab.askRepos(review = true) }) }',
        '''        item { PanelActionRow("Dublaj sağlayıcılarını onayla", { close(); lab.askRepos(review = true) }) }
        item { PanelActionRow(lab.metadataFlowReport(), {}, enabled = false) }''')
    # Preserve the existing candidate list, limit, retry and fallback behavior. Report the actual
    # stop reason rather than interpreting a failure as absent audio.
    l = replace(l, """        val next = if (ArcDubChoice.tryNext(message, simulation || tone || localAudio, remaining, started))""",
        """        val retryAllowed = ArcDubChoice.tryNext(message, simulation || tone || localAudio, remaining, started)
        val next = if (retryAllowed)""")
    l = replace(l, """        alternatives = emptyList()
        autoJob?.cancel()
        autoJob = null
        searching = false
        budgetEnd""",
        """        queueEnd = if (message != null && queueIndex > 0 && !started)
            ArcTvReviewUi.terminal(message, queueIndex, queueSize, retryAllowed, next.size) else null
        if (queueEnd != null) android.util.Log.i("ArcReview", queueEnd.orEmpty())
        alternatives = emptyList()
        autoJob?.cancel()
        autoJob = null
        searching = false
        budgetEnd""")
    l = replace(l, "    private var queueSize = 0", "    private var queueEnd: String? = null\n    private var queueSize = 0")
    l = replace(l, """                val result = if (queueIndex == queueSize && queueSize > 1 && !message.orEmpty().contains("429") &&
                    !message.orEmpty().contains("sessizde")) "$queueSize deneme · Türkçe ses başlatılamadı" else feedback""",
        """                val result = queueEnd ?: feedback""")
    lab.write_text(l,encoding="utf-8")
