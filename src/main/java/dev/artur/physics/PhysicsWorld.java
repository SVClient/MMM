package dev.artur.physics;

import dev.artur.ecs.Entity;
import dev.artur.ecs.TransformComponent;
import dev.artur.ecs.World;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lightweight 3D physics solver supporting rigid-body integration,
 * sphere/box/plane collisions, and raycasting.
 */
public final class PhysicsWorld {

    private final Vector3f gravity = new Vector3f(0.0f, -9.81f, 0.0f);
    private final List<Entity> bodyScratch = new ArrayList<>();
    private final List<Entity> colliderScratch = new ArrayList<>();

    public Vector3f getGravity() {
        return gravity;
    }

    public void setGravity(float x, float y, float z) {
        gravity.set(x, y, z);
    }

    public void step(World world, float fixedDt) {
        world.queryInto(bodyScratch, TransformComponent.class, RigidBodyComponent.class);
        for (Entity entity : bodyScratch) {
            TransformComponent transform = entity.get(TransformComponent.class);
            RigidBodyComponent rb = entity.get(RigidBodyComponent.class);
            if (rb.isKinematic()) {
                continue;
            }
            Vector3f force = rb.consumeForce();
            if (rb.isUseGravity()) {
                force.fma(rb.getMass(), gravity);
            }
            Vector3f acc = force.mul(rb.getInverseMass());
            rb.getVelocity().fma(fixedDt, acc);
            float dampingFactor = Math.max(0.0f, 1.0f - rb.getLinearDamping() * fixedDt);
            rb.getVelocity().mul(dampingFactor);
            transform.getPosition().fma(fixedDt, rb.getVelocity());
        }

        world.queryInto(colliderScratch, TransformComponent.class, ColliderComponent.class);
        int count = colliderScratch.size();
        for (int i = 0; i < count; i++) {
            for (int j = i + 1; j < count; j++) {
                resolvePair(colliderScratch.get(i), colliderScratch.get(j));
            }
        }
    }

    public Optional<RaycastHit> raycast(World world, Vector3f origin, Vector3f direction, float maxDistance) {
        Vector3f dir = new Vector3f(direction).normalize();
        RaycastHit closest = null;
        float bestDist = maxDistance;

        for (Entity entity : world.query(TransformComponent.class, ColliderComponent.class)) {
            TransformComponent transform = entity.get(TransformComponent.class);
            ColliderComponent col = entity.get(ColliderComponent.class);
            Vector3f center = new Vector3f(transform.getPosition()).add(col.getOffset());

            RaycastHit hit = switch (col.getShapeType()) {
                case SPHERE -> intersectRaySphere(entity, origin, dir, center, col.getRadius(), bestDist);
                case BOX -> intersectRayBox(entity, origin, dir, center, col.getHalfExtents(), bestDist);
                case PLANE -> intersectRayPlane(entity, origin, dir, center, col.getPlaneNormal(), bestDist);
            };
            if (hit != null && hit.distance() < bestDist) {
                bestDist = hit.distance();
                closest = hit;
            }
        }
        return Optional.ofNullable(closest);
    }

