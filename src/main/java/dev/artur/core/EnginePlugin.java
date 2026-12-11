package dev.artur.core;

/**
 * Plugin contract for extending the engine with custom subsystems and hooks.
 */
public interface EnginePlugin {

    String getName();

    default void onAttach(EngineContext context) {
    }

    default void onUpdate(EngineContext context, float dt) {
    }

    default void onDetach(EngineContext context) {
    }
}
