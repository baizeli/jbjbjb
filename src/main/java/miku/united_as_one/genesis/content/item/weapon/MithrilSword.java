package miku.united_as_one.genesis.content.item.weapon;

import io.redspace.ironsspellbooks.api.item.weapons.MagicSwordItem;
import io.redspace.ironsspellbooks.api.registry.SpellDataRegistryHolder;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import java.util.Map;
import miku.united_as_one.genesis.network.GenesisNetwork;
import miku.united_as_one.genesis.network.packet.SpawnSlashPacket;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

@SuppressWarnings("removal")
public class MithrilSword extends MagicSwordItem {
    public MithrilSword(Tier tier, Properties properties) {
        super(tier, (int) -tier.getAttackDamageBonus(), 0.0F,
                SpellDataRegistryHolder.of(new SpellDataRegistryHolder(SpellRegistry.RAY_OF_FROST_SPELL, 5)),
                Map.of(), properties);
    }

    public void hitTargets(Level level, LivingEntity owner, int stage, float multiplier) {
        float range = stage == 2 ? 5.6F : 4.2F;
        float halfAngleCos = stage == 2 ? 0.10F : 0.24F;
        float damage = (float) owner.getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier;
        if (damage <= 0.0F) {
            return;
        }

        Vec3 origin = owner.getEyePosition();
        Vec3 look = owner.getLookAngle().normalize();
        AABB area = owner.getBoundingBox().inflate(range, 2.0D, range);
        DamageSource source = owner instanceof Player player
                ? owner.damageSources().playerAttack(player)
                : owner.damageSources().mobAttack(owner);

        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive() && entity != owner && !owner.isAlliedTo(entity))) {
            Vec3 center = target.getBoundingBox().getCenter();
            double dx = center.x - origin.x;
            double dy = center.y - origin.y;
            double dz = center.z - origin.z;
            double distanceSqr = dx * dx + dy * dy + dz * dz;
            if (distanceSqr > range * range || distanceSqr < 0.0001D) {
                continue;
            }
            double distance = Math.sqrt(distanceSqr);
            double alignment = dx / distance * look.x + dy / distance * look.y + dz / distance * look.z;
            if (alignment < halfAngleCos) {
                continue;
            }

            target.hurt(source, damage);
        }
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (!attacker.level().isClientSide) {
            GenesisNetwork.sendToTrackingAndSelf(attacker,
                    new SpawnSlashPacket(attacker.getId(), target.getId(), SpawnSlashPacket.Kind.MITHRIL));
        }
        return super.hurtEnemy(stack, target, attacker);
    }
}
