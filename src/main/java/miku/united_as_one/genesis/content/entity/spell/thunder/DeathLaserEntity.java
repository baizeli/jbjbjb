package miku.united_as_one.genesis.content.entity.spell.thunder;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Salmon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;

public final class DeathLaserEntity extends Entity {
    public LivingEntity caster;

    private static final int WARMUP = 20;
    private static final int DAMAGE_INTERVAL = 10;
    private static final ResourceKey<DamageType> LIGHTNING =
            ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "lightning_magic"));

    @FunctionalInterface
    public interface CollisionParticles {
        void spawn(Level level, Vec3 hit, RandomSource random);
    }

    private float customDamage = 3;
    private static CollisionParticles collisionParticles;

    public static void setCollisionParticles(CollisionParticles particles) {
        collisionParticles = particles;
    }

    public float renderYaw;
    public float renderPitch;

    public int appearTimer = 0;
    private static final int APPEAR_DURATION = 3;

    public boolean on = true;
    public Direction blockSide = null;

    private static final EntityDataAccessor<Float> YAW = SynchedEntityData.defineId(DeathLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> PITCH = SynchedEntityData.defineId(DeathLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(DeathLaserEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> HAS_PLAYER = SynchedEntityData.defineId(DeathLaserEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> CASTER = SynchedEntityData.defineId(DeathLaserEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> LASER_LENGTH = SynchedEntityData.defineId(DeathLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LASER_RADIUS = SynchedEntityData.defineId(DeathLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> RENDER_START = SynchedEntityData.defineId(DeathLaserEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> RENDER_END = SynchedEntityData.defineId(DeathLaserEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> OFFSET_X = SynchedEntityData.defineId(DeathLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> OFFSET_Y = SynchedEntityData.defineId(DeathLaserEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> OFFSET_Z = SynchedEntityData.defineId(DeathLaserEntity.class, EntityDataSerializers.FLOAT);

    public float prevYaw;
    public float prevPitch;

    public DeathLaserEntity(EntityType<? extends DeathLaserEntity> type, Level world) {
        super(type, world);
        this.noCulling = true;
    }

    public @NotNull PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    public boolean hurt(@NotNull DamageSource p_19946_, float p_19947_) {
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        xo = getX();
        yo = getY();
        zo = getZ();
        if ((!on && appearTimer == 0) || (caster != null && (!caster.isAlive() || caster.level() != level()))) {
            discard();
            return;
        }
        boolean client = level().isClientSide;
        if (client && caster == null && getCasterID() >= 0 && level().getEntity(getCasterID()) instanceof LivingEntity living) {
            caster = living;
        }
        if (caster != null) {
            if (getHasPlayer()) {
                updateWithPlayer();
            } else if (!client) {
                if (caster instanceof Salmon) {
                    updateWithSalmon();
                } else {
                    setYaw(caster.yHeadRot);
                    setPitch(-caster.getXRot());
                }
            }
            renderYaw = getYaw();
            renderPitch = getPitch();
            setDeltaMovement(caster.getDeltaMovement());
        }
        prevYaw = renderYaw;
        prevPitch = renderPitch;

        if (on && tickCount > WARMUP) {
            if (appearTimer < APPEAR_DURATION) appearTimer++;
        } else if (appearTimer > 0) {
            appearTimer--;
        }

        int age = tickCount - WARMUP;
        if (age > 0 && (client || age % DAMAGE_INTERVAL == 0)) {
            traceBeam(client);
        }
        if (age > getDuration()) on = false;
    }

    private void traceBeam(boolean client) {
        double length = caster instanceof Salmon ? 30d : getLaserLength();
        float yaw = client ? renderYaw : getYaw();
        float pitch = client ? renderPitch : getPitch();
        Vec3 start = position();
        Vec3 end = start.add(length * Math.cos(yaw) * Math.cos(pitch),
                length * Math.sin(pitch), length * Math.sin(yaw) * Math.cos(pitch));
        BlockHitResult hit = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
        boolean blocked = hit.getType() == HitResult.Type.BLOCK;
        if (client) {
            blockSide = blocked ? hit.getDirection() : null;
            if (blocked && collisionParticles != null) collisionParticles.spawn(level(), hit.getLocation(), random);
            return;
        }

        // Preserve the original boundary: blocks limit the search box, not the padded hit test.
        AABB bounds = new AABB(start, blocked ? hit.getLocation() : end).inflate(1d);
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, bounds, entity -> {
            if (entity == caster) return false;
            AABB box = entity.getBoundingBox().inflate(entity.getPickRadius() + 0.5f);
            return box.contains(start) || box.clip(start, end).isPresent();
        })) {
            target.invulnerableTime = 0;
            target.hurt(new DamageSource(level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(LIGHTNING), this, caster), customDamage);
        }
    }

    protected void defineSynchedData() {
        getEntityData().define(YAW, 0f);
        getEntityData().define(PITCH, 0f);
        getEntityData().define(DURATION, 0);
        getEntityData().define(HAS_PLAYER, Boolean.FALSE);
        getEntityData().define(CASTER, -1);
        getEntityData().define(LASER_LENGTH, 20f);
        getEntityData().define(LASER_RADIUS, 1f);
        getEntityData().define(RENDER_START, false);
        getEntityData().define(RENDER_END, true);
        getEntityData().define(OFFSET_X, 0f);
        getEntityData().define(OFFSET_Y, 0f);
        getEntityData().define(OFFSET_Z, 0f);
    }

    public float getYaw() {
        return getEntityData().get(YAW);
    }

    public void setYaw(float yaw) {
        getEntityData().set(YAW, yaw);
    }

    public float getPitch() {
        return getEntityData().get(PITCH);
    }

    public void setPitch(float pitch) {
        getEntityData().set(PITCH, pitch);
    }

    public int getDuration() {
        return getEntityData().get(DURATION);
    }

    public void setDuration(int duration) {
        getEntityData().set(DURATION, duration);
    }

    public boolean getHasPlayer() {
        return getEntityData().get(HAS_PLAYER);
    }

    public int getCasterID() {
        return getEntityData().get(CASTER);
    }

    public void setFollowPlayer(boolean follow, float offsetX, float offsetY, float offsetZ) {
        getEntityData().set(HAS_PLAYER, follow);
        getEntityData().set(OFFSET_X, offsetX);
        getEntityData().set(OFFSET_Y, offsetY);
        getEntityData().set(OFFSET_Z, offsetZ);
        // Tracking and ticking use the initial chunk even before the first entity tick.
        if (follow && caster != null) updateWithPlayer();
    }

    public void setFollowPlayer(boolean follow) {
        setFollowPlayer(follow, 0f, 0f, 0f);
    }

    public void setCaster(LivingEntity caster) {
        if (caster != null) {
            this.caster = caster;
            getEntityData().set(CASTER, caster.getId());
        }
    }

    public void setCustomDamage(float damage) {
        this.customDamage = damage;
    }

    public void setLaserLength(float length) {
        getEntityData().set(LASER_LENGTH, length);
    }

    public float getLaserLength() {
        return getEntityData().get(LASER_LENGTH);
    }

    public float getLaserRadius() {
        return getEntityData().get(LASER_RADIUS);
    }

    public void setRenderStart(boolean render) {
        getEntityData().set(RENDER_START, render);
    }

    public boolean getRenderStart() {
        return getEntityData().get(RENDER_START);
    }

    public void setRenderEnd(boolean render) {
        getEntityData().set(RENDER_END, render);
    }

    public boolean getRenderEnd() {
        return getEntityData().get(RENDER_END);
    }

    protected void readAdditionalSaveData(@NotNull CompoundTag nbt) {}

    protected void addAdditionalSaveData(@NotNull CompoundTag nbt) {}

    public @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }

    public void push(@NotNull Entity entityIn) {}

    public boolean isPickable() {
        return false;
    }

    public boolean isPushable() {
        return false;
    }

    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 1024d;
    }

    private void updateWithPlayer() {
        setYaw((float)((this.caster.yHeadRot + 90d) * Math.PI / 180d));
        setPitch((float)(-this.caster.getXRot() * Math.PI / 180d));
        Vec3 vecOffset = this.caster.getLookAngle().normalize();
        setPos(this.caster.getX() + vecOffset.x() + getEntityData().get(OFFSET_X),
                this.caster.getY() + 1.2d + vecOffset.y() + getEntityData().get(OFFSET_Y),
                this.caster.getZ() + vecOffset.z() + getEntityData().get(OFFSET_Z)
        );
    }

    private void updateWithSalmon() {
        setYaw((float)((this.caster.yHeadRot + 90f) * Math.PI / 180d));
        setPitch((float)(-this.caster.getXRot() * Math.PI / 180d));
        Vec3 vecOffset1 = (new Vec3(0d, 0d, 0.6d)).yRot((float)Math.toRadians(-this.caster.getYRot()));
        Vec3 vecOffset2 = (new Vec3(1.2d, 0d, 0d)).yRot(-getYaw()).xRot(getPitch());
        setPos(this.caster.getX() + vecOffset1.x() + vecOffset2.x(),
                this.caster.getY() + 1.4d + vecOffset1.y() + vecOffset2.y(),
                this.caster.getZ() + vecOffset1.z() + vecOffset2.z()
        );
    }
}
