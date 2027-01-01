package miku.united_as_one.genesis.content.item.weapon;

import io.redspace.ironsspellbooks.entity.spells.fiery_dagger.FieryDaggerEntity;
import miku.united_as_one.genesis.content.entity.dagger.DaggerVolley;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public class FireBossDagger extends SwordItem {
    public FireBossDagger(Tier tier, int attackDamage, float attackSpeed, Properties properties) {
        super(tier, attackDamage, attackSpeed, properties);
    }

    @Override
    public boolean hurtEnemy(@NotNull ItemStack stack, @NotNull LivingEntity target, @NotNull LivingEntity attacker) {
        if (attacker.isShiftKeyDown() && attacker instanceof Player player && player.getAttackStrengthScale(0.0F) >= 1.0F) {
            if (attacker.level() instanceof ServerLevel server) {
                DaggerVolley.launch(server, player, target, target, 12.0F * 0.15F, FieryDaggerEntity::new);
            }
            player.resetAttackStrengthTicker();
            return true;
        }

        target.setSecondsOnFire(5);
        return super.hurtEnemy(stack, target, attacker);
    }

    @Override
    public @NotNull InteractionResultHolder<ItemStack> use(@NotNull Level level, Player player, @NotNull InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }

        if (!level.isClientSide) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 20, 4, false, false, true));
            player.getCooldowns().addCooldown(this, 240);
        }

        return InteractionResultHolder.success(stack);
    }
}
