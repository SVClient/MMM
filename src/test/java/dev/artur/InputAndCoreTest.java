package dev.artur;

import dev.artur.core.EngineEvent;
import dev.artur.core.EventBus;
import dev.artur.core.ServiceLocator;
import dev.artur.input.InputManager;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_A;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_D;
import static org.lwjgl.glfw.GLFW.GLFW_KEY_SPACE;
import static org.lwjgl.glfw.GLFW.GLFW_PRESS;
import static org.lwjgl.glfw.GLFW.GLFW_RELEASE;

class InputAndCoreTest {

    private record ScoreChangedEvent(int newScore) implements EngineEvent {}

    @Test
    void inputManagerTracksActionsAxesAndTypedChars() {
        InputManager input = new InputManager();
        input.bindAction("Jump", GLFW_KEY_SPACE);
        input.bindAxis("Horizontal", GLFW_KEY_D, GLFW_KEY_A);

        input.onKey(GLFW_KEY_SPACE, 0, GLFW_PRESS, 0);
        input.onKey(GLFW_KEY_D, 0, GLFW_PRESS, 0);
        input.onChar('Z');

        assertTrue(input.isActionPressed("Jump"));
        assertTrue(input.isActionDown("Jump"));
        assertEquals(1.0f, input.getAxis("Horizontal"), 1e-4f);
        assertEquals("Z", input.consumeTypedChars());

        input.endFrame();
        assertFalse(input.isActionPressed("Jump"));
        assertTrue(input.isActionDown("Jump"));

        input.onKey(GLFW_KEY_SPACE, 0, GLFW_RELEASE, 0);
        assertTrue(input.isKeyReleased(GLFW_KEY_SPACE));
    }

    @Test
    void eventBusAndServiceLocatorWork() {
        EventBus bus = new EventBus();
        AtomicReference<Integer> received = new AtomicReference<>(0);
        bus.subscribe(ScoreChangedEvent.class, e -> received.set(e.newScore()));
        bus.publish(new ScoreChangedEvent(42));
        assertEquals(42, received.get());

        ServiceLocator locator = new ServiceLocator();
        locator.register(String.class, "ArturService");
        assertTrue(locator.has(String.class));
        assertEquals("ArturService", locator.get(String.class));
    }
}
