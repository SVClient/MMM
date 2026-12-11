package dev.artur.graphics;

import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/**
 * Physically Based Rendering (PBR) metallic-roughness material definition
 * with fluent setters.
 */
public class PbrMaterial {

    private final Vector4f albedo = new Vector4f(1.0f, 1.0f, 1.0f, 1.0f);
    private float metallic = 0.0f;
    private float roughness = 0.5f;
    private float ao = 1.0f;
    private final Vector3f emissive = new Vector3f(0.0f, 0.0f, 0.0f);
    private float emissiveIntensity = 1.0f;
    private Texture2D albedoMap;
    private Texture2D normalMap;
    private Texture2D metallicRoughnessMap;
    private final Vector2f uvScale = new Vector2f(1.0f, 1.0f);
    private boolean doubleSided = false;

    public PbrMaterial() {
    }

    public PbrMaterial setAlbedo(Vector4f albedo) {
        this.albedo.set(albedo);
        return this;
    }

    public PbrMaterial setAlbedo(float r, float g, float b, float a) {
        this.albedo.set(r, g, b, a);
        return this;
    }

    public PbrMaterial setAlbedo(float r, float g, float b) {
        this.albedo.set(r, g, b, 1.0f);
        return this;
    }

    public PbrMaterial setMetallic(float metallic) {
        this.metallic = Math.max(0.0f, Math.min(1.0f, metallic));
        return this;
    }

    public PbrMaterial setRoughness(float roughness) {
        this.roughness = Math.max(0.04f, Math.min(1.0f, roughness));
        return this;
    }

    public PbrMaterial setAo(float ao) {
        this.ao = Math.max(0.0f, Math.min(1.0f, ao));
        return this;
    }

    public PbrMaterial setEmissive(Vector3f emissive) {
        this.emissive.set(emissive);
        return this;
    }

    public PbrMaterial setEmissive(float r, float g, float b) {
        this.emissive.set(r, g, b);
        return this;
    }

    public PbrMaterial setEmissiveIntensity(float emissiveIntensity) {
        this.emissiveIntensity = Math.max(0.0f, emissiveIntensity);
        return this;
    }

    public PbrMaterial setAlbedoMap(Texture2D albedoMap) {
        this.albedoMap = albedoMap;
        return this;
    }

    public PbrMaterial setNormalMap(Texture2D normalMap) {
        this.normalMap = normalMap;
        return this;
    }

    public PbrMaterial setMetallicRoughnessMap(Texture2D metallicRoughnessMap) {
        this.metallicRoughnessMap = metallicRoughnessMap;
        return this;
    }

    public PbrMaterial setUvScale(Vector2f uvScale) {
        this.uvScale.set(uvScale);
        return this;
    }

    public PbrMaterial setUvScale(float u, float v) {
        this.uvScale.set(u, v);
        return this;
    }

    public PbrMaterial setDoubleSided(boolean doubleSided) {
        this.doubleSided = doubleSided;
        return this;
    }

    public Vector4f getAlbedo() {
        return albedo;
    }

    public float getMetallic() {
        return metallic;
    }

    public float getRoughness() {
        return roughness;
    }

    public float getAo() {
        return ao;
    }

    public Vector3f getEmissive() {
        return emissive;
    }

    public float getEmissiveIntensity() {
        return emissiveIntensity;
    }

    public Texture2D getAlbedoMap() {
        return albedoMap;
    }

    public Texture2D getNormalMap() {
        return normalMap;
    }

    public Texture2D getMetallicRoughnessMap() {
        return metallicRoughnessMap;
    }

    public Vector2f getUvScale() {
        return uvScale;
    }

    public boolean isDoubleSided() {
        return doubleSided;
    }
}
