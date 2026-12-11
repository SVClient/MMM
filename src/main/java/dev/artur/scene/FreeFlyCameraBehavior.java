package dev.artur.scene;

import dev.artur.core.EngineContext;
import dev.artur.ecs.Behavior;
import dev.artur.ecs.Entity;
import dev.artur.ecs.TransformComponent;
import dev.artur.input.InputManager;
import org.joml.Vector3f;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_A;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_D;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_E;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_LEFT_SHIFT;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_Q;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_S;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_W;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;

/**
 * Ready-to-use 6-DOF free-fly camera behavior supporting WASD/QE movement and mouse look.
 */
public final class FreeFlyCameraBehavior implements Behavior {

    private float moveSpeed = 8.0f;
    private float sprintMultiplier = 2.5f;
    private float mouseSensitivity = 0.14f;
    private float yaw = 0.0f;
    private float pitch = -15.0f;
    private boolean requireRightMouseToLook = true;

    public FreeFlyCameraBehavior() {
    }

    public FreeFlyCameraBehavior(float initialYawDeg, float initialPitchDeg) {
        this.yaw = initialYawDeg;
        this.pitch = initialPitchDeg;
    }

    public FreeFlyCameraBehavior setMoveSpeed(float moveSpeed) {
        this.moveSpeed = moveSpeed;
        return this;
    }

    public FreeFlyCameraBehavior setRequireRightMouseToLook(boolean requireRightMouseToLook) {
        this.requireRightMouseToLook = requireRightMouseToLook;
        return this;
    }

    @Override
    public void onStart(Entity entity, EngineContext ctx) {
        TransformComponent transform = entity.get(TransformComponent.class);
        if (transform != null) {
            transform.setEulerDegrees(pitch, yaw, 0.0f);
        }
    }

    @Override
    public void onUpdate(Entity entity, EngineContext ctx, float dt) {
        TransformComponent transform = entity.get(TransformComponent.class);
        if (transform == null) {
            return;
        }
        InputManager input = ctx.getInput();
        boolean uiWantsMouse = ctx.getUi().wantsMouseCapture();
        boolean uiWantsKeys = ctx.getUi().wantsKeyboardCapture();

        boolean lookActive = !requireRightMouseToLook
                ? input.isCursorLocked()
                : (!uiWantsMouse && input.isMouseDown(GLFW_MOUSE_BUTTON_RIGHT));

        if (requireRightMouseToLook) {
            input.setCursorLocked(lookActive);
        }

        if (lookActive) {
            yaw -= input.getMouseDeltaX() * mouseSensitivity;
            pitch -= input.getMouseDeltaY() * mouseSensitivity;
            pitch = Math.max(-89.0f, Math.min(89.0f, pitch));
            transform.setEulerDegrees(pitch, yaw, 0.0f);
        }

        if (uiWantsKeys) {
            return;
        }

        float speed = moveSpeed * (input.isKeyDown(GLFW_KEY_LEFT_SHIFT) ? sprintMultiplier : 1.0f);
        Vector3f forward = transform.forward();
        Vector3f right = transform.right();
        Vector3f move = new Vector3f();

        if (input.isKeyDown(GLFW_KEY_W)) {
            move.add(forward);
        }
        if (input.isKeyDown(GLFW_KEY_S)) {
            move.sub(forward);
        }
        if (input.isKeyDown(GLFW_KEY_D)) {
            move.add(right);
        }
        if (input.isKeyDown(GLFW_KEY_A)) {
            move.sub(right);
        }
        if (input.isKeyDown(GLFW_KEY_E)) {
            move.y += 1.0f;
        }
        if (input.isKeyDown(GLFW_KEY_Q)) {
            move.y -= 1.0f;
        }

        if (move.lengthSquared() > 1e-6f) {
            move.normalize().mul(speed * dt);
            transform.getPosition().add(move);
        }
    }
}
