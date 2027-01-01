@file:OptIn(androidx.tv.material3.ExperimentalTvMaterial3Api::class)

package com.nuvio.tv.ui.screens.library

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.nuvio.tv.data.repository.LocalSeriesLibraryMetadata
import com.nuvio.tv.data.repository.LocalSeriesLibraryMetadata.Diagnostic
import com.nuvio.tv.data.repository.LocalSeriesLibraryMetadata.State
import com.nuvio.tv.domain.model.MetaPreview
import com.nuvio.tv.ui.components.NuvioDialog
import com.nuvio.tv.ui.components.PanelActionRow
import com.nuvio.tv.ui.screens.account.InputField
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Only fixed status labels/counts; never retain titles, IDs, paths, tokens or accounts. */
internal object LocalSeriesMetadataDiagnostics {
    @Volatile private var last = Diagnostic.empty()
    fun record(report: Diagnostic) { last = report }
    fun reportText(): String = describe(last)
}

private fun State.label(): String = when (this) {
    State.NO_COLLECTION -> "Yerel metadata yüklenmedi"
    State.COLLECTION_READY -> "Koleksiyon doğrulandı"
    State.IMPORT_REJECTED -> "Metadata dosyası reddedildi"
    State.MATCHED_SERIES -> "Dizi eşleşti"
    State.MATCHED_EPISODE -> "Sezon ve bölüm eşleşti"
    State.IDENTITY_NOT_FOUND -> "Dizi kimliği bulunamadı"
    State.IDENTITY_AMBIGUOUS -> "Belirsiz dizi eşleşmesi — kabul edilmedi"
    State.IDENTITY_CONFLICT -> "Dizi kimliği çelişiyor — kabul edilmedi"
    State.EPISODE_MISMATCH -> "Sezon veya bölüm eşleşmedi"
    State.INVALID_QUERY -> "Geçersiz ad, yıl, sezon, bölüm veya kimlik"
    State.MISSING_YEAR -> "Yayın yılı doğrulanamadı"
    State.NOT_APPLICABLE -> "Dizi değil — atlandı"
}

private fun describe(report: Diagnostic): String = buildString {
    append(report.state.label())
    if (report.seriesCount > 0) append(" · ").append(report.seriesCount).append(" yerel dizi kaydı")
    report.audit.entries.forEach { (status, count) ->
        append('\n').append(status.label()).append(": ").append(count)
    }
}

/** Entry in the existing Library header. Only already loaded personal-server previews are passed. */
@Composable
internal fun LocalSeriesMetadataLibraryAction(previews: List<MetaPreview>) {
    var open by remember { mutableStateOf(false) }
    PanelActionRow("Yerel dizi metadata tanılama", { open = true }, modifier = Modifier.widthIn(max = 400.dp))
    if (open) LocalSeriesMetadataDialog(previews, onDismiss = { open = false })
}

@Composable
private fun LocalSeriesMetadataDialog(previews: List<MetaPreview>, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var session by remember { mutableStateOf(LocalSeriesLibraryMetadata.Session()) }
    var report by remember { mutableStateOf(session.diagnostic()) }
    var loading by remember { mutableStateOf(false) }
    var pickerUnavailable by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var year by remember { mutableStateOf("") }
    var season by remember { mutableStateOf("") }
    var episode by remember { mutableStateOf("") }
    val candidates = remember(previews) {
        previews.asSequence().filter { LocalSeriesLibraryMetadata.isSeries(it.apiType) }
            .distinctBy { it.id to it.apiType }.take(100)
            .map { LocalSeriesLibraryMetadata.Preview(it.apiType, it.name, it.releaseInfo, it.imdbId) }.toList()
    }
    fun publish(value: Diagnostic) {
        report = value
        LocalSeriesMetadataDiagnostics.record(value)
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.data
            loading = true
            scope.launch {
                try {
                    val replacement = withContext(Dispatchers.IO) {
                        val fresh = LocalSeriesLibraryMetadata.Session()
                        try {
                            if (uri?.scheme == "content") {
                                context.contentResolver.openInputStream(uri).use { fresh.importCollection(it) }
                            } else fresh.importCollection(null)
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            fresh.importCollection(null)
                        }
                        fresh
                    }
                    session = replacement
                    publish(session.diagnostic())
                } finally { loading = false }
            }
        }
    }
    fun openDocument() {
        pickerUnavailable = false
        try {
            picker.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/plain", "text/tab-separated-values", "application/octet-stream"))
                putExtra(Intent.EXTRA_LOCAL_ONLY, true)
            })
        } catch (_: ActivityNotFoundException) {
            pickerUnavailable = true
        } catch (_: SecurityException) {
            pickerUnavailable = true
        }
    }
    fun query() { publish(session.query(title.trim(), year.trim(), season.trim(), episode.trim())) }
    NuvioDialog(
        title = "Yerel dizi metadata tanılama",
        subtitle = "Yalnız size ait veya erişim hakkınız olan yerel metadata. Oynatma ve listeler değiştirilmez.",
        onDismiss = onDismiss,
        width = 680.dp,
        solidWithoutBlur = true
    ) {
        PanelActionRow(if (loading) "Metadata okunuyor…" else "Yerel metadata dosyası seç (.tsv)",
            ::openDocument, enabled = !loading)
        if (pickerUnavailable) Text("Cihazda yerel dosya seçici açılamadı.", style = MaterialTheme.typography.bodySmall)
        Text(describe(report), style = MaterialTheme.typography.bodyMedium)
        if (session.hasCollection() && !loading) {
            if (candidates.isNotEmpty()) {
                PanelActionRow("Görünen kişisel dizileri denetle (" + candidates.size + ")",
                    { publish(session.auditPreviews(candidates)) })
            }
            InputField(title, { title = it.take(300) }, "Türkçe, orijinal veya alternatif ad", modifier = Modifier.fillMaxWidth())
            InputField(year, { year = it.take(4) }, "İlk yayın yılı", keyboardType = KeyboardType.Number, modifier = Modifier.fillMaxWidth())
            InputField(season, { season = it.take(4) }, "Sezon (isteğe bağlı; 0 geçerli)", keyboardType = KeyboardType.Number, modifier = Modifier.fillMaxWidth())
            InputField(episode, { episode = it.take(4) }, "Bölüm (isteğe bağlı)", keyboardType = KeyboardType.Number, modifier = Modifier.fillMaxWidth())
            PanelActionRow("Yerel eşleşmeyi denetle", ::query, enabled = title.isNotBlank() && year.isNotBlank())
            PanelActionRow("Yerel metadata temizle", { publish(session.clear()) })
        }
        PanelActionRow("Kapat", onDismiss)
    }
}
