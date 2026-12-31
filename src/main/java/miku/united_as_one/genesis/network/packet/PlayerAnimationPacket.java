package miku.united_as_one.genesis.network.packet;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

public record PlayerAnimationPacket(int entityId, ResourceLocation animation) {
    public static PlayerAnimationPacket decode(FriendlyByteBuf buffer) {
        return new PlayerAnimationPacket(buffer.readVarInt(), buffer.readResourceLocation());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(entityId);
        buffer.writeResourceLocation(animation);
    }
}
