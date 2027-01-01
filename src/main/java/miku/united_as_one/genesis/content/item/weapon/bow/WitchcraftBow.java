package miku.united_as_one.genesis.content.item.weapon.bow;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.util.CameraShakeData;
import io.redspace.ironsspellbooks.api.util.CameraShakeManager;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.spells.eldritch_blast.EldritchBlastVisualEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class WitchcraftBow extends SpellBowItem {
    private static final int RANGE = 22;

    public WitchcraftBow(Properties properties) {
        super(properties, 4, "sonic_boom", SchoolRegistry.ELDRITCH, 100, 100);
    }

    @Override
    protected void shoot(ItemStack stack, ServerLevel level, ServerPlayer player, float power) {
        Vec3 start = player.getEyePosition();
        Vec3 direction = player.getForward();
        Vec3 ray = direction.scale(RANGE);
        Vec3 end = start.add(ray);
        var targets = level.getEntities(player, player.getBoundingBox().expandTowards(ray).inflate(1.0));
        var blast = SpellRegistry.ELDRITCH_BLAST_SPELL.get();
        // Preserve the two damage passes, but query the shared bounding box just once.
        for (Entity target : targets) {
            if (Utils.checkEntityIntersecting(target, start, end, 0.4F).getType() == HitResult.Type.MISS) continue;
            target.invulnerableTime = 0;
            DamageSources.applyDamage(target, power * 16, level.damageSources().sonicBoom(player));
            Vec3 pos = target.position();
            Vec3 offset = horizontalRight(pos.subtract(player.position()), direction).scale(2);
            Vec3 above = pos.add(0, 5, 0);
            Vec3 below = pos.add(0, -5, 0);
            addEldritchVisual(level, above.subtract(offset), below, player);
            target.invulnerableTime = 0;
            DamageSources.applyDamage(target, power * 8, blast.getDamageSource(target, player));
            addEldritchVisual(level, above.add(offset), below, player);
            target.invulnerableTime = 0;
            DamageSources.applyDamage(target, power * 8, blast.getDamageSource(target, player));
        }

        Vec3 beamStart = start.add(0, -0.5, 0);
        Vec3 beamEnd = beamStart.add(ray);
        level.addFreshEntity(new EldritchBlastVisualEntity(level, beamStart, beamEnd, player));
        for (Entity target : targets) {
            if (target.isRemoved()) continue;
            if (Utils.checkEntityIntersecting(target, beamStart, beamEnd, 0.4F).getType() == HitResult.Type.MISS) continue;
            target.invulnerableTime = 0;
            DamageSources.applyDamage(target, power * 8, blast.getDamageSource(target, player));
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.WARDEN_SONIC_BOOM, player.getSoundSource(), 3.5F, 0.9F + level.random.nextFloat() * 0.2F);

        Vec3 forward = direction.normalize();
        for (int i = 0; i < RANGE; i++) {
            MagicManager.spawnParticles(level, ParticleTypes.SONIC_BOOM,
                    start.x + forward.x * i, start.y + forward.y * i, start.z + forward.z * i,
                    1, 0, 0, 0, 0, false);
        }

        CameraShakeManager.addCameraShake(new CameraShakeData(level, 30, player.position(), RANGE));
    }

    private static void addEldritchVisual(Level level, Vec3 start, Vec3 end, Player player) {
        EldritchBlastVisualEntity visual = new EldritchBlastVisualEntity(level, start, end, player);
        Vec3 direction = end.subtract(start);
        visual.setYRot((float) (Math.atan2(direction.z, direction.x) * 180 / Math.PI) - 90);
        visual.setXRot((float) (Math.atan2(direction.y, Math.sqrt(direction.x * direction.x + direction.z * direction.z)) * -160 / Math.PI));
        level.addFreshEntity(visual);
    }

    private static Vec3 horizontalRight(Vec3 targetVector, Vec3 fallbackLook) {
        Vec3 right = targetVector.normalize().cross(new Vec3(0, 1, 0));
        if (right.lengthSqr() < 1.0E-6D) {
            right = fallbackLook.normalize().cross(new Vec3(0, 1, 0));
        }
        if (right.lengthSqr() < 1.0E-6D) {
            return new Vec3(1, 0, 0);
        }
        return right.normalize();
    }
}
