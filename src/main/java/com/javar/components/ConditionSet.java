package com.javar.components;

import java.util.ArrayList;
import java.util.List;

/**
 * Container of active {@link ConditionInstance} effects on an entity.
 */
public final class ConditionSet {

    public final List<ConditionInstance> active = new ArrayList<>();
    public boolean movementLocked = false;
    public boolean stunned = false;

    public ConditionInstance find(ConditionType type, int subId) {
        for (ConditionInstance c : active) {
            if (c.type == type && c.subId == subId) {
                return c;
            }
        }
        return null;
    }
}
