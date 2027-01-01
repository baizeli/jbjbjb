package miku.united_as_one.genesis.gametest.combat;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.combat.autoswing.SwingPipeline;
import miku.united_as_one.genesis.content.item.weapon.Laevatain;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

@net.minecraftforge.gametest.GameTestHolder(Genesis.MOD_ID)
@net.minecraftforge.gametest.PrefixGameTestTemplate(false)
public class LaevatainGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void genesisIntegration(GameTestHelper helper) {
        helper.assertTrue(net.minecraftforge.fml.ModList.get().isLoaded("genesis_api"), "GenesisLib missing");
        helper.assertTrue(!net.minecraftforge.fml.ModList.get().isLoaded("vzling"), "Unexpected VzlingLib");
        helper.assertTrue(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKeys().stream()
                .noneMatch(id -> id.getNamespace().equals("vzling")), "Unexpected Vzling entity");
        helper.assertTrue(!miku.united_as_one.genesis.content.item.ItemRegistry.CHAOS_SPELL_BOOK.get().getDefaultInstance().isEmpty(),
                "Chaos spell book missing");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void laevatainFinalComboSettings(GameTestHelper helper) {
        helper.assertTrue(Laevatain.finalPrimaryDamageMultiplier() == 1.5F,
                "Laevatain final primary slash must use 1.5x damage.");
        helper.assertTrue(Laevatain.finalSecondaryDamageMultiplier() == 1.2F,
                "Laevatain final secondary slash must use 1.2x damage.");
        helper.assertTrue(Laevatain.aoeRadius() == 1.75F,
                "Laevatain final combo AOE radius must be 1.75 blocks.");
        helper.assertTrue(Laevatain.swingPipeline().inputMode == SwingPipeline.InputMode.USE_HOLD,
                "Laevatain combo must be driven by holding use.");
        helper.assertTrue(Laevatain.swingPipeline().completionCooldownTicks == 60,
                "Laevatain combo must apply a 60 tick completion cooldown.");
        helper.assertTrue(Laevatain.swingPipeline().endMode == SwingPipeline.EndMode.STOP,
                "Laevatain combo must stop after one sequence until use is released.");
        helper.succeed();
    }
}
