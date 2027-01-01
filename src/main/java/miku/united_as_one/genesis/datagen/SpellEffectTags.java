package miku.united_as_one.genesis.datagen;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.effect.EffectRegistry;
import miku.united_as_one.genesis.content.effect.EffectTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.CompletableFuture;

final class SpellEffectTags extends TagsProvider<MobEffect> {
    SpellEffectTags(
            PackOutput output,
            CompletableFuture<HolderLookup.Provider> lookupProvider,
            ExistingFileHelper existingFileHelper
    ) {
        super(output, Registries.MOB_EFFECT, lookupProvider, Genesis.MOD_ID, existingFileHelper);
    }

    @Override
    protected void addTags(@NotNull HolderLookup.Provider provider) {
        tag(EffectTags.CELESTIAL_SOURCE_EFFECT);
        tag(EffectTags.CHAOS_EFFECT).add(EffectRegistry.BLOOD_FRENZY.getKey());
    }
}
