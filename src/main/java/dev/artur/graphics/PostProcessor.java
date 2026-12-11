package dev.artur.graphics;

import java.nio.ByteBuffer;

import static org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_LINEAR;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_S;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_T;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glClear;
import static org.lwjgl.opengl.GL11.glDeleteTextures;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glGenTextures;
import static org.lwjgl.opengl.GL11.glTexImage2D;
import static org.lwjgl.opengl.GL11.glTexParameteri;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;
import static org.lwjgl.opengl.GL13.GL_TEXTURE0;
import static org.lwjgl.opengl.GL13.GL_TEXTURE1;
import static org.lwjgl.opengl.GL13.glActiveTexture;
import static org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT0;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_RGBA16F;
import static org.lwjgl.opengl.GL30.glBindFramebuffer;
import static org.lwjgl.opengl.GL30.glDeleteFramebuffers;
import static org.lwjgl.opengl.GL30.glFramebufferTexture2D;
import static org.lwjgl.opengl.GL30.glGenFramebuffers;

/**
 * Post-processing pipeline: HDR bright-pass extraction, 2-pass Gaussian bloom ping-pong,
 * ACES Filmic tone mapping, Gamma 2.2 correction, subtle vignette, and FXAA.
 */
public class PostProcessor {

    private Mesh quad;
    private ShaderProgram brightPassShader;
    private ShaderProgram blurShader;
    private ShaderProgram compositeShader;

    private final int[] pingPongFbo = new int[2];
    private final int[] pingPongTex = new int[2];
    private int bloomWidth;
    private int bloomHeight;

    private boolean bloomEnabled = true;
    private float bloomThreshold = 1.0f;
    private float bloomIntensity = 0.35f;
    private float exposure = 1.15f;
    private float vignetteIntensity = 0.22f;
    private boolean fxaaEnabled = false;

    public void init(int width, int height) {
        quad = ProceduralMeshes.createFullscreenQuad();
        brightPassShader = ShaderProgram.fromResources("shaders/post_quad.vert", "shaders/post_bright.frag");
        blurShader = ShaderProgram.fromResources("shaders/post_quad.vert", "shaders/post_blur.frag");
        compositeShader = ShaderProgram.fromResources("shaders/post_quad.vert", "shaders/post_composite.frag");
        createBloomTargets(width, height);
    }

