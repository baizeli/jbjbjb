package miku.united_as_one.genesis.gametest.entity;

import io.redspace.ironsspellbooks.capabilities.magic.SummonManager;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SummonedWardenGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void digSurvivesSaveAndDuplicateCancel(GameTestHelper helper) {
        var type = EntityRegistry.SUMMONED_WARDEN.get();
        var warden = type.create(helper.getLevel());
        // Keep the entities off the world's tick list while counting the exact boundary.
        warden.setPos(helper.absolutePos(net.minecraft.core.BlockPos.ZERO).getCenter());
        warden.setNoAi(true);
        warden.setNoGravity(true);
        warden.startEmerging();
        warden.onUnSummon();
        for (int i = 0; i < 41; i++) warden.tick();
        var saved = warden.saveWithoutId(new CompoundTag());
        warden.discard();
        var restored = type.create(helper.getLevel());
        restored.load(saved);
        restored.onUnSummon();
        for (int i = 41; i < 99; i++) restored.tick();
        helper.assertTrue(!restored.isRemoved() && restored.hasPose(Pose.DIGGING), "must dig through tick 99");
        restored.tick();
        helper.assertTrue(restored.isRemoved(), "must be removed on tick 100 with NoAI");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void ownerAndAnger(GameTestHelper helper) {
        var owner = helper.spawn(EntityType.COW, 1, 1, 1);
        var warden = helper.spawn(EntityRegistry.SUMMONED_WARDEN.get(), 2, 1, 1);
        var enemy = helper.spawn(EntityType.SLIME, 3, 1, 1);
        owner.setNoAi(true);
        enemy.setNoAi(true);
        SummonManager.setOwner(warden, owner);
        helper.assertTrue(warden.getOwner() == owner && owner.getUUID().equals(warden.getOwnerUUID()), "owner");
        helper.assertTrue(!warden.canTargetEntity(owner) && warden.canTargetEntity(enemy), "target filters");
        helper.assertTrue(!warden.hurt(owner.damageSources().mobAttack(owner), 10), "owner damage");
        warden.getBrain().setMemory(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE);
        owner.setLastHurtByMob(enemy);
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(warden.getAngerManagement().getActiveAnger(enemy) >= 140, "owner attacker anger");
            helper.assertTrue(warden.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == enemy,
                    "owner attacker priority");
            warden.discard();
            enemy.discard();
            owner.discard();
            helper.succeed();
        });
    }

    private SummonedWardenGameTests() {
    }
}
