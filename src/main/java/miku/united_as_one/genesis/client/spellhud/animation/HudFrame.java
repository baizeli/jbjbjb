package miku.united_as_one.genesis.client.spellhud.animation;

import miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState;

/** Cooldowns are borrowed for update() only. The engine never stores the array. */
public record HudFrame(int generation, long nowMillis, boolean targetVisible,
                       int selectedIndex, boolean casting, float castProgress,
                       int viewportHeight,
                       SpellCardAnimationState.SelectionSignal selectionSignal,
                       float[] cooldowns) {
    public HudFrame {
        if (generation <= 0) throw new IllegalArgumentException("generation must be positive");
        if (nowMillis < 0L) throw new IllegalArgumentException("time must not be negative");
        if (!Float.isFinite(castProgress))
            throw new IllegalArgumentException("cast progress is not finite");
        if (viewportHeight < 1 || viewportHeight > 16384)
            throw new IllegalArgumentException("viewport height out of range");
        selectionSignal = selectionSignal == null
                ? SpellCardAnimationState.SelectionSignal.NONE : selectionSignal;
        if (cooldowns == null) throw new IllegalArgumentException("missing cooldown values");
    }
}
