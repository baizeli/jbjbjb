package miku.united_as_one.genesis.commands;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.worldgen.BiomeKeys;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public final class SourceForestTeleport {
    // Accessed only by the server thread. Repeated commands replace the player's pending request.
    private static final Map<ServerPlayer, SourceForestTeleport> ACTIVE = new IdentityHashMap<>();

    private final CommandSourceStack source;
    private final ServerPlayer player;
    private final ServerLevel initialLevel;
    private final ServerLevel level;
    private final int radius;
    private final BlockPos origin;
    private final ForestSearch search;
    private final CompletableFuture<BlockPos> result;
    @Nullable private ForestLanding landing;

    private SourceForestTeleport(CommandSourceStack source, ServerPlayer player, int chunks) {
        this.source = source;
        this.player = player;
        initialLevel = player.serverLevel();
        level = source.getLevel();
        radius = chunks * 16;
        origin = new BlockPos(player.getBlockX(), level.getSeaLevel(), player.getBlockZ());
        var generator = level.getChunkSource();
        search = new ForestSearch(generator.getGenerator().getBiomeSource(), generator.randomState().sampler(),
                origin, radius, level.getMinBuildHeight(), level.getMaxBuildHeight());
        result = CompletableFuture.supplyAsync(search::find, Util.backgroundExecutor());
    }

    static int start(CommandSourceStack source, int chunks) throws CommandSyntaxException {
        var player = source.getPlayerOrException();
        var previous = ACTIVE.remove(player);
        if (previous != null) previous.cancel();
        var biomes = source.getLevel().getChunkSource().getGenerator().getBiomeSource();
        if (biomes.possibleBiomes().stream().noneMatch(biome -> biome.is(BiomeKeys.SOURCE_FOREST))) {
            source.sendFailure(Component.translatable("commands.genius_genesis.no_forest", chunks));
            return 0;
        }
        ACTIVE.put(player, new SourceForestTeleport(source, player, chunks));
        source.sendSuccess(() -> Component.translatable("commands.genius_genesis.scanning", chunks), false);
        return 1;
    }

    @SubscribeEvent
    public static void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) return;
        // Teleport callbacks can start a new search, even for this same player.
        for (var request : ACTIVE.values().toArray(SourceForestTeleport[]::new)) {
            if (request.level.getServer() != event.getServer() || ACTIVE.get(request.player) != request) continue;
            try {
                if (!request.advance()) continue;
            } catch (RuntimeException error) {
                Genesis.LOGGER.error("Source forest search failed", error);
                request.source.sendFailure(Component.translatable("commands.genius_genesis.search_failed"));
            }
            if (ACTIVE.remove(request.player, request)) request.cancel();
        }
    }

    @SubscribeEvent
    public static void stop(ServerStoppingEvent event) {
        ACTIVE.values().removeIf(request -> {
            if (request.level.getServer() != event.getServer()) return false;
            request.cancel();
            return true;
        });
    }

    private boolean advance() {
        if (player.hasDisconnected() || !player.isAlive() || player.serverLevel() != initialLevel
                || level.getServer().getPlayerList().getPlayer(player.getUUID()) != player) return true;
        if (landing == null) {
            if (!result.isDone()) return false;
            BlockPos center = result.join();
            if (center == null) {
                source.sendFailure(Component.translatable("commands.genius_genesis.no_forest", radius / 16));
                return true;
            }
            landing = new ForestLanding(level, player, origin, radius, center);
        }
        BlockPos pos = landing.advance();
        if (pos == null) {
            if (!landing.exhausted()) return false;
            source.sendFailure(Component.translatable("commands.genius_genesis.unsafe_forest"));
            return true;
        }
        player.stopRiding();
        if (player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, Set.of(),
                player.getYRot(), player.getXRot())) {
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
            source.sendSuccess(() -> Component.translatable("commands.genius_genesis.forest_found",
                    pos.getX(), pos.getY(), pos.getZ()), true);
        } else {
            source.sendFailure(Component.translatable("commands.genius_genesis.search_failed"));
        }
        return true;
    }

    private void cancel() {
        search.cancel();
        if (landing != null) landing.release();
    }
}
