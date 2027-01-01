package miku.united_as_one.genesis.gametest.entity;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.content.entity.dagger.BloodDaggerEntity;
import miku.united_as_one.genesis.content.entity.dagger.BloodField;
import miku.united_as_one.genesis.content.damage.DamageTypes;
import miku.united_as_one.genesis.mixin.ironsspellbooks.dagger.FieryDaggerAccessor;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class BloodDaggerGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void ringsAndField(GameTestHelper helper) {
        var level = helper.getLevel();
        var owner = helper.spawn(EntityType.COW, 0, 123, 0);
        var target = helper.spawn(EntityType.COW, 1, 123, 0);
        var area = owner.getBoundingBox().inflate(16);
        var dagger = new BloodDaggerEntity(level);
        dagger.setOwner(owner);
        dagger.setPos(owner.position());
        dagger.setDamage(8);
        dagger.setExplosionRadius(3);
        dagger.delay = 7;
        try {
            dagger.createDaggerZone(dagger.position());
            var blades = level.getEntitiesOfClass(BloodDaggerEntity.class, area, b -> b.getOwner() == owner);
            var fields = level.getEntitiesOfClass(BloodField.class, area, f -> f.getOwner() == owner);
            helper.assertTrue(blades.size() == 6 + 12 && fields.size() == 1, "two rings followed by one field");
            var field = fields.get(0);
            for (var blade : blades) {
                helper.assertTrue(blade.getId() < field.getId() && blade.delay >= 7 && blade.delay < 27,
                        "spawn order and jitter");
                helper.assertTrue(((FieryDaggerAccessor) blade).genesis$isGrounded(), "grounded child");
            }
            var restored = new BloodDaggerEntity(level);
            restored.load(blades.get(0).saveWithoutId(new CompoundTag()));
            helper.assertTrue(((FieryDaggerAccessor) restored).genesis$isGrounded(), "zone state after load");
            helper.assertTrue(field.getDuration() == 300 && field.getDelay() == 32 && field.getRadius() == 4,
                    "field duration, delay and radius");
            field.applyEffect(target);
            helper.assertTrue(target.getHealth() == 6 && target.getLastDamageSource() != null
                    && target.getLastDamageSource().is(DamageTypes.BLOOD_FIELD), "real field damage type");
            field.tickCount = 105;
            var loaded = EntityRegistry.BLOOD_FIELD.get().create(level);
            loaded.load(field.saveWithoutId(new CompoundTag()));
            helper.assertTrue(loaded.tickCount == 105 && loaded.getDelay() == 32 && loaded.getDuration() == 300
                    && loaded.getRadiusPerTick() == field.getRadiusPerTick(), "field resume");
            loaded.tickCount = 332;
            loaded.tick();
            helper.assertTrue(!loaded.isRemoved(), "field should remain through duration");
            loaded.tickCount++;
            loaded.tick();
            helper.assertTrue(loaded.isRemoved(), "field expiry");
        } finally {
            level.getEntitiesOfClass(BloodDaggerEntity.class, area).forEach(Entity::discard);
            level.getEntitiesOfClass(BloodField.class, area).forEach(Entity::discard);
            owner.discard();
            target.discard();
        }
        helper.succeed();
    }

    private BloodDaggerGameTests() {
    }
}
