package miku.united_as_one.genesis.gametest.lib;

import com.mojang.authlib.GameProfile;
import miku.bai_ze_li.genesis.api.equipment.EquipmentStats;
import miku.bai_ze_li.genesis.api.equipment.EquipmentStatsManager;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.data.equipment.EquipmentStatsConfig;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EquipmentGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void replaceAndRemoveEquipment(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ReloadGear"));
        var initial = EquipmentStatsManager.currentStats();
        var loaded = new HashMap<>(initial);
        var sword = new ItemStack(Items.IRON_SWORD);
        var slot = EquipmentSlot.MAINHAND;
        player.setItemSlot(slot, sword);
        var defaults = sword.getAttributeModifiers(slot);
        player.getAttributes().addTransientAttributeModifiers(defaults);
        double normal = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double base = player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
        var key = ForgeRegistries.ITEMS.getKey(sword.getItem());
        try {
            loaded.put(key, EquipmentStats.weapon(812, 11, -2.1));
            EquipmentStatsManager.replace(Genesis.MOD_ID, loaded);
            var first = EquipmentStatsManager.slotModifiers(sword, slot);
            helper.assertTrue(sword.getMaxDamage() == 812 && first.modifiers().size() == 2, "configured weapon");
            for (int i = 0; i < 3; i++) {
                EquipmentStatsManager.replace(Genesis.MOD_ID, loaded);
                EquipmentStatsManager.refreshPlayers(List.of(player));
                helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) == base + 11
                        && first == EquipmentStatsManager.slotModifiers(sword, slot), "stable repeated reload");
            }
            loaded.put(key, EquipmentStats.weapon(735, 9, -2.1));
            EquipmentStatsManager.replace(Genesis.MOD_ID, loaded);
            EquipmentStatsManager.refreshPlayers(List.of(player));
            helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) == base + 9
                    && sword.getMaxDamage() == 735, "changed stats replace old UUID");
            EquipmentStatsManager.replace(Genesis.MOD_ID, initial);
            EquipmentStatsManager.refreshPlayers(List.of(player));
            helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) == normal
                    && sword.getMaxDamage() == Items.IRON_SWORD.getMaxDamage(), "vanilla modifiers restored");
            player.getAttributes().removeAttributeModifiers(sword.getAttributeModifiers(slot));
            helper.assertTrue(player.getAttributeValue(Attributes.ATTACK_DAMAGE) == base, "unequip");
        } finally {
            EquipmentStatsManager.replace(Genesis.MOD_ID, initial);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void twoCurioSlots(GameTestHelper helper) {
        var player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ReloadRings"));
        var initial = EquipmentStatsManager.currentStats();
        var loaded = new HashMap<>(initial);
        var stack = new ItemStack(Items.EMERALD);
        var health = Attributes.MAX_HEALTH;
        double normal = player.getAttributeValue(health);
        var stats = EquipmentStats.curio(List.of(new EquipmentStats.AttributeStat(
                ForgeRegistries.ATTRIBUTES.getKey(health), 4, AttributeModifier.Operation.ADDITION)));
        var id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        loaded.put(id, EquipmentStatsConfig.fromStats(stats).toStats());
        try {
            EquipmentStatsManager.replace(Genesis.MOD_ID, loaded);
            loaded.clear();
            helper.assertTrue(stats.equals(EquipmentStatsManager.get(id)), "snapshot owns immutable configuration");
            var first = EquipmentStatsManager.curioModifiers(stack, "ring", 0);
            helper.assertTrue(first == EquipmentStatsManager.curioModifiers(stack, "ring", 0), "last slot reused");
            var second = EquipmentStatsManager.curioModifiers(stack, "ring", 1);
            helper.assertTrue(!first.equals(second), "same item in two slots has distinct UUIDs");
            for (int i = 0; i < 3; i++) {
                EquipmentStatsManager.refreshCurio(player, stack, "ring", 0);
                EquipmentStatsManager.refreshCurio(player, stack, "ring", 1);
                helper.assertTrue(player.getAttributeValue(health) == normal + 8, "both rings apply exactly once");
            }
            EquipmentStatsManager.replace(Genesis.MOD_ID, initial);
            EquipmentStatsManager.refreshCurio(player, stack, "ring", 0);
            helper.assertTrue(player.getAttributeValue(health) == normal + 4, "first removed");
            EquipmentStatsManager.refreshCurio(player, stack, "ring", 1);
            helper.assertTrue(player.getAttributeValue(health) == normal, "second removed");
        } finally {
            EquipmentStatsManager.replace(Genesis.MOD_ID, initial);
        }
        helper.succeed();
    }
}
