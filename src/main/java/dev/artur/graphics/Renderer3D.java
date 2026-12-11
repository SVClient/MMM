package dev.artur.graphics;

import dev.artur.ecs.CameraComponent;
import dev.artur.ecs.Entity;
import dev.artur.ecs.LightComponent;
import dev.artur.ecs.MeshRendererComponent;
import dev.artur.ecs.TransformComponent;
import dev.artur.ecs.World;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.opengl.GL11.GL_BACK;
import static org.lwjgl.opengl.GL11.GL_COLOR_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_CULL_FACE;
import static org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT;
import static org.lwjgl.opengl.GL11.GL_DEPTH_TEST;
import static org.lwjgl.opengl.GL11.GL_FILL;
import static org.lwjgl.opengl.GL11.GL_FRONT_AND_BACK;
import static org.lwjgl.opengl.GL11.GL_LINE;
import static org.lwjgl.opengl.GL11.GL_TEXTURE_2D;
import static org.lwjgl.opengl.GL11.glBindTexture;
import static org.lwjgl.opengl.GL11.glClear;
import static org.lwjgl.opengl.GL11.glClearColor;
import static org.lwjgl.opengl.GL11.glCullFace;
import static org.lwjgl.opengl.GL11.glDisable;
import static org.lwjgl.opengl.GL11.glEnable;
import static org.lwjgl.opengl.GL11.glPolygonMode;
import static org.lwjgl.opengl.GL13.GL_TEXTURE3;
import static org.lwjgl.opengl.GL13.glActiveTexture;

/**
 * Master 3D PBR Forward+ Renderer orchestrating directional shadow mapping,
 * procedural atmospheric sky & IBL, Cook-Torrance GGX PBR lighting (1 directional +
 * up to 16 point/spot lights), batched 3D debug drawing, and HDR post-processing.
 */
public class Renderer3D {

    public static final int MAX_LOCAL_LIGHTS = 16;

    private static final String[] U_LIGHT_TYPE = new String[MAX_LOCAL_LIGHTS];
    private static final String[] U_LIGHT_POS = new String[MAX_LOCAL_LIGHTS];
    private static final String[] U_LIGHT_DIR = new String[MAX_LOCAL_LIGHTS];
    private static final String[] U_LIGHT_COLOR = new String[MAX_LOCAL_LIGHTS];
    private static final String[] U_LIGHT_INTENSITY = new String[MAX_LOCAL_LIGHTS];
    private static final String[] U_LIGHT_RANGE = new String[MAX_LOCAL_LIGHTS];
    private static final String[] U_LIGHT_INNER_COS = new String[MAX_LOCAL_LIGHTS];
    private static final String[] U_LIGHT_OUTER_COS = new String[MAX_LOCAL_LIGHTS];

    static {
        for (int i = 0; i < MAX_LOCAL_LIGHTS; i++) {
            U_LIGHT_TYPE[i] = "uLightType[" + i + "]";
            U_LIGHT_POS[i] = "uLightPos[" + i + "]";
            U_LIGHT_DIR[i] = "uLightDir[" + i + "]";
            U_LIGHT_COLOR[i] = "uLightColor[" + i + "]";
            U_LIGHT_INTENSITY[i] = "uLightIntensity[" + i + "]";
            U_LIGHT_RANGE[i] = "uLightRange[" + i + "]";
            U_LIGHT_INNER_COS[i] = "uLightInnerCos[" + i + "]";
            U_LIGHT_OUTER_COS[i] = "uLightOuterCos[" + i + "]";
        }
    }

    private ShaderProgram pbrShader;
    private Framebuffer hdrFramebuffer;
    private ShadowMapPass shadowMapPass;
    private SkyRenderer skyRenderer;
    private PostProcessor postProcessor;
    private DebugDraw debugDraw;

    private boolean wireframe = false;
    private boolean shadowsEnabled = true;
    private int renderedMeshCount = 0;

    private final PbrMaterial defaultMaterial = new PbrMaterial();
    private final Matrix4f viewProj = new Matrix4f();
    private final FrustumIntersection frustum = new FrustumIntersection();
    private final List<Entity> lightScratch = new ArrayList<>();
    private final List<Entity> renderableScratch = new ArrayList<>();
    private final Matrix4f modelScratch = new Matrix4f();
    private final Vector3f posScratch = new Vector3f();
    private final Vector3f dirLightDir = new Vector3f();
    private final Vector3f dirLightColor = new Vector3f();
    private final Vector3f sunDir = new Vector3f();
    private final Vector3f focusScratch = new Vector3f();

    public void init(int width, int height) {
        pbrShader = ShaderProgram.fromResources("shaders/pbr.vert", "shaders/pbr.frag");
        hdrFramebuffer = new Framebuffer(width, height, 4);

        shadowMapPass = new ShadowMapPass();
        shadowMapPass.init();

        skyRenderer = new SkyRenderer();
        skyRenderer.init();

        postProcessor = new PostProcessor();
        postProcessor.init(width, height);

        debugDraw = new DebugDraw();
        debugDraw.init();

        glEnable(GL_DEPTH_TEST);
        glEnable(GL_CULL_FACE);
        glCullFace(GL_BACK);
    }

