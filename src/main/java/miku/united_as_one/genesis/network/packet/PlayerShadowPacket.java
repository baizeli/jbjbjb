package miku.united_as_one.genesis.network.packet;

import net.minecraft.network.FriendlyByteBuf;

public record PlayerShadowPacket(int entityId, int durationTicks) {
    public static PlayerShadowPacket decode(FriendlyByteBuf buffer) {
        return new PlayerShadowPacket(buffer.readVarInt(), buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeVarInt(durationTicks);
    }
}
