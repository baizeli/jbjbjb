package miku.united_as_one.genesis.content.entity.summon.keeper;

import io.redspace.ironsspellbooks.entity.mobs.goals.GenericCopyOwnerTargetGoal;
import io.redspace.ironsspellbooks.entity.mobs.goals.GenericFollowOwnerGoal;
import io.redspace.ironsspellbooks.entity.mobs.goals.GenericHurtByTargetGoal;
import io.redspace.ironsspellbooks.entity.mobs.goals.GenericOwnerHurtByTargetGoal;
import io.redspace.ironsspellbooks.entity.mobs.goals.GenericOwnerHurtTargetGoal;
import io.redspace.ironsspellbooks.entity.mobs.keeper.KeeperAnimatedWarlockAttackGoal;
import io.redspace.ironsspellbooks.entity.mobs.keeper.KeeperEntity;
import miku.united_as_one.genesis.content.entity.summon.SummonedAlly;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.level.Level;

import java.util.function.Supplier;

public final class SummonedKeeperEntity extends KeeperEntity implements SummonedAlly {
    public SummonedKeeperEntity(EntityType<? extends KeeperEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return KeeperEntity.prepareAttributes();
    }

    @Override
    protected void registerGoals() {
        Supplier<Entity> owner = this::getSummoner;
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new KeeperAnimatedWarlockAttackGoal(this, 1, 10, 30));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1));
        goalSelector.addGoal(7, new GenericFollowOwnerGoal(this, owner, .9F, 15, 5, false, 25));

        targetSelector.addGoal(1, new GenericOwnerHurtByTargetGoal(this, owner));
        targetSelector.addGoal(2, new GenericOwnerHurtTargetGoal(this, owner));
        targetSelector.addGoal(3, new GenericCopyOwnerTargetGoal(this, owner));
        targetSelector.addGoal(4, new GenericHurtByTargetGoal(this, this::isSummonAlly).setAlertOthers());
        targetSelector.addGoal(5, new KeeperGuardGoal(this));
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        if (other == this) return true;
        Entity owner = getSummoner();
        return other == owner || SummonedAlly.sharesSide(owner, other);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !isSummonAlly(source.getEntity()) && super.hurt(source, amount);
    }

    @Override
    public void onUnSummon() {
        if (!level().isClientSide && !isRemoved()) discard();
    }

    @Override
    public void onRemovedFromWorld() {
        onRemovedHelper(this);
        super.onRemovedFromWorld();
    }
}