    private void resolvePair(Entity a, Entity b) {
        ColliderComponent ca = a.get(ColliderComponent.class);
        ColliderComponent cb = b.get(ColliderComponent.class);
        if (ca.isTrigger() || cb.isTrigger()) {
            return;
        }
        RigidBodyComponent rba = a.get(RigidBodyComponent.class);
        RigidBodyComponent rbb = b.get(RigidBodyComponent.class);
        float invMassA = rba != null ? rba.getInverseMass() : 0.0f;
        float invMassB = rbb != null ? rbb.getInverseMass() : 0.0f;
        if (invMassA + invMassB <= 0.0f) {
            return;
        }

        TransformComponent ta = a.get(TransformComponent.class);
        TransformComponent tb = b.get(TransformComponent.class);
        Vector3f posA = new Vector3f(ta.getPosition()).add(ca.getOffset());
        Vector3f posB = new Vector3f(tb.getPosition()).add(cb.getOffset());

        if (ca.getShapeType() == ColliderComponent.ShapeType.SPHERE
                && cb.getShapeType() == ColliderComponent.ShapeType.SPHERE) {
            resolveSphereSphere(ta, tb, rba, rbb, posA, posB, ca.getRadius(), cb.getRadius(), invMassA, invMassB);
        } else if (ca.getShapeType() == ColliderComponent.ShapeType.SPHERE
                && cb.getShapeType() == ColliderComponent.ShapeType.PLANE) {
            resolveSpherePlane(ta, rba, posA, ca.getRadius(), posB, cb.getPlaneNormal(), invMassA);
        } else if (cb.getShapeType() == ColliderComponent.ShapeType.SPHERE
                && ca.getShapeType() == ColliderComponent.ShapeType.PLANE) {
            resolveSpherePlane(tb, rbb, posB, cb.getRadius(), posA, ca.getPlaneNormal(), invMassB);
        } else if (ca.getShapeType() == ColliderComponent.ShapeType.BOX
                && cb.getShapeType() == ColliderComponent.ShapeType.PLANE) {
            resolveBoxPlane(ta, rba, posA, ca.getHalfExtents(), posB, cb.getPlaneNormal(), invMassA);
        } else if (cb.getShapeType() == ColliderComponent.ShapeType.BOX
                && ca.getShapeType() == ColliderComponent.ShapeType.PLANE) {
            resolveBoxPlane(tb, rbb, posB, cb.getHalfExtents(), posA, ca.getPlaneNormal(), invMassB);
        } else if (ca.getShapeType() == ColliderComponent.ShapeType.BOX
                && cb.getShapeType() == ColliderComponent.ShapeType.BOX) {
            resolveBoxBox(ta, tb, rba, rbb, posA, posB, ca.getHalfExtents(), cb.getHalfExtents(), invMassA, invMassB);
        } else if (ca.getShapeType() == ColliderComponent.ShapeType.SPHERE
                && cb.getShapeType() == ColliderComponent.ShapeType.BOX) {
            resolveSphereBox(ta, tb, rba, rbb, posA, ca.getRadius(), posB, cb.getHalfExtents(), invMassA, invMassB);
        } else if (cb.getShapeType() == ColliderComponent.ShapeType.SPHERE
                && ca.getShapeType() == ColliderComponent.ShapeType.BOX) {
            resolveSphereBox(tb, ta, rbb, rba, posB, cb.getRadius(), posA, ca.getHalfExtents(), invMassB, invMassA);
        }
    }

    private void resolveSphereSphere(
            TransformComponent ta, TransformComponent tb,
            RigidBodyComponent rba, RigidBodyComponent rbb,
            Vector3f posA, Vector3f posB, float radA, float radB,
            float invMassA, float invMassB
    ) {
        Vector3f delta = new Vector3f(posB).sub(posA);
        float distSq = delta.lengthSquared();
        float minDist = radA + radB;
        if (distSq >= minDist * minDist) {
            return;
        }
        float dist = (float) Math.sqrt(distSq);
        Vector3f normal = dist > 1e-5f ? delta.div(dist) : new Vector3f(0.0f, 1.0f, 0.0f);
        float penetration = minDist - dist;
        applyImpulseAndCorrection(ta, tb, rba, rbb, normal, penetration, invMassA, invMassB);
    }

    private void resolveSpherePlane(
            TransformComponent tSphere, RigidBodyComponent rbSphere,
            Vector3f spherePos, float radius, Vector3f planePos, Vector3f planeNormal,
            float invMass
    ) {
        if (invMass <= 0.0f) {
            return;
        }
        float signedDist = new Vector3f(spherePos).sub(planePos).dot(planeNormal);
        float penetration = radius - signedDist;
        if (penetration <= 0.0f) {
            return;
        }
        tSphere.getPosition().fma(penetration, planeNormal);
        if (rbSphere != null) {
            float vn = rbSphere.getVelocity().dot(planeNormal);
            if (vn < 0.0f) {
                float e = rbSphere.getRestitution();
                rbSphere.getVelocity().fma(-(1.0f + e) * vn, planeNormal);
            }
        }
    }

