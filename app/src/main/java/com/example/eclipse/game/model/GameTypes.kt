package com.example.eclipse.game.model

enum class AreaId(
    val displayName: String,
    val subtitle: String
) {
    FORGOTTEN_KINGDOM("Forgotten Kingdom", "Ashes of the Pale Spire"),
    UNDERGROUND_FOREST("Underground Forest", "Luminous Canopy Below"),
    SUNKEN_CITY("Sunken City", "Drowned Halls of Chorus"),
    ABYSSAL_DEPTHS("Abyssal Depths", "Heart of the Eclipsed Sun")
}

enum class AbilityId(val title: String, val description: String) {
    SHADOW_CLOAK(
        "Shadow Cloak",
        "Your dash weaves into shadow—phase unharmed through enemies and dark Void Barriers."
    ),
    BRIAR_NOVA(
        "Briar Nova",
        "Unleashes a piercing Eclipse Nova on Special cast, shattering Obsidian Seals."
    ),
    ABYSSAL_SIGIL(
        "Abyssal Sigil",
        "Empowers your blade with void resonance (+50% slash power) and faster Soul gain."
    )
}

enum class RelicKind(val title: String, val description: String) {
    MOONSTONE_SHARD("Moonstone Shard", "+1 Maximum Health Mask"),
    STARLIGHT_VESSEL("Starlight Vessel", "+25 Maximum Soul Energy"),
    ABILITY_SHADOW_CLOAK("Shadow Cloak", "Invulnerable Dash through Void Barriers"),
    ABILITY_BRIAR_NOVA("Briar Nova", "Upgraded Special Spell & Seal Breaker"),
    ABILITY_ABYSSAL_SIGIL("Abyssal Sigil", "+50% Blade Power & Enhanced Soul Flow")
}

enum class EnemyKind {
    ASHEN_SENTINEL,
    DUSK_WISP,
    GLOOM_STALKER,
    SPORE_CRAWLER,
    THORNWEAVER,
    TIDE_PHANTOM,
    CORAL_GOLEM,
    ABYSSAL_LANCER,
    VOID_MITE,
    UMBRAL_SENTINEL,
    BOSS_VESPER,
    BOSS_SYLVA,
    BOSS_SOLARIUS
}

enum class PlatformKind {
    STONE,
    ONE_WAY,
    MOSSY_ROOT,
    SUNKEN_MARBLE,
    OBSIDIAN,
    SPIKES,
    POGO_ORB,
    VOID_BARRIER,
    OBSIDIAN_SEAL
}

data class RectBox(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float
) {
    val right: Float get() = x + w
    val bottom: Float get() = y + h
    val centerX: Float get() = x + w * 0.5f
    val centerY: Float get() = y + h * 0.5f

    fun overlaps(other: RectBox): Boolean {
        return x < other.right && right > other.x && y < other.bottom && bottom > other.y
    }

    fun overlaps(ox: Float, oy: Float, ow: Float, oh: Float): Boolean {
        return x < ox + ow && right > ox && y < oy + oh && bottom > oy
    }
}

data class PlatformDef(
    val id: String,
    val rect: RectBox,
    val kind: PlatformKind = PlatformKind.STONE
)

data class BreakableWallDef(
    val id: String,
    val rect: RectBox
)

data class ShrineDef(
    val id: String,
    val x: Float,
    val y: Float,
    val name: String
)

data class RelicDef(
    val id: String,
    val x: Float,
    val y: Float,
    val kind: RelicKind
)

data class NpcDef(
    val id: String,
    val x: Float,
    val y: Float,
    val name: String,
    val title: String,
    val lines: List<String>,
    val revealsMap: Boolean = false
)

data class EnemySpawnDef(
    val id: String,
    val kind: EnemyKind,
    val x: Float,
    val y: Float,
    val patrolMinX: Float,
    val patrolMaxX: Float,
    val isBoss: Boolean = false
)

enum class ExitDirection { LEFT, RIGHT, UP, DOWN }

data class RoomExitDef(
    val direction: ExitDirection,
    val triggerRect: RectBox,
    val targetRoomId: String,
    val spawnX: Float,
    val spawnY: Float,
    val requiresBossDefeated: String? = null
)

data class LoreStoneDef(
    val x: Float,
    val y: Float,
    val text: String
)

data class RoomDef(
    val id: String,
    val name: String,
    val area: AreaId,
    val width: Float,
    val height: Float,
    val mapX: Int,
    val mapY: Int,
    val platforms: List<PlatformDef>,
    val breakableWalls: List<BreakableWallDef> = emptyList(),
    val shrines: List<ShrineDef> = emptyList(),
    val relics: List<RelicDef> = emptyList(),
    val npcs: List<NpcDef> = emptyList(),
    val enemies: List<EnemySpawnDef> = emptyList(),
    val exits: List<RoomExitDef> = emptyList(),
    val loreStones: List<LoreStoneDef> = emptyList(),
    val bossId: String? = null
)

data class TouchControlConfig(
    val buttonScale: Float = 1.0f,
    val opacity: Float = 0.84f,
    val floatingJoystick: Boolean = true,
    val hapticsEnabled: Boolean = true
)

data class InputState(
    val moveX: Float = 0f,
    val moveY: Float = 0f,
    val jumpHeld: Boolean = false,
    val jumpJustPressed: Boolean = false,
    val attackJustPressed: Boolean = false,
    val dashJustPressed: Boolean = false,
    val specialJustPressed: Boolean = false,
    val healJustPressed: Boolean = false,
    val interactJustPressed: Boolean = false
)
