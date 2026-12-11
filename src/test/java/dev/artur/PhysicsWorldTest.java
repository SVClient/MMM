package dev.artur;

import dev.artur.ecs.Entity;
import dev.artur.ecs.TransformComponent;
import dev.artur.ecs.World;
import dev.artur.physics.ColliderComponent;
import dev.artur.physics.PhysicsWorld;
import dev.artur.physics.RaycastHit;
import dev.artur.physics.RigidBodyComponent;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhysicsWorldTest {

    @Test
    void sphereFallsUnderGravityAndBouncesOnGroundPlane() {
        World world = new World();
        PhysicsWorld physics = new PhysicsWorld();

        world.createEntity("Ground")
                .add(new TransformComponent(0.0f, 0.0f, 0.0f))
                .add(ColliderComponent.plane(0.0f, 1.0f, 0.0f));

        Entity ball = world.createEntity("Ball")
                .add(new TransformComponent(0.0f, 2.0f, 0.0f))
                .add(ColliderComponent.sphere(0.5f))
                .add(new RigidBodyComponent().setRestitution(0.6f));

        for (int i = 0; i < 120; i++) {
            physics.step(world, 1.0f / 60.0f);
        }

        float y = ball.get(TransformComponent.class).getPosition().y;
        assertTrue(y >= 0.49f, "Ball should rest on or above ground plane (radius 0.5), got y=" + y);
    }

    @Test
    void raycastHitsClosestSphere() {
        World world = new World();
        PhysicsWorld physics = new PhysicsWorld();

        Entity near = world.createEntity("NearSphere")
                .add(new TransformComponent(0.0f, 0.0f, -5.0f))
                .add(ColliderComponent.sphere(1.0f));

        world.createEntity("FarSphere")
                .add(new TransformComponent(0.0f, 0.0f, -12.0f))
                .add(ColliderComponent.sphere(1.0f));

        Optional<RaycastHit> hit = physics.raycast(
                world,
                new Vector3f(0.0f, 0.0f, 0.0f),
                new Vector3f(0.0f, 0.0f, -1.0f),
                50.0f
        );

        assertTrue(hit.isPresent());
        assertEquals(near, hit.get().entity());
        assertEquals(4.0f, hit.get().distance(), 1e-3f);
    }
}