    private void resolveBoxPlane(
            TransformComponent tBox, RigidBodyComponent rbBox,
            Vector3f boxPos, Vector3f halfExtents, Vector3f planePos, Vector3f planeNormal,
            float invMass
    ) {
        if (invMass <= 0.0f) {
            return;
        }
        float projectedRadius = Math.abs(planeNormal.x) * halfExtents.x
                + Math.abs(planeNormal.y) * halfExtents.y
                + Math.abs(planeNormal.z) * halfExtents.z;
        float signedDist = new Vector3f(boxPos).sub(planePos).dot(planeNormal);
        float penetration = projectedRadius - signedDist;
        if (penetration <= 0.0f) {
            return;
        }
        tBox.getPosition().fma(penetration, planeNormal);
        if (rbBox != null) {
            float vn = rbBox.getVelocity().dot(planeNormal);
            if (vn < 0.0f) {
                float e = rbBox.getRestitution();
                rbBox.getVelocity().fma(-(1.0f + e) * vn, planeNormal);
            }
        }
    }

    private void resolveBoxBox(
            TransformComponent ta, TransformComponent tb,
            RigidBodyComponent rba, RigidBodyComponent rbb,
            Vector3f posA, Vector3f posB, Vector3f halfA, Vector3f halfB,
            float invMassA, float invMassB
    ) {
        float ox = (halfA.x + halfB.x) - Math.abs(posB.x - posA.x);
        float oy = (halfA.y + halfB.y) - Math.abs(posB.y - posA.y);
        float oz = (halfA.z + halfB.z) - Math.abs(posB.z - posA.z);
        if (ox <= 0.0f || oy <= 0.0f || oz <= 0.0f) {
            return;
        }
        Vector3f normal = new Vector3f();
        float penetration;
        if (ox < oy && ox < oz) {
            penetration = ox;
            normal.set(posB.x >= posA.x ? 1.0f : -1.0f, 0.0f, 0.0f);
        } else if (oy < oz) {
            penetration = oy;
            normal.set(0.0f, posB.y >= posA.y ? 1.0f : -1.0f, 0.0f);
        } else {
            penetration = oz;
            normal.set(0.0f, 0.0f, posB.z >= posA.z ? 1.0f : -1.0f);
        }
        applyImpulseAndCorrection(ta, tb, rba, rbb, normal, penetration, invMassA, invMassB);
    }

    private void resolveSphereBox(
            TransformComponent tSphere, TransformComponent tBox,
            RigidBodyComponent rbSphere, RigidBodyComponent rbBox,
            Vector3f spherePos, float radius, Vector3f boxPos, Vector3f halfExtents,
            float invMassSphere, float invMassBox
    ) {
        Vector3f closest = new Vector3f(
                Math.max(boxPos.x - halfExtents.x, Math.min(spherePos.x, boxPos.x + halfExtents.x)),
                Math.max(boxPos.y - halfExtents.y, Math.min(spherePos.y, boxPos.y + halfExtents.y)),
                Math.max(boxPos.z - halfExtents.z, Math.min(spherePos.z, boxPos.z + halfExtents.z))
        );
        Vector3f delta = new Vector3f(closest).sub(spherePos);
        float distSq = delta.lengthSquared();
        if (distSq >= radius * radius) {
            return;
        }
        float dist = (float) Math.sqrt(distSq);
        Vector3f normal = dist > 1e-5f ? delta.div(dist) : new Vector3f(0.0f, -1.0f, 0.0f);
        float penetration = radius - dist;
        applyImpulseAndCorrection(tSphere, tBox, rbSphere, rbBox, normal, penetration, invMassSphere, invMassBox);
    }

