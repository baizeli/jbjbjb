package miku.united_as_one.genesis.content.spell.ice;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.SpellAnimations;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.entity.spells.ice_tomb.IceTombEntity;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import miku.united_as_one.genesis.content.spell.targeting.SpellTargets;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;

@AutoSpellConfig
public final class SnowBurialSpell extends IceSpell {
    public static final String ID = "snow_burial";
    private static final int RANGE = 48;
    private static final int DURATION = 300;

    public SnowBurialSpell() {
        super(ID, 1, 240);
        baseManaCost = 600;
        castTime = 80;
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(damage(caster), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(DURATION, 1)));
    }

    @Override
    public AnimationHolder getCastFinishAnimation() {
        return SpellAnimations.FINISH_ANIMATION;
    }

    private static float damage(LivingEntity caster) {
        if (caster == null) return 60;
        float base = 60 + (float) (caster.getAttributeValue(AttributeRegistry.MAX_MANA.get()) * 0.1);
        float power = (float) caster.getAttributeValue(AttributeRegistry.SPELL_POWER.get());
        return base + (base * power / 100);
    }

    @Override
    public boolean checkPreCastConditions(Level level, int rank, LivingEntity caster, MagicData magic) {
        return SpellTargets.select(level, caster, magic, this, RANGE);
    }

    @Override
    public void onCast(Level level, int rank, LivingEntity caster, CastSource source, MagicData magic) {
        if (!(level instanceof ServerLevel server)) return;
        magic.setMana(0);
        var selected = SpellTargets.resolve(server, caster, magic, RANGE);
        if (selected != null) {
            var targets = server.getEntitiesOfClass(LivingEntity.class, selected.getBoundingBox().inflate(2),
                    target -> !(target instanceof Player) && canAffect(caster, target));
            if (!targets.isEmpty()) {
                float damage = damage(caster);
                for (var target : targets) bury(server, caster, target, damage);
            }
        }
        super.onCast(level, rank, caster, source, magic);
    }

    private void bury(ServerLevel level, LivingEntity caster, LivingEntity target, float damage) {
        target.hurt(getDamageSource(caster), damage);
        double y = target.getY() + target.getBbHeight() + 0.5D;
        MagicManager.spawnParticles(level, ParticleHelper.SNOWFLAKE,
                target.getX(), y, target.getZ(), 200, 0.8, 1.4, 0.8, 0.15, false);
        MagicManager.spawnParticles(level, ParticleHelper.SNOW_DUST,
                target.getX(), y, target.getZ(), 100, 0.8, 1.4, 0.8, 0.1, false);

        if (!target.isAlive()) return;
        var tomb = new IceTombEntity(level, caster);
        tomb.moveTo(target.position());
        tomb.setLifetime(DURATION);
        tomb.setEvil();
        if (level.addFreshEntity(tomb) && !target.startRiding(tomb, true)) tomb.discard();
    }
}
