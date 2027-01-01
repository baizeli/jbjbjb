package miku.united_as_one.genesis.client.render.cosmic;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import miku.bai_ze_li.genesis.api.render.cosmic.PerspectiveModelState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElement;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.block.model.ItemModelGenerator;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;

public final class CosmicModelLoader implements IGeometryLoader<CosmicModelLoader.CosmicGeometry> {
    public static final CosmicModelLoader INSTANCE = new CosmicModelLoader();

    private CosmicModelLoader() {
    }

    @Override
    public CosmicGeometry read(JsonObject modelContents, JsonDeserializationContext deserializationContext) throws JsonParseException {
        JsonObject cosmic = modelContents.getAsJsonObject("cosmic");
        if (cosmic == null) {
            throw new JsonParseException("Missing 'cosmic' object.");
        }

        List<String> masks = new ArrayList<>();
        if (cosmic.has("mask") && cosmic.get("mask").isJsonArray()) {
            JsonArray maskArray = cosmic.getAsJsonArray("mask");
            for (int i = 0; i < maskArray.size(); i++) {
                masks.add(maskArray.get(i).getAsString());
            }
        } else {
            masks.add(GsonHelper.getAsString(cosmic, "mask"));
        }

        JsonObject baseModelJson = modelContents.deepCopy();
        baseModelJson.remove("cosmic");
        baseModelJson.remove("loader");
        BlockModel baseModel = deserializationContext.deserialize(baseModelJson, BlockModel.class);
        return new CosmicGeometry(baseModel, masks);
    }

    public record CosmicGeometry(BlockModel baseModel, List<String> masks) implements IUnbakedGeometry<CosmicGeometry> {
        @Override
        public BakedModel bake(IGeometryBakingContext context, ModelBaker baker,
                               Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState,
                               ItemOverrides overrides, ResourceLocation modelLocation) {
            BakedModel baked = baseModel.bake(baker, baseModel, spriteGetter, modelState, modelLocation, true);
            // Mask quads belong to this model bake and are discarded with its atlas on reload.
            ItemModelGenerator generator = new ItemModelGenerator();
            FaceBakery bakery = new FaceBakery();
            List<BakedQuad> quads = new ArrayList<>();
            for (int i = 0; i < masks.size(); i++) {
                Material material = new Material(InventoryMenu.BLOCK_ATLAS, ResourceLocation.parse(masks.get(i)));
                TextureAtlasSprite sprite = spriteGetter.apply(material);
                for (BlockElement element : generator.processFrames(i, "layer" + i, sprite.contents())) {
                    element.faces.forEach((face, data) -> quads.add(bakery.bakeQuad(
                            element.from, element.to, data, sprite, face, PerspectiveModelState.IDENTITY,
                            element.rotation, element.shade, modelLocation)));
                }
            }
            return new CosmicBakedModel(baked, quads);
        }

        @Override
        public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
            baseModel.resolveParents(modelGetter);
        }
    }
}
