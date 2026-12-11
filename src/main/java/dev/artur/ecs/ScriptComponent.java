package dev.artur.ecs;

import dev.artur.core.EngineContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BiConsumer;

/**
 * Component allowing arbitrary behaviors and lambdas to be attached to any entity.
 */
public final class ScriptComponent implements Component {

    private final List<Behavior> behaviors = new ArrayList<>();
    private final List<Behavior> unstarted = new ArrayList<>();
    private Entity owner;

    public ScriptComponent() {
    }

    public ScriptComponent(Behavior... initialBehaviors) {
        for (Behavior behavior : initialBehaviors) {
            addBehavior(behavior);
        }
    }

    public ScriptComponent addBehavior(Behavior behavior) {
        behaviors.add(behavior);
        unstarted.add(behavior);
        return this;
    }

    public ScriptComponent onUpdate(BiConsumer<Entity, Float> updater) {
        return addBehavior(new Behavior() {
            @Override
            public void onUpdate(Entity entity, EngineContext ctx, float dt) {
                updater.accept(entity, dt);
            }
        });
    }

    public List<Behavior> getBehaviors() {
        return Collections.unmodifiableList(behaviors);
    }

    void startPending(Entity entity, EngineContext ctx) {
        if (unstarted.isEmpty()) {
            return;
        }
        List<Behavior> toStart = new ArrayList<>(unstarted);
        unstarted.clear();
        for (Behavior behavior : toStart) {
            behavior.onStart(entity, ctx);
        }
    }

    @Override
    public void onAttach(Entity entity) {
        this.owner = entity;
    }

    @Override
    public void onDetach(Entity entity) {
        for (Behavior behavior : behaviors) {
            behavior.onDestroy(entity);
        }
        this.owner = null;
    }

    public Entity getOwner() {
        return owner;
    }
}
