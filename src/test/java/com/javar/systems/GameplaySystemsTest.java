package com.javar.systems;

import com.javar.appearance.Direction;
import com.javar.appearance.OutfitColors;
import com.javar.components.Appearance;
import com.javar.components.CharacterClass;
import com.javar.components.ConditionInstance;
import com.javar.components.ConditionSet;
import com.javar.components.ConditionType;
import com.javar.components.Equipment;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.components.Velocity;
import com.javar.ecs.UpdatePhase;
import com.javar.ecs.World;
import com.javar.engine.Camera;
import com.javar.engine.GameState;
import com.javar.engine.SessionState;
import com.javar.items.EquipmentSlot;
import com.javar.items.ItemInstance;
import com.javar.items.ItemRegistry;
import com.javar.world.TileMap;
import com.javar.world.WorldFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GameplaySystemsTest {

    @Test
    void conditionSystemComputesPercentHealingAndExpiresCleanly() {
        World world = new World();
        SessionState session = new SessionState();
        session.state = GameState.PLAYING;
        world.putResource(SessionState.class, session);
        world.registerSystem(UpdatePhase.CONDITIONS, new ConditionSystem());

        int e = world.createEntity();
        Stats stats = world.add(e, new Stats(200, 100, 10, 5, 0.5));
        stats.health = 100;
        world.add(e, new Velocity(200));
        world.add(e, new Transform(0, 0, Direction.DOWN));

        // 10% of 200 HP = +20 HP (verifies old integer-division bug is gone)
        EntitySpawners.addCondition(world, e, new ConditionInstance(ConditionType.REGEN_PERCENT_HEALTH, 0, 10, 1.0, 1.5, -1));
        EntitySpawners.addCondition(world, e, ConditionInstance.haste(50, 1.0));

        world.update(0.5);
        assertEquals(120, stats.health);
        assertEquals(300.0, world.require(e, Velocity.class).effectiveSpeed(), 0.01);

        // Advance past haste expiration
        world.update(0.6);
        assertEquals(200.0, world.require(e, Velocity.class).effectiveSpeed(), 0.01);
        assertEquals(1, world.require(e, ConditionSet.class).active.size());
    }

    @Test
    void equipmentSyncUpdatesStatsAndMarksPaperdollDirty() {
        World world = new World();
        int e = world.createEntity();
        Stats stats = world.add(e, new Stats(100, 50, 10, 2, 0.4));
        Equipment equip = world.add(e, new Equipment());
        Appearance app = world.add(e, new Appearance(0, 1, 1, 1, OutfitColors.DEFAULT));
        app.dirty = false;

        equip.equip(new ItemInstance(ItemRegistry.get("ranger_armor")));
        EntitySpawners.syncEquipment(world, e);

        assertTrue(app.dirty, "Equipping gear must mark paperdoll appearance dirty");
        assertEquals(130, stats.effectiveMaxHealth());
        assertEquals(8, stats.effectiveDefense());

        equip.unequip(EquipmentSlot.BODY);
        EntitySpawners.syncEquipment(world, e);
        assertEquals(100, stats.effectiveMaxHealth());
        assertEquals(2, stats.effectiveDefense());
    }

    @Test
    void worldFactoryPopulatesValidPlayerAndBoundsSafeTileMap() {
        TileMap map = TileMap.load("maps/worldV3.txt");
        assertTrue(map.width() > 0 && map.height() > 0);
        assertTrue(map.isSolid(-1, 0), "Out-of-bounds must be solid");
        assertTrue(map.isSolid(map.width(), map.height()), "Out-of-bounds must be solid");

        World world = new World();
        SessionState session = new SessionState();
        world.putResource(SessionState.class, session);
        world.putResource(TileMap.class, map);
        world.putResource(Camera.class, new Camera());

        int playerId = WorldFactory.populateWorld(world, "Hero", CharacterClass.WARRIOR, 0, 1, 1, 1, OutfitColors.DEFAULT);
        assertTrue(world.isAlive(playerId));
        assertTrue(world.entityCount() > 8);
    }

    @Test
    void cameraShakeDecaysToZeroWithoutThrowing() {
        World world = new World();
        SessionState session = new SessionState();
        Camera camera = new Camera();
        world.putResource(SessionState.class, session);
        world.putResource(Camera.class, camera);
        world.putResource(TileMap.class, TileMap.load("maps/worldV3.txt"));
        world.registerSystem(UpdatePhase.CAMERA, new CameraSystem());

        camera.addShake(0.14, 4.0);
        // Step past full shake duration — must decay cleanly without IllegalArgumentException
        assertDoesNotThrow(() -> {
            for (int i = 0; i < 20; i++) {
                world.update(1.0 / 60.0);
            }
        });
        assertEquals(0.0, camera.shakeTime);
        assertEquals(0.0, camera.shakeOffsetX);
        assertEquals(0.0, camera.shakeOffsetY);
    }
}
