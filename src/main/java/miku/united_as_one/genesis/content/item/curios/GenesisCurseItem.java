package miku.united_as_one.genesis.content.item.curios;

import io.redspace.ironsspellbooks.api.spells.IPresetSpellContainer;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import miku.united_as_one.genesis.compat.curios.GenesisCurios;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;
import top.theillusivec4.curios.api.type.capability.ICurioItem;


public class GenesisCurseItem extends Item implements ICurioItem, IPresetSpellContainer {
    public GenesisCurseItem(Properties properties) {
        super(properties.stacksTo(1).fireResistant());
    }

    public boolean isEquippedBy(@Nullable LivingEntity entity) {
        return isEquippedBy(entity, this);
    }

    public static boolean isEquippedBy(@Nullable LivingEntity entity, Item item) {
        return GenesisCurios.has(entity, item);
    }

    @Override
    public ICurio.SoundInfo getEquipSound(SlotContext slotContext, ItemStack stack) {
        return new ICurio.SoundInfo(SoundEvents.ARMOR_EQUIP_CHAIN, 1.0F, 1.0F);
    }

    @Override
    public void initializeSpellContainer(ItemStack stack) {
        if (!ISpellContainer.isSpellContainer(stack)) {
            ISpellContainer.set(stack, ISpellContainer.create(100, true, true));
        }
    }
}
