package miku.united_as_one.genesis.commands;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import miku.united_as_one.genesis.Genesis;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Locale;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public final class GenesisCommands {
    private static final int DEFAULT_RADIUS_CHUNKS = 1024;
    private static final int MAX_RADIUS_CHUNKS = 4096;
    private static final int DEFAULT_ORE_RADIUS = 128;

    private GenesisCommands() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        var ores = Commands.literal("nearest_ore");
        for (var target : LoadedOreSearch.Target.values()) {
            ores.then(Commands.literal(target.argument)
                    .executes(ctx -> nearest(ctx.getSource(), target, DEFAULT_ORE_RADIUS))
                    .then(Commands.argument("radius", IntegerArgumentType.integer(1, LoadedOreSearch.MAX_RADIUS))
                            .executes(ctx -> nearest(ctx.getSource(), target, IntegerArgumentType.getInteger(ctx, "radius")))));
        }
        var dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("genesis").requires(source -> source.hasPermission(2))
                .then(forest("source_forest")).then(ores));
        dispatcher.register(forest("source_forest_tp").requires(source -> source.hasPermission(2)));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> forest(String name) {
        return Commands.literal(name)
                .executes(ctx -> SourceForestTeleport.start(ctx.getSource(), DEFAULT_RADIUS_CHUNKS))
                .then(Commands.argument("radius_chunks", IntegerArgumentType.integer(1, MAX_RADIUS_CHUNKS))
                        .executes(ctx -> SourceForestTeleport.start(ctx.getSource(), IntegerArgumentType.getInteger(ctx, "radius_chunks"))));
    }

    private static int nearest(CommandSourceStack source, LoadedOreSearch.Target target, int radius)
            throws CommandSyntaxException {
        var origin = source.getPlayerOrException().blockPosition();
        var result = LoadedOreSearch.find(source.getLevel(), origin, target, radius);
        if (result == null) {
            source.sendFailure(Component.translatable("commands.genius_genesis.ore_missing", target.argument, radius));
            return 0;
        }
        var pos = result.pos();
        source.sendSuccess(() -> Component.translatable("commands.genius_genesis.ore_found",
                target.argument, String.valueOf(ForgeRegistries.BLOCKS.getKey(result.block())),
                pos.getX(), pos.getY(), pos.getZ(), String.format(Locale.ROOT, "%.1f", Math.sqrt(result.distanceSquared()))), true);
        return 1;
    }
}
