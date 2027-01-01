package miku.united_as_one.genesis.content.spell.summon;

import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import miku.united_as_one.genesis.content.spell.GenesisSpell;
import net.minecraft.resources.ResourceLocation;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.ICastDataSerializable;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import io.redspace.ironsspellbooks.capabilities.magic.RecastResult;
import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import io.redspace.ironsspellbooks.capabilities.magic.SummonedEntitiesCastData;
import miku.united_as_one.genesis.content.entity.summon.SummonedAlly;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;

/** Shared placement, ownership and recast lifecycle for a pair of summoned mobs. */
public abstract class PairedSummonSpell<T extends Mob & SummonedAlly> extends GenesisSpell {
    private static final int PAIR_SIZE = 2;
    private final int duration;

    protected PairedSummonSpell(String id, ResourceLocation school, int maxLevel, double cooldownSeconds,
                                int durationTicks) {
        super(id, school, SpellRarity.LEGENDARY, maxLevel, cooldownSeconds);
        duration = durationTicks;
    }

    protected abstract EntityType<T> summonType();

    protected abstract float health(int level);

    protected abstract float damage(int level);

    protected abstract void prepare(T summon, int level);

    protected void onSummoned(ServerLevel level, LivingEntity caster, T summon) {
    }

    @Override
    public final List<MutableComponent> getUniqueInfo(int spellLevel, LivingEntity caster) {
        return List.of(
                Component.translatable("ui.irons_spellbooks.summon_count", PAIR_SIZE),
                Component.translatable("ui.irons_spellbooks.hp", Utils.stringTruncation(health(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.damage", Utils.stringTruncation(damage(spellLevel), 1)),
                Component.translatable("ui.irons_spellbooks.duration", Utils.timeFromTicks(duration, 1)));
    }

    @Override
    public final CastType getCastType() {
        return CastType.LONG;
    }

    @Override
    public final int getRecastCount(int spellLevel, @Nullable LivingEntity caster) {
        return PAIR_SIZE;
    }

    @Override
    public final void onRecastFinished(ServerPlayer player, RecastInstance recast, RecastResult result,
                                       ICastDataSerializable data) {
        if (SummonManager.recastFinishedHelper(player, recast, result, data)) {
            super.onRecastFinished(player, recast, result, data);
        }
    }

    @Override
    public final ICastDataSerializable getEmptyCastData() {
        return new SummonedEntitiesCastData();
    }

    @Override
    public final void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData magic) {
        if (!(level instanceof ServerLevel server)) return;
        var recasts = magic.getPlayerRecasts();
        if (!recasts.hasRecastForSpell(this)) {
            var data = new SummonedEntitiesCastData();
            var look = caster.getLookAngle();
            EntityType<T> type = summonType();
            for (int side = 1; side >= -1; side -= 2) {
                T mob = type.create(server);
                if (mob == null) continue;
                mob.setPos(caster.getX() - look.z * 2 * side, caster.getY(), caster.getZ() + look.x * 2 * side);
                mob.setYRot(caster.getYRot());
                mob.setXRot(caster.getXRot());
                prepare(mob, spellLevel);
                Objects.requireNonNull(mob.getAttribute(Attributes.ATTACK_DAMAGE)).setBaseValue(damage(spellLevel));
                Objects.requireNonNull(mob.getAttribute(Attributes.MAX_HEALTH)).setBaseValue(health(spellLevel));
                mob.setHealth(mob.getMaxHealth());

                // Join callbacks need the owner. initSummon would send SetSummonOwnerEvent a second time.
                SummonManager.setOwner(mob, caster);
                if (!server.addFreshEntity(mob) || mob.isRemoved()) {
                    SummonManager.removeSummon(mob);
                    continue;
                }
                SummonManager.setDuration(mob, duration);
                data.add(mob);
                onSummoned(server, caster, mob);
            }
            if (!data.getSummons().isEmpty()) {
                recasts.addRecast(new RecastInstance(getSpellId(), spellLevel, PAIR_SIZE, duration, source, data), magic);
            }
        }
        super.onCast(level, spellLevel, caster, source, magic);
    }
}
