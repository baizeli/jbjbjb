package miku.united_as_one.genesis.gametest.spell;

import io.redspace.ironsspellbooks.entity.mobs.wizards.fire_boss.FireBossEntity;
import io.redspace.ironsspellbooks.registries.EntityRegistry;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.spell.chaos.blood_war.BloodWarEvents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FireBossExpiryGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void expiresWithoutLootOrDanglingReferences(GameTestHelper helper) {
        var level = helper.getLevel();
        var passenger = helper.spawn(EntityType.COW, 0, 85, 0);
        passenger.setNoGravity(true);
        var boss = new FireBossEntity(EntityRegistry.FIRE_BOSS.get(), level);
        boss.setPos(passenger.position());
        boss.setNoAi(true);
        boss.setNoGravity(true);
        helper.assertTrue(level.addFreshEntity(boss) && passenger.startRiding(boss, true), "tracked boss with passenger");

        var data = boss.getPersistentData();
        var area = boss.getBoundingBox().inflate(2);
        var normal = new LivingEvent.LivingTickEvent(boss);
        BloodWarEvents.tick(normal);
        helper.assertTrue(!normal.isCanceled() && !boss.isRemoved(), "ordinary fire boss is unaffected");
        data.putInt(Genesis.KEY_LIFE_TICKS, 1);
        BloodWarEvents.tick(normal);
        helper.assertTrue(data.getInt(Genesis.KEY_LIFE_TICKS) == 0 && boss.isInvulnerable() && boss.isAlive(),
                "last protected tick");
        var expiry = new LivingEvent.LivingTickEvent(boss);
        BloodWarEvents.tick(expiry);
        helper.assertTrue(expiry.isCanceled() && boss.getRemovalReason() == Entity.RemovalReason.DISCARDED,
                "expire through discard");
        helper.assertTrue(!data.contains(Genesis.KEY_LIFE_TICKS) && !passenger.isPassenger(), "detached passenger");
        helper.assertTrue(level.getEntity(boss.getId()) == null && level.getEntity(boss.getUUID()) == null
                && !boss.isAddedToWorld(), "both world indexes cleared");
        helper.assertTrue(level.getEntitiesOfClass(FireBossEntity.class, area).isEmpty(), "spatial index cleared");
        helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, area).isEmpty()
                && level.getEntitiesOfClass(ExperienceOrb.class, area).isEmpty(), "no item or XP loot");

        var replacement = new FireBossEntity(EntityRegistry.FIRE_BOSS.get(), level);
        replacement.setPos(boss.position());
        replacement.setUUID(boss.getUUID());
        helper.assertTrue(level.addFreshEntity(replacement), "expired UUID is reusable");
        replacement.discard();
        int start = passenger.tickCount;
        helper.runAfterDelay(3, () -> {
            helper.assertTrue(passenger.tickCount > start && level.getEntity(passenger.getUUID()) == passenger,
                    "other entities remain scheduled");
            passenger.discard();
            helper.succeed();
        });
    }

    private FireBossExpiryGameTests() {
    }
}
