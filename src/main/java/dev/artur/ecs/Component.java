package dev.artur.ecs;

/**
 * Marker interface for all Entity-Component-System data and behavior components.
 */
public interface Component {

    default void onAttach(Entity entity) {
    }

    default void onDetach(Entity entity) {
    }
}
