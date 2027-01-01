package miku.united_as_one.genesis.content.item.curios;

import io.redspace.ironsspellbooks.api.events.SpellOnCastEvent;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.entity.spells.blood_slash.BloodSlashProjectile;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public final class CurioCombatEvents {
    private CurioCombatEvents() {
    }

    @SubscribeEvent
    public static void onSpellCast(SpellOnCastEvent event) {
        Player caster = event.getEntity();
        if (EternalRing.equippedBy(caster)) event.setSpellLevel(event.getSpellLevel() + 1);
        String spell = event.getSpellId();
        if (SpellRegistry.ACID_ORB_SPELL.get().getSpellId().equals(spell) && RuneType.NATURE.equippedBy(caster)) {
            event.setManaCost(Mth.ceil(event.getManaCost() * 0.5F));
        } else if (caster instanceof ServerPlayer player && SpellRegistry.BLOOD_STEP_SPELL.get().getSpellId().equals(spell)
                && RuneType.BLOOD.equippedBy(player)) {
            BloodRune.arm(player, event.getSpellLevel());
        }
    }

    @SubscribeEvent
    public static void elementalImmunity(LivingAttackEvent event) {
        if (EternalRing.blocks(event.getSource()) && EternalRing.equippedBy(event.getEntity())) {
            EternalRing.clearElementalState(event.getEntity());
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void rejectHarmfulEffects(MobEffectEvent.Applicable event) {
        if (EternalRing.blocks(event.getEffectInstance().getEffect()) && EternalRing.equippedBy(event.getEntity())) {
            event.setResult(Event.Result.DENY);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(LivingAttackEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0) return;
        if (event.getSource().getDirectEntity() instanceof BloodSlashProjectile && RuneType.BLOOD.equippedBy(player)) {
            BloodRune.restoreMana(player, event.getAmount());
        }
        BloodRune.consume(player, event.getEntity(), event.getAmount());
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        BloodRune.clear(event.getEntity());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        BloodRune.clear(event.getOriginal());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        BloodRune.clearAll();
    }
}
