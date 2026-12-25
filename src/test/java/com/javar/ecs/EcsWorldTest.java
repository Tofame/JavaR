package com.javar.ecs;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class EcsWorldTest {

    private record Position(double x, double y) {}
    private record Velocity(double vx, double vy) {}
    private record Health(int hp) {}
    private record PingEvent(int value) implements GameEvent {}

    @Test
    void entityLifecycleAndGenerationalRecycling() {
        World world = new World();
        int e1 = world.createEntity();
        int e2 = world.createEntity();

        assertTrue(world.isAlive(e1));
        assertTrue(world.isAlive(e2));
        assertEquals(2, world.entityCount());

        world.add(e1, new Position(10, 20));
        world.destroyEntity(e1);
        assertTrue(world.isAlive(e1), "Deferred destroy should wait until flush");

        world.flushDestroyed();
        assertFalse(world.isAlive(e1));
        assertNull(world.get(e1, Position.class));
        assertEquals(1, world.entityCount());

        int e3 = world.createEntity();
        assertEquals(EntityId.index(e1), EntityId.index(e3), "Slot index should be recycled");
        assertNotEquals(e1, e3, "Generation must differ so stale IDs stay invalid");
        assertFalse(world.isAlive(e1));
        assertTrue(world.isAlive(e3));
    }

    @Test
    void sparseSetSwapWithLastPreservesOtherComponents() {
        World world = new World();
        int e1 = world.createEntity();
        int e2 = world.createEntity();
        int e3 = world.createEntity();

        world.add(e1, new Health(100));
        world.add(e2, new Health(200));
        world.add(e3, new Health(300));

        world.remove(e1, Health.class);

        assertNull(world.get(e1, Health.class));
        assertEquals(200, world.get(e2, Health.class).hp());
        assertEquals(300, world.get(e3, Health.class).hp());
        assertEquals(2, world.store(Health.class).size());
    }

    @Test
    void multiComponentQueryMatchesIntersectionOnly() {
        World world = new World();
        int e1 = world.createEntity();
        int e2 = world.createEntity();
        int e3 = world.createEntity();

        world.add(e1, new Position(1, 2));
        world.add(e1, new Velocity(3, 4));
        world.add(e1, new Health(50));

        world.add(e2, new Position(5, 6));
        world.add(e2, new Health(80));

        world.add(e3, new Position(7, 8));
        world.add(e3, new Velocity(1, 1));

        List<Integer> twoMatched = new ArrayList<>();
        world.forEach(Position.class, Velocity.class, (id, p, v) -> twoMatched.add(id));
        assertEquals(2, twoMatched.size());
        assertTrue(twoMatched.contains(e1));
        assertTrue(twoMatched.contains(e3));

        List<Integer> threeMatched = new ArrayList<>();
        world.forEach(Position.class, Velocity.class, Health.class, (id, p, v, h) -> threeMatched.add(id));
        assertEquals(List.of(e1), threeMatched);
    }

    @Test
    void systemsExecuteInPhaseOrderAndFlushEvents() {
        World world = new World();
        List<String> order = new ArrayList<>();
        AtomicInteger eventTotal = new AtomicInteger();

        world.events().subscribe(PingEvent.class, e -> eventTotal.addAndGet(e.value()));
        world.registerSystem(UpdatePhase.COMBAT, (w, dt) -> order.add("COMBAT"));
        world.registerSystem(UpdatePhase.INPUT, (w, dt) -> {
            order.add("INPUT");
            w.events().emit(new PingEvent(42));
        });
        world.registerSystem(UpdatePhase.MOVEMENT, (w, dt) -> order.add("MOVEMENT"));

        world.update(1.0 / 60.0);

        assertEquals(List.of("INPUT", "MOVEMENT", "COMBAT"), order);
        assertEquals(42, eventTotal.get());
    }
}
