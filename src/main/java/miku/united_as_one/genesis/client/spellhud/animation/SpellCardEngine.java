package miku.united_as_one.genesis.client.spellhud.animation;

import miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState;
import miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState.SelectionSignal;
import miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState.SelectionSource;

import static miku.united_as_one.genesis.client.spellhud.animation.CardMotion.*;
import static miku.united_as_one.genesis.client.spellhud.animation.SpellCardDraw.Effect.*;

/** One engine per HUD. Only immutable book data and numeric animation state survive a frame. */
public final class SpellCardEngine {
    private static final long ENTER_MS = 220, EXIT_MS = 180;
    private static final long WHEEL_MS = 300, SCROLL_MS = 180, HOLD_MS = 620, CLOSE_MS = 180;
    private static final long GHOST_MS = 180, SHINE_MS = 320;
    private static final CardSlot[] EMPTY = {};

    private final CastAnimation cast = new CastAnimation();
    private final int[] ghosts = new int[3];
    private final long[] ghostTimes = new long[3];
    private CardSlot[] cards = EMPTY;
    private int generation, height, ghostCount;
    private int selected = -1, previous = -1, direction;
    private long now, visibilityStart, changedAt, scrolledAt = Long.MIN_VALUE;
    private float visibilityFrom, visibility, offsetStart, shift, spread, insertion;
    private boolean enabled, entering, wheel, ready;

    public SpellCardEngine(boolean visible) {
        entering = enabled = visible;
        visibilityFrom = visibility = visible ? 1 : 0;
    }

    public void configureSpellBook(SpellBook book) {
        resetSelection();
        generation = book.generation();
        cards = new CardSlot[book.cards().size()];
        for (int i = 0; i < cards.length; i++) cards[i] = new CardSlot(i, book.cards().get(i));
    }

    public void resetTransientState() {
        resetSelection();
        cards = EMPTY;
        generation = 0;
        entering = enabled;
        visibilityFrom = visibility = enabled ? 1 : 0;
    }

    private void resetSelection() {
        selected = previous = -1;
        wheel = ready = false;
        offsetStart = spread = shift = 0;
        scrolledAt = Long.MIN_VALUE;
        ghostCount = 0;
        cast.reset();
    }

