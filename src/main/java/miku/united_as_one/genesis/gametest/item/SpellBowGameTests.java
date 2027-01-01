package miku.united_as_one.genesis.gametest.item;

import com.mojang.authlib.GameProfile;
import io.redspace.ironsspellbooks.entity.spells.lightning_lance.LightningLanceProjectile;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.compat.curios.GenesisCurios;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import miku.united_as_one.genesis.content.item.weapon.bow.BowProjectileEvents;
import miku.united_as_one.genesis.content.item.weapon.bow.ThunderLongBow;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.UUID;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpellBowGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void chargeAndPower(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "SpellBowTest"));
        var pos = helper.absolutePos(BlockPos.ZERO);
        player.setPos(pos.getX(), level.getMaxBuildHeight() - 48, pos.getZ());
        player.getAbilities().instabuild = true;
        var area = player.getBoundingBox().inflate(3);
        var bow = ItemRegistry.THUNDER_LONGBOW.asStack();
        bow.enchant(Enchantments.POWER_ARROWS, 5);
        bow.releaseUsing(level, player, bow.getUseDuration() - 11);
        helper.assertTrue(level.getEntitiesOfClass(LightningLanceProjectile.class, area).isEmpty(), "minimum charge");
        bow.releaseUsing(level, player, bow.getUseDuration() - 20);
        var shots = level.getEntitiesOfClass(LightningLanceProjectile.class, area);
        helper.assertTrue(shots.size() == 1 && bow.getDamageValue() == 0, "one creative shot without wear");
        var shot = shots.get(0);
        helper.assertTrue(shot.getDamage() == 24.0F && shot.getPersistentData().getBoolean(ThunderLongBow.PROJECTILE_MARKER),
                "power V damage and bow marker");
        var guide = CuriosApi.getCuriosInventory(player).resolve().orElseThrow();
        guide.setEquippedCurio("magic_guide", 0, ItemRegistry.LIGHTNING_RUNE_PLUS.asStack());
        GenesisCurios.invalidate(player);
        var center = helper.spawn(EntityType.COW, 0, 1, 0);
        var inner = helper.spawn(EntityType.COW, 0, 1, 0);
        var edge = helper.spawn(EntityType.COW, 0, 1, 0);
        center.setPos(player.position().add(0, 0, 6));
        inner.setPos(center.position().add(3, 0, 0));
        edge.setPos(center.position().add(4, 0, 0));
        shot.setDamage(4.0F);
        BowProjectileEvents.onLightningLanceImpact(new ProjectileImpactEvent(shot, new EntityHitResult(center)));
        helper.assertTrue(inner.getHealth() == inner.getMaxHealth() - 7 && inner.invulnerableTime > 0,
                "base and 75% rune waves both land, then restore normal protection, health " + inner.getHealth());
        helper.assertTrue(edge.getHealth() == edge.getMaxHealth(), "four block boundary excluded");
        center.discard();
        inner.discard();
        edge.discard();
        GenesisCurios.invalidate(player);
        shot.discard();
        helper.succeed();
    }

    private SpellBowGameTests() {
    }
}
