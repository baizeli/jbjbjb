package miku.united_as_one.genesis.network.packet;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import miku.united_as_one.genesis.network.GenesisNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public enum ResetAttackTickerPacket {
    INSTANCE;

    // Several overlapping projectiles can reset the same player in one server tick.
    private static final IntOpenHashSet NOTIFIED = new IntOpenHashSet();
    private static int lastTick;

    public static void send(ServerPlayer player) {
        int tick = player.server.getTickCount();
        if (tick != lastTick) {
            lastTick = tick;
            NOTIFIED.clear();
        }
        if (NOTIFIED.add(player.getId())) {
            GenesisNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), INSTANCE);
        }
    }

    public static ResetAttackTickerPacket decode(FriendlyByteBuf buffer) {
        return INSTANCE;
    }

    public void encode(FriendlyByteBuf buffer) {
        // The discriminator is the complete message.
    }
}
