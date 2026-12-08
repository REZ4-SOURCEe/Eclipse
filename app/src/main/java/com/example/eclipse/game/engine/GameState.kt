package com.example.eclipse.game.engine

import com.example.eclipse.game.model.AbilityId
import com.example.eclipse.game.model.AreaId
import com.example.eclipse.game.model.EnemyKind
import com.example.eclipse.game.model.NpcDef
import com.example.eclipse.game.model.RectBox
import com.example.eclipse.game.model.RelicKind

enum class SlashDirection { LEFT, RIGHT, UP, DOWN }

data class PlayerState(
    var x: Float = 260f,
    var y: Float = 620f,
    val width: Float = 36f,
    val height: Float = 62f,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var facingRight: Boolean = true,
    var onGround: Boolean = false,
    var coyoteTimer: Float = 0f,
    var jumpBufferTimer: Float = 0f,
    var airJumpsLeft: Int = 1,
    var dashTimer: Float = 0f,
    var dashCooldown: Float = 0f,
    var dashDir: Int = 1,
    var canAirDash: Boolean = true,
    var attackTimer: Float = 0f,
    var attackCooldown: Float = 0f,
    var slashDir: SlashDirection = SlashDirection.RIGHT,
    var slashHitIds: MutableSet<String> = HashSet(),
    var invulnTimer: Float = 0f,
    var healPulseTimer: Float = 0f,
    var health: Int = 5,
    var maxHealth: Int = 5,
    var energy: Float = 40f,
    var maxEnergy: Int = 100,
    var animTime: Float = 0f,
    var safeGroundX: Float = 260f,
    var safeGroundY: Float = 620f
) {
    fun rect(): RectBox = RectBox(x, y, width, height)
}

data class DashGhost(
    val x: Float,
    val y: Float,
    val facingRight: Boolean,
    var life: Float,
    val maxLife: Float
)

data class EnemyEntity(
    val id: String,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    val width: Float,
    val height: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var hp: Int,
    val maxHp: Int,
    val damage: Int,
    val patrolMinX: Float,
    val patrolMaxX: Float,
    var facingRight: Boolean = false,
    var hitFlashTimer: Float = 0f,
    var aiTimer: Float = 0f,
    var aiState: Int = 0,
    var phase: Int = 1,
    val isBoss: Boolean = false,
    var active: Boolean = true,
    var dead: Boolean = false
) {
    fun rect(): RectBox = RectBox(x, y, width, height)
}

data class ProjectileEntity(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    val fromPlayer: Boolean,
    val damage: Int,
    var life: Float,
    val isNova: Boolean = false,
    val colorKind: Int = 0
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var life: Float,
    var maxLife: Float,
    var colorArgb: Long,
    var gravity: Float = 0f
)

data class PromptPopup(
    val title: String,
    val subtitle: String,
    var timer: Float = 3.2f
)

data class ActiveDialogue(
    val npc: NpcDef,
    val lineIndex: Int = 0
)

data class HudSnapshot(
    val roomId: String = "fk_courtyard",
    val roomName: String = "Ashfall Courtyard",
    val area: AreaId = AreaId.FORGOTTEN_KINGDOM,
    val health: Int = 5,
    val maxHealth: Int = 5,
    val energy: Float = 40f,
    val maxEnergy: Int = 100,
    val unlockedAbilities: Set<AbilityId> = emptySet(),
    val discoveredRooms: Set<String> = setOf("fk_courtyard"),
    val defeatedBosses: Set<String> = emptySet(),
    val collectedRelics: Set<String> = emptySet(),
    val activeBossName: String? = null,
    val activeBossHp: Int = 0,
    val activeBossMaxHp: Int = 0,
    val activeBossPhase: Int = 1,
    val areaBanner: String? = null,
    val areaSubtitle: String? = null,
    val promptPopup: PromptPopup? = null,
    val activeDialogue: ActiveDialogue? = null,
    val interactPrompt: String? = null,
    val abilityUnlockModal: RelicKind? = null,
    val victoryModalVisible: Boolean = false,
    val playTimeSeconds: Long = 0L
)
