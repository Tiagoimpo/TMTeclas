package com.tmteclas.app

import android.content.Context
import android.util.AtomicFile
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tmteclas.app.stage.StageThemePalette
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class AppTabRecord(
    val id: String,
    val label: String,
    val destination: String,
    val sourceFile: String,
    val removable: Boolean = false,
    val core: Boolean = true,
    val kind: String = "MENU"
)

object AppTabRegistry {
    private const val CONFIG_FILE = "tabs_config.json"

    // Registro central das entradas de navegação e das seções oficiais do TM CONFIG.
    val entries = listOf(
        AppTabRecord("home_main", "TELA INICIAL • PALCO PRINCIPAL", "TMTeclasStageScreen / controles principais", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", kind = "TELA INICIAL"),
        AppTabRecord("home_channels", "CANAIS CH1–CH8", "Grade principal de canais e timbres", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", kind = "TELA INICIAL"),
        AppTabRecord("home_keyboard", "TECLADO PRINCIPAL", "Teclado musical principal", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", kind = "TELA INICIAL"),
        AppTabRecord("home_second_keyboard", "SEGUNDO TECLADO", "Acesso e execução do segundo teclado / canal 09", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", kind = "TELA INICIAL"),
        AppTabRecord("home_arranger", "ARRANJADOR PRINCIPAL", "ArrangerStudioDialog", "app/src/main/java/com/tmteclas/app/arranger/ArrangerStudio.kt", kind = "TELA INICIAL"),
        AppTabRecord("menu_modules", "MÓDULO DE SOM • MÓDULOS", "ModulesAndFadersScreen (ocultação visual; funções preservadas no PALCO)", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", removable = true, core = false),
        AppTabRecord("menu_stage", "PALCO", "TMTeclasStageScreen / tela principal", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt"),
        AppTabRecord("menu_tones", "TIMBRES", "TM CONFIG → TIMBRES / OledToneGallery", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt"),
        AppTabRecord("menu_midi", "MIDI", "TM CONFIG → MIDI", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt"),
        AppTabRecord("menu_faders", "FADERS", "MirroredFadersFullScreenModal", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", removable = true, core = false),
        AppTabRecord("menu_second_keyboard", "2º TECLADO", "SecondIndependentKeyboardModal • canal de áudio 09", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt"),
        AppTabRecord("menu_vs", "VS", "ExclusiveVsFullScreenModal (atalho ocultável; função preservada)", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", removable = true, core = false),
        AppTabRecord("menu_chords", "CIFRAS", "ChordSheetOverlay", "app/src/main/java/com/tmteclas/app/cifras/ChordSheetOverlay.kt", removable = true, core = false),
        AppTabRecord("menu_arranger", "ARRANJADOR", "ArrangerStudioDialog", "app/src/main/java/com/tmteclas/app/arranger/ArrangerStudio.kt"),
        AppTabRecord("menu_panic", "PANIC", "onPanic → liberação de notas", "app/src/main/java/com/tmteclas/app/MainActivity.kt"),
        AppTabRecord("menu_settings", "AJUSTES", "TM CONFIG → MIDI (atalho legado)", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt"),
        AppTabRecord("menu_update", "ATUALIZAR APP", "DirectApkUpdateButton / ApkUpdater", "app/src/main/java/com/tmteclas/app/ApkUpdater.kt"),
        AppTabRecord("config_tones", "TM CONFIG • TIMBRES", "ConfigSection.TIMBRES / OledToneGallery", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", kind = "CONFIG"),
        AppTabRecord("config_audio", "TM CONFIG • ÁUDIO", "ConfigSection.AUDIO / Oboe diagnostics", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", kind = "CONFIG"),
        AppTabRecord("config_midi", "TM CONFIG • MIDI", "ConfigSection.MIDI / Launchkey MK4 / CC64", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", kind = "CONFIG"),
        AppTabRecord("config_general", "TM CONFIG • GERAL", "ConfigSection.GERAL", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", kind = "CONFIG"),
        AppTabRecord("config_tabs", "TM CONFIG • ABAS", "ConfigSection.ABAS / gerenciador", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", kind = "CONFIG"),
        AppTabRecord("feature_audio", "Motor de áudio Oboe / TinySoundFont", "Serviço nativo; não é aba removível", "app/src/main/java/com/tmteclas/app/MainActivity.kt", kind = "FUNÇÃO"),
        AppTabRecord("feature_midi", "MIDI • Novation Launchkey MK4", "MidiControllerManager / callbacks", "app/src/main/java/com/tmteclas/app/midi/MidiControllerManager.kt", kind = "FUNÇÃO"),
        AppTabRecord("feature_cc64", "CC 64 • Sustain", "Processamento MIDI e estado de sustain", "app/src/main/java/com/tmteclas/app/MainActivity.kt", kind = "FUNÇÃO"),
        AppTabRecord("feature_panic", "PANIC • segurança", "Callback onPanic", "app/src/main/java/com/tmteclas/app/MainActivity.kt", kind = "FUNÇÃO"),
        AppTabRecord("feature_vs", "VS", "ExclusiveVsFullScreenModal", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", kind = "FUNÇÃO"),
        AppTabRecord("feature_gallery", "Galeria de Timbres OLED", "OledToneGallery", "app/src/main/java/com/tmteclas/app/timbres/OledToneGallery.kt", kind = "FUNÇÃO"),
        AppTabRecord("feature_config", "TM CONFIG", "TmTimbresConfigSheet", "app/src/main/java/com/tmteclas/app/palco/LiveStageUi.kt", kind = "FUNÇÃO")
    )

    fun menuEntryId(label: String): String? = when (label) {
        "MÓDULOS" -> "menu_modules"
        "PALCO" -> "menu_stage"
        "TIMBRES" -> "menu_tones"
        "MIDI" -> "menu_midi"
        "FADERS" -> "menu_faders"
        "2º TECLADO" -> "menu_second_keyboard"
        "VS" -> "menu_vs"
        "CIFRAS" -> "menu_chords"
        "ARRANJADOR" -> "menu_arranger"
        "PANIC" -> "menu_panic"
        "AJUSTES", "TM CONFIG" -> "menu_settings"
        "ATUALIZAR APP" -> "menu_update"
        else -> null
    }

    fun loadHidden(context: Context): Set<String> {
        val file = File(context.filesDir, CONFIG_FILE)
        val allowed = entries.filter { it.removable && !it.core }.map { it.id }.toSet()
        if (!file.isFile) return setOf("menu_modules", "menu_vs", "menu_chords")
        return runCatching {
            val json = JSONObject(file.readText(Charsets.UTF_8))
            val array = json.optJSONArray("hidden") ?: JSONArray()
            val stored = buildSet { for (i in 0 until array.length()) add(array.optString(i)) }
            // Migração: v1 oculta MÓDULOS; v2/v1 passam também a ocultar VS e CIFRAS.
            val version = json.optInt("version", 1)
            val migrated = if (version < 2) stored + "menu_modules" else stored
            (if (version < 3) migrated + setOf("menu_vs", "menu_chords") else migrated).intersect(allowed)
        }.getOrDefault(setOf("menu_modules"))
    }

    fun saveHidden(context: Context, hidden: Set<String>) {
        val allowed = entries.filter { it.removable && !it.core }.map { it.id }.toSet()
        val safeHidden = hidden.intersect(allowed)
        val json = JSONObject().put("version", 3).put("hidden", JSONArray(safeHidden.sorted()))
        val target = File(context.filesDir, CONFIG_FILE)
        val atomic = AtomicFile(target)
        var stream: java.io.FileOutputStream? = null
        try {
            stream = atomic.startWrite()
            stream.write(json.toString(2).toByteArray(Charsets.UTF_8))
            stream.fd.sync()
            atomic.finishWrite(stream)
        } catch (error: Throwable) {
            if (stream != null) atomic.failWrite(stream)
            throw error
        }
    }

    fun restoreDefaults(context: Context) {
        // v2 + lista vazia significa reativação explícita de todos os atalhos.
        saveHidden(context, emptySet())
    }

    fun report(context: Context): String {
        val hidden = loadHidden(context)
        return buildString {
            appendLine("TM TECLAS • INVENTÁRIO DE ABAS E NAVEGAÇÃO")
            appendLine("Arquivo de configuração: ${File(context.filesDir, CONFIG_FILE).absolutePath}")
            appendLine("Ocultas: ${hidden.size} • Total no registro: ${entries.size}")
            appendLine()
            entries.forEach { item ->
                val visible = if (item.removable && !item.core) item.id !in hidden else true
                appendLine("[${if (visible) "VISÍVEL" else "OCULTA"}] ${item.label}")
                appendLine("  ID: ${item.id} • Tipo: ${item.kind} • Protegida: ${item.core || !item.removable}")
                appendLine("  Destino: ${item.destination}")
                appendLine("  Origem: ${item.sourceFile}")
            }
            appendLine()
            appendLine("Proteção: esta fase apenas oculta entradas de menu. Nenhum arquivo, classe, módulo, serviço, ViewModel ou callback é excluído. Tela inicial, CH1–CH8, teclado principal, segundo teclado e Arranjador são fixos.")
            appendLine("Gravação/Vídeo: nenhuma rota independente foi identificada no registro atual; nenhum código desse subsistema foi alterado.")
        }
    }
}

@Composable
fun ColumnScope.TabsManagerPanel(palette: StageThemePalette) {
    val context = LocalContext.current
    var savedHidden by remember(context) { mutableStateOf(AppTabRegistry.loadHidden(context)) }
    var draftHidden by remember(savedHidden) { mutableStateOf(savedHidden) }
    var confirmApply by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Configuração carregada de filesDir/tabs_config.json") }
    val removable = AppTabRegistry.entries.filter { it.removable && !it.core }
    Column(
        Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text("INVENTÁRIO • ABAS, ROTAS E MENUS", color = palette.accentPrimary, fontSize = 10.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold)
        Text("${AppTabRegistry.entries.size} registros • ${removable.size} atalhos candidatos à ocultação temporária. Nada é excluído do código.",
            color = palette.textSecondary, fontSize = 8.sp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Button(onClick = { confirmApply = true }, enabled = draftHidden != savedHidden, modifier = Modifier.weight(1f)) {
                Text("APLICAR ALTERAÇÕES")
            }
            Button(onClick = { confirmReset = true }, modifier = Modifier.weight(1f)) {
                Text("RESTAURAR PADRÕES")
            }
        }
        Button(onClick = {
            val report = AppTabRegistry.report(context)
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("Inventário TM Teclas", report))
            status = "Relatório técnico copiado."
        }, modifier = Modifier.fillMaxWidth()) { Text("COPIAR RELATÓRIO TÉCNICO") }
        Text(status, color = palette.accentActive, fontSize = 8.sp)
        Text("ABAS E DESTINOS • OCULTAÇÃO TEMPORÁRIA", color = palette.accentPrimary, fontSize = 9.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
        AppTabRegistry.entries.forEach { item ->
            val canHide = item.removable && !item.core
            val isVisible = !canHide || item.id !in draftHidden
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(7.dp))
                    .background(palette.surface).border(1.dp, palette.border, RoundedCornerShape(7.dp)).padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.label, color = palette.textPrimary, fontSize = 8.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        Text("${item.kind} • ${if (isVisible) "VISÍVEL" else "OCULTA"} • ${if (canHide) "CANDIDATA • TEMPORÁRIA" else "PROTEGIDA"}",
                            color = if (canHide) palette.accentActive else palette.textSecondary, fontSize = 7.sp)
                    }
                    if (canHide) {
                        Checkbox(checked = !isVisible, onCheckedChange = { hide ->
                            draftHidden = if (hide) draftHidden + item.id else draftHidden - item.id
                        })
                    } else {
                        Text("PROTEGIDA", color = palette.accentActive, fontSize = 7.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                }
                Text("Destino: ${item.destination}", color = palette.textSecondary, fontSize = 7.sp)
                Text("Origem: ${item.sourceFile}", color = palette.textSecondary, fontSize = 6.sp)
            }
        }
        Text("A gravação/vídeo não apareceu como destino de menu independente no código de navegação inspecionado. O gerenciador não remove nem altera essa função.",
            color = palette.textSecondary, fontSize = 7.sp)
        Spacer(Modifier.size(4.dp))
    }
    if (confirmApply) {
        AlertDialog(
            onDismissRequest = { confirmApply = false },
            title = { Text("Desativar temporariamente?") },
            text = { Text("Somente os atalhos selecionados serão ocultados do menu. Nenhum arquivo, módulo, serviço, motor, callback ou função será apagado. Você poderá reativar os atalhos a qualquer momento.") },
            confirmButton = { TextButton(onClick = {
                runCatching { AppTabRegistry.saveHidden(context, draftHidden) }
                    .onSuccess { savedHidden = draftHidden; status = "Ocultação temporária salva. Nenhum código foi excluído." }
                    .onFailure { status = "Falha ao salvar: ${it.message}" }
                confirmApply = false
            }) { Text("DESATIVAR") } },
            dismissButton = { TextButton(onClick = { confirmApply = false }) { Text("CANCELAR") } }
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reativar todos os atalhos?") },
            text = { Text("Todos os atalhos temporariamente ocultos voltarão a ficar visíveis. Nenhum módulo será instalado ou removido.") },
            confirmButton = { TextButton(onClick = {
                AppTabRegistry.restoreDefaults(context)
                savedHidden = emptySet()
                draftHidden = emptySet()
                status = "Todos os atalhos foram reativados."
                confirmReset = false
            }) { Text("REATIVAR TUDO") } },
            dismissButton = { TextButton(onClick = { confirmReset = false }) { Text("CANCELAR") } }
        )
    }
}
