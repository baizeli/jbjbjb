package miku.bai_ze_li.genesis.api.equipment;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.ImmutableSetMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;

public final class EquipmentStatsManager {
    private static final EquipmentSlot[] SLOTS = EquipmentSlot.values();
    private static volatile Snapshot snapshot = new Snapshot("", Map.of(), Map.of(), Map.of());

    private EquipmentStatsManager() {
    }

    // Keep one previous generation to remove stale modifiers, never a player or an inventory.
    private record Snapshot(String namespace, Map<ResourceLocation, EquipmentStats> stats,
                            Map<ResourceLocation, CompiledEquipment> items,
                            Map<ResourceLocation, CompiledEquipment> previous) {}

    public record SlotModifiers(Set<Attribute> controlled, ImmutableSetMultimap<Attribute, AttributeModifier> modifiers) {
        static final SlotModifiers EMPTY = new SlotModifiers(Set.of(), ImmutableSetMultimap.of());
    }

    public static Map<ResourceLocation, EquipmentStats> currentStats() {
        return snapshot.stats;
    }

    public static EquipmentStats get(ResourceLocation itemId) {
        return snapshot.stats.get(itemId);
    }

    /** Publish immutable stats and modifiers together. Call after the item and attribute registries are ready. */
    public static synchronized void replace(String namespace, Map<ResourceLocation, EquipmentStats> loaded) {
        var before = snapshot;
        boolean sameNamespace = namespace.equals(before.namespace);
        if (sameNamespace && loaded.equals(before.stats)) return;
        var stats = Map.copyOf(loaded);
        Map<ResourceLocation, CompiledEquipment> items = new HashMap<>();
        stats.forEach((id, value) -> {
            if (value.weapon() == null && value.armor() == null && value.curio() == null) return;
            var compiled = sameNamespace && value.equals(before.stats.get(id)) ? before.items.get(id) : null;
            items.put(id, compiled != null ? compiled : new CompiledEquipment(namespace, id, value));
        });
        snapshot = new Snapshot(namespace, stats, Map.copyOf(items), before.items);
    }

    public static OptionalInt getConfiguredDurability(ItemStack stack) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        var value = id == null ? null : get(id);
        return value != null && value.durability() != null ? OptionalInt.of(value.durability()) : OptionalInt.empty();
    }

    public static double getWeaponAttackDamage(ItemStack stack, double fallback) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        var value = id == null ? null : get(id);
        return value != null && value.weapon() != null ? value.weapon().attackDamage() : fallback;
    }

    /** Use both sets from the same snapshot for the whole attribute event. */
    public static SlotModifiers slotModifiers(ItemStack stack, EquipmentSlot slot) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        return slot(id == null ? null : snapshot.items.get(id), slot);
    }

    private static SlotModifiers slot(CompiledEquipment item, EquipmentSlot slot) {
        return item == null ? SlotModifiers.EMPTY : item.slot(slot);
    }

    public static Multimap<Attribute, AttributeModifier> buildEquipmentModifiers(ItemStack stack, EquipmentSlot slot) {
        return HashMultimap.create(equipmentModifiers(stack, slot));
    }

    public static Multimap<Attribute, AttributeModifier> equipmentModifiers(ItemStack stack, EquipmentSlot slot) {
        return slotModifiers(stack, slot).modifiers();
    }

    public static Set<Attribute> controlledEquipmentAttributes(ItemStack stack, EquipmentSlot slot) {
        return slotModifiers(stack, slot).controlled();
    }

    public static boolean controlsCurio(ItemStack stack) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        var item = id == null ? null : snapshot.items.get(id);
        return item != null && item.hasCurio();
    }

    /** Read-only. A slot's identity is independent of the wearer and the providing mod. */
    public static Multimap<Attribute, AttributeModifier> curioModifiers(ItemStack stack, String slot, int index) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        var item = id == null ? null : snapshot.items.get(id);
        return item == null ? ImmutableSetMultimap.of() : item.curio(slot, index);
    }

    public static void refreshPlayers(Collection<ServerPlayer> players) {
        var view = snapshot;
        for (var player : players) {
            for (var slot : SLOTS) {
                var stack = player.getItemBySlot(slot);
                if (stack.isEmpty()) continue;
                var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
                if (id == null) continue;
                var old = slot(view.previous.get(id), slot);
                var current = slot(view.items.get(id), slot);
                if (old == SlotModifiers.EMPTY && current == SlotModifiers.EMPTY) continue;
                var attributes = player.getAttributes();
                attributes.removeAttributeModifiers(old.modifiers());
                // Restore defaults when a data pack stops overriding the slot or one of its attributes.
                stack.getItem().getDefaultAttributeModifiers(slot).forEach((attribute, modifier) -> {
                    if (!old.controlled().contains(attribute) && !current.controlled().contains(attribute)) return;
                    var instance = player.getAttribute(attribute);
                    if (instance == null) return;
                    instance.removeModifier(modifier.getId());
                    if (!current.controlled().contains(attribute)) instance.addTransientModifier(modifier);
                });
                attributes.addTransientAttributeModifiers(current.modifiers());
            }
        }
    }

    /** The integration enumerates gameplay slots and calls this once per equipped stack after reload. */
    public static void refreshCurio(ServerPlayer player, ItemStack stack, String slot, int index) {
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return;
        var view = snapshot;
        var old = view.previous.get(id);
        var current = view.items.get(id);
        var attributes = player.getAttributes();
        if (old != null && old.hasCurio()) attributes.removeAttributeModifiers(old.curio(slot, index));
        if (current != null && current.hasCurio()) attributes.addTransientAttributeModifiers(current.curio(slot, index));
    }
}
