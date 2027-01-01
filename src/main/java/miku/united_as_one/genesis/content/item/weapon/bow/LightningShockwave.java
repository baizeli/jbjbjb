package miku.united_as_one.genesis.content.item.weapon.bow;

import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import io.redspace.ironsspellbooks.entity.spells.lightning_lance.LightningLanceProjectile;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.particle.ZapParticleOption;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

final class LightningShockwave {
    private static final float RADIUS = 4.0F;

    static void emit(ServerPlayer owner, LightningLanceProjectile lance, Entity center, boolean bow, boolean rune) {
        ServerLevel level = owner.serverLevel();
        Vec3 start = center.getBoundingBox().getCenter();
        var targets = level.getEntitiesOfClass(LivingEntity.class, center.getBoundingBox().inflate(RADIUS),
                target -> target != owner && target != center && target.isAlive() && !target.isSpectator()
                        && target.isPickable() && target.distanceToSqr(center) < RADIUS * RADIUS
                        && !DamageSources.isFriendlyFireBetween(target, center)
                        && Utils.hasLineOfSight(level, center, target, true));
        // Two sources grant two distinct waves. Share the spatial and visibility queries for this impact.
        if (bow) wave(level, center, start, owner, lance, targets, lance.getDamage(), rune);
        if (rune) wave(level, center, start, owner, lance, targets, lance.getDamage() * 0.75F, false);
    }

    private static void wave(ServerLevel level, Entity center, Vec3 start, Entity owner, Projectile projectile,
                             List<LivingEntity> targets, float damage, boolean followedByRune) {
        particles(level, center);
        for (LivingEntity target : targets) {
            if (!target.isAlive() || target.distanceToSqr(center) >= RADIUS * RADIUS) continue;
            var zap = new ZapParticleOption(target.getBoundingBox().getCenter());
            level.sendParticles(zap, start.x, start.y, start.z, 1, 0, 0, 0, 0);
            MagicManager.spawnParticles(level, ParticleHelper.ELECTRICITY, target.getX(),
                    target.getY() + target.getBbHeight() * 0.5, target.getZ(), 10,
                    target.getBbWidth() / 3, target.getBbHeight() / 3, target.getBbWidth() / 3, 0.1, false);
            var source = SpellDamageSource.source(projectile, owner, SpellRegistry.SHOCKWAVE_SPELL.get());
            // Only the first of a paired strike yields its hurt cooldown. The last hit uses normal protection.
            if (followedByRune) source.setIFrames(0);
            DamageSources.applyDamage(target, damage, source);
        }
        for (int i = 0; i < 7; i++) {
            Vec3 dest = start.add(Utils.getRandomVec3(1.0F).multiply(4.0F, 2.5F, 4.0F).add(0.0F, 4.0F, 0.0F));
            level.sendParticles(new ZapParticleOption(dest), start.x, start.y, start.z, 1, 0.0F, 0.0F, 0.0F, 0.0F);
        }
    }

    private static void particles(ServerLevel level, Entity target) {
        double x = target.getX();
        double y = target.getY();
        double z = target.getZ();
        var edge = new Vector3f(0.7F, 1.0F, 1.0F);
        var center = new BlastwaveParticleOptions(new Vector3f(1.0F, 1.0F, 1.0F), RADIUS);
        ring(level, new BlastwaveParticleOptions(edge, RADIUS * 1.02F), x, y + 0.15, z);
        ring(level, new BlastwaveParticleOptions(edge, RADIUS * 0.98F), x, y + 0.15, z);
        ring(level, center, x, y + 0.165, z);
        ring(level, center, x, y + 0.135, z);
        MagicManager.spawnParticles(level, ParticleHelper.ELECTRICITY, x, y + 1, z,
                80, 0.25, 0.25, 0.25, 0.7F + RADIUS * 0.1F, false);
    }

    private static void ring(ServerLevel level, BlastwaveParticleOptions options, double x, double y, double z) {
        MagicManager.spawnParticles(level, options, x, y, z, 1, 0, 0, 0, 0, true);
    }

    private LightningShockwave() {
    }
}
