package dev.artur.ecs;

/**
 * Ordered ECS system executed by a World during variable and fixed update steps.
 */
public interface GameSystem {

    default int priority() {
        return 0;
    }

    default void onInit(World world) {
    }

    default void onUpdate(World world, float dt) {
    }

    default void onFixedUpdate(World world, float fixedDt) {
    }

    default void onShutdown(World world) {
    }
}
