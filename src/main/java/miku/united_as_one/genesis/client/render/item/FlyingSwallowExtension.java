package miku.united_as_one.genesis.client.render.item;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.weapon.FlyingSwallowThroughWillow;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoItemRenderer;

public final class FlyingSwallowExtension implements IClientItemExtensions {
    private GeoItemRenderer<FlyingSwallowThroughWillow> renderer;

    @Override
    public BlockEntityWithoutLevelRenderer getCustomRenderer() {
        if (renderer == null) renderer = new GeoItemRenderer<>(new Model());
        return renderer;
    }

    private static final class Model extends GeoModel<FlyingSwallowThroughWillow> {
        private static final ResourceLocation MODEL = Genesis.id("geo/item/flying_swallow_through_willow.geo.json");
        private static final ResourceLocation TEXTURE = Genesis.id("textures/item/flying_swallow_through_willow_models.png");
        private static final ResourceLocation ANIMATION = Genesis.id("animations/item/flying_swallow_through_willow.animation.json");

        @Override
        public ResourceLocation getModelResource(FlyingSwallowThroughWillow item) {
            return MODEL;
        }

        @Override
        public ResourceLocation getTextureResource(FlyingSwallowThroughWillow item) {
            return TEXTURE;
        }

        @Override
        public ResourceLocation getAnimationResource(FlyingSwallowThroughWillow item) {
            return ANIMATION;
        }
    }
}
