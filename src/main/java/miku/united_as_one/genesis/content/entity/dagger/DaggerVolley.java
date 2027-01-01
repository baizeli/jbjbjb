package miku.united_as_one.genesis.content.entity.dagger;

import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.spells.fiery_dagger.FieryDaggerEntity;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.function.Function;

/** Shared seven-blade semicircle used by puncture, barrage and the boss dagger. */
public final class DaggerVolley {
    private static final int COUNT = 7;
    private static final float[] HORIZONTAL = new float[COUNT];
    private static final float[] VERTICAL = new float[COUNT];

    static {
        for (int i = 0; i < COUNT; i++) {
            float angle = Mth.lerp(i / (COUNT - 1.0F), 0.0F, -Mth.PI);
            HORIZONTAL[i] = Mth.cos(angle);
            VERTICAL[i] = -Mth.sin(angle);
        }
    }

    private DaggerVolley() {
    }

    public static void launch(ServerLevel level, LivingEntity caster, LivingEntity target,
                              LivingEntity soundSource, float damage, Function<Level, FieryDaggerEntity> factory) {
        soundSource.playSound(SoundRegistry.FIRE_CAST.get(), 2.0F, Utils.random.nextIntBetweenInclusive(80, 110) * 0.01F);
        int delay = Utils.random.nextIntBetweenInclusive(30, 70);
        float heading = -Utils.getAngle(target.getX(), target.getZ(), caster.getX(), caster.getZ()) + Mth.HALF_PI;
        float cos = Mth.cos(heading);
        float sin = Mth.sin(heading);
        double radius = 1.5D * caster.getScale();
        double height = caster.getEyeHeight();
        Vec3 origin = caster.position();
        // Preserve the old second yaw transform at spawn, independent of the subsequent tracked offset.
        float yawCos = Mth.cos(caster.getYRot());
        float yawSin = Mth.sin(caster.getYRot());
        for (int i = 0; i < COUNT; i++) {
            double side = radius * HORIZONTAL[i];
            Vec3 offset = new Vec3(side * cos, height + radius * VERTICAL[i], -side * sin);
            FieryDaggerEntity dagger = factory.apply(level);
            dagger.setOwner(caster);
            dagger.ownerTrack = offset;
            dagger.setTarget(target);
            dagger.setPos(origin.x + (offset.x * yawCos + offset.z * yawSin), origin.y + offset.y,
                    origin.z + (offset.z * yawCos - offset.x * yawSin));
            dagger.delay = delay + i * 2;
            dagger.setDamage(damage);
            level.addFreshEntity(dagger);
        }
    }
}
