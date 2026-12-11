package dev.artur.scene;

import dev.artur.core.EngineContext;
import dev.artur.ecs.Behavior;
import dev.artur.ecs.Entity;
import dev.artur.ecs.TransformComponent;
import dev.artur.input.InputManager;
import org.joml.Vector3f;

import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;

/**
 * Orbit camera behavior revolving around a target point with zoom and right-drag rotation.
 */
public final class OrbitCameraBehavior implements Behavior {

    private final Vector3f target = new Vector3f(0.0f, 1.0f, 0.0f);
    private float distance = 12.0f;
    private float yawDeg = 35.0f;
    private float pitchDeg = 22.0f;
    private float autoOrbitSpeed = 0.0f;

    public OrbitCameraBehavior setTarget(float x, float y, float z) {
        target.set(x, y, z);
        return this;
    }

    public OrbitCameraBehavior setDistance(float distance) {
        this.distance = Math.max(2.0f, distance);
        return this;
    }

    public OrbitCameraBehavior setAutoOrbitSpeed(float degPerSec) {
        this.autoOrbitSpeed = degPerSec;
        return this;
    }

    @Override
    public void onUpdate(Entity entity, EngineContext ctx, float dt) {
        TransformComponent transform = entity.get(TransformComponent.class);
        if (transform == null) {
            return;
        }
        InputManager input = ctx.getInput();
        if (!ctx.getUi().wantsMouseCapture()) {
            if (input.isMouseDown(GLFW_MOUSE_BUTTON_RIGHT)) {
                yawDeg -= input.getMouseDeltaX() * 0.25f;
                pitchDeg += input.getMouseDeltaY() * 0.25f;
                pitchDeg = Math.max(-80.0f, Math.min(85.0f, pitchDeg));
            } else {
                yawDeg += autoOrbitSpeed * dt;
            }
            float scroll = input.getScrollDelta();
            if (Math.abs(scroll) > 0.001f) {
                distance = Math.max(2.5f, Math.min(45.0f, distance - scroll * 1.2f));
            }
        } else {
            yawDeg += autoOrbitSpeed * dt;
        }

        double yawRad = Math.toRadians(yawDeg);
        double pitchRad = Math.toRadians(pitchDeg);
        float horiz = (float) (distance * Math.cos(pitchRad));
        float x = target.x + (float) (horiz * Math.sin(yawRad));
        float y = target.y + (float) (distance * Math.sin(pitchRad));
        float z = target.z + (float) (horiz * Math.cos(yawRad));

        transform.setPosition(x, y, z);
        transform.lookAt(target);
    }
}
