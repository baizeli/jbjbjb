package miku.united_as_one.genesis.content.item.curios.rune;

import miku.united_as_one.genesis.compat.curios.GenesisCurios;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

public enum RuneType {
    LIGHTNING, NATURE, ENDER, HOLY, ICE, BLOOD, FIRE, ELDRITCH;

    public boolean equippedBy(@Nullable Entity entity) {
        if (!(entity instanceof LivingEntity living)) return false;
        var stacks = GenesisCurios.equipped(living);
        for (int i = 0; i < stacks.size(); i++) {
            if (stacks.get(i).getItem() instanceof RunePlusItem item && item.type() == this) return true;
        }
        return false;
    }
}
