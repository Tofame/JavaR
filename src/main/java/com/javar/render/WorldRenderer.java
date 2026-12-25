package com.javar.render;

import com.javar.appearance.PaperdollCompositor;
import com.javar.components.Appearance;
import com.javar.components.Collider;
import com.javar.components.CombatState;
import com.javar.components.Equipment;
import com.javar.components.Faction;
import com.javar.components.FloatingText;
import com.javar.components.Identity;
import com.javar.components.SpriteVisual;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.components.VisualEffect;
import com.javar.ecs.World;
import com.javar.engine.AssetManager;
import com.javar.engine.Camera;
import com.javar.engine.GameConfig;
import com.javar.engine.SessionState;
import com.javar.systems.EntitySpawners;
import com.javar.world.TileDefinition;
import com.javar.world.TileMap;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Renders the culled tile map, Y-sorted ECS entities (including color-masked paperdolls),
 * layered visual effects, overhead bars, and floating combat text.
 */
public final class WorldRenderer {

    private static final Font NAME_FONT = new Font("SansSerif", Font.BOLD, 12);
    private static final Font FLOAT_FONT = new Font("SansSerif", Font.BOLD, 15);

    private final List<RenderEntry> renderQueue = new ArrayList<>(64);

    public void render(Graphics2D g, World world, AssetManager assets) {
        TileMap map = world.requireResource(TileMap.class);
        Camera camera = world.requireResource(Camera.class);
        SessionState session = world.requireResource(SessionState.class);

        drawTiles(g, map, camera, assets);
        drawEffects(g, world, camera, assets, 0);
        drawEntitiesYSorted(g, world, camera, assets, session);
        drawEffects(g, world, camera, assets, 1);
        drawFloatingTexts(g, world, camera);
    }

    private void drawTiles(Graphics2D g, TileMap map, Camera camera, AssetManager assets) {
        int tileSize = GameConfig.TILE_SIZE;
        int startCol = Math.max(0, (int) Math.floor(camera.x / tileSize) - 1);
        int endCol = Math.min(map.width() - 1, (int) Math.ceil((camera.x + GameConfig.SCREEN_WIDTH) / tileSize) + 1);
        int startRow = Math.max(0, (int) Math.floor(camera.y / tileSize) - 1);
        int endRow = Math.min(map.height() - 1, (int) Math.ceil((camera.y + GameConfig.SCREEN_HEIGHT) / tileSize) + 1);

        for (int row = startRow; row <= endRow; row++) {
            for (int col = startCol; col <= endCol; col++) {
                TileDefinition def = map.definitionAt(col, row);
                if (def.spritePath() == null) {
                    continue;
                }
                BufferedImage img = assets.getScaledImage(def.spritePath(), GameConfig.SCALE);
                if (img == null) {
                    continue;
                }
                int sx = camera.screenX(col * (double) tileSize);
                int sy = camera.screenY(row * (double) tileSize);
                int ox = img.getWidth() > tileSize ? img.getWidth() - tileSize : 0;
                int oy = img.getHeight() > tileSize ? img.getHeight() - tileSize : 0;
                g.drawImage(img, sx - ox, sy - oy, null);
            }
        }
    }

    private void drawEntitiesYSorted(Graphics2D g, World world, Camera camera, AssetManager assets, SessionState session) {
        renderQueue.clear();
        world.forEach(Transform.class, SpriteVisual.class, (id, tr, vis) -> {
            Collider col = world.get(id, Collider.class);
            double sortY = tr.y + (col != null ? col.offsetY + col.height : GameConfig.TILE_SIZE);
            renderQueue.add(new RenderEntry(id, tr, vis, sortY));
        });

        renderQueue.sort(Comparator.comparingDouble(RenderEntry::sortY));

        for (int i = 0; i < renderQueue.size(); i++) {
            RenderEntry entry = renderQueue.get(i);
            int id = entry.entityId;
            Transform tr = entry.transform;
            SpriteVisual vis = entry.visual;

            int sx = camera.screenX(tr.x) + vis.offsetX;
            int sy = camera.screenY(tr.y) + vis.offsetY;

            // Frustum cull with generous margin for large portals/sprites
            if (sx < -420 || sx > GameConfig.SCREEN_WIDTH + 420 || sy < -420 || sy > GameConfig.SCREEN_HEIGHT + 420) {
                continue;
            }

            BufferedImage frame = resolveSpriteFrame(world, id, tr, vis, assets);
            if (frame != null) {
                if (vis.forcedWidth > 0 && vis.forcedHeight > 0) {
                    g.drawImage(frame, sx, sy, vis.forcedWidth, vis.forcedHeight, null);
                } else {
                    g.drawImage(frame, sx, sy, null);
                }
            }

            // Target-lock crimson outline box around locked enemy
            if (id == session.lockedTargetId) {
                int bx = camera.screenX(tr.x) + 2;
                int by = camera.screenY(tr.y) + 2;
                int bw = GameConfig.TILE_SIZE - 4;
                int bh = GameConfig.TILE_SIZE - 4;
                g.setColor(new Color(235, 45, 45, 225));
                g.setStroke(new java.awt.BasicStroke(2.5f));
                g.drawRect(bx, by, bw, bh);
                g.setStroke(new java.awt.BasicStroke(1f));
            }

            // Hit flash highlight
            CombatState combat = world.get(id, CombatState.class);
            if (combat != null && combat.hitFlashTimer > 0 && frame != null) {
                int w = vis.forcedWidth > 0 ? vis.forcedWidth : frame.getWidth();
                int h = vis.forcedHeight > 0 ? vis.forcedHeight : frame.getHeight();
                g.setColor(new Color(255, 70, 70, 110));
                g.fillOval(sx + 8, sy + 8, Math.max(16, w - 16), Math.max(16, h - 16));
            }

            drawOverheadBars(g, world, id, camera.screenX(tr.x), camera.screenY(tr.y));

            if (session.showColliders) {
                Collider col = world.get(id, Collider.class);
                if (col != null) {
                    g.setColor(new Color(255, 60, 60, 180));
                    g.drawRect(camera.screenX(tr.x) + col.offsetX, camera.screenY(tr.y) + col.offsetY, col.width, col.height);
                }
            }
        }
    }

