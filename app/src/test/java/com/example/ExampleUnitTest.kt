package com.example

import com.example.eclipse.game.engine.EclipseGameEngine
import com.example.eclipse.game.model.AbilityId
import com.example.eclipse.game.model.AreaId
import com.example.eclipse.game.model.InputState
import com.example.eclipse.game.model.WorldData
import com.example.eclipse.ui.TouchInputTracker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun world_hasFourAreasAndConnectedExits() {
        val rooms = WorldData.rooms
        assertEquals(13, rooms.size)
        val areas = rooms.values.map { it.area }.toSet()
        assertEquals(
            setOf(
                AreaId.FORGOTTEN_KINGDOM,
                AreaId.UNDERGROUND_FOREST,
                AreaId.SUNKEN_CITY,
                AreaId.ABYSSAL_DEPTHS
            ),
            areas
        )
        for (room in rooms.values) {
            for (exit in room.exits) {
                assertNotNull("Missing target room ${exit.targetRoomId}", rooms[exit.targetRoomId])
            }
        }
    }

    @Test
    fun player_movementJumpDoubleJumpAndDash_workProperly() {
        val engine = EclipseGameEngine()
        engine.startNewGame()
        // Settle onto courtyard floor
        repeat(20) { engine.step(0.016f, InputState()) }
        assertTrue(engine.player.onGround)
        val startX = engine.player.x

        // Move right
        repeat(15) { engine.step(0.016f, InputState(moveX = 1f)) }
        assertTrue(engine.player.x > startX + 30f)

        // First jump
        engine.step(0.016f, InputState(jumpHeld = true, jumpJustPressed = true))
        assertFalse(engine.player.onGround)
        assertTrue(engine.player.vy < -500f)

        // Let rise then double jump
        repeat(12) { engine.step(0.016f, InputState(jumpHeld = true)) }
        engine.step(0.016f, InputState(jumpHeld = true, jumpJustPressed = true))
        assertEquals(0, engine.player.airJumpsLeft)
        assertTrue(engine.player.vy < -500f)

        // Air dash
        val preDashX = engine.player.x
        engine.step(0.016f, InputState(moveX = 1f, dashJustPressed = true))
        repeat(6) { engine.step(0.016f, InputState(moveX = 1f)) }
        assertTrue(engine.player.x > preDashX + 50f)
    }

    @Test
    fun combat_slashDamagesEnemyAndGrantsEnergy() {
        val engine = EclipseGameEngine()
        engine.startNewGame()
        repeat(15) { engine.step(0.016f, InputState()) }
        val sentinel = engine.enemies.first { !it.isBoss }
        val initialHp = sentinel.hp
        val initialEnergy = engine.player.energy

        // Place player right beside sentinel facing it
        engine.player.x = sentinel.x - 42f
        engine.player.y = sentinel.y
        engine.player.facingRight = true
        engine.step(0.016f, InputState(attackJustPressed = true))

        assertTrue(sentinel.hp < initialHp)
        assertTrue(engine.player.energy > initialEnergy)
    }

    @Test
    fun downwardPogo_bouncesPlayerOffEnemy() {
        val engine = EclipseGameEngine()
        engine.startNewGame()
        repeat(15) { engine.step(0.016f, InputState()) }
        val sentinel = engine.enemies.first { !it.isBoss }

        engine.player.x = sentinel.x
        engine.player.y = sentinel.y - 54f
        engine.player.onGround = false
        engine.player.vy = 200f

        engine.step(0.016f, InputState(moveY = 0.9f, attackJustPressed = true))
        assertTrue(engine.player.vy < -500f)
    }

    @Test
    fun bossDefeat_unlocksShadowCloakAndSavesProgress() {
        var savedCount = 0
        val engine = EclipseGameEngine(onAutoSave = { savedCount++ })
        engine.startNewGame()
        engine.enterRoom("fk_sanctuary", 400f, 620f)
        val vesper = engine.enemies.first { it.isBoss }
        vesper.hp = 15

        engine.player.x = vesper.x - 40f
        engine.player.y = vesper.y
        engine.player.facingRight = true
        engine.step(0.016f, InputState(attackJustPressed = true))

        assertTrue(vesper.dead)
        assertTrue(AbilityId.SHADOW_CLOAK in engine.unlockedAbilities)
        assertTrue("boss_vesper" in engine.defeatedBosses)
        assertTrue(savedCount >= 2)
    }

    @Test
    fun touchTracker_consumesOneShotActionsCleanly() {
        val tracker = TouchInputTracker()
        tracker.moveX = 0.75f
        tracker.triggerJumpDown()
        tracker.triggerAttack()
        tracker.triggerDash()
        tracker.triggerSpecial()

        val frame1 = tracker.consumeFrameInput()
        assertEquals(0.75f, frame1.moveX, 0.001f)
        assertTrue(frame1.jumpHeld)
        assertTrue(frame1.jumpJustPressed)
        assertTrue(frame1.attackJustPressed)
        assertTrue(frame1.dashJustPressed)
        assertTrue(frame1.specialJustPressed)

        val frame2 = tracker.consumeFrameInput()
        assertTrue(frame2.jumpHeld)
        assertFalse(frame2.jumpJustPressed)
        assertFalse(frame2.attackJustPressed)
        assertFalse(frame2.dashJustPressed)
        assertFalse(frame2.specialJustPressed)
    }
}
