package dev.artur.scene;

import dev.artur.ecs.Entity;
import dev.artur.ecs.World;

/**
 * Reusable entity factory template for spawning configured objects into a World.
 */
@FunctionalInterface
public interface Prefab {

    Entity instantiate(World world);
}
