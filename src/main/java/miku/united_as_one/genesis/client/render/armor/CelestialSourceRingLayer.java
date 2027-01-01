package miku.united_as_one.genesis.client.render.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import miku.united_as_one.genesis.content.item.armor.GenesisArmorItem;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

final class CelestialSourceRingLayer extends GeoRenderLayer<GenesisArmorItem> {
    private final GeoModel<GenesisArmorItem> ringModel = new GenesisArmorModel(
            "celestial_source_spell_ring", "celestial_source_spell_ring", "celestial_source_spell_armor");

    public CelestialSourceRingLayer(GeoArmorRenderer<GenesisArmorItem> renderer) {
        super(renderer);
    }

    @Override
    public void render(
            PoseStack poseStack,
            GenesisArmorItem armor,
            BakedGeoModel bakedModel,
            RenderType renderType,
            MultiBufferSource bufferSource,
            VertexConsumer buffer,
            float partialTick,
            int packedLight,
            int packedOverlay
    ) {
        GeoArmorRenderer<GenesisArmorItem> armorRenderer = (GeoArmorRenderer<GenesisArmorItem>) this.renderer;
        if (!(armorRenderer.getCurrentEntity() instanceof LivingEntity livingEntity)
                || armorRenderer.getCurrentSlot() != EquipmentSlot.CHEST
                || !hasFullCelestialSourceSet(livingEntity)) {
            return;
        }

        BakedGeoModel ringBakedModel = ringModel.getBakedModel(ringModel.getModelResource(armor));
        AnimationState<GenesisArmorItem> animationState = new AnimationState<>(armor, 0, 0, partialTick, false);
        long instanceId = this.renderer.getInstanceId(armor);
        ringModel.addAdditionalStateData(armor, instanceId, animationState::setData);
        ringModel.handleAnimations(armor, instanceId, animationState);

        RenderType ringRenderType = RenderType.entityTranslucentEmissive(ringModel.getTextureResource(armor));
        VertexConsumer ringBuffer = bufferSource.getBuffer(ringRenderType);

        this.renderer.actuallyRender(
                poseStack,
                armor,
                ringBakedModel,
                ringRenderType,
                bufferSource,
                ringBuffer,
                true,
                partialTick,
                LightTexture.FULL_BRIGHT,
                packedOverlay,
                1.0F,
                1.0F,
                1.0F,
                1.0F
        );
    }

    private static boolean hasFullCelestialSourceSet(LivingEntity entity) {
        return entity.getItemBySlot(EquipmentSlot.HEAD).is(ItemRegistry.CELESTIAL_SOURCE_SPELL_HELMET.get())
                && entity.getItemBySlot(EquipmentSlot.CHEST).is(ItemRegistry.CELESTIAL_SOURCE_SPELL_CHESTPLATE.get())
                && entity.getItemBySlot(EquipmentSlot.LEGS).is(ItemRegistry.CELESTIAL_SOURCE_SPELL_LEGGINGS.get())
                && entity.getItemBySlot(EquipmentSlot.FEET).is(ItemRegistry.CELESTIAL_SOURCE_SPELL_BOOTS.get());
    }
}