    public void resize(int width, int height) {
        int safeW = Math.max(1, width);
        int safeH = Math.max(1, height);
        hdrFramebuffer.resize(safeW, safeH);
        postProcessor.resize(safeW, safeH);
    }

    public void render(World world, CameraComponent cam, TransformComponent camTransform, int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        resize(width, height);

        float aspect = (float) width / (float) height;
        Matrix4f view = cam.getViewMatrix(camTransform);
        Matrix4f projection = cam.getProjectionMatrix(aspect);
        projection.mul(view, viewProj);
        Vector3f camPos = camTransform.getWorldPosition();

        // Collect lights without per-frame allocations
        boolean hasDirLight = false;
        dirLightDir.set(0.45f, -0.65f, -0.6f).normalize();
        dirLightColor.set(1.0f, 0.96f, 0.9f);
        float dirLightIntensity = 2.5f;
        boolean dirCastShadows = true;

        world.queryInto(lightScratch, TransformComponent.class, LightComponent.class);
        for (Entity entity : lightScratch) {
            if (!entity.isActive()) {
                continue;
            }
            LightComponent lc = entity.get(LightComponent.class);
            if (lc.getType() == LightComponent.LightType.DIRECTIONAL && !hasDirLight) {
                TransformComponent lt = entity.get(TransformComponent.class);
                dirLightDir.set(lt.forward()).normalize();
                dirLightColor.set(lc.getColor());
                dirLightIntensity = lc.getIntensity();
                dirCastShadows = lc.isCastShadows();
                hasDirLight = true;
            }
        }

        // Sync sky sun direction to point toward directional light source
        sunDir.set(dirLightDir).negate().normalize();

        // 1. Shadow pass
        if (shadowsEnabled && hasDirLight && dirCastShadows) {
            focusScratch.set(camTransform.forward()).mul(12.0f).add(camPos);
            focusScratch.y = 0.0f;
            shadowMapPass.render(world, dirLightDir, focusScratch);
        }

        // 2. HDR Scene pass
        hdrFramebuffer.bind();
        glClearColor(0.02f, 0.02f, 0.03f, 1.0f);
        glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);

        if (wireframe) {
            glPolygonMode(GL_FRONT_AND_BACK, GL_LINE);
        }

        pbrShader.bind();
        pbrShader.setUniform("uViewProj", viewProj);
        pbrShader.setUniform("uLightSpaceMatrix", shadowMapPass.getLightSpaceMatrix());
        pbrShader.setUniform("uCamPos", camPos);
        pbrShader.setUniform("uSkyZenithColor", skyRenderer.getEffectiveZenithColor());
        pbrShader.setUniform("uSkyHorizonColor", skyRenderer.getEffectiveHorizonColor());

        pbrShader.setUniform("uHasDirLight", hasDirLight);
        pbrShader.setUniform("uDirLightDir", dirLightDir);
        pbrShader.setUniform("uDirLightColor", dirLightColor);
        pbrShader.setUniform("uDirLightIntensity", dirLightIntensity);
        pbrShader.setUniform("uShadowsEnabled", shadowsEnabled && hasDirLight && dirCastShadows);

        // Bind shadow map on unit 3
        pbrShader.setUniform("uShadowMap", 3);
        glActiveTexture(GL_TEXTURE3);
        glBindTexture(GL_TEXTURE_2D, shadowMapPass.getDepthTextureId());

        // Upload up to 16 local lights (point & spot)
        int localCount = 0;
        for (Entity entity : lightScratch) {
            if (localCount >= MAX_LOCAL_LIGHTS) {
                break;
            }
            if (!entity.isActive()) {
                continue;
            }
            LightComponent lc = entity.get(LightComponent.class);
            if (lc.getType() == LightComponent.LightType.DIRECTIONAL) {
                continue;
            }
            TransformComponent lt = entity.get(TransformComponent.class);
            int typeInt = lc.getType() == LightComponent.LightType.SPOT ? 1 : 0;

            pbrShader.setUniform(U_LIGHT_TYPE[localCount], typeInt);
            pbrShader.setUniform(U_LIGHT_POS[localCount], lt.getWorldPosition(posScratch));
            pbrShader.setUniform(U_LIGHT_DIR[localCount], lt.forward());
            pbrShader.setUniform(U_LIGHT_COLOR[localCount], lc.getColor());
            pbrShader.setUniform(U_LIGHT_INTENSITY[localCount], lc.getIntensity());
            pbrShader.setUniform(U_LIGHT_RANGE[localCount], lc.getRange());
            pbrShader.setUniform(U_LIGHT_INNER_COS[localCount], (float) Math.cos(toRadiansSafe(lc.getInnerConeAngle())));
            pbrShader.setUniform(U_LIGHT_OUTER_COS[localCount], (float) Math.cos(toRadiansSafe(lc.getOuterConeAngle())));
            localCount++;
        }
        pbrShader.setUniform("uNumLights", localCount);

        pbrShader.setUniform("uAlbedoMap", 0);
        pbrShader.setUniform("uNormalMap", 1);
        pbrShader.setUniform("uMetallicRoughnessMap", 2);

