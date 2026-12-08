package com.example.eclipse.game.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.eclipse.game.engine.EclipseGameEngine
import com.example.eclipse.game.engine.EnemyEntity
import com.example.eclipse.game.engine.SlashDirection
import com.example.eclipse.game.model.AreaId
import com.example.eclipse.game.model.EnemyKind
import com.example.eclipse.game.model.PlatformKind
import com.example.eclipse.game.model.RelicKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class BiomeArtCache(context: Context) {
    val bgKingdom: ImageBitmap? = decodeScaled(context, R.drawable.img_bg_kingdom)
    val bgForest: ImageBitmap? = decodeScaled(context, R.drawable.img_bg_forest)
    val bgSunken: ImageBitmap? = decodeScaled(context, R.drawable.img_bg_sunken)

    private fun decodeScaled(context: Context, resId: Int): ImageBitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.RGB_565 }
            BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
        } catch (_: Throwable) {
            null
        }
    }
}

object EclipseRenderer {
    // Reusable path objects to avoid per-frame allocations in 60fps loop
    private val sharedPath = Path()
    private val cloakPath = Path()

    fun DrawScope.renderWorld(engine: EclipseGameEngine, artCache: BiomeArtCache) {
        val room = engine.currentRoom
        val viewH = 720f
        val scale = size.height / viewH
        val viewW = size.width / scale

        // Screen shake offset
        val shakeX: Float
        val shakeY: Float
        if (engine.shakeTimer > 0f) {
            val mag = engine.shakeIntensity * (engine.shakeTimer / 0.25f).coerceIn(0f, 1f)
            shakeX = sin(engine.worldTime * 67f) * mag
            shakeY = cos(engine.worldTime * 53f) * mag
        } else {
            shakeX = 0f
            shakeY = 0f
        }

        val camX = engine.cameraX + shakeX
        val camY = engine.cameraY + shakeY

        withTransform({
            scale(scale, scale, Offset.Zero)
        }) {
            drawBackdrop(room.area, camX, viewW, viewH, engine.worldTime, artCache)
            drawMidgroundSilhouettes(room.area, camX, camY, viewW, viewH, engine.worldTime)

            withTransform({
                translate(-camX, -camY)
            }) {
                drawAtmosphereRays(room.area, camX, viewW, room.height, engine.worldTime)
                drawExits(engine)
                drawPlatforms(engine, camX, viewW)
                drawBreakableWalls(engine)
                drawShrines(engine)
                drawRelics(engine)
                drawNpcs(engine)
                drawLoreStones(engine)
                drawEnemies(engine)
                drawDashGhosts(engine)
                drawPlayer(engine)
                drawSlashArc(engine)
                drawProjectiles(engine)
                drawParticles(engine)
            }

            // Atmospheric edge vignette
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0x9904060B)),
                    center = Offset(viewW * 0.5f, viewH * 0.5f),
                    radius = viewW * 0.68f
                ),
                size = Size(viewW, viewH)
            )
        }
    }

    private fun DrawScope.drawBackdrop(
        area: AreaId,
        camX: Float,
        viewW: Float,
        viewH: Float,
        time: Float,
        artCache: BiomeArtCache
    ) {
        val baseGrad = when (area) {
            AreaId.FORGOTTEN_KINGDOM -> listOf(Color(0xFF0A0E1B), Color(0xFF151D33))
            AreaId.UNDERGROUND_FOREST -> listOf(Color(0xFF061614), Color(0xFF0E2924))
            AreaId.SUNKEN_CITY -> listOf(Color(0xFF051320), Color(0xFF0B2538))
            AreaId.ABYSSAL_DEPTHS -> listOf(Color(0xFF05040A), Color(0xFF130D22))
        }
        drawRect(
            brush = Brush.verticalGradient(baseGrad),
            size = Size(viewW, viewH)
        )

        val bgImg = when (area) {
            AreaId.FORGOTTEN_KINGDOM -> artCache.bgKingdom
            AreaId.UNDERGROUND_FOREST -> artCache.bgForest
            AreaId.SUNKEN_CITY -> artCache.bgSunken
            AreaId.ABYSSAL_DEPTHS -> null
        }

        if (bgImg != null) {
            val aspect = bgImg.width.toFloat() / bgImg.height.toFloat().coerceAtLeast(1f)
            val drawH = viewH
            val drawW = drawH * aspect
            val parallaxX = -(camX * 0.16f) % drawW
            var x = parallaxX
            while (x < viewW) {
                drawImage(
                    image = bgImg,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(bgImg.width, bgImg.height),
                    dstOffset = IntOffset(x.toInt(), 0),
                    dstSize = IntSize(drawW.toInt() + 2, drawH.toInt()),
                    alpha = 0.72f
                )
                x += drawW
            }
        } else {
            // Abyssal Depths celestial eclipsed sun painting
            val ex = viewW * 0.56f - camX * 0.05f
            val ey = viewH * 0.34f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x88FBBF24), Color(0x33818CF8), Color.Transparent),
                    center = Offset(ex, ey),
                    radius = 240f
                ),
                radius = 240f,
                center = Offset(ex, ey)
            )
            drawCircle(
                color = Color(0xFFFDE68A),
                radius = 74f + sin(time * 1.6f) * 2f,
                center = Offset(ex, ey),
                style = Stroke(width = 6f)
            )
            drawCircle(
                color = Color(0xFF05040A),
                radius = 70f,
                center = Offset(ex, ey)
            )
        }
    }

    private fun DrawScope.drawMidgroundSilhouettes(
        area: AreaId,
        camX: Float,
        camY: Float,
        viewW: Float,
        viewH: Float,
        time: Float
    ) {
        val silColor = when (area) {
            AreaId.FORGOTTEN_KINGDOM -> Color(0x880E1322)
            AreaId.UNDERGROUND_FOREST -> Color(0x88071D1A)
            AreaId.SUNKEN_CITY -> Color(0x88071B2A)
            AreaId.ABYSSAL_DEPTHS -> Color(0x990A0714)
        }
        val spacing = 260f
        val offset = -(camX * 0.36f) % spacing
        var i = -1
        while (offset + i * spacing < viewW + spacing) {
            val bx = offset + i * spacing
            when (area) {
                AreaId.FORGOTTEN_KINGDOM -> {
                    // Gothic pillar & broken arch
                    drawRect(silColor, Offset(bx + 30f, 80f), Size(38f, viewH))
                    drawArc(
                        color = silColor,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(bx + 49f, 90f),
                        size = Size(210f, 160f),
                        style = Stroke(width = 22f)
                    )
                }
                AreaId.UNDERGROUND_FOREST -> {
                    // Hanging giant roots & glowing mushroom caps
                    drawLine(
                        color = silColor,
                        start = Offset(bx + 60f, 0f),
                        end = Offset(bx + 85f + sin(time + i) * 8f, 260f),
                        strokeWidth = 18f,
                        cap = StrokeCap.Round
                    )
                    drawOval(
                        color = Color(0x335EEAD4),
                        topLeft = Offset(bx + 120f, viewH - 180f),
                        size = Size(90f, 36f)
                    )
                }
                AreaId.SUNKEN_CITY -> {
                    // Submerged broken columns
                    drawRect(silColor, Offset(bx + 50f, 160f), Size(44f, viewH))
                    drawRect(silColor, Offset(bx + 38f, 150f), Size(68f, 22f))
                }
                AreaId.ABYSSAL_DEPTHS -> {
                    // Floating obsidian obelisks
                    val bob = sin(time * 1.2f + i * 1.3f) * 14f
                    sharedPath.reset()
                    sharedPath.moveTo(bx + 90f, 140f + bob)
                    sharedPath.lineTo(bx + 125f, 290f + bob)
                    sharedPath.lineTo(bx + 90f, 410f + bob)
                    sharedPath.lineTo(bx + 55f, 290f + bob)
                    sharedPath.close()
                    drawPath(sharedPath, silColor)
                }
            }
            i++
        }
    }

    private fun DrawScope.drawAtmosphereRays(
        area: AreaId,
        camX: Float,
        viewW: Float,
        roomH: Float,
        time: Float
    ) {
        val rayColor = when (area) {
            AreaId.FORGOTTEN_KINGDOM -> Color(0x16CBD5E1)
            AreaId.UNDERGROUND_FOREST -> Color(0x1A5EEAD4)
            AreaId.SUNKEN_CITY -> Color(0x1A38BDF8)
            AreaId.ABYSSAL_DEPTHS -> Color(0x18818CF8)
        }
        val startIdx = ((camX / 480f).toInt() - 1).coerceAtLeast(0)
        val endIdx = startIdx + 5
        for (idx in startIdx..endIdx) {
            val rx = idx * 480f + 120f + sin(time * 0.4f + idx) * 18f
            sharedPath.reset()
            sharedPath.moveTo(rx, 0f)
            sharedPath.lineTo(rx + 110f, 0f)
            sharedPath.lineTo(rx + 250f, roomH)
            sharedPath.lineTo(rx + 70f, roomH)
            sharedPath.close()
            drawPath(sharedPath, rayColor)
        }
    }

    private fun DrawScope.drawExits(engine: EclipseGameEngine) {
        for (exit in engine.currentRoom.exits) {
            val req = exit.requiresBossDefeated
            if (req != null && req !in engine.defeatedBosses) continue
            val r = exit.triggerRect
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0x005EEAD4), Color(0x385EEAD4))
                ),
                topLeft = Offset(r.x, r.y),
                size = Size(r.w, r.h)
            )
        }
    }

    private fun DrawScope.drawPlatforms(engine: EclipseGameEngine, camX: Float, viewW: Float) {
        val time = engine.worldTime
        for (plat in engine.currentRoom.platforms) {
            val r = plat.rect
            if (r.right < camX - 80f || r.x > camX + viewW + 80f) continue

            when (plat.kind) {
                PlatformKind.STONE, PlatformKind.MOSSY_ROOT, PlatformKind.SUNKEN_MARBLE, PlatformKind.OBSIDIAN -> {
                    val (bodyCol, trimCol, crackCol) = when (plat.kind) {
                        PlatformKind.MOSSY_ROOT -> Triple(Color(0xFF142721), Color(0xFF2DD4BF), Color(0xFF0A1613))
                        PlatformKind.SUNKEN_MARBLE -> Triple(Color(0xFF122738), Color(0xFF38BDF8), Color(0xFF091622))
                        PlatformKind.OBSIDIAN -> Triple(Color(0xFF141024), Color(0xFF818CF8), Color(0xFF090612))
                        else -> Triple(Color(0xFF1A2033), Color(0xFF64748B), Color(0xFF0E121E))
                    }
                    drawRect(bodyCol, Offset(r.x, r.y), Size(r.w, r.h))
                    // Hand-painted stone top edge highlight
                    drawRect(trimCol.copy(alpha = 0.55f), Offset(r.x, r.y), Size(r.w, 4f))
                    // Stone block masonry lines
                    val step = 76f
                    var bx = r.x + step
                    while (bx < r.right - 12f) {
                        drawLine(crackCol, Offset(bx, r.y + 4f), Offset(bx, min(r.bottom, r.y + 38f)), 2f)
                        bx += step
                    }
                    drawRect(crackCol, Offset(r.x, r.y), Size(r.w, r.h), style = Stroke(2f))
                }

                PlatformKind.ONE_WAY -> {
                    drawRoundRect(
                        color = Color(0xFF232C44),
                        topLeft = Offset(r.x, r.y),
                        size = Size(r.w, r.h),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawLine(
                        color = Color(0xFF94A3B8).copy(alpha = 0.7f),
                        start = Offset(r.x + 6f, r.y + 3f),
                        end = Offset(r.right - 6f, r.y + 3f),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                }

                PlatformKind.SPIKES -> {
                    val toothW = 22f
                    var sx = r.x
                    while (sx < r.right - 4f) {
                        sharedPath.reset()
                        sharedPath.moveTo(sx, r.bottom)
                        sharedPath.lineTo(sx + toothW * 0.5f, r.y)
                        sharedPath.lineTo(min(r.right, sx + toothW), r.bottom)
                        sharedPath.close()
                        drawPath(sharedPath, Color(0xFF334155))
                        drawPath(sharedPath, Color(0xFFFB7185).copy(alpha = 0.6f), style = Stroke(1.6f))
                        sx += toothW
                    }
                }

                PlatformKind.POGO_ORB -> {
                    val pulse = 1f + sin(time * 4f + r.x) * 0.08f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xAA5EEAD4), Color(0x225EEAD4), Color.Transparent),
                            center = Offset(r.centerX, r.centerY),
                            radius = 34f * pulse
                        ),
                        radius = 34f * pulse,
                        center = Offset(r.centerX, r.centerY)
                    )
                    drawCircle(Color(0xFF0F292E), 16f, Offset(r.centerX, r.centerY))
                    drawCircle(Color(0xFF5EEAD4), 16f, Offset(r.centerX, r.centerY), style = Stroke(3f))
                    drawCircle(Color(0xFFE2E8F0), 6f, Offset(r.centerX, r.centerY))
                }

                PlatformKind.VOID_BARRIER -> {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color(0xDD1E1B4B), Color(0xEE090814), Color(0xDD1E1B4B))
                        ),
                        topLeft = Offset(r.x, r.y),
                        size = Size(r.w, r.h)
                    )
                    for (k in 0..4) {
                        val yy = r.y + ((time * 90f + k * 32f) % r.h)
                        drawLine(
                            Color(0xFF818CF8).copy(alpha = 0.75f),
                            Offset(r.x + 4f, yy),
                            Offset(r.right - 4f, yy + 8f),
                            2.5f
                        )
                    }
                }

                PlatformKind.OBSIDIAN_SEAL -> {
                    if (plat.id !in engine.brokenSeals) {
                        drawRect(Color(0xFF1F1633), Offset(r.x, r.y), Size(r.w, r.h))
                        drawRect(Color(0xFFFBBF24), Offset(r.x, r.y), Size(r.w, r.h), style = Stroke(2.5f))
                        drawCircle(Color(0xFFFBBF24), 10f, Offset(r.centerX, r.centerY), style = Stroke(2.5f))
                    }
                }
            }
        }
    }

    private fun DrawScope.drawBreakableWalls(engine: EclipseGameEngine) {
        for (wall in engine.currentRoom.breakableWalls) {
            if (wall.id in engine.brokenWalls) continue
            val r = wall.rect
            drawRect(Color(0xFF282F44), Offset(r.x, r.y), Size(r.w, r.h))
            // Jagged glowing fissures hinting secret passage
            drawLine(Color(0xFF94A3B8), Offset(r.x + 4f, r.y + 18f), Offset(r.right - 4f, r.y + 52f), 2.5f)
            drawLine(Color(0xFF5EEAD4).copy(alpha = 0.55f), Offset(r.right - 6f, r.y + 72f), Offset(r.x + 5f, r.y + 115f), 2f)
            drawLine(Color(0xFF94A3B8), Offset(r.x + 6f, r.y + 130f), Offset(r.right - 4f, r.bottom - 14f), 2f)
        }
    }

    private fun DrawScope.drawShrines(engine: EclipseGameEngine) {
        val t = engine.worldTime
        for (shrine in engine.currentRoom.shrines) {
            val sx = shrine.x
            val sy = shrine.y
            val isActive = engine.checkpointRoomId == engine.currentRoom.id
            val glow = if (isActive) Color(0x665EEAD4) else Color(0x33818CF8)
            drawCircle(
                brush = Brush.radialGradient(listOf(glow, Color.Transparent), Offset(sx, sy - 46f), 78f),
                radius = 78f,
                center = Offset(sx, sy - 46f)
            )
            // Pedestal & Obelisk
            drawRect(Color(0xFF242D42), Offset(sx - 26f, sy - 14f), Size(52f, 14f))
            sharedPath.reset()
            sharedPath.moveTo(sx - 14f, sy - 14f)
            sharedPath.lineTo(sx - 8f, sy - 72f)
            sharedPath.lineTo(sx, sy - 86f)
            sharedPath.lineTo(sx + 8f, sy - 72f)
            sharedPath.lineTo(sx + 14f, sy - 14f)
            sharedPath.close()
            drawPath(sharedPath, Color(0xFF1A2236))
            drawPath(sharedPath, Color(0xFF5EEAD4).copy(alpha = 0.7f), style = Stroke(2f))

            // Orbiting crescent flame
            val orbY = sy - 58f + sin(t * 2.5f) * 5f
            drawCircle(Color(0xFF5EEAD4), 8f, Offset(sx, orbY))
            drawCircle(Color.White, 3.5f, Offset(sx, orbY))
        }
    }

    private fun DrawScope.drawRelics(engine: EclipseGameEngine) {
        val t = engine.worldTime
        for (relic in engine.currentRoom.relics) {
            if (relic.id in engine.collectedRelics) continue
            val bob = sin(t * 3f) * 7f
            val rx = relic.x
            val ry = relic.y + bob
            val color = when (relic.kind) {
                RelicKind.MOONSTONE_SHARD -> Color(0xFFFB7185)
                RelicKind.STARLIGHT_VESSEL -> Color(0xFF5EEAD4)
                else -> Color(0xFFFBBF24)
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(color.copy(alpha = 0.55f), Color.Transparent), Offset(rx, ry), 44f),
                radius = 44f,
                center = Offset(rx, ry)
            )
            sharedPath.reset()
            sharedPath.moveTo(rx, ry - 16f)
            sharedPath.lineTo(rx + 12f, ry)
            sharedPath.lineTo(rx, ry + 16f)
            sharedPath.lineTo(rx - 12f, ry)
            sharedPath.close()
            drawPath(sharedPath, color)
            drawPath(sharedPath, Color.White, style = Stroke(2f))
        }
    }

    private fun DrawScope.drawNpcs(engine: EclipseGameEngine) {
        val t = engine.worldTime
        for (npc in engine.currentRoom.npcs) {
            val nx = npc.x
            val ny = npc.y
            val sway = sin(t * 2f) * 2f
            // Cloak body
            sharedPath.reset()
            sharedPath.moveTo(nx, ny - 64f + sway)
            sharedPath.lineTo(nx + 20f, ny)
            sharedPath.lineTo(nx - 20f, ny)
            sharedPath.close()
            drawPath(sharedPath, Color(0xFF28354E))
            drawCircle(Color(0xFF171E2E), 13f, Offset(nx, ny - 66f + sway))
            // Glowing eyes
            drawCircle(Color(0xFFFBBF24), 2.5f, Offset(nx - 4f, ny - 66f + sway))
            drawCircle(Color(0xFFFBBF24), 2.5f, Offset(nx + 4f, ny - 66f + sway))
            // Staff lantern
            drawLine(Color(0xFF64748B), Offset(nx + 18f, ny), Offset(nx + 22f, ny - 54f), 3f)
            drawCircle(Color(0xFFFBBF24), 5f, Offset(nx + 22f, ny - 56f))
        }
    }

    private fun DrawScope.drawLoreStones(engine: EclipseGameEngine) {
        for (stone in engine.currentRoom.loreStones) {
            drawRoundRect(
                color = Color(0xFF1E263B),
                topLeft = Offset(stone.x - 16f, stone.y - 46f),
                size = Size(32f, 46f),
                cornerRadius = CornerRadius(8f, 8f)
            )
            drawCircle(Color(0xFF5EEAD4).copy(alpha = 0.7f), 5f, Offset(stone.x, stone.y - 26f))
        }
    }

    private fun DrawScope.drawDashGhosts(engine: EclipseGameEngine) {
        for (g in engine.dashGhosts) {
            val a = (g.life / g.maxLife).coerceIn(0f, 1f) * 0.48f
            drawRoundRect(
                color = Color(0xFF818CF8).copy(alpha = a),
                topLeft = Offset(g.x + 2f, g.y + 4f),
                size = Size(32f, 54f),
                cornerRadius = CornerRadius(14f, 14f)
            )
        }
    }

    private fun DrawScope.drawPlayer(engine: EclipseGameEngine) {
        val p = engine.player
        if (p.invulnTimer > 0f && ((engine.worldTime * 22f).toInt() % 2 == 0)) return

        val cx = p.x + p.width * 0.5f
        val cy = p.y + p.height * 0.5f
        val dir = if (p.facingRight) 1f else -1f
        val walkBob = if (p.onGround && abs(p.vx) > 25f) sin(p.animTime * 16f) * 2.8f else sin(p.animTime * 3f) * 1.2f

        // Soft player aura light
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x305EEAD4), Color.Transparent),
                center = Offset(cx, cy),
                radius = 120f
            ),
            radius = 120f,
            center = Offset(cx, cy)
        )

        // Heal halo pulse
        if (p.healPulseTimer > 0f) {
            val r = 42f + (1f - p.healPulseTimer / 0.55f) * 28f
            drawCircle(Color(0xFF5EEAD4).copy(alpha = p.healPulseTimer), r, Offset(cx, cy), style = Stroke(3f))
        }

        // Dynamic flowing tattered cloak
        val trail = -p.vx * 0.055f - dir * 10f
        cloakPath.reset()
        cloakPath.moveTo(cx - dir * 4f, p.y + 20f + walkBob)
        cloakPath.lineTo(cx + trail - dir * 14f, p.y + p.height - 4f)
        cloakPath.lineTo(cx + trail * 0.45f + dir * 2f, p.y + p.height - 10f)
        cloakPath.lineTo(cx + dir * 12f, p.y + p.height - 3f)
        cloakPath.lineTo(cx + dir * 8f, p.y + 20f + walkBob)
        cloakPath.close()
        drawPath(cloakPath, Color(0xFF1F2A44))
        drawPath(cloakPath, Color(0xFF64748B).copy(alpha = 0.6f), style = Stroke(1.8f))

        // Mysterious horned crescent hood
        val headY = p.y + 15f + walkBob
        sharedPath.reset()
        sharedPath.moveTo(cx - 12f, headY + 8f)
        sharedPath.lineTo(cx - 15f, headY - 12f) // Left crescent horn
        sharedPath.lineTo(cx - 4f, headY - 4f)
        sharedPath.lineTo(cx + 4f, headY - 4f)
        sharedPath.lineTo(cx + 15f, headY - 12f) // Right crescent horn
        sharedPath.lineTo(cx + 12f, headY + 8f)
        sharedPath.close()
        drawPath(sharedPath, Color(0xFFE2E8F0))
        drawPath(sharedPath, Color(0xFF0F172A), style = Stroke(1.5f))

        // Glowing pale-cyan visor eyes
        val eyeX = cx + dir * 4f
        drawCircle(Color(0xFF090B11), 6f, Offset(eyeX, headY + 1f))
        drawCircle(Color(0xFF5EEAD4), 2.8f, Offset(eyeX + dir * 2f, headY + 1f))
        drawCircle(Color(0xFF5EEAD4), 2.4f, Offset(eyeX - dir * 3f, headY + 1f))

        // Curved Obsidian-Silver Blade held at side
        if (p.attackTimer <= 0f) {
            drawLine(
                color = Color(0xFFE2E8F0),
                start = Offset(cx + dir * 8f, p.y + 38f + walkBob),
                end = Offset(cx + dir * 30f, p.y + 30f + walkBob),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
        }
    }

    private fun DrawScope.drawSlashArc(engine: EclipseGameEngine) {
        val p = engine.player
        if (p.attackTimer <= 0f) return
        val progress = 1f - (p.attackTimer / 0.15f)
        val cx = p.x + p.width * 0.5f
        val cy = p.y + p.height * 0.5f

        val (startAngle, sweep, offX, offY) = when (p.slashDir) {
            SlashDirection.RIGHT -> listOf(-70f, 140f, 38f, 0f)
            SlashDirection.LEFT -> listOf(110f, 140f, -38f, 0f)
            SlashDirection.UP -> listOf(-160f, 140f, 0f, -44f)
            SlashDirection.DOWN -> listOf(20f, 140f, 0f, 44f)
        }

        val alpha = (1f - progress * 0.5f).coerceIn(0.2f, 1f)
        drawArc(
            color = Color(0xFF5EEAD4).copy(alpha = alpha * 0.55f),
            startAngle = startAngle,
            sweepAngle = sweep,
            useCenter = false,
            topLeft = Offset(cx + offX - 52f, cy + offY - 48f),
            size = Size(104f, 96f),
            style = Stroke(width = 16f, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color.White.copy(alpha = alpha),
            startAngle = startAngle + 8f,
            sweepAngle = sweep - 16f,
            useCenter = false,
            topLeft = Offset(cx + offX - 48f, cy + offY - 44f),
            size = Size(96f, 88f),
            style = Stroke(width = 6f, cap = StrokeCap.Round)
        )
    }

    private fun DrawScope.drawEnemies(engine: EclipseGameEngine) {
        val t = engine.worldTime
        for (e in engine.enemies) {
            if (e.dead) continue
            drawEnemy(e, t)
        }
    }

    private fun DrawScope.drawEnemy(e: EnemyEntity, t: Float) {
        val flash = e.hitFlashTimer > 0f
        val cx = e.x + e.width * 0.5f
        val cy = e.y + e.height * 0.5f
        val dir = if (e.facingRight) 1f else -1f

        val bodyColor = if (flash) Color.White else when (e.kind) {
            EnemyKind.ASHEN_SENTINEL -> Color(0xFF334155)
            EnemyKind.DUSK_WISP -> Color(0xFF6366F1)
            EnemyKind.GLOOM_STALKER -> Color(0xFF1E293B)
            EnemyKind.SPORE_CRAWLER -> Color(0xFF115E59)
            EnemyKind.THORNWEAVER -> Color(0xFF14532D)
            EnemyKind.TIDE_PHANTOM -> Color(0xFF0E7490)
            EnemyKind.CORAL_GOLEM -> Color(0xFF1E3A5F)
            EnemyKind.ABYSSAL_LANCER -> Color(0xFF312E81)
            EnemyKind.VOID_MITE -> Color(0xFF4C1D95)
            EnemyKind.UMBRAL_SENTINEL -> Color(0xFF1E1B4B)
            EnemyKind.BOSS_VESPER -> Color(0xFF312E81)
            EnemyKind.BOSS_SYLVA -> Color(0xFF065F46)
            EnemyKind.BOSS_SOLARIUS -> Color(0xFF78350F)
        }

        val accentColor = if (flash) Color.White else when (e.kind) {
            EnemyKind.SPORE_CRAWLER, EnemyKind.THORNWEAVER, EnemyKind.BOSS_SYLVA -> Color(0xFF34D399)
            EnemyKind.TIDE_PHANTOM, EnemyKind.CORAL_GOLEM -> Color(0xFF38BDF8)
            EnemyKind.BOSS_SOLARIUS -> Color(0xFFFBBF24)
            else -> Color(0xFFFB7185)
        }

        if (e.isBoss) {
            // Boss aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.32f), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = e.width * 1.5f
                ),
                radius = e.width * 1.5f,
                center = Offset(cx, cy)
            )
            if (e.kind == EnemyKind.BOSS_SOLARIUS) {
                // Eclipsed halo ring
                drawCircle(Color(0xFFFBBF24), 48f, Offset(cx, e.y + 22f), style = Stroke(4f))
                drawCircle(Color(0xFF090B11), 40f, Offset(cx, e.y + 22f))
            }
        }

        if (e.kind == EnemyKind.DUSK_WISP || e.kind == EnemyKind.TIDE_PHANTOM) {
            drawCircle(bodyColor, e.width * 0.48f, Offset(cx, cy))
            drawCircle(accentColor, e.width * 0.22f, Offset(cx + dir * 4f, cy - 2f))
        } else {
            drawRoundRect(
                color = bodyColor,
                topLeft = Offset(e.x, e.y),
                size = Size(e.width, e.height),
                cornerRadius = CornerRadius(14f, 14f)
            )
            drawRoundRect(
                color = accentColor.copy(alpha = 0.7f),
                topLeft = Offset(e.x, e.y),
                size = Size(e.width, e.height),
                cornerRadius = CornerRadius(14f, 14f),
                style = Stroke(2.2f)
            )
            // Glowing eyes
            drawCircle(accentColor, if (e.isBoss) 5.5f else 3.5f, Offset(cx + dir * (e.width * 0.22f), e.y + e.height * 0.28f))
            // Boss weapon / crown silhouette
            if (e.isBoss) {
                drawLine(
                    color = Color(0xFFE2E8F0),
                    start = Offset(cx + dir * 18f, cy),
                    end = Offset(cx + dir * 56f, cy - 22f + sin(t * 6f) * 4f),
                    strokeWidth = 5f,
                    cap = StrokeCap.Round
                )
            }
        }

        // Mini HP bar above wounded non-boss enemies
        if (!e.isBoss && e.hp < e.maxHp) {
            val ratio = (e.hp.toFloat() / e.maxHp.toFloat()).coerceIn(0f, 1f)
            drawRect(Color(0xAA090B11), Offset(e.x, e.y - 10f), Size(e.width, 5f))
            drawRect(Color(0xFFFB7185), Offset(e.x, e.y - 10f), Size(e.width * ratio, 5f))
        }
    }

    private fun DrawScope.drawProjectiles(engine: EclipseGameEngine) {
        for (p in engine.projectiles) {
            val col = when (p.colorKind) {
                0 -> Color(0xFF5EEAD4)
                1 -> Color(0xFF34D399)
                2 -> Color(0xFF818CF8)
                3 -> Color(0xFF4ADE80)
                else -> Color(0xFFFBBF24)
            }
            drawCircle(
                brush = Brush.radialGradient(listOf(col, Color.Transparent), Offset(p.x, p.y), p.radius * 1.9f),
                radius = p.radius * 1.9f,
                center = Offset(p.x, p.y)
            )
            drawCircle(col, p.radius, Offset(p.x, p.y))
            drawCircle(Color.White, p.radius * 0.45f, Offset(p.x, p.y))
        }
    }

    private fun DrawScope.drawParticles(engine: EclipseGameEngine) {
        for (m in engine.ambientMotes) {
            drawCircle(Color(m.colorArgb).copy(alpha = 0.35f), m.size, Offset(m.x, m.y))
        }
        for (pt in engine.particles) {
            val a = (pt.life / pt.maxLife).coerceIn(0f, 1f)
            drawCircle(Color(pt.colorArgb).copy(alpha = a), pt.size * a, Offset(pt.x, pt.y))
        }
    }
}
