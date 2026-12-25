package com.javar.engine;

import com.javar.appearance.Direction;
import com.javar.appearance.OutfitColors;
import com.javar.appearance.TibiaColorPalette;
import com.javar.components.Appearance;
import com.javar.components.CharacterClass;
import com.javar.components.Equipment;
import com.javar.components.Inventory;
import com.javar.components.Stats;
import com.javar.ecs.UpdatePhase;
import com.javar.ecs.World;
import com.javar.items.EquipmentSlot;
import com.javar.items.ItemInstance;
import com.javar.render.GameCanvas;
import com.javar.render.HudRenderer;
import com.javar.render.ScreenRenderer;
import com.javar.render.WorldRenderer;
import com.javar.systems.AiSystem;
import com.javar.systems.CameraSystem;
import com.javar.systems.CombatSystem;
import com.javar.systems.ConditionSystem;
import com.javar.systems.EffectAndDeathSystem;
import com.javar.systems.EntitySpawners;
import com.javar.systems.GameplayEvents;
import com.javar.systems.InteractionAndTriggerSystem;
import com.javar.systems.MovementCollisionSystem;
import com.javar.systems.PlayerInputSystem;
import com.javar.world.TileMap;
import com.javar.world.WorldFactory;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.locks.LockSupport;

/**
 * Single-threaded fixed-timestep (60 Hz) ECS game engine coordinating simulation,
 * UI state transitions, audio playback, and triple-buffered rendering.
 */
public final class GameEngine implements Runnable {

    private static final EquipmentSlot[] VISIBLE_EQUIP_SLOTS = {
            EquipmentSlot.BODY, EquipmentSlot.RIGHT_HAND, EquipmentSlot.LEFT_HAND,
            EquipmentSlot.FEET, EquipmentSlot.HEAD, EquipmentSlot.LEGS
    };

    private final World world = new World();
    private final AssetManager assets = new AssetManager();
    private final AudioManager audio = new AudioManager();
    private final InputState input = new InputState();
    private final Camera camera = new Camera();
    private final GameClock clock = new GameClock();
    private final SessionState session = new SessionState();
    private final TileMap tileMap = TileMap.load("maps/worldV3.txt");

    private final GameCanvas canvas = new GameCanvas(input);
    private final WorldRenderer worldRenderer = new WorldRenderer();
    private final HudRenderer hudRenderer = new HudRenderer();
    private final ScreenRenderer screenRenderer = new ScreenRenderer();

    // Character creator draft state
    private final Appearance draftAppearance = new Appearance(0, 1, 1, 1, OutfitColors.DEFAULT);
    private Direction previewDir = Direction.DOWN;
    private boolean previewWalking = true;
    private double previewAnimTimer = 0.0;
    private int previewAnimRow = 0;

    private volatile boolean running = false;
    private Thread loopThread;
    private int currentFps = 60;

    public GameEngine() {
        world.putResource(AssetManager.class, assets);
        world.putResource(AudioManager.class, audio);
        world.putResource(InputState.class, input);
        world.putResource(Camera.class, camera);
        world.putResource(GameClock.class, clock);
        world.putResource(SessionState.class, session);
        world.putResource(TileMap.class, tileMap);

        world.events().subscribe(GameplayEvents.SoundEvent.class, e -> audio.playSfx(e.soundId()));

        world.registerSystem(UpdatePhase.INPUT, new PlayerInputSystem());
        world.registerSystem(UpdatePhase.AI, new AiSystem());
        world.registerSystem(UpdatePhase.MOVEMENT, new MovementCollisionSystem());
        world.registerSystem(UpdatePhase.INTERACTION, new InteractionAndTriggerSystem());
        world.registerSystem(UpdatePhase.COMBAT, new CombatSystem());
        world.registerSystem(UpdatePhase.CONDITIONS, new ConditionSystem());
        world.registerSystem(UpdatePhase.EFFECTS, new EffectAndDeathSystem());
        world.registerSystem(UpdatePhase.CAMERA, new CameraSystem());
    }

    public GameCanvas canvas() {
        return canvas;
    }

