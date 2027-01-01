package miku.united_as_one.genesis.content.spell;

import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import miku.united_as_one.genesis.Genesis;
import net.minecraft.resources.ResourceLocation;

public abstract class GenesisSpell extends AbstractSpell {
    private final ResourceLocation id;
    private final DefaultConfig defaults;

    protected GenesisSpell(String path, ResourceLocation school, SpellRarity minimum, int maxLevel, double cooldownSeconds) {
        id = Genesis.id(path);
        defaults = new DefaultConfig()
                .setMinRarity(minimum)
                .setSchoolResource(school)
                .setMaxLevel(maxLevel)
                .setCooldownSeconds(cooldownSeconds)
                .build();
    }

    @Override
    public final ResourceLocation getSpellResource() {
        return id;
    }

    @Override
    public final DefaultConfig getDefaultConfig() {
        return defaults;
    }
}
