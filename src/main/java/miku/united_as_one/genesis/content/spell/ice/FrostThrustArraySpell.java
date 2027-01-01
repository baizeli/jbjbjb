package miku.united_as_one.genesis.content.spell.ice;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.entity.spells.ice_spike.IceSpikeEntity;
import io.redspace.ironsspellbooks.entity.spells.ray_of_frost.RayOfFrostVisualEntity;
import io.redspace.ironsspellbooks.entity.spells.target_area.TargetedAreaEntity;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

@AutoSpellConfig
public final class FrostThrustArraySpell extends IceSpell {
    public static final String ID = "frost_thrust_array";
    private static final int RADIUS = 7;
    private static final int DURATION = 60;

    public FrostThrustArraySpell() {
        super(ID, 3, 60);
        manaCostPerLevel = 25;
        baseSpellPower = 6;
        spellPowerPerLevel = 2;
        castTime = DURATION;
        baseManaCost = 125;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage",
                        Utils.stringTruncation(getSpellPower(spellLevel, caster), 1)),
                Component.translatable("ui.irons_spellbooks.radius", Utils.stringTruncation(RADIUS, 1)));
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return SpellAnimations.OVERHEAD_MELEE_SWING_ANIMATION;
    }

    @Override
    public void onCast(Level level, int rank, LivingEntity caster, CastSource source, MagicData magic) {
        if (level instanceof ServerLevel server) {
            caster.playSound(SoundRegistry.ICE_CAST.get(), 1, 1);
            Vec3 origin = caster.position();
            TargetedAreaEntity.createTargetAreaEntity(level, origin, RADIUS, 0x0000FF).setDuration(DURATION);
            // Keep the original asymmetric height search and the three-dimensional distance cutoff.
            AABB area = new AABB(origin.x - RADIUS, origin.y - 5, origin.z - RADIUS,
                    origin.x + RADIUS, origin.y + 10, origin.z + RADIUS);
            var targets = level.getEntitiesOfClass(LivingEntity.class, area,
                    target -> target.distanceToSqr(origin) <= RADIUS * RADIUS && canAffect(caster, target));
            if (!targets.isEmpty()) {
                float power = getSpellPower(rank, caster);
                for (var target : targets) strike(server, caster, target, power);
            }
        }
        super.onCast(level, rank, caster, source, magic);
    }

    private void strike(ServerLevel level, LivingEntity caster, LivingEntity target, float power) {
        var spike = new IceSpikeEntity(level, caster);
        spike.setPos(target.getX() + 0.5, target.getY(), target.getZ() + 0.5);
        spike.setSpikeSize(3);
        spike.setWaitTime(0);
        spike.setDamage(power);
        level.addFreshEntity(spike);

        Vec3 start = target.position().add(0, 2.5, 0);
        Vec3 end = start.add(0, -10, 0).add(target.getLookAngle().scale(3));
        level.addFreshEntity(new RayOfFrostVisualEntity(level, start, end, target));
        DamageSources.applyDamage(target, power * 0.8F, getDamageSource(caster).setFreezeTicks(target.getTicksRequiredToFreeze()));
    }
}
