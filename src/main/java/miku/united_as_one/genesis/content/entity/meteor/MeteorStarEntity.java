package miku.united_as_one.genesis.content.entity.meteor;

import io.redspace.ironsspellbooks.damage.DamageSources;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MeteorStarEntity extends AbstractMeteor {
    private static final int TRAIL_LENGTH = 24;

    private float damage = 4.0F;
    private float radius = 4.0F;

    public MeteorStarEntity(EntityType<? extends MeteorStarEntity> type, Level level) {
        super(type, level, TRAIL_LENGTH);
    }

    public MeteorStarEntity(Level level, Entity owner, float damage, float radius) {
        this(EntityRegistry.METEOR_STAR.get(), level);
        setOwner(owner);
        this.damage = damage;
        this.radius = radius;
    }

    @Override
    void onTimeout(ServerLevel level) {
        impact(level, position(), null);
    }

    @Override
    void impact(ServerLevel level, Vec3 center, @Nullable Entity hit) {
        shockwave(level, center, 18, 0.13D, radius * 0.9F, radius * 0.45F);
        Entity owner = getOwner();
        double radiusSqr = radius * radius;
        AABB area = new AABB(center, center).inflate(radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area, LivingEntity::isAlive)) {
            if (target != owner && target.distanceToSqr(center) <= radiusSqr
                    && (owner == null || !target.isAlliedTo(owner))) {
                DamageSources.applyDamage(target, damage, spellDamageSource());
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", this.damage);
        tag.putFloat("Radius", this.radius);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.damage = tag.contains("Damage") ? tag.getFloat("Damage") : 4.0F;
        this.radius = tag.contains("Radius") ? tag.getFloat("Radius") : 4.0F;
    }
}
