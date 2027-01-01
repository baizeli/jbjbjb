package miku.united_as_one.genesis.client.gui.manuscript;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LearningHoldTest {
    @Test
    void sendsOnceAfterFifteenTicksEvenWithoutAResponse() {
        LearningHold hold = new LearningHold();
        hold.start(3);
        for (int i = 1; i < 15; i++) {
            assertFalse(hold.tick());
            assertEquals(i / 15F, hold.progress());
        }
        assertTrue(hold.tick());
        assertEquals(-1, hold.slot());
        for (int i = 0; i < 120; i++) assertFalse(hold.tick());
    }

    @Test
    void switchingNodesAndReleasingDoNotTransferProgress() {
        LearningHold hold = new LearningHold();
        hold.start(0);
        for (int i = 0; i < 14; i++) assertFalse(hold.tick());
        hold.start(1);
        assertEquals(0, hold.progress());
        assertFalse(hold.tick());
        hold.stop();
        assertEquals(-1, hold.slot());
        assertFalse(hold.tick());
    }
}
