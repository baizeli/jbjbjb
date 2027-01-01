package miku.united_as_one.genesis.client.render.wing;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.effect.EffectRegistry;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WingLayer extends RenderLayer<Player, PlayerModel<Player>> {
    private static final ResourceLocation WING_TEXTURE =
            Genesis.id("textures/models/armor/spell_wing.png");

    private static final ModelLayerLocation WINGS = new ModelLayerLocation(Genesis.id("spell_wing"), "main");
    private final WeakHashMap<Player, WingAnimation> animations = new WeakHashMap<>();
    private final WingModel model;

    private WingLayer(LivingEntityRenderer<Player, PlayerModel<Player>> renderer, ModelPart root) {
        super(renderer);
        model = new WingModel(root);
    }

    @SubscribeEvent
    public static void registerModels(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(WINGS, WingModel::createLayer);
    }

    @SubscribeEvent
    public static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (String skin : event.getSkins()) {
            LivingEntityRenderer<Player, PlayerModel<Player>> renderer = event.getSkin(skin);
            if (renderer != null) {
                renderer.addLayer(new WingLayer(renderer, event.getContext().bakeLayer(WINGS)));
            }
        }
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       Player player, float limbSwing, float limbSwingAmount, float partialTicks,
                       float ageInTicks, float netHeadYaw, float headPitch) {
        if (!player.hasEffect(EffectRegistry.I_FLY.get())) {
            if (!animations.isEmpty()) animations.remove(player);
            return;
        }
        WingAnimation motion = animations.computeIfAbsent(player, ignored -> new WingAnimation());
        WingAnimation.Mode mode = player.getAbilities().flying ? WingAnimation.Mode.FLY
                : player.isSprinting() ? WingAnimation.Mode.RUN : WingAnimation.Mode.IDLE;
        motion.update(mode, ageInTicks);
        poseStack.pushPose();
        try {
            if (player.isCrouching()) poseStack.translate(0, 0.25, 0);
            poseStack.translate(0, -0.1, 0.1);
            poseStack.scale(0.7F, 0.7F, 0.7F);
            VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityTranslucentEmissive(WING_TEXTURE));
            model.pose(motion).render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        } finally {
            poseStack.popPose();
        }
    }
}
