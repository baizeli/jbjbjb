package miku.united_as_one.genesis.content.entity.meteor;

import io.redspace.ironsspellbooks.damage.DamageSources;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.network.GenesisNetwork;
import miku.united_as_one.genesis.network.packet.MeteorGlowCubePacket;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MeteorProjectileEntity extends AbstractMeteor {
    private static final int TRAIL_LENGTH = 36;
    private static final double MAX_RANGE = 30.0D;
    private float damage = 8.0F;
    private float starDamage = 4.0F;
    private float starRadius = 4.0F;
    private double traveledDistance;

    public MeteorProjectileEntity(EntityType<? extends MeteorProjectileEntity> type, Level level) {
        super(type, level, TRAIL_LENGTH);
    }

    public MeteorProjectileEntity(Level level, LivingEntity owner, float damage, float starDamage, float starRadius) {
        this(EntityRegistry.METEOR_PROJECTILE.get(), level);
        setOwner(owner);
        this.damage = damage;
        this.starDamage = starDamage;
        this.starRadius = starRadius;
        setPos(owner.getX(), owner.getEyeY() - 0.1D, owner.getZ());
    }

    @Override
    boolean predictHit() {
        return true;
    }

    @Override
    boolean expired(Vec3 motion) {
        traveledDistance += motion.length();
        return traveledDistance >= MAX_RANGE || super.expired(motion);
    }

    @Override
    void impact(ServerLevel level, Vec3 center, @Nullable Entity target) {
        if (target != null) {
            DamageSources.applyDamage(target, damage, spellDamageSource());
        }
        shockwave(level, center, 25, 0.18D, 3.6F, Math.max(3.6F, starRadius * 1.15F) * 0.5F);
        GenesisNetwork.CHANNEL.send(
                PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(
                        center.x, center.y, center.z, 96.0D, level.dimension())),
                new MeteorGlowCubePacket(center.x, center.y, center.z, 28, random.nextLong()));
        spawnFallingStars(center);
    }

    private void spawnFallingStars(Vec3 impact) {
        Entity owner = getOwner();
        for (int i = 0; i < 3; i++) {
            double spawnAngle = this.random.nextDouble() * Mth.TWO_PI;
            double spawnDistance = 3.0D + this.random.nextDouble() * 4.0D;
            double targetAngle = this.random.nextDouble() * Mth.TWO_PI;
            double targetDistance = this.random.nextDouble() * this.starRadius;
            Vec3 spawn = impact.add(Math.cos(spawnAngle) * spawnDistance,
                    15.0D + this.random.nextDouble() * 5.0D,
                    Math.sin(spawnAngle) * spawnDistance);
            Vec3 target = impact.add(Math.cos(targetAngle) * targetDistance,
                    0.0D,
                    Math.sin(targetAngle) * targetDistance);
            MeteorStarEntity star = new MeteorStarEntity(level(), owner, this.starDamage, this.starRadius);
            star.setPos(spawn);
            star.setDeltaMovement(target.subtract(spawn).normalize().scale(1.45D));
            level().addFreshEntity(star);
        }
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", this.damage);
        tag.putFloat("StarDamage", this.starDamage);
        tag.putFloat("StarRadius", this.starRadius);
        tag.putDouble("TraveledDistance", this.traveledDistance);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.damage = tag.contains("Damage") ? tag.getFloat("Damage") : 8.0F;
        this.starDamage = tag.contains("StarDamage") ? tag.getFloat("StarDamage") : 4.0F;
        this.starRadius = tag.contains("StarRadius") ? tag.getFloat("StarRadius") : 4.0F;
        this.traveledDistance = tag.getDouble("TraveledDistance");
    }
}
