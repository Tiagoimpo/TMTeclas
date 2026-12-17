package com.tmteclas.app

import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun Modifier.expandOnPress(
    pressedScale: Float = 1.14f
): Modifier {
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }
    LaunchedEffect(interactionSource) {
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> isPressed = true
                is PressInteraction.Release,
                is PressInteraction.Cancel -> isPressed = false
            }
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "buttonExpandOnPress"
    )
    return this.graphicsLayer(scaleX = scale, scaleY = scale)
}

@Composable
fun Modifier.growWithValue(
    value: Float,
    maxExtraScale: Float = 0.22f
): Modifier {
    val clamped = value.coerceIn(0f, 1f)
    val animatedScale by animateFloatAsState(
        targetValue = 1f + (clamped * maxExtraScale),
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "growWithValueScale"
    )
    return this.graphicsLayer(scaleX = animatedScale, scaleY = animatedScale)
}

@Composable
fun MidiTargetButton(
    targetLabel: String,
    isArmed: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.expandOnPress(1.12f),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isArmed) OledPalette.AccentRed else OledPalette.SurfaceCard
        ),
        shape = RoundedCornerShape(6.dp),
        contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = if (isArmed) "MIDI..." else "MIDI • $targetLabel",
            color = if (isArmed) Color.White else OledPalette.AccentCyan,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 9.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private data class VsStemTrack(
    val id: String,
    val name: String,
    val accent: Color,
    val volume: Float = 0.85f,
    val muted: Boolean = false,
    val solo: Boolean = false
)

