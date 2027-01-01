package miku.united_as_one.genesis.client.fonts;

/** One glyph spans 0.05 of the blood cycle or 0.03 of the rainbow cycle.
 * Only a wrap or an HSV sector boundary needs a second quad. */
public enum WaveGradient {
    BLOOD(9, 500), CELESTIAL(12, 300);

    private final int speed, step;

    WaveGradient(int speed, int step) {
        this.speed = speed;
        this.step = step;
    }

    float phase(long millis, int character) {
        long units = millis % 10_000 * speed + (long) character * step;
        return Math.floorMod(units, 10_000) / 10_000F;
    }

    float span() {
        return step / 10_000F;
    }

    float boundary(float start) {
        return this == BLOOD ? 1 : ((int) (start * 6) + 1) / 6F;
    }

    /** At phase 1 the blood cycle ends in black. The next strip begins at phase 0. */
    int rgb(float phase) {
        if (this == BLOOD) {
            float brightness = 1 - phase;
            int low = (int) (brightness * phase * 255);
            return (int) (brightness * 255) << 16 | low << 8 | low;
        }
        float hue = phase * 6;
        int band = (int) hue;
        int rising = (int) ((hue - band) * 255);
        int falling = (int) ((1 - (hue - band)) * 255);
        return switch (band % 6) {
            case 0 -> 0xFF0000 | rising << 8;
            case 1 -> falling << 16 | 0x00FF00;
            case 2 -> 0x00FF00 | rising;
            case 3 -> falling << 8 | 0x0000FF;
            case 4 -> rising << 16 | 0x0000FF;
            default -> 0xFF0000 | falling;
        };
    }
}
