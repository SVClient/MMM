package dev.artur.core;

/**
 * Main user application contract for games built on ArturEngine.
 */
public interface Application {

    default void onInit(EngineContext context) {
    }

    default void onUpdate(EngineContext context, float dt) {
    }

    default void onFixedUpdate(EngineContext context, float fixedDt) {
    }

    default void onRender(EngineContext context) {
    }

    default void onUi(EngineContext context) {
    }

    default void onShutdown(EngineContext context) {
    }
}
