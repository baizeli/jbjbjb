package miku.united_as_one.genesis.content.item.weapon.bow;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.entity.spells.fiery_dagger.FieryDaggerEntity;
import io.redspace.ironsspellbooks.entity.spells.fire_arrow.FireArrowProjectile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;

public class FlameBow extends SpellBowItem {
    static final String PROJECTILE_MARKER = "FlameBow_Arrow";

    public FlameBow(Properties properties) {
        super(properties, 3, "fire_arrow", SchoolRegistry.FIRE, 50, 10);
    }

    @Override
    protected void shoot(ItemStack stack, ServerLevel level, ServerPlayer player, float power) {
        if (!player.isShiftKeyDown()) {
            FireArrowProjectile fireArrow = new FireArrowProjectile(level, player);
            fireArrow.setPos(player.getEyePosition().add(player.getForward()));
            fireArrow.shoot(player.getLookAngle());
            fireArrow.setDamage(power * 25);
            fireArrow.setExplosionRadius(5);
            fireArrow.getPersistentData().putBoolean(PROJECTILE_MARKER, true);
            level.addFreshEntity(fireArrow);
        } else {
            FieryDaggerEntity fieryDagger = new FieryDaggerEntity(level);
            fieryDagger.setOwner(player);
            fieryDagger.setPos(player.getEyePosition().add(player.getForward()));
            fieryDagger.shoot(player.getLookAngle());
            fieryDagger.setDamage(power * 8);
            fieryDagger.setExplosionRadius(5);
            fieryDagger.tickCount = 100;
            fieryDagger.delay = 10;
            level.addFreshEntity(fieryDagger);
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.FIRECHARGE_USE, player.getSoundSource(),
                1, 1 / (level.random.nextFloat() * 0.4F + 1.2F) + power * 0.5F);
    }
}
