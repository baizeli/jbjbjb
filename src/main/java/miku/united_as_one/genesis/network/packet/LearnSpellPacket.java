package miku.united_as_one.genesis.network.packet;

import io.netty.handler.codec.DecoderException;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import miku.united_as_one.genesis.registries.ItemRegistry;
import miku.united_as_one.genesis.registries.SpellSchoolRegistry;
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
        var manuscript = player.getItemInHand(hand);
        if (manuscript.isEmpty()) return;

        var id = ResourceLocation.tryParse(spellId);
        if (id == null) return;
        var spell = SpellRegistry.getSpell(id);
        if (spell == SpellRegistry.none()) return;

        var school = spell.getSchoolType();
        boolean matches = (manuscript.is(ItemRegistry.CELESTIAL_SOURCE_MANUSCRIPT.get())
                && school.equals(SpellSchoolRegistry.CELESTIAL_SOURCE.get()))
                || (manuscript.is(ItemRegistry.CHAOS_MANUSCRIPT.get())
                && school.equals(SpellSchoolRegistry.CHAOS.get()));
        if (!matches) return;

        var data = MagicData.getPlayerMagicData(player).getSyncedData();
        if (data.isSpellLearned(spell)) return;
        data.learnSpell(spell);
        if (!player.getAbilities().instabuild) manuscript.shrink(1);
    }
}
