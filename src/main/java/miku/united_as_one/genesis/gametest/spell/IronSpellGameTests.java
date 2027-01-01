package miku.united_as_one.genesis.gametest.spell;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.capabilities.magic.MultiTargetEntityCastData;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.content.entity.iron.ThrownIron;
import miku.united_as_one.genesis.content.spell.SpellRegistry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class IronSpellGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void lifetimeDamageAndRecasts(GameTestHelper helper) {
        var level = helper.getLevel();
        var caster = helper.spawn(EntityType.COW, 0, 96, 0);
        var victim = helper.spawn(EntityType.COW, 0, 96, 2);
        caster.setPos(caster.getX(), level.getMaxBuildHeight() - 30, caster.getZ());
        victim.setPos(caster.position().add(0, 0, 3));
        var iron = new ThrownIron(level, caster);
        iron.setDamage(8.5F);
        iron.setLifeTime(200);
        iron.tickCount = 119;
        var tag = iron.saveWithoutId(new CompoundTag());
        iron.discard();
        var restored = EntityRegistry.THROWN_IRON.get().create(level);
        restored.load(tag);
        helper.assertTrue(restored.getDamage() == 8.5F && restored.getOwner() == caster, "damage and owner");
        restored.setPos(caster.getX(), level.getMaxBuildHeight() + 1, caster.getZ());
        for (int i = 1; i <= 80; i++) {
            restored.tickCount++;
            restored.tick();
        }
        helper.assertTrue(!restored.isRemoved(), "remaining life before last tick");
        restored.tickCount++;
        restored.tick();
        helper.assertTrue(restored.isRemoved(), "remaining life must be 81 ticks");

        var magic = new MagicData();
        var spell = SpellRegistry.MULTI_IRON_SPELL.get();
        for (int i = 0; i < 2; i++) {
            magic.setAdditionalCastData(new TargetEntityCastData(victim));
            spell.onCast(level, 3, caster, CastSource.MOB, magic);
        }
        var recast = magic.getPlayerRecasts().getRecastInstance(spell.getSpellId());
        helper.assertTrue(recast.getTicksToLive() == 60 && recast.getTotalRecasts() == 6, "six shots in three seconds");
        var savedTargets = recast.getCastData().serializeNBT();
        var data = (MultiTargetEntityCastData) spell.getEmptyCastData();
        data.deserializeNBT(savedTargets);
        helper.assertTrue(data.getTargets().equals(List.of(victim.getUUID(), victim.getUUID())), "repeat target order");

        iron = new ThrownIron(level, caster);
        iron.setPos(victim.getX(), victim.getY() + 0.5, victim.getZ() - 1.2);
        iron.setDeltaMovement(0, 0, 1.5);
        iron.tick();
        var slow = victim.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        helper.assertTrue(iron.isRemoved() && victim.getHealth() == 4 && victim.invulnerableTime == 0, "iron hit removed "
                + iron.isRemoved() + " health " + victim.getHealth() + " iFrames " + victim.invulnerableTime);
        helper.assertTrue(slow != null && slow.getDuration() == 20 && slow.getAmplifier() == 2, "slow III for one second");
        victim.discard();
        caster.discard();
        helper.succeed();
    }

    private IronSpellGameTests() {
    }
}
