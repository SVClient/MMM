package dev.artur.physics;

import dev.artur.ecs.Component;
import org.joml.Vector3f;

/**
 * Rigid body dynamics component for velocity, gravity, forces, and restitution.
 */
public final class RigidBodyComponent implements Component {

    private float mass = 1.0f;
    private float restitution = 0.35f;
    private float friction = 0.5f;
    private float linearDamping = 0.04f;
    private boolean useGravity = true;
    private boolean kinematic = false;

    private final Vector3f velocity = new Vector3f();
    private final Vector3f accumulatedForce = new Vector3f();

    public float getMass() {
        return mass;
    }

    public RigidBodyComponent setMass(float mass) {
        this.mass = Math.max(0.001f, mass);
        return this;
    }

    public float getInverseMass() {
        return kinematic ? 0.0f : 1.0f / mass;
    }

    public float getRestitution() {
        return restitution;
    }

    public RigidBodyComponent setRestitution(float restitution) {
        this.restitution = Math.max(0.0f, Math.min(1.0f, restitution));
        return this;
    }

    public float getFriction() {
        return friction;
    }

    public RigidBodyComponent setFriction(float friction) {
        this.friction = Math.max(0.0f, Math.min(1.0f, friction));
        return this;
    }

    public float getLinearDamping() {
        return linearDamping;
    }

    public RigidBodyComponent setLinearDamping(float linearDamping) {
        this.linearDamping = Math.max(0.0f, linearDamping);
        return this;
    }

    public boolean isUseGravity() {
        return useGravity;
    }

    public RigidBodyComponent setUseGravity(boolean useGravity) {
        this.useGravity = useGravity;
        return this;
    }

    public boolean isKinematic() {
        return kinematic;
    }

    public RigidBodyComponent setKinematic(boolean kinematic) {
        this.kinematic = kinematic;
        return this;
    }

    public Vector3f getVelocity() {
        return velocity;
    }

    public RigidBodyComponent setVelocity(float vx, float vy, float vz) {
        this.velocity.set(vx, vy, vz);
        return this;
    }

    public RigidBodyComponent addForce(Vector3f force) {
        accumulatedForce.add(force);
        return this;
    }

    public RigidBodyComponent addImpulse(Vector3f impulse) {
        if (!kinematic) {
            velocity.fma(1.0f / mass, impulse);
        }
        return this;
    }

    Vector3f consumeForce() {
        Vector3f force = new Vector3f(accumulatedForce);
        accumulatedForce.zero();
        return force;
    }
}
