package miku.united_as_one.genesis.mixin.minecraft.world.level.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import miku.united_as_one.genesis.content.item.tool.divine.DivineHarvest;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(Block.class)
abstract class BlockDropsMixin {
    // Only the actual spawn path. Simulated getDrops calls must never award XP or particles.
    @ModifyExpressionValue(
            method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;"
                    + "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;"
                    + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;Z)V",
            remap = false, // Forge's overload with the extra boolean
            at = @At(value = "INVOKE", remap = true,
                    target = "Lnet/minecraft/world/level/block/Block;getDrops(Lnet/minecraft/world/level/block/state/BlockState;"
                            + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;"
                            + "Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;"
                            + "Lnet/minecraft/world/item/ItemStack;)Ljava/util/List;"))
    private static List<ItemStack> geniusGenesis$harvest(List<ItemStack> drops, BlockState state, Level level,
                                                        BlockPos pos, BlockEntity blockEntity, Entity miner, ItemStack tool) {
        return DivineHarvest.transform(drops, state, level, pos, miner, tool);
    }
}
