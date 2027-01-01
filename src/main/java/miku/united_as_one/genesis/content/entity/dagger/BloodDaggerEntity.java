package miku.united_as_one.genesis.content.entity.dagger;

import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.damage.ISSDamageTypes;
import io.redspace.ironsspellbooks.entity.spells.AbstractShieldEntity;
import io.redspace.ironsspellbooks.entity.spells.ShieldPart;
import io.redspace.ironsspellbooks.entity.spells.fiery_dagger.FieryDaggerEntity;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.mixin.ironsspellbooks.dagger.FieryDaggerAccessor;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

public class BloodDaggerEntity extends FieryDaggerEntity {
    static final Vector3f COLOR = new Vector3f(0.72F, 0.05F, 0.05F);
    private boolean zone;
    public boolean isSpell;
    public boolean isSword;

    public BloodDaggerEntity(Level level) {
        this(EntityRegistry.BLOOD_DAGGER_PROJECTILE.get(), level);
    }

    public BloodDaggerEntity(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    @Override
    protected void onHitEntity(@NotNull EntityHitResult hit) {
        if (level().isClientSide) return;
        Entity target = hit.getEntity();
        if (!shouldPierceShields() && (target instanceof ShieldPart || target instanceof AbstractShieldEntity)) {
            onHitBlock(new BlockHitResult(target.position(), Direction.fromYRot(getYRot()), target.blockPosition(), false));
        }
        Entity owner = getOwner();
        var source = new DamageSource(DamageSources.getHolderFromResource(this, ISSDamageTypes.BLOOD_MAGIC), this, owner);
        target.hurt(source, getDamage());
        target.invulnerableTime = 0;
        if (!isSword && owner instanceof LivingEntity living) living.heal(zone ? damage * 0.5F : damage);
    }

    @Override
    protected void onHit(@NotNull HitResult hit) {
        super.onHit(hit);
        if (!zone && !isSword && level() instanceof ServerLevel server) {
            BloodEruption.spawn(server, this, hit, isSpell);
        }
    }

    @Override
    public void createDaggerZone(Vec3 center) {
        if (!(level() instanceof ServerLevel server)) return;
        MagicManager.spawnParticles(server, new BlastwaveParticleOptions(COLOR, explosionRadius + 1.0F),
                center.x, center.y + 0.15D, center.z, 1, 0, 0, 0, 0, false);
        playSound(SoundRegistry.FIRE_CAST.get(), 2.0F, Utils.random.nextIntBetweenInclusive(80, 110) * 0.01F);
        Entity owner = getOwner();
        int rings = (int) explosionRadius;
        for (int radius = 1; radius < rings; radius++) {
            int count = (int) (radius * Mth.TWO_PI);
            float step = 360.0F / count * Mth.DEG_TO_RAD;
            for (int i = 0; i < count; i++) {
                Vec3 jitter = Utils.getRandomVec3(0.4F);
                Vec3 point = center.add(radius * Mth.sin(step * i), 0, radius * Mth.cos(step * i)).add(jitter);
                var dagger = new BloodDaggerEntity(server);
                dagger.setOwner(owner);
                dagger.setDamage(getDamage());
                dagger.setZone(true);
                dagger.delay = delay + Utils.random.nextInt(20);
                dagger.setDeltaMovement(0, getSpeed(), 0);
                dagger.deltaMovementOld = dagger.getDeltaMovement();
                dagger.moveTo(Utils.moveToRelativeGroundLevel(server, point, 8));
                server.addFreshEntity(dagger);
            }
        }
        BloodField.spawn(server, this);
    }

    private void setZone(boolean value) {
        zone = value;
        ((FieryDaggerAccessor) this).genesis$setGrounded(value);
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (zone) tag.putBoolean("GenesisZone", true);
        if (isSpell) tag.putBoolean("GenesisSpell", true);
        if (isSword) tag.putBoolean("GenesisSword", true);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setZone(tag.getBoolean("GenesisZone"));
        isSpell = tag.getBoolean("GenesisSpell");
        isSword = tag.getBoolean("GenesisSword");
    }

    @Override
    public void tick() {
        if (level().isClientSide) {
            level().addParticle(ParticleHelper.BLOOD, getX(), getY() + getBbHeight() * 0.5, getZ(), 0, 0, 0);
        }
        super.tick();
    }

    @Override
    public void impactParticles(double x, double y, double z) {
        MagicManager.spawnParticles(level(), ParticleHelper.BLOOD, x, y, z, 5, 0.1, 0.1, 0.1, 0.25, true);
    }

    @Override
    public void trailParticles() {
        if (!level().isClientSide) return;
        Vec3 motion = getDeltaMovement();
        float heading = -((float) (Mth.atan2(motion.z, motion.x) * Mth.RAD_TO_DEG) + 90.0F) * Mth.DEG_TO_RAD;
        double sin = Mth.sin(heading);
        double cos = Mth.cos(heading);
        for (int i = 0; i < 2; i++) {
            double offset = 0.5D * i;
            double angle = (tickCount + offset) / 7.5D * (Math.PI * 2.0D);
            double side = Math.cos(angle) * 0.25D;
            double x = Mth.lerp(offset, getX() - motion.x, getX()) + side * cos;
            double y = Mth.lerp(offset, getY() - motion.y, getY()) + Math.sin(angle) * 0.25D + getBbHeight() * 0.5D;
            double z = Mth.lerp(offset, getZ() - motion.z, getZ()) - side * sin;
            level().addParticle(ParticleHelper.BLOOD, x, y, z, 0, 0, 0);
        }
    }
}
