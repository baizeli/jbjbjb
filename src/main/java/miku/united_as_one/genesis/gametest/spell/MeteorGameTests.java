package miku.united_as_one.genesis.gametest.spell;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.content.entity.meteor.MeteorProjectileEntity;
import miku.united_as_one.genesis.content.entity.meteor.MeteorShockwaveEntity;
import miku.united_as_one.genesis.content.entity.meteor.MeteorStarEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MeteorGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void impactAndLifetime(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = helper.spawn(EntityType.COW, 0, 1, 0);
        var block = helper.absolutePos(new BlockPos(0, 9, 0));
        var original = level.getBlockState(block);
        var area = new AABB(block).inflate(9, 24, 9);
        var above = block.getCenter().add(0, 1, 0);
        try {
            level.setBlockAndUpdate(block, Blocks.STONE.defaultBlockState());
            var meteor = new MeteorProjectileEntity(level, owner, 8, 4, 4);
            meteor.setPos(above);
            meteor.setDeltaMovement(0, -1, 0);
            tick(meteor);
            var stars = level.getEntitiesOfClass(MeteorStarEntity.class, area);
            helper.assertTrue(meteor.isRemoved() && stars.size() == 3, "one impact must spawn three stars");
            for (var star : stars) {
                helper.assertTrue(star.getOwner() == owner, "star owner");
                helper.assertTrue(Math.abs(star.getDeltaMovement().length() - 1.45) < 1e-5, "star speed");
            }
            var star = stars.get(0);
            star.tickCount = 80;
            var saved = star.saveWithoutId(new CompoundTag());
            star.discard();
            var restored = EntityRegistry.METEOR_STAR.get().create(level);
            restored.load(saved);
            helper.assertTrue(restored.getOwner() == owner && restored.tickCount == 80, "age and owner after load");
            restored.setPos(above);
            restored.setDeltaMovement(0, -1, 0);
            tick(restored);
            helper.assertTrue(restored.isRemoved(), "star removal");
            var waves = level.getEntitiesOfClass(MeteorShockwaveEntity.class, area);
            helper.assertTrue(waves.size() == 2, "final-tick collision must generate only one additional wave");
            for (var wave : waves) {
                for (int i = 0; i < 15; i++) tick(wave);
                helper.assertTrue(!wave.isRemoved(), "early wave expiry");
                tick(wave);
                helper.assertTrue(wave.isRemoved(), "wave must expire on tick 16");
            }
            meteor = new MeteorProjectileEntity(level, owner, 8, 4, 4);
            // Test range well clear of the structure, terrain and the three impact paths.
            meteor.setPos(above.x, level.getMaxBuildHeight() + 1, above.z);
            meteor.setDeltaMovement(0, 1, 0);
            for (int i = 0; i < 11; i++) tick(meteor);
            var flight = meteor.saveWithoutId(new CompoundTag());
            helper.assertTrue(!meteor.isRemoved() && flight.getDouble("TraveledDistance") == 11, "first 11 blocks");
            meteor.discard();
            meteor = EntityRegistry.METEOR_PROJECTILE.get().create(level);
            meteor.load(flight);
            for (int i = 11; i < 29; i++) tick(meteor);
            helper.assertTrue(!meteor.isRemoved() && meteor.getOwner() == owner, "range or owner lost on reload");
            tick(meteor);
            helper.assertTrue(meteor.isRemoved() && level.getEntitiesOfClass(MeteorStarEntity.class, area).size() == 2,
                    "30-block range expiry must not spawn stars");
        } finally {
            level.getEntitiesOfClass(MeteorStarEntity.class, area).forEach(Entity::discard);
            level.getEntitiesOfClass(MeteorShockwaveEntity.class, area).forEach(Entity::discard);
            level.setBlockAndUpdate(block, original);
            owner.discard();
        }
        helper.succeed();
    }

    private static void tick(Entity entity) {
        // The world advances the entity's age before calling tick().
        entity.tickCount++;
        entity.tick();
    }

    private MeteorGameTests() {
    }
}
