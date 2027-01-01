package miku.united_as_one.genesis.content.spell.evocation;

import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import io.redspace.ironsspellbooks.api.util.Utils;
import miku.united_as_one.genesis.content.entity.iron.ThrownIron;
import miku.united_as_one.genesis.content.spell.GenesisSpell;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

abstract class IronProjectileSpell extends GenesisSpell {
    IronProjectileSpell(String id, int cooldown, int mana, int manaPerLevel) {
        super(id, SchoolRegistry.EVOCATION_RESOURCE, SpellRarity.COMMON, 10, cooldown);
        baseManaCost = mana;
        manaCostPerLevel = manaPerLevel;
        baseSpellPower = 0;
        spellPowerPerLevel = 0;
        castTime = 0;
    }

    @Override
    public final CastType getCastType() {
        return CastType.INSTANT;
    }

    private static float damage(int rank) {
        return 6.0F + (rank - 1) * 0.5F;
    }

    static MutableComponent damageText(int rank) {
        return Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(damage(rank), 1));
    }

    static ThrownIron projectile(ServerLevel level, LivingEntity caster, int rank) {
        var iron = new ThrownIron(level, caster);
        iron.setDamage(damage(rank));
        iron.setLifeTime(200);
        return iron;
    }
}
