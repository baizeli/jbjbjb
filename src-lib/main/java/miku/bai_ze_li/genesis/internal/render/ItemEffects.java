package miku.bai_ze_li.genesis.internal.render;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Resolve registry names on reload. Explicit bindings always precede data pack entries. */
public final class ItemEffects<T> {
    private final Map<Item, T> direct = new ConcurrentHashMap<>();
    private volatile Map<Item, T> configured = Map.of();

    public void register(Item item, T effect) {
        direct.put(item, effect);
    }

    public void replace(Map<ResourceLocation, T> effects) {
        Map<Item, T> resolved = new HashMap<>();
        effects.forEach((id, value) -> {
            if (ForgeRegistries.ITEMS.containsKey(id)) {
                var item = ForgeRegistries.ITEMS.getValue(id);
                if (item != null) resolved.put(item, value);
            }
        });
        configured = Map.copyOf(resolved);
    }

    @Nullable
    public T get(Item item) {
        T explicit = direct.get(item);
        return explicit != null ? explicit : configured.get(item);
    }
}
