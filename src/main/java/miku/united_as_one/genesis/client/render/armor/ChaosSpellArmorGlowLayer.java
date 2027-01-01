package miku.united_as_one.genesis.client.render.armor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.armor.GenesisArmorItem;
import miku.united_as_one.genesis.content.item.armor.GenesisArmorMaterials;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

final class ChaosSpellArmorGlowLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation GLOW_TEXTURE = Genesis.id("textures/models/armor/chaos_spell_grow.png");

    private final ChaosSpellArmorModel model;

    ChaosSpellArmorGlowLayer(RenderLayerParent<T, M> renderer, ModelPart root) {
        super(renderer);
        model = new ChaosSpellArmorModel(root);
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (entity.isInvisible() || !(getParentModel() instanceof HumanoidModel<?> humanoidModel)) {
            return;
        }

        int mask = piece(entity, EquipmentSlot.HEAD) | piece(entity, EquipmentSlot.CHEST)
                | piece(entity, EquipmentSlot.LEGS) | piece(entity, EquipmentSlot.FEET);
        if (mask == 0) return;
        model.copyFrom(humanoidModel, mask);
        VertexConsumer vertexConsumer = buffer.getBuffer(RenderType.entityTranslucentEmissive(GLOW_TEXTURE));
        model.renderToBuffer(
                poseStack,
                vertexConsumer,
                LightTexture.FULL_BRIGHT,
                LivingEntityRenderer.getOverlayCoords(entity, 0.0F),
                1.0F,
                1.0F,
                1.0F,
                1.0F
        );
    }

    private static int piece(LivingEntity entity, EquipmentSlot slot) {
        return entity.getItemBySlot(slot).getItem() instanceof GenesisArmorItem armor
                && armor.genesisMaterial() == GenesisArmorMaterials.CHAOS_SPELL
                && armor.getEquipmentSlot() == slot ? ChaosSpellArmorModel.mask(slot) : 0;
    }
}
