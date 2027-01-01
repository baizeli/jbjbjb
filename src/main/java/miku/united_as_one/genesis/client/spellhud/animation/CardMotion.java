package miku.united_as_one.genesis.client.spellhud.animation;

final class CardMotion {
    private CardMotion() {}

    static int withAlpha(int color, float alpha) {
        return Math.max(0, Math.min(255, Math.round(alpha))) << 24 | color & 0xFFFFFF;
    }

    static float lerp(float amount, float from, float to) {
        return from + (to - from) * clamp(amount);
    }

    static float progress(long start, long now, long duration) {
        return start == Long.MIN_VALUE ? 1.0F : clamp((now - start) / (float) duration);
    }

    static float smoother(float value) {
        float v = clamp(value);
        return v * v * v * (v * (v * 6.0F - 15.0F) + 10.0F);
    }

    static float clamp(float value) {
        if (!Float.isFinite(value)) return 0.0F;
        return Math.max(0.0F, Math.min(1.0F, value));
    }
}
