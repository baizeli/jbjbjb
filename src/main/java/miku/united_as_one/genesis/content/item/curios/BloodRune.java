package miku.united_as_one.genesis.content.item.curios;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.entity.spells.devour_jaw.DevourJaw;
import io.redspace.ironsspellbooks.network.SyncManaPacket;
import io.redspace.ironsspellbooks.setup.PacketDistributor;
import io.redspace.ironsspellbooks.spells.blood.DevourSpell;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.IdentityHashMap;
import java.util.Map;

/** The next attack after a blood step consumes the cast level, including the eternal ring bonus. */
final class BloodRune {
    private static final Map<ServerPlayer, Integer> ARMED = new IdentityHashMap<>();

    static void arm(ServerPlayer player, int level) {
        ARMED.put(player, level);
    }

    static void consume(ServerPlayer player, LivingEntity target, float damage) {
        if (ARMED.isEmpty()) return;
        Integer level = ARMED.remove(player);
        if (level == null) return;
        var jaw = new DevourJaw(player.level(), player, target);
        var devour = (DevourSpell) SpellRegistry.DEVOUR_SPELL.get();
        jaw.vigorLevel = devour.getHpBonus(level, player);
        jaw.setPos(target.position());
        jaw.setYRot(target.getYRot());
        jaw.setDamage(damage * 0.5F);
        player.level().addFreshEntity(jaw);
    }

    static void restoreMana(ServerPlayer player, float amount) {
        var magic = MagicData.getPlayerMagicData(player);
        float previous = magic.getMana();
        // MagicData.setMana already posts ChangeManaEvent and clamps to the player's current cap.
        magic.addMana(amount);
        if (magic.getMana() != previous) PacketDistributor.sendToPlayer(player, new SyncManaPacket(magic));
    }

    static void clear(Player player) {
        if (player instanceof ServerPlayer serverPlayer) ARMED.remove(serverPlayer);
    }

    static void clearAll() {
        ARMED.clear();
    }

    private BloodRune() {
    }
}
