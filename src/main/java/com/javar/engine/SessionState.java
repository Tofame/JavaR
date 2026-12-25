package com.javar.engine;

import com.javar.ecs.EntityId;
import com.javar.items.ItemInstance;
import com.javar.spells.ActionBar;
import com.javar.world.SpawnZone;
import com.javar.world.WorldTrigger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Mutable session-wide singleton state resource stored inside the ECS {@code World}.
 */
public final class SessionState {

    public GameState state = GameState.TITLE;
    public GameState optionsReturnState = GameState.TITLE;
    public int optionsCursor = 0;
    public int playerEntityId = EntityId.INVALID;
    public int lockedTargetId = EntityId.INVALID;
    public final ActionBar actionBar = new ActionBar();
    public final List<Integer> battleListEntries = new ArrayList<>();
    public final DragState drag = new DragState();
    public final Deque<ItemInstance> openContainerStack = new ArrayDeque<>();
    public boolean backpackPanelOpen = true;

    public String dialogueSpeaker = "";
    public String dialogueText = "";

    public boolean showDebugOverlay = false;
    public boolean showColliders = false;

    public final List<WorldTrigger> triggers = new ArrayList<>();
    public final List<SpawnZone> spawnZones = new ArrayList<>();
    public double lastTriggerX = Double.NEGATIVE_INFINITY;
    public double lastTriggerY = Double.NEGATIVE_INFINITY;
    public boolean canTriggerEvent = true;

    // UI selection cursors
    public int titleCursor = 0;
    public int creatorRow = 0;
    public int classCursor = 0;
    public int inventoryCursor = 0;
    public boolean inventoryInEquipmentPane = false;
    public int equipmentSlotCursor = 0;

    public void openDialogue(String speaker, String text) {
        this.dialogueSpeaker = speaker == null ? "" : speaker;
        this.dialogueText = text == null ? "" : text;
        this.state = GameState.DIALOGUE;
    }
}
