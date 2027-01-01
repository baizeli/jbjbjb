package miku.united_as_one.genesis.content.entity.meteor;

import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import miku.bai_ze_li.genesis.api.entity.PositionTrailBuffer;
import miku.united_as_one.genesis.content.spell.SpellRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.Predicate;

public abstract class AbstractMeteor extends Projectile {
    private static final Vector3f COLOR = new Vector3f(0.55F, 0.9F, 1.0F);
    private static final int MAX_LIFE_TICKS = 80;
    private final PositionTrailBuffer trail;
    private final Predicate<Entity> hitFilter = this::canHitEntity;

    AbstractMeteor(EntityType<? extends AbstractMeteor> type, Level level, int trailLength) {
        super(type, level);
        trail = level.isClientSide ? new PositionTrailBuffer(trailLength + 1) : null;
        setNoGravity(true);
    }

    @Override
    public final void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }
        if (!level().isClientSide || predictHit()) {
            HitResult hit = ProjectileUtil.getHitResultOnMoveVector(this, hitFilter);
            if (hit.getType() != HitResult.Type.MISS) {
                onHit(hit);
                return; // A collision on the last tick must not also trigger expiry.
            }
        }

        Vec3 motion = getDeltaMovement();
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        ProjectileUtil.rotateTowardsMovement(this, 0.2F);
        if (trail != null) {
            trail.record(position(), 0.001D);
        } else if (level() instanceof ServerLevel server && expired(motion)) {
            onTimeout(server);
            discard();
        }
    }

    boolean predictHit() {
        return false;
    }

    boolean expired(Vec3 motion) {
        return tickCount > MAX_LIFE_TICKS;
    }

    void onTimeout(ServerLevel level) {
    }

    @Override
    protected final boolean canHitEntity(@NotNull Entity entity) {
        if (!super.canHitEntity(entity)) {
            return false;
        }
        Entity owner = getOwner();
        return owner == null || (entity != owner && !entity.isAlliedTo(owner));
    }

    @Override
    protected final void onHitEntity(@NotNull EntityHitResult result) {
        collide(result.getLocation(), result.getEntity());
    }

    @Override
    protected final void onHitBlock(@NotNull BlockHitResult result) {
        collide(result.getLocation(), null);
    }

    private void collide(Vec3 center, @Nullable Entity target) {
        if (level() instanceof ServerLevel server) {
            impact(server, center, target);
        }
        discard();
    }

    abstract void impact(ServerLevel level, Vec3 center, @Nullable Entity target);

    final void shockwave(ServerLevel level, Vec3 center, int particles, double speed, float blastRadius, float size) {
        MagicManager.spawnParticles(level, ParticleHelper.UNSTABLE_ENDER, center.x, center.y, center.z,
                particles, 0.0D, 0.0D, 0.0D, speed, false);
        Vec3 origin = center.add(0.0D, 0.05D, 0.0D);
        MagicManager.spawnParticles(level, new BlastwaveParticleOptions(COLOR, blastRadius),
                origin.x, origin.y, origin.z, 1, 0.0D, 0.0D, 0.0D, 0.0D, true);
        level.addFreshEntity(new MeteorShockwaveEntity(level, origin, size, getId()));
    }

    public final List<Vec3> getTrailPositions(float partialTicks) {
        if (trail == null) {
            return List.of();
        }
        Vec3 position = new Vec3(Mth.lerp(partialTicks, xOld, getX()),
                Mth.lerp(partialTicks, yOld, getY()), Mth.lerp(partialTicks, zOld, getZ()));
        return trail.renderSnapshot(position, getDeltaMovement());
    }

    public final SpellDamageSource spellDamageSource() {
        Entity owner = getOwner();
        return SpellDamageSource.source(this, owner == null ? this : owner, SpellRegistry.METEOR.get()).setIFrames(0);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MeteorAge", tickCount);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        tickCount = Math.max(0, tag.getInt("MeteorAge"));
        setNoGravity(true);
    }

    @Override
    public final @NotNull Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
