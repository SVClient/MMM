package dev.artur.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Typed publish-subscribe event bus for decoupled communication across engine modules.
 */
public final class EventBus {

    private final Map<Class<?>, List<Consumer<?>>> listeners = new HashMap<>();

    public <T extends EngineEvent> AutoCloseable subscribe(Class<T> eventType, Consumer<T> handler) {
        List<Consumer<?>> list = listeners.computeIfAbsent(eventType, k -> new ArrayList<>());
        list.add(handler);
        return () -> list.remove(handler);
    }

    @SuppressWarnings("unchecked")
    public <T extends EngineEvent> void publish(T event) {
        if (event == null) {
            return;
        }
        List<Consumer<?>> list = listeners.get(event.getClass());
        if (list == null || list.isEmpty()) {
            return;
        }
        for (Consumer<?> rawHandler : new ArrayList<>(list)) {
            ((Consumer<T>) rawHandler).accept(event);
        }
    }

    public void clear() {
        listeners.clear();
    }
}
