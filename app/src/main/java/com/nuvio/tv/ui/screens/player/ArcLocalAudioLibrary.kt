package com.nuvio.tv.ui.screens.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.nuvio.tv.ui.screens.player.AuthorizedLocalMergedSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Profile-local list of explicitly picked audio documents. No network requests, discovery,
 * playback switching, extra OS permissions or automatic trust of a changed document.
 */
internal class ArcLocalAudioLibrary(context: Context, private val profile: Int) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("arc_local_audio_library_v1_${profile}", Context.MODE_PRIVATE)
    private val resolver = app.contentResolver
    data class Entry(val uri: Uri, val title: String)
    data class Selection(val saved: Int, val rejected: Int)

    private fun ids(): Set<String> = prefs.getStringSet("documents", emptySet()).orEmpty().toSet()
    private fun stampKey(id: String) = "stamp_" + id

    private fun eligible(uri: Uri, stamp: String?): Boolean = runCatching {
        ArcAuthorizedDocumentPolicy.reusable(profile, profile,
            AuthorizedLocalMergedSource.readableDocument(app, uri),
            resolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission },
            AuthorizedLocalMergedSource.progressiveDocument(app, uri, false), stamp,
            AuthorizedLocalMergedSource.fingerprint(app, uri))
    }.getOrDefault(false)

    suspend fun add(selected: List<Uri>, activeProfile: () -> Int): Selection = withContext(Dispatchers.IO) {
        if (!ArcAuthorizedDocumentPolicy.sameProfile(profile, activeProfile()))
            return@withContext Selection(0, selected.size)
        val existing = ids().sorted().filter { eligible(Uri.parse(it), prefs.getString(stampKey(it), null)) }
            .take(ArcAuthorizedDocumentPolicy.MAX_DOCUMENTS).toMutableSet()
        val approved = linkedMapOf<String, String>()
        for (uri in selected.distinct().take(ArcAuthorizedDocumentPolicy.MAX_DOCUMENTS)) {
            if (!ArcAuthorizedDocumentPolicy.sameProfile(profile, activeProfile())) break
            val id = uri.toString()
            if (id.length > 2048 || (id !in existing && existing.size >= ArcAuthorizedDocumentPolicy.MAX_DOCUMENTS)) continue
            if (!AuthorizedLocalMergedSource.readableDocument(app, uri)) continue
            if (!runCatching { AuthorizedLocalMergedSource.progressiveDocument(app, uri, false) }.getOrDefault(false)) continue
            // The SAF system picker is the source of this specific read grant.
            runCatching { resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            val stamp = AuthorizedLocalMergedSource.fingerprint(app, uri) ?: continue
            if (!eligible(uri, stamp)) continue
            approved[id] = stamp
            existing.add(id)
        }
        if (!ArcAuthorizedDocumentPolicy.sameProfile(profile, activeProfile()))
            return@withContext Selection(0, selected.size)
        val edit = prefs.edit().putStringSet("documents", existing)
        for (id in ids() - existing) edit.remove(stampKey(id))
        for ((id, stamp) in approved) edit.putString(stampKey(id), stamp)
        val saved = if (edit.commit()) approved.size else 0
        Selection(saved, (selected.distinct().size - saved).coerceAtLeast(0))
    }

    suspend fun entries(): List<Entry> = withContext(Dispatchers.IO) {
        ids().sorted().take(ArcAuthorizedDocumentPolicy.MAX_DOCUMENTS).mapNotNull { id ->
            val uri = Uri.parse(id)
            if (!eligible(uri, prefs.getString(stampKey(id), null))) return@mapNotNull null
            val name = runCatching {
                resolver.query(uri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)
                    ?.use { if (it.moveToFirst()) it.getString(0) else null }
            }.getOrNull().orEmpty().filter { !it.isISOControl() && it !in '\u202a'..'\u202e' && it !in '\u2066'..'\u2069' }
                .take(80).ifBlank { "Yerel ses dosyası" }
            Entry(uri, name)
        }
    }

    suspend fun stillAllowed(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        val id = uri.toString()
        id in ids() && eligible(uri, prefs.getString(stampKey(id), null))
    }

    /** Forget preferences, not app-wide SAF grants that another profile or current session may use. */
    fun forget() { prefs.edit().clear().apply() }
}
