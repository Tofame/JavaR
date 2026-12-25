package com.javar.render;

import com.javar.appearance.PaperdollCompositor;
import com.javar.components.Appearance;
import com.javar.components.Collider;
import com.javar.components.CombatState;
import com.javar.components.Equipment;
import com.javar.components.Faction;
import com.javar.components.FloatingText;
import com.javar.components.GroundItem;
import com.javar.components.Identity;
import com.javar.components.MonsterMeta;
import com.javar.components.Projectile;
import com.javar.components.SpellEffect;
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

        drawTiles(g, map, camera, assets, session);
        drawGroundItems(g, world, camera, assets);
        drawEffects(g, world, camera, assets, 0);
        drawEntitiesYSorted(g, world, camera, assets, session);
        drawEffects(g, world, camera, assets, 1);
        drawProjectiles(g, world, camera);
        drawSpellEffects(g, world, camera);
        drawFloatingTexts(g, world, camera);
    }

    private void drawTiles(Graphics2D g, TileMap map, Camera camera, AssetManager assets, SessionState session) {
        int tileSize = GameConfig.TILE_SIZE;
        int startCol = Math.max(0, (int) Math.floor(camera.x / tileSize) - 1);
        int endCol = Math.min(map.width() - 1, (int) Math.ceil((camera.x + GameConfig.SCREEN_WIDTH) / tileSize) + 1);
        int startRow = Math.max(0, (int) Math.floor(camera.y / tileSize) - 1);
        int endRow = Math.min(map.height() - 1, (int) Math.ceil((camera.y + GameConfig.SCREEN_HEIGHT) / tileSize) + 1);

        for (int row = startRow; row <= endRow; row++) {
            for (int col = startCol; col <= endCol; col++) {
                TileDefinition def = map.definitionAt(col, row);
                int sx = camera.screenX(col * (double) tileSize);
                int sy = camera.screenY(row * (double) tileSize);
                if (def.spritePath() != null) {
                    BufferedImage img = assets.getScaledImage(def.spritePath(), GameConfig.SCALE);
                    if (img != null) {
                        int ox = img.getWidth() > tileSize ? img.getWidth() - tileSize : 0;
                        int oy = img.getHeight() > tileSize ? img.getHeight() - tileSize : 0;
                        g.drawImage(img, sx - ox, sy - oy, null);
                    }
                }
                if (session.showColliders && def.solid()) {
                    g.setColor(new Color(255, 200, 40, 55));
                    g.fillRect(sx, sy, tileSize, tileSize);
                    g.setColor(new Color(255, 210, 60, 200));
                    g.drawRect(sx, sy, tileSize - 1, tileSize - 1);
                }
            }
        }
    }

    private void drawGroundItems(Graphics2D g, World world, Camera camera, AssetManager assets) {
        world.forEach(GroundItem.class, Transform.class, (id, ground, tr) -> {
            int sx = camera.screenX(tr.x);
            int sy = camera.screenY(tr.y);
            if (sx < -64 || sx > GameConfig.SCREEN_WIDTH + 64 || sy < -64 || sy > GameConfig.SCREEN_HEIGHT + 64) {
                return;
            }
            Color rarityCol = ground.item.definition().rarity().color;
            g.setColor(new Color(rarityCol.getRed(), rarityCol.getGreen(), rarityCol.getBlue(), 70));
            g.fillOval(sx - 2, sy + 18, 40, 18);

            BufferedImage icon = assets.getRawImage(ground.item.definition().iconPath());
            if (icon != null) {
                g.drawImage(icon, sx, sy, 36, 36, null);
            }
            if (ground.item.quantity() > 1) {
                g.setFont(NAME_FONT);
                UiStyle.drawShadowText(g, "x" + ground.item.quantity(), sx + 22, sy + 34, Color.WHITE);
            }
        });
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
            MonsterMeta mMeta = world.get(id, MonsterMeta.class);
            int bounceY = 0;
            if (mMeta != null && mMeta.bounceAnimation) {
                double phase = (System.nanoTime() / 1_000_000_000.0) * 5.2 + (id & 7);
                bounceY = -(int) Math.round(Math.abs(Math.sin(phase)) * 7.0);
            }
            if (mMeta != null && mMeta.isBoss) {
                g.setColor(new Color(220, 30, 45, 75));
                g.fillOval(camera.screenX(tr.x) - 10, camera.screenY(tr.y) + 42, GameConfig.TILE_SIZE + 20, 26);
            }
            if (frame != null) {
                if (vis.forcedWidth > 0 && vis.forcedHeight > 0) {
                    g.drawImage(frame, sx, sy + bounceY, vis.forcedWidth, vis.forcedHeight, null);
                } else {
                    g.drawImage(frame, sx, sy + bounceY, null);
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
                    int cx = camera.screenX(tr.x) + col.offsetX;
                    int cy = camera.screenY(tr.y) + col.offsetY;
                    g.setColor(new Color(255, 50, 50, 70));
                    g.fillRect(cx, cy, col.width, col.height);
                    g.setColor(new Color(255, 65, 65, 240));
                    g.setStroke(new java.awt.BasicStroke(2.0f));
                    g.drawRect(cx, cy, col.width, col.height);
                    g.setStroke(new java.awt.BasicStroke(1f));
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

    private void drawProjectiles(Graphics2D g, World world, Camera camera) {
        java.awt.geom.AffineTransform savedTransform = g.getTransform();
        world.forEach(Projectile.class, Transform.class, (id, proj, tr) -> {
            int sx = camera.screenX(tr.x);
            int sy = camera.screenY(tr.y);
            double angle = Math.atan2(proj.vy, proj.vx);

            g.translate(sx, sy);
            g.rotate(angle);

            switch (proj.kind) {
                case ARROW, FLAME_ARROW, FROST_ARROW -> {
                    // Glow trail behind arrow
                    Color trailCol = switch (proj.kind) {
                        case FLAME_ARROW -> new Color(255, 130, 35, 175);
                        case FROST_ARROW -> new Color(110, 225, 255, 175);
                        default -> new Color(255, 255, 255, 95);
                    };
                    g.setColor(trailCol);
                    g.setStroke(new java.awt.BasicStroke(3.0f));
                    g.drawLine(-28, 0, -10, 0);

                    // Wooden shaft
                    g.setColor(new Color(176, 128, 72));
                    g.setStroke(new java.awt.BasicStroke(2.5f));
                    g.drawLine(-14, 0, 12, 0);

                    // Fletching feathers
                    g.setColor(new Color(235, 235, 240));
                    g.drawLine(-14, 0, -19, -4);
                    g.drawLine(-14, 0, -19, 4);

                    // Tip (steel, flame, or frost)
                    Color tipCol = switch (proj.kind) {
                        case FLAME_ARROW -> new Color(255, 210, 70);
                        case FROST_ARROW -> new Color(150, 240, 255);
                        default -> new Color(210, 220, 230);
                    };
                    g.setColor(tipCol);
                    int[] tx = {16, 9, 9};
                    int[] ty = {0, -4, 4};
                    g.fillPolygon(tx, ty, 3);
                    g.setStroke(new java.awt.BasicStroke(1f));
                }
                case THROWING_DAGGER -> {
                    g.rotate(proj.spinAngle);
                    g.setColor(new Color(220, 60, 90, 120));
                    g.drawOval(-10, -10, 20, 20);
                    g.setColor(new Color(220, 230, 240));
                    int[] bx = {12, 0, -4, 0};
                    int[] by = {0, -4, 0, 4};
                    g.fillPolygon(bx, by, 4);
                    g.setColor(new Color(145, 95, 50));
                    g.fillRect(-10, -2, 7, 4);
                }
                case FIREBOLT -> {
                    g.setColor(new Color(255, 100, 25, 120));
                    g.fillOval(-26, -9, 32, 18);
                    g.setColor(new Color(255, 155, 40, 220));
                    g.fillOval(-12, -7, 22, 14);
                    g.setColor(new Color(255, 240, 145));
                    g.fillOval(-4, -4, 12, 8);
                }
                case ENERGY_BOLT -> {
                    g.setColor(new Color(70, 170, 255, 130));
                    g.setStroke(new java.awt.BasicStroke(4.5f));
                    g.drawLine(-24, -2, -12, 3);
                    g.drawLine(-12, 3, 0, -3);
                    g.drawLine(0, -3, 14, 0);
                    g.setColor(new Color(220, 248, 255));
                    g.setStroke(new java.awt.BasicStroke(2.0f));
                    g.drawLine(-20, -1, -10, 2);
                    g.drawLine(-10, 2, 2, -2);
                    g.drawLine(2, -2, 14, 0);
                    g.setStroke(new java.awt.BasicStroke(1f));
                }
            }

            g.setTransform(savedTransform);
        });
    }

    private void drawSpellEffects(Graphics2D g, World world, Camera camera) {
        Composite savedComp = g.getComposite();
        world.forEach(SpellEffect.class, Transform.class, (id, fx, tr) -> {
            double t = fx.progress();
            float alpha = (float) Math.max(0.0, Math.min(1.0, 1.0 - t));
            int sx = camera.screenX(tr.x);
            int sy = camera.screenY(tr.y);

            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
            switch (fx.kind) {
                case HEAL_AURA -> {
                    int r = (int) (18 + fx.maxRadius * t * 0.45);
                    g.setColor(fx.primaryColor);
                    g.setStroke(new java.awt.BasicStroke(3.0f));
                    g.drawOval(sx - r, sy - r / 2, r * 2, r);
                    // Rising healing light motes
                    for (int i = 0; i < 6; i++) {
                        double ang = i * (Math.PI * 2.0 / 6.0) + t * 2.4;
                        int mx = sx + (int) (Math.cos(ang) * 24);
                        int my = sy + 12 - (int) (t * 58) - (i % 3) * 8;
                        g.setColor(i % 2 == 0 ? fx.primaryColor : fx.secondaryColor);
                        g.fillRect(mx - 2, my - 6, 4, 12);
                        g.fillRect(mx - 6, my - 2, 12, 4);
                    }
                    g.setStroke(new java.awt.BasicStroke(1f));
                }
                case HASTE_WIND -> {
                    g.setColor(fx.primaryColor);
                    g.setStroke(new java.awt.BasicStroke(2.5f));
                    for (int i = 0; i < 3; i++) {
                        int r = (int) (16 + i * 12 + t * 18);
                        int startDeg = (int) ((t * 520 + i * 120) % 360);
                        g.drawArc(sx - r, sy - r, r * 2, r * 2, startDeg, 95);
                    }
                    g.setStroke(new java.awt.BasicStroke(1f));
                }
                case WHIRLWIND_SLASH -> {
                    int r = (int) (fx.maxRadius * (0.45 + 0.55 * t));
                    int spin = (int) (t * 540);
                    g.setColor(fx.primaryColor);
                    g.setStroke(new java.awt.BasicStroke(7.0f * (1f - (float) t * 0.5f)));
                    g.drawArc(sx - r, sy - r, r * 2, r * 2, spin, 130);
                    g.drawArc(sx - r, sy - r, r * 2, r * 2, spin + 180, 130);
                    g.setColor(fx.secondaryColor);
                    g.setStroke(new java.awt.BasicStroke(3.0f));
                    g.drawArc(sx - r + 10, sy - r + 10, (r - 10) * 2, (r - 10) * 2, spin + 45, 110);
                    g.setStroke(new java.awt.BasicStroke(1f));
                }
                case INFERNO_NOVA -> {
                    int r = (int) (fx.maxRadius * t);
                    g.setColor(fx.primaryColor);
                    g.setStroke(new java.awt.BasicStroke(8.0f * (1f - (float) t * 0.6f)));
                    g.drawOval(sx - r, sy - r, r * 2, r * 2);
                    g.setColor(fx.secondaryColor);
                    g.setStroke(new java.awt.BasicStroke(3.0f));
                    int inner = Math.max(4, r - 12);
                    g.drawOval(sx - inner, sy - inner, inner * 2, inner * 2);
                    // 8 radial flame tongues
                    for (int i = 0; i < 8; i++) {
                        double ang = i * (Math.PI / 4.0) + t * 1.2;
                        int fxX = sx + (int) (Math.cos(ang) * r);
                        int fxY = sy + (int) (Math.sin(ang) * r);
                        g.setColor(fx.primaryColor);
                        g.fillOval(fxX - 10, fxY - 10, 20, 20);
                        g.setColor(fx.secondaryColor);
                        g.fillOval(fxX - 5, fxY - 5, 10, 10);
                    }
                    g.setStroke(new java.awt.BasicStroke(1f));
                }
                case EARTHSHATTER -> {
                    int r = (int) (fx.maxRadius * t);
                    g.setColor(fx.primaryColor);
                    g.setStroke(new java.awt.BasicStroke(6.0f * (1f - (float) t * 0.5f)));
                    g.drawOval(sx - r, sy - (int) (r * 0.72), r * 2, (int) (r * 1.44));
                    // 8 jagged seismic ground fissure lines + flying rock shards
                    g.setStroke(new java.awt.BasicStroke(3.0f));
                    for (int i = 0; i < 8; i++) {
                        double ang = i * (Math.PI / 4.0);
                        int midX = sx + (int) (Math.cos(ang + 0.14) * r * 0.55);
                        int midY = sy + (int) (Math.sin(ang + 0.14) * r * 0.42);
                        int endX = sx + (int) (Math.cos(ang) * r);
                        int endY = sy + (int) (Math.sin(ang) * r * 0.72);
                        g.setColor(fx.primaryColor);
                        g.drawLine(sx, sy, midX, midY);
                        g.drawLine(midX, midY, endX, endY);
                        g.setColor(fx.secondaryColor);
                        g.fillRect(endX - 4, endY - 4 - (int) (Math.sin(t * Math.PI) * 18), 8, 8);
                    }
                    g.setStroke(new java.awt.BasicStroke(1f));
                }
                case SHADOW_CLONE -> {
                    int r = (int) (24 + t * 24);
                    g.setColor(fx.secondaryColor);
                    g.fillOval(sx - 18, sy - 26, 36, 52);
                    g.setColor(fx.primaryColor);
                    g.setStroke(new java.awt.BasicStroke(2.5f));
                    g.drawOval(sx - r, sy - r, r * 2, r * 2);
                    g.setStroke(new java.awt.BasicStroke(1f));
                }
                case SHADOW_CROSS -> {
                    int len = (int) (fx.maxRadius * (0.4 + 0.6 * t));
                    g.setStroke(new java.awt.BasicStroke(7.0f * (1f - (float) t * 0.4f)));
                    g.setColor(fx.primaryColor);
                    g.drawLine(sx - len, sy - len, sx + len, sy + len);
                    g.drawLine(sx + len, sy - len, sx - len, sy + len);
                    g.setStroke(new java.awt.BasicStroke(2.5f));
                    g.setColor(fx.secondaryColor);
                    g.drawLine(sx - len, sy - len, sx + len, sy + len);
                    g.drawLine(sx + len, sy - len, sx - len, sy + len);
                    g.setStroke(new java.awt.BasicStroke(1f));
                }
                case CHAIN_LIGHTNING -> {
                    if (fx.chainX != null && fx.chainX.length >= 2) {
                        for (int i = 0; i < fx.chainX.length - 1; i++) {
                            int x1 = camera.screenX(fx.chainX[i]);
                            int y1 = camera.screenY(fx.chainY[i]);
                            int x2 = camera.screenX(fx.chainX[i + 1]);
                            int y2 = camera.screenY(fx.chainY[i + 1]);
                            int mx1 = (x1 * 2 + x2) / 3 + ((i % 2 == 0) ? 14 : -14);
                            int my1 = (y1 * 2 + y2) / 3 + ((i % 2 == 0) ? -12 : 12);
                            int mx2 = (x1 + x2 * 2) / 3 + ((i % 2 == 0) ? -14 : 14);
                            int my2 = (y1 + y2 * 2) / 3 + ((i % 2 == 0) ? 12 : -12);

                            g.setColor(fx.primaryColor);
                            g.setStroke(new java.awt.BasicStroke(6.0f));
                            g.drawLine(x1, y1, mx1, my1);
                            g.drawLine(mx1, my1, mx2, my2);
                            g.drawLine(mx2, my2, x2, y2);

                            g.setColor(fx.secondaryColor);
                            g.setStroke(new java.awt.BasicStroke(2.2f));
                            g.drawLine(x1, y1, mx1, my1);
                            g.drawLine(mx1, my1, mx2, my2);
                            g.drawLine(mx2, my2, x2, y2);
                        }
                        g.setStroke(new java.awt.BasicStroke(1f));
                    }
                }
                case METEOR_STRIKE -> {
                    if (t < 0.42) {
                        // Falling blazing meteor streak + crimson target rune on ground
                        double fallT = t / 0.42;
                        int runeR = 32;
                        g.setColor(new Color(255, 65, 35, 190));
                        g.setStroke(new java.awt.BasicStroke(2.2f));
                        g.drawOval(sx - runeR, sy - runeR / 2, runeR * 2, runeR);

                        int startX = sx + 120;
                        int startY = sy - 240;
                        int curX = (int) (startX + (sx - startX) * fallT);
                        int curY = (int) (startY + (sy - startY) * fallT);
                        g.setColor(fx.primaryColor);
                        g.setStroke(new java.awt.BasicStroke(10f));
                        g.drawLine(curX + 26, curY - 52, curX, curY);
                        g.setColor(fx.secondaryColor);
                        g.fillOval(curX - 12, curY - 12, 24, 24);
                        g.setStroke(new java.awt.BasicStroke(1f));
                    } else {
                        // Crater explosion shockwave!
                        double expT = (t - 0.42) / 0.58;
                        int r = (int) (fx.maxRadius * expT);
                        g.setColor(fx.primaryColor);
                        g.setStroke(new java.awt.BasicStroke(7.0f * (1f - (float) expT * 0.5f)));
                        g.drawOval(sx - r, sy - r, r * 2, r * 2);
                        g.setColor(fx.secondaryColor);
                        g.fillOval(sx - r / 3, sy - r / 3, (r * 2) / 3, (r * 2) / 3);
                        g.setStroke(new java.awt.BasicStroke(1f));
                    }
                }
                case FIRE_BURST, LIGHTNING_BURST, FROST_BURST, BLEED_BURST, ARROW_SPARK -> {
                    int r = (int) (8 + fx.maxRadius * t);
                    g.setColor(fx.primaryColor);
                    g.setStroke(new java.awt.BasicStroke(3.0f));
                    g.drawOval(sx - r, sy - r, r * 2, r * 2);
                    for (int i = 0; i < 6; i++) {
                        double ang = i * (Math.PI / 3.0) + t * 1.6;
                        int px = sx + (int) (Math.cos(ang) * r);
                        int py = sy + (int) (Math.sin(ang) * r);
                        g.setColor(i % 2 == 0 ? fx.primaryColor : fx.secondaryColor);
                        g.fillOval(px - 4, py - 4, 8, 8);
                    }
                    g.setStroke(new java.awt.BasicStroke(1f));
                }
            }
        });
        g.setComposite(savedComp);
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