    public void start() {
        if (running) {
            return;
        }
        running = true;
        loopThread = new Thread(this, "JavaR-GameLoop");
        loopThread.start();
    }

    public void stop() {
        running = false;
        audio.stopMusic();
    }

    @Override
    public void run() {
        long lastTime = System.nanoTime();
        double accumulator = 0.0;
        long fpsTimer = System.nanoTime();
        int frames = 0;

        while (running) {
            long now = System.nanoTime();
            double frameDt = Math.min(GameConfig.MAX_FRAME_DT, (now - lastTime) / 1_000_000_000.0);
            lastTime = now;
            accumulator += frameDt;

            while (accumulator >= GameConfig.FIXED_DT) {
                stepSimulation(GameConfig.FIXED_DT);
                accumulator -= GameConfig.FIXED_DT;
            }

            if (canvas.isDisplayable()) {
                canvas.renderFrame(this::render);
                frames++;
            }

            if (now - fpsTimer >= 1_000_000_000L) {
                currentFps = frames;
                frames = 0;
                fpsTimer = now;
            }

            // Cooperative yield to avoid 100% CPU busy-wait
            long elapsedNanos = System.nanoTime() - now;
            long targetNanos = 1_000_000_000L / 120L;
            if (elapsedNanos < targetNanos) {
                LockSupport.parkNanos(targetNanos - elapsedNanos);
            }
        }
    }

    private void stepSimulation(double dt) {
        // Global toggles
        if (input.consumePressed(KeyEvent.VK_M)) {
            audio.toggleMute();
        }
        if (input.consumePressed(KeyEvent.VK_F3) || input.consumePressed(KeyEvent.VK_T)) {
            session.showDebugOverlay = !session.showDebugOverlay;
        }

        switch (session.state) {
            case TITLE -> handleTitleInput();
            case CHARACTER_CREATION -> handleCharacterCreatorInput(dt);
            case CLASS_SELECTION -> handleClassSelectionInput();
            case PLAYING -> {
                if (input.consumePressed(KeyEvent.VK_P) || input.consumePressed(KeyEvent.VK_ESCAPE)) {
                    session.state = GameState.PAUSED;
                    input.clearJustPressed();
                    return;
                }
                if (input.consumePressed(KeyEvent.VK_I)) {
                    session.state = GameState.INVENTORY;
                    input.clearJustPressed();
                    return;
                }
                if (session.showDebugOverlay && input.consumePressed(KeyEvent.VK_C)) {
                    session.showColliders = !session.showColliders;
                }
                clock.advance(dt);
                world.update(dt);
            }
            case PAUSED -> {
                if (input.consumePressed(KeyEvent.VK_P) || input.consumePressed(KeyEvent.VK_ESCAPE)) {
                    session.state = GameState.PLAYING;
                } else if (input.consumePressed(KeyEvent.VK_BACK_SPACE)) {
                    audio.stopMusic();
                    session.state = GameState.TITLE;
                }
            }
            case DIALOGUE -> {
                if (input.consumePressed(KeyEvent.VK_ENTER) || input.consumePressed(KeyEvent.VK_E) || input.consumePressed(KeyEvent.VK_ESCAPE)) {
                    session.state = GameState.PLAYING;
                }
            }
            case INVENTORY -> handleInventoryInput();
            case GAME_OVER -> {
                if (input.consumePressed(KeyEvent.VK_ENTER)) {
                    startNewGame(CharacterClass.values()[session.classCursor]);
                } else if (input.consumePressed(KeyEvent.VK_ESCAPE)) {
                    audio.stopMusic();
                    session.state = GameState.TITLE;
                }
            }
        }

        input.clearJustPressed();
    }

