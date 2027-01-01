package miku.united_as_one.genesis.client.render.armor;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.armor.GenesisArmorItem;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

final class GenesisArmorModel extends GeoModel<GenesisArmorItem> {
    private final ResourceLocation model;
    private final ResourceLocation texture;
    private final ResourceLocation animation;

    GenesisArmorModel(String modelName, String textureName, String animationName) {
        model = Genesis.id("geo/armor/" + modelName + ".geo.json");
        texture = Genesis.id("textures/models/armor/" + textureName + ".png");
        animation = Genesis.id("animations/armor/" + animationName + ".animation.json");
    }

    @Override
    public ResourceLocation getModelResource(GenesisArmorItem armor) {
        return model;
    }

    @Override
    public ResourceLocation getTextureResource(GenesisArmorItem armor) {
        return texture;
    }

    @Override
    public ResourceLocation getAnimationResource(GenesisArmorItem armor) {
        return animation;
    }
}
