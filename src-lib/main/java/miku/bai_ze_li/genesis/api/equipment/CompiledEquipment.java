package miku.bai_ze_li.genesis.api.equipment;

import com.google.common.collect.ImmutableSetMultimap;
import miku.bai_ze_li.genesis.api.equipment.EquipmentStatsManager.SlotModifiers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

final class CompiledEquipment {
    private final String namespace;
    private final ResourceLocation id;
    private final EquipmentStats stats;
    private final SlotModifiers weapon;
    private final SlotModifiers armor;
    private final EquipmentSlot armorSlot;
    private volatile CurioSlot lastCurio;

    private record CurioSlot(String name, int index, ImmutableSetMultimap<Attribute, AttributeModifier> modifiers) {}

    CompiledEquipment(String namespace, ResourceLocation id, EquipmentStats stats) {
        this.namespace = namespace;
        this.id = id;
        this.stats = stats;
        weapon = stats.weapon() == null ? SlotModifiers.EMPTY : compileWeapon(stats.weapon());
        armorSlot = stats.armor() != null && ForgeRegistries.ITEMS.getValue(id) instanceof ArmorItem item
                ? item.getEquipmentSlot() : null;
        armor = armorSlot == null ? SlotModifiers.EMPTY : compileArmor(stats.armor());
    }

    SlotModifiers slot(EquipmentSlot slot) {
        if (slot == EquipmentSlot.MAINHAND) return weapon;
        return slot == armorSlot ? armor : SlotModifiers.EMPTY;
    }

    boolean hasCurio() {
        return stats.curio() != null;
    }

    ImmutableSetMultimap<Attribute, AttributeModifier> curio(String name, int index) {
        if (!hasCurio()) return ImmutableSetMultimap.of();
        var last = lastCurio;
        if (last != null && last.index == index && last.name.equals(name)) return last.modifiers;
        var modifiers = new Modifiers("curio:" + name + ":" + index).build(false);
        lastCurio = new CurioSlot(name, index, modifiers);
        return modifiers;
    }

    private SlotModifiers compileWeapon(EquipmentStats.WeaponStats weapon) {
        var modifiers = new Modifiers(EquipmentSlot.MAINHAND.getName());
        modifiers.add(Attributes.ATTACK_DAMAGE, EquipmentStatAttributes.ATTACK_DAMAGE, weapon.attackDamage());
        modifiers.add(Attributes.ATTACK_SPEED, EquipmentStatAttributes.ATTACK_SPEED, weapon.attackSpeed());
        var result = modifiers.build(false);
        return new SlotModifiers(result.keySet(), result);
    }

    private SlotModifiers compileArmor(EquipmentStats.ArmorStats armor) {
        var modifiers = new Modifiers(armorSlot.getName());
        modifiers.add(Attributes.ARMOR, EquipmentStatAttributes.ARMOR, armor.armor());
        modifiers.add(Attributes.ARMOR_TOUGHNESS, EquipmentStatAttributes.ARMOR_TOUGHNESS, armor.armorToughness());
        if (armor.knockbackResistance() != 0) {
            modifiers.add(Attributes.KNOCKBACK_RESISTANCE, EquipmentStatAttributes.KNOCKBACK_RESISTANCE, armor.knockbackResistance());
        }
        var result = modifiers.build(true);
        var controlled = new HashSet<>(result.keySet());
        controlled.add(Attributes.KNOCKBACK_RESISTANCE);
        return new SlotModifiers(Set.copyOf(controlled), result);
    }

    private final class Modifiers {
        private final ImmutableSetMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableSetMultimap.builder();
        private final String prefix;

        Modifiers(String slot) {
            prefix = namespace + "|" + id + "|" + slot + "|";
        }

        void add(Attribute attribute, ResourceLocation key, double amount) {
            add(attribute, key, amount, AttributeModifier.Operation.ADDITION);
        }

        void add(Attribute attribute, ResourceLocation key, double amount, AttributeModifier.Operation operation) {
            var uuid = UUID.nameUUIDFromBytes((prefix + key).getBytes(StandardCharsets.UTF_8));
            builder.put(attribute, new AttributeModifier(uuid, namespace + "." + key, amount, operation));
        }

        ImmutableSetMultimap<Attribute, AttributeModifier> build(boolean skipArmor) {
            for (var entry : stats.attributes()) {
                var attribute = ForgeRegistries.ATTRIBUTES.getValue(entry.attribute());
                if (attribute == null) continue;
                if (skipArmor && (attribute == Attributes.ARMOR || attribute == Attributes.ARMOR_TOUGHNESS)) continue;
                add(attribute, entry.attribute(), entry.amount(), entry.operation());
            }
            return builder.build();
        }
    }
}