        // Draw meshes with frustum culling, zero-alloc transforms, and state caching
        frustum.set(viewProj);
        renderedMeshCount = 0;
        int lastAlbedoId = -1;
        int lastNormalId = -1;
        int lastMrId = -1;
        boolean lastDoubleSided = false;

        world.queryInto(renderableScratch, TransformComponent.class, MeshRendererComponent.class);
        for (Entity entity : renderableScratch) {
            if (!entity.isActive()) {
                continue;
            }
            MeshRendererComponent mr = entity.get(MeshRendererComponent.class);
            if (!mr.isVisible() || mr.getMesh() == null) {
                continue;
            }
            TransformComponent transform = entity.get(TransformComponent.class);
            transform.getWorldPosition(posScratch);
            Vector3f scale = transform.getScale();
            float maxScale = Math.max(Math.abs(scale.x), Math.max(Math.abs(scale.y), Math.abs(scale.z)));
            float boundRadius = mr.getMesh().getBoundingRadius() * maxScale;
            if (boundRadius > 0.0f && !frustum.testSphere(posScratch.x, posScratch.y, posScratch.z, boundRadius)) {
                continue;
            }

            PbrMaterial mat = mr.getMaterial() != null ? mr.getMaterial() : defaultMaterial;

            if (mat.isDoubleSided() != lastDoubleSided) {
                lastDoubleSided = mat.isDoubleSided();
                if (lastDoubleSided) {
                    glDisable(GL_CULL_FACE);
                } else {
                    glEnable(GL_CULL_FACE);
                }
            }

            pbrShader.setUniform("uModel", transform.getWorldMatrix(modelScratch));
            pbrShader.setUniform("uUvScale", mat.getUvScale());
            pbrShader.setUniform("uAlbedo", mat.getAlbedo());
            pbrShader.setUniform("uMetallic", mat.getMetallic());
            pbrShader.setUniform("uRoughness", mat.getRoughness());
            pbrShader.setUniform("uAo", mat.getAo());
            pbrShader.setUniform("uEmissive", mat.getEmissive());
            pbrShader.setUniform("uEmissiveIntensity", mat.getEmissiveIntensity());
            pbrShader.setUniform("uReceiveShadow", mr.isReceiveShadow());

            int albedoId = mat.getAlbedoMap() != null ? mat.getAlbedoMap().getId() : 0;
            int normalId = mat.getNormalMap() != null ? mat.getNormalMap().getId() : 0;
            int mrId = mat.getMetallicRoughnessMap() != null ? mat.getMetallicRoughnessMap().getId() : 0;

            pbrShader.setUniform("uHasAlbedoMap", albedoId != 0);
            pbrShader.setUniform("uHasNormalMap", normalId != 0);
            pbrShader.setUniform("uHasMetallicRoughnessMap", mrId != 0);

            if (albedoId != 0 && albedoId != lastAlbedoId) {
                mat.getAlbedoMap().bind(0);
                lastAlbedoId = albedoId;
            }
            if (normalId != 0 && normalId != lastNormalId) {
                mat.getNormalMap().bind(1);
                lastNormalId = normalId;
            }
            if (mrId != 0 && mrId != lastMrId) {
                mat.getMetallicRoughnessMap().bind(2);
                lastMrId = mrId;
            }

            mr.getMesh().draw();
            renderedMeshCount++;
        }

        glEnable(GL_CULL_FACE);
        pbrShader.unbind();

        if (wireframe) {
            glPolygonMode(GL_FRONT_AND_BACK, GL_FILL);
        }

        // 3. Sky Dome
        skyRenderer.render(view, projection, sunDir);

        // 4. Debug lines
        debugDraw.render(viewProj);

        hdrFramebuffer.resolve();

        // 5. Post-Processing -> Default Framebuffer
        postProcessor.process(hdrFramebuffer.getColorTextureId(), width, height);
    }

    private static float toRadiansSafe(float angle) {
        return angle > 3.2f ? (float) Math.toRadians(angle) : angle;
    }

    public PostProcessor getPostProcessor() {
        return postProcessor;
    }

    public SkyRenderer getSkyRenderer() {
        return skyRenderer;
    }

    public DebugDraw getDebugDraw() {
        return debugDraw;
    }

    public void setWireframe(boolean wireframe) {
        this.wireframe = wireframe;
    }

    public boolean isWireframe() {
        return wireframe;
    }

    public void setShadowsEnabled(boolean shadowsEnabled) {
        this.shadowsEnabled = shadowsEnabled;
    }

    public boolean isShadowsEnabled() {
        return shadowsEnabled;
    }

    public int getRenderedMeshCount() {
        return renderedMeshCount;
    }

    public void destroy() {
        if (pbrShader != null) pbrShader.destroy();
        if (hdrFramebuffer != null) hdrFramebuffer.destroy();
        if (shadowMapPass != null) shadowMapPass.destroy();
        if (skyRenderer != null) skyRenderer.destroy();
        if (postProcessor != null) postProcessor.destroy();
        if (debugDraw != null) debugDraw.destroy();
    }
}
