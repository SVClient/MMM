package dev.artur.graphics;

import dev.artur.ecs.Entity;
import dev.artur.ecs.MeshRendererComponent;
import dev.artur.ecs.TransformComponent;
import dev.artur.ecs.World;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL11.GL_BACK;
import static org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_CULL_FACE;
import static org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_COMPONENT;
import static org.lwjgl.opengl.GL11.GL_FLOAT;
import static org.lwjgl.opengl.GL11.GL_FRONT;
import static org.lwjgl.opengl.GL11.GL_LINEAR;
import static org.lwjgl.opengl.GL11.GL_NONE;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_BORDER_COLOR;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MAG_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_MIN_FILTER;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_S;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_T;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glClear;
import static org.lwjgl.opengl.GL11.glCullFace;
import static org.lwjgl.opengl.GL11.glDeleteTextures;
import static org.lwjgl.opengl.GL11.glDrawBuffer;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glGenTextures;
import static org.lwjgl.opengl.GL11.glReadBuffer;
import static org.lwjgl.opengl.GL11.glTexImage2D;
import static org.lwjgl.opengl.GL11.glTexParameterfv;
import static org.lwjgl.opengl.GL11.glTexParameteri;
import static org.lwjgl.opengl.GL11.glViewport;
import static org.lwjgl.opengl.GL13.GL_CLAMP_TO_BORDER;
import static org.lwjgl.opengl.GL14.GL_DEPTH_COMPONENT24;
import static org.lwjgl.opengl.GL30.GL_DEPTH_ATTACHMENT;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER;
import static org.lwjgl.opengl.GL30.GL_FRAMEBUFFER_COMPLETE;
import static org.lwjgl.opengl.GL30.glFramebufferTexture2D;
import static org.lwjgl.opengl.GL30.glBindFramebuffer;
import static org.lwjgl.opengl.GL30.glCheckFramebufferStatus;
import static org.lwjgl.opengl.GL30.glDeleteFramebuffers;
import static org.lwjgl.opengl.GL30.glGenFramebuffers;

/**
 * 2048x2048 directional shadow map pass with texel-snapped orthographic projection.
 */
public class ShadowMapPass {

    public static final int SHADOW_SIZE = 1024;

    private int fboId;
    private int depthTextureId;
    private ShaderProgram shader;
    private float orthoRange = 22.0f;
    private final Matrix4f lightView = new Matrix4f();
    private final Matrix4f lightProj = new Matrix4f();
    private final Matrix4f lightSpaceMatrix = new Matrix4f();
    private final Matrix4f texelSnap = new Matrix4f();
    private final Matrix4f modelScratch = new Matrix4f();
    private final Vector3f dirScratch = new Vector3f();
    private final Vector3f upScratch = new Vector3f();
    private final Vector3f eyeScratch = new Vector3f();
    private final Vector4f originScratch = new Vector4f();
    private final List<Entity> entityScratch = new ArrayList<>();

    public void init() {
        shader = ShaderProgram.fromResources("shaders/shadow.vert", "shaders/shadow.frag");

        fboId = glGenFramebuffers();
        depthTextureId = glGenTextures();

        glBindTexture(GL_TEXTURE_2D, depthTextureId);
        glTexImage2D(GL_TEXTURE_2D, 0, GL_DEPTH_COMPONENT24, SHADOW_SIZE, SHADOW_SIZE, 0,
                GL_DEPTH_COMPONENT, GL_FLOAT, (ByteBuffer) null);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_BORDER);
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_BORDER);
        glTexParameterfv(GL_TEXTURE_2D, GL_TEXTURE_BORDER_COLOR, new float[]{1.0f, 1.0f, 1.0f, 1.0f});

        glBindFramebuffer(GL_FRAMEBUFFER, fboId);
        glFramebufferTexture2D(GL_FRAMEBUFFER, GL_DEPTH_ATTACHMENT, GL_TEXTURE_2D, depthTextureId, 0);
        glDrawBuffer(GL_NONE);
        glReadBuffer(GL_NONE);

        if (glCheckFramebufferStatus(GL_FRAMEBUFFER) != GL_FRAMEBUFFER_COMPLETE) {
            throw new RuntimeException("ShadowMapPass framebuffer is incomplete!");
        }

        glBindTexture(GL_TEXTURE_2D, 0);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
    }

    public void render(World world, Vector3f lightDir, Vector3f focusPoint) {
        dirScratch.set(lightDir);
        if (dirScratch.lengthSquared() < 1e-6f) {
            dirScratch.set(0.3f, -1.0f, 0.4f);
        }
        dirScratch.normalize();

        if (Math.abs(dirScratch.y) > 0.98f) {
            upScratch.set(0.0f, 0.0f, 1.0f);
        } else {
            upScratch.set(0.0f, 1.0f, 0.0f);
        }
        eyeScratch.set(focusPoint).fma(-60.0f, dirScratch);

        lightView.identity().lookAt(eyeScratch, focusPoint, upScratch);
        lightProj.identity().ortho(-orthoRange, orthoRange, -orthoRange, orthoRange, 1.0f, 160.0f);
        lightProj.mul(lightView, lightSpaceMatrix);

        // Snap shadow origin to texel grid to eliminate shadow shimmering
        originScratch.set(0.0f, 0.0f, 0.0f, 1.0f).mul(lightSpaceMatrix);
        float halfSize = SHADOW_SIZE * 0.5f;
        originScratch.mul(halfSize);
        float roundX = Math.round(originScratch.x) - originScratch.x;
        float roundY = Math.round(originScratch.y) - originScratch.y;
        texelSnap.translation(roundX / halfSize, roundY / halfSize, 0.0f);
        texelSnap.mul(lightSpaceMatrix, lightSpaceMatrix);

        glBindFramebuffer(GL_FRAMEBUFFER, fboId);
        glViewport(0, 0, SHADOW_SIZE, SHADOW_SIZE);
        glClear(GL_DEPTH_BUFFER_BIT);

        glEnable(GL_CULL_FACE);
        glCullFace(GL_FRONT);

        shader.bind();
        shader.setUniform("uLightSpaceMatrix", lightSpaceMatrix);

        world.queryInto(entityScratch, TransformComponent.class, MeshRendererComponent.class);
        for (Entity entity : entityScratch) {
            if (!entity.isActive()) {
                continue;
            }
            MeshRendererComponent renderer = entity.get(MeshRendererComponent.class);
            if (!renderer.isVisible() || !renderer.isCastShadow() || renderer.getMesh() == null) {
                continue;
            }
            TransformComponent transform = entity.get(TransformComponent.class);
            shader.setUniform("uModel", transform.getWorldMatrix(modelScratch));
            renderer.getMesh().draw();
        }

        shader.unbind();
        glCullFace(GL_BACK);
        glBindFramebuffer(GL_FRAMEBUFFER, 0);
    }

    public void setOrthoRange(float orthoRange) {
        this.orthoRange = Math.max(5.0f, orthoRange);
    }

    public float getOrthoRange() {
        return orthoRange;
    }

    public int getDepthTextureId() {
        return depthTextureId;
    }

    public Matrix4f getLightSpaceMatrix() {
        return lightSpaceMatrix;
    }

    public void destroy() {
        if (shader != null) {
            shader.destroy();
            shader = null;
        }
        if (fboId != 0) {
            glDeleteFramebuffers(fboId);
            fboId = 0;
        }
        if (depthTextureId != 0) {
            glDeleteTextures(depthTextureId);
            depthTextureId = 0;
        }
    }
}
