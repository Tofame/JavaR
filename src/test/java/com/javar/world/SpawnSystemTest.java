package com.javar.world;

import com.javar.appearance.ProceduralSprites;
import com.javar.components.MonsterMeta;
import com.javar.components.Stats;
import com.javar.ecs.UpdatePhase;
import com.javar.ecs.World;
import com.javar.engine.GameState;
import com.javar.engine.SessionState;
import com.javar.systems.SpawnSystem;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.*;

class SpawnSystemTest {

    @Test
    void proceduralSpritesGenerateValid128x96FourDirectionSheets() {
        for (String key : new String[]{"procedural:wolf", "procedural:dire_wolf", "procedural:werewolf_boss"}) {
            BufferedImage img = ProceduralSprites.generate(key);
            assertNotNull(img, "Missing procedural sprite: " + key);
            assertEquals(128, img.getWidth());
            assertEquals(96, img.getHeight());
        }
    }

    @Test
    void spawnZonePopulatesAndRespawnsAfterMonsterDeath() {
        World world = new World();
        SessionState session = new SessionState();
        session.state = GameState.PLAYING;
        world.putResource(SessionState.class, session);
        world.putResource(TileMap.class, TileMap.load("maps/worldV3.txt"));
        world.registerSystem(UpdatePhase.LIFECYCLE, new SpawnSystem());

        SpawnZone wolfZone = new SpawnZone("test_wolves", "timber_wolf", 15, 15, 2, 2, 3.0);
        session.spawnZones.add(wolfZone);

        SpawnSystem.populateInitialSpawns(world, session);
        assertEquals(2, wolfZone.aliveEntities.size());

        // Kill one wolf
        int victim = wolfZone.aliveEntities.get(0);
        world.destroyEntityImmediate(victim);
        world.update(1.0);
        assertEquals(1, wolfZone.aliveEntities.size(), "Should wait for respawn timer before spawning replacement");

        // Advance past respawn delay
        world.update(2.5);
        assertEquals(2, wolfZone.aliveEntities.size(), "SpawnSystem should respawn slain monster");
    }

    @Test
    void werewolfBossHasMassiveHealthAndBossMetadata() {
        World world = new World();
        int bossId = MonsterFactory.spawnMonster(world, "werewolf_boss", 42, 42);
        Stats stats = world.require(bossId, Stats.class);
        MonsterMeta meta = world.require(bossId, MonsterMeta.class);

        assertTrue(stats.effectiveMaxHealth() >= 1000, "Werewolf boss must have big health");
        assertTrue(meta.isBoss);
        assertNotNull(meta.guaranteedLootId);
    }
}
