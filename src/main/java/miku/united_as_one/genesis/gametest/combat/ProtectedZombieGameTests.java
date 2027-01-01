package miku.united_as_one.genesis.gametest.combat;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.entity.protected_zombie.ProtectedZombieDummy;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ProtectedZombieGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void protectedHealthAndReload(GameTestHelper helper) {
        var zombie = helper.spawn(EntityRegistry.PROTECTED_ZOMBIE_DUMMY.get(), 1, 1, 1);
        health(helper, zombie, 800);
        zombie.setAbsorptionAmount(3);
        zombie.hurt(zombie.damageSources().magic(), 100);
        health(helper, zombie, 793);
        zombie.heal(2);
        zombie.heal(Float.NaN);
        zombie.kill();
        zombie.setHealth(1);
        health(helper, zombie, 795);

        var saved = zombie.saveWithoutId(new CompoundTag());
        zombie.discard();
        var copy = EntityRegistry.PROTECTED_ZOMBIE_DUMMY.get().create(helper.getLevel());
        helper.assertTrue(copy != null, "Cannot recreate protected zombie");
        copy.load(saved);
        helper.assertTrue(helper.getLevel().addFreshEntity(copy), "Cannot re-add protected zombie");
        health(helper, copy, 795);
        copy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400);
        copy.setHealth(0);
        health(helper, copy, 397.5F);
        copy.heal(100);
        health(helper, copy, 400);
        copy.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void protectedDeath(GameTestHelper helper) {
        var zombie = helper.spawn(EntityRegistry.PROTECTED_ZOMBIE_DUMMY.get(), 1, 1, 1);
        for (int hit = 1; hit <= 80; hit++) {
            zombie.invulnerableTime = 0;
            zombie.hurt(zombie.damageSources().magic(), 50);
            health(helper, zombie, 800 - hit * 10);
        }
        helper.assertTrue(zombie.isDeadOrDying() && !zombie.isAlive(), "Last hit must start death");
        zombie.heal(10);
        health(helper, zombie, 0);
        zombie.discard();
        helper.succeed();
    }

    private static void health(GameTestHelper helper, ProtectedZombieDummy zombie, float expected) {
        helper.assertTrue(zombie.getHealth() == expected,
                "Expected health " + expected + ", got " + zombie.getHealth());
    }
}
