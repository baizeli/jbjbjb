package miku.united_as_one.genesis.network.packet;

import io.netty.handler.codec.DecoderException;
import miku.united_as_one.genesis.content.item.spell.ManuscriptItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;

public record LearnSpellPacket(InteractionHand hand, String spellId) {
    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(hand == InteractionHand.MAIN_HAND);
        buffer.writeUtf(spellId);
    }

    public static LearnSpellPacket decode(FriendlyByteBuf buffer) {
        InteractionHand hand = switch (buffer.readUnsignedByte()) {
            case 0 -> InteractionHand.OFF_HAND;
            case 1 -> InteractionHand.MAIN_HAND;
            default -> throw new DecoderException("Invalid manuscript hand");
        };
        return new LearnSpellPacket(hand, buffer.readUtf());
    }

    public void handle(ServerPlayer player) {
        ResourceLocation id = ResourceLocation.tryParse(spellId);
        if (id != null) ManuscriptItem.learn(player, hand, id);
    }
}
