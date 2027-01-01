package miku.united_as_one.genesis.client.spellhud.animation;

import static miku.united_as_one.genesis.client.spellhud.animation.CardMotion.*;
import static miku.united_as_one.genesis.client.spellhud.animation.SpellCardDraw.Effect.*;

/** Keeps the cast, completion and interruption clocks separate from card selection. */
final class CastAnimation {
    private static final long ENTER_MS = 150L;
    private static final long BURST_MS = 220L;
    private static final long CANCEL_MS = 260L;
    private static final int BURST_COUNT = 48;

    private boolean casting;
    private long startedAt;
    private long burstAt = Long.MIN_VALUE;
    private long cancelAt = Long.MIN_VALUE;
    private float maximum, last, entrance;
    private final float[] noise = new float[BURST_COUNT];
    private int noiseSalt;
    private boolean initialized;
    private float pointX, pointY;

    void reset() {
        casting = false;
        maximum = last = 0;
        burstAt = cancelAt = Long.MIN_VALUE;
    }

    void update(long now, boolean active, float value) {
        if (active) {
            if (!casting) startedAt = now;
            cancelAt = Long.MIN_VALUE;
            last = clamp(value);
            maximum = Math.max(maximum, last);
            entrance = smoother(progress(startedAt, now, ENTER_MS));
        } else if (casting) {
            boolean complete = maximum >= 0.98F;
            burstAt = complete ? now : Long.MIN_VALUE;
            cancelAt = complete ? Long.MIN_VALUE : now;
            maximum = 0;
        }
        casting = active;
        if (progress(burstAt, now, BURST_MS) >= 1) burstAt = Long.MIN_VALUE;
        if (progress(cancelAt, now, CANCEL_MS) >= 1) cancelAt = Long.MIN_VALUE;
    }

    void border(SpellCardDraw draw, CardSlot card, int selected, long now) {
        float scale = 1;
        float alpha = 1;
        if (casting) {
            float pulse = 0.5F + 0.5F * (float) Math.sin(Math.max(0L, now - startedAt) * 0.012F);
            scale += entrance * (0.045F + pulse * 0.018F);
            alpha -= entrance * 0.72F;
        } else if (cancelAt != Long.MIN_VALUE) {
            float cancelled = progress(cancelAt, now, CANCEL_MS);
            scale = lerp(cancelled, 1.045F, 1);
            alpha = lerp(cancelled, 0.28F, 1);
        }
        card.draw(draw, 40, selected, SpellCardDraw.Part.BORDER, scale, alpha);
    }

    void particles(SpellCardDraw draw, CardSlot card, long now) {
        if (!casting && burstAt == Long.MIN_VALUE && cancelAt == Long.MIN_VALUE) return;
        if (!initialized || card.particleSalt != noiseSalt) {
            noiseSalt = card.particleSalt;
            initialized = true;
            for (int i = 0; i < noise.length; i++) {
                int mixed = i * 127 + noiseSalt * 311;
                noise[i] = fract((float) Math.sin((mixed & 0xFFFF) * 12.9898F) * 43758.5453F);
            }
        }
        float burst = progress(burstAt, now, BURST_MS);
        if (casting) orbit(draw, card, now * 0.001F);
        else if (burstAt != Long.MIN_VALUE) burst(draw, card, burst);
        else cancel(draw, card, progress(cancelAt, now, CANCEL_MS));

        float alpha = 1 - smoother(burst);
        if (alpha > .001F) {
            float radius = (13 + 7 * burst) * card.scale;
            float x = card.x + 11, y = card.y + 11;
            float width = 1.5F * card.scale;
            int color = withAlpha(card.color, 220 * alpha * card.opacity);
            draw.rect(52, RIPPLE, x, y - radius, radius * 2, width, 0, color);
            draw.rect(52, RIPPLE, x + radius, y, width, radius * 2, 0, color);
            draw.rect(52, RIPPLE, x, y + radius, radius * 2, width, 0, color);
            draw.rect(52, RIPPLE, x - radius, y, width, radius * 2, 0, color);
        }
    }

