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
                    manifest.name.isNotBlank() && manifest.version.isNotBlank() &&
                        manifest.scrapers.size <= 512 &&
                        manifest.scrapers.map { it.id }.distinct().size == manifest.scrapers.size &&
                        manifest.scrapers.all {
                            ArcReviewedSourcePolicy.manifestEntry(it.id, it.version, it.filename)
                        }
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
    l = lab.read_text(encoding="utf-8")
    l = replace(l, "private fun arcRemoteDialog(dialog: AlertDialog, selected: BooleanArray) {",
        """private fun arcRemoteDialog(dialog: AlertDialog, selected: BooleanArray,
        changed: ((Int, BooleanArray) -> Unit)? = null) {""")
    l = replace(l, "        if (position in selected.indices) selected[position] = list.isItemChecked(position)\n        updateCount()", """        if (position in selected.indices) selected[position] = list.isItemChecked(position)
        changed?.invoke(position, selected)
        selected.indices.forEach { list.setItemChecked(it, selected[it]) }
        updateCount()""")
    l = replace(l, "                    selected[cursor] = !selected[cursor]\n                    list.setItemChecked(cursor, selected[cursor])",
        """                    selected[cursor] = !selected[cursor]
                    changed?.invoke(cursor, selected)
                    selected.indices.forEach { list.setItemChecked(it, selected[it]) }""")
    l = replace(l, """            val selected = BooleanArray(reviews.size)
            val dialog = AlertDialog.Builder(ctx)
                .setMultiChoiceItems(reviews.map(::arcReviewLabel).toTypedArray(), selected) { _, i, value ->""",
        """            // The command row is never an approval. Only reviewed exact-version sources
            // are eligible for bulk selection; all others still require separate review.
            val eligible = reviews.map { it.reviewedDigest != null }
            val selected = BooleanArray(reviews.size + 1)
            val labels = (listOf("Doğrulanmış uygunları seç / temizle (${eligible.count { it }})") +
                reviews.mapIndexed { i, row -> arcReviewLabel(row) +
                    if (eligible[i]) " · doğrulanmış" else " · ayrı güvenlik incelemesi" }).toTypedArray()
            val dialog = AlertDialog.Builder(ctx)
                .setMultiChoiceItems(labels, selected) { _, i, value ->""")
    l = replace(l, """            arcRemoteDialog(dialog, selected)
            dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val picks = reviews.filterIndexed { i, _ -> selected[i] }""",
        """            arcRemoteDialog(dialog, selected) { index, choices ->
                if (index == 0) {
                    com.nuvio.tv.core.plugin.ArcReviewedSourcePolicy.toggleEligible(eligible.toBooleanArray(), choices)
                }
            }
            dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
                val picks = reviews.filterIndexed { i, _ -> selected[i + 1] }""")
    lab.write_text(l,encoding="utf-8")
