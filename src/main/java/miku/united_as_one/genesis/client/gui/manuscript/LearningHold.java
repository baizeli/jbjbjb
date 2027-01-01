package miku.united_as_one.genesis.client.gui.manuscript;

/** One request per press, advanced by the screen tick rather than the render frame. */
final class LearningHold {
    static final int DURATION = 15;
    private int slot = -1;
    private int ticks;

    void start(int index) {
        slot = index;
        ticks = 0;
    }

    void stop() {
        slot = -1;
        ticks = 0;
    }

    int slot() {
        return slot;
    }

    boolean tick() {
        if (slot < 0 || ++ticks < DURATION) return false;
        stop();
        return true;
    }

    float progress() {
        return ticks / (float) DURATION;
    }
}
