package miku.united_as_one.genesis.content.item.weapon.bow;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.damage.SpellDamageSource;
import io.redspace.ironsspellbooks.entity.spells.ice_block.IceBlockProjectile;
import io.redspace.ironsspellbooks.entity.spells.ray_of_frost.RayOfFrostVisualEntity;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class FrostLongBow extends SpellBowItem {
    public FrostLongBow(Properties properties) {
        super(properties, 3, "ray_of_frost", SchoolRegistry.ICE, 50, 10);
    }

    @Override
    protected void shoot(ItemStack stack, ServerLevel level, ServerPlayer player, float power) {
        HitResult hitResult = Utils.raycastForEntity(level, player, 100, true, 0.15F);
        level.addFreshEntity(new RayOfFrostVisualEntity(level, player.getEyePosition(), hitResult.getLocation(), player));

        Vec3 hit = hitResult.getLocation();
        if (hitResult instanceof EntityHitResult entityHit) {
            IceBlockProjectile iceBlock = new IceBlockProjectile(level, player, null);
            iceBlock.moveTo(hit.x, hit.y + 5, hit.z);
            iceBlock.setDamage(power * 8);
            iceBlock.setAirTime(10);
            DamageSources.applyDamage(entityHit.getEntity(), power * 15,
                    SpellDamageSource.source(player, SpellRegistry.RAY_OF_FROST_SPELL.get()).setFreezeTicks((int) (power * 5 * 20)));
            level.addFreshEntity(iceBlock);
        } else if (hitResult.getType() == HitResult.Type.BLOCK) {
            MagicManager.spawnParticles(level, ParticleHelper.ICY_FOG,
                    hit.x, hit.y, hit.z,
                    4, 0, 0, 0, 0.3, true);
        }

        MagicManager.spawnParticles(level, ParticleHelper.SNOWFLAKE,
                hit.x, hit.y, hit.z,
                50, 0, 0, 0, 0.3, false);

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundRegistry.RAY_OF_FROST.get(), player.getSoundSource(),
                1, level.random.nextFloat() + 1.3F);
    }
}
