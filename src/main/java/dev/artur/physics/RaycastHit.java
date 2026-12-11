package dev.artur.physics;

import dev.artur.ecs.Entity;
import org.joml.Vector3f;

/**
 * Result of a 3D physics raycast query.
 */
public record RaycastHit(Entity entity, Vector3f point, Vector3f normal, float distance) {
}