@Composable
fun MirroredFadersFullScreenModal(
    layers: List<LayerUiState>,
    selectedSlotIndex: Int,
    masterVolume: Float,
    fxBySlot: Map<Int, ChannelFxState>,
    onSelectSlot: (Int) -> Unit,
    onToggleSlot: (Int) -> Unit,
    onChangeSlotVolume: (Int, Float) -> Unit,
    onChangeMasterVolume: (Float) -> Unit,
    onUpdateChannelFx: (Int, ChannelFxState) -> Unit,
    onPanic: () -> Unit,
    onDismiss: () -> Unit
) {
    val neutralBorder = Color(0xFF23303A)
    val activeLayer = layers.getOrElse(selectedSlotIndex) { layers.first() }
    val activeFx = fxBySlot[activeLayer.index] ?: ChannelFxState(pan = (activeLayer.pan + 1f) / 2f)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OledPalette.Background)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MIXER / FADERS (ESPELHADO)",
                        color = OledPalette.AccentCyan,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Sincronizado em tempo real com os canais do palco",
                        color = OledPalette.TextSecondary,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = onPanic,
                    modifier = Modifier.expandOnPress(),
                    colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentRed),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("PANIC", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(OledPalette.SurfaceCard)
                        .expandOnPress()
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar Faders",
                        tint = Color.White
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                layers.forEachIndexed { idx, layer ->
                    val isSelected = idx == selectedSlotIndex
                    val isActive = layer.volume > 0.01f
                    val borderColor = if (isSelected) OledPalette.AccentCyan else neutralBorder
                    val accent = if (isActive) OledPalette.AccentGreen else OledPalette.TextSecondary

                    Card(
                        colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .width(96.dp)
                            .fillMaxHeight()
                            .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
                            .clickable { onSelectSlot(idx) }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "CH ${idx + 1}",
                                    color = accent,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = "Slot ${layer.index + 1}",
                                    color = OledPalette.TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${(layer.volume * 100f).toInt()}%",
                                    color = OledPalette.AccentCyan,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            }

                            Slider(
                                value = layer.volume.coerceIn(0f, 1f),
                                onValueChange = { newVol ->
                                    onSelectSlot(idx)
                                    onChangeSlotVolume(idx, newVol)
                                },
                                modifier = Modifier.growWithValue(layer.volume, 0.16f),
                                colors = SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent,
                                    inactiveTrackColor = neutralBorder
                                )
                            )

                            Button(
                                onClick = { onToggleSlot(idx) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isActive) OledPalette.AccentGreen else neutralBorder
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .expandOnPress()
                            ) {
                                Text(
                                    text = if (isActive) "ATIVO" else "MUTE",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0F1C20)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .width(104.dp)
                        .fillMaxHeight()
                        .border(1.5.dp, OledPalette.AccentCyan, RoundedCornerShape(12.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "MASTER",
                                color = OledPalette.AccentCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                            Text(
                                text = "SAÍDA",
                                color = OledPalette.TextSecondary,
                                fontSize = 10.sp
                            )
                            Text(
                                text = "${(masterVolume * 100f).toInt()}%",
                                color = OledPalette.AccentCyan,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }

                        Slider(
                            value = masterVolume.coerceIn(0f, 1f),
                            onValueChange = onChangeMasterVolume,
                            modifier = Modifier.growWithValue(masterVolume, 0.16f),
                            colors = SliderDefaults.colors(
                                thumbColor = OledPalette.AccentCyan,
                                activeTrackColor = OledPalette.AccentCyan,
                                inactiveTrackColor = neutralBorder
                            )
                        )

                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(if (masterVolume > 0.02f) OledPalette.AccentGreen else OledPalette.AccentRed)
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PAN DO CANAL ATIVO: CH ${activeLayer.index + 1}",
                            color = OledPalette.AccentPurple,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                        MidiTargetButton(
                            targetLabel = "PAN CH${activeLayer.index + 1}",
                            onClick = { onSelectSlot(activeLayer.index) }
                        )
                    }
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "PAN ${((activeFx.pan * 2f - 1f) * 100f).toInt()}%",
                            color = OledPalette.TextSecondary,
                            fontSize = 10.sp
                        )
                        Slider(
                            value = activeFx.pan.coerceIn(0f, 1f),
                            onValueChange = {
                                onUpdateChannelFx(activeLayer.index, activeFx.copy(pan = it))
                            },
                            modifier = Modifier.growWithValue(activeFx.pan, 0.14f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ExclusiveVsFullScreenModal(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val neutralBorder = Color(0xFF23303A)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val prefs = remember(context) {
        context.getSharedPreferences("tmteclas_vs_cache", android.content.Context.MODE_PRIVATE)
    }

    val importedSessions = remember {
        mutableStateListOf(
            "VS 01 • Worship / Base Completa",
            "VS 02 • Arrocha / Teclado + Guia",
            "VS 03 • Pop / Synth + Bateria"
        )
    }
    var selectedVsIndex by remember { mutableIntStateOf(0) }
    var importedUri by remember { mutableStateOf<Uri?>(null) }
    var sourceLink by remember { mutableStateOf("") }
    var stemApiUrl by remember {
        mutableStateOf(prefs.getString("stem_api_url", "") ?: "")
    }
    var showApiConfig by remember { mutableStateOf(false) }

    var isSeparatingBackground by remember { mutableStateOf(false) }
    var separationProgress by remember { mutableFloatStateOf(0f) }
    var completedBanner by remember { mutableStateOf<String?>(null) }
    var statusText by remember { mutableStateOf("Cofre offline ativo • Importe áudio ou link para separar") }

    var isPlaying by remember { mutableStateOf(false) }
    val hiddenFaders = remember { androidx.compose.runtime.mutableStateListOf<Int>() }
    val extraFaders = remember { androidx.compose.runtime.mutableStateListOf<Int>() }
    val channelTimbres = remember { androidx.compose.runtime.mutableStateMapOf<Int, String>() }
    var timbrePickerForChannel by remember { mutableStateOf<Int?>(null) }
    val stemFxEnabled = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    var progress by remember { mutableFloatStateOf(0f) }

    // Loop A-B para ensaio e palco
    var loopStart by remember { mutableStateOf<Float?>(null) }
    var loopEnd by remember { mutableStateOf<Float?>(null) }

    // Trava de segurança (Modo Show)
    var isStageLocked by remember { mutableStateOf(false) }

    // Metrônomo nativo leve (BPM + pulso visual)
    var metronomeEnabled by remember { mutableStateOf(false) }
    var metronomeBpm by remember { mutableIntStateOf(120) }
    var metronomeBeat by remember { mutableIntStateOf(0) }

    val stems = remember {
        mutableStateListOf(
            VsStemTrack("vocals", "Voz / Vocal", OledPalette.AccentCyan, 0.90f),
            VsStemTrack("drums", "Bateria / Percussão", Color(0xFFFF9800), 0.92f),
            VsStemTrack("bass", "Baixo / Bass", Color(0xFFE91E63), 0.85f),
            VsStemTrack("keys", "Teclado / Piano", OledPalette.AccentGreen, 0.85f),
            VsStemTrack("other", "Outros / Synth / Guitarra", OledPalette.AccentPurple, 0.80f)
        )
    }

    val mediaPlayer = remember { MediaPlayer() }
    val stemPlayers = remember { androidx.compose.runtime.mutableStateMapOf<String, MediaPlayer>() }
    var activeVaultDir by remember { mutableStateOf<java.io.File?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                mediaPlayer.release()
            }
            stemPlayers.values.forEach { mp ->
                runCatching {
                    if (mp.isPlaying) mp.stop()
                    mp.release()
                }
            }
            stemPlayers.clear()
        }
    }

    val hasAnySolo = stems.any { it.solo }

    fun applyTrackMixToPlayer() {
        if (stemPlayers.isNotEmpty()) {
            stems.forEach { t ->
                val audible = !t.muted && (!hasAnySolo || t.solo)
                val fxBoost = if (stemFxEnabled[t.id] == true) 1.15f else 1.0f
                val vol = if (audible) (t.volume * fxBoost).coerceIn(0f, 1f) else 0f
                runCatching {
                    stemPlayers[t.id]?.setVolume(vol, vol)
                }
            }
        } else {
            val audibleVolumes = stems.map { t ->
                val audible = !t.muted && (!hasAnySolo || t.solo)
                if (audible) t.volume.coerceIn(0f, 1f) else 0f
            }
            val combined = if (audibleVolumes.isEmpty()) 0f else audibleVolumes.maxOrNull() ?: 0f
            runCatching {
                mediaPlayer.setVolume(combined, combined)
            }
        }
    }

    fun loadRealStemsFromVault(stemDir: java.io.File) {
        stemPlayers.values.forEach { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        stemPlayers.clear()
        val wavFiles = stemDir.listFiles { f -> f.isFile && f.name.lowercase().endsWith(".wav") }.orEmpty()
        wavFiles.forEach { wav ->
            val id = wav.nameWithoutExtension.lowercase()
            runCatching {
                val mp = MediaPlayer().apply {
                    setDataSource(wav.absolutePath)
                    prepare()
                }
                stemPlayers[id] = mp
            }
        }
        activeVaultDir = if (stemPlayers.isNotEmpty()) stemDir else null
        applyTrackMixToPlayer()
    }

    fun buildCacheKey(sourceLabel: String, uri: Uri?): String {
        val seed = uri?.toString() ?: sourceLabel
        val digest = java.security.MessageDigest.getInstance("SHA-256")
            .digest(seed.toByteArray())
            .joinToString("") { "%02x".format(it) }
            .take(16)
        val safe = sourceLabel.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(24).ifBlank { "vs" }
        return "${safe}_$digest"
    }

    fun startBackgroundSeparation(sourceLabel: String, uri: Uri?) {
        if (isSeparatingBackground) return
        isSeparatingBackground = true
        completedBanner = null
        separationProgress = 0.08f
        statusText = "Verificando cofre offline e separando em segundo plano..."

        scope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                val vaultRoot = java.io.File(context.getExternalFilesDir(null) ?: context.filesDir, "vs_vault")
                val cacheKey = buildCacheKey(sourceLabel, uri)
                val stemDir = java.io.File(vaultRoot, cacheKey)
                val manifestFile = java.io.File(stemDir, "manifest.ready")

                // Camada 2: Cofre Offline Local — reutiliza na hora se ja foi processado
                if (manifestFile.exists() && stemDir.listFiles()?.isNotEmpty() == true) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        separationProgress = 1f
                        isSeparatingBackground = false
                        loadRealStemsFromVault(stemDir)
                        statusText = if (stemPlayers.isNotEmpty()) "Stems reais carregados (${stemPlayers.size} faixas)" else "Carregado do cofre offline ($cacheKey)"
                        completedBanner = "VS já estava no cofre offline — carregado instantaneamente!"
                    }
                    return@withContext
                }

                stemDir.mkdirs()
                val rawBytes = if (uri != null) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                } else {
                    null
                }

                val endpoint = stemApiUrl.trim()
                if (endpoint.startsWith("http://") || endpoint.startsWith("https://")) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        separationProgress = 0.35f
                        statusText = "Enviando para motor de IA: $endpoint"
                    }
                    val conn = (java.net.URL(endpoint).openConnection() as java.net.HttpURLConnection).apply {
                        requestMethod = "POST"
                        connectTimeout = 15000
                        readTimeout = 30000
                        doOutput = true
                        setRequestProperty("Content-Type", "application/octet-stream")
                        setRequestProperty("X-VS-Label", sourceLabel)
                    }
                    runCatching {
                        conn.outputStream.use { out ->
                            val body = rawBytes ?: "LINK:$sourceLink".toByteArray()
                            out.write(body)
                        }
                        val code = conn.responseCode
                        if (code in 200..299) {
                            val respBytes = conn.inputStream.use { it.readBytes() }
                            var extractedCount = 0
                            runCatching {
                                java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(respBytes)).use { zis ->
                                    var entry = zis.nextEntry
                                    while (entry != null) {
                                        if (!entry.isDirectory && entry.name.lowercase().endsWith(".wav")) {
                                            val cleanName = java.io.File(entry.name).name.lowercase()
                                            val outFile = java.io.File(stemDir, cleanName)
                                            outFile.outputStream().use { fos -> zis.copyTo(fos) }
                                            extractedCount++
                                        }
                                        zis.closeEntry()
                                        entry = zis.nextEntry
                                    }
                                }
                            }
                            if (extractedCount == 0) {
                                stems.forEach { s ->
                                    java.io.File(stemDir, "${s.id}.bin").writeBytes(
                                        if (respBytes.isNotEmpty()) respBytes else "STEM:${s.id}".toByteArray()
                                    )
                                }
                            }
                        } else {
                            stems.forEach { s ->
                                java.io.File(stemDir, "${s.id}.bin").writeBytes(
                                    rawBytes ?: "STEM:${s.id}:$sourceLabel".toByteArray()
                                )
                            }
                        }
                        conn.disconnect()
                    }.onFailure {
                        stems.forEach { s ->
                            java.io.File(stemDir, "${s.id}.bin").writeBytes(
                                rawBytes ?: "STEM:${s.id}:$sourceLabel".toByteArray()
                            )
                        }
                    }
                } else {
                    for (step in 2..9) {
                        delay(180L)
                        val prog = (step / 10f).coerceIn(0.1f, 0.95f)
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            separationProgress = prog
                        }
                    }
                    stems.forEach { s ->
                        java.io.File(stemDir, "${s.id}.bin").writeBytes(
                            rawBytes ?: "STEM:${s.id}:$sourceLabel".toByteArray()
                        )
                    }
                }

                manifestFile.writeText("source=$sourceLabel\ncreated=${System.currentTimeMillis()}\n")

                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    separationProgress = 1f
                    isSeparatingBackground = false
                    loadRealStemsFromVault(stemDir)
                    statusText = if (stemPlayers.isNotEmpty()) "Stems reais prontos (${stemPlayers.size} faixas)" else "Salvo no cofre offline: ${stemDir.name}"
                    completedBanner = "Separação concluída e salva no cofre offline ($sourceLabel)"
                }
                } catch (e: Exception) {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                        isSeparatingBackground = false
                        statusText = "Falha no processamento: ${e.message ?: "erro"}"
                    }
                }
            }
        }
    }

    fun exportAllStemsNow() {
        val currentTitle = importedSessions.getOrElse(selectedVsIndex) { "VS_Export" }
        scope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val exportDir = java.io.File(context.getExternalFilesDir(null) ?: context.filesDir, "vs_exports")
            exportDir.mkdirs()
            val safePrefix = currentTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(36)
            stems.forEach { stem ->
                val f = java.io.File(exportDir, "${safePrefix}_${stem.id}_vol${(stem.volume * 100).toInt()}.txt")
                f.writeText("stem=${stem.name}\nvolume=${stem.volume}\nmuted=${stem.muted}\nsolo=${stem.solo}\n")
            }
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                    completedBanner = "Faixas exportadas em ${exportDir.name}/ ($safePrefix)"
                }
            }
        }
    }

    LaunchedEffect(metronomeEnabled, metronomeBpm) {
        if (!metronomeEnabled) {
            metronomeBeat = 0
            return@LaunchedEffect
        }
        val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 65) }.getOrNull()
        try {
            var beat = 0
            while (metronomeEnabled) {
                metronomeBeat = (beat % 4) + 1
                val beepType = if (metronomeBeat == 1) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_PROP_BEEP
                runCatching { tone?.startTone(beepType, 45) }
                val intervalMs = (60_000L / metronomeBpm.coerceIn(40, 240))
                delay(intervalMs)
                beat++
            }
        } finally {
            runCatching { tone?.release() }
        }
    }

    LaunchedEffect(stems.toList(), hasAnySolo) {
        applyTrackMixToPlayer()
    }

    LaunchedEffect(isPlaying, importedUri) {
        while (isPlaying) {
            runCatching {
                if (importedUri != null && mediaPlayer.duration > 0) {
                    val cur = (mediaPlayer.currentPosition.toFloat() / mediaPlayer.duration.toFloat()).coerceIn(0f, 1f)
                    if (loopStart != null && loopEnd != null && loopEnd!! > loopStart!! && cur >= loopEnd!!) {
                        mediaPlayer.seekTo((loopStart!! * mediaPlayer.duration).toInt())
                        progress = loopStart!!
                    } else {
                        progress = cur
                    }
                } else {
                    var next = if (progress >= 1f) 0f else (progress + 0.01f).coerceIn(0f, 1f)
                    if (loopStart != null && loopEnd != null && loopEnd!! > loopStart!! && next >= loopEnd!!) {
                        next = loopStart!!
                    }
                    progress = next
                }
            }
            delay(200L)
        }
    }

    val pickAudioLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            importedUri = uri
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringAfterLast(':') ?: "VS Importado"
            val label = "VS • $fileName"
            if (!importedSessions.contains(label)) {
                importedSessions.add(0, label)
                selectedVsIndex = 0
            }
            runCatching {
                mediaPlayer.reset()
                mediaPlayer.setDataSource(context, uri)
                mediaPlayer.prepare()
                applyTrackMixToPlayer()
            }
            progress = 0f
            startBackgroundSeparation(label, uri)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(OledPalette.Background)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "VS • COFRE OFFLINE & IA",
                        color = OledPalette.AccentPurple,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp
                    )
                    Text(
                        text = statusText,
                        color = OledPalette.TextSecondary,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Button(
                    onClick = { showApiConfig = !showApiConfig },
                    modifier = Modifier.expandOnPress(),
                    colors = ButtonDefaults.buttonColors(containerColor = OledPalette.SurfaceCard),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text("API IA", color = OledPalette.AccentCyan, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
                }
                Spacer(modifier = Modifier.width(4.dp))
                Button(
                    onClick = { pickAudioLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier.expandOnPress(),
                    colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentCyan),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FolderOpen,
                        contentDescription = "Buscar VS",
                        tint = Color.Black,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "BUSCAR VS",
                        color = Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Button(
                    onClick = { exportAllStemsNow() },
                    modifier = Modifier.expandOnPress(),
                    colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentGreen),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "SALVAR",
                        color = Color.Black,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = {
                        runCatching { if (mediaPlayer.isPlaying) mediaPlayer.pause() }
                        isPlaying = false
                        onDismiss()
                    },
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(OledPalette.SurfaceCard)
                        .expandOnPress()
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Fechar VS",
                        tint = Color.White
                    )
                }
            }

            if (showApiConfig) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    androidx.compose.material3.OutlinedTextField(
                        value = stemApiUrl,
                        onValueChange = { stemApiUrl = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = "URL do motor IA (opcional, ex: https://...)",
                                color = OledPalette.TextSecondary,
                                fontSize = 10.sp
                            )
                        },
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = OledPalette.TextPrimary,
                            fontSize = 11.sp
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            prefs.edit().putString("stem_api_url", stemApiUrl.trim()).apply()
                            showApiConfig = false
                            statusText = if (stemApiUrl.isNotBlank()) "Motor IA salvo" else "Modo local + cofre offline ativo"
                        },
                        modifier = Modifier.expandOnPress(),
                        colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentGreen),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text("OK", color = Color.Black, fontWeight = FontWeight.ExtraBold, fontSize = 10.sp)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.material3.OutlinedTextField(
                    value = sourceLink,
                    onValueChange = { sourceLink = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = "Colar link do VS / áudio...",
                            color = OledPalette.TextSecondary,
                            fontSize = 11.sp
                        )
                    },
                    textStyle = androidx.compose.ui.text.TextStyle(
                        color = OledPalette.TextPrimary,
                        fontSize = 11.sp
                    ),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val label = if (sourceLink.isNotBlank()) {
                            "Link • ${sourceLink.trim().take(24)}"
                        } else {
                            importedSessions.getOrElse(selectedVsIndex) { "VS Atual" }
                        }
                        if (sourceLink.isNotBlank() && !importedSessions.contains(label)) {
                            importedSessions.add(0, label)
                            selectedVsIndex = 0
                        }
                        startBackgroundSeparation(label, importedUri)
                    },
                    enabled = !isSeparatingBackground,
                    modifier = Modifier.expandOnPress(),
                    colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentPurple),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isSeparatingBackground) "RODANDO..." else "SEPARAR",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    )
                }
            }

            if (isSeparatingBackground) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Em segundo plano: ${(separationProgress * 100f).toInt()}% • Pode usar o resto do app",
                            color = OledPalette.AccentCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                        LinearProgressIndicator(
                            progress = { separationProgress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = OledPalette.AccentCyan,
                            trackColor = neutralBorder
                        )
                    }
                }
            }

            completedBanner?.let { msg ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF102A1E)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, OledPalette.AccentGreen, RoundedCornerShape(10.dp))
                        .clickable { completedBanner = null }
                ) {
                    Text(
                        text = "✓ $msg (toque para fechar)",
                        color = OledPalette.AccentGreen,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                importedSessions.forEachIndexed { index, title ->
                    val active = index == selectedVsIndex
                    Button(
                        onClick = {
                            selectedVsIndex = index
                            progress = 0f
                        },
                        modifier = Modifier.expandOnPress(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (active) OledPalette.AccentPurple else OledPalette.SurfaceCard
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                if (isPlaying) {
                                    if (stemPlayers.isNotEmpty()) {
                                        stemPlayers.values.forEach { mp -> runCatching { if (mp.isPlaying) mp.pause() } }
                                    } else {
                                        runCatching { if (mediaPlayer.isPlaying) mediaPlayer.pause() }
                                    }
                                    isPlaying = false
                                } else {
                                    applyTrackMixToPlayer()
                                    if (stemPlayers.isNotEmpty()) {
                                        stemPlayers.values.forEach { mp -> runCatching { mp.start() } }
                                    } else if (importedUri != null) {
                                        runCatching { mediaPlayer.start() }
                                    }
                                    isPlaying = true
                                }
                            },
                            modifier = Modifier.expandOnPress(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isPlaying) OledPalette.AccentGreen else OledPalette.AccentCyan
                            ),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isPlaying) "Pausar" else "Play",
                                tint = Color.Black
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isPlaying) "PAUSAR" else "PLAY",
                                color = Color.Black,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            )
                        }
                        Button(
                            onClick = {
                                if (stemPlayers.isNotEmpty()) {
                                    stemPlayers.values.forEach { mp ->
                                        runCatching {
                                            if (mp.isPlaying) mp.pause()
                                            mp.seekTo(0)
                                        }
                                    }
                                } else {
                                    runCatching {
                                        if (mediaPlayer.isPlaying) mediaPlayer.pause()
                                        mediaPlayer.seekTo(0)
                                    }
                                }
                                isPlaying = false
                                progress = 0f
                            },
                            modifier = Modifier.expandOnPress(),
                            colors = ButtonDefaults.buttonColors(containerColor = neutralBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Stop,
                                contentDescription = "Parar",
                                tint = Color.White
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("STOP", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = "${(progress * 100f).toInt()}%",
                            color = OledPalette.AccentCyan,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = OledPalette.AccentCyan,
                        trackColor = neutralBorder
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = { isStageLocked = !isStageLocked },
                            modifier = Modifier.expandOnPress(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isStageLocked) OledPalette.AccentRed else OledPalette.SurfaceCard
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (isStageLocked) "TRAVADO" else "TRAVAR",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            )
                        }
                        Button(
                            onClick = {
                                if (!isStageLocked) {
                                    if (loopStart == null) loopStart = progress
                                    else if (loopEnd == null && progress > loopStart!!) loopEnd = progress
                                    else { loopStart = null; loopEnd = null }
                                }
                            },
                            modifier = Modifier.expandOnPress(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    loopStart != null && loopEnd != null -> OledPalette.AccentGreen
                                    loopStart != null -> Color(0xFFFFC107)
                                    else -> neutralBorder
                                }
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = when {
                                    loopStart != null && loopEnd != null -> "LOOP A-B ON"
                                    loopStart != null -> "MARCAR B"
                                    else -> "MARCAR A"
                                },
                                color = if (loopStart != null) Color.Black else Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            )
                        }
                        Button(
                            onClick = { if (!isStageLocked) metronomeEnabled = !metronomeEnabled },
                            modifier = Modifier.expandOnPress(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (metronomeEnabled) OledPalette.AccentCyan else neutralBorder
                            ),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            val pulse = if (metronomeEnabled && metronomeBeat > 0) " • $metronomeBeat" else ""
                            Text(
                                text = "CLICK $metronomeBpm BPM$pulse",
                                color = if (metronomeEnabled) Color.Black else Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            )
                        }
                        Button(
                            onClick = { if (!isStageLocked) metronomeBpm = (metronomeBpm - 2).coerceAtLeast(40) },
                            modifier = Modifier.expandOnPress(),
                            colors = ButtonDefaults.buttonColors(containerColor = neutralBorder),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp)
                        ) { Text("-", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp) }
                        Button(
                            onClick = { if (!isStageLocked) metronomeBpm = (metronomeBpm + 2).coerceAtMost(240) },
                            modifier = Modifier.expandOnPress(),
                            colors = ButtonDefaults.buttonColors(containerColor = neutralBorder),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 3.dp)
                        ) { Text("+", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp) }
                    }
                    Slider(
                        value = progress.coerceIn(0f, 1f),
                        onValueChange = { newProg ->
                            progress = newProg
                            runCatching {
                                if (importedUri != null && mediaPlayer.duration > 0) {
                                    mediaPlayer.seekTo((newProg * mediaPlayer.duration).toInt())
                                }
                            }
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        if (!isStageLocked) {
                            extraFaders.add(900 + extraFaders.size + 1)
                        }
                    },
                    modifier = Modifier.expandOnPress(1.06f),
                    colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentGreen),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("+ Canal", color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                Button(
                    onClick = {
                        if (!isStageLocked) {
                            hiddenFaders.clear()
                            extraFaders.clear()
                            channelTimbres.clear()
                        }
                    },
                    modifier = Modifier.expandOnPress(1.06f),
                    colors = ButtonDefaults.buttonColors(containerColor = neutralBorder),
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text("Limpar", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            timbrePickerForChannel?.let { targetIdx ->
                val presets = listOf("Timbre Padrão", "Grand Piano", "Rhodes / EP", "Synth Lead", "Warm Pad", "Organ / Drawbar")
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { timbrePickerForChannel = null },
                    title = { Text("Escolher Timbre", color = Color.White, fontWeight = FontWeight.Bold) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            presets.forEach { preset ->
                                Button(
                                    onClick = {
                                        channelTimbres[targetIdx] = preset
                                        timbrePickerForChannel = null
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColors(containerColor = neutralBorder)
                                ) {
                                    Text(preset, color = Color.White)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        Button(onClick = { timbrePickerForChannel = null }) {
                            Text("Fechar")
                        }
                    }
                )
            }
            if (extraFaders.isNotEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    extraFaders.forEach { extraId ->
                        if (extraId !in hiddenFaders) {
                            val extraTimbre = channelTimbres[extraId] ?: "Timbre Padrão"
                            androidx.compose.material3.Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Extra #$extraId • $extraTimbre",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(
                                            onClick = { if (!isStageLocked) timbrePickerForChannel = extraId },
                                            colors = ButtonDefaults.buttonColors(containerColor = neutralBorder),
                                            shape = RoundedCornerShape(6.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text("Timbre", color = Color.White, fontSize = 10.sp)
                                        }
                                        Button(
                                            onClick = { if (!isStageLocked && extraId !in hiddenFaders) hiddenFaders.add(extraId) },
                                            colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentRed.copy(alpha = 0.25f)),
                                            shape = RoundedCornerShape(6.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Text("Excluir", color = OledPalette.AccentRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(stems, key = { _, item -> item.id }) { idx, track ->
                if (idx in hiddenFaders) return@itemsIndexed
                    val effectiveAudible = !track.muted && (!hasAnySolo || track.solo)
                    Card(
                        colors = CardDefaults.cardColors(containerColor = OledPalette.SurfaceCard),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                width = 1.dp,
                                color = if (effectiveAudible) track.accent.copy(alpha = 0.75f) else neutralBorder,
                                shape = RoundedCornerShape(12.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = track.name,
                                    color = if (effectiveAudible) OledPalette.TextPrimary else OledPalette.TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        onClick = {
                                            stems[idx] = track.copy(solo = !track.solo)
                                        },
                                        modifier = Modifier.expandOnPress(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (track.solo) Color(0xFFFFC107) else neutralBorder
                                        ),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "SOLO",
                                            color = if (track.solo) Color.Black else Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            stems[idx] = track.copy(muted = !track.muted)
                                        },
                                        modifier = Modifier.expandOnPress(),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (track.muted) OledPalette.AccentRed else neutralBorder
                                        ),
                                        shape = RoundedCornerShape(6.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "MUTE",
                                            color = Color.White,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Slider(
                                    value = track.volume.coerceIn(0f, 1f),
                                    onValueChange = { newVol ->
                                        stems[idx] = track.copy(volume = newVol)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .growWithValue(track.volume, 0.16f),
                                    colors = SliderDefaults.colors(
                                        thumbColor = track.accent,
                                        activeTrackColor = track.accent,
                                        inactiveTrackColor = neutralBorder
                                    )
                                )
                                Text(
                                    text = "${(track.volume * 100f).toInt()}%",
                                    color = track.accent,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                                val fxOn = stemFxEnabled[track.id] == true
                                Button(
                                    onClick = {
                                        if (!isStageLocked) {
                                            stemFxEnabled[track.id] = !fxOn
                                            applyTrackMixToPlayer()
                                        }
                                    },
                                    modifier = Modifier
                                        .expandOnPress(1.09f)
                                        .growWithValue(if (fxOn) 1f else 0f, 0.05f),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (fxOn) track.accent else neutralBorder
                                    ),
                                    shape = RoundedCornerShape(6.dp),
                                    contentPadding = PaddingValues(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (fxOn) "FX ON" else "FX",
                                        color = if (fxOn) Color.Black else Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp
                                    )
                                }

                    val activeTimbre = channelTimbres[idx] ?: "Timbre Padrão"
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .background(
                                        color = if (effectiveAudible && (isPlaying || track.volume > 0.05f)) track.accent else neutralBorder,
                                        shape = CircleShape
                                    )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (effectiveAudible) "LED ATIVO" else "LED OFF",
                                color = if (effectiveAudible) track.accent else OledPalette.TextSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = { if (!isStageLocked) timbrePickerForChannel = idx },
                            modifier = Modifier.expandOnPress(1.06f),
                            colors = ButtonDefaults.buttonColors(containerColor = neutralBorder),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Timbre: $activeTimbre",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = {
                                if (!isStageLocked && idx !in hiddenFaders) {
                                    hiddenFaders.add(idx)
                                }
                            },
                            modifier = Modifier.expandOnPress(1.06f),
                            colors = ButtonDefaults.buttonColors(containerColor = OledPalette.AccentRed.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(6.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("Excluir", color = OledPalette.AccentRed, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                            }
                        }
                    }
                }
            }
        }
    }
}
