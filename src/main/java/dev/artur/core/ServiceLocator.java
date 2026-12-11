package dev.artur.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Extensible service registry allowing games and plugins to register or override subsystems.
 */
public final class ServiceLocator {

    private final Map<Class<?>, Object> services = new HashMap<>();

    public <T> void register(Class<T> type, T instance) {
        services.put(type, instance);
    }

    public <T> T get(Class<T> type) {
        Object service = services.get(type);
        if (service == null) {
            throw new IllegalStateException("Service not registered: " + type.getSimpleName());
        }
        return type.cast(service);
    }

    public <T> Optional<T> find(Class<T> type) {
        return Optional.ofNullable(type.cast(services.get(type)));
    }

    public boolean has(Class<?> type) {
        return services.containsKey(type);
    }
}
