package com.example.eclipse.ui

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.eclipse.data.GameSettingsEntity
import com.example.eclipse.game.engine.ActiveDialogue
import com.example.eclipse.game.engine.HudSnapshot
import com.example.eclipse.game.model.AreaId
import com.example.eclipse.game.model.RelicKind
import com.example.eclipse.game.model.WorldData
import com.example.ui.theme.EclipseBorder
import com.example.ui.theme.EclipseCrimson
import com.example.ui.theme.EclipseCyan
import com.example.ui.theme.EclipseGold
import com.example.ui.theme.EclipseIndigo
import com.example.ui.theme.EclipseMist
import com.example.ui.theme.EclipseObsidian
import com.example.ui.theme.EclipseSilver
import com.example.ui.theme.EclipseSlate
import com.example.ui.theme.EclipseSurface

@Composable
fun WorldMapOverlay(
    hud: HudSnapshot,
    onClose: () -> Unit
) {
    val rooms = remember { WorldData.rooms.values.toList() }
    val pct = ((hud.discoveredRooms.size.toFloat() / rooms.size.toFloat()) * 100).toInt()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD06080E))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 820.dp)
                .border(1.5.dp, EclipseBorder, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = EclipseSlate
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "ATLAS OF THE ECLIPSE",
                            style = MaterialTheme.typography.headlineMedium,
                            color = EclipseSilver
                        )
                        Text(
                            text = "${hud.area.displayName} — ${hud.roomName}  •  $pct% Explored",
                            style = MaterialTheme.typography.bodyMedium,
                            color = EclipseCyan
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_map_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Map", tint = EclipseSilver)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Interactive Topological Grid Map (5 cols x 4 rows)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(EclipseObsidian)
                        .border(1.dp, EclipseBorder, RoundedCornerShape(12.dp))
                        .padding(16.dp)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cols = 5
                        val rows = 4
                        val cellW = size.width / cols
                        val cellH = size.height / rows
                        val boxW = cellW * 0.72f
                        val boxH = cellH * 0.62f

                        // Draw exits/connections between discovered rooms
                        for (room in rooms) {
                            if (room.id !in hud.discoveredRooms) continue
                            val cx1 = room.mapX * cellW + cellW * 0.5f
                            val cy1 = room.mapY * cellH + cellH * 0.5f
                            for (exit in room.exits) {
                                val target = WorldData.rooms[exit.targetRoomId] ?: continue
                                if (target.id in hud.discoveredRooms) {
                                    val cx2 = target.mapX * cellW + cellW * 0.5f
                                    val cy2 = target.mapY * cellH + cellH * 0.5f
                                    drawLine(
                                        color = EclipseBorder,
                                        start = Offset(cx1, cy1),
                                        end = Offset(cx2, cy2),
                                        strokeWidth = 6f
                                    )
                                }
                            }
                        }

                        // Draw discovered room blocks
                        for (room in rooms) {
                            val discovered = room.id in hud.discoveredRooms
                            val left = room.mapX * cellW + (cellW - boxW) * 0.5f
                            val top = room.mapY * cellH + (cellH - boxH) * 0.5f
                            val areaCol = when (room.area) {
                                AreaId.FORGOTTEN_KINGDOM -> Color(0xFF475569)
                                AreaId.UNDERGROUND_FOREST -> Color(0xFF0D9488)
                                AreaId.SUNKEN_CITY -> Color(0xFF0284C7)
                                AreaId.ABYSSAL_DEPTHS -> Color(0xFF6D28D9)
                            }

                            if (discovered) {
                                drawRoundRect(
                                    color = areaCol.copy(alpha = 0.65f),
                                    topLeft = Offset(left, top),
                                    size = Size(boxW, boxH),
                                    cornerRadius = CornerRadius(10f, 10f)
                                )
                                drawRoundRect(
                                    color = if (room.id == hud.roomId) EclipseCyan else EclipseSilver.copy(alpha = 0.45f),
                                    topLeft = Offset(left, top),
                                    size = Size(boxW, boxH),
                                    cornerRadius = CornerRadius(10f, 10f),
                                    style = Stroke(width = if (room.id == hud.roomId) 5f else 2f)
                                )
                                // Boss indicator
                                if (room.bossId != null) {
                                    val defeated = room.bossId in hud.defeatedBosses
                                    drawCircle(
                                        color = if (defeated) EclipseGold else EclipseCrimson,
                                        radius = 8f,
                                        center = Offset(left + boxW - 14f, top + 14f)
                                    )
                                }
                                // Current player beacon
                                if (room.id == hud.roomId) {
                                    drawCircle(
                                        color = EclipseCyan,
                                        radius = 10f,
                                        center = Offset(left + boxW * 0.5f, top + boxH * 0.5f)
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = 4f,
                                        center = Offset(left + boxW * 0.5f, top + boxH * 0.5f)
                                    )
                                }
                            } else {
                                drawRoundRect(
                                    color = Color(0x22334155),
                                    topLeft = Offset(left, top),
                                    size = Size(boxW, boxH),
                                    cornerRadius = CornerRadius(10f, 10f),
                                    style = Stroke(width = 1.5f)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Area Legend
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    LegendDot(Color(0xFF475569), "Forgotten Kingdom")
                    LegendDot(Color(0xFF0D9488), "Underground Forest")
                    LegendDot(Color(0xFF0284C7), "Sunken City")
                    LegendDot(Color(0xFF6D28D9), "Abyssal Depths")
                    LegendDot(EclipseCyan, "You")
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = EclipseMist)
    }
}

@Composable
fun SettingsOverlay(
    settings: GameSettingsEntity,
    inGame: Boolean,
    onUpdateSettings: ((GameSettingsEntity) -> GameSettingsEntity) -> Unit,
    onReturnToTitle: () -> Unit,
    onResetSave: () -> Unit,
    onClose: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD06080E))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 580.dp)
                .fillMaxWidth()
                .border(1.5.dp, EclipseBorder, RoundedCornerShape(18.dp)),
            shape = RoundedCornerShape(18.dp),
            color = EclipseSlate
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (inGame) "PAUSED & SETTINGS" else "SETTINGS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = EclipseSilver
                    )
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_settings_button")
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close Settings", tint = EclipseSilver)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                SettingSlider(
                    label = "Music Volume",
                    value = settings.musicVolume,
                    range = 0f..1f,
                    tag = "music_volume_slider",
                    onChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } }
                )
                SettingSlider(
                    label = "SFX Volume",
                    value = settings.sfxVolume,
                    range = 0f..1f,
                    tag = "sfx_volume_slider",
                    onChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } }
                )
                SettingSlider(
                    label = "Touch Button Scale",
                    value = settings.buttonScale,
                    range = 0.75f..1.35f,
                    tag = "button_scale_slider",
                    onChange = { v -> onUpdateSettings { it.copy(buttonScale = v) } }
                )
                SettingSlider(
                    label = "Controls Opacity",
                    value = settings.controlsOpacity,
                    range = 0.35f..1f,
                    tag = "controls_opacity_slider",
                    onChange = { v -> onUpdateSettings { it.copy(controlsOpacity = v) } }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Floating Virtual Joystick", color = EclipseSilver, style = MaterialTheme.typography.bodyLarge)
                        Text("Anchors joystick wherever left thumb touches", color = EclipseMist, style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked = settings.floatingJoystick,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(floatingJoystick = c) } },
                        modifier = Modifier.testTag("floating_joystick_switch"),
                        colors = SwitchDefaults.colors(checkedThumbColor = EclipseObsidian, checkedTrackColor = EclipseCyan)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Haptic Feedback", color = EclipseSilver, style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = settings.hapticsEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(hapticsEnabled = c) } },
                        modifier = Modifier.testTag("haptics_switch"),
                        colors = SwitchDefaults.colors(checkedThumbColor = EclipseObsidian, checkedTrackColor = EclipseCyan)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (inGame) {
                        OutlinedButton(
                            onClick = onReturnToTitle,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("return_title_button")
                        ) {
                            Text("Save & Title", color = EclipseSilver)
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            if (confirmReset) onResetSave() else confirmReset = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("reset_save_button")
                    ) {
                        Text(
                            text = if (confirmReset) "Tap Again to Erase Save" else "Reset Save Data",
                            color = EclipseCrimson
                        )
                    }
                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(containerColor = EclipseCyan, contentColor = EclipseObsidian),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("resume_button")
                    ) {
                        Text(if (inGame) "Resume" else "Done", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    tag: String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = EclipseSilver, style = MaterialTheme.typography.bodyMedium)
            Text("${(value * 100).toInt()}%", color = EclipseCyan, style = MaterialTheme.typography.labelMedium)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.testTag(tag),
            colors = SliderDefaults.colors(thumbColor = EclipseCyan, activeTrackColor = EclipseCyan)
        )
    }
}

