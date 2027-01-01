package miku.united_as_one.genesis.content.item.spell;

import miku.bai_ze_li.genesis.api.annotation.GenesisTooltipParticles;

@GenesisTooltipParticles
public class CelestialSourceSpellBook extends GenesisSpellBook {
    public CelestialSourceSpellBook() {
        this(bookProperties());
    }

    public CelestialSourceSpellBook(Properties properties) {
        super(15, properties);
    }
}
