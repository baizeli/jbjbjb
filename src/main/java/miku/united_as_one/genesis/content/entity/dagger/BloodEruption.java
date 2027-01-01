package miku.united_as_one.genesis.content.entity.dagger;

import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.spells.FireEruptionAoe;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public final class BloodEruption extends FireEruptionAoe {
    private int wave;
    private UUID directHit;

    public BloodEruption(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
    }

    static void spawn(ServerLevel level, BloodDaggerEntity dagger, HitResult hit, boolean spell) {
        var eruption = new BloodEruption(EntityRegistry.BLOOD_BOSS_FIRE_ERUPTION_AOE.get(), level);
        Entity owner = dagger.getOwner();
        eruption.setOwner(owner);
        eruption.setRadius(spell ? 5.0F : 8.0F);
        if (spell) {
            eruption.setDamage(dagger.getDamage() * 0.5F);
            if (hit instanceof EntityHitResult result) eruption.directHit = result.getEntity().getUUID();
        } else {
            float weapon = owner instanceof LivingEntity living ? Utils.getWeaponDamage(living, MobType.UNDEFINED) : 0;
            eruption.setDamage(SpellRegistry.RAISE_HELL_SPELL.get().getSpellPower(1, owner) + weapon);
        }
        eruption.moveTo(hit.getLocation());
        level.addFreshEntity(eruption);
    }

    @Override
    public void applyEffect(LivingEntity target) {
        if (target.getUUID().equals(directHit)) return;
        Entity owner = getOwner();
        var source = SpellRegistry.RAISE_HELL_SPELL.get().getDamageSource(owner == null ? this : owner);
        DamageSources.ignoreNextKnockback(target);
        if (target.hurt(source, damage)) {
            target.setDeltaMovement(target.getDeltaMovement().add(0.0D, 0.65D, 0.0D));
            target.invulnerableTime = 0;
            target.hurtMarked = true;
        }
        if (directHit != null && owner instanceof LivingEntity living) living.heal(damage * 0.5F);
    }

    @Override
    public void tick() {
        if (wave > getRadius()) {
            discard();
            return;
        }
        int ring = wave++;
        if (!(level() instanceof ServerLevel level)) return;
        if ((ring & 1) == 0) {
            playSound(SoundRegistry.EARTHQUAKE_IMPACT.get(), (ring + 8) / 16.0F,
                    Utils.random.nextIntBetweenInclusive(90, 110) * 0.01F);
        }
        tremors(level, ring);

        Vec3 inflation = getInflation();
        var area = getBoundingBox().inflate(inflation.x, inflation.y, inflation.z);
        int inner = ring * ring;
        int outer = (ring + 1) * (ring + 1);
        var targets = level.getEntitiesOfClass(LivingEntity.class, area, target -> {
            double distance = target.distanceToSqr(this);
            return (ring == 0 || distance > inner) && distance <= outer && canHitEntity(target)
                    && canHitTargetForGroundContext(target);
        });
        for (var target : targets) {
            applyEffect(target);
            MagicManager.spawnParticles(level, new BlastwaveParticleOptions(BloodDaggerEntity.COLOR,
                            target.getBbWidth() * 1.5F + 1.5F),
                    target.getX(), target.getY(), target.getZ(), 1, 0, 0, 0, 0, true);
        }
    }

    private void tremors(ServerLevel level, int ring) {
        int blocks = Mth.clamp((int) ((ring - 1) * 2 * 3.14F), 0, 60);
        if (blocks == 0) return;
        float step = 360.0F / blocks;
        Vec3 origin = position();
        for (int i = 0; i < blocks; i++) {
            Vec3 point = origin.add(ring * Mth.cos(step * i), 0, ring * Mth.sin(step * i));
            BlockPos block = BlockPos.containing(Utils.moveToRelativeGroundLevel(level, point, 4)).below();
            Utils.createTremorBlock(level, block, 0.1F + random.nextFloat() * 0.2F);
        }
    }

    @Override
    protected void addAdditionalSaveData(@NotNull CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("GenesisWave", wave);
        if (directHit != null) tag.putUUID("GenesisDirectHit", directHit);
    }

    @Override
    protected void readAdditionalSaveData(@NotNull CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        wave = Math.max(0, tag.getInt("GenesisWave"));
        directHit = tag.hasUUID("GenesisDirectHit") ? tag.getUUID("GenesisDirectHit") : null;
    }
}
