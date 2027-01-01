package miku.united_as_one.genesis.content.item;

import io.redspace.ironsspellbooks.api.item.IScroll;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.ISpellContainerMutable;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import miku.united_as_one.genesis.content.spell.SpellRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

import static io.redspace.ironsspellbooks.registries.ItemRegistry.SCROLL;

public final class CreativeTabRegistry {

    public static final ResourceKey<CreativeModeTab> GENIUS_GENESIS_BLOCK = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB, Genesis.id("block"));
    public static final ResourceKey<CreativeModeTab> GENIUS_GENESIS_MATERIAL = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB, Genesis.id("material"));
    public static final ResourceKey<CreativeModeTab> GENIUS_GENESIS_EQUIPMENT = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB, Genesis.id("equipment"));
    public static final ResourceKey<CreativeModeTab> GENIUS_GENESIS_SPELL_SCROLL = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB, Genesis.id("spell_scroll"));

    private CreativeTabRegistry() {
    }

    static void register() {
        Genesis.L2_REGISTRATE.buildModCreativeTab("block", "itemGroup." + Genesis.MOD_ID + ".block", builder -> builder
                .icon(BlockRegistry.CELESTIAL_SOURCE_BLOCK::asStack));
        Genesis.L2_REGISTRATE.buildModCreativeTab("material", "itemGroup." + Genesis.MOD_ID + ".material", builder -> builder
                .icon(ItemRegistry.CREATE_STAR::asStack));
        Genesis.L2_REGISTRATE.buildModCreativeTab("equipment", "itemGroup." + Genesis.MOD_ID + ".equipment", builder -> builder
                .icon(ItemRegistry.MITHRIL_SWORD::asStack));
        Genesis.L2_REGISTRATE.buildModCreativeTab("spell_scroll", "itemGroup." + Genesis.MOD_ID + ".spell_scroll", builder -> builder
                .icon(() -> createScrollWithSpell(SpellRegistry.METEOR.get(), 1))
                .displayItems((params, output) -> addScrolls(output)));

        Genesis.L2_REGISTRATE.defaultCreativeTab(CreativeModeTabs.SEARCH);
    }

    private static void addScrolls(CreativeModeTab.Output output) {
        // Meteor is the tab icon and has always headed the list, ahead of I Fly.
        addLevels(output, SpellRegistry.METEOR.get());
        for (var entry : SpellRegistry.entries()) {
            if (entry != SpellRegistry.METEOR) addLevels(output, entry.get());
        }
    }

    private static void addLevels(CreativeModeTab.Output output, AbstractSpell spell) {
        int maxLevel = spell.getMaxLevel();
        for (int level = spell.getMinLevel(); level <= maxLevel; level++) {
            output.accept(createScrollWithSpell(spell, level));
        }
    }

    private static ItemStack createScrollWithSpell(AbstractSpell spell, int level) {
        ItemStack scrollStack = new ItemStack(SCROLL.get());
        if (scrollStack.getItem() instanceof IScroll) {
            ISpellContainerMutable container = ISpellContainer.create(1, false, false).mutableCopy();
            container.addSpellAtIndex(spell, level, 0, true);
            ISpellContainer.set(scrollStack, container.toImmutable());
        }
        return scrollStack;
    }
}