    private BufferedImage resolveSpriteFrame(World world, int id, Transform tr, SpriteVisual vis, AssetManager assets) {
        Appearance appearance = world.get(id, Appearance.class);
        if (appearance != null) {
            Equipment equip = world.get(id, Equipment.class);
            BufferedImage sheet = EntitySpawners.resolveAppearanceSheet(appearance, equip, assets);
            return PaperdollCompositor.extractFrame(sheet, tr.facing, vis.animRow);
        }
        BufferedImage sheet = assets.getScaledImage(vis.sheetPath, GameConfig.SCALE);
        if (sheet == null) {
            return null;
        }
        if (vis.directionalSheet) {
            return PaperdollCompositor.extractFrame(sheet, tr.facing, vis.animRow);
        }
        return sheet;
    }

    private void drawOverheadBars(Graphics2D g, World world, int id, int sx, int sy) {
        Identity identity = world.get(id, Identity.class);
        if (identity == null) {
            return;
        }
        Stats stats = world.get(id, Stats.class);
        int centerX = sx + GameConfig.TILE_SIZE / 2;
        int barW = 46;
        int barH = 5;
        int topY = sy - 10;

        if (stats != null && identity.showManaBar && stats.effectiveMaxMana() > 0) {
            UiStyle.drawBar(g, centerX - barW / 2, topY, barW, barH - 1, stats.manaRatio(), UiStyle.MP_BLUE, new Color(20, 20, 30, 190));
            topY -= 6;
        }
        if (stats != null && identity.showHealthBar) {
            double ratio = stats.healthRatio();
            UiStyle.drawBar(g, centerX - barW / 2, topY, barW, barH, ratio, UiStyle.healthBarColor(ratio), new Color(20, 20, 30, 190));
            topY -= 6;
        }
        if (identity.showName && identity.name != null && !identity.name.isBlank()) {
            Color nameColor = switch (identity.faction) {
                case PLAYER -> new Color(110, 235, 120);
                case MONSTER -> new Color(255, 110, 115);
                case NPC -> new Color(105, 190, 255);
                case OBJECT -> new Color(245, 215, 120);
            };
            g.setFont(NAME_FONT);
            FontMetrics fm = g.getFontMetrics();
            int tx = centerX - fm.stringWidth(identity.name) / 2;
            UiStyle.drawShadowText(g, identity.name, tx, topY, nameColor);
        }
    }

    private void drawEffects(Graphics2D g, World world, Camera camera, AssetManager assets, int targetLayer) {
        world.forEach(VisualEffect.class, Transform.class, (id, fx, tr) -> {
            if (fx.layer != targetLayer) {
                return;
            }
            BufferedImage[] frames = assets.getEffectFrames(fx.effectId);
            if (frames == null || frames.length == 0) {
                return;
            }
            int frameIdx = Math.min(frames.length - 1, (int) (fx.elapsed / fx.frameInterval));
            int sx = camera.screenX(tr.x) + fx.offsetX;
            int sy = camera.screenY(tr.y) + fx.offsetY;
            g.drawImage(frames[frameIdx], sx, sy, null);
        });
    }

    private void drawFloatingTexts(Graphics2D g, World world, Camera camera) {
        g.setFont(FLOAT_FONT);
        Composite original = g.getComposite();
        world.forEach(FloatingText.class, Transform.class, (id, ft, tr) -> {
            float alpha = (float) Math.max(0.0, Math.min(1.0, 1.0 - (ft.elapsed / ft.duration)));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            int sx = camera.screenX(tr.x);
            int sy = camera.screenY(tr.y);
            UiStyle.drawShadowText(g, ft.text, sx, sy, ft.color);
        });
        g.setComposite(original);
    }

    private record RenderEntry(int entityId, Transform transform, SpriteVisual visual, double sortY) {
    }
}
