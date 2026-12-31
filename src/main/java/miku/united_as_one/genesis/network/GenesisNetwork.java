package miku.united_as_one.genesis.network;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.client.network.ClientPacketHandlers;
import miku.united_as_one.genesis.network.packet.AutoSwingInputPacket;
import miku.united_as_one.genesis.network.packet.LearnSpellPacket;
import miku.united_as_one.genesis.network.packet.MeteorGlowCubePacket;
import miku.united_as_one.genesis.network.packet.PlayerAnimationPacket;
import miku.united_as_one.genesis.network.packet.PlayerShadowPacket;
import miku.united_as_one.genesis.network.packet.ResetAttackTickerPacket;
import miku.united_as_one.genesis.network.packet.SpawnSlashPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public final class GenesisNetwork {
    // v2 encodes the two slash entity IDs as VarInts. Both peers must agree before play.
    private static final String PROTOCOL_VERSION = "2";
    private static boolean registered;

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            Genesis.id("main"), () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals
    );

    private GenesisNetwork() {}

    public static void register() {
        if (registered) return;

        clientbound(0, SpawnSlashPacket.class, SpawnSlashPacket::encode, SpawnSlashPacket::decode,
                () -> ClientPacketHandlers::handleSlashPacket);
        serverbound(1, LearnSpellPacket.class, LearnSpellPacket::encode, LearnSpellPacket::decode, LearnSpellPacket::handle);
        clientbound(2, MeteorGlowCubePacket.class, MeteorGlowCubePacket::encode, MeteorGlowCubePacket::decode,
                () -> ClientPacketHandlers::handleMeteorGlowCubePacket);
        serverbound(3, AutoSwingInputPacket.class, AutoSwingInputPacket::encode, AutoSwingInputPacket::decode, AutoSwingInputPacket::handle);
        clientbound(4, ResetAttackTickerPacket.class, ResetAttackTickerPacket::encode, ResetAttackTickerPacket::decode,
                () -> ClientPacketHandlers::resetAttackTicker);
        clientbound(5, PlayerShadowPacket.class, PlayerShadowPacket::encode, PlayerShadowPacket::decode,
                () -> ClientPacketHandlers::handlePlayerShadowPacket);
        clientbound(6, PlayerAnimationPacket.class, PlayerAnimationPacket::encode, PlayerAnimationPacket::decode,
                () -> ClientPacketHandlers::handlePlayerAnimationPacket);
        registered = true;
    }

    private static <M> void clientbound(int id, Class<M> type, BiConsumer<M, FriendlyByteBuf> encode,
                                         Function<FriendlyByteBuf, M> decode, Supplier<Consumer<M>> clientHandler) {
        // Resolve client method references once, and never on a dedicated server.
        Consumer<M> handler = FMLEnvironment.dist == Dist.CLIENT ? clientHandler.get() : ignored -> {};
        CHANNEL.messageBuilder(type, id, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(encode).decoder(decode)
                .consumerMainThread((packet, context) -> handler.accept(packet))
                .add();
    }

    private static <M> void serverbound(int id, Class<M> type, BiConsumer<M, FriendlyByteBuf> encode,
                                         Function<FriendlyByteBuf, M> decode, BiConsumer<M, ServerPlayer> handler) {
        CHANNEL.messageBuilder(type, id, NetworkDirection.PLAY_TO_SERVER)
                .encoder(encode).decoder(decode)
                .consumerMainThread((packet, context) -> {
                    ServerPlayer sender = context.get().getSender();
                    if (sender != null) handler.accept(packet, sender);
                }).add();
    }

    public static <MSG> void sendToTrackingAndSelf(Entity entity, MSG packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), packet);
    }
}