    private void render(Graphics2D g) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);

        switch (session.state) {
            case TITLE -> screenRenderer.drawTitleScreen(g, assets, session);
            case CHARACTER_CREATION -> screenRenderer.drawCharacterCreator(g, assets, session, draftAppearance, previewDir, previewAnimRow);
            case CLASS_SELECTION -> screenRenderer.drawClassSelection(g, assets, session);
            case PLAYING -> {
                worldRenderer.render(g, world, assets);
                hudRenderer.render(g, world, assets, audio, currentFps);
            }
            case DIALOGUE -> {
                worldRenderer.render(g, world, assets);
                hudRenderer.render(g, world, assets, audio, currentFps);
                screenRenderer.drawDialogue(g, assets, session);
            }
            case INVENTORY -> {
                worldRenderer.render(g, world, assets);
                screenRenderer.drawInventoryScreen(g, world, assets, session);
            }
            case PAUSED -> {
                worldRenderer.render(g, world, assets);
                hudRenderer.render(g, world, assets, audio, currentFps);
                screenRenderer.drawPauseOverlay(g, assets);
            }
            case GAME_OVER -> {
                worldRenderer.render(g, world, assets);
                screenRenderer.drawGameOverOverlay(g, assets);
            }
        }
    }

    private void handleTitleInput() {
        if (input.consumePressed(KeyEvent.VK_W) || input.consumePressed(KeyEvent.VK_UP)) {
            session.titleCursor = Math.floorMod(session.titleCursor - 1, 3);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_S) || input.consumePressed(KeyEvent.VK_DOWN)) {
            session.titleCursor = Math.floorMod(session.titleCursor + 1, 3);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_ENTER)) {
            audio.playSfx(SoundId.SFX_CURSOR);
            switch (session.titleCursor) {
                case 0 -> session.state = GameState.CHARACTER_CREATION;
                case 1 -> startNewGame(CharacterClass.WARRIOR);
                case 2 -> {
                    stop();
                    System.exit(0);
                }
            }
        }
    }

    private void handleCharacterCreatorInput(double dt) {
        if (previewWalking) {
            previewAnimTimer += dt;
            if (previewAnimTimer >= 0.18) {
                previewAnimTimer -= 0.18;
                previewAnimRow = (previewAnimRow == 1) ? 2 : 1;
            }
        } else {
            previewAnimRow = 0;
        }

        if (input.consumePressed(KeyEvent.VK_Q)) {
            previewDir = previewDir.rotateCounterClockwise();
            audio.playSfx(SoundId.SFX_CURSOR);
        }
        if (input.consumePressed(KeyEvent.VK_E)) {
            previewDir = previewDir.rotateClockwise();
            audio.playSfx(SoundId.SFX_CURSOR);
        }
        if (input.consumePressed(KeyEvent.VK_SPACE)) {
            previewWalking = !previewWalking;
        }
        if (input.consumePressed(KeyEvent.VK_R)) {
            randomizeAppearance();
            audio.playSfx(SoundId.SFX_POWERUP);
        }

        if (input.consumePressed(KeyEvent.VK_W) || input.consumePressed(KeyEvent.VK_UP)) {
            session.creatorRow = Math.floorMod(session.creatorRow - 1, 11);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_S) || input.consumePressed(KeyEvent.VK_DOWN)) {
            session.creatorRow = Math.floorMod(session.creatorRow + 1, 11);
            audio.playSfx(SoundId.SFX_CURSOR);
        }

        int step = input.isHeld(KeyEvent.VK_SHIFT) ? TibiaColorPalette.COLS : 1;
        if (input.consumePressed(KeyEvent.VK_A) || input.consumePressed(KeyEvent.VK_LEFT)) {
            adjustCreatorRow(-step);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_D) || input.consumePressed(KeyEvent.VK_RIGHT)) {
            adjustCreatorRow(step);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_X)) {
            resetCreatorColorRow();
            audio.playSfx(SoundId.SFX_CURSOR);
        }

        if (input.consumePressed(KeyEvent.VK_ENTER)) {
            audio.playSfx(SoundId.SFX_CURSOR);
            if (session.creatorRow == 10) {
                session.state = GameState.TITLE;
            } else {
                session.state = GameState.CLASS_SELECTION;
            }
        } else if (input.consumePressed(KeyEvent.VK_ESCAPE)) {
            session.state = GameState.TITLE;
        }
    }

    private void adjustCreatorRow(int delta) {
        OutfitColors c = draftAppearance.colors;
        switch (session.creatorRow) {
            case 0 -> draftAppearance.bodyIndex = Math.floorMod(draftAppearance.bodyIndex + Integer.signum(delta), Math.max(1, assets.bodyParts().size()));
            case 1 -> draftAppearance.hairIndex = Math.floorMod(draftAppearance.hairIndex + Integer.signum(delta), Math.max(1, assets.hairParts().size()));
            case 2 -> draftAppearance.clothIndex = Math.floorMod(draftAppearance.clothIndex + Integer.signum(delta), Math.max(1, assets.clothParts().size()));
            case 3 -> draftAppearance.legsIndex = Math.floorMod(draftAppearance.legsIndex + Integer.signum(delta), Math.max(1, assets.legsParts().size()));
            case 4 -> draftAppearance.colors = c.withSkin(stepColor(c.skinIndex(), delta));
            case 5 -> draftAppearance.colors = c.withHead(stepColor(c.headIndex(), delta));
            case 6 -> draftAppearance.colors = c.withPrimary(stepColor(c.primaryIndex(), delta));
            case 7 -> draftAppearance.colors = c.withSecondary(stepColor(c.secondaryIndex(), delta));
            case 8 -> draftAppearance.colors = c.withDetail(stepColor(c.detailIndex(), delta));
            default -> {
            }
        }
    }

    private void resetCreatorColorRow() {
        OutfitColors c = draftAppearance.colors;
        switch (session.creatorRow) {
            case 4 -> draftAppearance.colors = c.withSkin(TibiaColorPalette.ORIGINAL);
            case 5 -> draftAppearance.colors = c.withHead(TibiaColorPalette.ORIGINAL);
            case 6 -> draftAppearance.colors = c.withPrimary(TibiaColorPalette.ORIGINAL);
            case 7 -> draftAppearance.colors = c.withSecondary(TibiaColorPalette.ORIGINAL);
            case 8 -> draftAppearance.colors = c.withDetail(TibiaColorPalette.ORIGINAL);
            default -> {
            }
        }
    }

    private void randomizeAppearance() {
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        draftAppearance.bodyIndex = rng.nextInt(Math.max(1, assets.bodyParts().size()));
        draftAppearance.hairIndex = rng.nextInt(Math.max(1, assets.hairParts().size()));
        draftAppearance.clothIndex = rng.nextInt(Math.max(1, assets.clothParts().size()));
        draftAppearance.legsIndex = rng.nextInt(Math.max(1, assets.legsParts().size()));
        draftAppearance.colors = new OutfitColors(
                TibiaColorPalette.ORIGINAL,
                rng.nextInt(TibiaColorPalette.SIZE),
                rng.nextInt(TibiaColorPalette.SIZE),
                rng.nextInt(TibiaColorPalette.SIZE),
                rng.nextInt(TibiaColorPalette.SIZE)
        );
    }

    private static int stepColor(int current, int delta) {
        if (current == TibiaColorPalette.ORIGINAL) {
            return delta > 0 ? 0 : TibiaColorPalette.SIZE - 1;
        }
        return TibiaColorPalette.wrapPaletteIndex(current + delta);
    }

    private void handleClassSelectionInput() {
        CharacterClass[] classes = CharacterClass.values();
        if (input.consumePressed(KeyEvent.VK_A) || input.consumePressed(KeyEvent.VK_LEFT)) {
            session.classCursor = Math.floorMod(session.classCursor - 1, classes.length);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_D) || input.consumePressed(KeyEvent.VK_RIGHT)) {
            session.classCursor = Math.floorMod(session.classCursor + 1, classes.length);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_ENTER)) {
            audio.playSfx(SoundId.SFX_FANFARE);
            startNewGame(classes[session.classCursor]);
        } else if (input.consumePressed(KeyEvent.VK_ESCAPE)) {
            session.state = GameState.CHARACTER_CREATION;
        }
    }

    private void handleInventoryInput() {
        if (input.consumePressed(KeyEvent.VK_I) || input.consumePressed(KeyEvent.VK_ESCAPE)) {
            session.state = GameState.PLAYING;
            return;
        }

        int playerId = session.playerEntityId;
        if (!world.isAlive(playerId)) {
            return;
        }
        Inventory inv = world.require(playerId, Inventory.class);
        Equipment equip = world.require(playerId, Equipment.class);
        Stats stats = world.require(playerId, Stats.class);

        if (input.consumePressed(KeyEvent.VK_A) || input.consumePressed(KeyEvent.VK_LEFT)
                || input.consumePressed(KeyEvent.VK_D) || input.consumePressed(KeyEvent.VK_RIGHT)) {
            session.inventoryInEquipmentPane = !session.inventoryInEquipmentPane;
            audio.playSfx(SoundId.SFX_CURSOR);
        }

        if (session.inventoryInEquipmentPane) {
            if (input.consumePressed(KeyEvent.VK_W) || input.consumePressed(KeyEvent.VK_UP)) {
                session.equipmentSlotCursor = Math.floorMod(session.equipmentSlotCursor - 1, VISIBLE_EQUIP_SLOTS.length);
                audio.playSfx(SoundId.SFX_CURSOR);
            } else if (input.consumePressed(KeyEvent.VK_S) || input.consumePressed(KeyEvent.VK_DOWN)) {
                session.equipmentSlotCursor = Math.floorMod(session.equipmentSlotCursor + 1, VISIBLE_EQUIP_SLOTS.length);
                audio.playSfx(SoundId.SFX_CURSOR);
            } else if (input.consumePressed(KeyEvent.VK_ENTER)) {
                EquipmentSlot slot = VISIBLE_EQUIP_SLOTS[session.equipmentSlotCursor];
                ItemInstance removed = equip.unequip(slot);
                if (removed != null) {
                    inv.addItem(removed);
                    EntitySpawners.syncEquipment(world, playerId);
                    audio.playSfx(SoundId.SFX_CURSOR);
                }
            } else if (input.consumePressed(KeyEvent.VK_C)) {
                EquipmentSlot slot = VISIBLE_EQUIP_SLOTS[session.equipmentSlotCursor];
                ItemInstance worn = equip.get(slot);
                if (worn != null) {
                    worn.setDyeColorIndex(stepColor(worn.dyeColorIndex(), 7));
                    EntitySpawners.syncEquipment(world, playerId);
                    audio.playSfx(SoundId.SFX_POWERUP);
                }
            }
        } else {
            int max = Math.max(1, inv.items.size());
            session.inventoryCursor = Math.min(session.inventoryCursor, max - 1);
            if (input.consumePressed(KeyEvent.VK_W) || input.consumePressed(KeyEvent.VK_UP)) {
                session.inventoryCursor = Math.floorMod(session.inventoryCursor - 1, max);
                audio.playSfx(SoundId.SFX_CURSOR);
            } else if (input.consumePressed(KeyEvent.VK_S) || input.consumePressed(KeyEvent.VK_DOWN)) {
                session.inventoryCursor = Math.floorMod(session.inventoryCursor + 1, max);
                audio.playSfx(SoundId.SFX_CURSOR);
            } else if (input.consumePressed(KeyEvent.VK_ENTER) && !inv.items.isEmpty()) {
                ItemInstance chosen = inv.items.get(session.inventoryCursor);
                if (chosen.definition().isEquippable()) {
                    inv.removeAt(session.inventoryCursor);
                    ItemInstance previous = equip.equip(chosen);
                    if (previous != null) {
                        inv.addItem(previous);
                    }
                    EntitySpawners.syncEquipment(world, playerId);
                    audio.playSfx(SoundId.SFX_UNLOCK);
                } else if (chosen.definition().isConsumable()) {
                    stats.heal(chosen.definition().healAmount());
                    stats.restoreMana(chosen.definition().manaRestore());
                    inv.consumeOne(chosen);
                    audio.playSfx(SoundId.SFX_POWERUP);
                }
            }
        }
    }

    private void startNewGame(CharacterClass chosenClass) {
        clock.reset();
        WorldFactory.populateWorld(
                world,
                "Tofame",
                chosenClass,
                draftAppearance.bodyIndex,
                draftAppearance.hairIndex,
                draftAppearance.clothIndex,
                draftAppearance.legsIndex,
                draftAppearance.colors
        );
        session.state = GameState.PLAYING;
        audio.playMusic(SoundId.MUSIC_ADVENTURE);
    }
}
