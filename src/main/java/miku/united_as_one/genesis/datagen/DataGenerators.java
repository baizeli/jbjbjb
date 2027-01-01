package miku.united_as_one.genesis.datagen;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.damage.DamageTypes;
import miku.united_as_one.genesis.content.item.upgrade.UpgradeOrbTypes;
import miku.united_as_one.genesis.datagen.curios.CuriosItemTags;
import miku.united_as_one.genesis.datagen.curios.CuriosSlots;
import miku.united_as_one.genesis.datagen.worldgen.GenesisBiomeTags;
import miku.united_as_one.genesis.datagen.worldgen.WorldgenData;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.world.damagesource.DamageScaling;
import net.minecraft.world.damagesource.DamageType;
import net.minecraftforge.common.data.DatapackBuiltinEntriesProvider;
import net.minecraftforge.data.event.GatherDataEvent;

import java.util.List;
import java.util.Set;

public final class DataGenerators {
    private DataGenerators() {
    }

    public static void gather(GatherDataEvent event) {
        var generator = event.getGenerator();
        var output = generator.getPackOutput();
        var files = event.getExistingFileHelper();
        var server = event.includeServer();
        var registries = WorldgenData.register(new RegistrySetBuilder()
                .add(Registries.DAMAGE_TYPE, DataGenerators::damageTypes)
                .add(UpgradeOrbTypes.KEY, UpgradeOrbs::bootstrap));
        var entries = generator.addProvider(server, new DatapackBuiltinEntriesProvider(
                output, event.getLookupProvider(), registries, Set.of("minecraft", "forge", Genesis.MOD_ID, "irons_spellbooks")));
        var lookup = entries.getRegistryProvider();
        generator.addProvider(server, new GenesisBiomeTags(output, lookup, files));
        generator.addProvider(server, new SpellEffectTags(output, lookup, files));
        generator.addProvider(server, new CuriosItemTags(output, lookup, files));
        generator.addProvider(server, new CuriosSlots(generator));
        generator.addProvider(server, new GenesisConfigs(generator));
        generator.addProvider(server, new ArcaneRecipes(output));
    }

    private static void damageTypes(BootstapContext<DamageType> context) {
        for (var key : List.of(DamageTypes.CHAOS_MAGIC, DamageTypes.CELESTIAL_SOURCE_MAGIC, DamageTypes.BLOOD_FIELD)) {
            context.register(key, new DamageType(key.location().getPath(), DamageScaling.WHEN_CAUSED_BY_LIVING_NON_PLAYER, 0.1F));
        }
    }
}
