package dev.artur.physics;

import dev.artur.ecs.Component;
import org.joml.Vector3f;

/**
 * Collision shape component supporting Sphere, AABB Box, and Infinite Plane colliders.
 */
public final class ColliderComponent implements Component {

    public enum ShapeType {
        SPHERE,
        BOX,
        PLANE
    }

    private ShapeType shapeType = ShapeType.BOX;
    private float radius = 0.5f;
    private final Vector3f halfExtents = new Vector3f(0.5f, 0.5f, 0.5f);
    private final Vector3f planeNormal = new Vector3f(0.0f, 1.0f, 0.0f);
    private final Vector3f offset = new Vector3f(0.0f, 0.0f, 0.0f);
    private boolean trigger;

    public static ColliderComponent sphere(float radius) {
        ColliderComponent c = new ColliderComponent();
        c.shapeType = ShapeType.SPHERE;
        c.radius = radius;
        return c;
    }

    public static ColliderComponent box(float hx, float hy, float hz) {
        ColliderComponent c = new ColliderComponent();
        c.shapeType = ShapeType.BOX;
        c.halfExtents.set(hx, hy, hz);
        return c;
    }

    public static ColliderComponent plane(float nx, float ny, float nz) {
        ColliderComponent c = new ColliderComponent();
        c.shapeType = ShapeType.PLANE;
        c.planeNormal.set(nx, ny, nz).normalize();
        return c;
    }

    public ShapeType getShapeType() {
        return shapeType;
    }

    public float getRadius() {
        return radius;
    }

    public ColliderComponent setRadius(float radius) {
        this.radius = radius;
        return this;
    }

    public Vector3f getHalfExtents() {
        return halfExtents;
    }

    public Vector3f getPlaneNormal() {
        return planeNormal;
    }

    public Vector3f getOffset() {
        return offset;
    }

    public ColliderComponent setOffset(float x, float y, float z) {
        this.offset.set(x, y, z);
        return this;
    }

    public boolean isTrigger() {
        return trigger;
    }

    public ColliderComponent setTrigger(boolean trigger) {
        this.trigger = trigger;
        return this;
    }
}
