package dev.artur;

import dev.artur.ecs.Component;
import dev.artur.ecs.Entity;
import dev.artur.ecs.GameSystem;
import dev.artur.ecs.TransformComponent;
import dev.artur.ecs.World;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldEcsTest {

    private record Health(int current, int max) implements Component {}

    @Test
    void entityLifecycleAndQueriesWork() {
        World world = new World();
        Entity player = world.createEntity("Player")
                .tag("hero")
                .add(new TransformComponent(1.0f, 2.0f, 3.0f))
                .add(new Health(100, 100));

        Entity rock = world.createEntity("Rock")
                .add(new TransformComponent(5.0f, 0.0f, 0.0f));

        assertEquals(2, world.getEntityCount());
        assertEquals(player, world.findByName("Player"));
        assertEquals(List.of(player), world.findByTag("hero"));
        assertEquals(List.of(player), world.query(TransformComponent.class, Health.class));
        assertEquals(2, world.query(TransformComponent.class).size());

        player.destroy();
        world.flushDestroyed();

        assertEquals(1, world.getEntityCount());
        assertNull(world.findByName("Player"));
        assertNotNull(world.findByName("Rock"));
    }

    @Test
    void hierarchicalTransformComputesWorldPosition() {
        World world = new World();
        Entity parent = world.createEntity("Parent")
                .add(new TransformComponent(10.0f, 0.0f, 0.0f));
        TransformComponent childTransform = new TransformComponent(0.0f, 5.0f, 0.0f);
        Entity child = world.createEntity("Child").add(childTransform);
        childTransform.setParent(parent, child);

        Vector3f worldPos = childTransform.getWorldPosition();
        assertEquals(10.0f, worldPos.x, 1e-4f);
        assertEquals(5.0f, worldPos.y, 1e-4f);
        assertEquals(0.0f, worldPos.z, 1e-4f);
    }

    @Test
    void systemsRunInPriorityOrder() {
        World world = new World();
        StringBuilder order = new StringBuilder();
        AtomicInteger fixedTicks = new AtomicInteger();

        world.addSystem(new GameSystem() {
            @Override
            public int priority() {
                return 10;
            }

            @Override
            public void onUpdate(World w, float dt) {
                order.append("B");
            }
        });

        world.addSystem(new GameSystem() {
            @Override
            public int priority() {
                return 1;
            }

            @Override
            public void onUpdate(World w, float dt) {
                order.append("A");
            }

            @Override
            public void onFixedUpdate(World w, float fixedDt) {
                fixedTicks.incrementAndGet();
            }
        });

        world.update(0.016f);
        world.fixedUpdate(0.016f);

        assertEquals("AB", order.toString());
        assertEquals(1, fixedTicks.get());
        assertTrue(world.getEntities().isEmpty());
        assertFalse(world.findByTag("none").contains(null));
    }
}
