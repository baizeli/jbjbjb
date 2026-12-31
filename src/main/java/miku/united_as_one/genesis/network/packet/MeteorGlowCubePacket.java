package miku.united_as_one.genesis.network.packet;

import net.minecraft.network.FriendlyByteBuf;

public record MeteorGlowCubePacket(double x, double y, double z, int count, long seed) {
    public static MeteorGlowCubePacket decode(FriendlyByteBuf buffer) {
        return new MeteorGlowCubePacket(buffer.readDouble(), buffer.readDouble(), buffer.readDouble(), buffer.readVarInt(), buffer.readLong());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeDouble(x);
        buffer.writeDouble(y);
        buffer.writeDouble(z);
        buffer.writeVarInt(count);
        buffer.writeLong(seed);
    }
}
