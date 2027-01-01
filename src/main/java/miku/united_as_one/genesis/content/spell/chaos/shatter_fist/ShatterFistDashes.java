package miku.united_as_one.genesis.content.spell.chaos.shatter_fist;

import miku.united_as_one.genesis.Genesis;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public final class ShatterFistDashes {
    private static final int CHARGE_TICKS = 28;
    private static final Map<MinecraftServer, ShatterFistDashes> SERVERS = new IdentityHashMap<>();

    private final ArrayDeque<ShatterFistDash> charging = new ArrayDeque<>();
    private final ArrayDeque<ShatterFistDash> active = new ArrayDeque<>();
    private final ArrayList<LivingEntity> candidates = new ArrayList<>();
    private long clock;

    static void charge(ServerLevel level, LivingEntity caster, ShatterFistSpell spell, int rank) {
        var dashes = SERVERS.computeIfAbsent(level.getServer(), ignored -> new ShatterFistDashes());
        dashes.charging.addLast(new ShatterFistDash(level, caster, spell, rank, dashes.clock + CHARGE_TICKS));
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || SERVERS.isEmpty()) return;
        var server = event.getServer();
        var dashes = SERVERS.get(server);
        if (dashes != null && dashes.advance(server)) SERVERS.remove(server);
    }

    // All charges have equal duration. Only inspect the head until another charge matures.
    private boolean advance(MinecraftServer server) {
        clock++;
        while (!charging.isEmpty() && charging.getFirst().readyAt <= clock) {
            var dash = charging.removeFirst();
            if (dash.begin(server)) active.addLast(dash);
        }
        // The release tick is also the first of the six collision checks.
        for (int left = active.size(); left > 0; left--) {
            var dash = active.removeFirst();
            try {
                if (dash.advance(server, candidates)) active.addLast(dash);
            } finally {
                candidates.clear();
            }
        }
        return charging.isEmpty() && active.isEmpty();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        SERVERS.remove(event.getServer());
    }

    private ShatterFistDashes() {
    }
}
