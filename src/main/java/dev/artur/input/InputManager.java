package dev.artur.input;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_LAST;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LAST;
import static org.lwjgl.glfw.GLFW.GLFW_PRESS;
import static org.lwjgl.glfw.GLFW.GLFW_RELEASE;

/**
 * Centralized input manager supporting raw keyboard/mouse polling,
 * text input, action bindings, and virtual axes.
 */
public final class InputManager {

    private record AxisBinding(int positiveKey, int negativeKey) {}

    private final boolean[] keysDown = new boolean[GLFW_KEY_LAST + 1];
    private final boolean[] keysPressed = new boolean[GLFW_KEY_LAST + 1];
    private final boolean[] keysReleased = new boolean[GLFW_KEY_LAST + 1];

    private final boolean[] mouseDown = new boolean[GLFW_MOUSE_BUTTON_LAST + 1];
    private final boolean[] mousePressed = new boolean[GLFW_MOUSE_BUTTON_LAST + 1];
    private final boolean[] mouseReleased = new boolean[GLFW_MOUSE_BUTTON_LAST + 1];

    private final StringBuilder typedChars = new StringBuilder();
    private final Map<String, List<Integer>> actionBindings = new HashMap<>();
    private final Map<String, AxisBinding> axisBindings = new HashMap<>();

    private float mouseX;
    private float mouseY;
    private float lastMouseX;
    private float lastMouseY;
    private float mouseDeltaX;
    private float mouseDeltaY;
    private float scrollDelta;
    private boolean firstMouse = true;
    private boolean cursorLocked;

    public void onKey(int key, int scancode, int action, int mods) {
        if (key < 0 || key > GLFW_KEY_LAST) {
            return;
        }
        if (action == GLFW_PRESS) {
            if (!keysDown[key]) {
                keysPressed[key] = true;
            }
            keysDown[key] = true;
        } else if (action == GLFW_RELEASE) {
            keysDown[key] = false;
            keysReleased[key] = true;
        }
    }

    public void onMouseButton(int button, int action, int mods) {
        if (button < 0 || button > GLFW_MOUSE_BUTTON_LAST) {
            return;
        }
        if (action == GLFW_PRESS) {
            if (!mouseDown[button]) {
                mousePressed[button] = true;
            }
            mouseDown[button] = true;
        } else if (action == GLFW_RELEASE) {
            mouseDown[button] = false;
            mouseReleased[button] = true;
        }
    }

    public void onCursorPos(double x, double y) {
        float fx = (float) x;
        float fy = (float) y;
        if (firstMouse) {
            lastMouseX = fx;
            lastMouseY = fy;
            firstMouse = false;
        }
        mouseDeltaX += fx - lastMouseX;
        mouseDeltaY += fy - lastMouseY;
        lastMouseX = fx;
        lastMouseY = fy;
        mouseX = fx;
        mouseY = fy;
    }

    public void onScroll(double xOffset, double yOffset) {
        scrollDelta += (float) yOffset;
    }

    public void onChar(int codepoint) {
        typedChars.appendCodePoint(codepoint);
    }

    public void endFrame() {
        for (int i = 0; i < keysPressed.length; i++) {
            keysPressed[i] = false;
            keysReleased[i] = false;
        }
        for (int i = 0; i < mousePressed.length; i++) {
            mousePressed[i] = false;
            mouseReleased[i] = false;
        }
        mouseDeltaX = 0.0f;
        mouseDeltaY = 0.0f;
        scrollDelta = 0.0f;
        typedChars.setLength(0);
    }

    public boolean isKeyDown(int key) {
        return key >= 0 && key <= GLFW_KEY_LAST && keysDown[key];
    }

    public boolean isKeyPressed(int key) {
        return key >= 0 && key <= GLFW_KEY_LAST && keysPressed[key];
    }

    public boolean isKeyReleased(int key) {
        return key >= 0 && key <= GLFW_KEY_LAST && keysReleased[key];
    }

    public boolean isMouseDown(int button) {
        return button >= 0 && button <= GLFW_MOUSE_BUTTON_LAST && mouseDown[button];
    }

    public boolean isMousePressed(int button) {
        return button >= 0 && button <= GLFW_MOUSE_BUTTON_LAST && mousePressed[button];
    }

    public boolean isMouseReleased(int button) {
        return button >= 0 && button <= GLFW_MOUSE_BUTTON_LAST && mouseReleased[button];
    }

    public float getMouseX() {
        return mouseX;
    }

    public float getMouseY() {
        return mouseY;
    }

    public float getMouseDeltaX() {
        return mouseDeltaX;
    }

    public float getMouseDeltaY() {
        return mouseDeltaY;
    }

    public float getScrollDelta() {
        return scrollDelta;
    }

    public String consumeTypedChars() {
        if (typedChars.isEmpty()) {
            return "";
        }
        String result = typedChars.toString();
        typedChars.setLength(0);
        return result;
    }

    public boolean isCursorLocked() {
        return cursorLocked;
    }

    public void setCursorLocked(boolean cursorLocked) {
        if (this.cursorLocked != cursorLocked) {
            this.cursorLocked = cursorLocked;
            this.firstMouse = true;
            this.mouseDeltaX = 0.0f;
            this.mouseDeltaY = 0.0f;
        }
    }

    public void bindAction(String actionName, int... keyCodes) {
        List<Integer> list = actionBindings.computeIfAbsent(actionName, k -> new ArrayList<>());
        for (int code : keyCodes) {
            if (!list.contains(code)) {
                list.add(code);
            }
        }
    }

    public boolean isActionDown(String actionName) {
        List<Integer> keys = actionBindings.get(actionName);
        if (keys == null) {
            return false;
        }
        for (int key : keys) {
            if (isKeyDown(key)) {
                return true;
            }
        }
        return false;
    }

    public boolean isActionPressed(String actionName) {
        List<Integer> keys = actionBindings.get(actionName);
        if (keys == null) {
            return false;
        }
        for (int key : keys) {
            if (isKeyPressed(key)) {
                return true;
            }
        }
        return false;
    }

    public void bindAxis(String axisName, int positiveKey, int negativeKey) {
        axisBindings.put(axisName, new AxisBinding(positiveKey, negativeKey));
    }

    public float getAxis(String axisName) {
        AxisBinding binding = axisBindings.get(axisName);
        if (binding == null) {
            return 0.0f;
        }
        float value = 0.0f;
        if (isKeyDown(binding.positiveKey())) {
            value += 1.0f;
        }
        if (isKeyDown(binding.negativeKey())) {
            value -= 1.0f;
        }
        return value;
    }
}
