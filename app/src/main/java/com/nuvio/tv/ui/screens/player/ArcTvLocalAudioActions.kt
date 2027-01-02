package com.nuvio.tv.ui.screens.player

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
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
