package miku.united_as_one.genesis.gametest.item;

import com.mojang.authlib.GameProfile;
import io.redspace.ironsspellbooks.entity.spells.lightning_lance.LightningLanceProjectile;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.weapon.bow.ThunderLongBow;
import miku.united_as_one.genesis.registries.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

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
        shot.discard();
        helper.succeed();
    }

    private SpellBowGameTests() {
    }
}
