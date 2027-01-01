package miku.bai_ze_li.genesis.api.render.effect.slash;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

public class SlashEffectAPI {
    public static final int DEFAULT_COLOR = 0xFF4AA6FF;

    @OnlyIn(Dist.CLIENT)
    public static void spawnOnEntity(LivingEntity attacker, Entity target) {
        spawnOnEntity(attacker, target, DEFAULT_COLOR);
    }

    @OnlyIn(Dist.CLIENT)
    public static void spawnOnEntity(LivingEntity attacker, Entity target, int argbColor) {
        spawnOnEntity(attacker, target, argbColor, 1);
    }

    @OnlyIn(Dist.CLIENT)
    public static void spawnOnEntity(LivingEntity attacker, Entity target, int argbColor, int count) {
        Vec3 targetCenter = new Vec3(
                target.getX(),
                target.getY() + target.getBbHeight() / 2.0F,
                target.getZ()
        );

        float yaw = attacker.getYRot();
        float pitch = attacker.getXRot();

        for (int i = 0; i < count; i++) {
            SlashEffectManager.add(new SlashEffect(targetCenter, yaw, pitch, argbColor));
        }
    }

    @OnlyIn(Dist.CLIENT)
    public static void spawnForward(LivingEntity player, double distance) {
        spawnForward(player, distance, DEFAULT_COLOR);
    }

    @OnlyIn(Dist.CLIENT)
    public static void spawnForward(LivingEntity player, double distance, int argbColor) {
        Vec3 center = player.getEyePosition().add(player.getLookAngle().scale(distance));
        SlashEffectManager.add(new SlashEffect(center, player.getYRot(), player.getXRot(), argbColor));
    }
}
