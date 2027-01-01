package miku.united_as_one.genesis.events;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.spell.attribute.SpellAttributesRegistry;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.UUID;

/**
 * 根据{@code SpellAttributesRegistry.MAX_MANA_PERCENT}同步实体的{@code AttributeRegistry.MAX_MANA}属性
 */
@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AttributeSyncHandler {
    private static final UUID MAX_MANA_PERCENT_UUID = Mth.createInsecureUUID(RandomSource.createNewThreadLocalInstance());
    private static final AttributeModifier DEFAULT_MODIFIER = manaModifier(0.0D);

    private AttributeSyncHandler() {}

    @SubscribeEvent
    public static void syncMaxManaPercentModifier(LivingEvent.LivingTickEvent event) {
        LivingEntity living = event.getEntity();
        if (living.level().isClientSide()) return;

        // Stay on AttributeMap's read path while the modifier is unchanged.
        var attributes = living.getAttributes();
        var mana = AttributeRegistry.MAX_MANA.get();
        boolean present = attributes.hasModifier(mana, MAX_MANA_PERCENT_UUID);
        if (!present && !attributes.hasAttribute(mana)) return;

        double amount = living.getAttributeValue(SpellAttributesRegistry.MAX_MANA_PERCENT.get()) - 1.0D;
        if (present && Double.compare(attributes.getModifierValue(mana, MAX_MANA_PERCENT_UUID), amount) == 0) return;

        var maxMana = living.getAttribute(mana);
        if (maxMana == null) return;
        if (present) maxMana.removeModifier(MAX_MANA_PERCENT_UUID);
        maxMana.addTransientModifier(amount == 0.0D ? DEFAULT_MODIFIER : manaModifier(amount));
    }

    private static AttributeModifier manaModifier(double amount) {
        return new AttributeModifier(
                MAX_MANA_PERCENT_UUID,
                Genesis.MOD_ID + ":max_mana_percent",
                amount,
                AttributeModifier.Operation.MULTIPLY_TOTAL
        );
    }
}
