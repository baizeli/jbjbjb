package miku.bai_ze_li.genesis.api.render.shader;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ShaderFrameStateTest {
    @Test
    void absentDisabledAndInactivePacksStayImmediate() {
        for (int bits = 0; bits < 8; bits++) {
            boolean installed = (bits & 1) != 0;
            boolean enabled = (bits & 2) != 0;
            boolean active = (bits & 4) != 0;
            var state = new ShaderFrameState(installed, () -> {
                assertTrue(installed);
                return enabled;
            }, () -> {
                assertTrue(enabled);
                return active;
            });
            state.begin(true);
            assertEquals(bits == 7, state.active());
            assertFalse(state.hasDeferredPass(), "Do not suppress the normal pass before the world camera is captured");
            state.markDeferredPass();
            assertEquals(bits == 7, state.hasDeferredPass());
            state.end();
            assertFalse(state.hasDeferredPass());
        }
    }

    @Test
    void switchTakesEffectOnNextWorldFrame() {
        AtomicBoolean enabled = new AtomicBoolean(true);
        AtomicInteger probes = new AtomicInteger();
        var state = new ShaderFrameState(true, enabled::get, () -> probes.incrementAndGet() > 0);
        state.begin(true);
        enabled.set(false);
        for (int i = 0; i < 100; i++) assertTrue(state.active());
        assertEquals(1, probes.get());
        state.end();
        assertFalse(state.active());
        state.begin(true);
        assertFalse(state.active());
        enabled.set(true);
        state.begin(false);
        assertFalse(state.active());
        state.begin(true);
        assertTrue(state.active());
        assertEquals(2, probes.get());
    }

    @Test
    void transientFailuresDoNotPoisonFutureFrames() {
        AtomicInteger attempts = new AtomicInteger();
        var state = new ShaderFrameState(true, () -> true, () -> switch (attempts.getAndIncrement()) {
            case 0 -> throw new NoClassDefFoundError();
            case 1 -> throw new IllegalStateException();
            default -> true;
        });
        for (int i = 0; i < 3; i++) {
            state.begin(true);
            assertEquals(i == 2, state.active());
            state.end();
        }
    }
}
