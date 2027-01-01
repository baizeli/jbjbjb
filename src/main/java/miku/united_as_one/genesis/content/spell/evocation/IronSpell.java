package miku.united_as_one.genesis.content.spell.evocation;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AutoSpellConfig;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

@AutoSpellConfig
public final class IronSpell extends IronProjectileSpell {
    public static final String ID = "iron_spell";

    public IronSpell() {
        super(ID, 2, 10, 2);
    }

    @Override
    public List<MutableComponent> getUniqueInfo(int rank, LivingEntity caster) {
        return List.of(damageText(rank));
    }

    @Override
    public void onCast(Level level, int rank, LivingEntity caster, CastSource source, MagicData magic) {
        if (level instanceof ServerLevel server) {
            var iron = projectile(server, caster, rank);
            iron.shootFromRotation(caster, caster.getXRot(), caster.getYRot(), 0, 1.0F, 0);
            level.addFreshEntity(iron);
        }
        super.onCast(level, rank, caster, source, magic);
    }
}
