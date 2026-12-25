package com.javar.engine;

import com.javar.appearance.Direction;
import com.javar.appearance.OutfitColors;
import com.javar.appearance.OutfitColorPalette;
import com.javar.components.Appearance;
import com.javar.components.CharacterClass;
import com.javar.components.Dialogue;
import com.javar.components.Equipment;
import com.javar.components.Faction;
import com.javar.components.GroundItem;
import com.javar.components.Identity;
import com.javar.components.Inventory;
import com.javar.components.Stats;
import com.javar.components.Transform;
import com.javar.components.WorldObjectTag;
import com.javar.ecs.EntityId;
import com.javar.ecs.UpdatePhase;
import com.javar.ecs.World;
import com.javar.items.EquipmentSlot;
import com.javar.items.ItemDefinition;
import com.javar.items.ItemInstance;
import com.javar.items.ItemRegistry;
import com.javar.render.GameCanvas;
import com.javar.render.HudRenderer;
import com.javar.render.ScreenRenderer;
import com.javar.render.UiLayout;
import com.javar.render.WorldRenderer;
import com.javar.spells.ActionBar;
import com.javar.spells.ActionBarSlot;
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
import com.javar.systems.ProjectileSystem;
import com.javar.systems.SpawnSystem;
import com.javar.ui.MiniWindow;
import com.javar.ui.UiContext;
import com.javar.ui.UiWindowManager;
import com.javar.ui.windows.BattleListWindow;
import com.javar.ui.windows.ContainerWindow;
import com.javar.ui.windows.EquipmentWindow;
import com.javar.ui.windows.SkillsWindow;
import com.javar.world.TileMap;
import com.javar.world.WorldFactory;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.locks.LockSupport;

/**
 * Single-threaded fixed-timestep (60 Hz) ECS game engine coordinating simulation,
 * keyboard + mouse UI interactions, audio playback, and triple-buffered rendering.
 */
public final class GameEngine implements Runnable {

    private static final EquipmentSlot[] VISIBLE_EQUIP_SLOTS = UiLayout.DOLL_SLOT_ORDER;

    private final World world = new World();
    private final AssetManager assets = new AssetManager();
    private final AudioManager audio = new AudioManager();
    private final InputState input = new InputState();
    private final Camera camera = new Camera();
    private final GameClock clock = new GameClock();
    private final SessionState session = new SessionState();
    private final GameSettings settings = GameSettings.loadDefault();
    private final TileMap tileMap = TileMap.load("maps/worldV3.txt");
    private WindowManager windowManager;

    private final GameCanvas canvas = new GameCanvas(input);
    private final WorldRenderer worldRenderer = new WorldRenderer();
    private final HudRenderer hudRenderer = new HudRenderer();
    private final ScreenRenderer screenRenderer = new ScreenRenderer();
    private final UiWindowManager uiWindows = new UiWindowManager();
    private final UiContext uiContext = new UiContext(world, assets, audio, session, camera, input, settings, uiWindows);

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
        world.putResource(GameSettings.class, settings);
        world.putResource(TileMap.class, tileMap);
        applyAudioSettings();

        world.events().subscribe(GameplayEvents.SoundEvent.class, e -> audio.playSfx(e.soundId()));

