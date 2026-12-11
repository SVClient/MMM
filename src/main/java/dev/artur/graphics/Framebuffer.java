package dev.artur.graphics;

import java.nio.ByteBuffer;

import static org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_LINEAR;
import static org.lwjgl.opengl.GL11.GL_NEAREST;
import static org.lwjgl.opengl.GL11.GL_RGBA;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_S;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_T;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glDeleteTextures;
import static org.lwjgl.opengl.GL11.glGenTextures;
import static org.lwjgl.opengl.GL11.glTexImage2D;
import static org.lwjgl.opengl.GL11.glTexParameteri;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE;
import static org.lwjgl.opengl.GL30.GL_COLOR_ATTACHMENT0;
import static org.lwjgl.opengl.GL30.GL_DEPTH24_STENCIL8;
import static org.lwjgl.opengl.GL30.GL_DEPTH_STENCIL_ATTACHMENT;
import static org.lwjgl.opengl.GL30.GL_DRAW_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER_COMPLETE;
import static org.lwjgl.opengl.GL30.GL_READ_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_RENDERBUFFER;
import static org.lwjgl.opengl.GL30.GL_RGBA16F;
import static org.lwjgl.opengl.GL30.glBindFramebuffer;
import static org.lwjgl.opengl.GL30.glBindRenderbuffer;
import static org.lwjgl.opengl.GL30.glBlitFramebuffer;
import static org.lwjgl.opengl.GL30.glCheckFramebufferStatus;
import static org.lwjgl.opengl.GL30.glDeleteFramebuffers;
import static org.lwjgl.opengl.GL30.glDeleteRenderbuffers;
import static org.lwjgl.opengl.GL30.glFramebufferRenderbuffer;
import static org.lwjgl.opengl.GL30.glFramebufferTexture2D;
import static org.lwjgl.opengl.GL30.glGenFramebuffers;
import static org.lwjgl.opengl.GL30.glGenRenderbuffers;
import static org.lwjgl.opengl.GL30.glRenderbufferStorage;
import static org.lwjgl.opengl.GL30.glRenderbufferStorageMultisample;
import static org.lwjgl.opengl.GL32.GL_TEXTURE_2D_MULTISAMPLE;
import static org.lwjgl.opengl.GL32.glTexImage2DMultisample;

/**
 * HDR floating-point framebuffer ({@code GL_RGBA16F}) with optional 4x MSAA
 * multisample render target and fast resolve blit into a sampleable texture.
 */
public class Framebuffer {

    private final int samples;
    private int msaaFboId;
    private int msaaColorTexId;
    private int msaaDepthRboId;

    private int resolveFboId;
    private int colorTextureId;

    private int width;
    private int height;

    public Framebuffer(int width, int height) {
        this(width, height, 4);
    }

    public Framebuffer(int width, int height, int samples) {
        this.samples = Math.max(1, samples);
        create(Math.max(1, width), Math.max(1, height));
    }

    private void create(int width, int height) {
        this.width = width;
        this.height = height;

        // Resolve (single-sampled HDR texture for post-processing)
        resolveFboId = glGenFramebuffers();
        glBindFramebuffer(GL_FRAMEBUFFER, resolveFboId);

        colorTextureId = glGenTextures();
        glBindTexture(GL_TEXTURE_2D, colorTextureId);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_RGBA16F, width, height, 0, GL_RGBA, GL_FLOAT, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, colorTextureId, 0);

        if (samples <= 1) {
            msaaDepthRboId = glGenRenderbuffers();
            glBindRenderbuffer(GL_RENDERBUFFER, msaaDepthRboId);
            glRenderbufferStorage(GL_RENDERBUFFER, GL_DEPTH24_STENCIL8, width, height);
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER, msaaDepthRboId);
        }

        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) {
            throw new RuntimeException("HDR Resolve Framebuffer is incomplete!");
        }

        if (samples > 1) {
            msaaFboId = glGenFramebuffers();
            glBindFramebuffer(GL_FRAMEBUFFER, msaaFboId);

            msaaColorTexId = glGenTextures();
            glBindTexture(GL_TEXTURE_2D_MULTISAMPLE, msaaColorTexId);
            glTexImage2DMultisample(GL_TEXTURE_2D_MULTISAMPLE, samples, GL_RGBA16F, width, height, true);
            glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D_MULTISAMPLE, msaaColorTexId, 0);

            msaaDepthRboId = glGenRenderbuffers();
            glBindRenderbuffer(GL_RENDERBUFFER, msaaDepthRboId);
            glRenderbufferStorageMultisample(GL_RENDERBUFFER, samples, GL_DEPTH24_STENCIL8, width, height);
            glFramebufferRenderbuffer(GL_FRAMEBUFFER, GL_DEPTH_STENCIL_ATTACHMENT, GL_RENDERBUFFER, msaaDepthRboId);

            if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) {
                throw new RuntimeException("HDR MSAA Framebuffer is incomplete!");
            }
            glBindTexture(GL_TEXTURE_2D_MULTISAMPLE, 0);
        }

        glBindTexture(GL_TEXTURE_2D, 0);
        glBindRenderbuffer(GL_RENDERBUFFER, 0);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
    }

    public void resize(int width, int height) {
        int safeW = Math.max(1, width);
        int safeH = Math.max(1, height);
        if (safeW == this.width && safeH == this.height) {
            return;
        }
        destroy();
        create(safeW, safeH);
    }

    public void bind() {
        glBindFramebuffer(GL_FRAMEBUFFER, samples > 1 ? msaaFboId : resolveFboId);
        glViewport(0, 0, width, height);
    }

    public void resolve() {
        if (samples > 1) {
            glBindFramebuffer(GL_READ_FRAMEBUFFER, msaaFboId);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER, resolveFboId);
            glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, GL_COLOR_BUFFER_BIT, GL_NEAREST);
        }
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
    }

    public void unbind() {
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
    }

    public int getColorTextureId() {
        return colorTextureId;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public void destroy() {
        if (msaaFboId != 0) {
            glDeleteFramebuffers(msaaFboId);
            msaaFboId = 0;
        }
        if (msaaColorTexId != 0) {
            glDeleteTextures(msaaColorTexId);
            msaaColorTexId = 0;
        }
        if (resolveFboId != 0) {
            glDeleteFramebuffers(resolveFboId);
            resolveFboId = 0;
        }
        if (colorTextureId != 0) {
            glDeleteTextures(colorTextureId);
            colorTextureId = 0;
        }
        if (msaaDepthRboId != 0) {
            glDeleteRenderbuffers(msaaDepthRboId);
            msaaDepthRboId = 0;
        }
    }
}
