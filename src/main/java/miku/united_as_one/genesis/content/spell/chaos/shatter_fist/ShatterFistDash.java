package miku.united_as_one.genesis.content.spell.chaos.shatter_fist;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.network.casting.SyncCooldownPacket;
import io.redspace.ironsspellbooks.setup.PacketDistributor;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.network.GenesisNetwork;
import miku.united_as_one.genesis.network.packet.PlayerAnimationPacket;
import miku.united_as_one.genesis.network.packet.PlayerShadowPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;
import javax.annotation.Nullable;

final class ShatterFistDash {
    private static final EntityTypeTest<Entity, LivingEntity> LIVING = EntityTypeTest.forClass(LivingEntity.class);
    private static final ResourceLocation DASH_HOLD_ANIMATION = Genesis.id("shatter_fist_dash_hold");
    private static final ResourceLocation RECOVER_ANIMATION = Genesis.id("shatter_fist_recover");
    private static final int SHADOW_DURATION_TICKS = 18;
    private static final float DASH_DISTANCE = 10.0F;
    private static final double DASH_SPEED = 4.2D;
    private static final int ACTIVE_DASH_TICKS = 6;
    private static final double COLLISION_INFLATE = 0.45D;
    private static final double IMPACT_RADIUS = 3.0D;

    final long readyAt;
    private final ResourceKey<Level> dimension;
    private final int entityId;
    private final UUID uuid;
    private final ShatterFistSpell spell;
    private final int rank;
    private final Predicate<LivingEntity> eligible = this::eligible;
    private Vec3 origin;
    private Vec3 lastPos;
    private Vec3 forward;
    private int remaining = ACTIVE_DASH_TICKS;

    ShatterFistDash(ServerLevel level, LivingEntity caster, ShatterFistSpell spell, int rank, long readyAt) {
        dimension = level.dimension();
        entityId = caster.getId();
        uuid = caster.getUUID();
        this.spell = spell;
        this.rank = rank;
        this.readyAt = readyAt;
    }

    @Nullable
    private LivingEntity resolve(@Nullable ServerLevel level) {
        // Neither a relogged player nor an entity reusing the network ID inherits a pending dash.
        return level != null && level.getEntity(entityId) instanceof LivingEntity caster
                && caster.isAlive() && uuid.equals(caster.getUUID()) ? caster : null;
    }

    boolean begin(MinecraftServer server) {
        LivingEntity caster = resolve(server.getLevel(dimension));
        if (caster == null) return false;
        origin = lastPos = caster.position();
        forward = horizontalForward(caster);
        caster.setDeltaMovement(forward.x * DASH_SPEED, 0.12D, forward.z * DASH_SPEED);
        caster.hurtMarked = true;
        GenesisNetwork.sendToTrackingAndSelf(caster, new PlayerShadowPacket(entityId, SHADOW_DURATION_TICKS));
        playPlayerAnimation(caster, DASH_HOLD_ANIMATION);
        return true;
    }

    boolean advance(MinecraftServer server, ArrayList<LivingEntity> candidates) {
        ServerLevel level = server.getLevel(dimension);
        LivingEntity caster = resolve(level);
        if (caster == null) return false;

        Vec3 current = caster.position();
        Vec3 eye = caster.getEyePosition();
        if (!lastPos.equals(current)) {
            Vec3 previousEye = lastPos.add(0.0D, caster.getEyeHeight(), 0.0D);
            var path = new ClipContext(previousEye, eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster);
            if (level.clip(path).getType() != HitResult.Type.MISS) {
                finishDash(caster);
                return false;
            }
        }
        AABB swept = caster.getBoundingBox().expandTowards(lastPos.x - current.x, lastPos.y - current.y,
                lastPos.z - current.z).inflate(COLLISION_INFLATE, 0.35D, COLLISION_INFLATE);
        level.getEntities(LIVING, swept, eligible, candidates);
        Vec3 hit = nearestVisible(level, caster, eye, candidates);
        if (hit != null) {
            impact(level, caster, hit, candidates);
            return false;
        }
        lastPos = current;
        if (--remaining == 0 || current.distanceToSqr(origin) >= DASH_DISTANCE * DASH_DISTANCE) {
            finishDash(caster);
            return false;
        }
        return true;
    }

