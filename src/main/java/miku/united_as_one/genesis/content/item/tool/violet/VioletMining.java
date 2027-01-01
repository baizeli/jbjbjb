package miku.united_as_one.genesis.content.item.tool.violet;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.Tags;

/** Expand only after Forge has allowed the original break. The server still owns the center block. */
final class VioletMining {
    private static final int EXTRA_LOGS = 128;
    private static final int EXTRA_ORES = 64;
    private static final ThreadLocal<VioletMining> ACTIVE = new ThreadLocal<>();

    private final ServerPlayer player;
    private final ServerLevel level;
    private final ItemStack tool;
    private final BlockPos origin;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private boolean free;

    private VioletMining(ServerPlayer player, ItemStack tool, BlockPos origin) {
        this.player = player;
        this.level = player.serverLevel();
        this.tool = tool;
        this.origin = origin;
    }

    static void expand(ServerPlayer player, ItemStack tool, BlockPos origin) {
        if (ACTIVE.get() != null || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        if (!level.mayInteract(player, origin) || player.blockActionRestricted(level, origin, player.gameMode.getGameModeForPlayer())) return;
        BlockState state = level.getBlockState(origin);
        if (state.getDestroySpeed(level, origin) < 0) return;
        boolean logs = tool.getItem() instanceof VioletAxe && state.is(BlockTags.LOGS);
        boolean pick = tool.getItem() instanceof VioletPickaxe;
        boolean ore = pick && isOre(state);
        int radius = pick && player.isCrouching() ? 1
                : tool.getItem() instanceof VioletShovel && player.isShiftKeyDown() ? 2 : 0;
        if (!logs && !ore && radius == 0) return;

        VioletMining operation = new VioletMining(player, tool, origin);
        ACTIVE.set(operation);
        try {
            if (logs || ore) operation.connected(state.getBlock(), logs);
            if (radius != 0) operation.plane(radius);
        } finally {
            ACTIVE.remove();
        }
    }

    // Extra tree, vein and shovel blocks cost no additional durability. The pickaxe plane costs one per block.
    static boolean freeBreak(ItemStack tool) {
        VioletMining operation = ACTIVE.get();
        return operation != null && operation.tool == tool && operation.free;
    }

    private static boolean isOre(BlockState state) {
        return state.is(Tags.Blocks.ORES) || state.is(BlockTags.COAL_ORES) || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.GOLD_ORES) || state.is(BlockTags.DIAMOND_ORES) || state.is(BlockTags.REDSTONE_ORES)
                || state.is(BlockTags.LAPIS_ORES) || state.is(BlockTags.EMERALD_ORES) || state.is(BlockTags.COPPER_ORES);
    }

    private void connected(Block block, boolean logs) {
        free = true;
        int limit = logs ? EXTRA_LOGS : EXTRA_ORES;
        long[] frontier = new long[limit + 1];
        LongOpenHashSet visited = new LongOpenHashSet(32);
        frontier[0] = origin.asLong();
        visited.add(frontier[0]);
        int end = 1;
        for (int next = 0; next < end; next++) {
            long current = frontier[next];
            int x = BlockPos.getX(current), y = BlockPos.getY(current), z = BlockPos.getZ(current);
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        cursor.set(x + dx, y + dy, z + dz);
                        long key = cursor.asLong();
                        if (!visited.add(key) || !level.hasChunkAt(cursor)) continue;
                        BlockState state = level.getBlockState(cursor);
                        if (!(logs ? state.is(BlockTags.LOGS) : state.is(block))) continue;
                        if (!canContinue()) return;
                        if (destroy(state)) {
                            frontier[end++] = key;
                            if (end == frontier.length) return;
                        }
                    }
                }
            }
        }
    }

    private void plane(int radius) {
        if (!(player.pick(5, 0, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !hit.getBlockPos().equals(origin)) return;
        free = radius == 2;
        Direction.Axis axis = hit.getDirection().getAxis();
        boolean broken = false;
        area:
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                if (a == 0 && b == 0) continue;
                switch (axis) {
                    case X -> cursor.setWithOffset(origin, 0, a, b);
                    case Y -> cursor.setWithOffset(origin, a, 0, b);
                    case Z -> cursor.setWithOffset(origin, a, b, 0);
                }
                if (!level.hasChunkAt(cursor)) continue;
                BlockState state = level.getBlockState(cursor);
                if (!tool.isCorrectToolForDrops(state)) continue;
                // Reserve the last use for the original block.
                if (!canContinue() || !free && !player.isCreative() && tool.isDamageableItem()
                        && tool.getDamageValue() + 1 >= tool.getMaxDamage()) break area;
                broken |= destroy(state);
            }
        }
        if (broken && !free) {
            level.playSound(null, origin, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.BLOCKS, 1, 1);
        }
    }

    private boolean canContinue() {
        return player.level() == level && player.getMainHandItem() == tool && !tool.isEmpty();
    }

    private boolean destroy(BlockState state) {
        // Let the game mode run protection events, tool-aware loot, experience and normal client updates.
        return state.getDestroySpeed(level, cursor) >= 0 && level.mayInteract(player, cursor)
                && player.gameMode.destroyBlock(cursor.immutable());
    }
}
