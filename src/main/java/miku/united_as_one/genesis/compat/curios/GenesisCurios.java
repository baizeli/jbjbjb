package miku.united_as_one.genesis.compat.curios;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

public final class GenesisCurios {
    private static final Map<Level, TickSnapshotCache<LivingEntity, List<ItemStack>>> CLIENT = new IdentityHashMap<>();
    private static final Map<Level, TickSnapshotCache<LivingEntity, List<ItemStack>>> SERVER = new IdentityHashMap<>();

    private GenesisCurios() {}

    private static Map<Level, TickSnapshotCache<LivingEntity, List<ItemStack>>> caches(Level level) {
        return level.isClientSide ? CLIENT : SERVER;
    }

    public static boolean has(@Nullable LivingEntity entity, Predicate<ItemStack> predicate) {
        if (entity == null) return false;
        List<ItemStack> stacks = equipped(entity);
        for (int i = 0; i < stacks.size(); i++) {
            if (predicate.test(stacks.get(i))) return true;
        }
        return false;
    }

    public static boolean has(@Nullable LivingEntity entity, Item item) {
        if (entity == null) return false;
        List<ItemStack> stacks = equipped(entity);
        for (int i = 0; i < stacks.size(); i++) {
            if (stacks.get(i).is(item)) return true;
        }
        return false;
    }

    /** Read-only view of equipped slots for this tick. Cosmetic slots never grant gameplay effects. */
    public static List<ItemStack> equipped(LivingEntity entity) {
        Level level = entity.level();
        var cache = caches(level).computeIfAbsent(level, ignored -> new TickSnapshotCache<>(GenesisCurios::loadEquipped));
        return cache.get(entity, level.getGameTime());
    }

    public static void invalidate(LivingEntity entity) {
        invalidate(entity.level(), entity);
    }

    static void invalidate(Level level, LivingEntity entity) {
        var cache = caches(level).get(level);
        if (cache != null) cache.invalidate(entity);
    }

    public static void unload(Level level) {
        caches(level).remove(level);
    }

    private static List<ItemStack> loadEquipped(LivingEntity entity) {
        var handler = CuriosApi.getCuriosInventory(entity).resolve().orElse(null);
        if (handler == null) return List.of();

        ItemStack first = null;
        ItemStack second = null;
        List<ItemStack> multiple = null;
        for (ICurioStacksHandler group : handler.getCurios().values()) {
            var stacks = group.getStacks();
            for (int i = 0, slots = stacks.getSlots(); i < slots; i++) {
                ItemStack stack = stacks.getStackInSlot(i);
                if (stack.isEmpty()) continue;
                if (first == null) {
                    first = stack;
                    continue;
                }
                if (second == null) {
                    second = stack;
                    continue;
                }
                if (multiple == null) {
                    multiple = new ArrayList<>(4);
                    multiple.add(first);
                    multiple.add(second);
                }
                multiple.add(stack);
            }
        }
        if (multiple != null) return List.copyOf(multiple);
        if (second != null) return List.of(first, second);
        return first == null ? List.of() : List.of(first);
    }
}
