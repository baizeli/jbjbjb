package miku.united_as_one.genesis.client.spellhud;

import net.minecraft.Util;

/** Shared clock boundary for input events and rendering of the spell-card HUD. */
public final class SpellCardHudClock {
    private SpellCardHudClock() {}

    public static long nowMillis() {
        // EndingLibrary rewrites Util calls by the containing class name. Keep this call
        // here: inlining it into Iron's Spells mixins would mix raw and virtual clocks.
        return Util.getMillis();
    }
}