        world.registerSystem(UpdatePhase.INPUT, new PlayerInputSystem());
        world.registerSystem(UpdatePhase.AI, new AiSystem());
        world.registerSystem(UpdatePhase.MOVEMENT, new MovementCollisionSystem());
        world.registerSystem(UpdatePhase.INTERACTION, new InteractionAndTriggerSystem());
        world.registerSystem(UpdatePhase.COMBAT, new CombatSystem());
        world.registerSystem(UpdatePhase.COMBAT, new ProjectileSystem());
        world.registerSystem(UpdatePhase.CONDITIONS, new ConditionSystem());
        world.registerSystem(UpdatePhase.EFFECTS, new EffectAndDeathSystem());
        world.registerSystem(UpdatePhase.LIFECYCLE, new SpawnSystem());
        world.registerSystem(UpdatePhase.CAMERA, new CameraSystem());
    }

    public GameCanvas canvas() {
        return canvas;
    }

    public GameSettings settings() {
        return settings;
    }

    public void attachWindowManager(WindowManager windowManager) {
        this.windowManager = windowManager;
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
                canvas.renderFrame(this::render, settings.frameLimit.vsync);
                frames++;
            }

            if (now - fpsTimer >= 1_000_000_000L) {
                currentFps = frames;
                frames = 0;
                fpsTimer = now;
            }

            int fpsCap = settings.frameLimit.fpsCap;
            if (fpsCap > 0) {
                long elapsedNanos = System.nanoTime() - now;
                long targetNanos = 1_000_000_000L / fpsCap;
                if (elapsedNanos < targetNanos) {
                    LockSupport.parkNanos(targetNanos - elapsedNanos);
                }
            } else {
                Thread.yield();
            }
        }
    }

    private void stepSimulation(double dt) {
        // When capturing a custom ActionBar keybind, let the rebind handler see every key first!
        if (session.state == GameState.PLAYING && session.actionBar.isRebinding()) {
            handleActionBarRebindKey();
            input.clearJustPressed();
            return;
        }

        if (input.consumePressed(KeyEvent.VK_F11)) {
            toggleQuickFullscreen();
        }
        if (input.consumePressed(KeyEvent.VK_M)) {
            settings.muted = !settings.muted;
            applyAudioSettings();
            settings.saveDefault();
        }
        if (input.consumePressed(KeyEvent.VK_F9) || input.consumePressed(KeyEvent.VK_BACK_QUOTE)) {
            session.showDebugOverlay = !session.showDebugOverlay;
        }
        if (input.consumePressed(KeyEvent.VK_F10)) {
            session.showColliders = !session.showColliders;
        }

        switch (session.state) {
            case TITLE -> handleTitleInput();
            case CHARACTER_CREATION -> handleCharacterCreatorInput(dt);
            case CLASS_SELECTION -> handleClassSelectionInput();
            case PLAYING -> {
                if (input.consumePressed(KeyEvent.VK_ESCAPE)) {
                    if (EntityId.isValid(session.lockedTargetId)) {
                        session.lockedTargetId = EntityId.INVALID;
                    } else {
                        session.state = GameState.PAUSED;
                    }
                    input.clearJustPressed();
                    return;
                }
                if (input.consumePressed(KeyEvent.VK_P)) {
                    session.state = GameState.PAUSED;
                    input.clearJustPressed();
                    return;
                }
                if (input.consumePressed(KeyEvent.VK_I)) {
                    toggleEquippedBackpackWindow();
                    input.clearJustPressed();
                    return;
                }
                if (input.consumePressed(KeyEvent.VK_K)) {
                    toggleSkillsWindow();
                    input.clearJustPressed();
                    return;
                }
                if (input.consumePressed(KeyEvent.VK_O)) {
                    openOptions(GameState.PLAYING);
                    input.clearJustPressed();
                    return;
                }
                if (input.consumePressed(KeyEvent.VK_TAB)) {
                    cycleLockedTarget();
                }
                if (session.showDebugOverlay && input.consumePressed(KeyEvent.VK_C)) {
                    session.showColliders = !session.showColliders;
                }
                handleActionBarHotkeys();
                handlePlayingMouseClicks();
                if (session.state == GameState.PLAYING) {
                    clock.advance(dt);
                    world.update(dt);
                }
            }
            case PAUSED -> handlePauseInput();
            case DIALOGUE -> {
                if (input.consumePressed(KeyEvent.VK_ENTER)
                        || input.consumePressed(KeyEvent.VK_ESCAPE)
                        || input.consumeLeftClick() != null) {
                    session.state = GameState.PLAYING;
                }
            }
            case INVENTORY -> handleInventoryInput();
            case OPTIONS -> handleOptionsInput();
            case GAME_OVER -> handleGameOverInput();
        }

        input.clearJustPressed();
    }

    private void render(Graphics2D g) {
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, GameConfig.SCREEN_WIDTH, GameConfig.SCREEN_HEIGHT);

        switch (session.state) {
            case TITLE -> screenRenderer.drawTitleScreen(g, assets, session, input);
            case CHARACTER_CREATION -> screenRenderer.drawCharacterCreator(
                    g, assets, session, input, draftAppearance, previewDir, previewAnimRow, previewWalking);
            case CLASS_SELECTION -> screenRenderer.drawClassSelection(g, assets, session, input);
            case PLAYING -> {
                worldRenderer.render(g, world, assets);
                hudRenderer.render(g, uiContext, currentFps);
            }
            case DIALOGUE -> {
                worldRenderer.render(g, world, assets);
                hudRenderer.render(g, uiContext, currentFps);
                screenRenderer.drawDialogue(g, assets, session);
            }
            case INVENTORY -> {
                worldRenderer.render(g, world, assets);
                screenRenderer.drawInventoryScreen(g, world, assets, session, input);
            }
            case OPTIONS -> {
                if (session.optionsReturnState == GameState.TITLE) {
                    screenRenderer.drawTitleScreen(g, assets, session, input);
                } else {
                    worldRenderer.render(g, world, assets);
                }
                screenRenderer.drawOptionsScreen(g, assets, session, input, settings);
            }
            case PAUSED -> {
                worldRenderer.render(g, world, assets);
                hudRenderer.render(g, uiContext, currentFps);
                screenRenderer.drawPauseOverlay(g, assets, input);
            }
            case GAME_OVER -> {
                worldRenderer.render(g, world, assets);
                screenRenderer.drawGameOverOverlay(g, assets, input);
            }
        }
    }

    private void handleActionBarRebindKey() {
        int pressedKey = input.consumeAnyPressedKey();
        if (pressedKey < 0) {
            if (input.consumeLeftClick() != null || input.consumeRightClick() != null) {
                session.actionBar.cancelRebinding();
            }
            return;
        }
        if (pressedKey == KeyEvent.VK_ESCAPE) {
            session.actionBar.cancelRebinding();
            audio.playSfx(SoundId.SFX_CURSOR);
            return;
        }
        // Avoid binding pure modifier keys alone
        if (pressedKey == KeyEvent.VK_SHIFT || pressedKey == KeyEvent.VK_CONTROL || pressedKey == KeyEvent.VK_ALT) {
            return;
        }
        session.actionBar.bindKey(session.actionBar.rebindingSlotIndex(), pressedKey);
        audio.playSfx(SoundId.SFX_UNLOCK);
    }

    private void handleActionBarHotkeys() {
        ActionBar bar = session.actionBar;
        for (int i = 0; i < bar.slotCount(); i++) {
            int key = bar.slot(i).keyCode;
            if (key >= 0 && input.consumePressed(key)) {
                triggerActionBarSlot(i);
            }
        }
    }

    private void triggerActionBarSlot(int slotIndex) {
        int playerId = session.playerEntityId;
        if (!world.isAlive(playerId)) {
            return;
        }
        ActionBarSlot slot = session.actionBar.slot(slotIndex);
        if (slot.kind == ActionBarSlot.Kind.SPELL) {
            world.events().emit(new GameplayEvents.CastSpellEvent(playerId, slot.actionId));
        } else {
            useQuickConsumable(playerId, slot.actionId);
        }
    }

    private void cycleLockedTarget() {
        if (session.battleListEntries.isEmpty()) {
            session.lockedTargetId = EntityId.INVALID;
            return;
        }
        int idx = session.battleListEntries.indexOf(session.lockedTargetId);
        int nextIdx = (idx + 1) % session.battleListEntries.size();
        session.lockedTargetId = session.battleListEntries.get(nextIdx);
        audio.playSfx(SoundId.SFX_CURSOR);
    }

    private void toggleEquippedBackpackWindow() {
        int playerId = session.playerEntityId;
        Equipment equip = world.isAlive(playerId) ? world.get(playerId, Equipment.class) : null;
        ItemInstance pack = equip != null ? equip.get(EquipmentSlot.BACK) : null;
        if (pack != null && pack.isContainer()) {
            String winId = ContainerWindow.windowIdFor(pack);
            MiniWindow existing = uiWindows.findById(winId);
            if (existing != null && existing.isVisible()) {
                uiWindows.removeWindow(winId);
                audio.playSfx(SoundId.SFX_CURSOR);
            } else {
                EquipmentWindow.openContainerWindow(pack, uiContext);
            }
        }
    }

    private void toggleSkillsWindow() {
        MiniWindow skills = uiWindows.findById("skills");
        if (skills != null) {
            skills.setVisible(!skills.isVisible());
            if (skills.isVisible()) {
                uiWindows.bringToFront(skills);
            }
            uiWindows.layoutDockedWindows();
            audio.playSfx(SoundId.SFX_CURSOR);
        }
    }

    private void handlePlayingMouseClicks() {
        int playerId = session.playerEntityId;
        if (!world.isAlive(playerId)) {
            return;
        }

        // Update active window drag OR item drag
        if (uiWindows.isDraggingAnyWindow()) {
            uiWindows.updateDragging(input.mouseX(), input.mouseY());
        } else if (session.drag.hasPayload()) {
            session.drag.updateMouse(input.mouseX(), input.mouseY());
        }

        // --- Right-click interactions ---
        Point rightClick = input.consumeRightClick();
        if (rightClick != null) {
            session.drag.clear();
            for (int i = 0; i < UiLayout.SPELL_BAR_SLOTS.length; i++) {
                if (UiLayout.SPELL_BAR_SLOTS[i].contains(rightClick)) {
                    session.actionBar.startRebinding(i);
                    audio.playSfx(SoundId.SFX_CURSOR);
                    return;
                }
            }
            if (uiWindows.handleRightPress(rightClick.x, rightClick.y, uiContext)) {
                return;
            }
            int clickedMonster = findMonsterAtScreenPoint(rightClick.x, rightClick.y);
            if (EntityId.isValid(clickedMonster)) {
                session.lockedTargetId = (session.lockedTargetId == clickedMonster) ? EntityId.INVALID : clickedMonster;
                audio.playSfx(SoundId.SFX_CURSOR);
                return;
            }
        }

        // --- Left-mouse PRESS ---
        Point press = input.consumeLeftClick();
        if (press != null) {
            if (EntityId.isValid(session.lockedTargetId) && UiLayout.TARGET_CLEAR_BTN.contains(press)) {
                session.lockedTargetId = EntityId.INVALID;
                audio.playSfx(SoundId.SFX_CURSOR);
                return;
            }
            if (UiLayout.HUD_BTN_STATS.contains(press)) {
                toggleSkillsWindow();
                return;
            }
            if (UiLayout.HUD_BTN_MUTE.contains(press)) {
                settings.muted = !settings.muted;
                applyAudioSettings();
                settings.saveDefault();
                return;
            }
            if (UiLayout.HUD_BTN_OPTIONS.contains(press)) {
                openOptions(GameState.PLAYING);
                return;
            }

            // Action bar press -> begins drag or click
            for (int i = 0; i < UiLayout.SPELL_BAR_SLOTS.length; i++) {
                if (UiLayout.SPELL_BAR_SLOTS[i].contains(press)) {
                    session.drag.beginActionBar(i, press.x, press.y);
                    return;
                }
            }

            // Modular draggable/dockable MiniWindows handle clicks top-to-bottom
            if (uiWindows.handleLeftPress(press.x, press.y, uiContext)) {
                return;
            }

            // World click: Ground Item drag/pickup, Monster target lock, OR NPC/Chest/Door/Portal interact!
            if (press.x < UiWindowManager.SIDEBAR_X) {
                int groundId = findGroundItemAtScreenPoint(press.x, press.y, playerId);
                if (EntityId.isValid(groundId)) {
                    GroundItem gi = world.get(groundId, GroundItem.class);
                    if (gi != null) {
                        session.drag.beginGround(groundId, gi.item, press.x, press.y);
                        return;
                    }
                }
                int clickedMonster = findMonsterAtScreenPoint(press.x, press.y);
                if (EntityId.isValid(clickedMonster)) {
                    session.lockedTargetId = (session.lockedTargetId == clickedMonster) ? EntityId.INVALID : clickedMonster;
                    audio.playSfx(SoundId.SFX_CURSOR);
                    return;
                }
                if (tryMouseInteractWorldEntity(press.x, press.y, playerId)) {
                    return;
                }
            }
        }

        // --- Left-mouse RELEASE ---
        InputState.DragRelease release = input.consumeLeftRelease();
        if (release != null) {
            if (uiWindows.endWindowDrag()) {
                return;
            }
            if (session.drag.hasPayload()) {
                completeDragOrClick(playerId, release);
                session.drag.clear();
            }
        }
    }

    private void completeDragOrClick(int playerId, InputState.DragRelease rel) {
        DragState drag = session.drag;

        // 1. Short click (not dragged)
        if (!drag.dragging) {
            switch (drag.source) {
                case ACTION_BAR -> {
                    if (input.isShiftHeld()) {
                        session.actionBar.cycleSlotAction(drag.slotIndex);
                        audio.playSfx(SoundId.SFX_CURSOR);
                    } else {
                        triggerActionBarSlot(drag.slotIndex);
                    }
                }
                case EQUIP_SLOT -> {
                    if (drag.equipSlot == EquipmentSlot.BACK && drag.item != null && drag.item.isContainer()) {
                        EquipmentWindow.openContainerWindow(drag.item, uiContext);
                    }
                }
                case BAG_SLOT -> {
                    if (drag.item != null) {
                        if (drag.item.isContainer()) {
                            EquipmentWindow.openContainerWindow(drag.item, uiContext);
                        } else if (input.isLastLeftDoubleClick() && drag.sourceContainer != null) {
                            useOrEquipContainerItem(playerId, drag.sourceContainer, drag.slotIndex);
                        }
                    }
                }
                case GROUND_ITEM -> {
                    if (world.isAlive(drag.groundEntityId) && drag.item != null) {
                        if (EntitySpawners.givePlayerItem(world, playerId, drag.item)) {
                            world.destroyEntity(drag.groundEntityId);
                            audio.playSfx(SoundId.SFX_COIN);
                        }
                    }
                }
                default -> {
                }
            }
            return;
        }

        // 2. Real Drag-and-Drop!
        Point drop = new Point(rel.endX(), rel.endY());

        if (drag.source == DragState.Source.ACTION_BAR) {
            for (int i = 0; i < UiLayout.SPELL_BAR_SLOTS.length; i++) {
                if (UiLayout.SPELL_BAR_SLOTS[i].contains(drop)) {
                    session.actionBar.swapSlotActions(drag.slotIndex, i);
                    audio.playSfx(SoundId.SFX_CURSOR);
                    return;
                }
            }
            return;
        }

        if (drag.item == null) {
            return;
        }

        // Item -> Action Bar slot
        for (int i = 0; i < UiLayout.SPELL_BAR_SLOTS.length; i++) {
            if (UiLayout.SPELL_BAR_SLOTS[i].contains(drop)) {
                if (drag.item.definition().isConsumable()) {
                    session.actionBar.assignItem(i, drag.item.definition().id());
                    audio.playSfx(SoundId.SFX_UNLOCK);
                }
                return;
            }
        }

        // Item -> Any MiniWindow (EquipmentWindow, any open ContainerWindow, etc.)
        if (uiWindows.handleItemDrop(drop.x, drop.y, uiContext)) {
            return;
        }

        // Item -> Dropped onto the Game World Map!
        if (!uiWindows.isPointOverAnyWindow(drop.x, drop.y) && drop.x < UiWindowManager.SIDEBAR_X) {
            Transform pTr = world.get(playerId, Transform.class);
            if (pTr == null) {
                return;
            }
            double targetWorldX = drop.x + camera.x - 18;
            double targetWorldY = drop.y + camera.y - 18;
            double dx = targetWorldX - pTr.x;
            double dy = targetWorldY - pTr.y;
            double dist = Math.hypot(dx, dy);
            double maxThrow = 180.0;
            if (dist > maxThrow) {
                targetWorldX = pTr.x + (dx / dist) * maxThrow;
                targetWorldY = pTr.y + (dy / dist) * maxThrow;
            }

            if (drag.source == DragState.Source.GROUND_ITEM && world.isAlive(drag.groundEntityId)) {
                Transform gTr = world.get(drag.groundEntityId, Transform.class);
                if (gTr != null) {
                    gTr.x = targetWorldX;
                    gTr.y = targetWorldY;
                }
            } else {
                ContainerWindow.finishDragSourceTransfer(drag, null, uiContext);
                if (drag.item.isContainer()) {
                    uiWindows.removeWindow(ContainerWindow.windowIdFor(drag.item));
                }
                EntitySpawners.spawnGroundItem(world, drag.item, targetWorldX, targetWorldY);
                EntitySpawners.syncEquipment(world, playerId);
            }
            audio.playSfx(SoundId.SFX_CURSOR);
        }
    }

    private void useOrEquipContainerItem(int playerId, ItemInstance container, int slotIndex) {
        ItemInstance item = container.slotAt(slotIndex);
        if (item == null) {
            return;
        }
        if (item.definition().isConsumable()) {
            Stats stats = world.get(playerId, Stats.class);
            Transform tr = world.get(playerId, Transform.class);
            if (stats != null) {
                int healed = stats.heal(item.definition().healAmount());
                int mana = stats.restoreMana(item.definition().manaRestore());
                if (healed > 0 || mana > 0) {
                    item.addQuantity(-1);
                    if (item.quantity() <= 0) {
                        container.setSlot(slotIndex, null);
                    }
                    if (tr != null) {
                        if (healed > 0) EntitySpawners.spawnFloatingText(world, "+" + healed + " HP", new Color(80, 235, 110), tr.x + 20, tr.y);
                        if (mana > 0) EntitySpawners.spawnFloatingText(world, "+" + mana + " MP", new Color(90, 165, 255), tr.x + 20, tr.y - 16);
                    }
                    audio.playSfx(SoundId.SFX_POWERUP);
                }
            }
        } else if (item.definition().isEquippable()) {
            Equipment equip = world.get(playerId, Equipment.class);
            if (equip != null) {
                ItemInstance prev = equip.equip(item);
                container.setSlot(slotIndex, prev);
                EntitySpawners.syncEquipment(world, playerId);
                audio.playSfx(SoundId.SFX_UNLOCK);
            }
        }
    }

    private boolean tryMouseInteractWorldEntity(int screenX, int screenY, int playerId) {
        Transform pTr = world.get(playerId, Transform.class);
        if (pTr == null) {
            return false;
        }
        double worldX = screenX + camera.x;
        double worldY = screenY + camera.y;
        final double[] targetPos = {Double.NaN, Double.NaN};

        world.forEach(Dialogue.class, Transform.class, (id, dlg, tr) -> {
            if (!Double.isNaN(targetPos[0])) {
                return;
            }
            double cx = tr.x + GameConfig.TILE_SIZE * 0.5;
            double cy = tr.y + GameConfig.TILE_SIZE * 0.5;
            if (Math.hypot(worldX - cx, worldY - cy) <= 44.0 && Math.hypot(tr.x - pTr.x, tr.y - pTr.y) <= 120.0) {
                targetPos[0] = tr.x;
                targetPos[1] = tr.y;
            }
        });
        if (Double.isNaN(targetPos[0])) {
            world.forEach(WorldObjectTag.class, Transform.class, (id, tag, tr) -> {
                if (!Double.isNaN(targetPos[0])) {
                    return;
                }
                double cx = tr.x + GameConfig.TILE_SIZE * 0.5;
                double cy = tr.y + GameConfig.TILE_SIZE * 0.5;
                if (Math.hypot(worldX - cx, worldY - cy) <= 46.0 && Math.hypot(tr.x - pTr.x, tr.y - pTr.y) <= 125.0) {
                    targetPos[0] = tr.x;
                    targetPos[1] = tr.y;
                }
            });
        }

        if (!Double.isNaN(targetPos[0])) {
            double dx = targetPos[0] - pTr.x;
            double dy = targetPos[1] - pTr.y;
            if (Math.abs(dx) >= Math.abs(dy)) {
                pTr.facing = dx >= 0 ? Direction.RIGHT : Direction.LEFT;
            } else {
                pTr.facing = dy >= 0 ? Direction.DOWN : Direction.UP;
            }
            world.events().emit(new GameplayEvents.InteractRequestEvent(playerId));
            return true;
        }
        return false;
    }

    private int findGroundItemAtScreenPoint(int screenX, int screenY, int playerId) {
        Transform pTr = world.get(playerId, Transform.class);
        if (pTr == null) {
            return EntityId.INVALID;
        }
        double worldX = screenX + camera.x;
        double worldY = screenY + camera.y;
        final int[] found = {EntityId.INVALID};
        final double[] bestDist = {32.0};

        world.forEach(GroundItem.class, Transform.class, (id, gi, tr) -> {
            if (Math.hypot(tr.x - pTr.x, tr.y - pTr.y) > 150.0) {
                return;
            }
            double d = Math.hypot(worldX - (tr.x + 18), worldY - (tr.y + 18));
            if (d <= bestDist[0]) {
                bestDist[0] = d;
                found[0] = id;
            }
        });
        return found[0];
    }

    private int findMonsterAtScreenPoint(int screenX, int screenY) {
        double worldX = screenX + camera.x;
        double worldY = screenY + camera.y;
        final int[] found = {EntityId.INVALID};
        final double[] bestDist = {48.0};

        world.forEach(Identity.class, Stats.class, Transform.class, (id, identity, stats, tr) -> {
            if (identity.faction != Faction.MONSTER || stats.health <= 0) {
                return;
            }
            double cx = tr.x + GameConfig.TILE_SIZE * 0.5;
            double cy = tr.y + GameConfig.TILE_SIZE * 0.5;
            double d = Math.hypot(worldX - cx, worldY - cy);
            if (d <= bestDist[0]) {
                bestDist[0] = d;
                found[0] = id;
            }
        });
        return found[0];
    }

    private void useQuickConsumable(int playerId, String itemId) {
        Stats stats = world.get(playerId, Stats.class);
        Transform tr = world.get(playerId, Transform.class);
        if (stats == null || tr == null) {
            return;
        }
        ItemDefinition def = ItemRegistry.get(itemId);
        if (EntitySpawners.countPlayerItem(world, playerId, itemId) <= 0) {
            return;
        }
        int healed = stats.heal(def.healAmount());
        int mana = stats.restoreMana(def.manaRestore());
        if (healed > 0 || mana > 0) {
            EntitySpawners.consumePlayerItem(world, playerId, itemId);
            if (healed > 0) {
                EntitySpawners.spawnFloatingText(world, "+" + healed + " HP", new Color(80, 235, 110), tr.x + 20, tr.y);
            }
            if (mana > 0) {
                EntitySpawners.spawnFloatingText(world, "+" + mana + " MP", new Color(90, 165, 255), tr.x + 20, tr.y - 16);
            }
            audio.playSfx(SoundId.SFX_POWERUP);
        }
    }

    private void handleTitleInput() {
        Point click = input.consumeLeftClick();
        if (click != null) {
            for (int i = 0; i < UiLayout.TITLE_BUTTONS.length; i++) {
                if (UiLayout.TITLE_BUTTONS[i].contains(click)) {
                    session.titleCursor = i;
                    activateTitleSelection();
                    return;
                }
            }
        }

        if (input.consumePressed(KeyEvent.VK_W) || input.consumePressed(KeyEvent.VK_UP)) {
            session.titleCursor = Math.floorMod(session.titleCursor - 1, UiLayout.TITLE_BUTTONS.length);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_S) || input.consumePressed(KeyEvent.VK_DOWN)) {
            session.titleCursor = Math.floorMod(session.titleCursor + 1, UiLayout.TITLE_BUTTONS.length);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_ENTER)) {
            activateTitleSelection();
        }
    }

    private void activateTitleSelection() {
        audio.playSfx(SoundId.SFX_CURSOR);
        switch (session.titleCursor) {
            case 0 -> session.state = GameState.CHARACTER_CREATION;
            case 1 -> startNewGame(CharacterClass.WARRIOR);
            case 2 -> openOptions(GameState.TITLE);
            case 3 -> {
                stop();
                System.exit(0);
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

        Point click = input.consumeLeftClick();
        if (click != null) {
            // Check right-side preview & navigation buttons
            if (UiLayout.CREATOR_BTN_ROT_LEFT.contains(click)) {
                previewDir = previewDir.rotateCounterClockwise();
                audio.playSfx(SoundId.SFX_CURSOR);
                return;
            }
            if (UiLayout.CREATOR_BTN_ROT_RIGHT.contains(click)) {
                previewDir = previewDir.rotateClockwise();
                audio.playSfx(SoundId.SFX_CURSOR);
                return;
            }
            if (UiLayout.CREATOR_BTN_WALK.contains(click)) {
                previewWalking = !previewWalking;
                audio.playSfx(SoundId.SFX_CURSOR);
                return;
            }
            if (UiLayout.CREATOR_BTN_RANDOM.contains(click)) {
                randomizeAppearance();
                audio.playSfx(SoundId.SFX_POWERUP);
                return;
            }
            if (UiLayout.CREATOR_BTN_RESET_COLOR.contains(click)) {
                resetCreatorColorRow();
                audio.playSfx(SoundId.SFX_CURSOR);
                return;
            }
            if (UiLayout.CREATOR_BTN_CONTINUE.contains(click)) {
                audio.playSfx(SoundId.SFX_CURSOR);
                session.state = GameState.CLASS_SELECTION;
                return;
            }
            if (UiLayout.CREATOR_BTN_BACK.contains(click)) {
                audio.playSfx(SoundId.SFX_CURSOR);
                session.state = GameState.TITLE;
                return;
            }

            // Check style / color channel rows
            for (int i = 0; i < UiLayout.CREATOR_ROWS.length; i++) {
                Rectangle row = UiLayout.CREATOR_ROWS[i];
                if (row.contains(click)) {
                    session.creatorRow = i;
                    if (i < 4) {
                        int dir = click.x < row.x + row.width / 2 ? -1 : 1;
                        adjustCreatorRow(dir);
                    }
                    audio.playSfx(SoundId.SFX_CURSOR);
                    return;
                }
            }

            // Check direct click on any of the 133 palette swatches
            for (int idx = 0; idx < UiLayout.CREATOR_PALETTE_CELLS.length; idx++) {
                if (UiLayout.CREATOR_PALETTE_CELLS[idx].contains(click)) {
                    if (session.creatorRow < 4 || session.creatorRow > 8) {
                        session.creatorRow = 5; // default to Hair color if a style row was selected
                    }
                    setCreatorColorIndex(idx);
                    audio.playSfx(SoundId.SFX_CURSOR);
                    return;
                }
            }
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
            session.creatorRow = Math.floorMod(session.creatorRow - 1, 9);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_S) || input.consumePressed(KeyEvent.VK_DOWN)) {
            session.creatorRow = Math.floorMod(session.creatorRow + 1, 9);
            audio.playSfx(SoundId.SFX_CURSOR);
        }

        int step = input.isHeld(KeyEvent.VK_SHIFT) ? OutfitColorPalette.COLS : 1;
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
            session.state = GameState.CLASS_SELECTION;
        } else if (input.consumePressed(KeyEvent.VK_ESCAPE)) {
            session.state = GameState.TITLE;
        }
    }

    private void setCreatorColorIndex(int paletteIdx) {
        OutfitColors c = draftAppearance.colors;
        switch (session.creatorRow) {
            case 4 -> draftAppearance.colors = c.withSkin(paletteIdx);
            case 5 -> draftAppearance.colors = c.withHead(paletteIdx);
            case 6 -> draftAppearance.colors = c.withPrimary(paletteIdx);
            case 7 -> draftAppearance.colors = c.withSecondary(paletteIdx);
            case 8 -> draftAppearance.colors = c.withDetail(paletteIdx);
            default -> {
            }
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
            case 4 -> draftAppearance.colors = c.withSkin(OutfitColorPalette.ORIGINAL);
            case 5 -> draftAppearance.colors = c.withHead(OutfitColorPalette.ORIGINAL);
            case 6 -> draftAppearance.colors = c.withPrimary(OutfitColorPalette.ORIGINAL);
            case 7 -> draftAppearance.colors = c.withSecondary(OutfitColorPalette.ORIGINAL);
            case 8 -> draftAppearance.colors = c.withDetail(OutfitColorPalette.ORIGINAL);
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
                OutfitColorPalette.ORIGINAL,
                rng.nextInt(OutfitColorPalette.SIZE),
                rng.nextInt(OutfitColorPalette.SIZE),
                rng.nextInt(OutfitColorPalette.SIZE),
                rng.nextInt(OutfitColorPalette.SIZE)
        );
    }

    private static int stepColor(int current, int delta) {
        if (current == OutfitColorPalette.ORIGINAL) {
            return delta > 0 ? 0 : OutfitColorPalette.SIZE - 1;
        }
        return OutfitColorPalette.wrapPaletteIndex(current + delta);
    }

    private void handleClassSelectionInput() {
        CharacterClass[] classes = CharacterClass.values();
        Point click = input.consumeLeftClick();
        if (click != null) {
            if (UiLayout.CLASS_BTN_BACK.contains(click)) {
                audio.playSfx(SoundId.SFX_CURSOR);
                session.state = GameState.CHARACTER_CREATION;
                return;
            }
            for (int i = 0; i < UiLayout.CLASS_CARDS.length; i++) {
                if (UiLayout.CLASS_CARDS[i].contains(click)) {
                    session.classCursor = i;
                    audio.playSfx(SoundId.SFX_FANFARE);
                    startNewGame(classes[i]);
                    return;
                }
            }
        }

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

        // Mouse clicks inside Inventory & Equipment
        Point leftClick = input.consumeLeftClick();
        if (leftClick != null) {
            if (UiLayout.INV_BTN_CLOSE.contains(leftClick)) {
                session.state = GameState.PLAYING;
                return;
            }
            for (int i = 0; i < VISIBLE_EQUIP_SLOTS.length; i++) {
                Rectangle slotRect = UiLayout.INV_DOLL_SLOTS.get(VISIBLE_EQUIP_SLOTS[i]);
                if (slotRect != null && slotRect.contains(leftClick)) {
                    session.inventoryInEquipmentPane = true;
                    session.equipmentSlotCursor = i;
                    unequipSlot(playerId, equip, inv, VISIBLE_EQUIP_SLOTS[i]);
                    return;
                }
            }
            for (int i = 0; i < Math.min(inv.items.size(), UiLayout.INV_BAG_SLOTS.length); i++) {
                if (UiLayout.INV_BAG_SLOTS[i].contains(leftClick)) {
                    session.inventoryInEquipmentPane = false;
                    session.inventoryCursor = i;
                    useOrEquipBagItem(playerId, inv, equip, stats, i);
                    return;
                }
            }
        }

        Point rightClick = input.consumeRightClick();
        if (rightClick != null) {
            for (int i = 0; i < VISIBLE_EQUIP_SLOTS.length; i++) {
                Rectangle slotRect = UiLayout.INV_DOLL_SLOTS.get(VISIBLE_EQUIP_SLOTS[i]);
                if (slotRect != null && slotRect.contains(rightClick)) {
                    dyeEquippedSlot(playerId, equip, VISIBLE_EQUIP_SLOTS[i]);
                    return;
                }
            }
        }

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
                unequipSlot(playerId, equip, inv, VISIBLE_EQUIP_SLOTS[session.equipmentSlotCursor]);
            } else if (input.consumePressed(KeyEvent.VK_C)) {
                dyeEquippedSlot(playerId, equip, VISIBLE_EQUIP_SLOTS[session.equipmentSlotCursor]);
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
                useOrEquipBagItem(playerId, inv, equip, stats, session.inventoryCursor);
            }
        }
    }

    private void unequipSlot(int playerId, Equipment equip, Inventory inv, EquipmentSlot slot) {
        ItemInstance removed = equip.unequip(slot);
        if (removed != null) {
            inv.addItem(removed);
            EntitySpawners.syncEquipment(world, playerId);
            audio.playSfx(SoundId.SFX_CURSOR);
        }
    }

    private void dyeEquippedSlot(int playerId, Equipment equip, EquipmentSlot slot) {
        ItemInstance worn = equip.get(slot);
        if (worn != null) {
            worn.setDyeColorIndex(stepColor(worn.dyeColorIndex(), 7));
            EntitySpawners.syncEquipment(world, playerId);
            audio.playSfx(SoundId.SFX_POWERUP);
        }
    }

    private void useOrEquipBagItem(int playerId, Inventory inv, Equipment equip, Stats stats, int index) {
        if (index < 0 || index >= inv.items.size()) {
            return;
        }
        ItemInstance chosen = inv.items.get(index);
        if (chosen.definition().isEquippable()) {
            inv.removeAt(index);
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

    private void handlePauseInput() {
        Point click = input.consumeLeftClick();
        if (click != null) {
            if (UiLayout.PAUSE_BTN_RESUME.contains(click)) {
                session.state = GameState.PLAYING;
                return;
            }
            if (UiLayout.PAUSE_BTN_OPTIONS.contains(click)) {
                openOptions(GameState.PAUSED);
                return;
            }
            if (UiLayout.PAUSE_BTN_TITLE.contains(click)) {
                audio.stopMusic();
                session.state = GameState.TITLE;
                return;
            }
        }
        if (input.consumePressed(KeyEvent.VK_P) || input.consumePressed(KeyEvent.VK_ESCAPE)) {
            session.state = GameState.PLAYING;
        } else if (input.consumePressed(KeyEvent.VK_O)) {
            openOptions(GameState.PAUSED);
        } else if (input.consumePressed(KeyEvent.VK_BACK_SPACE)) {
            audio.stopMusic();
            session.state = GameState.TITLE;
        }
    }

    private void openOptions(GameState returnState) {
        session.optionsReturnState = returnState;
        session.state = GameState.OPTIONS;
        audio.playSfx(SoundId.SFX_CURSOR);
    }

    private void handleOptionsInput() {
        Point click = input.consumeLeftClick();
        if (click != null) {
            if (UiLayout.OPT_BTN_APPLY.contains(click)) {
                applyDisplayAndAudioSettings();
                settings.saveDefault();
                audio.playSfx(SoundId.SFX_UNLOCK);
                return;
            }
            if (UiLayout.OPT_BTN_RESET.contains(click)) {
                settings.resetDefaults();
                applyDisplayAndAudioSettings();
                settings.saveDefault();
                audio.playSfx(SoundId.SFX_POWERUP);
                return;
            }
            if (UiLayout.OPT_BTN_BACK.contains(click)) {
                applyDisplayAndAudioSettings();
                settings.saveDefault();
                session.state = session.optionsReturnState;
                audio.playSfx(SoundId.SFX_CURSOR);
                return;
            }

            for (int i = 0; i < UiLayout.OPTIONS_ROWS.length; i++) {
                Rectangle row = UiLayout.OPTIONS_ROWS[i];
                if (row.contains(click)) {
                    session.optionsCursor = i;
                    int dir = click.x < row.x + row.width * 2 / 3 ? -1 : 1;
                    adjustOptionRow(i, dir);
                    audio.playSfx(SoundId.SFX_CURSOR);
                    return;
                }
            }
        }

        if (input.consumePressed(KeyEvent.VK_W) || input.consumePressed(KeyEvent.VK_UP)) {
            session.optionsCursor = Math.floorMod(session.optionsCursor - 1, UiLayout.OPTIONS_ROWS.length);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_S) || input.consumePressed(KeyEvent.VK_DOWN)) {
            session.optionsCursor = Math.floorMod(session.optionsCursor + 1, UiLayout.OPTIONS_ROWS.length);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_A) || input.consumePressed(KeyEvent.VK_LEFT)) {
            adjustOptionRow(session.optionsCursor, -1);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_D) || input.consumePressed(KeyEvent.VK_RIGHT)) {
            adjustOptionRow(session.optionsCursor, 1);
            audio.playSfx(SoundId.SFX_CURSOR);
        } else if (input.consumePressed(KeyEvent.VK_ENTER)) {
            applyDisplayAndAudioSettings();
            settings.saveDefault();
            audio.playSfx(SoundId.SFX_UNLOCK);
        } else if (input.consumePressed(KeyEvent.VK_ESCAPE)) {
            applyDisplayAndAudioSettings();
            settings.saveDefault();
            session.state = session.optionsReturnState;
        }
    }

    private void adjustOptionRow(int row, int delta) {
        switch (row) {
            case 0 -> settings.resolutionIndex = Math.floorMod(settings.resolutionIndex + delta, GameSettings.RESOLUTIONS.length);
            case 1 -> {
                GameSettings.DisplayMode[] modes = GameSettings.DisplayMode.values();
                settings.displayMode = modes[Math.floorMod(settings.displayMode.ordinal() + delta, modes.length)];
            }
            case 2 -> {
                GameSettings.FrameLimit[] caps = GameSettings.FrameLimit.values();
                settings.frameLimit = caps[Math.floorMod(settings.frameLimit.ordinal() + delta, caps.length)];
            }
            case 3 -> {
                settings.masterVolumePercent = Math.max(0, Math.min(100, settings.masterVolumePercent + delta * 10));
                applyAudioSettings();
            }
            case 4 -> {
                settings.muted = !settings.muted;
                applyAudioSettings();
            }
            case 5 -> settings.cameraShake = !settings.cameraShake;
            case 6 -> settings.showFps = !settings.showFps;
            default -> {
            }
        }
    }

    private void toggleQuickFullscreen() {
        settings.displayMode = (settings.displayMode == GameSettings.DisplayMode.BORDERLESS_FULLSCREEN)
                ? GameSettings.DisplayMode.WINDOWED
                : GameSettings.DisplayMode.BORDERLESS_FULLSCREEN;
        applyDisplayAndAudioSettings();
        settings.saveDefault();
    }

    private void applyAudioSettings() {
        audio.setMasterVolume(settings.masterVolumePercent / 100f);
        if (settings.muted != audio.isMuted()) {
            audio.toggleMute();
        }
    }

    private void applyDisplayAndAudioSettings() {
        applyAudioSettings();
        if (windowManager != null) {
            windowManager.applySettings(settings);
        }
    }

    private void handleGameOverInput() {
        Point click = input.consumeLeftClick();
        if (click != null) {
            if (UiLayout.GAMEOVER_BTN_RESPAWN.contains(click)) {
                startNewGame(CharacterClass.values()[session.classCursor]);
                return;
            }
            if (UiLayout.GAMEOVER_BTN_TITLE.contains(click)) {
                audio.stopMusic();
                session.state = GameState.TITLE;
                return;
            }
        }
        if (input.consumePressed(KeyEvent.VK_ENTER)) {
            startNewGame(CharacterClass.values()[session.classCursor]);
        } else if (input.consumePressed(KeyEvent.VK_ESCAPE)) {
            audio.stopMusic();
            session.state = GameState.TITLE;
        }
    }

    private void startNewGame(CharacterClass chosenClass) {
        clock.reset();
        session.lockedTargetId = EntityId.INVALID;
        session.actionBar.populateDefaults(chosenClass);
        int playerId = WorldFactory.populateWorld(
                world,
                "Tofame",
                chosenClass,
                draftAppearance.bodyIndex,
                draftAppearance.hairIndex,
                draftAppearance.clothIndex,
                draftAppearance.legsIndex,
                draftAppearance.colors
        );

        // Register modular draggable/dockable HUD windows
        uiWindows.clear();
        uiWindows.addWindow(new EquipmentWindow());
        Equipment equip = world.get(playerId, Equipment.class);
        if (equip != null) {
            ItemInstance pack = equip.get(EquipmentSlot.BACK);
            if (pack != null && pack.isContainer()) {
                uiWindows.addWindow(new ContainerWindow(pack));
            }
        }
        uiWindows.addWindow(new BattleListWindow());
        uiWindows.addWindow(new SkillsWindow());

        session.state = GameState.PLAYING;
        audio.playMusic(SoundId.MUSIC_ADVENTURE);
    }
}
