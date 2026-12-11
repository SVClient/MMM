package dev.artur.core;

import dev.artur.ecs.CameraComponent;
import dev.artur.ecs.Entity;
import dev.artur.ecs.ScriptSystem;
import dev.artur.ecs.TransformComponent;
import dev.artur.ecs.World;
import dev.artur.graphics.Renderer3D;
import dev.artur.graphics.Window;
import dev.artur.input.InputManager;
import dev.artur.physics.PhysicsWorld;
import dev.artur.scene.SceneManager;
import dev.artur.ui.UiManager;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.glfw.GLFW.glfwGetTime;

/**
 * Core engine orchestrator managing windowing, fixed-step physics, ECS, 3D PBR rendering, and UI.
 */
public final class Engine {

    private final EngineConfig config;
    private final Application application;
    private final List<EnginePlugin> plugins = new ArrayList<>();

    private Window window;
    private InputManager input;
    private World world;
    private PhysicsWorld physics;
    private Renderer3D renderer;
    private UiManager ui;
    private EventBus events;
    private ServiceLocator services;
    private SceneManager scenes;
    private Time time;
    private EngineContext context;

    private boolean running;

    public Engine(EngineConfig config, Application application) {
        this.config = config;
        this.application = application;
    }

    public Engine addPlugin(EnginePlugin plugin) {
        plugins.add(plugin);
        return this;
    }

    public void run() {
        init();
        loop();
        shutdown();
    }

    public void stop() {
        running = false;
    }

    private void init() {
        time = new Time();
        time.setFixedDeltaTime(config.getFixedDeltaTime());

        input = new InputManager();
        window = new Window();
        window.init(
            config.getTitle(),
            config.getWidth(),
            config.getHeight(),
            config.isFullscreen(),
            config.isVsync(),
            config.getMsaaSamples(),
            input
        );

        world = new World();
        physics = new PhysicsWorld();
        renderer = new Renderer3D();
        renderer.init(window.getWidth(), window.getHeight());
        renderer.setShadowsEnabled(config.isShadowsEnabled());
        renderer.getPostProcessor().setBloomEnabled(config.isBloomEnabled());

        ui = new UiManager();
        ui.init(window.getWidth(), window.getHeight());

        events = new EventBus();
        services = new ServiceLocator();
        scenes = new SceneManager();

        context = new EngineContext(
            this, config, window, input, world, physics, renderer, ui, events, services, scenes, time
        );
        scenes.attachContext(context);
        world.addSystem(new ScriptSystem(context));

        for (EnginePlugin plugin : plugins) {
            plugin.onAttach(context);
        }

        application.onInit(context);
        world.init();
        running = true;
    }

    private void loop() {
        double lastTime = glfwGetTime();
        float accumulator = 0.0f;
        float fixedDt = config.getFixedDeltaTime();

        while (running && !window.shouldClose()) {
            double now = glfwGetTime();
            float rawDelta = (float) (now - lastTime);
            lastTime = now;

            time.beginFrame(rawDelta);
            float dt = time.getDeltaTime();
            accumulator += dt;

            window.pollEvents();
            window.setCursorLocked(input.isCursorLocked());

            if (window.wasResized()) {
                renderer.resize(window.getWidth(), window.getHeight());
                window.clearResized();
            }

            ui.update(input, dt, window.getWidth(), window.getHeight());
            application.onUpdate(context, dt);
            scenes.update(dt);
            for (EnginePlugin plugin : plugins) {
                plugin.onUpdate(context, dt);
            }
            world.update(dt);

            int subSteps = 0;
            while (accumulator >= fixedDt && subSteps < 6) {
                physics.step(world, fixedDt);
                application.onFixedUpdate(context, fixedDt);
                scenes.fixedUpdate(fixedDt);
                world.fixedUpdate(fixedDt);
                accumulator -= fixedDt;
                subSteps++;
            }
            time.setAlpha(accumulator / fixedDt);

            CameraPair activeCamera = findPrimaryCamera();
            if (activeCamera != null) {
                renderer.render(
                    world,
                    activeCamera.camera(),
                    activeCamera.transform(),
                    window.getWidth(),
                    window.getHeight()
                );
            }

            application.onRender(context);
            application.onUi(context);
            ui.render(window.getWidth(), window.getHeight());

            window.swapBuffers();
            input.endFrame();
        }
    }

    private CameraPair findPrimaryCamera() {
        CameraPair fallback = null;
        for (Entity entity : world.query(CameraComponent.class, TransformComponent.class)) {
            CameraComponent cam = entity.get(CameraComponent.class);
            TransformComponent transform = entity.get(TransformComponent.class);
            if (cam.isPrimary()) {
                return new CameraPair(cam, transform);
            }
            if (fallback == null) {
                fallback = new CameraPair(cam, transform);
            }
        }
        return fallback;
    }

    private void shutdown() {
        application.onShutdown(context);
        for (EnginePlugin plugin : plugins) {
            plugin.onDetach(context);
        }
        world.clear();
        ui.destroy();
        renderer.destroy();
        window.destroy();
        events.clear();
    }

    private record CameraPair(CameraComponent camera, TransformComponent transform) {}
}
