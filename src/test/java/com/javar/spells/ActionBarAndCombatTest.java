package com.javar.spells;

import com.javar.appearance.Direction;
import com.javar.components.CharacterClass;
import com.javar.components.Collider;
import com.javar.components.CombatState;
import com.javar.components.ConditionSet;
import com.javar.components.Equipment;
import com.javar.components.Faction;
import com.javar.components.Identity;
import com.javar.components.PlayerTag;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.ecs.UpdatePhase;
import com.javar.ecs.World;
import com.javar.engine.Camera;
import com.javar.engine.GameState;
import com.javar.engine.SessionState;
import com.javar.items.EquipmentSlot;
import com.javar.items.ItemInstance;
import com.javar.items.ItemRegistry;
import com.javar.systems.CombatSystem;
import com.javar.systems.EntitySpawners;
import com.javar.systems.GameplayEvents;
import com.javar.systems.ProjectileSystem;
import org.junit.jupiter.api.Test;

import java.awt.event.KeyEvent;

import static org.junit.jupiter.api.Assertions.*;

class ActionBarAndCombatTest {

    @Test
    void actionBarRebindsKeysAndDeduplicatesConflicts() {
        ActionBar bar = new ActionBar();
        assertEquals(KeyEvent.VK_F1, bar.slot(0).keyCode);
        assertEquals(KeyEvent.VK_F2, bar.slot(1).keyCode);

        // Rebind slot 0 to F2 -> slot 1 should automatically unbind
        bar.bindKey(0, KeyEvent.VK_F2);
        assertEquals(KeyEvent.VK_F2, bar.slot(0).keyCode);
        assertEquals(-1, bar.slot(1).keyCode);

        // Rebind slot 1 to arbitrary letter key Q
        bar.bindKey(1, KeyEvent.VK_Q);
        assertEquals(1, bar.findSlotByKey(KeyEvent.VK_Q));

        String before = bar.slot(0).actionId;
        bar.cycleSlotAction(0);
        assertNotEquals(before, bar.slot(0).actionId);
    }

    @Test
    void targetLockedAutoAttackAndTargetedSpellHitMonster() {
        World world = new World();
        SessionState session = new SessionState();
        session.state = GameState.PLAYING;
        session.actionBar.populateDefaults(CharacterClass.SORCERER);
        world.putResource(SessionState.class, session);
        world.putResource(Camera.class, new Camera());
        world.registerSystem(UpdatePhase.COMBAT, new CombatSystem());
        world.registerSystem(UpdatePhase.COMBAT, new ProjectileSystem());

        int player = world.createEntity();
        session.playerEntityId = player;
        world.add(player, new PlayerTag(CharacterClass.SORCERER));
        world.add(player, new Identity("Hero", Faction.PLAYER, true, true, true));
        world.add(player, new Transform(100, 100, Direction.DOWN));
        Stats pStats = world.add(player, new Stats(150, 200, 15, 4, 0.35));
        world.add(player, new CombatState());

        int slime = world.createEntity();
        world.add(slime, new Identity("Slime", Faction.MONSTER, true, true, false));
        world.add(slime, new Transform(150, 100, Direction.LEFT)); // 50 px away (within auto-attack range)
        world.add(slime, new Collider(12, 12, 40, 40, true));
        Stats sStats = world.add(slime, new Stats(120, 0, 8, 2, 1.5));
        world.add(slime, new CombatState());
        world.add(slime, new ConditionSet());

        // Lock target and tick -> auto-attack should fire immediately
        session.lockedTargetId = slime;
        world.update(0.05);
        assertTrue(sStats.health < 120, "Auto-attack should damage locked target within melee range");

        int hpAfterAuto = sStats.health;
        // Let monster invuln window expire, then cast targeted Chain Lightning!
        world.update(0.2);
        world.events().emit(new GameplayEvents.CastSpellEvent(player, "chain_lightning"));
        world.update(0.05);

        assertTrue(sStats.health < hpAfterAuto, "Chain Lightning should hit locked target");
        assertTrue(pStats.mana < 200, "Spell should consume mana");
        assertTrue(session.actionBar.remainingCooldown("chain_lightning") > 0, "Spell should enter cooldown");
    }

