package com.example.eclipse.ui

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.eclipse.game.model.InputState
import com.example.eclipse.game.model.TouchControlConfig
import kotlin.math.hypot
import kotlin.math.min

class TouchInputTracker {
    @Volatile var moveX: Float = 0f
    @Volatile var moveY: Float = 0f
    @Volatile var jumpHeld: Boolean = false

    @Volatile private var jumpJustPressed: Boolean = false
    @Volatile private var attackJustPressed: Boolean = false
    @Volatile private var dashJustPressed: Boolean = false
    @Volatile private var specialJustPressed: Boolean = false
    @Volatile private var healJustPressed: Boolean = false
    @Volatile private var interactJustPressed: Boolean = false

    fun triggerJumpDown() {
        jumpHeld = true
        jumpJustPressed = true
    }

    fun triggerJumpUp() {
        jumpHeld = false
    }

    fun triggerAttack() { attackJustPressed = true }
    fun triggerDash() { dashJustPressed = true }
    fun triggerSpecial() { specialJustPressed = true }
    fun triggerHeal() { healJustPressed = true }
    fun triggerInteract() { interactJustPressed = true }

    fun consumeFrameInput(): InputState {
        val state = InputState(
            moveX = moveX,
            moveY = moveY,
            jumpHeld = jumpHeld,
            jumpJustPressed = jumpJustPressed,
            attackJustPressed = attackJustPressed,
            dashJustPressed = dashJustPressed,
            specialJustPressed = specialJustPressed,
            healJustPressed = healJustPressed,
            interactJustPressed = interactJustPressed
        )
        jumpJustPressed = false
        attackJustPressed = false
        dashJustPressed = false
        specialJustPressed = false
        healJustPressed = false
        interactJustPressed = false
        return state
    }
}

private enum class ActionButtonId { JUMP, ATTACK, DASH, SPECIAL, HEAL }

private data class ButtonPlacement(
    val id: ActionButtonId,
    val label: String,
    val center: Offset,
    val radius: Float,
    val accent: Color
)

@Composable
fun TouchControlsOverlay(
    tracker: TouchInputTracker,
    config: TouchControlConfig,
    energy: Float,
    canHeal: Boolean,
    interactPrompt: String?,
    modifier: Modifier = Modifier
) {
    val currentConfig by rememberUpdatedState(config)
    val view = LocalView.current
    val textMeasurer = rememberTextMeasurer()

    var joyBase by remember { mutableStateOf<Offset?>(null) }
    var joyKnob by remember { mutableStateOf<Offset?>(null) }
    var joyPointerId by remember { mutableStateOf<PointerId?>(null) }

    val pressedButtons = remember { mutableStateOf(emptySet<ActionButtonId>()) }
    val pointerToButton = remember { HashMap<PointerId, ActionButtonId>() }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            val w = size.width.toFloat()
                            val h = size.height.toFloat()
                            val scale = currentConfig.buttonScale.coerceIn(0.75f, 1.35f)
                            val baseRadius = (min(w, h) * 0.088f * scale).coerceIn(44f, 92f)
                            val buttons = computeButtons(w, h, baseRadius)

                            val activeSet = pressedButtons.value.toMutableSet()

                            for (change in event.changes) {
                                val pid = change.id
                                val pos = change.position

                                when (event.type) {
                                    PointerEventType.Press -> {
                                        if (!change.pressed) continue
                                        if (pos.x < w * 0.48f && joyPointerId == null) {
                                            joyPointerId = pid
                                            val defaultBase = Offset(w * 0.14f, h * 0.74f)
                                            val base = if (currentConfig.floatingJoystick) pos else defaultBase
                                            joyBase = base
                                            joyKnob = pos
                                            updateJoystick(base, pos, w * 0.085f, tracker)
                                            change.consume()
                                        } else {
                                            val hit = findNearestButton(pos, buttons)
                                            if (hit != null && pid !in pointerToButton) {
                                                pointerToButton[pid] = hit.id
                                                activeSet += hit.id
                                                when (hit.id) {
                                                    ActionButtonId.JUMP -> tracker.triggerJumpDown()
                                                    ActionButtonId.ATTACK -> tracker.triggerAttack()
                                                    ActionButtonId.DASH -> tracker.triggerDash()
                                                    ActionButtonId.SPECIAL -> tracker.triggerSpecial()
                                                    ActionButtonId.HEAL -> tracker.triggerHeal()
                                                }
                                                if (currentConfig.hapticsEnabled) {
                                                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                                                }
                                                change.consume()
                                            }
                                        }
                                    }

                                    PointerEventType.Move -> {
                                        if (pid == joyPointerId) {
                                            val base = joyBase ?: pos
                                            joyKnob = pos
                                            updateJoystick(base, pos, w * 0.085f, tracker)
                                            change.consume()
                                        }
                                    }

                                    PointerEventType.Release, PointerEventType.Exit -> {
                                        if (pid == joyPointerId) {
                                            joyPointerId = null
                                            joyBase = null
                                            joyKnob = null
                                            tracker.moveX = 0f
                                            tracker.moveY = 0f
                                            change.consume()
                                        }
                                        val btnId = pointerToButton.remove(pid)
                                        if (btnId != null) {
                                            if (btnId !in pointerToButton.values) {
                                                activeSet -= btnId
                                                if (btnId == ActionButtonId.JUMP) {
                                                    tracker.triggerJumpUp()
                                                }
                                            }
                                            change.consume()
                                        }
                                    }
                                }
                            }
                            pressedButtons.value = activeSet
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val alpha = currentConfig.opacity.coerceIn(0.35f, 1f)
            val scale = currentConfig.buttonScale.coerceIn(0.75f, 1.35f)
            val baseRadius = (min(w, h) * 0.088f * scale).coerceIn(44f, 92f)
            val joyMaxDist = w * 0.085f

            // Left Virtual Joystick
            val defaultBase = Offset(w * 0.14f, h * 0.74f)
            val drawBase = joyBase ?: defaultBase
            val drawKnob = if (joyBase != null && joyKnob != null) {
                val dx = joyKnob!!.x - drawBase.x
                val dy = joyKnob!!.y - drawBase.y
                val dist = hypot(dx, dy)
                if (dist > joyMaxDist) {
                    Offset(drawBase.x + dx / dist * joyMaxDist, drawBase.y + dy / dist * joyMaxDist)
                } else joyKnob!!
            } else {
                drawBase
            }

            drawCircle(
                color = Color(0xFF0F172A).copy(alpha = alpha * 0.55f),
                radius = joyMaxDist,
                center = drawBase
            )
            drawCircle(
                color = Color(0xFF94A3B8).copy(alpha = alpha * 0.55f),
                radius = joyMaxDist,
                center = drawBase,
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = Color(0xFF5EEAD4).copy(alpha = alpha * 0.85f),
                radius = joyMaxDist * 0.42f,
                center = drawKnob
            )

            // Right Action Buttons
            val buttons = computeButtons(w, h, baseRadius)
            val active = pressedButtons.value
            for (b in buttons) {
                val isDown = b.id in active
                val ready = when (b.id) {
                    ActionButtonId.SPECIAL -> energy >= 30f
                    ActionButtonId.HEAL -> energy >= 35f && canHeal
                    else -> true
                }
                val btnAlpha = if (ready) alpha else alpha * 0.35f
                drawCircle(
                    color = if (isDown) b.accent.copy(alpha = btnAlpha * 0.45f) else Color(0xFF0F172A).copy(alpha = btnAlpha * 0.68f),
                    radius = b.radius,
                    center = b.center
                )
                drawCircle(
                    color = b.accent.copy(alpha = if (isDown) 1f else btnAlpha * 0.85f),
                    radius = b.radius,
                    center = b.center,
                    style = Stroke(width = if (isDown) 4.5f else 2.5f)
                )
                val layout = textMeasurer.measure(
                    text = b.label,
                    style = TextStyle(
                        color = Color(0xFFE2E8F0).copy(alpha = btnAlpha),
                        fontSize = (b.radius * 0.25f).coerceIn(11f, 15f).sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                drawText(
                    textLayoutResult = layout,
                    topLeft = Offset(
                        b.center.x - layout.size.width * 0.5f,
                        b.center.y - layout.size.height * 0.5f
                    )
                )
            }
        }
    }
}

