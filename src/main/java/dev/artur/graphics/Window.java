package dev.artur.graphics;

import dev.artur.input.InputManager;
import org.lwjgl.glfw.GLFWErrorCallback;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;

import java.nio.IntBuffer;

import static org.lwjgl.glfw.Callbacks.glfwFreeCallbacks;
import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MAJOR;
import static org.lwjgl.glfw.GLFW.GLFW_CONTEXT_VERSION_MINOR;
import static org.lwjgl.glfw.GLFW.GLFW_CURSOR;
import static org.lwjgl.glfw.GLFW.GLFW_CURSOR_DISABLED;
import static org.lwjgl.glfw.GLFW.GLFW_CURSOR_NORMAL;
import static org.lwjgl.glfw.GLFW.GLFW_FALSE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_CORE_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_FORWARD_COMPAT;
import static org.lwjgl.glfw.GLFW.GLFW_OPENGL_PROFILE;
import static org.lwjgl.glfw.GLFW.GLFW_RAW_MOUSE_MOTION;
import static org.lwjgl.glfw.GLFW.GLFW_RESIZABLE;
import static org.lwjgl.glfw.GLFW.GLFW_SAMPLES;
import static org.lwjgl.glfw.GLFW.GLFW_TRUE;
import static org.lwjgl.glfw.GLFW.GLFW_VISIBLE;
import static org.lwjgl.glfw.GLFW.glfwCreateWindow;
import static org.lwjgl.glfw.GLFW.glfwDestroyWindow;
import static org.lwjgl.glfw.GLFW.glfwGetFramebufferSize;
import static org.lwjgl.glfw.GLFW.glfwGetPrimaryMonitor;
import static org.lwjgl.glfw.GLFW.glfwGetVideoMode;
import static org.lwjgl.glfw.GLFW.glfwInit;
import static org.lwjgl.glfw.GLFW.glfwMakeContextCurrent;
import static org.lwjgl.glfw.GLFW.glfwPollEvents;
import static org.lwjgl.glfw.GLFW.glfwRawMouseMotionSupported;
import static org.lwjgl.glfw.GLFW.glfwSetCharCallback;
import static org.lwjgl.glfw.GLFW.glfwSetCursorPosCallback;
import static org.lwjgl.glfw.GLFW.glfwSetErrorCallback;
import static org.lwjgl.glfw.GLFW.glfwSetFramebufferSizeCallback;
import static org.lwjgl.glfw.GLFW.glfwSetInputMode;
import static org.lwjgl.glfw.GLFW.glfwSetKeyCallback;
import static org.lwjgl.glfw.GLFW.glfwSetMouseButtonCallback;
import static org.lwjgl.glfw.GLFW.glfwSetScrollCallback;
import static org.lwjgl.glfw.GLFW.glfwSetWindowMonitor;
import static org.lwjgl.glfw.GLFW.glfwSetWindowPos;
import static org.lwjgl.glfw.GLFW.glfwSetWindowTitle;
import static org.lwjgl.glfw.GLFW.glfwShowWindow;
import static org.lwjgl.glfw.GLFW.glfwSwapBuffers;
import static org.lwjgl.glfw.GLFW.glfwSwapInterval;
import static org.lwjgl.glfw.GLFW.glfwTerminate;
import static org.lwjgl.glfw.GLFW.glfwWindowHint;
import static org.lwjgl.glfw.GLFW.glfwWindowShouldClose;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.opengl.GL13.GL_MULTISAMPLE;
import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * Manages the GLFW window, OpenGL 3.3 Core context, MSAA, VSync, resize events,
 * and forwards input callbacks to {@link InputManager}.
 */
public class Window {

    private long handle = NULL;
    private int width;
    private int height;
    private int windowedWidth;
    private int windowedHeight;
    private int windowedX = 100;
    private int windowedY = 100;
    private boolean fullscreen;
    private boolean vsync;
    private boolean resized;
    private boolean cursorLocked;
    private GLFWErrorCallback errorCallback;

    public void init(String title, int width, int height, boolean vsync, int msaa, InputManager input) {
        init(title, width, height, false, vsync, msaa, input);
    }

    public void init(
            String title, int width, int height, boolean fullscreen,
            boolean vsync, int msaa, InputManager input
    ) {
        this.windowedWidth = Math.max(1, width);
        this.windowedHeight = Math.max(1, height);
        this.width = this.windowedWidth;
        this.height = this.windowedHeight;
        this.fullscreen = fullscreen;
        this.vsync = vsync;

        errorCallback = GLFWErrorCallback.createPrint(System.err);
        errorCallback.set();

        if (!glfwInit()) {
            throw new IllegalStateException("Unable to initialize GLFW");
        }

        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);
        glfwWindowHint(GLFW_OPENGL_FORWARD_COMPAT, GLFW_TRUE);
        if (msaa > 1) {
            glfwWindowHint(GLFW_SAMPLES, msaa);
        }

