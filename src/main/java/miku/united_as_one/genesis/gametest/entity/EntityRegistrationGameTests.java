package miku.united_as_one.genesis.gametest.entity;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EntityRegistrationGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void entityTypesAndAttributes(GameTestHelper helper) {
        long count = ForgeRegistries.ENTITY_TYPES.getKeys().stream()
                .filter(id -> id.getNamespace().equals(Genesis.MOD_ID)).count();
        helper.assertTrue(count == 15, "Expected 15 entity IDs, found " + count);
        check(helper, "blood_dagger", EntityRegistry.BLOOD_DAGGER_PROJECTILE, .5F, .5F, 64, 1);
        check(helper, "blood_field", EntityRegistry.BLOOD_FIELD, 4, 1.2F, 64, 1);
        check(helper, "blood_boss_fire_eruption", EntityRegistry.BLOOD_BOSS_FIRE_ERUPTION_AOE, 4, .8F, 64, 1);
        check(helper, "meteor_projectile", EntityRegistry.METEOR_PROJECTILE, .45F, .45F, 64, 1);
        check(helper, "meteor_star", EntityRegistry.METEOR_STAR, .6F, .6F, 64, 1);
        check(helper, "meteor_shockwave", EntityRegistry.METEOR_SHOCKWAVE, .25F, .25F, 64, 1);
        check(helper, "mithril_impact_ring", EntityRegistry.MITHRIL_IMPACT_RING, .25F, .25F, 64, 1);
        check(helper, "mithril_melee_slash", EntityRegistry.MITHRIL_MELEE_SLASH, .5F, .5F, 64, 1);
        check(helper, "melee_proj_base", EntityRegistry.MELEE_PROJ_BASE, .5F, .5F, 64, 1);
        check(helper, "melee_damage_text", EntityRegistry.MELEE_DAMAGE_TEXT, .1F, .1F, 64, 1);
        check(helper, "death_laser", EntityRegistry.DEATH_LASER, .5F, .5F, 64, 1);
        check(helper, "iron", EntityRegistry.THROWN_IRON, .5F, .5F, 64, 1);
        check(helper, "protected_zombie_dummy", EntityRegistry.PROTECTED_ZOMBIE_DUMMY, .6F, 1.95F, 10, 3);
        check(helper, "summoned_keeper", EntityRegistry.SUMMONED_KEEPER, .85F, 2.3F, 64, 3);
        check(helper, "summoned_warden", EntityRegistry.SUMMONED_WARDEN, .9F, 2.9F, 16, 3);
        helper.succeed();
    }

    private static void check(GameTestHelper helper, String name, RegistryObject<? extends EntityType<?>> entry,
                              float width, float height, int range, int interval) {
        var type = entry.get();
        helper.assertTrue(ForgeRegistries.ENTITY_TYPES.getValue(Genesis.id(name)) == type, name + " registry ID");
        helper.assertTrue(type.getWidth() == width && type.getHeight() == height, name + " size");
        helper.assertTrue(type.clientTrackingRange() == range && type.updateInterval() == interval, name + " tracking");
        helper.assertTrue(type.fireImmune() == name.equals("summoned_warden"), name + " fire immunity");
        var entity = type.create(helper.getLevel());
        helper.assertTrue(entity != null && entity.getType() == type, name + " factory");
        if (interval == 3) {
            helper.assertTrue(type.getCategory() == MobCategory.MONSTER && entity instanceof LivingEntity living
                    && living.getMaxHealth() > 0 && living.getAttribute(Attributes.ATTACK_DAMAGE) != null
                    && living.getAttribute(Attributes.MOVEMENT_SPEED) != null, name + " missing mob attributes");
        } else {
            helper.assertTrue(type.getCategory() == MobCategory.MISC, name + " category");
        }
        entity.discard();
    }

    private EntityRegistrationGameTests() {
    }
}
