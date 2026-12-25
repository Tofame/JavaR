package com.javar.ecs;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Core ECS container managing generational entities, sparse-set component stores,
 * singleton resources, ordered systems, and an event bus.
 */
public final class World {

    @FunctionalInterface
    public interface Consumer1<A> {
        void accept(int entityId, A a);
    }

    @FunctionalInterface
    public interface Consumer2<A, B> {
        void accept(int entityId, A a, B b);
    }

    @FunctionalInterface
    public interface Consumer3<A, B, C> {
        void accept(int entityId, A a, B b, C c);
    }

    private int[] generations = new int[64];
    private boolean[] alive = new boolean[64];
    private int nextIndex = 0;
    private int aliveCount = 0;
    private final Deque<Integer> freeIndices = new ArrayDeque<>();
    private final List<Integer> pendingDestroy = new ArrayList<>();

    private final Map<Class<?>, ComponentStore<?>> stores = new HashMap<>();
    private final Map<Class<?>, Object> resources = new HashMap<>();
    private final EnumMap<UpdatePhase, List<GameSystem>> systems = new EnumMap<>(UpdatePhase.class);
    private final EventBus eventBus = new EventBus();

    public World() {
        for (UpdatePhase phase : UpdatePhase.values()) {
            systems.put(phase, new ArrayList<>());
        }
    }

    public int createEntity() {
        int index;
        if (!freeIndices.isEmpty()) {
            index = freeIndices.pop();
        } else {
            index = nextIndex++;
            ensureEntityCapacity(index + 1);
        }
        alive[index] = true;
        aliveCount++;
        return EntityId.pack(index, generations[index]);
    }

    public void destroyEntity(int entityId) {
        if (!isAlive(entityId)) {
            return;
        }
        pendingDestroy.add(entityId);
    }

    public void destroyEntityImmediate(int entityId) {
        if (!isAlive(entityId)) {
            return;
        }
        int index = EntityId.index(entityId);
        for (ComponentStore<?> store : stores.values()) {
            store.remove(entityId);
        }
        alive[index] = false;
        generations[index]++;
        aliveCount--;
        freeIndices.push(index);
    }

    public void flushDestroyed() {
        if (pendingDestroy.isEmpty()) {
            return;
        }
        for (int i = 0; i < pendingDestroy.size(); i++) {
            destroyEntityImmediate(pendingDestroy.get(i));
        }
        pendingDestroy.clear();
    }

    public boolean isAlive(int entityId) {
        if (!EntityId.isValid(entityId)) {
            return false;
        }
        int index = EntityId.index(entityId);
        return index >= 0
                && index < nextIndex
                && alive[index]
                && generations[index] == EntityId.generation(entityId);
    }

    public int entityCount() {
        return aliveCount;
    }

    public <T> T add(int entityId, T component) {
        if (!isAlive(entityId)) {
            throw new IllegalStateException("Cannot add component to dead entity: " + entityId);
        }
        @SuppressWarnings("unchecked")
        Class<T> type = (Class<T>) component.getClass();
        store(type).put(entityId, component);
        return component;
    }

    public <T> T get(int entityId, Class<T> type) {
        if (!isAlive(entityId)) {
            return null;
        }
        ComponentStore<T> store = findStore(type);
        return store == null ? null : store.get(entityId);
    }

    public <T> T require(int entityId, Class<T> type) {
        T value = get(entityId, type);
        if (value == null) {
            throw new IllegalStateException("Entity " + entityId + " missing required component " + type.getSimpleName());
        }
        return value;
    }

    public boolean has(int entityId, Class<?> type) {
        if (!isAlive(entityId)) {
            return false;
        }
        ComponentStore<?> store = findStore(type);
        return store != null && store.has(entityId);
    }

    public void remove(int entityId, Class<?> type) {
        ComponentStore<?> store = findStore(type);
        if (store != null) {
            store.remove(entityId);
        }
    }

    @SuppressWarnings("unchecked")
    public <T> ComponentStore<T> store(Class<T> type) {
        return (ComponentStore<T>) stores.computeIfAbsent(type, k -> new ComponentStore<T>());
    }

    @SuppressWarnings("unchecked")
    private <T> ComponentStore<T> findStore(Class<T> type) {
        return (ComponentStore<T>) stores.get(type);
    }