@Composable
fun DialogueOverlay(
    dialogue: ActiveDialogue,
    onAdvance: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onAdvance)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .border(1.5.dp, EclipseCyan.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                .testTag("dialogue_box"),
            shape = RoundedCornerShape(16.dp),
            color = EclipseSlate.copy(alpha = 0.94f)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${dialogue.npc.name} — ${dialogue.npc.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = EclipseGold
                    )
                    Text(
                        text = "${dialogue.lineIndex + 1}/${dialogue.npc.lines.size}  (Tap to continue)",
                        style = MaterialTheme.typography.labelMedium,
                        color = EclipseMist
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = dialogue.npc.lines[dialogue.lineIndex],
                    style = MaterialTheme.typography.bodyLarge,
                    color = EclipseSilver
                )
            }
        }
    }
}

@Composable
fun RelicUnlockOverlay(
    kind: RelicKind,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xBB05070D))
            .clickable(onClick = onDismiss)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .border(1.5.dp, EclipseGold, RoundedCornerShape(18.dp))
                .testTag("ability_unlock_modal"),
            shape = RoundedCornerShape(18.dp),
            color = EclipseSlate
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = EclipseGold, modifier = Modifier.size(38.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = kind.title.uppercase(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = EclipseGold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = kind.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = EclipseSilver
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = EclipseCyan, contentColor = EclipseObsidian),
                    modifier = Modifier.testTag("dismiss_unlock_button")
                ) {
                    Text("Claim Power", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun VictoryOverlay(
    hud: HudSnapshot,
    onContinueExploring: () -> Unit,
    onReturnToTitle: () -> Unit
) {
    val mins = hud.playTimeSeconds / 60
    val secs = hud.playTimeSeconds % 60
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC04060B))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .border(2.dp, EclipseGold, RoundedCornerShape(20.dp))
                .testTag("victory_modal"),
            shape = RoundedCornerShape(20.dp),
            color = EclipseSlate
        ) {
            Column(
                modifier = Modifier.padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = EclipseGold, modifier = Modifier.size(44.dp))
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "ECLIPSE RESTORED",
                    style = MaterialTheme.typography.headlineLarge,
                    color = EclipseGold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Solarius has fallen. Dawn pierces the Forgotten Kingdom once more.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = EclipseSilver
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Rooms Discovered: ${hud.discoveredRooms.size}/${WorldData.rooms.size}  •  Time: %02d:%02d".format(mins, secs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = EclipseCyan
                )
                Spacer(modifier = Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedButton(onClick = onReturnToTitle, modifier = Modifier.testTag("victory_title_button")) {
                        Text("Title Screen", color = EclipseSilver)
                    }
                    Button(
                        onClick = onContinueExploring,
                        colors = ButtonDefaults.buttonColors(containerColor = EclipseCyan, contentColor = EclipseObsidian),
                        modifier = Modifier.testTag("victory_explore_button")
                    ) {
                        Text("Keep Exploring", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
