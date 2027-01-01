package miku.united_as_one.genesis.content.spell.rarity;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;

public final class SpellRarityLevelResolver {
    private SpellRarityLevelResolver() { }

    public static int findFirstExactLevel(AbstractSpell spell, SpellRarity rarity) {
        if (rarity == null) return -1;
        int max = spell.getMaxLevel();
        for (int level = spell.getMinLevel(); level <= max; level++) {
            if (spell.getRarity(level) == rarity) return level;
        }
        return -1;
    }
}