    @Test
    void bowmanAutoFiresFlamingArrowsFromAmmoSlotAndConsumesAmmo() {
        World world = new World();
        SessionState session = new SessionState();
        session.state = GameState.PLAYING;
        session.actionBar.populateDefaults(CharacterClass.BOWMAN);
        world.putResource(SessionState.class, session);
        world.putResource(Camera.class, new Camera());
        world.registerSystem(UpdatePhase.COMBAT, new CombatSystem());
        world.registerSystem(UpdatePhase.COMBAT, new ProjectileSystem());

        int bowman = world.createEntity();
        session.playerEntityId = bowman;
        world.add(bowman, new PlayerTag(CharacterClass.BOWMAN));
        world.add(bowman, new Identity("Archer", Faction.PLAYER, true, true, true));
        world.add(bowman, new Transform(100, 100, Direction.RIGHT));
        world.add(bowman, new Stats(155, 130, 13, 4, 0.35));
        world.add(bowman, new CombatState());
        Equipment equip = world.add(bowman, new Equipment());
        equip.equip(new ItemInstance(ItemRegistry.get("recurve_bow")));
        equip.equip(new ItemInstance(ItemRegistry.get("flaming_arrows"), 5));
        EntitySpawners.syncEquipment(world, bowman);

        int slime = world.createEntity();
        world.add(slime, new Identity("Slime", Faction.MONSTER, true, true, false));
        world.add(slime, new Transform(320, 100, Direction.LEFT)); // 220 px away (ranged!)
        world.add(slime, new Collider(12, 12, 40, 40, true));
        Stats sStats = world.add(slime, new Stats(120, 0, 8, 2, 1.5));
        world.add(slime, new CombatState());
        world.add(slime, new ConditionSet());

        session.lockedTargetId = slime;
        for (int i = 0; i < 20; i++) {
            world.update(0.03);
        }

        assertTrue(equip.get(EquipmentSlot.AMMO).quantity() < 5, "Firing bow should consume arrows from Ammo slot");
        assertTrue(sStats.health < 120, "Flying arrow should hit locked ranged target");
        assertFalse(world.require(slime, ConditionSet.class).active.isEmpty(), "Flaming arrow should apply burn DoT");
    }

    @Test
    void actionBarDefaultsHaveHealOnF1AndSupportDragSwapAndNestedBackpacks() {
        ActionBar bar = new ActionBar();
        bar.populateDefaults(CharacterClass.BOWMAN);
        assertEquals("light_heal", bar.slot(0).actionId, "F1 must default to Heal");
        assertEquals(KeyEvent.VK_F1, bar.slot(0).keyCode);
        assertEquals("power_shot", bar.slot(1).actionId);
        assertEquals("arrow_volley", bar.slot(2).actionId);
        assertEquals("health_potion", bar.slot(3).actionId);
        assertEquals("mana_crystal", bar.slot(4).actionId);

        bar.swapSlotActions(0, 1);
        assertEquals("power_shot", bar.slot(0).actionId);
        assertEquals("light_heal", bar.slot(1).actionId);
        assertEquals(KeyEvent.VK_F1, bar.slot(0).keyCode, "Keybinds stay anchored to slots on drag swap");

        // Nested Backpack container test
        ItemInstance pack = new ItemInstance(ItemRegistry.get("traveler_pack"));
        ItemInstance pouch = new ItemInstance(ItemRegistry.get("leather_pouch"));
        pouch.addToContainer(new ItemInstance(ItemRegistry.get("health_potion"), 3));
        pack.addToContainer(pouch);

        assertEquals(3, pack.countRecursive("health_potion"));
        assertTrue(pack.consumeOneRecursive("health_potion"));
        assertEquals(2, pack.countRecursive("health_potion"));

        // Verify NO class has duplicate spells on its default ActionBar!
        for (CharacterClass cls : CharacterClass.values()) {
            bar.populateDefaults(cls);
            java.util.Set<String> seen = new java.util.HashSet<>();
            for (int i = 0; i < bar.slotCount(); i++) {
                assertTrue(seen.add(bar.slot(i).actionId),
                        "Duplicate action in default bar for " + cls + ": " + bar.slot(i).actionId);
            }
        }
    }
}