    private void applyImpulseAndCorrection(
            TransformComponent ta, TransformComponent tb,
            RigidBodyComponent rba, RigidBodyComponent rbb,
            Vector3f normal, float penetration,
            float invMassA, float invMassB
    ) {
        float totalInvMass = invMassA + invMassB;
        if (totalInvMass <= 0.0f) {
            return;
        }
        ta.getPosition().fma(-penetration * (invMassA / totalInvMass), normal);
        tb.getPosition().fma(penetration * (invMassB / totalInvMass), normal);

        Vector3f va = rba != null ? rba.getVelocity() : new Vector3f();
        Vector3f vb = rbb != null ? rbb.getVelocity() : new Vector3f();
        Vector3f relVel = new Vector3f(vb).sub(va);
        float velAlongNormal = relVel.dot(normal);
        if (velAlongNormal > 0.0f) {
            return;
        }
        float ea = rba != null ? rba.getRestitution() : 0.2f;
        float eb = rbb != null ? rbb.getRestitution() : 0.2f;
        float e = Math.min(ea, eb);
        float j = -(1.0f + e) * velAlongNormal / totalInvMass;

        if (rba != null && invMassA > 0.0f) {
            rba.getVelocity().fma(-j * invMassA, normal);
        }
        if (rbb != null && invMassB > 0.0f) {
            rbb.getVelocity().fma(j * invMassB, normal);
        }
    }

    private RaycastHit intersectRaySphere(
            Entity entity, Vector3f origin, Vector3f dir,
            Vector3f center, float radius, float maxDist
    ) {
        Vector3f oc = new Vector3f(origin).sub(center);
        float b = oc.dot(dir);
        float c = oc.dot(oc) - radius * radius;
        float disc = b * b - c;
        if (disc < 0.0f) {
            return null;
        }
        float t = -b - (float) Math.sqrt(disc);
        if (t < 0.0f || t > maxDist) {
            return null;
        }
        Vector3f point = new Vector3f(origin).fma(t, dir);
        Vector3f normal = new Vector3f(point).sub(center).normalize();
        return new RaycastHit(entity, point, normal, t);
    }

    private RaycastHit intersectRayBox(
            Entity entity, Vector3f origin, Vector3f dir,
            Vector3f center, Vector3f half, float maxDist
    ) {
        Vector3f min = new Vector3f(center).sub(half);
        Vector3f max = new Vector3f(center).add(half);

        float tmin = 0.0f;
        float tmax = maxDist;
        Vector3f hitNormal = new Vector3f();

        for (int axis = 0; axis < 3; axis++) {
            float o = origin.get(axis);
            float d = dir.get(axis);
            float bMin = min.get(axis);
            float bMax = max.get(axis);

            if (Math.abs(d) < 1e-6f) {
                if (o < bMin || o > bMax) {
                    return null;
                }
            } else {
                float invD = 1.0f / d;
                float t1 = (bMin - o) * invD;
                float t2 = (bMax - o) * invD;
                float sign = -1.0f;
                if (t1 > t2) {
                    float tmp = t1;
                    t1 = t2;
                    t2 = tmp;
                    sign = 1.0f;
                }
                if (t1 > tmin) {
                    tmin = t1;
                    hitNormal.zero();
                    hitNormal.setComponent(axis, sign);
                }
                tmax = Math.min(tmax, t2);
                if (tmin > tmax) {
                    return null;
                }
            }
        }
        Vector3f point = new Vector3f(origin).fma(tmin, dir);
        return new RaycastHit(entity, point, hitNormal, tmin);
    }

    private RaycastHit intersectRayPlane(
            Entity entity, Vector3f origin, Vector3f dir,
            Vector3f planePos, Vector3f normal, float maxDist
    ) {
        float denom = dir.dot(normal);
        if (Math.abs(denom) < 1e-6f) {
            return null;
        }
        float t = new Vector3f(planePos).sub(origin).dot(normal) / denom;
        if (t < 0.0f || t > maxDist) {
            return null;
        }
        Vector3f point = new Vector3f(origin).fma(t, dir);
        return new RaycastHit(entity, point, new Vector3f(normal), t);
    }
}
