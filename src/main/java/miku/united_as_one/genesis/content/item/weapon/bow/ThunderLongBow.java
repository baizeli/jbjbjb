package miku.united_as_one.genesis.content.item.weapon.bow;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.entity.spells.lightning_lance.LightningLanceProjectile;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;

public class ThunderLongBow extends SpellBowItem {
    public static final String PROJECTILE_MARKER = "GeniusGenesis_ThunderLongBow";

    public ThunderLongBow(Properties properties) {
        super(properties, 3, "lightning_lance", SchoolRegistry.LIGHTNING, 20, 10);
    }

    @Override
    protected void shoot(ItemStack stack, ServerLevel level, ServerPlayer player, float power) {
        LightningLanceProjectile projectile = new LightningLanceProjectile(level, player);
        projectile.setPos(player.getEyePosition().add(player.getForward()));
        projectile.shoot(player.getLookAngle());
        projectile.setDamage(16 * (1 + stack.getEnchantmentLevel(Enchantments.POWER_ARROWS) * 0.05F) + power * 4);
        projectile.getPersistentData().putBoolean(PROJECTILE_MARKER, true);
        level.addFreshEntity(projectile);
    }
}
