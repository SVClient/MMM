package dev.artur.core;

/**
 * Immutable-style builder configuration for booting the ArturEngine runtime.
 */
public final class EngineConfig {

    private String title = "ArturEngine";
    private int width = 1280;
    private int height = 720;
    private boolean vsync = false;
    private boolean fullscreen = false;
    private int msaaSamples = 4;
    private float fixedDeltaTime = 1.0f / 60.0f;
    private boolean shadowsEnabled = true;
    private boolean bloomEnabled = true;

    public String getTitle() {
        return title;
    }

    public EngineConfig setTitle(String title) {
        this.title = title;
        return this;
    }

    public int getWidth() {
        return width;
    }

    public EngineConfig setWidth(int width) {
        this.width = Math.max(320, width);
        return this;
    }

    public int getHeight() {
        return height;
    }

    public EngineConfig setHeight(int height) {
        this.height = Math.max(240, height);
        return this;
    }

    public boolean isVsync() {
        return vsync;
    }

    public EngineConfig setVsync(boolean vsync) {
        this.vsync = vsync;
        return this;
    }

    public boolean isFullscreen() {
        return fullscreen;
    }

    public EngineConfig setFullscreen(boolean fullscreen) {
        this.fullscreen = fullscreen;
        return this;
    }

    public int getMsaaSamples() {
        return msaaSamples;
    }

    public EngineConfig setMsaaSamples(int msaaSamples) {
        this.msaaSamples = Math.max(0, msaaSamples);
        return this;
    }

    public float getFixedDeltaTime() {
        return fixedDeltaTime;
    }

    public EngineConfig setFixedDeltaTime(float fixedDeltaTime) {
        this.fixedDeltaTime = Math.max(0.001f, fixedDeltaTime);
        return this;
    }

    public boolean isShadowsEnabled() {
        return shadowsEnabled;
    }

    public EngineConfig setShadowsEnabled(boolean shadowsEnabled) {
        this.shadowsEnabled = shadowsEnabled;
        return this;
    }

    public boolean isBloomEnabled() {
        return bloomEnabled;
    }

    public EngineConfig setBloomEnabled(boolean bloomEnabled) {
        this.bloomEnabled = bloomEnabled;
        return this;
    }
}
