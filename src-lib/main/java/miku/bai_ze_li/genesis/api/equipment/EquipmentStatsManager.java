package miku.bai_ze_li.genesis.api.equipment;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.google.common.collect.ImmutableSetMultimap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public final class EquipmentStatsManager {
    private static Supplier<Collection<EquipmentStatsConfig>> configSupplier = Set::of;
    private static String modifierNamespace = "genesis_api";
    // Publish configuration and its derived modifiers together to both logical sides.
    private static volatile Snapshot snapshot = new Snapshot(modifierNamespace, Map.of(), Map.of(), Map.of());

    private record Snapshot(String namespace, Map<ResourceLocation, EquipmentStats> stats,
                            Map<ResourceLocation, EquipmentStats> previous, Map<ResourceLocation, Compiled> items) {}

    private record CurioSlot(String name, int index, Multimap<Attribute, AttributeModifier> modifiers) {}

    private static final class Compiled {
        final Map<EquipmentSlot, Multimap<Attribute, AttributeModifier>> equipment = new EnumMap<>(EquipmentSlot.class);
        final Map<EquipmentSlot, Set<Attribute>> controlled = new EnumMap<>(EquipmentSlot.class);
        // Only the most recently used slot per item. Never retain SlotContext or a player.
        volatile CurioSlot lastCurio;
    }


    private EquipmentStatsManager() {
    }

    public static Map<ResourceLocation, EquipmentStats> currentStats() {
        return snapshot.stats;
    }

    public static EquipmentStats get(ResourceLocation itemId) {
        return snapshot.stats.get(itemId);
    }

    public static void configure(String modifierNamespace, Supplier<Collection<EquipmentStatsConfig>> configSupplier) {
        EquipmentStatsManager.modifierNamespace = modifierNamespace;
        EquipmentStatsManager.configSupplier = configSupplier;
    }

    public static synchronized void rebuildFromConfig() {
        Map<ResourceLocation, EquipmentStats> loaded = new LinkedHashMap<>();
        for (EquipmentStatsConfig config : configSupplier.get()) {
            ResourceLocation id = config.getID();
            if (id == null) {
                continue;
            }
            try {
                loaded.put(id, config.toStats());
            } catch (RuntimeException ignored) {
            }
        }
        if (modifierNamespace.equals(snapshot.namespace) && loaded.equals(snapshot.stats)) return;
        Map<ResourceLocation, Compiled> items = new LinkedHashMap<>();
        loaded.forEach((id, stats) -> {
            var compiled = new Compiled();
            if (hasWeapon(stats)) compileSlot(compiled, id, stats, EquipmentSlot.MAINHAND);
            if (hasArmor(stats) && ForgeRegistries.ITEMS.getValue(id) instanceof ArmorItem armor) {
                compileSlot(compiled, id, stats, armor.getEquipmentSlot());
            }
            items.put(id, compiled);
        });

        snapshot = new Snapshot(modifierNamespace, Map.copyOf(loaded), snapshot.stats, Map.copyOf(items));
    }

    public static void refreshPlayers(Collection<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = player.getItemBySlot(slot);
                if (stack.isEmpty()) {
                    continue;
                }
                ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
                if (itemId == null) {
                    continue;
                }
                removeGeneratedEquipmentModifiers(player, itemId, stack, slot);
                Multimap<Attribute, AttributeModifier> modifiers = equipmentModifiers(stack, slot);
                if (!modifiers.isEmpty()) {
                    player.getAttributes().addTransientAttributeModifiers(modifiers);
                }
            }
            refreshCurios(player);
        }
    }

    public static OptionalInt getConfiguredDurability(ItemStack stack) {
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        EquipmentStats itemStats = itemId == null ? null : get(itemId);
        return itemStats != null && itemStats.durability() != null
                ? OptionalInt.of(itemStats.durability())
                : OptionalInt.empty();
    }

    public static Multimap<Attribute, AttributeModifier> buildEquipmentModifiers(ItemStack stack, EquipmentSlot slot) {
        var modifiers = equipmentModifiers(stack, slot);
        return modifiers.isEmpty() ? HashMultimap.create() : HashMultimap.create(modifiers);
    }

    /** Read-only view for attribute events. */
    public static Multimap<Attribute, AttributeModifier> equipmentModifiers(ItemStack stack, EquipmentSlot slot) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        var item = id == null ? null : snapshot.items.get(id);
        return item == null ? ImmutableSetMultimap.of() : item.equipment.getOrDefault(slot, ImmutableSetMultimap.of());
    }

    private static void compileSlot(Compiled item, ResourceLocation itemId, EquipmentStats itemStats, EquipmentSlot slot) {
        Multimap<Attribute, AttributeModifier> modifiers = HashMultimap.create();
        if (slot == EquipmentSlot.MAINHAND && itemStats.weapon() != null) {
            addModifier(modifiers, itemId, slot.getName(), Attributes.ATTACK_DAMAGE, EquipmentStatAttributes.ATTACK_DAMAGE,
                    itemStats.weapon().attackDamage(), AttributeModifier.Operation.ADDITION);
            addModifier(modifiers, itemId, slot.getName(), Attributes.ATTACK_SPEED, EquipmentStatAttributes.ATTACK_SPEED,
                    itemStats.weapon().attackSpeed(), AttributeModifier.Operation.ADDITION);
            addConfiguredAttributes(modifiers, itemId, slot.getName(), itemStats, false);
        }

        if (itemStats.armor() != null && ForgeRegistries.ITEMS.getValue(itemId) instanceof ArmorItem armor
                && armor.getEquipmentSlot() == slot) {
            addModifier(modifiers, itemId, slot.getName(), Attributes.ARMOR, EquipmentStatAttributes.ARMOR,
                    itemStats.armor().armor(), AttributeModifier.Operation.ADDITION);
            addModifier(modifiers, itemId, slot.getName(), Attributes.ARMOR_TOUGHNESS, EquipmentStatAttributes.ARMOR_TOUGHNESS,
                    itemStats.armor().armorToughness(), AttributeModifier.Operation.ADDITION);
            if (itemStats.armor().knockbackResistance() != 0.0D) {
                addModifier(modifiers, itemId, slot.getName(), Attributes.KNOCKBACK_RESISTANCE, EquipmentStatAttributes.KNOCKBACK_RESISTANCE,
                        itemStats.armor().knockbackResistance(), AttributeModifier.Operation.ADDITION);
            }
            addConfiguredAttributes(modifiers, itemId, slot.getName(), itemStats, true);
        }
        item.equipment.put(slot, ImmutableSetMultimap.copyOf(modifiers));
        Set<Attribute> controlled = new HashSet<>(modifiers.keySet());
        if (hasArmor(itemStats) && ForgeRegistries.ITEMS.getValue(itemId) instanceof ArmorItem armor
                && armor.getEquipmentSlot() == slot) {
            controlled.add(Attributes.KNOCKBACK_RESISTANCE);
        }
        item.controlled.put(slot, Set.copyOf(controlled));
    }

    public static Multimap<Attribute, AttributeModifier> buildCurioModifiers(ItemStack stack, SlotContext slotContext) {
        var modifiers = curioModifiers(stack, slotContext);
        return modifiers.isEmpty() ? HashMultimap.create() : HashMultimap.create(modifiers);
    }

    /** Read-only view. The generated UUID depends on the slot name and index, not the wearer. */
    public static Multimap<Attribute, AttributeModifier> curioModifiers(ItemStack stack, SlotContext slot) {
        var current = snapshot;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null || !hasCurio(current.stats.get(id))) return ImmutableSetMultimap.of();
        Compiled item = current.items.get(id);
        CurioSlot last = item.lastCurio;
        if (last != null && last.index == slot.index() && last.name.equals(slot.identifier())) {
            return last.modifiers;
        }
        Multimap<Attribute, AttributeModifier> modifiers = HashMultimap.create();
        addConfiguredAttributes(modifiers, id, curioSlotKey(slot), current.stats.get(id), false);
        var result = ImmutableSetMultimap.copyOf(modifiers);
        item.lastCurio = new CurioSlot(slot.identifier(), slot.index(), result);
        return result;
    }

    public static boolean controlsCurio(ItemStack stack) {
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        EquipmentStats itemStats = itemId == null ? null : get(itemId);
        return itemStats != null && itemStats.curio() != null;
    }

    public static Set<Attribute> controlledEquipmentAttributes(ItemStack stack, EquipmentSlot slot) {
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        var item = id == null ? null : snapshot.items.get(id);
        return item == null ? Set.of() : item.controlled.getOrDefault(slot, Set.of());
    }

    public static double getWeaponAttackDamage(ItemStack stack, double fallback) {
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
        EquipmentStats itemStats = itemId == null ? null : get(itemId);
        return itemStats != null && itemStats.weapon() != null ? itemStats.weapon().attackDamage() : fallback;
    }

    private static void refreshCurios(ServerPlayer player) {
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            for (ICurioStacksHandler stacksHandler : handler.getCurios().values()) {
                for (int index = 0; index < stacksHandler.getStacks().getSlots(); index++) {
                    ItemStack stack = stacksHandler.getStacks().getStackInSlot(index);
                    if (stack.isEmpty()) {
                        continue;
                    }
                    ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(stack.getItem());
                    if (itemId == null) {
                        continue;
                    }
                    SlotContext slotContext = new SlotContext(stacksHandler.getIdentifier(), player, index, false, true);
                    removeGeneratedCurioModifiers(player, itemId, slotContext);
                    Multimap<Attribute, AttributeModifier> modifiers = curioModifiers(stack, slotContext);
                    if (!modifiers.isEmpty()) {
                        player.getAttributes().addTransientAttributeModifiers(modifiers);
                    }
                }
            }
        });
    }

    private static boolean hasWeapon(EquipmentStats itemStats) {
        return itemStats != null && itemStats.weapon() != null;
    }

    private static boolean hasArmor(EquipmentStats itemStats) {
        return itemStats != null && itemStats.armor() != null;
    }

    private static boolean hasCurio(EquipmentStats itemStats) {
        return itemStats != null && itemStats.curio() != null;
    }

    private static void addConfiguredAttributes(
            Multimap<Attribute, AttributeModifier> modifiers,
            ResourceLocation itemId,
            String slotKey,
            EquipmentStats itemStats,
            boolean skipArmorAttributes
    ) {
        for (EquipmentStats.AttributeStat attributeStat : itemStats.attributes()) {
            Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(attributeStat.attribute());
            if (attribute == null) {
                continue;
            }
            if (skipArmorAttributes && (attribute == Attributes.ARMOR || attribute == Attributes.ARMOR_TOUGHNESS)) {
                continue;
            }
            addModifier(modifiers, itemId, slotKey, attribute, attributeStat.attribute(),
                    attributeStat.amount(), attributeStat.operation());
        }
    }

    private static void addAttributeIds(Set<ResourceLocation> ids, EquipmentStats itemStats) {
        if (itemStats != null) {
            itemStats.attributes().forEach(attribute -> ids.add(attribute.attribute()));
        }
    }

    private static Set<Attribute> resolveAttributes(Set<ResourceLocation> ids) {
        Set<Attribute> result = new HashSet<>();
        for (ResourceLocation id : ids) {
            Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(id);
            if (attribute != null) {
                result.add(attribute);
            }
        }
        return result;
    }

    private static void removeGeneratedEquipmentModifiers(ServerPlayer player, ResourceLocation itemId, ItemStack stack, EquipmentSlot slot) {
        Set<ResourceLocation> attributeIds = new HashSet<>();
        var view = snapshot;
        EquipmentStats current = view.stats.get(itemId);
        EquipmentStats previous = view.previous.get(itemId);

        if (hasWeapon(current) || hasWeapon(previous)) {
            attributeIds.add(EquipmentStatAttributes.ATTACK_DAMAGE);
            attributeIds.add(EquipmentStatAttributes.ATTACK_SPEED);
            addAttributeIds(attributeIds, current);
            addAttributeIds(attributeIds, previous);
        }
        if (hasArmor(current) || hasArmor(previous)) {
            attributeIds.add(EquipmentStatAttributes.ARMOR);
            attributeIds.add(EquipmentStatAttributes.ARMOR_TOUGHNESS);
            attributeIds.add(EquipmentStatAttributes.KNOCKBACK_RESISTANCE);
            addAttributeIds(attributeIds, current);
            addAttributeIds(attributeIds, previous);
        }

        removeModifiers(player, itemId, slot.getName(), attributeIds);
        removeOriginalModifiers(player, stack, slot, resolveAttributes(attributeIds));
    }

    private static void removeGeneratedCurioModifiers(ServerPlayer player, ResourceLocation itemId, SlotContext slotContext) {
        Set<ResourceLocation> attributeIds = new HashSet<>();
        var view = snapshot;
        EquipmentStats current = view.stats.get(itemId);
        EquipmentStats previous = view.previous.get(itemId);

        if (hasCurio(current) || hasCurio(previous)) {
            addAttributeIds(attributeIds, current);
            addAttributeIds(attributeIds, previous);
        }

        removeModifiers(player, itemId, curioSlotKey(slotContext), attributeIds);
    }

    private static void removeModifiers(ServerPlayer player, ResourceLocation itemId, String slotKey, Set<ResourceLocation> attributeIds) {
        for (ResourceLocation attributeId : attributeIds) {
            Attribute attribute = ForgeRegistries.ATTRIBUTES.getValue(attributeId);
            if (attribute == null) {
                continue;
            }
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null) {
                instance.removeModifier(uuidFor(itemId, slotKey, attributeId));
            }
        }
    }

    private static void removeOriginalModifiers(ServerPlayer player, ItemStack stack, EquipmentSlot slot, Set<Attribute> attributes) {
        if (attributes.isEmpty()) {
            return;
        }
        stack.getItem().getDefaultAttributeModifiers(slot).forEach((attribute, modifier) -> {
            if (!attributes.contains(attribute)) {
                return;
            }
            AttributeInstance instance = player.getAttribute(attribute);
            if (instance != null) {
                instance.removeModifier(modifier.getId());
            }
        });
    }

    private static void addModifier(
            Multimap<Attribute, AttributeModifier> modifiers,
            ResourceLocation itemId,
            String slotKey,
            Attribute attribute,
            ResourceLocation attributeId,
            double amount,
            AttributeModifier.Operation operation
    ) {
        modifiers.put(attribute, new AttributeModifier(
                uuidFor(itemId, slotKey, attributeId),
                modifierNamespace + "." + attributeId,
                amount,
                operation
        ));
    }

    private static String curioSlotKey(SlotContext slotContext) {
        return "curio:" + slotContext.identifier() + ":" + slotContext.index();
    }

    private static UUID uuidFor(ResourceLocation itemId, String slotKey, ResourceLocation attributeId) {
        String key = modifierNamespace + "|" + itemId + "|" + slotKey + "|" + attributeId;
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }
}
