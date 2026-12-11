package dev.artur.graphics;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import static org.lwjgl.opengl.GL11.GL_BACK;
import static org.lwjgl.opengl.GL11.GL_FRONT;
import static org.lwjgl.opengl.GL11.GL_LEQUAL;
import static org.lwjgl.opengl.GL11.GL_LESS;
import static org.lwjgl.opengl.GL11.glCullFace;
import static org.lwjgl.opengl.GL11.glDepthFunc;
import static org.lwjgl.opengl.GL11.glDepthMask;

/**
 * Procedural atmospheric scattering sky dome with Rayleigh/Mie gradient,
 * sun disk, horizon glow, subtle procedural clouds, and night stars when the sun is low,
 * plus procedural sky ambient/reflection approximation colors for PBR IBL.
 */
public class SkyRenderer {

    private ShaderProgram shader;
    private Mesh skyCube;
    private final Vector3f sunDirection = new Vector3f(0.45f, 0.65f, 0.6f).normalize();
    private final Vector3f zenithColor = new Vector3f(0.12f, 0.32f, 0.72f);
    private final Vector3f horizonColor = new Vector3f(0.55f, 0.72f, 0.88f);
    private float sunIntensity = 1.0f;
    private float cloudCoverage = 0.45f;
    private float time = 0.0f;

    public void init() {
        shader = ShaderProgram.fromResources("shaders/sky.vert", "shaders/sky.frag");
        skyCube = ProceduralMeshes.createCube(2.0f);
    }

    public void update(float deltaSeconds) {
        time += deltaSeconds;
    }

    public void render(Matrix4f view, Matrix4f projection, Vector3f sunDir) {
        if (sunDir != null && sunDir.lengthSquared() > 1e-6f) {
            sunDirection.set(sunDir).normalize();
        }
        Matrix4f viewNoTrans = new Matrix4f(view);
        viewNoTrans.m30(0.0f).m31(0.0f).m32(0.0f);

        glDepthFunc(GL_LEQUAL);
        glDepthMask(false);
        glCullFace(GL_FRONT);

        shader.bind();
        shader.setUniform("uViewNoTrans", viewNoTrans);
        shader.setUniform("uProjection", projection);
        shader.setUniform("uSunDir", sunDirection);
        shader.setUniform("uZenithColor", zenithColor);
        shader.setUniform("uHorizonColor", horizonColor);
        shader.setUniform("uTime", time);
        shader.setUniform("uCloudCoverage", cloudCoverage);
        shader.setUniform("uSunIntensity", sunIntensity);

        skyCube.draw();

        shader.unbind();
        glCullFace(GL_BACK);
        glDepthMask(true);
        glDepthFunc(GL_LESS);
    }

    public Vector3f getEffectiveZenithColor() {
        float day = clamp((sunDirection.y + 0.18f) / 0.43f, 0.0f, 1.0f);
        return new Vector3f(0.015f, 0.025f, 0.06f).lerp(zenithColor, day);
    }

    public Vector3f getEffectiveHorizonColor() {
        float day = clamp((sunDirection.y + 0.18f) / 0.43f, 0.0f, 1.0f);
        return new Vector3f(0.04f, 0.06f, 0.12f).lerp(horizonColor, day);
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    public Vector3f getSunDirection() {
        return sunDirection;
    }

    public void setSunDirection(Vector3f sunDirection) {
        if (sunDirection.lengthSquared() > 1e-6f) {
            this.sunDirection.set(sunDirection).normalize();
        }
    }

    public Vector3f getZenithColor() {
        return zenithColor;
    }

    public Vector3f getHorizonColor() {
        return horizonColor;
    }

    public float getSunIntensity() {
        return sunIntensity;
    }

    public void setSunIntensity(float sunIntensity) {
        this.sunIntensity = Math.max(0.0f, sunIntensity);
    }

    public float getCloudCoverage() {
        return cloudCoverage;
    }

    public void setCloudCoverage(float cloudCoverage) {
        this.cloudCoverage = clamp(cloudCoverage, 0.0f, 1.0f);
    }

    public float getTime() {
        return time;
    }

    public void setTime(float time) {
        this.time = time;
    }

    public void destroy() {
        if (shader != null) {
            shader.destroy();
            shader = null;
        }
        if (skyCube != null) {
            skyCube.destroy();
            skyCube = null;
        }
    }
}
