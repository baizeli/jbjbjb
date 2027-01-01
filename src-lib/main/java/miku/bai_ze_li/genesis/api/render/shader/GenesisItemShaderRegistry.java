package miku.bai_ze_li.genesis.api.render.shader;

import miku.bai_ze_li.genesis.internal.render.ItemEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

public final class GenesisItemShaderRegistry {
    private static final ItemEffects<GenesisItemShaderEffect> EFFECTS = new ItemEffects<>();
    private static final CopyOnWriteArrayList<Function<ItemStack, GenesisItemShaderEffect>> RESOLVERS =
            new CopyOnWriteArrayList<>();

    private GenesisItemShaderRegistry() {
    }

    public static void register(ItemLike item, GenesisItemShaderEffect effect) {
        register(item.asItem(), effect);
    }

    public static void register(Item item, GenesisItemShaderEffect effect) {
        EFFECTS.register(item, effect);
    }

    public static void replace(Map<ResourceLocation, GenesisItemShaderEffect> effects) {
        EFFECTS.replace(effects);
    }

    public static void registerResolver(Function<ItemStack, @Nullable GenesisItemShaderEffect> resolver) {
        RESOLVERS.add(resolver);
    }

    @Nullable
    public static GenesisItemShaderEffect resolve(ItemStack stack) {
        var effect = EFFECTS.get(stack.getItem());
        if (effect != null) return effect;
        for (int i = 0, n = RESOLVERS.size(); i < n; i++) {
            effect = RESOLVERS.get(i).apply(stack);
            if (effect != null) return effect;
        }
        return null;
    }
}
