package dev.artur.ecs;

import dev.artur.core.EngineContext;

/**
 * Custom behavior interface attachable to entities via ScriptComponent.
 */
public interface Behavior {

    default void onStart(Entity entity, EngineContext ctx) {
    }

    default void onUpdate(Entity entity, EngineContext ctx, float dt) {
    }

    default void onFixedUpdate(Entity entity, EngineContext ctx, float fixedDt) {
    }

    default void onDestroy(Entity entity) {
    }
}
