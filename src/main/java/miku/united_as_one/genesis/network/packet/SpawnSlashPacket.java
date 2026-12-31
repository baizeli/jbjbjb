package miku.united_as_one.genesis.network.packet;

import miku.united_as_one.genesis.utils.SlashColors;
import net.minecraft.network.FriendlyByteBuf;

public record SpawnSlashPacket(int attackerId, int targetId, int color) {
    public SpawnSlashPacket(int attackerId, int targetId) {
        this(attackerId, targetId, SlashColors.MITHRIL_LIGHT_BLUE);
    }

    public static SpawnSlashPacket decode(FriendlyByteBuf buffer) {
        return new SpawnSlashPacket(buffer.readVarInt(), buffer.readVarInt(), buffer.readInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(attackerId);
        buffer.writeVarInt(targetId);
        buffer.writeInt(color);
    }
}
