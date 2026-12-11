package dev.artur.scene;

import dev.artur.core.EngineContext;

/**
 * Modular game scene lifecycle interface for multi-level or multi-mode games.
 */
public interface Scene {

    String getName();

    default void onEnter(EngineContext context) {
    }

    default void onUpdate(EngineContext context, float dt) {
    }

    default void onFixedUpdate(EngineContext context, float fixedDt) {
    }

    default void onExit(EngineContext context) {
    }
}
