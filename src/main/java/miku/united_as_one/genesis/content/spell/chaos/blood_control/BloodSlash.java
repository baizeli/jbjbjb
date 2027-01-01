package miku.united_as_one.genesis.content.spell.chaos.blood_control;

import io.redspace.ironsspellbooks.registries.SoundRegistry;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.combat.meleeproj.MeleeProjBase;
import miku.united_as_one.genesis.combat.meleeproj.MeleeProjResources;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import miku.united_as_one.genesis.content.particle.GenesisParticles;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

final class BloodSlash {
    private static final ResourceLocation DAGGER = Genesis.id("textures/entity/fiery_dagger.png");

    private BloodSlash() {
    }

    static void spawn(Level level, LivingEntity caster, float damage, ResourceLocation spell) {
        MeleeProjBase proj = new MeleeProjBase(EntityRegistry.MELEE_PROJ_BASE.get(), level);
        proj.moveTo(caster.getX(), caster.getY() + caster.getBbHeight() * 0.65D, caster.getZ(), caster.getYRot(), caster.getXRot());
        proj.setOwner(caster);
        proj.initFacingFromOwner(caster);
        proj.setFaceOwnerDirection(true);
        proj.setHeldByOwner(true);
        proj.setUser(caster);
        proj.setDisplayStack(ItemRegistry.FIRE_BOSS_DAGGER.asStack());
        proj.setDisplayTexture(DAGGER);
        proj.setSpellDamageSource(spell);
        proj.setTrailColorTexture(MeleeProjResources.BLOOD_COLOR);
        proj.setTrailTexture(MeleeProjResources.TRAIL_9);
        proj.setTrailWarpTexture(MeleeProjResources.TRAIL_6);
        proj.setTrailLength(6);
        proj.setRemoveTimer(1);
        proj.setFirstPersonNoDepth(true);
        proj.setUseType(1);
        proj.setHitType(1);
        proj.setHitParticle(GenesisParticles.OVERLORD_PARTICLE.get());
        proj.setParticleCount(24);
        proj.setParticleSpeed(0.55F);
        proj.setParticleSpeedRandom(0.08F);
        proj.setShakeIntensity(3.0F);
        proj.setShakeTime(14);
        proj.setHitboxWidth(3.0F);
        proj.setInnerRadius(4.0F);
        proj.setHitboxExtendIn(2.75F);
        proj.setOuterRadius(11.0F);
        proj.setHitboxLength(7.0F);
        proj.setSegment(10);
        proj.setSwingSound(SoundRegistry.FLAMING_STRIKE_SWING.get());
        proj.setEndSound(SoundRegistry.FIRE_CAST.get());
        proj.setDebugHitbox(false);
        proj.setStartAngleDeg(250.0F);
        proj.setEndAngleDeg(0.0F);
        proj.setRotationDuration(2);
        proj.setDamage(damage);
        proj.setPlaneRotXDeg(-45.0F);
        proj.setPlaneRotYDeg(90.0F);
        proj.setPlaneRotZDeg(75.0F);
        level.addFreshEntity(proj);
    }
}
