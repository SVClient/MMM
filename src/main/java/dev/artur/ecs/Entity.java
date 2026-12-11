package dev.artur.ecs;

import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Lightweight entity handle inside a World with fluent component and tag management.
 */
public final class Entity {

    private final long id;
    private String name;
    private final World world;
    private final Map<Class<? extends Component>, Component> components = new HashMap<>();
    private final Set<String> tags = new HashSet<>();
    private boolean active = true;
    private boolean destroyed = false;

    Entity(long id, String name, World world) {
        this.id = id;
        this.name = name;
        this.world = world;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Entity setName(String name) {
        this.name = name;
        return this;
    }

    public World getWorld() {
        return world;
    }

    public boolean isActive() {
        return active && !destroyed;
    }

    public Entity setActive(boolean active) {
        this.active = active;
        return this;
    }

    public boolean isDestroyed() {
        return destroyed;
    }

    void markDestroyed() {
        this.destroyed = true;
    }

    public <T extends Component> Entity add(T component) {
        Class<? extends Component> type = component.getClass();
        Component existing = components.put(type, component);
        if (existing != null) {
            existing.onDetach(this);
        }
        component.onAttach(this);
        return this;
    }

    public <T extends Component> T get(Class<T> type) {
        Component direct = components.get(type);
        if (direct != null) {
            return type.cast(direct);
        }
        for (Component candidate : components.values()) {
            if (type.isInstance(candidate)) {
                return type.cast(candidate);
            }
        }
        return null;
    }

    public <T extends Component> Optional<T> find(Class<T> type) {
        return Optional.ofNullable(get(type));
    }

    public boolean has(Class<? extends Component> type) {
        return get(type) != null;
    }

    public <T extends Component> T remove(Class<T> type) {
        Component removed = components.remove(type);
        if (removed != null) {
            removed.onDetach(this);
            return type.cast(removed);
        }
        return null;
    }

    public Collection<Component> getAllComponents() {
        return Collections.unmodifiableCollection(components.values());
    }

    public Entity tag(String tag) {
        tags.add(tag);
        return this;
    }

    public Entity untag(String tag) {
        tags.remove(tag);
        return this;
    }

    public boolean hasTag(String tag) {
        return tags.contains(tag);
    }

    public Set<String> getTags() {
        return Collections.unmodifiableSet(tags);
    }

    public void destroy() {
        world.destroyEntity(this);
    }

    @Override
    public String toString() {
        return "Entity{id=" + id + ", name='" + name + "'}";
    }
}
