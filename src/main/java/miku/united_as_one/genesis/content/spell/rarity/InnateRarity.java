package miku.united_as_one.genesis.content.spell.rarity;

import io.redspace.ironsspellbooks.api.spells.SpellRarity;

public final class InnateRarity {
    private static final SpellRarity INNATE = SpellRarity.valueOf("INNATE");

    private InnateRarity() {
    }

    public static SpellRarity get() {
        return INNATE;
    }

    public static boolean is(SpellRarity rarity) {
        return rarity == INNATE;
    }
}
