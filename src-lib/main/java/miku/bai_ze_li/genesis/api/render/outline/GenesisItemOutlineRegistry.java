package miku.bai_ze_li.genesis.api.render.outline;

import miku.bai_ze_li.genesis.internal.render.ItemEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

import java.util.Map;

public final class GenesisItemOutlineRegistry {
    private static final ItemEffects<GenesisEffect> EFFECTS = new ItemEffects<>();

    private GenesisItemOutlineRegistry() {
    }

    public static void register(ItemLike item, GenesisEffect effect) {
        register(item.asItem(), effect);
    }

    public static void register(Item item, GenesisEffect effect) {
        if (effect != null) EFFECTS.register(item, effect);
    }

    public static void replace(Map<ResourceLocation, GenesisEffect> effects) {
        EFFECTS.replace(effects);
    }

    @Nullable
    public static GenesisEffect resolve(ItemStack stack) {
        return stack.isEmpty() ? null : resolve(stack.getItem());
    }

    @Nullable
    public static GenesisEffect resolve(Item item) {
        return EFFECTS.get(item);
    }
}
