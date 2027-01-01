package miku.united_as_one.genesis.content.entity.protected_zombie;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public final class ProtectedZombieDummy extends Zombie {
    public static final float PROTECTED_MAX = 800F;
    public static final float MAX_DAMAGE_PER_HIT = 10F;
    private static final EntityDataAccessor<String> DATA_X =
            SynchedEntityData.defineId(ProtectedZombieDummy.class, EntityDataSerializers.STRING);
    @SuppressWarnings("unused") // Accessed by ProtectedHealthManager through a VarHandle.
    private volatile long protectedNonce;
    private boolean ready;
    private boolean vanillaDamagePass;
    private boolean deathStarted;

    public ProtectedZombieDummy(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes().add(Attributes.MAX_HEALTH, PROTECTED_MAX);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(DATA_X, ProtectedHealthCipher.encrypt("0.0"));
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (!level().isClientSide && !ready) {
            startTrackingHealth(ProtectedHealthManager.initialize(this));
        }
    }

    @Override
    public void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ready) {
            ProtectedHealthManager.save(this, tag);
        }
    }

    @Override
    public void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (!level().isClientSide) {
            startTrackingHealth(ProtectedHealthManager.restore(this, tag));
        }
    }

    private void startTrackingHealth(float health) {
        ready = true;
        deathStarted = !ReverseHealthMath.isAlive(health);
        syncMirror(health);
    }

    @Override
    public void tick() {
        super.tick();
        if (ready && !deathStarted) {
            syncMirror(ProtectedHealthManager.read(this));
        }
    }

    @Override
    public boolean hurt(@NotNull DamageSource source, float amount) {
        if (!ready || deathStarted || vanillaDamagePass || isInvulnerableTo(source)) {
            return false;
        }
        float limited = ReverseHealthMath.limitIncomingDamage(amount, MAX_DAMAGE_PER_HIT);
        if (limited <= 0) {
            return false;
        }
        // Let vanilla and Forge resolve armor, absorption, cooldowns and cancellation first.
        syncMirror(ProtectedHealthManager.read(this));
        float before = super.getHealth();
        boolean accepted;
        vanillaDamagePass = true;
        try {
            accepted = super.hurt(source, limited);
        } finally {
            vanillaDamagePass = false;
        }
        float loss = before - super.getHealth();
        float value = loss > 0 ? ProtectedHealthManager.damage(this, loss) : ProtectedHealthManager.read(this);
        syncMirror(value);
        if (!ReverseHealthMath.isAlive(value)) {
            deathStarted = true;
            super.die(source);
        }
        return accepted;
    }

    @Override
    public void die(@NotNull DamageSource source) {
        if (!ready) {
            if (!level().isClientSide) super.die(source);
        } else if (!vanillaDamagePass && !deathStarted) {
            syncMirror(ProtectedHealthManager.read(this));
        }
    }

    @Override
    public void heal(float amount) {
        if (ready && !deathStarted && amount > 0) {
            syncMirror(ProtectedHealthManager.heal(this, amount));
        }
    }

    @Override
    public void setHealth(float value) {
        if (!ready || vanillaDamagePass) {
            super.setHealth(value);
        } else if (!deathStarted) {
            syncMirror(ProtectedHealthManager.read(this));
        }
    }

    @Override
    public void kill() {
        if (deathStarted) {
            super.kill();
        } else if (ready) {
            syncMirror(ProtectedHealthManager.read(this));
        }
    }

    @Override
    public boolean isAlive() {
        return ready ? !deathStarted && !isRemoved() : super.isAlive();
    }

    @Override
    public boolean isDeadOrDying() {
        return ready ? deathStarted : super.isDeadOrDying();
    }

    private void syncMirror(float value) {
        float mirror = ReverseHealthMath.mirror(value, PROTECTED_MAX, getMaxHealth());
        if (super.getHealth() != mirror) {
            super.setHealth(mirror);
        }
    }

    String encodedHealth() {
        return entityData.get(DATA_X);
    }

    void setEncodedHealth(String value) {
        entityData.set(DATA_X, value);
    }
}
