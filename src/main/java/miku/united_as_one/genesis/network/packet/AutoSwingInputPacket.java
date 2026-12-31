package miku.united_as_one.genesis.network.packet;

import io.netty.handler.codec.DecoderException;
import miku.united_as_one.genesis.combat.autoswing.AutoSwingManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

public record AutoSwingInputPacket(boolean down) {
    private static final AutoSwingInputPacket PRESS = new AutoSwingInputPacket(true);
    private static final AutoSwingInputPacket RELEASE = new AutoSwingInputPacket(false);

    public static AutoSwingInputPacket of(boolean down) {
        return down ? PRESS : RELEASE;
    }

    public static AutoSwingInputPacket decode(FriendlyByteBuf buffer) {
        return switch (buffer.readUnsignedByte()) {
            case 0 -> RELEASE;
            case 1 -> PRESS;
            default -> throw new DecoderException("Invalid swing input");
        };
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(down);
    }

    public void handle(ServerPlayer sender) {
        AutoSwingManager.onAttackInput(sender, down);
    }
}
