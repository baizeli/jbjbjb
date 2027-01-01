package miku.united_as_one.genesis.content.spell.chaos.blood_war;

import io.redspace.ironsspellbooks.api.events.SpellCooldownAddedEvent;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.entity.mobs.wizards.fire_boss.FireBossEntity;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.network.GenesisNetwork;
import miku.united_as_one.genesis.network.packet.SpawnSlashPacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BloodWarEvents {
    public static final String LIFE = Genesis.MOD_ID + ":life_ticks";
    private static final String WEAKNESS = Genesis.MOD_ID + ":weak_ticks";
    private static final String GRANTED_INVULNERABILITY = Genesis.MOD_ID + ":blood_war_protection";
    private static final int WEAKNESS_TICKS = 1200;

    static void extend(ServerPlayer player, int ticks) {
        CompoundTag data = player.getPersistentData();
        data.putInt(LIFE, data.getInt(LIFE) + ticks);
    }

    private static boolean eligible(Entity entity) {
        return (entity instanceof ServerPlayer || entity instanceof FireBossEntity) && !entity.level().isClientSide;
    }

    // Zero remains protected until the next living tick removes the tag.
    private static boolean isInvulnerable(Entity entity) {
        return eligible(entity) && entity.getPersistentData().get(LIFE) instanceof IntTag;
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        LivingEntity living = event.getEntity();
        if (!eligible(living)) return;
        CompoundTag data = living.getPersistentData();
        if (data.get(LIFE) instanceof IntTag life) {
            int remaining = life.getAsInt();
            if (remaining > 0) {
                data.putInt(LIFE, remaining - 1);
                sustain(living, data);
            } else {
                data.remove(LIFE);
                if (living instanceof FireBossEntity boss) {
                    // Expiry grants no loot. Let the level callback untrack and detach this boss.
                    boss.discard();
                    event.setCanceled(true);
                    return;
                }
                if (living instanceof ServerPlayer player) {
                    if (data.getBoolean(GRANTED_INVULNERABILITY)) {
                        data.remove(GRANTED_INVULNERABILITY);
                        player.setInvulnerable(false);
                    }
                    if (player.level().getLevelData().isHardcore()) {
                        data.putInt(WEAKNESS, WEAKNESS_TICKS);
                        BloodWarRecovery.recover(player);
                    } else {
                        player.kill();
                    }
                }
            }
        }

        // The former weakness listener ran after life expiry, including on the recovery tick.
        if (living instanceof ServerPlayer && data.get(WEAKNESS) instanceof IntTag weakness) {
            int remaining = weakness.getAsInt();
            if (remaining > 0) {
                data.putInt(WEAKNESS, remaining - 1);
            } else {
                data.remove(WEAKNESS);
                BloodWarRecovery.setWeakness(living, false);
            }
        }
    }

    private static void sustain(LivingEntity living, CompoundTag data) {
        if (!living.isInvulnerable()) {
            // Persist ownership alongside LIFE. Recasts and reconnects must preserve pre-existing protection.
            if (living instanceof ServerPlayer) data.putBoolean(GRANTED_INVULNERABILITY, true);
            living.setInvulnerable(true);
        }
        living.hurtTime = 0;
        living.deathTime = 0;
        living.dead = false;
        float maxHealth = living.getMaxHealth();
        if (living.getEntityData().get(LivingEntity.DATA_HEALTH_ID) != maxHealth) {
            living.getEntityData().set(LivingEntity.DATA_HEALTH_ID, maxHealth);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void protectInvulnerable(LivingAttackEvent event) {
        if (isInvulnerable(event.getEntity()))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void protectInvulnerable(LivingHurtEvent event) {
        if (isInvulnerable(event.getEntity()))
            event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void protectInvulnerable(LivingDeathEvent event) {
        if (isInvulnerable(event.getEntity()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void applyHitEffect(LivingHurtEvent event) {
        Entity entity = event.getSource().getEntity();
        if (isInvulnerable(entity)) {
            Entity target = event.getEntity();
            GenesisNetwork.sendToTrackingAndSelf(entity,
                    new SpawnSlashPacket(entity.getId(), target.getId(), SpawnSlashPacket.Kind.BLOOD_WAR));
            MagicManager.spawnParticles(
                    target.level(), ParticleHelper.BLOOD,
                    target.getX(), target.getY() + target.getBbHeight() / 2.0, target.getZ(),
                    1000, 0.1D, 0.1D, 0.1D, 0.25D, true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void halveCooldown(SpellCooldownAddedEvent.Pre event) {
        if (isInvulnerable(event.getEntity()))
            event.setEffectiveCooldown(event.getEffectiveCooldown() / 2);
    }
}
