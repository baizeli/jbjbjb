package miku.united_as_one.genesis.gametest.data;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.damage.DamageTypes;
import miku.united_as_one.genesis.content.effect.EffectRegistry;
import miku.united_as_one.genesis.content.effect.EffectTags;
import miku.united_as_one.genesis.content.item.upgrade.UpgradeOrbTypes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RegistryDataGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void registeredContentAndDataPacks(GameTestHelper helper) {
        helper.assertTrue(own(ForgeRegistries.ITEMS.getKeys()).size() == 228, "item IDs");
        helper.assertTrue(own(ForgeRegistries.BLOCKS.getKeys()).size() == 116, "block states");
        helper.assertTrue(own(ForgeRegistries.FLUIDS.getKeys()).size() == 7, "flowing fluids and innate ink");
        helper.assertTrue(own(ForgeRegistries.PARTICLE_TYPES.getKeys()).equals(Set.of(
                "glow_cube", "overlord_particle", "flying_swallow_trail")), "particle providers");
        helper.assertTrue(own(ForgeRegistries.SOUND_EVENTS.getKeys()).equals(Set.of(
                "girl_a", "evasion", "van_sh_hit", "cute_hit", "chaos_cast", "celestia_source", "culinary",
                "battle_sanctuary")), "sound definitions");
        var level = helper.getLevel();
        var access = level.registryAccess();
        for (var type : List.of(DamageTypes.CHAOS_MAGIC, DamageTypes.CELESTIAL_SOURCE_MAGIC, DamageTypes.BLOOD_FIELD)) {
            var damage = access.registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(type);
            helper.assertTrue(damage.msgId().equals(type.location().getPath()) && damage.exhaustion() == 0.1F,
                    "damage data " + type.location());
        }
        helper.assertTrue(own(access.registryOrThrow(UpgradeOrbTypes.KEY).keySet()).size() == 13, "upgrade orb types");
        helper.assertTrue(EffectRegistry.BLOOD_FRENZY.getHolder().orElseThrow().is(EffectTags.CHAOS_EFFECT),
                "effect tag and registry agree");
        for (String path : List.of("arcane_workbench/test_recipe", "arcane_cauldron/test_diamond",
                "alchemist_cauldron/fill_innate_ink", "alchemist_cauldron/empty_innate_ink", "alchemist_cauldron/brew_innate_ink")) {
            helper.assertTrue(level.getRecipeManager().byKey(Genesis.id(path)).isPresent(), "loaded " + path);
        }
        helper.succeed();
    }

    private static Set<String> own(Set<ResourceLocation> keys) {
        return keys.stream().filter(id -> id.getNamespace().equals(Genesis.MOD_ID))
                .map(ResourceLocation::getPath).collect(Collectors.toSet());
    }
}
