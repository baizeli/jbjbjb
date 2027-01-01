package miku.united_as_one.genesis.gametest.spell;

import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.entity.thunder.DeathLaserEntity;
import miku.united_as_one.genesis.content.spell.SpellRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DeathLaserGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void castStartsNearOwnerAndHonorsDamageWindow(GameTestHelper helper) {
        var level = helper.getLevel();
        // GameTest may place the structure at Y=-60. Keep the beam in open air on every seed.
        int y = level.getMaxBuildHeight() - 20 - helper.absolutePos(BlockPos.ZERO).getY();
        var caster = helper.spawn(EntityType.COW, 0, y, 0);
        caster.setYRot(0);
        caster.setXRot(0);
        caster.setYHeadRot(0);
        var target = helper.spawn(EntityType.COW, 0, y, 4);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        target.setHealth(200);
        var blocked = helper.spawn(EntityType.COW, 0, y, 11);
        BlockPos wall = caster.blockPosition().offset(0, 1, 7);
        var original = level.getBlockState(wall);
        var area = caster.getBoundingBox().inflate(3);
        try {
            level.setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            var spell = SpellRegistry.THUNDER_LASER_SPELL.get();
            spell.onCast(level, 1, caster, CastSource.MOB, new MagicData());
            var beams = level.getEntitiesOfClass(DeathLaserEntity.class, area);
            helper.assertTrue(beams.size() == 1, "beam must be tracked near its owner before the first tick");
            var beam = beams.get(0);
            helper.assertTrue(beam.caster == caster && beam.getLaserLength() == 20 && beam.getDuration() == 80,
                    "cast settings");
            for (int tick = 1; tick <= 105; tick++) {
                float previous = target.getHealth();
                beam.tickCount++;
                beam.tick();
                boolean damageTick = tick >= 30 && tick <= 100 && tick % 10 == 0;
                helper.assertTrue(damageTick ? target.getHealth() < previous : target.getHealth() == previous,
                        "incorrect damage at tick " + tick + " from " + beam.position() + " to " + target.position()
                                + ", health " + previous + " -> " + target.getHealth());
            }
            helper.assertTrue(beam.isRemoved(), "beam must expire after fading");
            helper.assertTrue(blocked.getHealth() == blocked.getMaxHealth(), "wall must stop damage");
            helper.assertTrue(caster.getHealth() == caster.getMaxHealth(), "caster must be excluded");

            spell.onCast(level, 1, caster, CastSource.MOB, new MagicData());
            var interrupted = level.getEntitiesOfClass(DeathLaserEntity.class, area).get(0);
            float previous = target.getHealth();
            interrupted.tickCount = 30;
            caster.discard();
            interrupted.tick();
            helper.assertTrue(interrupted.isRemoved() && target.getHealth() == previous,
                    "no final hit after the caster leaves");
        } finally {
            level.getEntitiesOfClass(DeathLaserEntity.class, area).forEach(Entity::discard);
            level.setBlockAndUpdate(wall, original);
            caster.discard();
            target.discard();
            blocked.discard();
        }
        helper.succeed();
    }

    private DeathLaserGameTests() {
    }
}
