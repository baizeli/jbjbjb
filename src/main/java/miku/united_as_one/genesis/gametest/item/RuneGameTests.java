package miku.united_as_one.genesis.gametest.item;

import com.mojang.authlib.GameProfile;
import io.redspace.ironsspellbooks.spells.nature.AcidOrbSpell;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.compat.curios.GenesisCurios;
import miku.united_as_one.genesis.compat.ironsspellbooks.rune.FireRuneStrike;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import miku.united_as_one.genesis.content.item.curios.rune.RuneType;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.UUID;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RuneGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void equippedRuneAndEmptySlot(GameTestHelper helper) {
        var caster = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "RuneTest"));
        var slots = CuriosApi.getCuriosInventory(caster).resolve().orElseThrow()
                .getStacksHandler("magic_guide").orElseThrow().getStacks();
        var acid = new AcidOrbSpell();
        float base = acid.getRadius(1, caster);
        helper.assertTrue(base > 0 && slots.getSlots() == 2, "base radius and rune slots");
        slots.setStackInSlot(0, ItemRegistry.NATURE_RUNE_PLUS.asStack());
        GenesisCurios.invalidate(caster);
        helper.assertTrue(GenesisCurios.equipped(caster) == GenesisCurios.equipped(caster), "snapshot reused");
        helper.assertTrue(!RuneType.FIRE.equippedBy(caster) && acid.getRadius(1, caster) == base * 1.5F,
                "nature rune affects acid radius only while equipped");
        slots.setStackInSlot(0, ItemStack.EMPTY);
        GenesisCurios.invalidate(caster);
        helper.assertTrue(acid.getRadius(1, caster) == base, "removing rune clears bonus");
        GenesisCurios.invalidate(caster);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void flamingStrikeCone(GameTestHelper helper) {
        var caster = helper.spawn(EntityType.COW, 0, 1, 0);
        var far = helper.spawn(EntityType.COW, 0, 1, 0);
        var near = helper.spawn(EntityType.COW, 0, 1, 0);
        var side = helper.spawn(EntityType.COW, 0, 1, 0);
        caster.setPos(caster.getX(), helper.getLevel().getMaxBuildHeight() - 10, caster.getZ());
        far.setPos(caster.position().add(0, 0, 12));
        near.setPos(caster.position().add(0, 0, 4));
        side.setPos(caster.position().add(2, 0, 1));
        Vec3 forward = new Vec3(0, 0, 1);
        Vec3 ray = forward.scale(12);
        helper.assertTrue(FireRuneStrike.closest(helper.getLevel(), caster, ray, forward) == near, "nearest in cone");
        near.discard();
        helper.assertTrue(FireRuneStrike.closest(helper.getLevel(), caster, ray, forward) == null, "side and 12 excluded");
        far.setPos(caster.position().add(0, 0, 11.99));
        helper.assertTrue(FireRuneStrike.closest(helper.getLevel(), caster, ray, forward) == far, "inside range");
        caster.discard();
        far.discard();
        side.discard();
        helper.succeed();
    }

    private RuneGameTests() {
    }
}
