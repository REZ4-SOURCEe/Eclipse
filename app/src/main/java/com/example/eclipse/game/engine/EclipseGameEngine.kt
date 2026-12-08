package com.example.eclipse.game.engine

import com.example.eclipse.audio.EclipseAudioEngine
import com.example.eclipse.audio.MusicMood
import com.example.eclipse.audio.SfxType
import com.example.eclipse.data.SaveSlotEntity
import com.example.eclipse.game.model.AbilityId
import com.example.eclipse.game.model.AreaId
import com.example.eclipse.game.model.EnemyKind
import com.example.eclipse.game.model.EnemySpawnDef
import com.example.eclipse.game.model.InputState
import com.example.eclipse.game.model.PlatformKind
import com.example.eclipse.game.model.RectBox
import com.example.eclipse.game.model.RelicKind
import com.example.eclipse.game.model.RoomDef
import com.example.eclipse.game.model.WorldData
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

class EclipseGameEngine(
    private val audioEngine: EclipseAudioEngine? = null,
    private val onAutoSave: (SaveSlotEntity) -> Unit = {}
) {
    val player = PlayerState()
    var currentRoom: RoomDef = WorldData.getRoom("fk_courtyard")
        private set

    val enemies = mutableListOf<EnemyEntity>()
    val projectiles = mutableListOf<ProjectileEntity>()
    val particles = mutableListOf<Particle>()
    val dashGhosts = mutableListOf<DashGhost>()
    val ambientMotes = mutableListOf<Particle>()

    val unlockedAbilities = mutableSetOf<AbilityId>()
    val collectedRelics = mutableSetOf<String>()
    val defeatedBosses = mutableSetOf<String>()
    val brokenWalls = mutableSetOf<String>()
    val brokenSeals = mutableSetOf<String>()
    val discoveredRooms = mutableSetOf("fk_courtyard")

    var checkpointRoomId: String = "fk_courtyard"
    var checkpointX: Float = 260f
    var checkpointY: Float = 638f

    var cameraX: Float = 0f
    var cameraY: Float = 0f
    var shakeTimer: Float = 0f
    var shakeIntensity: Float = 0f
    var hitstopTimer: Float = 0f
    var worldTime: Float = 0f
    var playTimeAccumulator: Float = 0f
    var playTimeSeconds: Long = 0L
    var gameCompleted: Boolean = false

    private var areaBannerTimer: Float = 0f
    private var areaBannerName: String? = null
    private var areaBannerSub: String? = null
    private var lastAreaBanner: AreaId? = null

    private var promptPopup: PromptPopup? = null
    var activeDialogue: ActiveDialogue? = null
        private set
    var abilityUnlockModal: RelicKind? = null
        private set
    var victoryModalVisible: Boolean = false
        private set

    private var respawnTimer: Float = 0f
    private var bossLockedIn: Boolean = false
    private val rng = Random(1337)

    fun startNewGame() {
        unlockedAbilities.clear()
        collectedRelics.clear()
        defeatedBosses.clear()
        brokenWalls.clear()
        brokenSeals.clear()
        discoveredRooms.clear()
        discoveredRooms += "fk_courtyard"

        checkpointRoomId = "fk_courtyard"
        checkpointX = 260f
        checkpointY = 638f

        player.apply {
            maxHealth = 5
            health = 5
            maxEnergy = 100
            energy = 40f
            x = checkpointX
            y = checkpointY
            vx = 0f
            vy = 0f
            facingRight = true
            invulnTimer = 0f
        }
        playTimeSeconds = 0L
        playTimeAccumulator = 0f
        gameCompleted = false
        victoryModalVisible = false
        abilityUnlockModal = null
        activeDialogue = null
        lastAreaBanner = null
        enterRoom("fk_courtyard", checkpointX, checkpointY, showBanner = true)
        saveProgress()
    }

    fun loadFromSave(save: SaveSlotEntity) {
        unlockedAbilities.clear()
        save.unlockedAbilitiesCsv.split(",").filter { it.isNotBlank() }.forEach {
            runCatching { AbilityId.valueOf(it) }.getOrNull()?.let(unlockedAbilities::add)
        }
        collectedRelics.clear()
        collectedRelics.addAll(save.collectedRelicsCsv.split(",").filter { it.isNotBlank() })
        defeatedBosses.clear()
        defeatedBosses.addAll(save.defeatedBossesCsv.split(",").filter { it.isNotBlank() })
        brokenWalls.clear()
        brokenWalls.addAll(save.brokenWallsCsv.split(",").filter { it.isNotBlank() })
        brokenSeals.clear()
        if (AbilityId.BRIAR_NOVA in unlockedAbilities) {
            // Seals remain breakable; already broken seals stay open if stored in brokenWalls
            brokenSeals.addAll(brokenWalls.filter { it.startsWith("obsidian_seal") })
        }
        discoveredRooms.clear()
        discoveredRooms.addAll(save.discoveredRoomsCsv.split(",").filter { it.isNotBlank() })
        if (discoveredRooms.isEmpty()) discoveredRooms += "fk_courtyard"

        checkpointRoomId = save.checkpointRoomId
        checkpointX = save.checkpointX
        checkpointY = save.checkpointY
        playTimeSeconds = save.playTimeSeconds
        gameCompleted = save.gameCompleted

        player.apply {
            maxHealth = save.maxHealth.coerceAtLeast(5)
            health = save.health.coerceIn(1, maxHealth)
            maxEnergy = save.maxEnergy.coerceAtLeast(100)
            energy = save.energy.coerceIn(0f, maxEnergy.toFloat())
            vx = 0f
            vy = 0f
            invulnTimer = 0f
        }
        lastAreaBanner = null
        enterRoom(save.checkpointRoomId, save.checkpointX, save.checkpointY, showBanner = true)
    }

    fun toSaveEntity(): SaveSlotEntity {
        return SaveSlotEntity(
            id = 1,
            hasStarted = true,
            currentArea = currentRoom.area.name,
            currentRoomId = currentRoom.id,
            checkpointRoomId = checkpointRoomId,
            checkpointX = checkpointX,
            checkpointY = checkpointY,
            maxHealth = player.maxHealth,
            health = player.health,
            maxEnergy = player.maxEnergy,
            energy = player.energy,
            unlockedAbilitiesCsv = unlockedAbilities.joinToString(",") { it.name },
            collectedRelicsCsv = collectedRelics.joinToString(","),
            defeatedBossesCsv = defeatedBosses.joinToString(","),
            brokenWallsCsv = (brokenWalls + brokenSeals).joinToString(","),
            discoveredRoomsCsv = discoveredRooms.joinToString(","),
            playTimeSeconds = playTimeSeconds,
            gameCompleted = gameCompleted
        )
    }

    fun saveProgress() {
        onAutoSave(toSaveEntity())
    }

    fun dismissModal() {
        abilityUnlockModal = null
        victoryModalVisible = false
    }

    fun advanceDialogue() {
        val dlg = activeDialogue ?: return
        if (dlg.lineIndex + 1 < dlg.npc.lines.size) {
            activeDialogue = dlg.copy(lineIndex = dlg.lineIndex + 1)
        } else {
            if (dlg.npc.revealsMap) {
                WorldData.rooms.keys.forEach { discoveredRooms += it }
                promptPopup = PromptPopup("World Map Updated", "All corridors of Chorus & the Abyss charted.")
                audioEngine?.playSfx(SfxType.PICKUP)
                saveProgress()
            }
            activeDialogue = null
        }
    }

    fun enterRoom(roomId: String, spawnX: Float, spawnY: Float, showBanner: Boolean = true) {
        currentRoom = WorldData.getRoom(roomId)
        discoveredRooms += currentRoom.id

        player.x = spawnX.coerceIn(24f, currentRoom.width - player.width - 24f)
        player.y = spawnY.coerceIn(24f, currentRoom.height - player.height - 24f)
        player.vx = 0f
        player.vy = 0f
        player.safeGroundX = player.x
        player.safeGroundY = player.y

        projectiles.clear()
        particles.clear()
        dashGhosts.clear()
        enemies.clear()

        currentRoom.enemies.forEach { spawn ->
            if (!spawn.isBoss || spawn.id !in defeatedBosses) {
                enemies += createEnemy(spawn)
            }
        }
        bossLockedIn = enemies.any { it.isBoss && !it.dead }

        seedAmbientMotes()
        updateMusicMood()

        if (showBanner && (lastAreaBanner != currentRoom.area || currentRoom.bossId != null)) {
            lastAreaBanner = currentRoom.area
            areaBannerName = currentRoom.area.displayName
            areaBannerSub = currentRoom.name
            areaBannerTimer = 2.6f
        }
        cameraX = (player.x + player.width * 0.5f) - 640f
        cameraY = (player.y + player.height * 0.5f) - 360f
        clampCamera(1280f, 720f)
    }

    private fun updateMusicMood() {
        val hasActiveBoss = enemies.any { it.isBoss && !it.dead }
        val mood = if (hasActiveBoss) {
            MusicMood.BOSS
        } else {
            when (currentRoom.area) {
                AreaId.FORGOTTEN_KINGDOM -> MusicMood.FORGOTTEN_KINGDOM
                AreaId.UNDERGROUND_FOREST -> MusicMood.UNDERGROUND_FOREST
                AreaId.SUNKEN_CITY -> MusicMood.SUNKEN_CITY
                AreaId.ABYSSAL_DEPTHS -> MusicMood.ABYSSAL_DEPTHS
            }
        }
        audioEngine?.setMood(mood)
    }

    private fun createEnemy(spawn: EnemySpawnDef): EnemyEntity {
        return when (spawn.kind) {
            EnemyKind.ASHEN_SENTINEL -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 44f, 60f,
                hp = 55, maxHp = 55, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX
            )
            EnemyKind.DUSK_WISP -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 38f, 38f,
                hp = 35, maxHp = 35, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX
            )
            EnemyKind.GLOOM_STALKER -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 48f, 52f,
                hp = 65, maxHp = 65, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX
            )
            EnemyKind.SPORE_CRAWLER -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 46f, 44f,
                hp = 60, maxHp = 60, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX
            )
            EnemyKind.THORNWEAVER -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 44f, 62f,
                hp = 70, maxHp = 70, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX
            )
            EnemyKind.TIDE_PHANTOM -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 42f, 54f,
                hp = 75, maxHp = 75, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX
            )
            EnemyKind.CORAL_GOLEM -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 56f, 70f,
                hp = 110, maxHp = 110, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX
            )
            EnemyKind.ABYSSAL_LANCER -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 48f, 68f,
                hp = 95, maxHp = 95, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX
            )
            EnemyKind.VOID_MITE -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 36f, 32f,
                hp = 45, maxHp = 45, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX
            )
            EnemyKind.UMBRAL_SENTINEL -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 54f, 72f,
                hp = 125, maxHp = 125, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX
            )
            EnemyKind.BOSS_VESPER -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 68f, 98f,
                hp = 260, maxHp = 260, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX,
                isBoss = true
            )
            EnemyKind.BOSS_SYLVA -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 76f, 102f,
                hp = 340, maxHp = 340, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX,
                isBoss = true
            )
            EnemyKind.BOSS_SOLARIUS -> EnemyEntity(
                spawn.id, spawn.kind, spawn.x, spawn.y, 78f, 110f,
                hp = 500, maxHp = 500, damage = 1, patrolMinX = spawn.patrolMinX, patrolMaxX = spawn.patrolMaxX,
                isBoss = true
            )
        }
    }

    fun step(rawDt: Float, input: InputState, viewWidthWorld: Float = 1280f, viewHeightWorld: Float = 720f) {
        val dt = rawDt.coerceIn(0.001f, 0.033f)
        worldTime += dt

        if (abilityUnlockModal != null || victoryModalVisible) {
            updateParticles(dt)
            return
        }

        if (activeDialogue != null) {
            if (input.interactJustPressed || input.attackJustPressed || input.jumpJustPressed) {
                advanceDialogue()
            }
            updateParticles(dt)
            return
        }

        playTimeAccumulator += dt
        if (playTimeAccumulator >= 1f) {
            playTimeAccumulator -= 1f
            playTimeSeconds++
        }

        if (areaBannerTimer > 0f) areaBannerTimer = max(0f, areaBannerTimer - dt)
        promptPopup?.let {
            it.timer -= dt
            if (it.timer <= 0f) promptPopup = null
        }

        if (shakeTimer > 0f) shakeTimer = max(0f, shakeTimer - dt)

        if (hitstopTimer > 0f) {
            hitstopTimer = max(0f, hitstopTimer - dt)
            updateParticles(dt)
            return
        }

        if (respawnTimer > 0f) {
            respawnTimer -= dt
            updateParticles(dt)
            if (respawnTimer <= 0f) {
                player.health = player.maxHealth
                player.energy = max(player.energy, 35f)
                player.invulnTimer = 1.2f
                enterRoom(checkpointRoomId, checkpointX, checkpointY, showBanner = true)
                saveProgress()
            }
            return
        }

        updatePlayer(dt, input)
        updateEnemies(dt)
        updateProjectiles(dt)
        updateParticles(dt)
        updateAmbientMotes(dt)
        checkShrinesRelicsAndExits(input)

        // Smooth camera lead
        val targetCamX = (player.x + player.width * 0.5f + if (player.facingRight) 65f else -65f) - viewWidthWorld * 0.5f
        val targetCamY = (player.y + player.height * 0.5f) - viewHeightWorld * 0.54f
        val camLerp = 1f - expDecay(dt, 9f)
        cameraX += (targetCamX - cameraX) * camLerp
        cameraY += (targetCamY - cameraY) * camLerp
        clampCamera(viewWidthWorld, viewHeightWorld)
    }

    private fun clampCamera(viewWidthWorld: Float, viewHeightWorld: Float) {
        val maxX = max(0f, currentRoom.width - viewWidthWorld)
        val maxY = max(0f, currentRoom.height - viewHeightWorld)
        cameraX = cameraX.coerceIn(0f, maxX)
        cameraY = cameraY.coerceIn(0f, maxY)
    }

    private fun updatePlayer(dt: Float, input: InputState) {
        player.animTime += dt
        if (player.invulnTimer > 0f) player.invulnTimer = max(0f, player.invulnTimer - dt)
        if (player.healPulseTimer > 0f) player.healPulseTimer = max(0f, player.healPulseTimer - dt)
        if (player.dashCooldown > 0f) player.dashCooldown = max(0f, player.dashCooldown - dt)
        if (player.attackCooldown > 0f) player.attackCooldown = max(0f, player.attackCooldown - dt)

        // Update dash ghosts
        val ghostIt = dashGhosts.iterator()
        while (ghostIt.hasNext()) {
            val g = ghostIt.next()
            g.life -= dt
            if (g.life <= 0f) ghostIt.remove()
        }

        // Jump buffering
        if (input.jumpJustPressed) {
            player.jumpBufferTimer = 0.12f
        } else if (player.jumpBufferTimer > 0f) {
            player.jumpBufferTimer = max(0f, player.jumpBufferTimer - dt)
        }

        // Coyote time
        if (player.onGround) {
            player.coyoteTimer = 0.11f
            player.airJumpsLeft = 1
            player.canAirDash = true
        } else if (player.coyoteTimer > 0f) {
            player.coyoteTimer = max(0f, player.coyoteTimer - dt)
        }

        // Dash trigger
        if (input.dashJustPressed && player.dashCooldown <= 0f && player.dashTimer <= 0f && (player.onGround || player.canAirDash)) {
            if (!player.onGround) player.canAirDash = false
            val dir = when {
                input.moveX > 0.25f -> 1
                input.moveX < -0.25f -> -1
                player.facingRight -> 1
                else -> -1
            }
            player.facingRight = dir > 0
            player.dashDir = dir
            player.dashTimer = 0.165f
            player.dashCooldown = 0.42f
            player.vy = 0f
            audioEngine?.playSfx(SfxType.DASH)
            spawnBurst(player.x + player.width * 0.5f, player.y + player.height * 0.5f, 12, 0xFF818CF8, 220f)
        }

        // Movement / Dash velocity
        if (player.dashTimer > 0f) {
            player.dashTimer -= dt
            player.vx = player.dashDir * 940f
            player.vy = 0f
            if (rng.nextFloat() < 0.75f) {
                dashGhosts += DashGhost(player.x, player.y, player.facingRight, 0.18f, 0.18f)
            }
        } else {
            val moveInput = if (abs(input.moveX) > 0.12f) input.moveX.coerceIn(-1f, 1f) else 0f
            if (moveInput > 0.1f) player.facingRight = true
            else if (moveInput < -0.1f) player.facingRight = false

            val targetVx = moveInput * 380f
            val rate = if (abs(moveInput) > 0.1f) 2800f else 3200f
            player.vx = moveToward(player.vx, targetVx, rate * dt)

            // Jump & Double Jump
            if (player.jumpBufferTimer > 0f) {
                if (player.coyoteTimer > 0f) {
                    player.vy = -750f
                    player.onGround = false
                    player.coyoteTimer = 0f
                    player.jumpBufferTimer = 0f
                    audioEngine?.playSfx(SfxType.JUMP)
                    spawnBurst(player.x + player.width * 0.5f, player.y + player.height, 7, 0xFFCBD5E1, 130f)
                } else if (player.airJumpsLeft > 0) {
                    player.airJumpsLeft--
                    player.vy = -690f
                    player.jumpBufferTimer = 0f
                    audioEngine?.playSfx(SfxType.DOUBLE_JUMP)
                    spawnBurst(player.x + player.width * 0.5f, player.y + player.height, 14, 0xFF5EEAD4, 190f)
                }
            }

            // Variable jump height cut
            if (!input.jumpHeld && player.vy < -210f) {
                player.vy *= 0.52f
            }

            // Gravity
            player.vy = (player.vy + 1950f * dt).coerceAtMost(980f)
        }

        // Heal / Focus
        if (input.healJustPressed && player.energy >= 35f && player.health < player.maxHealth) {
            player.energy -= 35f
            player.health = min(player.maxHealth, player.health + 1)
            player.healPulseTimer = 0.55f
            audioEngine?.playSfx(SfxType.HEAL)
            spawnBurst(player.x + player.width * 0.5f, player.y + player.height * 0.5f, 18, 0xFF5EEAD4, 180f)
        }

        // Special Magical Spell (Eclipse Wave / Briar Nova)
        if (input.specialJustPressed && player.energy >= 30f) {
            player.energy -= 30f
            val hasNova = AbilityId.BRIAR_NOVA in unlockedAbilities
            val dir = if (player.facingRight) 1f else -1f
            val px = player.x + player.width * 0.5f + dir * 24f
            val py = player.y + player.height * 0.45f
            projectiles += ProjectileEntity(
                x = px, y = py, vx = dir * 760f, vy = 0f,
                radius = if (hasNova) 26f else 20f,
                fromPlayer = true,
                damage = if (hasNova) 56 else 40,
                life = 1.15f,
                isNova = hasNova,
                colorKind = if (hasNova) 1 else 0
            )
            if (hasNova) {
                projectiles += ProjectileEntity(
                    x = px, y = py, vx = -dir * 760f, vy = 0f,
                    radius = 24f, fromPlayer = true, damage = 52, life = 1.0f,
                    isNova = true, colorKind = 1
                )
            }
            audioEngine?.playSfx(SfxType.SPELL)
            triggerShake(0.14f, 6f)
            spawnBurst(px, py, 16, if (hasNova) 0xFF34D399 else 0xFF5EEAD4, 240f)
        }

        // Sword Attack trigger
        if (input.attackJustPressed && player.attackCooldown <= 0f) {
            player.attackTimer = 0.15f
            player.attackCooldown = 0.25f
            player.slashHitIds.clear()
            player.slashDir = when {
                !player.onGround && input.moveY > 0.45f -> SlashDirection.DOWN
                input.moveY < -0.5f -> SlashDirection.UP
                player.facingRight -> SlashDirection.RIGHT
                else -> SlashDirection.LEFT
            }
            audioEngine?.playSfx(SfxType.SWING)
        }

        if (player.attackTimer > 0f) {
            player.attackTimer = max(0f, player.attackTimer - dt)
            resolveSlashHits()
        }

        // Physics Move & Collision X
        player.x += player.vx * dt
        resolveCollisionsX()

        // Physics Move & Collision Y
        val prevBottom = player.y + player.height
        player.y += player.vy * dt
        player.onGround = false
        resolveCollisionsY(prevBottom)

        // Track safe ground for spike recovery
        if (player.onGround) {
            player.safeGroundX = player.x
            player.safeGroundY = player.y
        }
    }

    private fun resolveCollisionsX() {
        val passVoid = player.dashTimer > 0f && AbilityId.SHADOW_CLOAK in unlockedAbilities
        val pr = player.rect()

        for (plat in currentRoom.platforms) {
            if (plat.kind == PlatformKind.ONE_WAY || plat.kind == PlatformKind.POGO_ORB || plat.kind == PlatformKind.SPIKES) continue
            if (plat.kind == PlatformKind.VOID_BARRIER && passVoid) continue
            if (plat.kind == PlatformKind.OBSIDIAN_SEAL && plat.id in brokenSeals) continue

            if (pr.overlaps(plat.rect)) {
                if (player.vx > 0f) {
                    player.x = plat.rect.x - player.width
                    player.vx = 0f
                } else if (player.vx < 0f) {
                    player.x = plat.rect.right
                    player.vx = 0f
                }
            }
        }

        for (wall in currentRoom.breakableWalls) {
            if (wall.id in brokenWalls) continue
            if (player.rect().overlaps(wall.rect)) {
                if (player.vx > 0f) {
                    player.x = wall.rect.x - player.width
                    player.vx = 0f
                } else if (player.vx < 0f) {
                    player.x = wall.rect.right
                    player.vx = 0f
                }
            }
        }
        player.x = player.x.coerceIn(0f, currentRoom.width - player.width)
    }

    private fun resolveCollisionsY(prevBottom: Float) {
        val passVoid = player.dashTimer > 0f && AbilityId.SHADOW_CLOAK in unlockedAbilities
        for (plat in currentRoom.platforms) {
            if (plat.kind == PlatformKind.POGO_ORB) continue
            if (plat.kind == PlatformKind.VOID_BARRIER && passVoid) continue
            if (plat.kind == PlatformKind.OBSIDIAN_SEAL && plat.id in brokenSeals) continue

            if (plat.kind == PlatformKind.SPIKES) {
                if (player.rect().overlaps(plat.rect)) {
                    damagePlayer(1, plat.rect.centerX)
                    player.vy = -520f
                }
                continue
            }

            if (plat.kind == PlatformKind.ONE_WAY) {
                if (player.vy >= 0f && prevBottom <= plat.rect.y + 10f && player.rect().overlaps(plat.rect)) {
                    player.y = plat.rect.y - player.height
                    player.vy = 0f
                    player.onGround = true
                }
                continue
            }

            if (player.rect().overlaps(plat.rect)) {
                if (player.vy > 0f) {
                    player.y = plat.rect.y - player.height
                    player.vy = 0f
                    player.onGround = true
                } else if (player.vy < 0f) {
                    player.y = plat.rect.bottom
                    player.vy = 0f
                }
            }
        }
    }

    fun currentSlashHitbox(): RectBox? {
        if (player.attackTimer <= 0f) return null
        val cx = player.x + player.width * 0.5f
        val cy = player.y + player.height * 0.5f
        return when (player.slashDir) {
            SlashDirection.RIGHT -> RectBox(cx + 6f, cy - 36f, 92f, 70f)
            SlashDirection.LEFT -> RectBox(cx - 98f, cy - 36f, 92f, 70f)
            SlashDirection.UP -> RectBox(cx - 38f, cy - 96f, 76f, 84f)
            SlashDirection.DOWN -> RectBox(cx - 38f, cy + 12f, 76f, 86f)
        }
    }

    private fun resolveSlashHits() {
        val box = currentSlashHitbox() ?: return
        val dmg = if (AbilityId.ABYSSAL_SIGIL in unlockedAbilities) 30 else 20
        val soulGain = if (AbilityId.ABYSSAL_SIGIL in unlockedAbilities) 20f else 14f

        // Check enemies
        for (enemy in enemies) {
            if (enemy.dead || enemy.id in player.slashHitIds) continue
            if (box.overlaps(enemy.rect())) {
                player.slashHitIds += enemy.id
                damageEnemy(enemy, dmg, soulGain)
                if (player.slashDir == SlashDirection.DOWN) {
                    triggerPogoBounce()
                }
            }
        }

        // Check Pogo Orbs & Spikes for downward pogo
        if (player.slashDir == SlashDirection.DOWN) {
            for (plat in currentRoom.platforms) {
                if ((plat.kind == PlatformKind.POGO_ORB || plat.kind == PlatformKind.SPIKES) &&
                    plat.id !in player.slashHitIds &&
                    box.overlaps(plat.rect)
                ) {
                    player.slashHitIds += plat.id
                    triggerPogoBounce()
                    spawnBurst(plat.rect.centerX, plat.rect.centerY, 12, 0xFF5EEAD4, 220f)
                    break
                }
            }
        }

        // Check Breakable Secret Walls
        for (wall in currentRoom.breakableWalls) {
            if (wall.id !in brokenWalls && box.overlaps(wall.rect)) {
                brokenWalls += wall.id
                audioEngine?.playSfx(SfxType.WALL_BREAK)
                triggerShake(0.22f, 9f)
                spawnBurst(wall.rect.centerX, wall.rect.centerY, 26, 0xFF94A3B8, 280f)
                promptPopup = PromptPopup("Hidden Passage Revealed", "Ancient stonework crumbles away.")
                saveProgress()
            }
        }
    }

    private fun triggerPogoBounce() {
        player.vy = -665f
        player.airJumpsLeft = 1
        player.canAirDash = true
        audioEngine?.playSfx(SfxType.POGO_CLANG)
    }

    private fun damageEnemy(enemy: EnemyEntity, dmg: Int, soulGain: Float) {
        enemy.hp -= dmg
        enemy.hitFlashTimer = 0.14f
        player.energy = min(player.maxEnergy.toFloat(), player.energy + soulGain)
        hitstopTimer = 0.032f
        triggerShake(0.12f, 5.5f)
        audioEngine?.playSfx(SfxType.HIT_ENEMY)

        val knockDir = if (enemy.rect().centerX >= player.rect().centerX) 1f else -1f
        if (!enemy.isBoss) {
            enemy.vx = knockDir * (if (enemy.kind == EnemyKind.CORAL_GOLEM || enemy.kind == EnemyKind.UMBRAL_SENTINEL) 130f else 260f)
            if (enemy.kind != EnemyKind.DUSK_WISP && enemy.kind != EnemyKind.TIDE_PHANTOM) {
                enemy.vy = -170f
            }
        }
        spawnBurst(enemy.rect().centerX, enemy.rect().centerY, 12, 0xFFE4ECF5, 220f)

        if (enemy.hp <= 0) {
            enemy.dead = true
            spawnBurst(enemy.rect().centerX, enemy.rect().centerY, if (enemy.isBoss) 48 else 20, 0xFF5EEAD4, 300f)
            if (enemy.isBoss) {
                onBossDefeated(enemy)
            }
        }
    }

    private fun onBossDefeated(boss: EnemyEntity) {
        defeatedBosses += boss.id
        bossLockedIn = false
        triggerShake(0.45f, 12f)
        audioEngine?.playSfx(SfxType.PICKUP)
        updateMusicMood()

        when (boss.kind) {
            EnemyKind.BOSS_VESPER -> {
                unlockedAbilities += AbilityId.SHADOW_CLOAK
                abilityUnlockModal = RelicKind.ABILITY_SHADOW_CLOAK
            }
            EnemyKind.BOSS_SYLVA -> {
                unlockedAbilities += AbilityId.BRIAR_NOVA
                abilityUnlockModal = RelicKind.ABILITY_BRIAR_NOVA
            }
            EnemyKind.BOSS_SOLARIUS -> {
                gameCompleted = true
                victoryModalVisible = true
            }
            else -> {}
        }
        saveProgress()
    }

    private fun damagePlayer(dmg: Int, sourceCenterX: Float) {
        val shadowImmune = player.dashTimer > 0f && AbilityId.SHADOW_CLOAK in unlockedAbilities
        if (player.invulnTimer > 0f || shadowImmune || respawnTimer > 0f) return

        player.health = max(0, player.health - dmg)
        player.invulnTimer = 1.1f
        val dir = if (player.rect().centerX < sourceCenterX) -1f else 1f
        player.vx = dir * 320f
        player.vy = -380f
        hitstopTimer = 0.045f
        triggerShake(0.24f, 10f)
        audioEngine?.playSfx(SfxType.DAMAGE)
        spawnBurst(player.rect().centerX, player.rect().centerY, 18, 0xFFFB7185, 260f)

        if (player.health <= 0) {
            respawnTimer = 0.9f
            promptPopup = PromptPopup("Ashborne Fallen", "Returning to last Eclipse Shrine...")
        }
    }

    private fun updateEnemies(dt: Float) {
        val pcx = player.rect().centerX
        val pcy = player.rect().centerY
        val pr = player.rect()

        val newSpawns = mutableListOf<EnemyEntity>()

        for (enemy in enemies) {
            if (enemy.dead) continue
            if (enemy.hitFlashTimer > 0f) enemy.hitFlashTimer = max(0f, enemy.hitFlashTimer - dt)
            enemy.aiTimer += dt

            val ecx = enemy.rect().centerX
            val ecy = enemy.rect().centerY
            val dx = pcx - ecx
            val dy = pcy - ecy
            val dist = sqrt(dx * dx + dy * dy)

            when (enemy.kind) {
                EnemyKind.ASHEN_SENTINEL,
                EnemyKind.SPORE_CRAWLER,
                EnemyKind.CORAL_GOLEM,
                EnemyKind.UMBRAL_SENTINEL -> {
                    val speed = when (enemy.kind) {
                        EnemyKind.SPORE_CRAWLER -> 115f
                        EnemyKind.CORAL_GOLEM -> 95f
                        EnemyKind.UMBRAL_SENTINEL -> 145f
                        else -> 125f
                    }
                    if (abs(dx) < 320f && abs(dy) < 120f) {
                        enemy.facingRight = dx > 0f
                        enemy.vx = moveToward(enemy.vx, if (enemy.facingRight) speed * 1.25f else -speed * 1.25f, 700f * dt)
                    } else {
                        if (enemy.x <= enemy.patrolMinX) enemy.facingRight = true
                        if (enemy.x + enemy.width >= enemy.patrolMaxX) enemy.facingRight = false
                        enemy.vx = moveToward(enemy.vx, if (enemy.facingRight) speed else -speed, 600f * dt)
                    }
                    enemy.vy = (enemy.vy + 1700f * dt).coerceAtMost(850f)
                    moveEnemyGround(enemy, dt)
                }

                EnemyKind.GLOOM_STALKER,
                EnemyKind.VOID_MITE -> {
                    val speed = if (enemy.kind == EnemyKind.VOID_MITE) 210f else 175f
                    if (abs(dx) < 380f && enemy.aiTimer > 1.35f) {
                        enemy.aiTimer = 0f
                        enemy.facingRight = dx > 0f
                        enemy.vx = if (enemy.facingRight) speed * 1.6f else -speed * 1.6f
                        enemy.vy = -440f
                    } else {
                        if (enemy.x <= enemy.patrolMinX) enemy.facingRight = true
                        if (enemy.x + enemy.width >= enemy.patrolMaxX) enemy.facingRight = false
                        enemy.vx = moveToward(enemy.vx, if (enemy.facingRight) speed else -speed, 500f * dt)
                    }
                    enemy.vy = (enemy.vy + 1750f * dt).coerceAtMost(860f)
                    moveEnemyGround(enemy, dt)
                }

                EnemyKind.DUSK_WISP,
                EnemyKind.TIDE_PHANTOM -> {
                    val hoverSpeed = if (enemy.kind == EnemyKind.TIDE_PHANTOM) 145f else 110f
                    if (dist < 420f) {
                        val nx = dx / max(1f, dist)
                        val ny = dy / max(1f, dist)
                        enemy.vx = moveToward(enemy.vx, nx * hoverSpeed, 340f * dt)
                        enemy.vy = moveToward(enemy.vy, ny * hoverSpeed + sin(worldTime * 4f) * 35f, 340f * dt)
                        enemy.facingRight = dx > 0f
                    } else {
                        if (enemy.x <= enemy.patrolMinX) enemy.facingRight = true
                        if (enemy.x + enemy.width >= enemy.patrolMaxX) enemy.facingRight = false
                        enemy.vx = moveToward(enemy.vx, if (enemy.facingRight) 85f else -85f, 300f * dt)
                        enemy.vy = sin(worldTime * 3f + enemy.x * 0.02f) * 45f
                    }
                    enemy.x = (enemy.x + enemy.vx * dt).coerceIn(enemy.patrolMinX, enemy.patrolMaxX - enemy.width)
                    enemy.y = (enemy.y + enemy.vy * dt).coerceIn(60f, currentRoom.height - 140f)
                }

                EnemyKind.THORNWEAVER,
                EnemyKind.ABYSSAL_LANCER -> {
                    enemy.facingRight = dx > 0f
                    enemy.vx = moveToward(enemy.vx, 0f, 900f * dt)
                    enemy.vy = (enemy.vy + 1700f * dt).coerceAtMost(850f)
                    moveEnemyGround(enemy, dt)
                    val cd = if (enemy.kind == EnemyKind.ABYSSAL_LANCER) 1.75f else 2.1f
                    if (dist < 560f && enemy.aiTimer > cd) {
                        enemy.aiTimer = 0f
                        val ang = atan2(dy, dx)
                        val spd = if (enemy.kind == EnemyKind.ABYSSAL_LANCER) 430f else 340f
                        projectiles += ProjectileEntity(
                            x = ecx, y = ecy - 6f,
                            vx = cos(ang) * spd, vy = sin(ang) * spd,
                            radius = 10f, fromPlayer = false, damage = 1, life = 2.4f,
                            colorKind = if (enemy.kind == EnemyKind.ABYSSAL_LANCER) 2 else 3
                        )
                    }
                }

                EnemyKind.BOSS_VESPER -> updateBossVesper(enemy, dt, dx, dy)
                EnemyKind.BOSS_SYLVA -> updateBossSylva(enemy, dt, dx, dy, newSpawns)
                EnemyKind.BOSS_SOLARIUS -> updateBossSolarius(enemy, dt, dx, dy)
            }

            if (pr.overlaps(enemy.rect())) {
                damagePlayer(enemy.damage, ecx)
            }
        }
        enemies.addAll(newSpawns)
    }

    private fun updateBossVesper(b: EnemyEntity, dt: Float, dx: Float, dy: Float) {
        b.phase = if (b.hp <= b.maxHp * 0.55f) 2 else 1
        val cd = if (b.phase == 2) 1.25f else 1.75f
        b.vy = (b.vy + 1800f * dt).coerceAtMost(900f)

        if (b.aiState == 0) {
            b.facingRight = dx > 0f
            b.vx = moveToward(b.vx, if (b.facingRight) 125f else -125f, 500f * dt)
            if (b.aiTimer > cd) {
                b.aiTimer = 0f
                b.facingRight = dx > 0f
                val roll = rng.nextInt(if (b.phase == 2) 3 else 2)
                when (roll) {
                    0 -> { // Shadow Lunge Dash
                        b.aiState = 1
                        b.vx = (if (b.facingRight) 1f else -1f) * (if (b.phase == 2) 660f else 540f)
                        audioEngine?.playSfx(SfxType.DASH)
                    }
                    1 -> { // Leap & Shockwave Slam
                        b.aiState = 2
                        b.vy = -640f
                        b.vx = dx.coerceIn(-360f, 360f)
                        audioEngine?.playSfx(SfxType.BOSS_ROAR)
                    }
                    else -> { // Phase 2 Crescent Blade Shot
                        b.aiState = 3
                        val dir = if (b.facingRight) 1f else -1f
                        projectiles += ProjectileEntity(
                            x = b.rect().centerX + dir * 34f,
                            y = b.rect().centerY,
                            vx = dir * 480f, vy = 0f,
                            radius = 16f, fromPlayer = false, damage = 1, life = 2.2f, colorKind = 2
                        )
                        audioEngine?.playSfx(SfxType.SPELL)
                    }
                }
            }
        } else if (b.aiState == 1) {
            if (b.aiTimer > 0.36f) {
                b.aiState = 0
                b.aiTimer = 0f
            }
        } else if (b.aiState == 2) {
            if (b.aiTimer > 0.25f && b.y >= 595f) {
                b.aiState = 0
                b.aiTimer = 0f
                triggerShake(0.2f, 8f)
                spawnBurst(b.rect().centerX, b.y + b.height, 22, 0xFF818CF8, 260f)
                if (b.phase == 2) {
                    projectiles += ProjectileEntity(b.rect().centerX - 24f, b.y + b.height - 18f, -380f, 0f, 13f, false, 1, 1.8f, colorKind = 2)
                    projectiles += ProjectileEntity(b.rect().centerX + 24f, b.y + b.height - 18f, 380f, 0f, 13f, false, 1, 1.8f, colorKind = 2)
                }
            }
        } else {
            if (b.aiTimer > 0.4f) {
                b.aiState = 0
                b.aiTimer = 0f
            }
        }
        moveEnemyGround(b, dt)
    }

    private fun updateBossSylva(b: EnemyEntity, dt: Float, dx: Float, dy: Float, newSpawns: MutableList<EnemyEntity>) {
        b.phase = if (b.hp <= b.maxHp * 0.55f) 2 else 1
        // Floating Briar Queen
        val targetY = 380f + sin(worldTime * 2.1f) * 90f
        b.vy = moveToward(b.vy, (targetY - b.y) * 2.5f, 520f * dt)
        b.facingRight = dx > 0f

        val cd = if (b.phase == 2) 1.45f else 1.95f
        if (b.aiState == 0) {
            val orbitX = (if (player.x > 850f) 460f else 1240f)
            b.vx = moveToward(b.vx, (orbitX - b.x).coerceIn(-220f, 220f), 460f * dt)
            if (b.aiTimer > cd) {
                b.aiTimer = 0f
                val roll = rng.nextInt(if (b.phase == 2) 3 else 2)
                when (roll) {
                    0 -> { // Spore Fan Volley
                        val baseAng = atan2(dy, dx)
                        val spread = if (b.phase == 2) listOf(-0.42f, -0.2f, 0f, 0.2f, 0.42f) else listOf(-0.24f, 0f, 0.24f)
                        for (off in spread) {
                            val a = baseAng + off
                            projectiles += ProjectileEntity(
                                b.rect().centerX, b.rect().centerY,
                                cos(a) * 350f, sin(a) * 350f,
                                12f, false, 1, 2.5f, colorKind = 3
                            )
                        }
                        audioEngine?.playSfx(SfxType.SPELL)
                    }
                    1 -> { // Vine Dash Sweep across arena
                        b.aiState = 1
                        b.vx = (if (dx > 0f) 1f else -1f) * 580f
                        audioEngine?.playSfx(SfxType.BOSS_ROAR)
                    }
                    else -> { // Summon Spore Wisp if fewer than 2 minions alive
                        val activeMinions = enemies.count { !it.isBoss && !it.dead }
                        if (activeMinions < 2) {
                            newSpawns += EnemyEntity(
                                "sylva_wisp_${worldTime.toInt()}", EnemyKind.DUSK_WISP,
                                b.rect().centerX, b.rect().centerY - 40f, 36f, 36f,
                                hp = 25, maxHp = 25, damage = 1, patrolMinX = 160f, patrolMaxX = 1540f
                            )
                            spawnBurst(b.rect().centerX, b.rect().centerY, 16, 0xFF34D399, 200f)
                        }
                    }
                }
            }
        } else {
            if (b.aiTimer > 0.52f) {
                b.aiState = 0
                b.aiTimer = 0f
            }
        }
        b.x = (b.x + b.vx * dt).coerceIn(b.patrolMinX, b.patrolMaxX - b.width)
        b.y = (b.y + b.vy * dt).coerceIn(140f, 580f)
    }

    private fun updateBossSolarius(b: EnemyEntity, dt: Float, dx: Float, dy: Float) {
        val ratio = b.hp.toFloat() / b.maxHp.toFloat()
        b.phase = when {
            ratio <= 0.34f -> 3
            ratio <= 0.67f -> 2
            else -> 1
        }
        val cd = when (b.phase) {
            3 -> 0.95f
            2 -> 1.3f
            else -> 1.65f
        }
        b.vy = (b.vy + 1650f * dt).coerceAtMost(880f)

        if (b.aiState == 0) {
            b.facingRight = dx > 0f
            b.vx = moveToward(b.vx, if (b.facingRight) 160f else -160f, 550f * dt)
            if (b.aiTimer > cd) {
                b.aiTimer = 0f
                val roll = rng.nextInt(if (b.phase >= 2) 4 else 2)
                when (roll) {
                    0 -> { // Radiant Lance Dash
                        b.aiState = 1
                        b.facingRight = dx > 0f
                        b.vx = (if (b.facingRight) 1f else -1f) * (580f + b.phase * 80f)
                        audioEngine?.playSfx(SfxType.DASH)
                    }
                    1 -> { // Solar Barrage
                        val base = atan2(dy, dx)
                        val count = if (b.phase == 3) 6 else 4
                        for (i in 0 until count) {
                            val a = base + (i - count / 2f) * 0.22f
                            projectiles += ProjectileEntity(
                                b.rect().centerX, b.rect().centerY - 12f,
                                cos(a) * 420f, sin(a) * 420f,
                                13f, false, 1, 2.4f, colorKind = 4
                            )
                        }
                        audioEngine?.playSfx(SfxType.SPELL)
                    }
                    2 -> { // Teleport & Meteor Dive Slam
                        b.x = (player.x + rng.nextInt(-180, 180)).coerceIn(b.patrolMinX, b.patrolMaxX - b.width)
                        b.y = 180f
                        b.vy = 760f
                        b.vx = 0f
                        b.aiState = 2
                        spawnBurst(b.rect().centerX, b.rect().centerY, 20, 0xFFFBBF24, 260f)
                        audioEngine?.playSfx(SfxType.BOSS_ROAR)
                    }
                    else -> { // Radial Eclipse Nova (Phase 2 & 3)
                        val orbs = if (b.phase == 3) 10 else 6
                        for (i in 0 until orbs) {
                            val a = (2.0 * PI * i / orbs).toFloat()
                            projectiles += ProjectileEntity(
                                b.rect().centerX, b.rect().centerY,
                                cos(a) * 340f, sin(a) * 340f,
                                12f, false, 1, 2.5f, colorKind = 4
                            )
                        }
                        audioEngine?.playSfx(SfxType.SPELL)
                    }
                }
            }
        } else if (b.aiState == 1) {
            if (b.aiTimer > 0.36f) {
                b.aiState = 0
                b.aiTimer = 0f
            }
        } else if (b.aiState == 2) {
            if (b.y >= 595f) {
                b.aiState = 0
                b.aiTimer = 0f
                triggerShake(0.28f, 11f)
                spawnBurst(b.rect().centerX, b.y + b.height, 26, 0xFFFBBF24, 300f)
                projectiles += ProjectileEntity(b.rect().centerX - 24f, b.y + b.height - 20f, -430f, 0f, 14f, false, 1, 2.0f, colorKind = 4)
                projectiles += ProjectileEntity(b.rect().centerX + 24f, b.y + b.height - 20f, 430f, 0f, 14f, false, 1, 2.0f, colorKind = 4)
            }
        }
        moveEnemyGround(b, dt)
    }

    private fun moveEnemyGround(enemy: EnemyEntity, dt: Float) {
        enemy.x = (enemy.x + enemy.vx * dt).coerceIn(enemy.patrolMinX, enemy.patrolMaxX - enemy.width)
        val prevBottom = enemy.y + enemy.height
        enemy.y += enemy.vy * dt
        for (plat in currentRoom.platforms) {
            if (plat.kind == PlatformKind.POGO_ORB || plat.kind == PlatformKind.SPIKES || plat.kind == PlatformKind.VOID_BARRIER) continue
            if (plat.kind == PlatformKind.ONE_WAY) {
                if (enemy.vy >= 0f && prevBottom <= plat.rect.y + 10f && enemy.rect().overlaps(plat.rect)) {
                    enemy.y = plat.rect.y - enemy.height
                    enemy.vy = 0f
                }
            } else if (enemy.rect().overlaps(plat.rect)) {
                if (enemy.vy > 0f) {
                    enemy.y = plat.rect.y - enemy.height
                    enemy.vy = 0f
                }
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        val it = projectiles.iterator()
        val pr = player.rect()
        while (it.hasNext()) {
            val p = it.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.life -= dt
            if (p.life <= 0f || p.x < -50f || p.x > currentRoom.width + 50f) {
                it.remove()
                continue
            }

            if (p.fromPlayer) {
                var consumed = false
                for (plat in currentRoom.platforms) {
                    if (plat.kind == PlatformKind.OBSIDIAN_SEAL && plat.id !in brokenSeals) {
                        if (plat.rect.overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2, p.radius * 2)) {
                            if (p.isNova) {
                                brokenSeals += plat.id
                                audioEngine?.playSfx(SfxType.WALL_BREAK)
                                triggerShake(0.28f, 10f)
                                spawnBurst(plat.rect.centerX, plat.rect.centerY, 32, 0xFF818CF8, 300f)
                                promptPopup = PromptPopup("Obsidian Seal Shattered", "The path to the Abyssal Depths lies open.")
                                saveProgress()
                            } else {
                                promptPopup = PromptPopup("Obsidian Seal", "Requires Briar Nova to shatter.")
                                spawnBurst(p.x, p.y, 10, 0xFF818CF8, 160f)
                            }
                            consumed = true
                            break
                        }
                    }
                }
                if (consumed) {
                    it.remove()
                    continue
                }

                for (enemy in enemies) {
                    if (enemy.dead) continue
                    if (enemy.rect().overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2, p.radius * 2)) {
                        damageEnemy(enemy, p.damage, 0f)
                        if (!p.isNova) {
                            it.remove()
                            break
                        } else {
                            p.life = min(p.life, 0.14f)
                        }
                    }
                }
            } else {
                if (pr.overlaps(p.x - p.radius, p.y - p.radius, p.radius * 2, p.radius * 2)) {
                    damagePlayer(p.damage, p.x)
                    it.remove()
                }
            }
        }
    }

    private fun checkShrinesRelicsAndExits(input: InputState) {
        val pr = player.rect()
        val pcx = pr.centerX
        val pcy = pr.centerY

        // Relics
        for (relic in currentRoom.relics) {
            if (relic.id in collectedRelics) continue
            if (abs(pcx - relic.x) < 42f && abs(pcy - relic.y) < 46f) {
                collectedRelics += relic.id
                audioEngine?.playSfx(SfxType.PICKUP)
                spawnBurst(relic.x, relic.y, 24, 0xFFFBBF24, 240f)
                when (relic.kind) {
                    RelicKind.MOONSTONE_SHARD -> {
                        player.maxHealth++
                        player.health = player.maxHealth
                    }
                    RelicKind.STARLIGHT_VESSEL -> {
                        player.maxEnergy += 25
                        player.energy = player.maxEnergy.toFloat()
                    }
                    RelicKind.ABILITY_ABYSSAL_SIGIL -> {
                        unlockedAbilities += AbilityId.ABYSSAL_SIGIL
                    }
                    RelicKind.ABILITY_SHADOW_CLOAK -> {
                        unlockedAbilities += AbilityId.SHADOW_CLOAK
                    }
                    RelicKind.ABILITY_BRIAR_NOVA -> {
                        unlockedAbilities += AbilityId.BRIAR_NOVA
                    }
                }
                abilityUnlockModal = relic.kind
                saveProgress()
            }
        }

        // Shrines & NPCs interaction
        if (input.interactJustPressed) {
            for (shrine in currentRoom.shrines) {
                if (abs(pcx - shrine.x) < 64f && abs(pcy - (shrine.y - 36f)) < 70f) {
                    checkpointRoomId = currentRoom.id
                    checkpointX = shrine.x - player.width * 0.5f
                    checkpointY = shrine.y - player.height
                    player.health = player.maxHealth
                    player.energy = max(player.energy, player.maxEnergy * 0.5f)
                    audioEngine?.playSfx(SfxType.CHECKPOINT)
                    spawnBurst(shrine.x, shrine.y - 36f, 22, 0xFF5EEAD4, 210f)
                    promptPopup = PromptPopup(shrine.name, "Restored & Progress Saved.")
                    saveProgress()
                    return
                }
            }
            for (npc in currentRoom.npcs) {
                if (abs(pcx - npc.x) < 76f && abs(pcy - (npc.y - 36f)) < 75f) {
                    activeDialogue = ActiveDialogue(npc, 0)
                    return
                }
            }
        }

        // Exits
        for (exit in currentRoom.exits) {
            if (pr.overlaps(exit.triggerRect)) {
                val req = exit.requiresBossDefeated
                if (req != null && req !in defeatedBosses) continue
                if (bossLockedIn && currentRoom.bossId != null && currentRoom.bossId !in defeatedBosses) continue
                enterRoom(exit.targetRoomId, exit.spawnX, exit.spawnY, showBanner = true)
                saveProgress()
                break
            }
        }
    }

    fun getNearbyInteractPrompt(): String? {
        val pcx = player.rect().centerX
        val pcy = player.rect().centerY
        for (shrine in currentRoom.shrines) {
            if (abs(pcx - shrine.x) < 64f && abs(pcy - (shrine.y - 36f)) < 70f) {
                return "Rest at ${shrine.name}"
            }
        }
        for (npc in currentRoom.npcs) {
            if (abs(pcx - npc.x) < 76f && abs(pcy - (npc.y - 36f)) < 75f) {
                return "Speak with ${npc.name}"
            }
        }
        return null
    }

    fun snapshotHud(): HudSnapshot {
        val activeBoss = enemies.firstOrNull { it.isBoss && !it.dead }
        val bossName = when (activeBoss?.kind) {
            EnemyKind.BOSS_VESPER -> "Vesper, Fallen Knight"
            EnemyKind.BOSS_SYLVA -> "Sylva, The Briar Queen"
            EnemyKind.BOSS_SOLARIUS -> "Solarius, Sovereign of Ash"
            else -> null
        }
        return HudSnapshot(
            roomId = currentRoom.id,
            roomName = currentRoom.name,
            area = currentRoom.area,
            health = player.health,
            maxHealth = player.maxHealth,
            energy = player.energy,
            maxEnergy = player.maxEnergy,
            unlockedAbilities = unlockedAbilities.toSet(),
            discoveredRooms = discoveredRooms.toSet(),
            defeatedBosses = defeatedBosses.toSet(),
            collectedRelics = collectedRelics.toSet(),
            activeBossName = bossName,
            activeBossHp = activeBoss?.hp ?: 0,
            activeBossMaxHp = activeBoss?.maxHp ?: 0,
            activeBossPhase = activeBoss?.phase ?: 1,
            areaBanner = if (areaBannerTimer > 0f) areaBannerName else null,
            areaSubtitle = if (areaBannerTimer > 0f) areaBannerSub else null,
            promptPopup = promptPopup,
            activeDialogue = activeDialogue,
            interactPrompt = getNearbyInteractPrompt(),
            abilityUnlockModal = abilityUnlockModal,
            victoryModalVisible = victoryModalVisible,
            playTimeSeconds = playTimeSeconds
        )
    }

    private fun spawnBurst(x: Float, y: Float, count: Int, colorArgb: Long, speed: Float) {
        if (particles.size > 160) return
        for (i in 0 until count) {
            val a = rng.nextFloat() * 2f * PI.toFloat()
            val s = speed * (0.35f + rng.nextFloat() * 0.65f)
            val life = 0.25f + rng.nextFloat() * 0.35f
            particles += Particle(
                x = x, y = y,
                vx = cos(a) * s, vy = sin(a) * s,
                size = 3f + rng.nextFloat() * 4.5f,
                life = life, maxLife = life,
                colorArgb = colorArgb,
                gravity = 240f
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) {
                it.remove()
            } else {
                p.vy += p.gravity * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
            }
        }
    }

    private fun seedAmbientMotes() {
        ambientMotes.clear()
        val color = when (currentRoom.area) {
            AreaId.FORGOTTEN_KINGDOM -> 0xFFCBD5E1
            AreaId.UNDERGROUND_FOREST -> 0xFF5EEAD4
            AreaId.SUNKEN_CITY -> 0xFF38BDF8
            AreaId.ABYSSAL_DEPTHS -> 0xFFFBBF24
        }
        for (i in 0 until 36) {
            ambientMotes += Particle(
                x = rng.nextFloat() * currentRoom.width,
                y = rng.nextFloat() * currentRoom.height,
                vx = -16f + rng.nextFloat() * 32f,
                vy = -22f - rng.nextFloat() * 18f,
                size = 2f + rng.nextFloat() * 3.5f,
                life = 10f, maxLife = 10f,
                colorArgb = color
            )
        }
    }

    private fun updateAmbientMotes(dt: Float) {
        for (m in ambientMotes) {
            m.x += m.vx * dt
            m.y += m.vy * dt
            if (m.y < 0f) m.y = currentRoom.height
            if (m.x < 0f) m.x = currentRoom.width
            if (m.x > currentRoom.width) m.x = 0f
        }
    }

    private fun triggerShake(duration: Float, intensity: Float) {
        shakeTimer = max(shakeTimer, duration)
        shakeIntensity = max(shakeIntensity, intensity)
    }

    private fun moveToward(current: Float, target: Float, maxDelta: Float): Float {
        return when {
            abs(target - current) <= maxDelta -> target
            target > current -> current + maxDelta
            else -> current - maxDelta
        }
    }

    private fun expDecay(dt: Float, lambda: Float): Float {
        return kotlin.math.exp((-lambda * dt).toDouble()).toFloat()
    }
}
