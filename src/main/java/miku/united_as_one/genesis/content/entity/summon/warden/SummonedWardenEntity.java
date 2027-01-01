package miku.united_as_one.genesis.content.entity.summon.warden;

import io.redspace.ironsspellbooks.entity.mobs.goals.GenericFollowOwnerGoal;
import miku.united_as_one.genesis.content.entity.summon.SummonedAlly;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.Tags;

import javax.annotation.Nullable;

public final class SummonedWardenEntity extends Warden implements SummonedAlly {
    private static final int DIG_TICKS = 100;
    private static final String DIG_REMAINING = "GenesisDigRemaining";
    private int digging;

    public SummonedWardenEntity(EntityType<? extends Warden> type, Level level) {
        super(type, level);
    }

    public void startEmerging() {
        getBrain().setMemoryWithExpiry(MemoryModuleType.IS_EMERGING, Unit.INSTANCE, 134);
        getBrain().setMemory(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new GenericFollowOwnerGoal(this, this::getSummoner, .9F, 15, 5, false, 25));
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (digging == 0 && !level().isClientSide && player == getSummoner() && player.startRiding(this)) {
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void onUnSummon() {
        if (level().isClientSide || isRemoved() || digging > 0) return;
        startDigging(DIG_TICKS);
        playSound(SoundEvents.WARDEN_DIG, 5, 1);
    }

    private void startDigging(int remaining) {
        digging = remaining;
        getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        getBrain().eraseMemory(MemoryModuleType.IS_EMERGING);
        getNavigation().stop();
        setPose(Pose.DIGGING);
    }

    @Override
    public void tick() {
        super.tick();
        // NoAI, passengers and repeated cancellation must not extend the removal deadline.
        if (!level().isClientSide && digging > 0 && --digging == 0 && !isRemoved()) discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (digging > 0) tag.putInt(DIG_REMAINING, digging);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int remaining = tag.getInt(DIG_REMAINING);
        if (remaining > 0) startDigging(Math.min(remaining, DIG_TICKS));
    }

    @Override
    protected void customServerAiStep() {
        if (digging > 0) {
            if (!getNavigation().isDone()) getNavigation().stop();
            return;
        }
        if (hasPose(Pose.EMERGING)) getNavigation().stop();
        var brain = getBrain();
        // Vanilla anger can replace the summon cooldown with a 1200 tick timeout.
        // Keep natural burrowing disabled until the summon manager ends the spell.
        if (tickCount % 20 == 0 && brain.getTimeUntilExpiry(MemoryModuleType.DIG_COOLDOWN) <= 20) {
            brain.setMemory(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE);
        }
        if (!brain.hasMemoryValue(MemoryModuleType.ATTACK_TARGET) && getSummoner() instanceof LivingEntity owner) {
            if (!tryEngage(owner, owner.getLastHurtByMob())) tryEngage(owner, owner.getLastHurtMob());
        }
        super.customServerAiStep();
    }

    private boolean tryEngage(LivingEntity owner, @Nullable LivingEntity target) {
        if (target == null || !validTarget(target) || allied(owner, target)) return false;
        getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
        increaseAngerAt(target, 150, false);
        return true;
    }

    @Override
    public boolean canTargetEntity(@Nullable Entity other) {
        return other instanceof LivingEntity living && validTarget(living) && !isAlliedTo(living);
    }

    private boolean validTarget(LivingEntity target) {
        return digging == 0 && target != this && level() == target.level()
                && target.getType() != EntityType.ARMOR_STAND && !target.isInvulnerable()
                && !target.isDeadOrDying() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(target)
                && level().getWorldBorder().isWithinBounds(target.getBoundingBox());
    }

    @Override
    public boolean isAlliedTo(Entity other) {
        return other == this || allied(getSummoner(), other);
    }

    private static boolean allied(@Nullable Entity owner, Entity other) {
        if (owner == other) return true;
        if (other.getType() == EntityType.WARDEN || other.getType().is(Tags.EntityTypes.BOSSES)) return false;
        return SummonedAlly.sharesSide(owner, other);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        return (attacker == null || attacker != getSummoner()) && super.hurt(source, amount);
    }

    @Override
    public void onRemovedFromWorld() {
        onRemovedHelper(this);
        super.onRemovedFromWorld();
    }
}