    private void createBloomTargets(int width, int height) {
        bloomWidth = Math.max(1, width / 4);
        bloomHeight = Math.max(1, height / 4);

        for (int i = 0; i < 2; i++) {
            pingPongFbo[i] = glGenFramebuffers();
            pingPongTex[i] = glGenTextures();
            glBindTexture(GL_TEXTURE_2D, pingPongTex[i]);
            glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA16F, bloomWidth, bloomHeight, 0, GL_RGBA, GL_FLOAT, (ByteBuffer) null);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
            glBindFramebuffer(GL_FRAMEBUFFER, pingPongFbo[i]);
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, pingPongTex[i], 0);
        }
        glBindTexture(GL_TEXTURE_2D, 0);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
    }

    public void resize(int width, int height) {
        int newW = Math.max(1, width / 2);
        int newH = Math.max(1, height / 2);
        if (newW == bloomWidth && newH == bloomHeight) {
            return;
        }
        destroyBloomTargets();
        createBloomTargets(width, height);
    }

    public void process(int hdrColorTextureId, int outputWidth, int outputHeight) {
        glDisable(GL_DEPTH_TEST);

        if (bloomEnabled) {
            // 1. Bright-pass extraction into pingPongFbo[0]
            glBindFramebuffer(GL_FRAMEBUFFER, pingPongFbo[0]);
            glViewport(0, 0, bloomWidth, bloomHeight);
            glClear(GL_COLOR_BUFFER_BIT);
            brightPassShader.bind();
            brightPassShader.setUniform("uHdrTex", 0);
            brightPassShader.setUniform("uThreshold", bloomThreshold);
            glActiveTexture(GL_TEXTURE0);
            glBindTexture(GL_TEXTURE_2D, hdrColorTextureId);
            quad.draw();

            // 2. 2-pass Gaussian blur ping-pong (horizontal + vertical)
            blurShader.bind();
            blurShader.setUniform("uImage", 0);
            for (int pass = 0; pass < 4; pass++) {
                boolean horizontal = (pass % 2 == 0);
                int targetIdx = horizontal ? 1 : 0;
                int sourceIdx = horizontal ? 0 : 1;
                glBindFramebuffer(GL_FRAMEBUFFER, pingPongFbo[targetIdx]);
                blurShader.setUniform("uHorizontal", horizontal);
                glActiveTexture(GL_TEXTURE0);
                glBindTexture(GL_TEXTURE_2D, pingPongTex[sourceIdx]);
                quad.draw();
            }
            blurShader.unbind();
        }

        // 3. Composite to default framebuffer
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
        glViewport(0, 0, outputWidth, outputHeight);
        glClear(GL_COLOR_BUFFER_BIT);

        compositeShader.bind();
        compositeShader.setUniform("uHdrTex", 0);
        compositeShader.setUniform("uBloomTex", 1);
        compositeShader.setUniform("uBloomEnabled", bloomEnabled);
        compositeShader.setUniform("uBloomIntensity", bloomIntensity);
        compositeShader.setUniform("uExposure", exposure);
        compositeShader.setUniform("uVignetteIntensity", vignetteIntensity);
        compositeShader.setUniform("uFxaaEnabled", fxaaEnabled);

        glActiveTexture(GL_TEXTURE0);
        glBindTexture(GL_TEXTURE_2D, hdrColorTextureId);
        glActiveTexture(GL_TEXTURE1);
        glBindTexture(GL_TEXTURE_2D, pingPongTex[0]);
        quad.draw();

        compositeShader.unbind();
        glEnable(GL_DEPTH_TEST);
    }

    private void destroyBloomTargets() {
        for (int i = 0; i < 2; i++) {
            if (pingPongFbo[i] != 0) {
                glDeleteFramebuffers(pingPongFbo[i]);
                pingPongFbo[i] = 0;
            }
            if (pingPongTex[i] != 0) {
                glDeleteTextures(pingPongTex[i]);
                pingPongTex[i] = 0;
            }
        }
    }

    public boolean isBloomEnabled() {
        return bloomEnabled;
    }

    public void setBloomEnabled(boolean bloomEnabled) {
        this.bloomEnabled = bloomEnabled;
    }

    public float getBloomThreshold() {
        return bloomThreshold;
    }

    public void setBloomThreshold(float bloomThreshold) {
        this.bloomThreshold = Math.max(0.0f, bloomThreshold);
    }

    public float getBloomIntensity() {
        return bloomIntensity;
    }

    public void setBloomIntensity(float bloomIntensity) {
        this.bloomIntensity = Math.max(0.0f, bloomIntensity);
    }

    public float getExposure() {
        return exposure;
    }

    public void setExposure(float exposure) {
        this.exposure = Math.max(0.05f, exposure);
    }

    public float getVignetteIntensity() {
        return vignetteIntensity;
    }

    public void setVignetteIntensity(float vignetteIntensity) {
        this.vignetteIntensity = Math.max(0.0f, Math.min(1.0f, vignetteIntensity));
    }

    public boolean isFxaaEnabled() {
        return fxaaEnabled;
    }

    public void setFxaaEnabled(boolean fxaaEnabled) {
        this.fxaaEnabled = fxaaEnabled;
    }

    public void destroy() {
        destroyBloomTargets();
        if (brightPassShader != null) brightPassShader.destroy();
        if (blurShader != null) blurShader.destroy();
        if (compositeShader != null) compositeShader.destroy();
        if (quad != null) quad.destroy();
    }
}
