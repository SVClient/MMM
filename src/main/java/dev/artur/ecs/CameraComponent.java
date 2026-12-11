package dev.artur.ecs;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Camera component supporting perspective and orthographic projections.
 */
public final class CameraComponent implements Component {

    public enum ProjectionType {
        PERSPECTIVE,
        ORTHOGRAPHIC
    }

    private ProjectionType projectionType = ProjectionType.PERSPECTIVE;
    private float fovDegrees = 60.0f;
    private float nearPlane = 0.1f;
    private float farPlane = 500.0f;
    private float orthoSize = 10.0f;
    private boolean primary = true;

    public ProjectionType getProjectionType() {
        return projectionType;
    }

    public CameraComponent setProjectionType(ProjectionType projectionType) {
        this.projectionType = projectionType;
        return this;
    }

    public float getFovDegrees() {
        return fovDegrees;
    }

    public CameraComponent setFovDegrees(float fovDegrees) {
        this.fovDegrees = fovDegrees;
        return this;
    }

    public float getNearPlane() {
        return nearPlane;
    }

    public CameraComponent setNearPlane(float nearPlane) {
        this.nearPlane = nearPlane;
        return this;
    }

    public float getFarPlane() {
        return farPlane;
    }

    public CameraComponent setFarPlane(float farPlane) {
        this.farPlane = farPlane;
        return this;
    }

    public float getOrthoSize() {
        return orthoSize;
    }

    public CameraComponent setOrthoSize(float orthoSize) {
        this.orthoSize = orthoSize;
        return this;
    }

    public boolean isPrimary() {
        return primary;
    }

    public CameraComponent setPrimary(boolean primary) {
        this.primary = primary;
        return this;
    }

    public Matrix4f getViewMatrix(TransformComponent transform) {
        Vector3f pos = transform.getWorldPosition();
        Vector3f forward = transform.forward();
        Vector3f up = transform.up();
        Vector3f target = new Vector3f(pos).add(forward);
        return new Matrix4f().lookAt(pos, target, up);
    }

    public Matrix4f getProjectionMatrix(float aspect) {
        float safeAspect = Math.max(aspect, 0.01f);
        if (projectionType == ProjectionType.ORTHOGRAPHIC) {
            float halfH = orthoSize * 0.5f;
            float halfW = halfH * safeAspect;
            return new Matrix4f().ortho(-halfW, halfW, -halfH, halfH, nearPlane, farPlane);
        }
        return new Matrix4f().perspective((float) Math.toRadians(fovDegrees), safeAspect, nearPlane, farPlane);
    }
}
