package miku.united_as_one.genesis.client.render.wing;

/** Player-local time and blend weights. No references to the player or to a baked model. */
final class WingAnimation {
    // The old blend took 100 render calls. Keep the same duration at 60 fps on every display.
    private static final float BLEND_TICKS = 100F * 20 / 60;

    enum Mode { IDLE, RUN, FLY }

    private Mode target;
    private float origin;
    private float changedAt;
    private float startIdle;
    private float startFly;
    private float idle;
    private float fly;
    private float lastAge;

    float pitch;
    float yaw;
    float roll;

    void update(Mode mode, float age) {
        if (target == null || age < lastAge) {
            origin = changedAt = age;
            target = mode;
            startIdle = mode == Mode.IDLE ? 1 : 0;
            startFly = mode == Mode.FLY ? 1 : 0;
        }
        lastAge = age;
        float progress = Math.min(1, (age - changedAt) / BLEND_TICKS);
        idle = blend(startIdle, target == Mode.IDLE ? 1 : 0, progress);
        fly = blend(startFly, target == Mode.FLY ? 1 : 0, progress);
        if (target != mode) {
            startIdle = idle;
            startFly = fly;
            changedAt = age;
            target = mode;
        }

        // Both wings share the original symmetric, linear keyframes. Fly loops twice as fast.
        float slow = triangle(age - origin, 30);
        float fast = triangle(age - origin, 15);
        pitch = idle * blend(-71.5757F, -60, slow);
        yaw = idle * blend(9.1708F, 15, slow) + fly * 60 * fast + (1 - idle - fly) * blend(50, 66, slow);
        roll = idle * 12.2423F * (1 - slow);
    }

    float idleWeight() {
        return idle;
    }

    private static float triangle(float ticks, int halfPeriod) {
        return 1 - Math.abs(ticks % (2 * halfPeriod) / halfPeriod - 1);
    }

    private static float blend(float start, float end, float progress) {
        return start + (end - start) * progress;
    }
}
