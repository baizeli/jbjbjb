package miku.united_as_one.genesis.commands;

import miku.united_as_one.genesis.content.worldgen.BiomeKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.UUID;

/** Main-thread landing search. Keep at most one ticket, never wait synchronously for a chunk. */
final class ForestLanding {
    private static final int STEP = 4;
    private static final int RADIUS = 160;
    private static final int MAX_CHECKS = 64;
    private static final int MAX_WAIT = 600;
    private static final TicketType<UUID> TICKET = TicketType.create("genius_genesis:forest", UUID::compareTo, MAX_WAIT + 1);

    private final ServerLevel level;
    private final ServerPlayer player;
    private final BlockPos origin;
    private final int range;
    private final BlockPos center;
    private final Iterator<BlockPos.MutableBlockPos> cells;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    @Nullable private ChunkPos ticket;
    private int waited;
    private boolean exhausted;

    ForestLanding(ServerLevel level, ServerPlayer player, BlockPos origin, int range, BlockPos center) {
        this.level = level;
        this.player = player;
        this.origin = origin;
        this.range = range;
        this.center = center;
        cells = BlockPos.spiralAround(BlockPos.ZERO, RADIUS / STEP, Direction.EAST, Direction.SOUTH).iterator();
    }

    @Nullable
    BlockPos advance() {
        var chunks = level.getChunkSource();
        for (int i = 0; i < MAX_CHECKS; i++) {
            if (ticket == null) {
                if (!cells.hasNext()) {
                    exhausted = true;
                    return null;
                }
                var delta = cells.next();
                cursor.set(center.getX() + delta.getX() * STEP, level.getSeaLevel(), center.getZ() + delta.getZ() * STEP);
                if (Math.abs(cursor.getX() - origin.getX()) > range || Math.abs(cursor.getZ() - origin.getZ()) > range
                        || !Level.isInWorldBoundsHorizontal(cursor) || !level.getWorldBorder().isWithinBounds(cursor)) continue;
                if (!level.getUncachedNoiseBiome(QuartPos.fromBlock(cursor.getX()), QuartPos.fromBlock(cursor.getY()),
                        QuartPos.fromBlock(cursor.getZ())).is(BiomeKeys.SOURCE_FOREST)) continue;
            }
            var chunk = chunks.getChunkNow(cursor.getX() >> 4, cursor.getZ() >> 4);
            if (chunk == null) {
                if (ticket == null) {
                    ticket = new ChunkPos(cursor);
                    chunks.addRegionTicket(TICKET, ticket, 0, player.getUUID());
                    waited = 0;
                } else if (++waited >= MAX_WAIT) {
                    exhausted = true;
                }
                return null;
            }
            if (safe(chunk)) return cursor.immutable();
            release();
        }
        return null;
    }

    private boolean safe(LevelChunk chunk) {
        int x = cursor.getX(), z = cursor.getZ();
        int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 1;
        if (y <= level.getMinBuildHeight() || y + 1 >= level.getMaxBuildHeight()) return false;
        cursor.setY(y - 1);
        var ground = chunk.getBlockState(cursor);
        if (!ground.getFluidState().isEmpty() || ground.is(BlockTags.LEAVES) || ground.is(Blocks.MAGMA_BLOCK)
                || ground.is(Blocks.CACTUS) || !ground.isFaceSturdy(level, cursor, Direction.UP)) return false;
        cursor.setY(y);
        if (!level.getWorldBorder().isWithinBounds(cursor) || !level.getBiome(cursor).is(BiomeKeys.SOURCE_FOREST)) return false;
        for (int offset = 0; offset < 2; offset++) {
            var state = chunk.getBlockState(cursor.setY(y + offset));
            if (!state.getFluidState().isEmpty() || state.is(BlockTags.FIRE)
                    || state.is(Blocks.POWDER_SNOW) || state.is(Blocks.SWEET_BERRY_BUSH)) return false;
        }
        cursor.setY(y);
        var box = player.getDimensions(Pose.STANDING).makeBoundingBox(x + 0.5, y, z + 0.5);
        return level.noCollision(player, box);
    }

    boolean exhausted() {
        return exhausted;
    }

    void release() {
        if (ticket != null) {
            level.getChunkSource().removeRegionTicket(TICKET, ticket, 0, player.getUUID());
            ticket = null;
        }
    }
}
