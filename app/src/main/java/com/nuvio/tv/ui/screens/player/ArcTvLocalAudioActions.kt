package com.nuvio.tv.ui.screens.player

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalContext
import com.nuvio.tv.ui.components.PanelActionRow

/** In the regular TV player's sound settings; only the explicit local-video route exposes this. */
@Composable
internal fun ArcTvLocalAudioActions(controller: PlayerRuntimeController) {
    val engine = controller.arcLocalAudio
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        engine.choose(uri)
    }
    PanelActionRow(
        if (engine.modeSelected) "Deneysel MediaSource · ses dosyasını değiştir" else "Deneysel MediaSource · yerel ses seç",
        {
            try { picker.launch(arrayOf("audio/*")) }
            catch (_: android.content.ActivityNotFoundException) {
                Toast.makeText(context, "Dosya seçici bulunamadı", Toast.LENGTH_LONG).show()
            }
        },
        enabled = !engine.busy
    )
    // Only the local-document route reaches this panel. Multi-selection uses Android SAF;
    // remembered documents are not automatically attached or played.
    val profile = controller.profileId
    val library = remember(context, profile) { ArcLocalAudioLibrary(context, profile) }
    val scope = rememberCoroutineScope()
    var entries by remember(library) { mutableStateOf(emptyList<ArcLocalAudioLibrary.Entry>()) }
    var requestedProfile by remember { mutableStateOf<Int?>(null) }
    var saving by remember(library) { mutableStateOf(false) }
    LaunchedEffect(library) { entries = library.entries() }
    val bulkPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        val confirmed = requestedProfile
        requestedProfile = null
        if (confirmed == profile && profile == controller.profileId && uris.isNotEmpty()) {
            saving = true
            scope.launch {
                try {
                    val result = library.add(uris) { controller.profileId }
                    entries = library.entries()
                    Toast.makeText(context, "${result.saved} yerel ses kaydedildi · ${result.rejected} kaydedilemedi", Toast.LENGTH_SHORT).show()
                } finally { saving = false }
            }
        }
    }
    PanelActionRow("Yetkili yerel sesleri toplu seç ve hatırla", {
        requestedProfile = profile
        try { bulkPicker.launch(arrayOf("audio/*")) }
        catch (_: android.content.ActivityNotFoundException) {
            requestedProfile = null
            Toast.makeText(context, "Çoklu dosya seçici bulunamadı; tek dosya seçilebilir", Toast.LENGTH_LONG).show()
        }
    }, enabled = !engine.busy && !saving)
    PanelActionRow("Kayıtlı yerel sesler (${entries.size})", {
        val video = controller.currentStreamUrl
        val snapshot = entries
        android.app.AlertDialog.Builder(context)
            .setTitle("Yetkili yerel ses dosyaları")
            .setItems(snapshot.map { it.title }.toTypedArray()) { _, index ->
                val entry = snapshot.getOrNull(index) ?: return@setItems
                scope.launch {
                    if (controller.profileId == profile && engine.local() && controller.currentStreamUrl == video &&
                        library.stillAllowed(entry.uri) && controller.profileId == profile &&
                        engine.local() && controller.currentStreamUrl == video && !engine.busy) {
                        engine.choose(entry.uri)
                    } else {
                        entries = library.entries()
                        Toast.makeText(context, "İzin, dosya veya oturum değişti; yeniden seç", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Kapat", null).show()
    }, enabled = entries.isNotEmpty() && !engine.busy && !saving)
    PanelActionRow("Bu profilin yerel ses tercihlerini unut", {
        android.app.AlertDialog.Builder(context)
            .setTitle("Kayıtlı yerel sesler")
            .setMessage("Yalnızca bu profilin kayıtlı seçimleri unutulur. Dosyalar, diğer profiller ve etkin ses değişmez.")
            .setNegativeButton("İptal", null)
            .setPositiveButton("Unut") { _, _ ->
                if (controller.profileId == profile) {
                    library.forget()
                    entries = emptyList()
                }
            }.show()
    }, enabled = entries.isNotEmpty() && !saving)
    PanelActionRow(engine.status, {}, enabled = false)
    if (engine.canRetryHealth()) {
        PanelActionRow(engine.healthSummary, {}, enabled = false)
        PanelActionRow("Yerel adayı elle yeniden dene", { engine.retryHealth() })
        PanelActionRow("Aday beklemesini geri al", { engine.undoHealth() })
        if (engine.modeSelected) PanelActionRow("Ses çalışıyor · doğrula", { engine.confirmHealthWorking() })
    }
    if (engine.modeSelected) {
        PanelActionRow("Orijinal sese dön (deneysel motoru kapat)", { engine.original() })
        PanelActionRow("Otomatik gecikmeyi ölç", { engine.measure(explicit = true) }, enabled = !engine.busy)
    }
}

@Composable
internal fun ArcSyncDiagnosticAction(controller: PlayerRuntimeController) {
    val context = LocalContext.current
    PanelActionRow("Aktif motor: " + ArcSyncDiagnostics.engine(controller), {
        val report = if (controller.arcLocalAudio.local()) controller.arcLocalAudio.diagnosticReport()
            else controller.arcDubLab.audioDiagnosticReport()
        android.app.AlertDialog.Builder(context)
            .setTitle("Aktif motor: " + ArcSyncDiagnostics.engine(controller))
            .setMessage(report)
            .setPositiveButton("Kapat", null).show()
    })
}
