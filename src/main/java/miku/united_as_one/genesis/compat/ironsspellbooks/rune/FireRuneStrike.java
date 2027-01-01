package miku.united_as_one.genesis.compat.ironsspellbooks.rune;

import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.particle.FlameStrikeParticleOptions;
import io.redspace.ironsspellbooks.registries.MobEffectRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Extra movement and projectile deflection for Iron's Flaming Strike. */
public final class FireRuneStrike {
    private static final double RANGE = 12;
    private static final double MIN_DOT = 0.85;
    private static final double WIDTH = 2.5;

    private FireRuneStrike() {
    }

    public static Vec3 endpoint(Level level, Vec3 eye, Vec3 forward) {
        return Utils.raycastForBlock(level, eye, eye.add(forward.scale(RANGE)), ClipContext.Fluid.NONE).getLocation();
    }

    @Nullable
    public static Entity closest(Level level, LivingEntity caster, Vec3 ray, Vec3 forward) {
        AABB bounds = caster.getBoundingBox();
        Vec3 center = bounds.getCenter();
        Entity nearest = null;
        double best = RANGE * RANGE;
        for (Entity candidate : level.getEntities(caster, bounds.expandTowards(ray).inflate(2.0),
                entity -> !entity.isSpectator() && (entity instanceof LivingEntity || entity instanceof Projectile))) {
            double distance = candidate.distanceToSqr(caster);
            if (distance >= best) continue;
            AABB box = candidate.getBoundingBox();
            double x = (box.minX + box.maxX) * 0.5 - center.x;
            double y = (box.minY + box.maxY) * 0.5 - center.y;
            double z = (box.minZ + box.maxZ) * 0.5 - center.z;
            double dot = x * forward.x + y * forward.y + z * forward.z;
            double lengthSqr = x * x + y * y + z * z;
            if (dot <= 0 || lengthSqr < 1.0E-8 || dot * dot < MIN_DOT * MIN_DOT * lengthSqr) continue;
            nearest = candidate;
            best = distance;
        }
        return nearest;
    }

    public static Vec3 hit(Level level, LivingEntity caster, Entity closest, Vec3 forward, Vec3 end,
                           float damage, DamageSource source) {
        AABB area = AABB.ofSize(closest.getBoundingBox().getCenter(), WIDTH, WIDTH + 1, WIDTH)
                .move(forward.scale(WIDTH * 0.5));
        Vec3 eye = caster.getEyePosition();
        for (Entity target : level.getEntities(caster, area)) {
            if (target instanceof Projectile projectile && !projectile.noPhysics) {
                projectile.setOwner(caster);
                projectile.shoot(forward.x, forward.y, forward.z, (float) projectile.getDeltaMovement().length(), 0);
            } else if (target.isAlive() && caster.isPickable()
                    && Utils.hasLineOfSight(level, eye, target.getBoundingBox().getCenter(), true)
                    && DamageSources.applyDamage(target, damage, source)) {
                float halfWidth = target.getBbWidth() * 0.5F;
                float halfHeight = target.getBbHeight() * 0.5F;
                MagicManager.spawnParticles(level, ParticleHelper.FIRE,
                        target.getX(), target.getY() + halfHeight, target.getZ(),
                        30, halfWidth, halfHeight, halfWidth, 0.03, false);
                EnchantmentHelper.doPostDamageEffects(caster, target);
            }
        }
        return area.getCenter().add(end).scale(0.5);
    }

    public static void dash(Level level, LivingEntity caster, Vec3 eye, Vec3 end, Vec3 forward) {
        Vec3 impulse = end.subtract(eye).scale(1.0 / 6.0).add(0, 0.1, 0);
        caster.setDeltaMovement(caster.getDeltaMovement().scale(0.2).add(impulse));
        caster.hurtMarked = true;
        caster.addEffect(new MobEffectInstance(MobEffectRegistry.FALL_DAMAGE_IMMUNITY.get(), 20, 0, false, false, true));
        Vec3 direction = impulse.normalize();
        if (direction.lengthSqr() < 0.01) direction = forward;
        Vec3 pos = end.subtract(direction.scale(3));
        var slash = new FlameStrikeParticleOptions((float) direction.x, (float) direction.y, (float) direction.z,
                false, true, 1.0F);
        MagicManager.spawnParticles(level, slash, pos.x, pos.y + 0.3, pos.z, 1, 0, 0, 0, 0, true);
    }
}
