package com.example.eclipse.game.model

object WorldData {
    val rooms: Map<String, RoomDef> by lazy {
        listOf(
            fkCourtyard(),
            fkColonnade(),
            fkBelltower(),
            fkSanctuary(),
            ufDescent(),
            ufCanopy(),
            ufSanctum(),
            scCauseway(),
            scCistern(),
            scGatehouse(),
            adChasm(),
            adMirrors(),
            adThrone()
        ).associateBy { it.id }
    }

    fun getRoom(id: String): RoomDef = rooms[id] ?: rooms.values.first()

    private fun solidWalls(w: Float, h: Float, kind: PlatformKind, hasFloor: Boolean = true): List<PlatformDef> {
        val list = mutableListOf<PlatformDef>()
        // Ceiling
        list += PlatformDef("ceil", RectBox(0f, -40f, w, 60f), kind)
        // Left & Right borders (exits sit at edges, gaps handled via tall border segments or full edge check)
        if (hasFloor) {
            list += PlatformDef("floor", RectBox(0f, h - 100f, w, 140f), kind)
        }
        return list
    }

    private fun fkCourtyard(): RoomDef {
        val w = 2200f
        val h = 820f
        return RoomDef(
            id = "fk_courtyard",
            name = "Ashfall Courtyard",
            area = AreaId.FORGOTTEN_KINGDOM,
            width = w,
            height = h,
            mapX = 0,
            mapY = 1,
            platforms = listOf(
                PlatformDef("ceil", RectBox(0f, -40f, w, 60f), PlatformKind.STONE),
                PlatformDef("left_wall", RectBox(-40f, 0f, 60f, h), PlatformKind.STONE),
                PlatformDef("floor_main", RectBox(0f, 700f, w, 140f), PlatformKind.STONE),
                // Left secret alcove floor & ceiling
                PlatformDef("secret_floor", RectBox(20f, 480f, 220f, 28f), PlatformKind.STONE),
                PlatformDef("secret_roof", RectBox(20f, 300f, 220f, 24f), PlatformKind.STONE),
                // Stepping platforms up toward Elder & secret
                PlatformDef("plat_1", RectBox(360f, 570f, 180f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("plat_2", RectBox(700f, 550f, 220f, 24f), PlatformKind.STONE),
                PlatformDef("plat_3", RectBox(1020f, 450f, 200f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("plat_4", RectBox(1340f, 560f, 240f, 24f), PlatformKind.STONE),
                PlatformDef("plat_5", RectBox(1700f, 480f, 220f, 22f), PlatformKind.ONE_WAY),
                // Pogo orb tutorial above central gap
                PlatformDef("orb_1", RectBox(1100f, 330f, 44f, 44f), PlatformKind.POGO_ORB)
            ),
            breakableWalls = listOf(
                BreakableWallDef("fk_secret_wall", RectBox(210f, 324f, 34f, 156f))
            ),
            shrines = listOf(
                ShrineDef("shrine_courtyard", 260f, 700f, "Ashfall Shrine")
            ),
            relics = listOf(
                RelicDef("fk_moonstone_1", 100f, 435f, RelicKind.MOONSTONE_SHARD)
            ),
            npcs = listOf(
                NpcDef(
                    id = "npc_veylan",
                    x = 540f,
                    y = 700f,
                    name = "Elder Veylan",
                    title = "Keeper of Cinders",
                    lines = listOf(
                        "Wake, Ashborne. The Sun above our spire has turned to cold obsidian.",
                        "Strike foes to gather Soul Energy. Hold Down in mid-air and Slash to rebound off enemies or resonant orbs.",
                        "Beyond the Belltower waits Vesper. Best him, and his Shadow Cloak shall part the dark barriers below."
                    )
                )
            ),
            loreStones = listOf(
                LoreStoneDef(820f, 550f, "HOLD DOWN + SLASH IN AIR TO POGO"),
                LoreStoneDef(1760f, 480f, "SLASH CRACKED WALLS FOR SECRETS")
            ),
            enemies = listOf(
                EnemySpawnDef("fk_sent_1", EnemyKind.ASHEN_SENTINEL, 1140f, 640f, 940f, 1340f),
                EnemySpawnDef("fk_wisp_1", EnemyKind.DUSK_WISP, 1560f, 420f, 1420f, 1780f),
                EnemySpawnDef("fk_sent_2", EnemyKind.ASHEN_SENTINEL, 1880f, 640f, 1680f, 2040f)
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.RIGHT,
                    triggerRect = RectBox(w - 36f, 420f, 40f, 280f),
                    targetRoomId = "fk_colonnade",
                    spawnX = 90f,
                    spawnY = 640f
                )
            )
        )
    }

    private fun fkColonnade(): RoomDef {
        val w = 2300f
        val h = 900f
        return RoomDef(
            id = "fk_colonnade",
            name = "Broken Colonnade",
            area = AreaId.FORGOTTEN_KINGDOM,
            width = w,
            height = h,
            mapX = 1,
            mapY = 1,
            platforms = listOf(
                PlatformDef("ceil", RectBox(0f, -40f, w, 60f), PlatformKind.STONE),
                PlatformDef("floor_l", RectBox(0f, 760f, 960f, 160f), PlatformKind.STONE),
                // Pit with spikes & pogo orbs
                PlatformDef("pit_floor", RectBox(960f, 840f, 420f, 100f), PlatformKind.STONE),
                PlatformDef("spikes_1", RectBox(980f, 814f, 380f, 26f), PlatformKind.SPIKES),
                PlatformDef("orb_col_1", RectBox(1080f, 670f, 44f, 44f), PlatformKind.POGO_ORB),
                PlatformDef("orb_col_2", RectBox(1240f, 630f, 44f, 44f), PlatformKind.POGO_ORB),
                PlatformDef("floor_r", RectBox(1380f, 760f, 920f, 160f), PlatformKind.STONE),
                // Upper colonnade arches
                PlatformDef("arch_1", RectBox(300f, 600f, 220f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("arch_2", RectBox(600f, 470f, 240f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("arch_secret", RectBox(240f, 320f, 260f, 26f), PlatformKind.STONE),
                PlatformDef("arch_3", RectBox(1520f, 610f, 230f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("arch_4", RectBox(1830f, 490f, 240f, 22f), PlatformKind.ONE_WAY),
                // Upper vault sealed by Void Barrier (Shadow Cloak reward)
                PlatformDef("vault_floor", RectBox(1860f, 340f, 340f, 24f), PlatformKind.STONE),
                PlatformDef("vault_roof", RectBox(1860f, 160f, 340f, 24f), PlatformKind.STONE),
                PlatformDef("vault_back", RectBox(2180f, 160f, 24f, 204f), PlatformKind.STONE),
                PlatformDef("void_gate_fk", RectBox(1860f, 184f, 28f, 156f), PlatformKind.VOID_BARRIER)
            ),
            relics = listOf(
                RelicDef("fk_vessel_1", 320f, 275f, RelicKind.STARLIGHT_VESSEL),
                RelicDef("fk_moonstone_void", 2060f, 295f, RelicKind.MOONSTONE_SHARD)
            ),
            enemies = listOf(
                EnemySpawnDef("col_sent_1", EnemyKind.ASHEN_SENTINEL, 640f, 700f, 460f, 860f),
                EnemySpawnDef("col_wisp_1", EnemyKind.DUSK_WISP, 740f, 390f, 540f, 920f),
                EnemySpawnDef("col_stalk_1", EnemyKind.GLOOM_STALKER, 1680f, 700f, 1460f, 1880f),
                EnemySpawnDef("col_wisp_2", EnemyKind.DUSK_WISP, 1920f, 400f, 1740f, 2120f)
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.LEFT,
                    triggerRect = RectBox(-8f, 440f, 40f, 320f),
                    targetRoomId = "fk_courtyard",
                    spawnX = 2070f,
                    spawnY = 620f
                ),
                RoomExitDef(
                    direction = ExitDirection.RIGHT,
                    triggerRect = RectBox(w - 36f, 440f, 40f, 320f),
                    targetRoomId = "fk_belltower",
                    spawnX = 90f,
                    spawnY = 640f
                )
            )
        )
    }

    private fun fkBelltower(): RoomDef {
        val w = 2200f
        val h = 880f
        return RoomDef(
            id = "fk_belltower",
            name = "Belltower Approach",
            area = AreaId.FORGOTTEN_KINGDOM,
            width = w,
            height = h,
            mapX = 2,
            mapY = 1,
            platforms = listOf(
                PlatformDef("ceil", RectBox(0f, -40f, w, 60f), PlatformKind.STONE),
                PlatformDef("floor_main", RectBox(0f, 740f, w, 160f), PlatformKind.STONE),
                PlatformDef("bell_1", RectBox(480f, 600f, 220f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("bell_2", RectBox(820f, 460f, 240f, 24f), PlatformKind.STONE),
                PlatformDef("bell_3", RectBox(1180f, 580f, 240f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("bell_4", RectBox(1520f, 440f, 240f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("spikes_bt", RectBox(840f, 714f, 260f, 26f), PlatformKind.SPIKES),
                PlatformDef("orb_bt", RectBox(960f, 580f, 44f, 44f), PlatformKind.POGO_ORB)
            ),
            shrines = listOf(
                ShrineDef("shrine_belltower", 240f, 740f, "Belltower Shrine")
            ),
            enemies = listOf(
                EnemySpawnDef("bt_stalk_1", EnemyKind.GLOOM_STALKER, 640f, 680f, 420f, 800f),
                EnemySpawnDef("bt_sent_1", EnemyKind.ASHEN_SENTINEL, 1340f, 680f, 1140f, 1580f),
                EnemySpawnDef("bt_wisp_1", EnemyKind.DUSK_WISP, 1620f, 360f, 1380f, 1860f),
                EnemySpawnDef("bt_stalk_2", EnemyKind.GLOOM_STALKER, 1880f, 680f, 1660f, 2060f)
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.LEFT,
                    triggerRect = RectBox(-8f, 460f, 40f, 280f),
                    targetRoomId = "fk_colonnade",
                    spawnX = 2160f,
                    spawnY = 680f
                ),
                RoomExitDef(
                    direction = ExitDirection.RIGHT,
                    triggerRect = RectBox(w - 36f, 460f, 40f, 280f),
                    targetRoomId = "fk_sanctuary",
                    spawnX = 90f,
                    spawnY = 640f
                )
            )
        )
    }

    private fun fkSanctuary(): RoomDef {
        val w = 1640f
        val h = 820f
        return RoomDef(
            id = "fk_sanctuary",
            name = "Hollow Sanctuary",
            area = AreaId.FORGOTTEN_KINGDOM,
            width = w,
            height = h,
            mapX = 3,
            mapY = 1,
            bossId = "boss_vesper",
            platforms = listOf(
                PlatformDef("ceil", RectBox(0f, -40f, w, 60f), PlatformKind.STONE),
                PlatformDef("floor", RectBox(0f, 700f, w, 140f), PlatformKind.STONE),
                PlatformDef("arena_l", RectBox(260f, 540f, 200f, 20f), PlatformKind.ONE_WAY),
                PlatformDef("arena_r", RectBox(1180f, 540f, 200f, 20f), PlatformKind.ONE_WAY)
            ),
            enemies = listOf(
                EnemySpawnDef(
                    id = "boss_vesper",
                    kind = EnemyKind.BOSS_VESPER,
                    x = 1120f,
                    y = 600f,
                    patrolMinX = 160f,
                    patrolMaxX = 1480f,
                    isBoss = true
                )
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.LEFT,
                    triggerRect = RectBox(-8f, 440f, 40f, 260f),
                    targetRoomId = "fk_belltower",
                    spawnX = 2070f,
                    spawnY = 660f
                ),
                RoomExitDef(
                    direction = ExitDirection.RIGHT,
                    triggerRect = RectBox(w - 36f, 440f, 40f, 260f),
                    targetRoomId = "uf_descent",
                    spawnX = 110f,
                    spawnY = 240f,
                    requiresBossDefeated = "boss_vesper"
                )
            )
        )
    }

    private fun ufDescent(): RoomDef {
        val w = 2200f
        val h = 960f
        return RoomDef(
            id = "uf_descent",
            name = "Rootbound Descent",
            area = AreaId.UNDERGROUND_FOREST,
            width = w,
            height = h,
            mapX = 3,
            mapY = 2,
            platforms = listOf(
                PlatformDef("ceil", RectBox(0f, -40f, w, 60f), PlatformKind.MOSSY_ROOT),
                PlatformDef("right_wall", RectBox(w - 20f, 0f, 60f, h), PlatformKind.MOSSY_ROOT),
                PlatformDef("top_ledge", RectBox(0f, 310f, 440f, 34f), PlatformKind.MOSSY_ROOT),
                PlatformDef("mid_1", RectBox(560f, 460f, 260f, 24f), PlatformKind.ONE_WAY),
                PlatformDef("mid_2", RectBox(940f, 600f, 280f, 24f), PlatformKind.MOSSY_ROOT),
                PlatformDef("mid_3", RectBox(1360f, 480f, 260f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("floor", RectBox(0f, 830f, w, 150f), PlatformKind.MOSSY_ROOT),
                PlatformDef("orb_uf_1", RectBox(760f, 700f, 44f, 44f), PlatformKind.POGO_ORB)
            ),
            shrines = listOf(
                ShrineDef("shrine_forest", 280f, 310f, "Rootbound Shrine")
            ),
            enemies = listOf(
                EnemySpawnDef("uf_spore_1", EnemyKind.SPORE_CRAWLER, 1080f, 540f, 950f, 1200f),
                EnemySpawnDef("uf_thorn_1", EnemyKind.THORNWEAVER, 1520f, 410f, 1380f, 1600f),
                EnemySpawnDef("uf_spore_2", EnemyKind.SPORE_CRAWLER, 1200f, 770f, 820f, 1650f),
                EnemySpawnDef("uf_spore_3", EnemyKind.SPORE_CRAWLER, 460f, 770f, 220f, 760f)
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.UP,
                    triggerRect = RectBox(w - 160f, 20f, 140f, 140f),
                    targetRoomId = "fk_sanctuary",
                    spawnX = 1480f,
                    spawnY = 620f
                ),
                RoomExitDef(
                    direction = ExitDirection.LEFT,
                    triggerRect = RectBox(-8f, 560f, 40f, 270f),
                    targetRoomId = "uf_canopy",
                    spawnX = 2240f,
                    spawnY = 720f
                )
            ).let {
                // Also let top-left doorway return back up to Hollow Sanctuary cleanly
                listOf(
                    RoomExitDef(
                        direction = ExitDirection.RIGHT,
                        triggerRect = RectBox(-8f, 120f, 42f, 190f),
                        targetRoomId = "fk_sanctuary",
                        spawnX = 1480f,
                        spawnY = 620f
                    ),
                    RoomExitDef(
                        direction = ExitDirection.LEFT,
                        triggerRect = RectBox(-8f, 560f, 40f, 270f),
                        targetRoomId = "uf_canopy",
                        spawnX = 2240f,
                        spawnY = 720f
                    )
                )
            }
        )
    }

    private fun ufCanopy(): RoomDef {
        val w = 2400f
        val h = 920f
        return RoomDef(
            id = "uf_canopy",
            name = "Whispering Canopy",
            area = AreaId.UNDERGROUND_FOREST,
            width = w,
            height = h,
            mapX = 2,
            mapY = 2,
            platforms = listOf(
                PlatformDef("ceil", RectBox(0f, -40f, w, 60f), PlatformKind.MOSSY_ROOT),
                PlatformDef("floor_r", RectBox(1260f, 790f, 1140f, 150f), PlatformKind.MOSSY_ROOT),
                PlatformDef("floor_l", RectBox(0f, 790f, 760f, 150f), PlatformKind.MOSSY_ROOT),
                // Spore chasm with pogo buds
                PlatformDef("chasm_floor", RectBox(760f, 875f, 500f, 60f), PlatformKind.MOSSY_ROOT),
                PlatformDef("chasm_spikes", RectBox(770f, 848f, 480f, 28f), PlatformKind.SPIKES),
                PlatformDef("bud_1", RectBox(880f, 710f, 48f, 48f), PlatformKind.POGO_ORB),
                PlatformDef("bud_2", RectBox(1080f, 670f, 48f, 48f), PlatformKind.POGO_ORB),
                // Canopy walkways & secret room
                PlatformDef("canopy_1", RectBox(1520f, 610f, 240f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("canopy_2", RectBox(1820f, 450f, 420f, 28f), PlatformKind.MOSSY_ROOT),
                PlatformDef("canopy_roof", RectBox(1820f, 240f, 420f, 24f), PlatformKind.MOSSY_ROOT),
                PlatformDef("canopy_3", RectBox(420f, 620f, 240f, 22f), PlatformKind.ONE_WAY)
            ),
            breakableWalls = listOf(
                BreakableWallDef("uf_secret_wall", RectBox(1880f, 264f, 34f, 186f))
            ),
            relics = listOf(
                RelicDef("uf_heart_1", 2100f, 405f, RelicKind.MOONSTONE_SHARD)
            ),
            npcs = listOf(
                NpcDef(
                    id = "npc_lyra",
                    x = 1420f,
                    y = 790f,
                    name = "Moss-Keeper Lyra",
                    title = "Tender of Spores",
                    lines = listOf(
                        "The roots remember sunlight, though Sylva's grief has turned their sap to poison.",
                        "She guards the western sanctum. Break her Briar Crown to gain the Eclipse Nova.",
                        "Cracked bark high in the eastern canopy hides an ancient Verdant Heart."
                    )
                )
            ),
            enemies = listOf(
                EnemySpawnDef("can_thorn_1", EnemyKind.THORNWEAVER, 1660f, 540f, 1520f, 1750f),
                EnemySpawnDef("can_spore_1", EnemyKind.SPORE_CRAWLER, 1980f, 730f, 1660f, 2240f),
                EnemySpawnDef("can_thorn_2", EnemyKind.THORNWEAVER, 540f, 550f, 420f, 650f),
                EnemySpawnDef("can_stalk_1", EnemyKind.GLOOM_STALKER, 320f, 730f, 140f, 680f)
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.RIGHT,
                    triggerRect = RectBox(w - 36f, 540f, 40f, 250f),
                    targetRoomId = "uf_descent",
                    spawnX = 110f,
                    spawnY = 750f
                ),
                RoomExitDef(
                    direction = ExitDirection.LEFT,
                    triggerRect = RectBox(-8f, 540f, 40f, 250f),
                    targetRoomId = "uf_sanctum",
                    spawnX = 1520f,
                    spawnY = 640f
                )
            )
        )
    }

    private fun ufSanctum(): RoomDef {
        val w = 1700f
        val h = 820f
        return RoomDef(
            id = "uf_sanctum",
            name = "Fungal Sanctum",
            area = AreaId.UNDERGROUND_FOREST,
            width = w,
            height = h,
            mapX = 1,
            mapY = 2,
            bossId = "boss_sylva",
            platforms = listOf(
                PlatformDef("ceil", RectBox(0f, -40f, w, 60f), PlatformKind.MOSSY_ROOT),
                PlatformDef("floor", RectBox(0f, 700f, w, 140f), PlatformKind.MOSSY_ROOT),
                PlatformDef("bough_l", RectBox(240f, 540f, 220f, 20f), PlatformKind.ONE_WAY),
                PlatformDef("bough_c", RectBox(730f, 440f, 240f, 20f), PlatformKind.ONE_WAY),
                PlatformDef("bough_r", RectBox(1240f, 540f, 220f, 20f), PlatformKind.ONE_WAY)
            ),
            enemies = listOf(
                EnemySpawnDef(
                    id = "boss_sylva",
                    kind = EnemyKind.BOSS_SYLVA,
                    x = 500f,
                    y = 580f,
                    patrolMinX = 160f,
                    patrolMaxX = 1540f,
                    isBoss = true
                )
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.RIGHT,
                    triggerRect = RectBox(w - 36f, 440f, 40f, 260f),
                    targetRoomId = "uf_canopy",
                    spawnX = 110f,
                    spawnY = 710f
                ),
                RoomExitDef(
                    direction = ExitDirection.LEFT,
                    triggerRect = RectBox(-8f, 440f, 40f, 260f),
                    targetRoomId = "sc_causeway",
                    spawnX = 2120f,
                    spawnY = 660f,
                    requiresBossDefeated = "boss_sylva"
                )
            )
        )
    }

    private fun scCauseway(): RoomDef {
        val w = 2300f
        val h = 880f
        return RoomDef(
            id = "sc_causeway",
            name = "Drowned Causeway",
            area = AreaId.SUNKEN_CITY,
            width = w,
            height = h,
            mapX = 0,
            mapY = 2,
            platforms = listOf(
                PlatformDef("ceil", RectBox(0f, -40f, w, 60f), PlatformKind.SUNKEN_MARBLE),
                PlatformDef("left_wall", RectBox(-40f, 0f, 60f, h), PlatformKind.SUNKEN_MARBLE),
                PlatformDef("floor_r", RectBox(680f, 750f, 1620f, 150f), PlatformKind.SUNKEN_MARBLE),
                PlatformDef("floor_l", RectBox(0f, 750f, 360f, 150f), PlatformKind.SUNKEN_MARBLE),
                // Drop gap to sc_cistern between x=360..680
                PlatformDef("bridge_1", RectBox(900f, 590f, 280f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("bridge_2", RectBox(1320f, 460f, 340f, 26f), PlatformKind.SUNKEN_MARBLE),
                // Void barrier protecting Starlight Vessel
                PlatformDef("void_gate_sc", RectBox(1460f, 310f, 28f, 150f), PlatformKind.VOID_BARRIER),
                PlatformDef("bridge_3", RectBox(440f, 620f, 200f, 22f), PlatformKind.ONE_WAY)
            ),
            shrines = listOf(
                ShrineDef("shrine_sunken", 2040f, 750f, "Causeway Shrine")
            ),
            relics = listOf(
                RelicDef("sc_vessel_1", 1590f, 415f, RelicKind.STARLIGHT_VESSEL)
            ),
            enemies = listOf(
                EnemySpawnDef("sc_phantom_1", EnemyKind.TIDE_PHANTOM, 1180f, 420f, 920f, 1500f),
                EnemySpawnDef("sc_golem_1", EnemyKind.CORAL_GOLEM, 1140f, 690f, 880f, 1480f),
                EnemySpawnDef("sc_phantom_2", EnemyKind.TIDE_PHANTOM, 1740f, 520f, 1500f, 1980f)
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.RIGHT,
                    triggerRect = RectBox(w - 36f, 480f, 40f, 270f),
                    targetRoomId = "uf_sanctum",
                    spawnX = 110f,
                    spawnY = 620f
                ),
                RoomExitDef(
                    direction = ExitDirection.DOWN,
                    triggerRect = RectBox(370f, h - 30f, 300f, 45f),
                    targetRoomId = "sc_cistern",
                    spawnX = 520f,
                    spawnY = 140f
                )
            )
        )
    }

    private fun scCistern(): RoomDef {
        val w = 2400f
        val h = 900f
        return RoomDef(
            id = "sc_cistern",
            name = "Clockwork Cistern",
            area = AreaId.SUNKEN_CITY,
            width = w,
            height = h,
            mapX = 0,
            mapY = 3,
            platforms = listOf(
                PlatformDef("ceil_l", RectBox(0f, -40f, 370f, 60f), PlatformKind.SUNKEN_MARBLE),
                PlatformDef("ceil_r", RectBox(670f, -40f, w - 670f, 60f), PlatformKind.SUNKEN_MARBLE),
                PlatformDef("left_wall", RectBox(-40f, 0f, 60f, h), PlatformKind.SUNKEN_MARBLE),
                PlatformDef("floor_l", RectBox(0f, 770f, 880f, 150f), PlatformKind.SUNKEN_MARBLE),
                PlatformDef("cistern_pit", RectBox(880f, 855f, 740f, 60f), PlatformKind.SUNKEN_MARBLE),
                PlatformDef("cistern_spikes", RectBox(895f, 826f, 710f, 30f), PlatformKind.SPIKES),
                PlatformDef("orb_sc_1", RectBox(1010f, 680f, 46f, 46f), PlatformKind.POGO_ORB),
                PlatformDef("orb_sc_2", RectBox(1230f, 640f, 46f, 46f), PlatformKind.POGO_ORB),
                PlatformDef("orb_sc_3", RectBox(1450f, 680f, 46f, 46f), PlatformKind.POGO_ORB),
                PlatformDef("floor_r", RectBox(1620f, 770f, 780f, 150f), PlatformKind.SUNKEN_MARBLE),
                // Ascent back up to sc_causeway + secret wall
                PlatformDef("step_up_1", RectBox(240f, 600f, 200f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("step_up_2", RectBox(440f, 440f, 200f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("step_up_3", RectBox(260f, 280f, 200f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("secret_shelf", RectBox(1940f, 520f, 420f, 26f), PlatformKind.SUNKEN_MARBLE),
                PlatformDef("secret_roof", RectBox(1940f, 320f, 420f, 24f), PlatformKind.SUNKEN_MARBLE)
            ),
            breakableWalls = listOf(
                BreakableWallDef("sc_secret_wall", RectBox(1980f, 344f, 34f, 176f))
            ),
            relics = listOf(
                RelicDef("sc_moonstone_1", 2240f, 475f, RelicKind.MOONSTONE_SHARD)
            ),
            npcs = listOf(
                NpcDef(
                    id = "npc_orin",
                    x = 640f,
                    y = 770f,
                    name = "Cartographer Orin",
                    title = "Chronicler of Tides",
                    lines = listOf(
                        "Ah, a traveler with dry boots! Look upon my charts—I have inked the remaining corridors of Chorus and the Abyss.",
                        "East lies the Abyssal Gatehouse. Only the Briar Nova or mighty resonance can shatter its Obsidian Seal."
                    ),
                    revealsMap = true
                )
            ),
            enemies = listOf(
                EnemySpawnDef("cis_golem_1", EnemyKind.CORAL_GOLEM, 1780f, 710f, 1650f, 2080f),
                EnemySpawnDef("cis_phantom_1", EnemyKind.TIDE_PHANTOM, 1260f, 470f, 940f, 1580f),
                EnemySpawnDef("cis_lancer_1", EnemyKind.ABYSSAL_LANCER, 2040f, 710f, 1820f, 2260f)
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.UP,
                    triggerRect = RectBox(370f, -10f, 300f, 50f),
                    targetRoomId = "sc_causeway",
                    spawnX = 520f,
                    spawnY = 540f
                ),
                RoomExitDef(
                    direction = ExitDirection.RIGHT,
                    triggerRect = RectBox(w - 36f, 520f, 40f, 250f),
                    targetRoomId = "sc_gatehouse",
                    spawnX = 90f,
                    spawnY = 700f
                )
            )
        )
    }

    private fun scGatehouse(): RoomDef {
        val w = 2100f
        val h = 920f
        return RoomDef(
            id = "sc_gatehouse",
            name = "Abyssal Gatehouse",
            area = AreaId.SUNKEN_CITY,
            width = w,
            height = h,
            mapX = 1,
            mapY = 3,
            platforms = listOf(
                PlatformDef("ceil", RectBox(0f, -40f, w, 60f), PlatformKind.SUNKEN_MARBLE),
                PlatformDef("floor", RectBox(0f, 780f, w, 160f), PlatformKind.SUNKEN_MARBLE),
                PlatformDef("gate_p1", RectBox(440f, 620f, 240f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("gate_p2", RectBox(820f, 490f, 260f, 24f), PlatformKind.SUNKEN_MARBLE),
                PlatformDef("gate_p3", RectBox(1240f, 610f, 240f, 22f), PlatformKind.ONE_WAY),
                // Obsidian Seal blocking passage to Abyssal Depths until Briar Nova breaks it (or Special!)
                PlatformDef("obsidian_seal_1", RectBox(1760f, 540f, 36f, 240f), PlatformKind.OBSIDIAN_SEAL)
            ),
            enemies = listOf(
                EnemySpawnDef("gh_lancer_1", EnemyKind.ABYSSAL_LANCER, 660f, 720f, 400f, 940f),
                EnemySpawnDef("gh_phantom_1", EnemyKind.TIDE_PHANTOM, 1020f, 360f, 780f, 1340f),
                EnemySpawnDef("gh_golem_1", EnemyKind.CORAL_GOLEM, 1460f, 720f, 1200f, 1690f)
            ),
            loreStones = listOf(
                LoreStoneDef(1660f, 780f, "CAST SPECIAL (BRIAR NOVA) TO SHATTER THE OBSIDIAN SEAL")
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.LEFT,
                    triggerRect = RectBox(-8f, 520f, 40f, 260f),
                    targetRoomId = "sc_cistern",
                    spawnX = 2240f,
                    spawnY = 700f
                ),
                RoomExitDef(
                    direction = ExitDirection.RIGHT,
                    triggerRect = RectBox(w - 36f, 520f, 40f, 260f),
                    targetRoomId = "ad_chasm",
                    spawnX = 90f,
                    spawnY = 700f
                )
            )
        )
    }

    private fun adChasm(): RoomDef {
        val w = 2300f
        val h = 920f
        return RoomDef(
            id = "ad_chasm",
            name = "Obsidian Chasm",
            area = AreaId.ABYSSAL_DEPTHS,
            width = w,
            height = h,
            mapX = 2,
            mapY = 3,
            platforms = listOf(
                PlatformDef("ceil", RectBox(0f, -40f, w, 60f), PlatformKind.OBSIDIAN),
                PlatformDef("floor_l", RectBox(0f, 780f, 740f, 160f), PlatformKind.OBSIDIAN),
                PlatformDef("chasm_bot", RectBox(740f, 875f, 640f, 60f), PlatformKind.OBSIDIAN),
                PlatformDef("chasm_sp", RectBox(760f, 848f, 600f, 28f), PlatformKind.SPIKES),
                PlatformDef("void_isle_1", RectBox(840f, 660f, 170f, 24f), PlatformKind.OBSIDIAN),
                PlatformDef("void_isle_2", RectBox(1120f, 560f, 170f, 24f), PlatformKind.OBSIDIAN),
                PlatformDef("floor_r", RectBox(1380f, 780f, 920f, 160f), PlatformKind.OBSIDIAN),
                PlatformDef("orb_ad_1", RectBox(1020f, 470f, 44f, 44f), PlatformKind.POGO_ORB)
            ),
            shrines = listOf(
                ShrineDef("shrine_abyss", 240f, 780f, "Abyssal Shrine")
            ),
            enemies = listOf(
                EnemySpawnDef("ad_mite_1", EnemyKind.VOID_MITE, 540f, 730f, 340f, 700f),
                EnemySpawnDef("ad_sent_1", EnemyKind.UMBRAL_SENTINEL, 1680f, 720f, 1460f, 1980f),
                EnemySpawnDef("ad_mite_2", EnemyKind.VOID_MITE, 2020f, 730f, 1780f, 2180f)
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.LEFT,
                    triggerRect = RectBox(-8f, 520f, 40f, 260f),
                    targetRoomId = "sc_gatehouse",
                    spawnX = 1960f,
                    spawnY = 700f
                ),
                RoomExitDef(
                    direction = ExitDirection.RIGHT,
                    triggerRect = RectBox(w - 36f, 520f, 40f, 260f),
                    targetRoomId = "ad_mirrors",
                    spawnX = 90f,
                    spawnY = 700f
                )
            )
        )
    }

    private fun adMirrors(): RoomDef {
        val w = 2200f
        val h = 900f
        return RoomDef(
            id = "ad_mirrors",
            name = "Hall of Mirrors",
            area = AreaId.ABYSSAL_DEPTHS,
            width = w,
            height = h,
            mapX = 3,
            mapY = 3,
            platforms = listOf(
                PlatformDef("ceil", RectBox(0f, -40f, w, 60f), PlatformKind.OBSIDIAN),
                PlatformDef("floor_main", RectBox(0f, 770f, w, 150f), PlatformKind.OBSIDIAN),
                PlatformDef("mir_1", RectBox(440f, 610f, 220f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("mir_2", RectBox(760f, 460f, 220f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("mir_altar", RectBox(1020f, 320f, 280f, 26f), PlatformKind.OBSIDIAN),
                PlatformDef("mir_3", RectBox(1400f, 470f, 220f, 22f), PlatformKind.ONE_WAY),
                PlatformDef("void_gate_ad", RectBox(1660f, 530f, 28f, 240f), PlatformKind.VOID_BARRIER)
            ),
            relics = listOf(
                RelicDef("ad_sigil_1", 1160f, 275f, RelicKind.ABILITY_ABYSSAL_SIGIL)
            ),
            enemies = listOf(
                EnemySpawnDef("mir_sent_1", EnemyKind.UMBRAL_SENTINEL, 840f, 710f, 540f, 1180f),
                EnemySpawnDef("mir_lancer_1", EnemyKind.ABYSSAL_LANCER, 1460f, 710f, 1220f, 1620f),
                EnemySpawnDef("mir_mite_1", EnemyKind.VOID_MITE, 1920f, 720f, 1740f, 2100f)
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.LEFT,
                    triggerRect = RectBox(-8f, 510f, 40f, 260f),
                    targetRoomId = "ad_chasm",
                    spawnX = 2160f,
                    spawnY = 700f
                ),
                RoomExitDef(
                    direction = ExitDirection.RIGHT,
                    triggerRect = RectBox(w - 36f, 510f, 40f, 260f),
                    targetRoomId = "ad_throne",
                    spawnX = 110f,
                    spawnY = 640f
                )
            )
        )
    }

    private fun adThrone(): RoomDef {
        val w = 1800f
        val h = 840f
        return RoomDef(
            id = "ad_throne",
            name = "Throne of the Eclipsed Sun",
            area = AreaId.ABYSSAL_DEPTHS,
            width = w,
            height = h,
            mapX = 4,
            mapY = 3,
            bossId = "boss_solarius",
            platforms = listOf(
                PlatformDef("ceil", RectBox(0f, -40f, w, 60f), PlatformKind.OBSIDIAN),
                PlatformDef("right_wall", RectBox(w - 20f, 0f, 60f, h), PlatformKind.OBSIDIAN),
                PlatformDef("floor", RectBox(0f, 710f, w, 150f), PlatformKind.OBSIDIAN),
                PlatformDef("throne_l", RectBox(260f, 540f, 220f, 20f), PlatformKind.ONE_WAY),
                PlatformDef("throne_r", RectBox(1320f, 540f, 220f, 20f), PlatformKind.ONE_WAY),
                PlatformDef("throne_c", RectBox(770f, 420f, 260f, 20f), PlatformKind.ONE_WAY)
            ),
            enemies = listOf(
                EnemySpawnDef(
                    id = "boss_solarius",
                    kind = EnemyKind.BOSS_SOLARIUS,
                    x = 1280f,
                    y = 590f,
                    patrolMinX = 140f,
                    patrolMaxX = 1660f,
                    isBoss = true
                )
            ),
            exits = listOf(
                RoomExitDef(
                    direction = ExitDirection.LEFT,
                    triggerRect = RectBox(-8f, 450f, 40f, 260f),
                    targetRoomId = "ad_mirrors",
                    spawnX = 2070f,
                    spawnY = 680f
                )
            )
        )
    }
}
