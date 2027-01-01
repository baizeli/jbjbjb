package miku.united_as_one.genesis.datagen;

import com.tterrag.registrate.util.entry.ItemEntry;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.item.armor.UpgradeOrbType;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import miku.united_as_one.genesis.content.item.upgrade.UpgradeOrbTypes;
import miku.united_as_one.genesis.content.spell.attribute.SpellAttributesRegistry;
import net.minecraft.data.worldgen.BootstapContext;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

final class UpgradeOrbs {
    private static final double DEFAULT_AMOUNT = 0.05D;
    private static final AttributeModifier.Operation DEFAULT_OPERATION = AttributeModifier.Operation.MULTIPLY_BASE;

    private UpgradeOrbs() {
    }

    static void bootstrap(BootstapContext<UpgradeOrbType> context) {
        add(context, UpgradeOrbTypes.BLOOD_SPELL_PENETRATION,
                SpellAttributesRegistry.BLOOD_SPELL_PENETRATION, ItemRegistry.BLOOD_ORB_PRO);
        add(context, UpgradeOrbTypes.CELESTIAL_SOURCE_SPELL_POWER,
                SpellAttributesRegistry.CELESTIAL_SOURCE_SPELL_POWER, ItemRegistry.CELESTIAL_SOURCE_UPGRADE_ORB);
        add(context, UpgradeOrbTypes.CELESTIAL_SOURCE_SPELL_PENETRATION,
                SpellAttributesRegistry.CELESTIAL_SOURCE_SPELL_PENETRATION, ItemRegistry.CELESTIAL_SOURCE_ORB_PRO);
        add(context, UpgradeOrbTypes.CHAOS_SPELL_POWER,
                SpellAttributesRegistry.CHAOS_SPELL_POWER, ItemRegistry.CHAOS_UPGRADE_ORB);
        add(context, UpgradeOrbTypes.CHAOS_SPELL_PENETRATION,
                SpellAttributesRegistry.CHAOS_SPELL_PENETRATION, ItemRegistry.CHAOS_ORB_PRO);
        add(context, UpgradeOrbTypes.ELDRITCH_SPELL_POWER,
                AttributeRegistry.ELDRITCH_SPELL_POWER, ItemRegistry.ELDRITCH_UPGRADE_ORB);
        add(context, UpgradeOrbTypes.ELDRITCH_SPELL_PENETRATION,
                SpellAttributesRegistry.ELDRITCH_SPELL_PENETRATION, ItemRegistry.ELDRITCH_ORB_PRO);
        add(context, UpgradeOrbTypes.ENDER_SPELL_PENETRATION,
                SpellAttributesRegistry.ENDER_SPELL_PENETRATION, ItemRegistry.ENDER_ORB_PRO);
        add(context, UpgradeOrbTypes.FIRE_SPELL_PENETRATION,
                SpellAttributesRegistry.FIRE_SPELL_PENETRATION, ItemRegistry.FIRE_ORB_PRO);
        add(context, UpgradeOrbTypes.HOLY_SPELL_PENETRATION,
                SpellAttributesRegistry.HOLY_SPELL_PENETRATION, ItemRegistry.HOLY_ORB_PRO);
        add(context, UpgradeOrbTypes.ICE_SPELL_PENETRATION,
                SpellAttributesRegistry.ICE_SPELL_PENETRATION, ItemRegistry.ICE_ORB_PRO);
        add(context, UpgradeOrbTypes.NATURE_SPELL_PENETRATION,
                SpellAttributesRegistry.NATURE_SPELL_PENETRATION, ItemRegistry.NATURE_ORB_PRO);
        add(context, UpgradeOrbTypes.THUNDER_SPELL_PENETRATION,
                SpellAttributesRegistry.THUNDER_SPELL_PENETRATION, ItemRegistry.THUNDER_ORB_PRO);
    }

    private static void add(BootstapContext<UpgradeOrbType> context, ResourceKey<UpgradeOrbType> key,
                            RegistryObject<Attribute> attribute, ItemEntry<? extends Item> container) {
        context.register(key, new UpgradeOrbType(attribute, DEFAULT_AMOUNT, DEFAULT_OPERATION, container::get));
    }
}