    private void orbit(SpellCardDraw draw, CardSlot card, float seconds) {
        int count = 24 + Math.round(last * 20);
        for (int i = 0; i < count; i++) {
            boolean spark = i % 4 == 0;
            float n = noise[i];
            float phase = fract(i / (float) count + seconds * (0.16F + last * 0.20F) + n * 0.035F);
            float length = squarePoint(phase, 12.5F + (spark ? 0.5F : 1.5F) * n);
            float flutter = (float) Math.sin(seconds * (2.1F + n) + i * 1.7F);
            float amplitude = spark ? 0.45F : 1.25F;
            float wave = 0.72F + 0.28F * (float) Math.sin(seconds * 3.2F + i * 2.3F);
            float alpha = entrance * (spark ? 0.52F + last * 0.38F : 0.16F + last * 0.26F) * wave;
            particle(draw, card, spark, pointX + pointX / length * flutter * amplitude,
                    pointY + pointY / length * flutter * amplitude,
                    spark ? lerp(n, .7F, 1.3F) : lerp(n, 1.8F, 3.4F), alpha, phase * 360);
        }
    }

    private void burst(SpellCardDraw draw, CardSlot card, float progress) {
        float eased = smoother(progress);
        for (int i = 0; i < BURST_COUNT; i++) {
            boolean spark = i % 3 == 0;
            float n = noise[i];
            float angle = (i + n * 0.72F) * ((float) (Math.PI * 2.0) / BURST_COUNT);
            float radius = 12 + lerp(eased, 4, 31) * (0.72F + n * 0.42F);
            float tangent = (n - 0.5F) * 5 * eased;
            float cos = (float) Math.cos(angle), sin = (float) Math.sin(angle);
            particle(draw, card, spark, cos * radius - sin * tangent, sin * radius + cos * tangent,
                    lerp(progress, spark ? 1.5F : 3.5F, .55F), (1 - eased) * (spark ? .95F : .42F),
                    angle * 57.2957795F);
        }
    }

    private void cancel(SpellCardDraw draw, CardSlot card, float progress) {
        int count = 20 + Math.round(last * 16);
        float eased = smoother(progress);
        for (int i = 0; i < count; i++) {
            boolean spark = i % 5 == 0;
            float n = noise[i];
            float phase = fract(i / (float) count + cancelAt * 0.00017F + n * 0.03F);
            float length = squarePoint(phase, 13 + n);
            float drift = eased * (7 + n * 8);
            float x = pointX / length * drift + (n - .5F) * progress * 3;
            float y = pointY / length * drift - progress * (2 + n * 3);
            particle(draw, card, spark, pointX + x, pointY + y,
                    lerp(progress, spark ? 1.1F : 3, .55F), (1 - eased) * (spark ? .62F : .28F),
                    phase * 360);
        }
    }

    private static void particle(SpellCardDraw draw, CardSlot card, boolean spark, float x, float y,
                                 float size, float alpha, float rotation) {
        size *= card.scale;
        draw.rect(50, spark ? SPARK : MIST, card.x + 11 + x * card.scale, card.y + 11 + y * card.scale,
                2 * size, spark ? 2 * size : 1.4F * size, rotation,
                withAlpha(spark ? 0xFFFFFFFF : card.color, (spark ? 255 : 190) * clamp(alpha)));
    }

    private float squarePoint(float phase, float radius) {
        float side = phase * 4;
        float local = fract(side);
        pointX = switch ((int) side) {
            case 0 -> lerp(local, -radius, radius);
            case 1 -> radius;
            case 2 -> lerp(local, radius, -radius);
            default -> -radius;
        };
        pointY = switch ((int) side) {
            case 0 -> -radius;
            case 1 -> lerp(local, -radius, radius);
            case 2 -> radius;
            default -> lerp(local, radius, -radius);
        };
        return (float) Math.hypot(pointX, pointY);
    }

    private static float fract(float value) {
        return value - (float) Math.floor(value);
    }
}
