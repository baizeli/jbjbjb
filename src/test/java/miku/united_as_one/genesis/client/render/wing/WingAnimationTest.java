package miku.united_as_one.genesis.client.render.wing;

import org.junit.jupiter.api.Test;

import static miku.united_as_one.genesis.client.render.wing.WingAnimation.Mode.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WingAnimationTest {
    @Test
    void originalKeyframesAndLoopLengths() {
        var idle = new WingAnimation();
        idle.update(IDLE, 230);
        assertEquals(-71.5757F, idle.pitch);
        assertEquals(12.2423F, idle.roll);
        idle.update(IDLE, 260);
        assertEquals(-60F, idle.pitch);
        assertEquals(0F, idle.roll);
        idle.update(IDLE, 290);
        assertEquals(9.1708F, idle.yaw);

        var fly = new WingAnimation();
        var run = new WingAnimation();
        for (int tick = 0; tick <= 60; tick += 15) {
            fly.update(FLY, tick);
            run.update(RUN, tick);
            assertEquals(tick % 30 == 0 ? 0 : 60, fly.yaw);
            assertEquals(50 + 16 * Math.min(tick, 60 - tick) / 30F, run.yaw);
        }
    }

    @Test
    void transitionUsesAgeEvenAcrossInterruptionsAndRepeatedDraws() {
        var sparse = new WingAnimation();
        var dense = new WingAnimation();
        for (var motion : new WingAnimation[]{sparse, dense}) {
            motion.update(IDLE, 0);
            motion.update(FLY, 10);
        }
        for (int i = 0; i < 120; i++) dense.update(FLY, 10 + i / 8F);
        for (var motion : new WingAnimation[]{sparse, dense}) {
            motion.update(RUN, 25);
            assertEquals(0.55F, motion.idleWeight(), 1e-5);
            float atChange = motion.yaw;
            motion.update(RUN, 25);
            assertEquals(atChange, motion.yaw);
            motion.update(RUN, 40);
        }
        assertEquals(sparse.yaw, dense.yaw);
        assertEquals(sparse.pitch, dense.pitch);
        dense.update(RUN, 60);
        assertEquals(0, dense.idleWeight());
        assertTrue(sparse.idleWeight() > 0);
        dense.update(IDLE, 1);
        assertEquals(1, dense.idleWeight());
    }
}
