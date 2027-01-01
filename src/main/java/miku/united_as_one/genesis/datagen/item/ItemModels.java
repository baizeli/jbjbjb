package miku.united_as_one.genesis.datagen.item;

import com.tterrag.registrate.providers.DataGenContext;
import com.tterrag.registrate.providers.RegistrateItemModelProvider;
import miku.united_as_one.genesis.Genesis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.model.generators.ItemModelBuilder;
import net.minecraftforge.client.model.generators.ModelFile;

public final class ItemModels {
    private ItemModels() {
    }

    public static void createArmorModel(DataGenContext<Item, ? extends Item> ctx, RegistrateItemModelProvider pvd) {
        pvd.withExistingParent(ctx.getName(), "item/generated")
                .texture("layer0", Genesis.MOD_ID + ":item/armor/" + ctx.getName());
    }

    public static <T extends Item> void createBowModel(DataGenContext<Item, T> ctx, RegistrateItemModelProvider pvd) {
        ItemModelBuilder builder = pvd.withExistingParent(ctx.getName(), "item/handheld")
                .texture("layer0", Genesis.MOD_ID + ":item/bow/" + ctx.getName() + "/bow");

        for (int i = 0; i < 3; i++) {
            String name = "item/bow/" + ctx.getName() + "/bow_pulling_" + i;
            pvd.getBuilder(name)
                    .parent(new ModelFile.UncheckedModelFile("minecraft:item/bow_pulling_" + i))
                    .texture("layer0", Genesis.MOD_ID + ":item/bow/" + ctx.getName() + "/bow_pulling_" + i);

            ItemModelBuilder.OverrideBuilder override = builder.override()
                    .predicate(ResourceLocation.withDefaultNamespace("pulling"), 1);
            if (i == 1) {
                override.predicate(ResourceLocation.withDefaultNamespace("pull"), 0.7F);
            } else if (i == 2) {
                override.predicate(ResourceLocation.withDefaultNamespace("pull"), 0.9F);
            }
            override.model(new ModelFile.UncheckedModelFile(Genesis.MOD_ID + ":" + name));
        }
    }
}