    public void setTargetVisible(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean shouldRender() {
        return enabled || visibility > .0001F;
    }

    public boolean shouldHideOriginalBar() {
        return shouldRender() || (ready && entering);
    }

    public float hudVisibility() {
        return visibility;
    }

    public float horizontalOffset() {
        return (1 - visibility) * 34;
    }

    /** Advance all cooldowns, even on slots outside the viewport. Never retain the input. */
    public void update(HudFrame input) {
        if (generation == 0 || generation != input.generation())
            throw new IllegalArgumentException("spell-book generation mismatch");
        float[] cooldowns = input.cooldowns();
        if (cooldowns.length != cards.length) throw new IllegalArgumentException("cooldown count mismatch");
        for (float value : cooldowns) {
            if (!Float.isFinite(value)) throw new IllegalArgumentException("cooldown is not finite");
        }
        now = input.nowMillis();
        height = input.viewportHeight();
        enabled = input.targetVisible();
        if (enabled != entering) {
            visibilityFrom = visibilityAt(now);
            visibilityStart = now;
            entering = enabled;
        }
        visibility = visibilityAt(now);
        cast.update(now, input.casting(), input.castProgress());
        for (int i = 0; i < cards.length; i++) {
            CardSlot card = cards[i];
            float cooldown = clamp(cooldowns[i]);
            if (card.cooldown > 0 && cooldown <= 0) card.shineStarted = now;
            card.cooldown = cooldown;
        }

        ready = cards.length != 0;
        if (!ready) return;
        int next = Math.max(0, Math.min(cards.length - 1, input.selectedIndex()));
        if (selected >= 0 && next != selected) changeSelection(next, input.selectionSignal());
        selected = next;
        while (ghostCount > 0 && now - ghostTimes[0] >= GHOST_MS) discardOldest();
        if (previous >= 0 && now - changedAt >= (wheel ? WHEEL_MS : SCROLL_MS)) {
            previous = -1;
            wheel = false;
        }
        insertion = wheel ? progress(changedAt, now, WHEEL_MS) : 0;
        spread = scrolledAt == Long.MIN_VALUE ? 0 : 1 - smoother((now - scrolledAt - HOLD_MS) / (float) CLOSE_MS);
        shift = currentShift();
    }

    private void changeSelection(int next, SelectionSignal signal) {
        int distance = distance(next, selected);
        long age = now - signal.startedAtMillis();
        boolean match = signal.previousIndex() == selected && signal.selectedIndex() == next
                && age >= -50 && age <= 1000 && signal.source() != SelectionSource.UNKNOWN;
        direction = match && signal.direction() != 0 ? signal.direction() : (distance < 0 ? -1 : 1);
        float retained = currentShift();
        wheel = match && signal.source() == SelectionSource.WHEEL;
        offsetStart = wheel ? 0 : retained + distance;
        scrolledAt = wheel ? Long.MIN_VALUE : now;
        previous = selected;
        changedAt = now;
        if (ghostCount == ghosts.length) discardOldest();
        ghosts[ghostCount] = selected;
        ghostTimes[ghostCount++] = now;
    }

    private void discardOldest() {
        --ghostCount;
        System.arraycopy(ghosts, 1, ghosts, 0, ghostCount);
        System.arraycopy(ghostTimes, 1, ghostTimes, 0, ghostCount);
    }

    private float visibilityAt(long time) {
        float target = entering ? 1 : 0;
        if (visibilityFrom == target) return target;
        float p = progress(visibilityStart, time, entering ? ENTER_MS : EXIT_MS);
        float eased = entering ? 1 - (float) Math.pow(1 - p, 3) : p * p * p;
        return visibilityFrom + (target - visibilityFrom) * eased;
    }

    private float currentShift() {
        return previous < 0 || wheel ? 0 : offsetStart * (1 - smoother(progress(changedAt, now, SCROLL_MS)));
    }

    public void draw(SpellCardDraw draw) {
        if (!ready || visibility <= .001F) return;
        CardSlot chosen = cards[selected];
        boolean visible = layout(selected);
        if (visible) {
            draw.rect(18, GLOW, chosen.x + 11, chosen.y + 11, 28 * chosen.scale, 28 * chosen.scale, 0,
                    withAlpha(chosen.color, 50 * visibility));
            draw.rect(19, GLOW, chosen.x + 11, chosen.y + 11, 24 * chosen.scale, 24 * chosen.scale, 0,
                    withAlpha(chosen.color, 72 * visibility));
        }
        for (int i = 0; i < ghostCount; i++) {
            float p = progress(ghostTimes[i], now, GHOST_MS);
            float alpha = (1 - smoother(p)) * visibility * .62F;
            int slot = ghosts[i];
            if (alpha > .001F) draw.afterimage(20, slot, -15 * p, 5.25F * p,
                    1.10F + .16F * p, withAlpha(cards[slot].color, 255 * alpha));
        }
        drawBackground(draw);
        if (!visible) return;
        chosen.draw(draw, 35, selected, SpellCardDraw.Part.SELECTED, 1, 1);
        cast.border(draw, chosen, selected, now);
        drawCooldown(draw, chosen);
        cast.particles(draw, chosen, now);
        if (Math.abs(chosen.x) > .01F) {
            draw.arrow(55, chosen.x > 0 ? 1 : -1, chosen.x, chosen.y + 7,
                    withAlpha(chosen.color, 230 * chosen.opacity));
        }
        draw.info(60, -13, -4, .72F, chosen.opacity);
    }

    private void drawBackground(SpellCardDraw draw) {
        if (wheel) {
            for (int i = 0; i < cards.length; i++) {
                if (i != selected && i != previous) background(draw, i);
            }
            background(draw, previous);
        } else {
            // A collapsed deck only shows the two neighbours on each side.
            int limit = cards.length / 2;
            if (spread == 0 && shift == 0) limit = Math.min(2, limit);
            for (int delta = limit; delta >= 1; delta--) {
                int lower = (selected + delta) % cards.length;
                int upper = Math.floorMod(selected - delta, cards.length);
                background(draw, lower);
                if (upper != lower) background(draw, upper);
            }
        }
    }

    private void background(SpellCardDraw draw, int slot) {
        if (layout(slot)) cards[slot].draw(draw, 30, slot, SpellCardDraw.Part.BACKGROUND, 1, 1);
    }

    private boolean layout(int index) {
        CardSlot slot = cards[index];
        float relative = distance(index, selected);
        slot.x = 0;
        slot.scale = 1;
        if (wheel) {
            float eased = smoother(insertion);
            float old = distance(index, previous);
            if (index == selected) {
                float pull = smoother(insertion / .38F);
                float insert = smoother((insertion - .38F) / .62F);
                slot.x = lerp(insert, lerp(pull, -6, 16), 0);
                slot.y = lerp(insert, lerp(pull, collapsedY(old), direction * 4), 0);
                slot.scale = lerp(insert, .96F, 1);
                slot.opacity = 1;
            } else {
                if (index == previous) slot.x = -(float) Math.sin(eased * Math.PI) * 8;
                slot.y = lerp(eased, collapsedY(old), collapsedY(relative));
                slot.opacity = lerp(eased, collapsedOpacity(old), collapsedOpacity(relative));
            }
        } else {
            relative += shift;
            slot.y = lerp(spread, collapsedY(relative), relative * 24);
            float fade = 1 - smoother(Math.abs(slot.y) / Math.max(1, height * .5F - 11));
            slot.opacity = lerp(spread, collapsedOpacity(relative), 1) * lerp(spread, 1, fade);
            if (index == selected) {
                float emphasis = spread * (1 - clamp(Math.abs(slot.y) / 24));
                slot.scale = lerp(emphasis, 1, 1.10F);
            }
        }
        slot.opacity = clamp(slot.opacity * visibility);
        float top = height * .5F - 11 + slot.y;
        return slot.opacity > .001F && top + 22 >= 0 && top <= height;
    }

    private void drawCooldown(SpellCardDraw draw, CardSlot card) {
        if (card.cooldown > 0) {
            float h = 16 * card.cooldown;
            draw.rect(45, COOLDOWN, card.x + 11, card.y + (19 - h * .5F - 11) * card.scale + 11,
                    16 * card.scale, h * card.scale, 0, 0xA6000000);
        }
        float p = progress(card.shineStarted, now, SHINE_MS);
        float alpha = 1 - smoother(p);
        if (alpha <= .001F) return;
        for (int i = 0; i < 8; i++) {
            float local = -5 + p * 26 + (i - 3.5F) * 2;
            if (local < -2 || local > 24) continue;
            draw.rect(46, SHINE, card.x + 11 + (local - 11) * card.scale, card.y + 11,
                    1.2F * card.scale, 20 * card.scale, -35, withAlpha(card.color, 210 * alpha * card.opacity));
        }
    }

    private int distance(int index, int center) {
        return SpellCardAnimationState.signedDistance(index, center, cards.length);
    }

    private static float collapsedY(float relative) {
        return Math.max(-2, Math.min(2, relative)) * 6;
    }

    private static float collapsedOpacity(float relative) {
        return Math.abs(relative) <= 2.001F ? 1 : 0;
    }
}