private fun updateJoystick(base: Offset, knob: Offset, maxDist: Float, tracker: TouchInputTracker) {
    val dx = knob.x - base.x
    val dy = knob.y - base.y
    val dist = hypot(dx, dy)
    if (dist < maxDist * 0.14f) {
        tracker.moveX = 0f
        tracker.moveY = 0f
    } else {
        val clamped = min(dist, maxDist) / maxDist
        tracker.moveX = (dx / dist) * clamped
        tracker.moveY = (dy / dist) * clamped
    }
}

private fun computeButtons(w: Float, h: Float, r: Float): List<ButtonPlacement> {
    // Ergonomic thumb arc on bottom-right, spaced generously to prevent accidental presses
    return listOf(
        ButtonPlacement(
            id = ActionButtonId.JUMP,
            label = "JUMP",
            center = Offset(w - r * 1.45f, h - r * 1.4f),
            radius = r * 0.98f,
            accent = Color(0xFFE2E8F0)
        ),
        ButtonPlacement(
            id = ActionButtonId.ATTACK,
            label = "SLASH",
            center = Offset(w - r * 3.55f, h - r * 1.65f),
            radius = r * 1.02f,
            accent = Color(0xFF5EEAD4)
        ),
        ButtonPlacement(
            id = ActionButtonId.DASH,
            label = "DASH",
            center = Offset(w - r * 1.55f, h - r * 3.55f),
            radius = r * 0.88f,
            accent = Color(0xFF818CF8)
        ),
        ButtonPlacement(
            id = ActionButtonId.SPECIAL,
            label = "CAST",
            center = Offset(w - r * 3.5f, h - r * 3.7f),
            radius = r * 0.86f,
            accent = Color(0xFFFBBF24)
        ),
        ButtonPlacement(
            id = ActionButtonId.HEAL,
            label = "FOCUS",
            center = Offset(w - r * 5.25f, h - r * 2.2f),
            radius = r * 0.74f,
            accent = Color(0xFF34D399)
        )
    )
}

private fun findNearestButton(pos: Offset, buttons: List<ButtonPlacement>): ButtonPlacement? {
    var best: ButtonPlacement? = null
    var bestDist = Float.MAX_VALUE
    for (b in buttons) {
        val d = hypot(pos.x - b.center.x, pos.y - b.center.y)
        if (d <= b.radius * 1.24f && d < bestDist) {
            bestDist = d
            best = b
        }
    }
    return best
}
