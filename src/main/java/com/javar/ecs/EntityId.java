package com.javar.ecs;

/**
 * Utility for packing and unpacking generational entity identifiers into a primitive {@code int}.
 *
 * <p>Layout: lower 20 bits hold the slot index (up to 1,048,575 concurrent entities),
 * upper 11 bits hold the generation counter (wrapping cleanly), sign bit reserved for {@link #INVALID}.
 */
public final class EntityId {

    public static final int INVALID = -1;

    private static final int INDEX_BITS = 20;
    private static final int INDEX_MASK = (1 << INDEX_BITS) - 1;
    private static final int GENERATION_MASK = (1 << 11) - 1;

    private EntityId() {
    }

    public static int pack(int index, int generation) {
        return ((generation & GENERATION_MASK) << INDEX_BITS) | (index & INDEX_MASK);
    }

    public static int index(int entityId) {
        return entityId & INDEX_MASK;
    }

    public static int generation(int entityId) {
        return (entityId >>> INDEX_BITS) & GENERATION_MASK;
    }

    public static boolean isValid(int entityId) {
        return entityId != INVALID;
    }
}
