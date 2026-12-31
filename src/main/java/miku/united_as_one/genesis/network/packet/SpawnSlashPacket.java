package miku.united_as_one.genesis.network.packet;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;

public record SpawnSlashPacket(int attackerId, int targetId, Kind kind) {
    public enum Kind { MITHRIL, BLOOD_WAR }

    public static SpawnSlashPacket decode(FriendlyByteBuf buffer) {
        int attackerId = buffer.readVarInt();
        int targetId = buffer.readVarInt();
        Kind kind = switch (buffer.readUnsignedByte()) {
            case 0 -> Kind.MITHRIL;
            case 1 -> Kind.BLOOD_WAR;
            default -> throw new DecoderException("Invalid slash kind");
        };
        return new SpawnSlashPacket(attackerId, targetId, kind);
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(attackerId);
        buffer.writeVarInt(targetId);
        buffer.writeByte(switch (kind) {
            case MITHRIL -> 0;
            case BLOOD_WAR -> 1;
        });
    }
}
