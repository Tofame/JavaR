package com.javar.ecs;

import java.util.Arrays;

/**
 * Cache-friendly sparse-set component storage providing O(1) insertion, lookup,
 * removal (via swap-with-last), and dense linear iteration.
 *
 * @param <T> component data type
 */
public final class ComponentStore<T> {

    private static final int ABSENT = -1;
    private static final int INITIAL_SPARSE_CAPACITY = 64;
    private static final int INITIAL_DENSE_CAPACITY = 32;

    private int[] sparse;
    private int[] denseEntityIds;
    private Object[] denseData;
    private int size;

    public ComponentStore() {
        this.sparse = new int[INITIAL_SPARSE_CAPACITY];
        Arrays.fill(this.sparse, ABSENT);
        this.denseEntityIds = new int[INITIAL_DENSE_CAPACITY];
        this.denseData = new Object[INITIAL_DENSE_CAPACITY];
        this.size = 0;
    }

    public void put(int entityId, T component) {
        if (component == null) {
            throw new IllegalArgumentException("Component cannot be null");
        }
        int index = EntityId.index(entityId);
        ensureSparseCapacity(index + 1);

        int denseIdx = sparse[index];
        if (denseIdx != ABSENT) {
            denseEntityIds[denseIdx] = entityId;
            denseData[denseIdx] = component;
            return;
        }

        ensureDenseCapacity(size + 1);
        sparse[index] = size;
        denseEntityIds[size] = entityId;
        denseData[size] = component;
        size++;
    }

    @SuppressWarnings("unchecked")
    public T get(int entityId) {
        int index = EntityId.index(entityId);
        if (index < 0 || index >= sparse.length) {
            return null;
        }
        int denseIdx = sparse[index];
        if (denseIdx == ABSENT || denseEntityIds[denseIdx] != entityId) {
            return null;
        }
        return (T) denseData[denseIdx];
    }

    public boolean has(int entityId) {
        int index = EntityId.index(entityId);
        if (index < 0 || index >= sparse.length) {
            return false;
        }
        int denseIdx = sparse[index];
        return denseIdx != ABSENT && denseEntityIds[denseIdx] == entityId;
    }

    public boolean remove(int entityId) {
        int index = EntityId.index(entityId);
        if (index < 0 || index >= sparse.length) {
            return false;
        }
        int denseIdx = sparse[index];
        if (denseIdx == ABSENT || denseEntityIds[denseIdx] != entityId) {
            return false;
        }

        int lastIdx = size - 1;
        if (denseIdx != lastIdx) {
            int movedEntityId = denseEntityIds[lastIdx];
            denseEntityIds[denseIdx] = movedEntityId;
            denseData[denseIdx] = denseData[lastIdx];
            sparse[EntityId.index(movedEntityId)] = denseIdx;
        }

        denseData[lastIdx] = null;
        sparse[index] = ABSENT;
        size--;
        return true;
    }

    public int size() {
        return size;
    }

    public boolean isEmpty() {
        return size == 0;
    }

    public int entityAt(int denseIndex) {
        return denseEntityIds[denseIndex];
    }

    @SuppressWarnings("unchecked")
    public T valueAt(int denseIndex) {
        return (T) denseData[denseIndex];
    }

    public void clear() {
        Arrays.fill(sparse, ABSENT);
        Arrays.fill(denseData, 0, size, null);
        size = 0;
    }

    private void ensureSparseCapacity(int required) {
        if (required <= sparse.length) {
            return;
        }
        int oldLen = sparse.length;
        int newLen = Math.max(required, oldLen << 1);
        sparse = Arrays.copyOf(sparse, newLen);
        Arrays.fill(sparse, oldLen, newLen, ABSENT);
    }

    private void ensureDenseCapacity(int required) {
        if (required <= denseData.length) {
            return;
        }
        int newLen = Math.max(required, denseData.length << 1);
        denseEntityIds = Arrays.copyOf(denseEntityIds, newLen);
        denseData = Arrays.copyOf(denseData, newLen);
    }
}
