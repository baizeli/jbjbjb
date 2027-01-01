package miku.united_as_one.genesis.content.item.curios.rune;

import miku.united_as_one.genesis.compat.curios.GenesisCurios;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

public enum RuneType implements Predicate<ItemStack> {
    LIGHTNING, NATURE, ENDER, HOLY, ICE, BLOOD, FIRE, ELDRITCH;

    public boolean equippedBy(@Nullable Entity entity) {
        return entity instanceof LivingEntity living && GenesisCurios.has(living, this);
    }

    @Override
    public boolean test(ItemStack stack) {
        return stack.getItem() instanceof RunePlusItem item && item.type() == this;
    }
}
