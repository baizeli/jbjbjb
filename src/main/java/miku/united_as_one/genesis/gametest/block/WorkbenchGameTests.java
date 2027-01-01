package miku.united_as_one.genesis.gametest.block;

import io.netty.buffer.Unpooled;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import miku.united_as_one.genesis.content.block.workbench.ArcaneWorkbenchBlockEntity;
import miku.united_as_one.genesis.content.block.workbench.ArcaneWorkbenchMenu;
import miku.united_as_one.genesis.content.block.workbench.ArcaneWorkbenchRecipe;
import miku.united_as_one.genesis.content.block.workbench.ArcaneWorkbenchSerializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(Genesis.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WorkbenchGameTests {
    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void twoWorkstationViewers(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, BlockRegistry.ARCANE_WORKBENCH.get());
        var table = (ArcaneWorkbenchBlockEntity) helper.getBlockEntity(pos);
        var player = helper.makeMockSurvivalPlayer();
        player.setPos(helper.absolutePos(pos).getCenter());
        var menu = new ArcaneWorkbenchMenu(1, player.getInventory(), table);
        var observer = new ArcaneWorkbenchMenu(2, helper.makeMockSurvivalPlayer().getInventory(), table);
        var recipe = (ArcaneWorkbenchRecipe) helper.getLevel().getRecipeManager()
                .byKey(Genesis.id("arcane_workbench/test_recipe")).orElseThrow();
        for (int i = 0; i < 25; i++) {
            var ingredient = recipe.getIngredients().get(i);
            if (!ingredient.isEmpty()) table.setItem(i, ingredient.getItems()[0].copyWithCount(2));
        }
        helper.assertTrue(menu.stillValid(player) && menu.slots.size() == 63, "shared 5x5 layout");
        helper.assertTrue(recipe.requiredEssence() == 26 && table.getRequiredEssence() == 26, "13 occupied slots");
        table.setItem(25, new ItemStack(ItemRegistry.ARCANE_ESSENCE.get(), 25));
        helper.assertTrue(!menu.getSlot(0).hasItem(), "one essence short");
        table.getItem(25).grow(27);
        table.setChanged();
        var saved = table.saveWithoutMetadata();
        helper.assertTrue(observer.getSlot(0).getItem().is(Items.NETHERITE_INGOT), "in-place merge updates result");
        menu.clicked(0, 0, ClickType.QUICK_MOVE, player);
        helper.assertTrue(player.getInventory().countItem(Items.NETHERITE_INGOT) == 2, "two shift crafts");
        helper.assertTrue(table.isEmpty() && !observer.getSlot(0).hasItem(), "no stale preview in second menu");
        table.setItem(0, new ItemStack(Items.STICK));
        table.load(saved);
        helper.assertTrue(table.getItem(0).isEmpty() && table.getItem(25).getCount() == 52
                && menu.getSlot(0).hasItem(), "restore inputs and recompute preview");
        helper.assertTrue(!table.getUpdateTag().contains("Items") && table.getUpdatePacket() == null,
                "no duplicate inventory broadcast");
        table.clearContent();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = Genesis.MOD_ID)
    public static void mirroredAndTranslatedPattern(GameTestHelper helper) {
        var pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, BlockRegistry.ARCANE_WORKBENCH.get());
        var table = (ArcaneWorkbenchBlockEntity) helper.getBlockEntity(pos);
        var ingredients = NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.WATER_BUCKET), Ingredient.EMPTY,
                Ingredient.of(Items.IRON_INGOT), Ingredient.of(Items.REDSTONE));
        var recipe = new ArcaneWorkbenchRecipe(Genesis.id("mirror_test"), "", CraftingBookCategory.MISC,
                2, 2, ingredients, new ItemStack(Items.STICK, 4), true);
        var serializer = new ArcaneWorkbenchSerializer();
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            serializer.toNetwork(buffer, recipe);
            recipe = serializer.fromNetwork(recipe.getId(), buffer);
            helper.assertTrue(!buffer.isReadable() && recipe.requiredEssence() == 6, "recipe wire format");
        } finally {
            buffer.release();
        }
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 4; col++) {
                for (int mirror = 0; mirror < 2; mirror++) {
                    table.clearContent();
                    int first = row * 5 + col;
                    table.setItem(first + mirror, new ItemStack(Items.WATER_BUCKET));
                    table.setItem(first + 5 + mirror, new ItemStack(Items.IRON_INGOT));
                    table.setItem(first + 6 - mirror, new ItemStack(Items.REDSTONE));
                    helper.assertTrue(recipe.matches(table, helper.getLevel()), "translated 2x2 recipe");
                    helper.assertTrue(recipe.getRemainingItems(table).get(first + mirror).is(Items.BUCKET), "empty bucket");
                    table.setItem(first + 1 - mirror, new ItemStack(Items.STICK));
                    helper.assertTrue(!recipe.matches(table, helper.getLevel()), "unexpected stack inside hole");
                }
            }
        }
        table.clearContent();
        helper.succeed();
    }

    private WorkbenchGameTests() {
    }
}
