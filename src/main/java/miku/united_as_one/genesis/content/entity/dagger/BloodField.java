package miku.united_as_one.genesis.content.entity.dagger;

import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.spells.magma_ball.FireField;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.content.damage.DamageTypes;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

import java.util.Optional;

public final class BloodField extends FireField {
    private static final int DURATION = 300;
    private DamageSource source;

    public BloodField(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    static void spawn(ServerLevel level, BloodDaggerEntity dagger) {
        var field = new BloodField(EntityRegistry.BLOOD_FIELD.get(), level);
        field.setOwner(dagger.getOwner());
        field.setPos(Utils.moveToRelativeGroundLevel(level, dagger.position(), 3));
        field.setRadius(dagger.getExplosionRadius() + 1.0F);
        field.setCircular();
        field.setDamage(dagger.getDamage() * 0.5F);
        field.setDuration(DURATION);
        field.setDelay(dagger.delay + 25);
        field.setRadiusPerTick(-field.getRadius() / DURATION);
        level.addFreshEntity(field);
    }

    @Override
    public void applyEffect(LivingEntity target) {
        var owner = getOwner();
        if (level().isClientSide || !target.isAlive() || DamageSources.isFriendlyFireBetween(owner, target)) return;
        if (source == null || source.getEntity() != owner) {
            var types = level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
            source = new DamageSource(types.getHolderOrThrow(DamageTypes.BLOOD_FIELD), this, owner);
        }
        DamageSources.ignoreNextKnockback(target);
        if (target.hurt(source, getDamage())) target.invulnerableTime = 0;
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("RadiusPerTick")) setRadiusPerTick(tag.getFloat("RadiusPerTick"));
        source = null;
    }

    @Override
    public Optional<ParticleOptions> getParticle() {
        return Optional.of(ParticleHelper.BLOOD);
    }
}
