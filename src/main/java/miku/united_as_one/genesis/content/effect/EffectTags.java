package miku.united_as_one.genesis.content.effect;

import miku.united_as_one.genesis.Genesis;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;

public final class EffectTags {
    public static final TagKey<MobEffect> CELESTIAL_SOURCE_EFFECT = TagKey.create(
            Registries.MOB_EFFECT,
            Genesis.id("spell_effect/celestial_source")
    );

    public static final TagKey<MobEffect> CHAOS_EFFECT = TagKey.create(
            Registries.MOB_EFFECT,
            Genesis.id("spell_effect/chaos")
    );

    private EffectTags() {
    }
}
