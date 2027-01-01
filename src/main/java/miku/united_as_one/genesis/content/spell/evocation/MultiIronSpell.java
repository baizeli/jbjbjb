package miku.united_as_one.genesis.content.spell.evocation;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.ICastDataSerializable;
import io.redspace.ironsspellbooks.capabilities.magic.MultiTargetEntityCastData;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import io.redspace.ironsspellbooks.capabilities.magic.RecastResult;
import miku.united_as_one.genesis.content.spell.targeting.SpellTargets;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

@AutoSpellConfig
public final class MultiIronSpell extends IronProjectileSpell {
    public static final String ID = "multi_iron_spell";
    private static final int SHOTS = 6;
    private static final int RANGE = 10;
    private static final int WINDOW = 60;

    public MultiIronSpell() {
        super(ID, 20, 80, 16);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int rank, LivingEntity caster) {
        return List.of(damageText(rank), Component.translatable("ui.irons_spellbooks.projectile_count", SHOTS));
    }

    @Override
    public int getRecastCount(int rank, LivingEntity caster) {
        return SHOTS;
    }

    @Override
    public boolean checkPreCastConditions(Level level, int rank, LivingEntity caster, MagicData magic) {
        return SpellTargets.select(level, caster, magic, this, RANGE);
    }

    @Override
    public ICastDataSerializable getEmptyCastData() {
        return new MultiTargetEntityCastData(new Entity[0]);
    }

    @Override
    public void onCast(Level level, int rank, LivingEntity caster, CastSource source, MagicData magic) {
        if (level instanceof ServerLevel server) {
            var target = SpellTargets.resolve(server, caster, magic, RANGE);
            if (target != null) {
                var recasts = magic.getPlayerRecasts();
                String id = getSpellId();
                var active = recasts.getRecastInstance(id);
                if (active == null) {
                    recasts.addRecast(new RecastInstance(id, rank, SHOTS, WINDOW, source,
                            new MultiTargetEntityCastData((Entity) target)), magic);
                } else if (active.getCastData() instanceof MultiTargetEntityCastData data
                        && data.getTargets().size() < SHOTS) {
                    // Each selection costs a shot, including another selection of the same UUID.
                    data.addTarget(target.getUUID());
                }
            }
        }
        super.onCast(level, rank, caster, source, magic);
    }

    @Override
    public void onRecastFinished(ServerPlayer player, RecastInstance recast, RecastResult result,
                                 ICastDataSerializable data) {
        super.onRecastFinished(player, recast, result, data);
        if (!(data instanceof MultiTargetEntityCastData targets) || !player.isAlive() || result == RecastResult.DEATH) {
            return;
        }
        var level = player.serverLevel();
        var eye = player.getEyePosition();
        var selected = targets.getTargets();
        int count = Math.min(SHOTS, selected.size());
        for (int i = 0; i < count; i++) {
            if (!(level.getEntity(selected.get(i)) instanceof LivingEntity target)
                    || target == player || !target.isAlive()) continue;
            var center = target.getBoundingBox().getCenter();
            var iron = projectile(level, player, recast.getSpellLevel());
            // Projectile.shoot already normalizes its direction.
            iron.shoot(center.x - eye.x, center.y - eye.y, center.z - eye.z, 1.0F, 0);
            level.addFreshEntity(iron);
        }
    }
}
