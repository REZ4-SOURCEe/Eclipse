package com.example.eclipse.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.eclipse.data.SaveSlotEntity
import com.example.eclipse.game.model.AreaId
import com.example.eclipse.game.model.WorldData
import com.example.ui.theme.EclipseBorder
import com.example.ui.theme.EclipseCyan
import com.example.ui.theme.EclipseGold
import com.example.ui.theme.EclipseMist
import com.example.ui.theme.EclipseObsidian
import com.example.ui.theme.EclipseSilver
import com.example.ui.theme.EclipseSlate
import kotlin.math.sin

@Composable
fun TitleScreen(
    saveSlot: SaveSlotEntity?,
    onContinue: () -> Unit,
    onNewGame: () -> Unit,
    onOpenSettings: () -> Unit
) {
    var animTime by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) animTime += ((now - last) / 1e9f).coerceAtMost(0.05f)
                last = now
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(EclipseObsidian)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_title_backdrop),
            contentDescription = "Eclipse hand-painted cathedral backdrop",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Atmospheric scrim & drifting ash embers
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(Color(0xD806080E), Color(0x6606080E), Color(0x9906080E))
                    )
                )
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            for (i in 0 until 26) {
                val fx = ((i * 173 + animTime * (18f + (i % 5) * 6f)) % size.width)
                val fy = (size.height - ((i * 97 + animTime * (28f + (i % 4) * 9f)) % size.height))
                val r = 2f + (i % 3) * 1.5f
                val alpha = 0.25f + 0.25f * sin(animTime * 2f + i)
                drawCircle(
                    color = if (i % 3 == 0) EclipseCyan.copy(alpha = alpha) else EclipseSilver.copy(alpha = alpha),
                    radius = r,
                    center = Offset(fx, fy)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 40.dp, vertical = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "A DARK FANTASY METROIDVANIA",
                    style = MaterialTheme.typography.labelMedium,
                    color = EclipseCyan,
                    letterSpacing = 3.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "ECLIPSE",
                    style = MaterialTheme.typography.displayLarge,
                    color = EclipseSilver
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Descend through four forgotten realms, master blade and shadow, and restore the blackened sun.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = EclipseMist
                )

                Spacer(modifier = Modifier.height(28.dp))

                if (saveSlot != null && saveSlot.hasStarted) {
                    val areaLabel = runCatching { AreaId.valueOf(saveSlot.currentArea).displayName }
                        .getOrDefault("Forgotten Kingdom")
                    val mins = saveSlot.playTimeSeconds / 60
                    val secs = saveSlot.playTimeSeconds % 60
                    val discoveredCount = saveSlot.discoveredRoomsCsv.split(",").count { it.isNotBlank() }
                    val totalRooms = WorldData.rooms.size

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, EclipseCyan.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                            .clickable(onClick = onContinue)
                            .testTag("continue_button"),
                        color = EclipseSlate.copy(alpha = 0.88f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Continue Journey",
                                tint = EclipseCyan,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CONTINUE JOURNEY",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = EclipseSilver,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "$areaLabel  •  ${discoveredCount}/$totalRooms Rooms  •  %02d:%02d".format(mins, secs),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = EclipseMist
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, EclipseBorder, RoundedCornerShape(12.dp))
                            .clickable(onClick = onNewGame)
                            .testTag("new_game_button"),
                        color = EclipseSlate.copy(alpha = 0.82f)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "New Journey",
                                tint = EclipseGold,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "NEW JOURNEY",
                                style = MaterialTheme.typography.titleMedium,
                                color = EclipseSilver
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .height(52.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, EclipseBorder, RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenSettings)
                            .testTag("title_settings_button"),
                        color = EclipseSlate.copy(alpha = 0.82f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Settings",
                                tint = EclipseMist,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "SETTINGS",
                                style = MaterialTheme.typography.titleMedium,
                                color = EclipseSilver
                            )
                        }
                    }
                }
            }
        }
    }
}