    public <A> void forEach(Class<A> aType, Consumer1<A> consumer) {
        ComponentStore<A> storeA = findStore(aType);
        if (storeA == null || storeA.isEmpty()) {
            return;
        }
        for (int i = storeA.size() - 1; i >= 0; i--) {
            consumer.accept(storeA.entityAt(i), storeA.valueAt(i));
        }
    }

    public <A, B> void forEach(Class<A> aType, Class<B> bType, Consumer2<A, B> consumer) {
        ComponentStore<A> storeA = findStore(aType);
        ComponentStore<B> storeB = findStore(bType);
        if (storeA == null || storeB == null || storeA.isEmpty() || storeB.isEmpty()) {
            return;
        }
        if (storeA.size() <= storeB.size()) {
            for (int i = storeA.size() - 1; i >= 0; i--) {
                int entity = storeA.entityAt(i);
                B b = storeB.get(entity);
                if (b != null) {
                    consumer.accept(entity, storeA.valueAt(i), b);
                }
            }
        } else {
            for (int i = storeB.size() - 1; i >= 0; i--) {
                int entity = storeB.entityAt(i);
                A a = storeA.get(entity);
                if (a != null) {
                    consumer.accept(entity, a, storeB.valueAt(i));
                }
            }
        }
    }

    public <A, B, C> void forEach(Class<A> aType, Class<B> bType, Class<C> cType, Consumer3<A, B, C> consumer) {
        ComponentStore<A> storeA = findStore(aType);
        ComponentStore<B> storeB = findStore(bType);
        ComponentStore<C> storeC = findStore(cType);
        if (storeA == null || storeB == null || storeC == null
                || storeA.isEmpty() || storeB.isEmpty() || storeC.isEmpty()) {
            return;
        }
        int sizeA = storeA.size();
        int sizeB = storeB.size();
        int sizeC = storeC.size();
        if (sizeA <= sizeB && sizeA <= sizeC) {
            for (int i = sizeA - 1; i >= 0; i--) {
                int entity = storeA.entityAt(i);
                B b = storeB.get(entity);
                if (b != null) {
                    C c = storeC.get(entity);
                    if (c != null) {
                        consumer.accept(entity, storeA.valueAt(i), b, c);
                    }
                }
            }
        } else if (sizeB <= sizeC) {
            for (int i = sizeB - 1; i >= 0; i--) {
                int entity = storeB.entityAt(i);
                A a = storeA.get(entity);
                if (a != null) {
                    C c = storeC.get(entity);
                    if (c != null) {
                        consumer.accept(entity, a, storeB.valueAt(i), c);
                    }
                }
            }
        } else {
            for (int i = sizeC - 1; i >= 0; i--) {
                int entity = storeC.entityAt(i);
                A a = storeA.get(entity);
                if (a != null) {
                    B b = storeB.get(entity);
                    if (b != null) {
                        consumer.accept(entity, a, b, storeC.valueAt(i));
                    }
                }
            }
        }
    }

    public <T> void putResource(Class<T> type, T resource) {
        resources.put(type, resource);
    }

    @SuppressWarnings("unchecked")
    public <T> T getResource(Class<T> type) {
        return (T) resources.get(type);
    }

    public <T> T requireResource(Class<T> type) {
        T resource = getResource(type);
        if (resource == null) {
            throw new IllegalStateException("Missing required resource: " + type.getSimpleName());
        }
        return resource;
    }

    public EventBus events() {
        return eventBus;
    }

    public void registerSystem(UpdatePhase phase, GameSystem system) {
        systems.get(phase).add(system);
    }

    public void update(double dt) {
        for (UpdatePhase phase : UpdatePhase.values()) {
            List<GameSystem> phaseSystems = systems.get(phase);
            for (int i = 0; i < phaseSystems.size(); i++) {
                phaseSystems.get(i).update(this, dt);
            }
            eventBus.flush();
        }
        flushDestroyed();
    }

    public void clearEntities() {
        for (ComponentStore<?> store : stores.values()) {
            store.clear();
        }
        Arrays.fill(alive, false);
        Arrays.fill(generations, 0);
        nextIndex = 0;
        aliveCount = 0;
        freeIndices.clear();
        pendingDestroy.clear();
        eventBus.clearQueue();
    }

    private void ensureEntityCapacity(int required) {
        if (required <= generations.length) {
            return;
        }
        int newLen = Math.max(required, generations.length << 1);
        generations = Arrays.copyOf(generations, newLen);
        alive = Arrays.copyOf(alive, newLen);
    }
}
