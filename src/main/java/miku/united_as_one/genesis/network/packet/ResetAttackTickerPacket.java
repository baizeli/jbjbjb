package miku.united_as_one.genesis.network.packet;

import miku.united_as_one.genesis.network.GenesisNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

public enum ResetAttackTickerPacket {
    INSTANCE;

    public static void send(ServerPlayer player) {
        GenesisNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), INSTANCE);
    }

    public static ResetAttackTickerPacket decode(FriendlyByteBuf buffer) {
        return INSTANCE;
    }

    public void encode(FriendlyByteBuf buffer) {
        // The discriminator is the complete message.
    }
}
