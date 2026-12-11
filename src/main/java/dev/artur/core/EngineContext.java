package dev.artur.core;

import dev.artur.ecs.World;
import dev.artur.graphics.Renderer3D;
import dev.artur.graphics.Window;
import dev.artur.input.InputManager;
import dev.artur.physics.PhysicsWorld;
import dev.artur.scene.SceneManager;
import dev.artur.ui.UiManager;

/**
 * Unified runtime context exposing all core engine subsystems to gameplay code and plugins.
 */
public final class EngineContext {

    private final Engine engine;
    private final EngineConfig config;
    private final Window window;
    private final InputManager input;
    private final World world;
    private final PhysicsWorld physics;
    private final Renderer3D renderer;
    private final UiManager ui;
    private final EventBus events;
    private final ServiceLocator services;
    private final SceneManager scenes;
    private final Time time;

    public EngineContext(
            Engine engine,
            EngineConfig config,
            Window window,
            InputManager input,
            World world,
            PhysicsWorld physics,
            Renderer3D renderer,
            UiManager ui,
            EventBus events,
            ServiceLocator services,
            SceneManager scenes,
            Time time
    ) {
        this.engine = engine;
        this.config = config;
        this.window = window;
        this.input = input;
        this.world = world;
        this.physics = physics;
        this.renderer = renderer;
        this.ui = ui;
        this.events = events;
        this.services = services;
        this.scenes = scenes;
        this.time = time;
    }

    public Engine getEngine() {
        return engine;
    }

    public EngineConfig getConfig() {
        return config;
    }

    public Window getWindow() {
        return window;
    }

    public InputManager getInput() {
        return input;
    }

    public World getWorld() {
        return world;
    }

    public PhysicsWorld getPhysics() {
        return physics;
    }

    public Renderer3D getRenderer() {
        return renderer;
    }

    public UiManager getUi() {
        return ui;
    }

    public EventBus getEvents() {
        return events;
    }

    public ServiceLocator getServices() {
        return services;
    }

    public SceneManager getScenes() {
        return scenes;
    }

    public Time getTime() {
        return time;
    }

    public void quit() {
        engine.stop();
    }
}
