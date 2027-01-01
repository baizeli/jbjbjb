package miku.united_as_one.genesis.gametest.spell;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import io.redspace.ironsspellbooks.entity.spells.fiery_dagger.FieryDaggerEntity;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.entity.spell.blood_boss.blood_dagger.BloodDaggerEntity;
import miku.united_as_one.genesis.content.spell.SpellRegistry;
import miku.united_as_one.genesis.content.spell.targeting.SpellTargets;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.Comparator;
import java.util.List;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChaosCastingGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void targetAndVolley(GameTestHelper helper) {
        var level = helper.getLevel();
        var caster = helper.spawn(EntityType.COW, 0, 18, 0);
        var target = helper.spawn(EntityType.PIG, 3, 18, 4);
        var origin = caster.position();
        var destination = target.position();
        var data = new MagicData();
        data.setAdditionalCastData(new TargetEntityCastData(target));
        helper.assertTrue(SpellTargets.resolve(level, caster, data, 5) == target, "exact range");
        helper.assertTrue(SpellTargets.resolve(level, caster, data, 4.99F) == null, "outside range");
        SpellRegistry.AMENOFUWARI_SPELL.get().onCast(level, 1, caster, CastSource.MOB, data);
        helper.assertTrue(caster.position().equals(destination) && target.position().equals(origin), "position swap");

        caster.setYRot(57.25F);
        float angle = -Utils.getAngle(target.getX(), target.getZ(), caster.getX(), caster.getZ()) + Mth.HALF_PI;
        for (var spell : List.of(SpellRegistry.GUTRENDER_PUNCTURE.get(), SpellRegistry.BLAZING_BLADE_BARRAGE.get())) {
            data.setAdditionalCastData(new TargetEntityCastData(target));
            spell.onCast(level, 2, caster, CastSource.MOB, data);
            var blades = level.getEntitiesOfClass(FieryDaggerEntity.class, caster.getBoundingBox().inflate(5),
                    blade -> blade.getOwner() == caster);
            blades.sort(Comparator.comparingInt(blade -> blade.delay));
            helper.assertTrue(blades.size() == 7, "seven blades");
            int start = blades.get(0).delay;
            helper.assertTrue(start >= 30 && start <= 70, "base delay");
            for (int i = 0; i < blades.size(); i++) {
                var blade = blades.get(i);
                Vec3 originalOffset = new Vec3(1.5D * caster.getScale(), 0, 0)
                        .zRot(Mth.lerp(i / 6.0F, 0, -Mth.PI)).yRot(angle).add(0, caster.getEyeHeight(), 0);
                Vec3 originalPosition = caster.position().add(originalOffset.yRot(caster.getYRot()));
                helper.assertTrue(blade.position().distanceToSqr(originalPosition) < 1.0E-12
                        && blade.ownerTrack.distanceToSqr(originalOffset) < 1.0E-12, "blade geometry " + i);
                helper.assertTrue(blade.getTargetEntity() == target && blade.delay == start + i * 2, "target and delay");
                helper.assertTrue((blade instanceof BloodDaggerEntity) == (spell == SpellRegistry.GUTRENDER_PUNCTURE.get()),
                        "blade type");
                helper.assertTrue(blade.getDamage() == spell.getSpellPower(2, caster), "damage");
                blade.discard();
            }
        }
        target.discard();
        helper.assertTrue(SpellTargets.resolve(level, caster, data, 50) == null, "removed target");
        caster.discard();
        helper.succeed();
    }

    private ChaosCastingGameTests() {
    }
}
