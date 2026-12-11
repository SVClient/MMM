package dev.artur.core;

/**
 * Frame timing, fixed timestep accumulator, and FPS telemetry.
 */
public final class Time {

    private float deltaTime;
    private float fixedDeltaTime = 1.0f / 60.0f;
    private float totalTime;
    private float timeScale = 1.0f;
    private float alpha;
    private long frameCount;
    private int fps;

    private float fpsTimer;
    private int fpsFrames;

    public void setFixedDeltaTime(float fixedDeltaTime) {
        this.fixedDeltaTime = fixedDeltaTime;
    }

    public void beginFrame(float rawDelta) {
        float clamped = Math.min(rawDelta, 0.1f);
        this.deltaTime = clamped * timeScale;
        this.totalTime += this.deltaTime;
        this.frameCount++;

        fpsTimer += rawDelta;
        fpsFrames++;
        if (fpsTimer >= 0.5f) {
            fps = Math.round(fpsFrames / fpsTimer);
            fpsTimer = 0.0f;
            fpsFrames = 0;
        }
    }

    public void setAlpha(float alpha) {
        this.alpha = alpha;
    }

    public float getDeltaTime() {
        return deltaTime;
    }

    public float getFixedDeltaTime() {
        return fixedDeltaTime;
    }

    public float getTotalTime() {
        return totalTime;
    }

    public float getTimeScale() {
        return timeScale;
    }

    public void setTimeScale(float timeScale) {
        this.timeScale = Math.max(0.0f, timeScale);
    }

    public float getAlpha() {
        return alpha;
    }

    public long getFrameCount() {
        return frameCount;
    }

    public int getFps() {
        return fps;
    }
}
