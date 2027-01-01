package miku.united_as_one.genesis.content.item.weapon.bow;

import io.redspace.ironsspellbooks.api.util.CameraShakeData;
import io.redspace.ironsspellbooks.api.util.CameraShakeManager;
import io.redspace.ironsspellbooks.entity.spells.EchoingStrikeEntity;
import io.redspace.ironsspellbooks.entity.spells.FireEruptionAoe;
import io.redspace.ironsspellbooks.entity.spells.fire_arrow.FireArrowProjectile;
import io.redspace.ironsspellbooks.entity.spells.lightning_lance.LightningLanceProjectile;
import io.redspace.ironsspellbooks.entity.spells.magic_arrow.MagicArrowProjectile;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@SuppressWarnings("removal")
@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class BowProjectileEvents {
    private BowProjectileEvents() {
    }

    @SubscribeEvent
    public static void onFlameArrowImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof FireArrowProjectile fireArrow)) {
            return;
        }
        if (!fireArrow.getPersistentData().getBoolean(FlameBow.PROJECTILE_MARKER)) {
            return;
        }
        if (fireArrow.level().isClientSide || !(fireArrow.getOwner() instanceof LivingEntity owner)) {
            return;
        }

        Vec3 impactLocation = event.getRayTraceResult().getLocation();
        FireEruptionAoe aoe = new FireEruptionAoe(fireArrow.level(), 5);
        aoe.setOwner(owner);
        aoe.moveTo(impactLocation.x, impactLocation.y, impactLocation.z);
        fireArrow.level().addFreshEntity(aoe);
        CameraShakeManager.addCameraShake(new CameraShakeData(40, impactLocation, 12));
    }

    @SubscribeEvent
    public static void onLightningLanceImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof LightningLanceProjectile lanceProjectile)) {
            return;
        }
        if (lanceProjectile.level().isClientSide || !(lanceProjectile.getOwner() instanceof ServerPlayer player)) {
            return;
        }

        boolean bow = lanceProjectile.getPersistentData().getBoolean(ThunderLongBow.PROJECTILE_MARKER);
        boolean rune = RuneType.LIGHTNING.equippedBy(player);
        if (!bow && !rune) return;

        Entity target = impactTarget(event, lanceProjectile);
        LightningShockwave.emit(player, lanceProjectile, target, bow, rune);
    }

    @SubscribeEvent
    public static void onMagicArrowImpact(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof MagicArrowProjectile arrow)
                || !(arrow.getOwner() instanceof ServerPlayer player)
                || !(event.getRayTraceResult() instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof LivingEntity target)
                || !RuneType.ENDER.equippedBy(player)) return;

        var echo = new EchoingStrikeEntity(player.level(), player, arrow.getDamage(), 2.0F);
        echo.setTracking(target);
        echo.setPos(target.getBoundingBox().getCenter().subtract(0, echo.getBbHeight() * 0.5F, 0));
        echo.tickCount = 10;
        player.level().addFreshEntity(echo);
    }

    private static Entity impactTarget(ProjectileImpactEvent event, Projectile projectile) {
        HitResult hitResult = event.getRayTraceResult();
        if (hitResult instanceof EntityHitResult entityHit) {
            return entityHit.getEntity();
        }
        if (hitResult instanceof BlockHitResult blockHit) {
            BlockPos blockPos = blockHit.getBlockPos();
            projectile.setPos(blockPos.getX(), blockPos.getY() + 1.0D, blockPos.getZ());
        }
        return projectile;
    }
}
