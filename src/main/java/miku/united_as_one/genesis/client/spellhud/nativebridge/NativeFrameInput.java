package miku.united_as_one.genesis.client.spellhud.nativebridge;

import miku.united_as_one.genesis.client.spellhud.SpellCardAnimationState;

public record NativeFrameInput(int generation, long nowMillis, boolean targetVisible,
                               int selectedIndex, boolean casting, float castProgress,
                               int viewportHeight,
                               SpellCardAnimationState.SelectionSignal selectionSignal,
                               float[] cooldowns) {
    public NativeFrameInput {
        if (generation <= 0) throw new IllegalArgumentException("generation must be positive");
        if (nowMillis < 0L) throw new IllegalArgumentException("time must not be negative");
        if (!Float.isFinite(castProgress))
            throw new IllegalArgumentException("cast progress is not finite");
        if (viewportHeight < 1 || viewportHeight > 16384)
            throw new IllegalArgumentException("viewport height out of range");
        selectionSignal = selectionSignal == null
                ? SpellCardAnimationState.SelectionSignal.NONE : selectionSignal;
        cooldowns = cooldowns == null ? new float[0] : cooldowns.clone();
        if (cooldowns.length > 100) throw new IllegalArgumentException("at most 100 cooldowns are supported");
        for (float cooldown : cooldowns) {
            if (!Float.isFinite(cooldown))
                throw new IllegalArgumentException("cooldown is not finite");
        }
    }

    @Override
    public float[] cooldowns() {
        return cooldowns.clone();
    }
}
