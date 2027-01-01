package miku.united_as_one.genesis.content.block.cauldron;

import io.redspace.ironsspellbooks.api.backwards_compat.FluidHelper;
import io.redspace.ironsspellbooks.fluids.PotionFluid;
import io.redspace.ironsspellbooks.recipe_types.alchemist_cauldron.EmptyAlchemistCauldronRecipe;
import io.redspace.ironsspellbooks.registries.RecipeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;

final class CauldronContainers {
    private static final int BOTTLE = 250;

    private CauldronContainers() {
    }

    static boolean interact(ServerLevel level, BlockPos pos, CauldronFluids fluids, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        var recipes = level.getRecipeManager();
        if (fluids.amount() < CauldronFluids.CAPACITY) {
            SimpleContainer input = new SimpleContainer(held);
            var fill = recipes.getRecipeFor(RecipeRegistry.ALCHEMIST_CAULDRON_FILL_TYPE.get(), input, level).orElse(null);
            if (fill != null) {
                if (accept(fluids, fill.result(), fill.mustFitAll())) {
                    return exchange(level, pos, player, hand, fill.assemble(input, level.registryAccess()), fill.fillSound().value());
                }
            } else if (FluidHelper.hasPotionContents(held)) {
                FluidStack fluid = FluidHelper.isWater(held) ? new FluidStack(Fluids.WATER, BOTTLE) : PotionFluid.from(held);
                if (accept(fluids, fluid, true)) {
                    return exchange(level, pos, player, hand, new ItemStack(Items.GLASS_BOTTLE), SoundEvents.BOTTLE_EMPTY);
                }
            }
        }
        if (fluids.amount() == 0) return false;
        FluidStack top = fluids.drain(CauldronFluids.CAPACITY, FluidAction.SIMULATE);
        var input = new EmptyAlchemistCauldronRecipe.Input(held, top);
        var empty = recipes.getRecipeFor(RecipeRegistry.ALCHEMIST_CAULDRON_EMPTY_TYPE.get(), input, level).orElse(null);
        if (empty != null) {
            ItemStack result = empty.assemble(input, level.registryAccess());
            fluids.drain(empty.fluid(), FluidAction.EXECUTE);
            return exchange(level, pos, player, hand, result, empty.emptySound().value());
        }
        if (held.is(Items.GLASS_BOTTLE) && top.getAmount() >= BOTTLE) {
            ItemStack potion = PotionFluid.from(top);
            if (!potion.isEmpty()) {
                fluids.drain(BOTTLE, FluidAction.EXECUTE);
                return exchange(level, pos, player, hand, potion, SoundEvents.BOTTLE_FILL);
            }
        }
        return false;
    }

    private static boolean accept(CauldronFluids fluids, FluidStack fluid, boolean all) {
        int fit = fluids.fill(fluid, FluidAction.SIMULATE);
        if (fit <= 0 || all && fit != fluid.getAmount()) return false;
        fluids.fill(fluid, FluidAction.EXECUTE);
        return true;
    }

    private static boolean exchange(ServerLevel level, BlockPos pos, Player player, InteractionHand hand,
                                    ItemStack result, SoundEvent sound) {
        player.setItemInHand(hand, ItemUtils.createFilledResult(player.getItemInHand(hand), player, result));
        level.playSound(null, pos, sound, SoundSource.BLOCKS);
        return true;
    }
}