    private boolean eligible(LivingEntity target) {
        return target.getId() != entityId && target.isAlive() && !target.isSpectator();
    }

    @Nullable
    private Vec3 nearestVisible(ServerLevel level, LivingEntity caster, Vec3 eye, List<LivingEntity> candidates) {
        double best = Double.POSITIVE_INFINITY;
        Vec3 hit = null;
        for (int i = 0; i < candidates.size(); i++) {
            var target = candidates.get(i);
            double distance = target.distanceToSqr(caster);
            if (distance >= best) continue;
            Vec3 center = target.getBoundingBox().getCenter();
            double ahead = (center.x - eye.x) * forward.x + (center.z - eye.z) * forward.z;
            if (ahead >= -0.25D && Utils.hasLineOfSight(level, eye, center, true)) {
                hit = center;
                best = distance;
            }
        }
        return hit;
    }

    private void impact(ServerLevel level, LivingEntity caster, Vec3 impactCenter, ArrayList<LivingEntity> targets) {
        finishDash(caster);
        boolean killed = false;
        float damage = spell.getDamage(rank, caster);
        double diameter = IMPACT_RADIUS * 2.0D;
        targets.clear();
        level.getEntities(LIVING, AABB.ofSize(impactCenter, diameter, diameter, diameter),
                target -> eligible(target) && target.distanceToSqr(impactCenter) <= IMPACT_RADIUS * IMPACT_RADIUS, targets);
        // Impact damage and enchantment callbacks must retain their original distance order.
        if (targets.size() > 1) {
            targets.sort((a, b) -> Double.compare(a.distanceToSqr(impactCenter), b.distanceToSqr(impactCenter)));
        }

        for (LivingEntity target : targets) {
            Vec3 targetCenter = target.getBoundingBox().getCenter();
            if (!Utils.hasLineOfSight(level, impactCenter, targetCenter, true)) {
                continue;
            }

            boolean hurt = DamageSources.applyDamage(target, damage, spell.getDamageSource(caster));
            if (!hurt) {
                continue;
            }

            spawnBloodParticles(level, target);
            EnchantmentHelper.doPostDamageEffects(caster, target);
            Vec3 knock = target.position().subtract(caster.position()).normalize().add(0.0D, 0.25D, 0.0D).normalize().scale(0.7D);
            target.setDeltaMovement(target.getDeltaMovement().add(knock));
            target.hurtMarked = true;
            if (!target.isAlive() || target.isDeadOrDying()) {
                killed = true;
            }
        }

        if (killed && caster instanceof ServerPlayer player) {
            refreshCooldown(player, spell);
        }
    }

    private static void finishDash(LivingEntity caster) {
        caster.setDeltaMovement(Vec3.ZERO);
        caster.hurtMarked = true;
        playPlayerAnimation(caster, RECOVER_ANIMATION);
    }

    private static void playPlayerAnimation(LivingEntity caster, ResourceLocation animation) {
        if (caster instanceof ServerPlayer) {
            GenesisNetwork.sendToTrackingAndSelf(caster, new PlayerAnimationPacket(caster.getId(), animation));
        }
    }

    private static Vec3 horizontalForward(LivingEntity caster) {
        Vec3 look = caster.getLookAngle();
        Vec3 forward = new Vec3(look.x, 0.0D, look.z);
        if (forward.lengthSqr() < 1.0E-4D) {
            forward = Vec3.directionFromRotation(0.0F, caster.getYRot());
            forward = new Vec3(forward.x, 0.0D, forward.z);
        }
        return forward.normalize();
    }

    private static void spawnBloodParticles(ServerLevel level, LivingEntity target) {
        MagicManager.spawnParticles(level, ParticleHelper.BLOOD,
                target.getX(),
                target.getY() + target.getBbHeight() * 0.5D,
                target.getZ(),
                25,
                target.getBbWidth() * 0.45D,
                target.getBbHeight() * 0.35D,
                target.getBbWidth() * 0.45D,
                0.18D,
                true);
    }

    private static void refreshCooldown(ServerPlayer player, ShatterFistSpell spell) {
        MagicData.getPlayerMagicData(player).getPlayerCooldowns().removeCooldown(spell.getSpellId());
        PacketDistributor.sendToPlayer(player, new SyncCooldownPacket(spell.getSpellId(), 0));
    }
}
