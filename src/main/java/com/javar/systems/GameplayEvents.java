package com.javar.systems;

import com.javar.ecs.GameEvent;
import com.javar.engine.SoundId;

/**
 * Typed gameplay events dispatched over the ECS {@code EventBus}.
 */
public final class GameplayEvents {

    private GameplayEvents() {
    }

    public record AttackRequestEvent(int attackerId) implements GameEvent {
    }

    public record SkillRequestEvent(int casterId) implements GameEvent {
    }

    public record CastSpellEvent(int casterId, String spellId) implements GameEvent {
    }

    public record InteractRequestEvent(int actorId) implements GameEvent {
    }

    public record SoundEvent(SoundId soundId) implements GameEvent {
    }
}
