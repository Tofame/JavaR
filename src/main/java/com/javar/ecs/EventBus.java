package com.javar.ecs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Lightweight typed event bus supporting immediate dispatch and deferred queued flushing.
 */
public final class EventBus {

    private final Map<Class<? extends GameEvent>, List<Consumer<? extends GameEvent>>> listeners = new HashMap<>();
    private final List<GameEvent> queue = new ArrayList<>();

    public <E extends GameEvent> void subscribe(Class<E> eventType, Consumer<E> listener) {
        listeners.computeIfAbsent(eventType, k -> new ArrayList<>()).add(listener);
    }

    public void emit(GameEvent event) {
        if (event != null) {
            queue.add(event);
        }
    }

    public void emitImmediate(GameEvent event) {
        if (event != null) {
            dispatch(event);
        }
    }

    public void flush() {
        if (queue.isEmpty()) {
            return;
        }
        // Snapshot current batch so events emitted during handling are processed next flush or in order
        List<GameEvent> batch = new ArrayList<>(queue);
        queue.clear();
        for (GameEvent event : batch) {
            dispatch(event);
        }
    }

    public void clearQueue() {
        queue.clear();
    }

    @SuppressWarnings("unchecked")
    private <E extends GameEvent> void dispatch(E event) {
        List<Consumer<? extends GameEvent>> handlers = listeners.get(event.getClass());
        if (handlers == null || handlers.isEmpty()) {
            return;
        }
        for (Consumer<? extends GameEvent> handler : handlers) {
            ((Consumer<E>) handler).accept(event);
        }
    }
}
