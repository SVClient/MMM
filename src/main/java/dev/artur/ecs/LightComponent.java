package dev.artur.ecs;

import org.joml.Vector3f;

/**
 * Light source component for directional, point, and spot lighting.
 */
public final class LightComponent implements Component {

    public enum LightType {
        DIRECTIONAL,
        POINT,
        SPOT
    }

    private LightType type = LightType.POINT;
    private final Vector3f color = new Vector3f(1.0f, 1.0f, 1.0f);
    private float intensity = 1.0f;
    private float range = 15.0f;
    private float innerConeAngle = 15.0f;
    private float outerConeAngle = 30.0f;
    private boolean castShadows = true;

    public LightComponent() {
    }

    public LightComponent(LightType type, Vector3f color, float intensity) {
        this.type = type;
        this.color.set(color);
        this.intensity = intensity;
    }

    public LightType getType() {
        return type;
    }

    public LightComponent setType(LightType type) {
        this.type = type;
        return this;
    }

    public Vector3f getColor() {
        return color;
    }

    public LightComponent setColor(float r, float g, float b) {
        this.color.set(r, g, b);
        return this;
    }

    public LightComponent setColor(Vector3f color) {
        this.color.set(color);
        return this;
    }

    public float getIntensity() {
        return intensity;
    }

    public LightComponent setIntensity(float intensity) {
        this.intensity = intensity;
        return this;
    }

    public float getRange() {
        return range;
    }

    public LightComponent setRange(float range) {
        this.range = range;
        return this;
    }

    public float getInnerConeAngle() {
        return innerConeAngle;
    }

    public LightComponent setInnerConeAngle(float innerConeAngle) {
        this.innerConeAngle = innerConeAngle;
        return this;
    }

    public float getOuterConeAngle() {
        return outerConeAngle;
    }

    public LightComponent setOuterConeAngle(float outerConeAngle) {
        this.outerConeAngle = outerConeAngle;
        return this;
    }

    public boolean isCastShadows() {
        return castShadows;
    }

    public LightComponent setCastShadows(boolean castShadows) {
        this.castShadows = castShadows;
        return this;
    }
}
