package dev.artur.ecs;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Spatial transform component with hierarchical parent-child support.
 */
public final class TransformComponent implements Component {

    private final Vector3f position = new Vector3f(0.0f, 0.0f, 0.0f);
    private final Quaternionf rotation = new Quaternionf();
    private final Vector3f scale = new Vector3f(1.0f, 1.0f, 1.0f);

    private Entity parent;
    private final List<Entity> children = new ArrayList<>();

    public TransformComponent() {
    }

    public TransformComponent(float x, float y, float z) {
        this.position.set(x, y, z);
    }

    public TransformComponent(Vector3f position) {
        this.position.set(position);
    }

    public Vector3f getPosition() {
        return position;
    }

    public TransformComponent setPosition(float x, float y, float z) {
        position.set(x, y, z);
        return this;
    }

    public TransformComponent setPosition(Vector3f pos) {
        position.set(pos);
        return this;
    }

    public TransformComponent translate(float dx, float dy, float dz) {
        position.add(dx, dy, dz);
        return this;
    }

    public Quaternionf getRotation() {
        return rotation;
    }

    public TransformComponent setRotation(Quaternionf rot) {
        rotation.set(rot);
        return this;
    }

    public TransformComponent setEulerAngles(float pitchRad, float yawRad, float rollRad) {
        rotation.identity().rotateYXZ(yawRad, pitchRad, rollRad);
        return this;
    }

    public TransformComponent setEulerDegrees(float pitchDeg, float yawDeg, float rollDeg) {
        return setEulerAngles(
            (float) Math.toRadians(pitchDeg),
            (float) Math.toRadians(yawDeg),
            (float) Math.toRadians(rollDeg)
        );
    }

    public TransformComponent rotateY(float angleRad) {
        rotation.rotateY(angleRad);
        return this;
    }

    public TransformComponent rotateLocal(float pitchRad, float yawRad, float rollRad) {
        rotation.rotateYXZ(yawRad, pitchRad, rollRad);
        return this;
    }

    public Vector3f getScale() {
        return scale;
    }

    public TransformComponent setScale(float uniformScale) {
        scale.set(uniformScale, uniformScale, uniformScale);
        return this;
    }

    public TransformComponent setScale(float sx, float sy, float sz) {
        scale.set(sx, sy, sz);
        return this;
    }

    public Entity getParent() {
        return parent;
    }

    public TransformComponent setParent(Entity newParent, Entity self) {
        if (this.parent != null && this.parent.has(TransformComponent.class)) {
            this.parent.get(TransformComponent.class).children.remove(self);
        }
        this.parent = newParent;
        if (newParent != null && newParent.has(TransformComponent.class)) {
            List<Entity> parentChildren = newParent.get(TransformComponent.class).children;
            if (!parentChildren.contains(self)) {
                parentChildren.add(self);
            }
        }
        return this;
    }

    public List<Entity> getChildren() {
        return Collections.unmodifiableList(children);
    }

    public Matrix4f getLocalMatrix() {
        return new Matrix4f().translationRotateScale(position, rotation, scale);
    }

    public Matrix4f getWorldMatrix() {
        return getWorldMatrix(new Matrix4f());
    }

    public Matrix4f getWorldMatrix(Matrix4f dest) {
        dest.translationRotateScale(position, rotation, scale);
        if (parent != null && parent.isActive() && parent.has(TransformComponent.class)) {
            Matrix4f parentWorld = parent.get(TransformComponent.class).getWorldMatrix(new Matrix4f());
            return parentWorld.mul(dest, dest);
        }
        return dest;
    }

    public Vector3f getWorldPosition() {
        return getWorldPosition(new Vector3f());
    }

    public Vector3f getWorldPosition(Vector3f dest) {
        if (parent == null) {
            return dest.set(position);
        }
        return getWorldMatrix(new Matrix4f()).getTranslation(dest);
    }

    public Vector3f forward() {
        return rotation.transform(new Vector3f(0.0f, 0.0f, -1.0f)).normalize();
    }

    public Vector3f right() {
        return rotation.transform(new Vector3f(1.0f, 0.0f, 0.0f)).normalize();
    }

    public Vector3f up() {
        return rotation.transform(new Vector3f(0.0f, 1.0f, 0.0f)).normalize();
    }

    public TransformComponent lookAt(Vector3f target) {
        Vector3f dir = new Vector3f(target).sub(position);
        if (dir.lengthSquared() > 1e-6f) {
            dir.normalize();
            rotation.identity().lookAlong(dir, new Vector3f(0.0f, 1.0f, 0.0f)).invert();
        }
        return this;
    }
}
