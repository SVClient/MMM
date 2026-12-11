package dev.artur.scene;

import dev.artur.core.EngineContext;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages named scenes and transitions cleanly between active worlds.
 */
public final class SceneManager {

    private final Map<String, Scene> scenes = new HashMap<>();
    private Scene activeScene;
    private EngineContext context;

    public void attachContext(EngineContext context) {
        this.context = context;
    }

    public SceneManager register(Scene scene) {
        scenes.put(scene.getName(), scene);
        return this;
    }

    public void loadScene(String name) {
        Scene next = scenes.get(name);
        if (next == null) {
            throw new IllegalArgumentException("Unknown scene: " + name);
        }
        if (activeScene != null && context != null) {
            activeScene.onExit(context);
            context.getWorld().clear();
        }
        activeScene = next;
        if (context != null) {
            activeScene.onEnter(context);
        }
    }

    public Scene getActiveScene() {
        return activeScene;
    }

    public void update(float dt) {
        if (activeScene != null && context != null) {
            activeScene.onUpdate(context, dt);
        }
    }

    public void fixedUpdate(float fixedDt) {
        if (activeScene != null && context != null) {
            activeScene.onFixedUpdate(context, fixedDt);
        }
    }
}
