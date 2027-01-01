package miku.united_as_one.genesis.combat.meleeproj;

import io.redspace.ironsspellbooks.api.util.CameraShakeData;
import io.redspace.ironsspellbooks.api.util.CameraShakeManager;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.content.entity.effect.MeleeDamageTextEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

public final class MeleeProjHooks {
    private MeleeProjHooks() {
    }

    public static void shakeInRadius(LivingEntity source, float radius, int durationTicks) {
        if (!(source.level() instanceof ServerLevel level) || radius <= 0 || durationTicks <= 0) {
            return;
        }
        CameraShakeManager.addCameraShake(new CameraShakeData(level, durationTicks, source.position(), radius));
    }

    public static void spawnDamageText(LivingEntity target, float actualDamage) {
        if (target == null || actualDamage <= 0.0F || !(target.level() instanceof ServerLevel level)) {
            return;
        }
        MeleeDamageTextEntity text = new MeleeDamageTextEntity(
                EntityRegistry.MELEE_DAMAGE_TEXT.get(),
                level,
                actualDamage
        );
        double offsetX = (target.getRandom().nextDouble() - 0.5D) * Math.max(0.35D, target.getBbWidth());
        double offsetZ = (target.getRandom().nextDouble() - 0.5D) * Math.max(0.35D, target.getBbWidth());
        text.moveTo(
                target.getX() + offsetX,
                target.getY() + target.getBbHeight() + 0.35D,
                target.getZ() + offsetZ,
                target.getYRot(),
                0.0F
        );
        level.addFreshEntity(text);
    }
}
