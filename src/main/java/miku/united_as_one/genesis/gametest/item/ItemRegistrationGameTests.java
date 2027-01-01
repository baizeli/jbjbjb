package miku.united_as_one.genesis.gametest.item;

import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.CreativeTabRegistry;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import miku.united_as_one.genesis.content.spell.SpellRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ItemRegistrationGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void creativeCatalog(GameTestHelper helper) {
        var level = helper.getLevel();
        var params = new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), true, level.registryAccess());
        for (var key : List.of(CreativeTabRegistry.GENIUS_GENESIS_BLOCK, CreativeTabRegistry.GENIUS_GENESIS_MATERIAL,
                CreativeTabRegistry.GENIUS_GENESIS_EQUIPMENT, CreativeTabRegistry.GENIUS_GENESIS_SPELL_SCROLL)) {
            var tab = tab(key);
            tab.buildContents(params);
            helper.assertTrue(!tab.getIconItem().isEmpty() && !tab.getDisplayItems().isEmpty(), key.location().toString());
        }
        var material = tab(CreativeTabRegistry.GENIUS_GENESIS_MATERIAL).getDisplayItems();
        var equipment = tab(CreativeTabRegistry.GENIUS_GENESIS_EQUIPMENT).getDisplayItems();
        helper.assertTrue(material.stream().anyMatch(stack -> stack.is(ItemRegistry.STELLAR_DUST.get())), "stellar dust is a material");
        helper.assertTrue(equipment.stream().anyMatch(stack -> stack.is(ItemRegistry.GENESIS_CURSE.get()))
                && equipment.stream().anyMatch(stack -> stack.is(ItemRegistry.ELDRITCH_RUNE_PLUS.get())), "curse and rune are equipment");

        var scrolls = tab(CreativeTabRegistry.GENIUS_GENESIS_SPELL_SCROLL).getDisplayItems();
        var levels = new HashSet<String>();
        for (var scroll : scrolls) {
            var data = ISpellContainer.get(scroll).getSpellAtIndex(0);
            if (levels.isEmpty()) helper.assertTrue(data.getSpell() == SpellRegistry.METEOR.get(), "meteor first");
            helper.assertTrue(levels.add(data.getSpell().getSpellId() + "/" + data.getLevel()), "duplicate scroll");
        }
        for (var entry : SpellRegistry.entries()) {
            var spell = entry.get();
            for (int i = spell.getMinLevel(); i <= spell.getMaxLevel(); i++) {
                helper.assertTrue(levels.remove(spell.getSpellId() + "/" + i), "missing " + entry.getId() + " level " + i);
            }
        }
        helper.assertTrue(levels.isEmpty(), "unexpected spells or levels");
        helper.succeed();
    }

    private static CreativeModeTab tab(ResourceKey<CreativeModeTab> key) {
        return BuiltInRegistries.CREATIVE_MODE_TAB.getOrThrow(key);
    }

    private ItemRegistrationGameTests() {
    }
}
