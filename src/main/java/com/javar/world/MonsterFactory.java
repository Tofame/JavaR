package com.javar.world;

import com.javar.appearance.Direction;
import com.javar.components.AiBrain;
import com.javar.components.Collider;
import com.javar.components.CombatState;
import com.javar.components.ConditionSet;
import com.javar.components.Faction;
import com.javar.components.Identity;
import com.javar.components.MonsterMeta;
import com.javar.components.SpriteVisual;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.components.Velocity;
import com.javar.ecs.World;
import com.javar.engine.GameConfig;

/**
 * Spawns ECS monster entities from {@link MonsterTemplate} definitions.
 */
public final class MonsterFactory {

    private MonsterFactory() {
    }

    public static int spawnMonster(World world, String templateId, int tileCol, int tileRow) {
        return spawnMonster(world, MonsterRegistry.get(templateId), tileCol, tileRow);
    }

    public static int spawnMonster(World world, MonsterTemplate t, int tileCol, int tileRow) {
        int id = world.createEntity();
        double x = tileCol * GameConfig.TILE_SIZE;
        double y = tileRow * GameConfig.TILE_SIZE;

        world.add(id, new Identity(t.name(), Faction.MONSTER, true, true, false));
        world.add(id, new Transform(x, y, Direction.DOWN));
        world.add(id, new Velocity(t.speed()));

        int colW = t.isBoss() ? 46 : 30;
        int colH = t.isBoss() ? 42 : 26;
        int colOx = (GameConfig.TILE_SIZE - colW) / 2;
        int colOy = GameConfig.TILE_SIZE - colH - 6;
        world.add(id, new Collider(colOx, colOy, colW, colH, true));

        world.add(id, new Stats(t.maxHp(), 0, t.attack(), t.defense(), t.attackInterval()));

        CombatState combat = world.add(id, new CombatState());
        combat.attackRange = t.attackRange();
        combat.xpReward = t.xpReward();
        combat.goldReward = t.goldReward();

        world.add(id, new ConditionSet());

        String sheetKey = t.tintColor() != null
                ? t.spriteKey() + "#tint:" + Integer.toHexString(t.tintColor().getRGB())
                : t.spriteKey();
        SpriteVisual vis = world.add(id, new SpriteVisual(sheetKey, true));
        if (t.renderScale() != 1.0) {
            int scaledW = (int) Math.round(GameConfig.TILE_SIZE * t.renderScale());
            int scaledH = (int) Math.round(GameConfig.TILE_SIZE * t.renderScale());
            vis.forcedWidth = scaledW;
            vis.forcedHeight = scaledH;
            vis.offsetX = -(scaledW - GameConfig.TILE_SIZE) / 2;
            vis.offsetY = -(scaledH - GameConfig.TILE_SIZE);
        }

        world.add(id, new MonsterMeta(
                t.id(), t.isBoss(), t.rangedArcher(), t.onHitCondition(), t.bounceAnimation(), t.guaranteedLootId()));
        world.add(id, new AiBrain(AiBrain.Behavior.CHASE_AND_ATTACK, x, y, t.aggroRange(), t.leashRange()));

        return id;
    }
}
