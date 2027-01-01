package miku.united_as_one.genesis.content.spell.dagger;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.entity.spells.fiery_dagger.FieryDaggerEntity;
import miku.united_as_one.genesis.content.entity.dagger.DaggerVolley;
import miku.united_as_one.genesis.content.spell.GenesisSpell;
import miku.united_as_one.genesis.content.spell.targeting.SpellTargets;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Function;

public abstract class DaggerVolleySpell extends GenesisSpell {
    private static final float TARGET_RANGE = 50.0F;
    private final Function<Level, FieryDaggerEntity> factory;

    protected DaggerVolleySpell(String id, ResourceLocation school, SpellRarity rarity, int cooldown, int mana,
                                Function<Level, FieryDaggerEntity> factory) {
        super(id, school, rarity, 3, cooldown);
        this.factory = factory;
        manaCostPerLevel = mana;
        baseManaCost = mana;
        baseSpellPower = 8;
        spellPowerPerLevel = 3;
        castTime = 0;
    }

    @Override
    public final List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(Component.translatable("ui.irons_spellbooks.damage",
                Utils.stringTruncation(getSpellPower(spellLevel, caster), 1)));
    }

    @Override
    public final CastType getCastType() {
        return CastType.INSTANT;
    }

    @Override
    public final boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity caster, MagicData magic) {
        return SpellTargets.select(level, caster, magic, this, TARGET_RANGE);
    }

    @Override
    public final void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData magic) {
        if (level instanceof ServerLevel server) {
            var target = SpellTargets.resolve(server, caster, magic, TARGET_RANGE);
            if (target != null) {
                DaggerVolley.launch(server, caster, target, caster, getSpellPower(spellLevel, caster), factory);
            }
        }
        super.onCast(level, spellLevel, caster, source, magic);
    }
}