        long monitor = glfwGetPrimaryMonitor();
        GLFWVidMode vidMode = monitor != NULL ? glfwGetVideoMode(monitor) : null;
        if (fullscreen && vidMode != null) {
            this.width = vidMode.width();
            this.height = vidMode.height();
            handle = glfwCreateWindow(this.width, this.height, title, monitor, NULL);
        } else {
            handle = glfwCreateWindow(this.width, this.height, title, NULL, NULL);
        }
        if (handle == NULL) {
            glfwTerminate();
            throw new RuntimeException("Failed to create the GLFW window");
        }

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer pWidth = stack.mallocInt(1);
            IntBuffer pHeight = stack.mallocInt(1);
            glfwGetFramebufferSize(handle, pWidth, pHeight);
            if (pWidth.get(0) > 0 && pHeight.get(0) > 0) {
                this.width = pWidth.get(0);
                this.height = pHeight.get(0);
            }

            if (!fullscreen && vidMode != null) {
                windowedX = (vidMode.width() - this.windowedWidth) / 2;
                windowedY = (vidMode.height() - this.windowedHeight) / 2;
                glfwSetWindowPos(handle, windowedX, windowedY);
            }
        }

        glfwMakeContextCurrent(handle);
        glfwSwapInterval(vsync ? 1 : 0);
        GL.createCapabilities();

        if (msaa > 1) {
            glEnable(GL_MULTISAMPLE);
        }

        glViewport(0, 0, this.width, this.height);

        glfwSetFramebufferSizeCallback(handle, (win, w, h) -> {
            if (w > 0 && h > 0) {
                this.width = w;
                this.height = h;
                this.resized = true;
                glViewport(0, 0, w, h);
            }
        });

        if (input != null) {
            glfwSetKeyCallback(handle, (win, key, scancode, action, mods) ->
                    input.onKey(key, scancode, action, mods));
            glfwSetMouseButtonCallback(handle, (win, button, action, mods) ->
                    input.onMouseButton(button, action, mods));
            glfwSetCursorPosCallback(handle, (win, xpos, ypos) ->
                    input.onCursorPos(xpos, ypos));
            glfwSetScrollCallback(handle, (win, xoffset, yoffset) ->
                    input.onScroll(xoffset, yoffset));
            glfwSetCharCallback(handle, (win, codepoint) ->
                    input.onChar(codepoint));
        }

        glfwShowWindow(handle);
    }

    public boolean shouldClose() {
        return handle != NULL && glfwWindowShouldClose(handle);
    }

    public void swapBuffers() {
        if (handle != NULL) {
            glfwSwapBuffers(handle);
        }
    }

    public void pollEvents() {
        glfwPollEvents();
    }

    public void setCursorLocked(boolean locked) {
        this.cursorLocked = locked;
        if (handle == NULL) {
            return;
        }
        glfwSetInputMode(handle, GLFW_CURSOR, locked ? GLFW_CURSOR_DISABLED : GLFW_CURSOR_NORMAL);
        if (glfwRawMouseMotionSupported()) {
            glfwSetInputMode(handle, GLFW_RAW_MOUSE_MOTION, locked ? GLFW_TRUE : GLFW_FALSE);
        }
    }

    public boolean isCursorLocked() {
        return cursorLocked;
    }

    public void setVsync(boolean vsync) {
        this.vsync = vsync;
        if (handle != NULL) {
            glfwSwapInterval(vsync ? 1 : 0);
        }
    }

    public boolean isVsync() {
        return vsync;
    }

    public boolean isFullscreen() {
        return fullscreen;
    }

    public void toggleFullscreen() {
        setFullscreen(!fullscreen);
    }

    public void setFullscreen(boolean enable) {
        if (this.fullscreen == enable || handle == NULL) {
            return;
        }
        long monitor = glfwGetPrimaryMonitor();
        GLFWVidMode vidMode = monitor != NULL ? glfwGetVideoMode(monitor) : null;
        if (enable && vidMode != null) {
            windowedWidth = width;
            windowedHeight = height;
            glfwSetWindowMonitor(handle, monitor, 0, 0, vidMode.width(), vidMode.height(), vidMode.refreshRate());
            this.fullscreen = true;
        } else {
            glfwSetWindowMonitor(handle, NULL, windowedX, windowedY, windowedWidth, windowedHeight, 0);
            this.fullscreen = false;
        }
        glfwSwapInterval(vsync ? 1 : 0);
    }

    public void setTitle(String title) {
        if (handle != NULL) {
            glfwSetWindowTitle(handle, title);
        }
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public float getAspect() {
        return height > 0 ? (float) width / (float) height : 1.0f;
    }

    public boolean wasResized() {
        return resized;
    }

    public void clearResized() {
        resized = false;
    }

    public long getHandle() {
        return handle;
    }

    public void destroy() {
        if (handle != NULL) {
            glfwFreeCallbacks(handle);
            glfwDestroyWindow(handle);
            handle = NULL;
        }
        glfwTerminate();
        if (errorCallback != null) {
            errorCallback.free();
            errorCallback = null;
        }
    }
}
