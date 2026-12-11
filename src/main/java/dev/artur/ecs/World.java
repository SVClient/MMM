package dev.artur.ecs;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Container for all entities, components, and systems in a 3D scene.
 */
public final class World {

    private final AtomicLong nextId = new AtomicLong(1);
    private final Map<Long, Entity> entities = new LinkedHashMap<>();
    private final List<Entity> pendingDestroy = new ArrayList<>();
    private final List<GameSystem> systems = new ArrayList<>();
    private boolean initialized;

    public Entity createEntity(String name) {
        long id = nextId.getAndIncrement();
        Entity entity = new Entity(id, name, this);
        entities.put(id, entity);
        return entity;
    }

    public Entity createEntity() {
        return createEntity("Entity-" + nextId.get());
    }

    public Entity getEntity(long id) {
        return entities.get(id);
    }

    public Entity findByName(String name) {
        for (Entity entity : entities.values()) {
            if (!entity.isDestroyed() && name.equals(entity.getName())) {
                return entity;
            }
        }
        return null;
    }

    public List<Entity> findByTag(String tag) {
        List<Entity> result = new ArrayList<>();
        for (Entity entity : entities.values()) {
            if (entity.isActive() && entity.hasTag(tag)) {
                result.add(entity);
            }
        }
        return result;
    }

    public void destroyEntity(Entity entity) {
        if (entity == null || entity.isDestroyed()) {
            return;
        }
        entity.markDestroyed();
        pendingDestroy.add(entity);
    }

    @SafeVarargs
    public final List<Entity> query(Class<? extends Component>... componentTypes) {
        List<Entity> result = new ArrayList<>();
        queryInto(result, componentTypes);
        return result;
    }

    @SafeVarargs
    public final void queryInto(List<Entity> out, Class<? extends Component>... componentTypes) {
        out.clear();
        for (Entity entity : entities.values()) {
            if (!entity.isActive()) {
                continue;
            }
            boolean matches = true;
            for (Class<? extends Component> type : componentTypes) {
                if (!entity.has(type)) {
                    matches = false;
                    break;
                }
            }
            if (matches) {
                out.add(entity);
            }
        }
    }

    public List<Entity> getEntities() {
        return Collections.unmodifiableList(new ArrayList<>(entities.values()));
    }

    public int getEntityCount() {
        return entities.size();
    }

    public World addSystem(GameSystem system) {
        systems.add(system);
        systems.sort(Comparator.comparingInt(GameSystem::priority));
        if (initialized) {
            system.onInit(this);
        }
        return this;
    }

    public void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        for (GameSystem system : systems) {
            system.onInit(this);
        }
    }

    public void update(float dt) {
        if (!initialized) {
            init();
        }
        for (GameSystem system : systems) {
            system.onUpdate(this, dt);
        }
        flushDestroyed();
    }

    public void fixedUpdate(float fixedDt) {
        if (!initialized) {
            init();
        }
        for (GameSystem system : systems) {
            system.onFixedUpdate(this, fixedDt);
        }
        flushDestroyed();
    }

    public void flushDestroyed() {
        if (pendingDestroy.isEmpty()) {
            return;
        }
        for (Entity entity : pendingDestroy) {
            entities.remove(entity.getId());
            for (Component component : new ArrayList<>(entity.getAllComponents())) {
                component.onDetach(entity);
            }
        }
        pendingDestroy.clear();
    }

    public void clear() {
        for (GameSystem system : systems) {
            system.onShutdown(this);
        }
        systems.clear();
        for (Entity entity : new ArrayList<>(entities.values())) {
            for (Component component : new ArrayList<>(entity.getAllComponents())) {
                component.onDetach(entity);
            }
        }
        entities.clear();
        pendingDestroy.clear();
        initialized = false;
    }
}
