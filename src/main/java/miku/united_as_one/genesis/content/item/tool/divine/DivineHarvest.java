package miku.united_as_one.genesis.content.item.tool.divine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public final class DivineHarvest {
    // Vanilla's furnace lookup remembers only the last recipe id and rechecks it against the active manager.
    private static final RecipeManager.CachedCheck<Container, SmeltingRecipe> FURNACE =
            RecipeManager.createCheck(RecipeType.SMELTING);

    private DivineHarvest() {
    }

    public static List<ItemStack> transform(List<ItemStack> drops, BlockState state, Level level, BlockPos pos,
                                            Entity miner, ItemStack tool) {
        if (drops.isEmpty() || !(miner instanceof Player player) || player.isCreative()
                || !(level instanceof ServerLevel server)) return drops;
        Item item = tool.getItem();
        if (item instanceof DivineMetalHoe) {
            if (state.is(Blocks.WHEAT)) return replace(drops, Items.WHEAT, Items.BREAD);
            if (state.is(Blocks.POTATOES)) return replace(drops, Items.POTATO, Items.BAKED_POTATO);
        } else if (item instanceof DivineMetalShovel && state.is(Blocks.SAND) && player.isShiftKeyDown()) {
            List<ItemStack> cooked = replace(drops, Items.SAND, Items.GLASS);
            if (cooked != drops) flame(server, pos);
            return cooked;
        } else if (item instanceof DivineMetalPickaxe && level.getGameRules().getBoolean(GameRules.RULE_DOBLOCKDROPS)) {
            return smelt(server, pos, state, drops);
        }
        return drops;
    }

    private static List<ItemStack> replace(List<ItemStack> drops, Item from, Item to) {
        List<ItemStack> result = drops;
        for (int i = 0; i < drops.size(); i++) {
            ItemStack stack = drops.get(i);
            if (!stack.is(from)) continue;
            if (result == drops) result = new ArrayList<>(drops);
            result.set(i, new ItemStack(to, stack.getCount()));
        }
        return result;
    }

    private static List<ItemStack> smelt(ServerLevel level, BlockPos pos, BlockState state, List<ItemStack> drops) {
        SimpleContainer input = new SimpleContainer(1);
        List<ItemStack> result = drops;
        int xp = 0;
        for (int i = 0; i < drops.size(); i++) {
            ItemStack raw = drops.get(i);
            if (raw.isEmpty()) continue;
            input.setItem(0, raw.getCount() == 1 ? raw : raw.copyWithCount(1));
            var recipe = FURNACE.getRecipeFor(input, level).orElse(null);
            if (recipe == null) continue;
            ItemStack product = recipe.assemble(input, level.registryAccess());
            if (product.isEmpty()) continue;
            if (result == drops) result = new ArrayList<>(drops);
            int count = raw.getCount() * product.getCount();
            int max = Math.max(1, product.getMaxStackSize());
            while (count > max) {
                result.add(product.copyWithCount(max));
                count -= max;
            }
            product.setCount(count);
            result.set(i, product);
            xp += Math.max(1, (int) (recipe.getExperience() * raw.getCount()));
        }
        if (xp > 0) {
            state.getBlock().popExperience(level, pos, xp);
            flame(level, pos);
        }
        return result;
    }

    private static void flame(ServerLevel level, BlockPos pos) {
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                10, 0.5, 0.5, 0.5, 0.01);
    }
}
