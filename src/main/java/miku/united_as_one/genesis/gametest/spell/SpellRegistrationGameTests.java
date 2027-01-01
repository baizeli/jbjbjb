package miku.united_as_one.genesis.gametest.spell;

import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.serialization.JsonOps;
import io.redspace.ironsspellbooks.api.config.SpellConfigManager;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.gui.scroll_forge.ScrollForgeMenu;
import io.redspace.ironsspellbooks.item.InkItem;
import io.redspace.ironsspellbooks.registries.BlockRegistry;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import miku.united_as_one.genesis.content.spell.GenesisSpell;
import miku.united_as_one.genesis.content.spell.rarity.InnateRarity;
import miku.united_as_one.genesis.content.spell.rarity.SpellRarityLevelResolver;
import miku.united_as_one.genesis.content.spell.school.SpellSchoolRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.BeforeBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Set;
import java.util.stream.Collectors;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpellRegistrationGameTests {
    @BeforeBatch(batch = Genesis.MOD_ID)
    public static void syncSpellConfig(ServerLevel level) {
        // Iron's activates its loaded config at the first datapack sync. GameTest has no login.
        SpellConfigManager.onDatapackSync(new OnDatapackSyncEvent(level.getServer().getPlayerList(), null));
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void registeredSpellsAndEffects(GameTestHelper helper) {
        var spells = SpellRegistry.REGISTRY.get();
        helper.assertTrue(paths(spells.getKeys()).size() == 22, "baseline contains 22 spell IDs");
        helper.assertTrue(paths(SchoolRegistry.REGISTRY.get().getKeys()).equals(Set.of("chaos", "celestial_source")),
                "custom schools");
        helper.assertTrue(paths(ForgeRegistries.MOB_EFFECTS.getKeys()).equals(Set.of("blood_frenzy", "confusion",
                "siphon", "warped_barrier", "i_fly", "chaos_resistance", "mana_overdraft", "mana_shield")),
                "custom effects");
        helper.assertTrue(paths(ForgeRegistries.ATTRIBUTES.getKeys()).size() == 18, "spell attributes");
        spell(helper, "i_fly", SpellSchoolRegistry.CELESTIAL_SOURCE_RESOURCE, SpellRarity.COMMON, 3, 50);
        spell(helper, "meteor", SpellSchoolRegistry.CELESTIAL_SOURCE_RESOURCE, SpellRarity.LEGENDARY, 5, 15);
        spell(helper, "amenofuwari", SpellSchoolRegistry.CHAOS_RESOURCE, SpellRarity.COMMON, 3, 15);
        spell(helper, "blood_war", SpellSchoolRegistry.CHAOS_RESOURCE, SpellRarity.RARE, 10, 600);
        spell(helper, "blood_control", SpellSchoolRegistry.CHAOS_RESOURCE, SpellRarity.COMMON, 6, 5);
        spell(helper, "blood_frenzy", SpellSchoolRegistry.CHAOS_RESOURCE, SpellRarity.COMMON, 3, 102);
        spell(helper, "blood_ritual", SpellSchoolRegistry.CHAOS_RESOURCE, SpellRarity.LEGENDARY, 1, 120);
        spell(helper, "confusion", SpellSchoolRegistry.CHAOS_RESOURCE, SpellRarity.LEGENDARY, 3, 60);
        spell(helper, "gutrender_puncture", SpellSchoolRegistry.CHAOS_RESOURCE, SpellRarity.COMMON, 3, 20);
        spell(helper, "reverse_plague", SpellSchoolRegistry.CHAOS_RESOURCE, SpellRarity.LEGENDARY, 1, 90);
        spell(helper, "shatter_fist", SpellSchoolRegistry.CHAOS_RESOURCE, SpellRarity.COMMON, 5, 15);
        spell(helper, "siphon", SpellSchoolRegistry.CHAOS_RESOURCE, SpellRarity.COMMON, 5, 50);
        spell(helper, "warped_barrier", SpellSchoolRegistry.CHAOS_RESOURCE, SpellRarity.COMMON, 3, 80);
        spell(helper, "silent_abyssal_realm", SchoolRegistry.ELDRITCH_RESOURCE, SpellRarity.LEGENDARY, 1, 0);
        spell(helper, "summon_warden", SchoolRegistry.ELDRITCH_RESOURCE, SpellRarity.LEGENDARY, 1, 240);
        spell(helper, "iron_spell", SchoolRegistry.EVOCATION_RESOURCE, SpellRarity.COMMON, 10, 2);
        spell(helper, "multi_iron_spell", SchoolRegistry.EVOCATION_RESOURCE, SpellRarity.COMMON, 10, 20);
        spell(helper, "blazing_blade_barrage", SchoolRegistry.FIRE_RESOURCE, SpellRarity.UNCOMMON, 3, 50);
        spell(helper, "summon_keeper", SchoolRegistry.FIRE_RESOURCE, SpellRarity.LEGENDARY, 6, 180);
        spell(helper, "frost_thrust_array", SchoolRegistry.ICE_RESOURCE, SpellRarity.LEGENDARY, 3, 60);
        spell(helper, "snow_burial", SchoolRegistry.ICE_RESOURCE, SpellRarity.LEGENDARY, 1, 240);
        spell(helper, "death_laser", SchoolRegistry.LIGHTNING_RESOURCE, SpellRarity.LEGENDARY, 3, 16);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void spellNamesIconsAndManuscripts(GameTestHelper helper) throws IOException {
        // Use the packaged resources directly. The dedicated server does not load client asset packs.
        var assets = ModList.get().getModFileById(Genesis.MOD_ID).getFile().findResource("assets", Genesis.MOD_ID);
        var en = JsonParser.parseString(Files.readString(assets.resolve("lang/en_us.json"))).getAsJsonObject();
        var zh = JsonParser.parseString(Files.readString(assets.resolve("lang/zh_cn.json"))).getAsJsonObject();
        var spells = SpellRegistry.REGISTRY.get();
        for (var id : paths(spells.getKeys())) {
            var spell = spells.getValue(Genesis.id(id));
            var key = spell.getComponentId();
            helper.assertTrue(en.has(key) && !en.get(key).getAsString().isBlank(), "missing English " + key);
            helper.assertTrue(zh.has(key) && !zh.get(key).getAsString().isBlank(), "missing Chinese " + key);
            var school = spell.getSchoolType();
            if (school == SpellSchoolRegistry.CHAOS.get() || school == SpellSchoolRegistry.CELESTIAL_SOURCE.get()) {
                var guide = key + ".guide";
                helper.assertTrue(en.has(guide) && !en.get(guide).getAsString().isBlank(), "missing English " + guide);
                helper.assertTrue(zh.has(guide) && !zh.get(guide).getAsString().isBlank(), "missing Chinese " + guide);
            }
            var icon = spell.getSpellIconResource();
            helper.assertTrue(icon.getNamespace().equals(Genesis.MOD_ID) && Files.isRegularFile(assets.resolve(icon.getPath())),
                    "missing icon " + icon);
        }
        helper.succeed();
    }

    private static Set<String> paths(Set<ResourceLocation> keys) {
        return keys.stream().filter(id -> id.getNamespace().equals(Genesis.MOD_ID))
                .map(ResourceLocation::getPath).collect(Collectors.toSet());
    }

    private static void spell(GameTestHelper helper, String id, ResourceLocation school, SpellRarity rarity,
                              int maxLevel, int cooldown) {
        var key = Genesis.id(id);
        var spell = SpellRegistry.getSpell(key);
        helper.assertTrue(spell instanceof GenesisSpell && key.equals(spell.getSpellResource()), id + " registry ID");
        var defaults = spell.getDefaultConfig();
        helper.assertTrue(school.equals(defaults.schoolResource) && spell.getSchoolType() == SchoolRegistry.getSchool(school),
                id + " school");
        helper.assertTrue(defaults.maxLevel == maxLevel && defaults.minRarity == rarity
                && defaults.cooldownInSeconds == cooldown, id + " default config");
        helper.assertTrue(spell.getMaxLevel() == maxLevel, id + " active level cap " + spell.getMaxLevel());
        int innate = SpellRarityLevelResolver.findFirstExactLevel(spell, InnateRarity.get());
        helper.assertTrue(innate == (id.equals("blood_control") ? 6 : -1), id + " innate level " + innate);
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void innateInkAndExactScrollLevel(GameTestHelper helper) {
        var blood = SpellRegistry.getSpell(Genesis.id("blood_control"));
        var innate = InnateRarity.get();
        helper.assertTrue(innate.getValue() == 5 && innate.getChatFormatting() == ChatFormatting.YELLOW,
                "innate value and formatting");
        helper.assertTrue(SpellRarity.CODEC.parse(JsonOps.INSTANCE, new JsonPrimitive("innate")).result()
                .orElseThrow() == innate, "codec must include innate");
        helper.assertTrue(SpellRarity.CODEC.encodeStart(JsonOps.INSTANCE, innate).result().orElseThrow()
                .equals(new JsonPrimitive("innate")), "innate serialization");
        helper.assertTrue(blood.getRarity(5) == SpellRarity.LEGENDARY && blood.getRarity(6) == innate,
                "legendary and innate levels");
        helper.assertTrue(InkItem.getInkForRarity(innate) == ItemRegistry.INNATE_INK.get(), "ink lookup");

        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, BlockRegistry.SCROLL_FORGE_BLOCK.get());
        var player = helper.makeMockSurvivalPlayer();
        player.setPos(helper.absolutePos(pos).getCenter());
        var menu = new ScrollForgeMenu(1, player.getInventory(), helper.getBlockEntity(pos));
        menu.getBlankScrollSlot().set(new ItemStack(Items.PAPER));
        menu.getFocusSlot().set(ItemRegistry.TWISTED_CHAOS.asStack());
        menu.getInkSlot().set(ItemRegistry.INNATE_INK.asStack());
        helper.assertTrue(menu.stillValid(player), "nearby forge");
        menu.setRecipeSpell(blood);
        var result = menu.getResultSlot().getItem();
        helper.assertTrue(!result.isEmpty(), "expected innate scroll");
        var slot = ISpellContainer.get(result).getSpellAtIndex(0);
        helper.assertTrue(slot.getSpell() == blood && slot.getLevel() == 6, "exact blood control level");
        menu.setRecipeSpell(SpellRegistry.getSpell(Genesis.id("siphon")));
        helper.assertTrue(menu.getResultSlot().getItem().isEmpty(), "mismatched rarity must clear previous output");
        player.setPos(player.position().add(9, 0, 0));
        helper.assertTrue(!menu.stillValid(player), "forge range limit");
        helper.succeed();
    }

    private SpellRegistrationGameTests() {
    }
}
