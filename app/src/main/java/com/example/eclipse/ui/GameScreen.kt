package com.example.eclipse.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.eclipse.game.render.BiomeArtCache
import com.example.eclipse.game.render.EclipseRenderer.renderWorld
import com.example.ui.theme.EclipseBorder
import com.example.ui.theme.EclipseCrimson
import com.example.ui.theme.EclipseCyan
import com.example.ui.theme.EclipseGold
import com.example.ui.theme.EclipseIndigo
import com.example.ui.theme.EclipseMist
import com.example.ui.theme.EclipseObsidian
import com.example.ui.theme.EclipseSilver
import com.example.ui.theme.EclipseSlate

@Composable
fun GameScreen(
    viewModel: EclipseViewModel,
    uiState: AppUiState
) {
    val context = LocalContext.current
    val artCache = remember(context) { BiomeArtCache(context) }
    var canvasSize by remember { mutableStateOf(IntSize(1280, 720)) }
    var frameTick by remember { mutableLongStateOf(0L) }

    BackHandler {
        when {
            uiState.showMap -> viewModel.toggleMap(false)
            uiState.showSettings -> viewModel.toggleSettings(false)
            else -> viewModel.toggleSettings(true)
        }
    }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.033f)
                    val viewH = 720f
                    val aspect = if (canvasSize.height > 0) canvasSize.width.toFloat() / canvasSize.height else 16f / 9f
                    val viewW = viewH * aspect
                    viewModel.tickFrame(dt, viewW, viewH)
                }
                lastNanos = now
                frameTick = now
            }
        }
    }

    val hud = uiState.hud

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EclipseObsidian)
            .onSizeChanged { canvasSize = it }
    ) {
        // 60 FPS Hand-Painted World Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick so Compose invalidates draw pass cleanly every frame
            @Suppress("UNUSED_EXPRESSION")
            frameTick
            renderWorld(viewModel.engine, artCache)
        }

        // Multi-Touch Controls Overlay
        if (!uiState.showMap && !uiState.showSettings && hud.activeDialogue == null &&
            hud.abilityUnlockModal == null && !hud.victoryModalVisible
        ) {
            TouchControlsOverlay(
                tracker = viewModel.touchTracker,
                config = uiState.touchConfig,
                energy = hud.energy,
                canHeal = hud.health < hud.maxHealth,
                interactPrompt = hud.interactPrompt
            )
        }

        // HUD Top Layer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            // Top-Left: Soul Energy Vessel + Health Masks
            Row(verticalAlignment = Alignment.CenterVertically) {
                SoulVesselOrb(
                    energy = hud.energy,
                    maxEnergy = hud.maxEnergy
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (i in 0 until hud.maxHealth) {
                            val filled = i < hud.health
                            Icon(
                                imageVector = if (filled) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (filled) "Health mask intact" else "Health mask empty",
                                tint = if (filled) EclipseSilver else Color(0xFF475569),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    if (hud.unlockedAbilities.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (ab in hud.unlockedAbilities) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = EclipseSlate.copy(alpha = 0.78f),
                                    modifier = Modifier.border(1.dp, EclipseIndigo.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                                ) {
                                    Text(
                                        text = ab.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = EclipseCyan,
                                        fontSize = 10.sp,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Top-Right: Room Pill + Map + Pause
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EclipseSlate.copy(alpha = 0.76f),
                    modifier = Modifier.border(1.dp, EclipseBorder, RoundedCornerShape(12.dp))
                ) {
                    Text(
                        text = hud.roomName,
                        style = MaterialTheme.typography.labelMedium,
                        color = EclipseSilver,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                IconButton(
                    onClick = { viewModel.toggleMap(true) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(EclipseSlate.copy(alpha = 0.8f))
                        .border(1.dp, EclipseBorder, CircleShape)
                        .testTag("map_button")
                ) {
                    Icon(Icons.Filled.Map, contentDescription = "Open World Map", tint = EclipseCyan)
                }

                IconButton(
                    onClick = { viewModel.toggleSettings(true) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(EclipseSlate.copy(alpha = 0.8f))
                        .border(1.dp, EclipseBorder, CircleShape)
                        .testTag("pause_button")
                ) {
                    Icon(Icons.Filled.Pause, contentDescription = "Pause and Settings", tint = EclipseSilver)
                }
            }
        }

        // Area Name Banner
        AnimatedVisibility(
            visible = hud.areaBanner != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 56.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = (hud.areaBanner ?: "").uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = EclipseSilver,
                    letterSpacing = 3.sp
                )
                Text(
                    text = hud.areaSubtitle ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EclipseCyan
                )
            }
        }

        // Toast / Shrine / Secret Popup
        hud.promptPopup?.let { pop ->
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 18.dp)
                    .border(1.dp, EclipseGold.copy(alpha = 0.7f), RoundedCornerShape(12.dp)),
                shape = RoundedCornerShape(12.dp),
                color = EclipseSlate.copy(alpha = 0.9f)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(pop.title, style = MaterialTheme.typography.titleMedium, color = EclipseGold)
                    Text(pop.subtitle, style = MaterialTheme.typography.bodyMedium, color = EclipseSilver)
                }
            }
        }

        // Shrine / NPC Interact Pill
        hud.interactPrompt?.let { prompt ->
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 26.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.5.dp, EclipseCyan, RoundedCornerShape(22.dp))
                    .clickable { viewModel.touchTracker.triggerInteract() }
                    .testTag("interact_button"),
                color = EclipseSlate.copy(alpha = 0.92f)
            ) {
                Text(
                    text = prompt,
                    style = MaterialTheme.typography.titleMedium,
                    color = EclipseCyan,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                )
            }
        }

        // Boss Health Bar
        hud.activeBossName?.let { bName ->
            val ratio = (hud.activeBossHp.toFloat() / hud.activeBossMaxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 14.dp)
                    .widthIn(max = 440.dp)
                    .fillMaxWidth(0.55f),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "$bName  •  Phase ${hud.activeBossPhase}",
                    style = MaterialTheme.typography.titleMedium,
                    color = EclipseSilver
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xAA090B11))
                        .border(1.dp, EclipseBorder, RoundedCornerShape(6.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio)
                            .height(10.dp)
                            .background(Brush.horizontalGradient(listOf(EclipseCrimson, EclipseGold)))
                    )
                }
            }
        }

        // Overlays
        hud.activeDialogue?.let { dlg ->
            DialogueOverlay(dialogue = dlg, onAdvance = { viewModel.engine.advanceDialogue() })
        }

        hud.abilityUnlockModal?.let { relicKind ->
            RelicUnlockOverlay(kind = relicKind, onDismiss = { viewModel.engine.dismissModal() })
        }

        if (hud.victoryModalVisible) {
            VictoryOverlay(
                hud = hud,
                onContinueExploring = { viewModel.engine.dismissModal() },
                onReturnToTitle = { viewModel.returnToTitle() }
            )
        }

        if (uiState.showMap) {
            WorldMapOverlay(hud = hud, onClose = { viewModel.toggleMap(false) })
        }

        if (uiState.showSettings) {
            SettingsOverlay(
                settings = uiState.settings,
                inGame = true,
                onUpdateSettings = viewModel::updateSettings,
                onReturnToTitle = viewModel::returnToTitle,
                onResetSave = viewModel::resetSaveData,
                onClose = { viewModel.toggleSettings(false) }
            )
        }
    }
}

@Composable
private fun SoulVesselOrb(energy: Float, maxEnergy: Int) {
    val fill = (energy / maxEnergy.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Box(
        modifier = Modifier.size(54.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(color = EclipseSlate.copy(alpha = 0.9f), radius = size.minDimension * 0.46f)
            val waterTop = size.height * (1f - fill)
            drawArc(
                color = EclipseCyan.copy(alpha = 0.8f),
                startAngle = 90f - 180f * fill,
                sweepAngle = 360f * fill,
                useCenter = true,
                topLeft = Offset(size.width * 0.1f, size.height * 0.1f),
                size = Size(size.width * 0.8f, size.height * 0.8f)
            )
            @Suppress("UNUSED_VARIABLE")
            val unused = waterTop
            drawCircle(
                color = EclipseSilver.copy(alpha = 0.75f),
                radius = size.minDimension * 0.46f,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.5f)
            )
        }
        Text(
            text = "${energy.toInt()}",
            style = MaterialTheme.typography.labelMedium,
            color = EclipseSilver,
            fontWeight = FontWeight.Bold
        )
    }
}
