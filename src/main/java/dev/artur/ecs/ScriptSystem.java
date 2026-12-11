package dev.artur.ecs;

import dev.artur.core.EngineContext;

import java.util.ArrayList;
import java.util.List;

/**
 * ECS system driving all ScriptComponent behaviors.
 */
public final class ScriptSystem implements GameSystem {

    private final EngineContext context;
    private final List<Entity> entityScratch = new ArrayList<>();

    public ScriptSystem(EngineContext context) {
        this.context = context;
    }

    @Override
    public int priority() {
        return -10;
    }

    @Override
    public void onUpdate(World world, float dt) {
        world.queryInto(entityScratch, ScriptComponent.class);
        for (Entity entity : entityScratch) {
            ScriptComponent script = entity.get(ScriptComponent.class);
            script.startPending(entity, context);
            for (Behavior behavior : script.getBehaviors()) {
                behavior.onUpdate(entity, context, dt);
            }
        }
    }

    @Override
    public void onFixedUpdate(World world, float fixedDt) {
        world.queryInto(entityScratch, ScriptComponent.class);
        for (Entity entity : entityScratch) {
            ScriptComponent script = entity.get(ScriptComponent.class);
            script.startPending(entity, context);
            for (Behavior behavior : script.getBehaviors()) {
                behavior.onFixedUpdate(entity, context, fixedDt);
            }
        }
    }
}
