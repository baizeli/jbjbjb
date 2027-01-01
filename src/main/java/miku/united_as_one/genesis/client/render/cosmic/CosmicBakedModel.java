package miku.united_as_one.genesis.client.render.cosmic;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import miku.bai_ze_li.genesis.api.render.cosmic.AvaritiaShaders;
import miku.bai_ze_li.genesis.api.render.cosmic.PerspectiveModelState;
import miku.bai_ze_li.genesis.api.render.cosmic.TransformUtils;
import miku.bai_ze_li.genesis.api.render.shader.GenesisItemShaderEffect;
import miku.bai_ze_li.genesis.api.render.shader.GenesisItemShaderRegistry;
import miku.bai_ze_li.genesis.api.render.outline.GenesisOutlineRenderer;
import miku.bai_ze_li.genesis.api.render.shader.GenesisShaderCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class CosmicBakedModel implements BakedModel {
    private static final List<DeferredCosmicItem> DEFERRED_HAND_ITEMS = new ArrayList<>();

    private final BakedModel wrapped;
    private final List<BakedQuad> maskQuads;
    private final ModelState parentState;

    CosmicBakedModel(BakedModel wrapped, List<BakedQuad> maskQuads) {
        this.wrapped = wrapped;
        this.maskQuads = List.copyOf(maskQuads);
        this.parentState = TransformUtils.stateFromItemTransforms(wrapped.getTransforms());
    }

    public void renderItem(ItemStack stack, ItemDisplayContext transform, PoseStack poseStack,
                           MultiBufferSource buffers, int packedLight, int packedOverlay) {
        // ItemRenderer already resolved the override. The baked model must not retain a player or level.
        ItemRenderer itemRenderer = Minecraft.getInstance().getItemRenderer();
        for (BakedModel pass : wrapped.getRenderPasses(stack, true)) {
            for (RenderType renderType : pass.getRenderTypes(stack, true)) {
                itemRenderer.renderModelLists(pass, stack, packedLight, packedOverlay, poseStack, buffers.getBuffer(renderType));
            }
        }
        if (maskQuads.isEmpty() || GenesisOutlineRenderer.isHandMaskCaptureActive()
                || AvaritiaShaders.cosmicShader == null || AvaritiaShaders.useType == null) return;
        GenesisItemShaderEffect effect = GenesisItemShaderRegistry.resolve(stack);
        if (effect == null) return;

        if (transform.firstPerson() && GenesisShaderCompat.hasDeferredWorldPass()) {
            DEFERRED_HAND_ITEMS.add(new DeferredCosmicItem(stack.copy(), new Matrix4f(poseStack.last().pose()),
                    new Matrix4f(RenderSystem.getProjectionMatrix()), maskQuads, packedLight, packedOverlay,
                    new GenesisItemShaderEffect(effect.useType(), effect.scale(), effect.color())));
            return;
        }
        if (buffers instanceof MultiBufferSource.BufferSource source) source.endBatch();
        boolean flat = AvaritiaShaders.inventoryRender || transform == ItemDisplayContext.GUI;
        renderMask(stack, poseStack, buffers, packedLight, packedOverlay, maskQuads, effect,
                AvaritiaShaders.COSMIC_RENDER_TYPE, flat);
    }

    private static void renderMask(ItemStack stack, PoseStack poseStack, MultiBufferSource buffers,
                                   int packedLight, int packedOverlay, List<BakedQuad> quads,
                                   GenesisItemShaderEffect effect, RenderType type, boolean flat) {
        Minecraft minecraft = Minecraft.getInstance();
        RenderTarget target = minecraft.getMainRenderTarget();
        float yaw = 0, pitch = 0;
        if (!flat && minecraft.player != null) {
            yaw = (float) (minecraft.player.getYRot() * 2.0F * Math.PI / 360.0F);
            pitch = -(float) (minecraft.player.getXRot() * 2.0F * Math.PI / 360.0F);
        }
        // The shader's onApply callback supplies its animation time for all passes.
        AvaritiaShaders.cosmicYaw.set(yaw);
        AvaritiaShaders.cosmicPitch.set(pitch);
        AvaritiaShaders.cosmicExternalScale.set(flat ? 100.0F : effect.scale());
        AvaritiaShaders.cosmicOpacity.set(1.0F);
        AvaritiaShaders.useType.set(effect.useType());
        AvaritiaShaders.cosmicColor.set(effect.color());
        AvaritiaShaders.cosmicScreenSize.set((float) target.width, (float) target.height);
        AvaritiaShaders.cosmicIs2D.set(flat ? 1 : 0);
        CosmicAtlas.applyItemUvs();
        VertexConsumer consumer = buffers.getBuffer(type);
        minecraft.getItemRenderer().renderQuadList(poseStack, consumer, quads, stack, packedLight, packedOverlay);
    }

    public static void clearDeferredHandItems() {
        DEFERRED_HAND_ITEMS.clear();
    }

    public static void flushDeferredHandItems(MultiBufferSource.BufferSource buffers) {
        if (DEFERRED_HAND_ITEMS.isEmpty()) return;
        if (AvaritiaShaders.cosmicShader == null || AvaritiaShaders.useType == null) {
            clearDeferredHandItems();
            return;
        }
        // TrailRender owns RenderSystem's single projection backup slot while this method runs.
        Matrix4f saved = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        try {
            modelView.setIdentity();
            RenderSystem.applyModelViewMatrix();
            PoseStack itemPose = new PoseStack();
            for (DeferredCosmicItem item : DEFERRED_HAND_ITEMS) {
                RenderSystem.setProjectionMatrix(item.projection, VertexSorting.DISTANCE_TO_ORIGIN);
                itemPose.last().pose().set(item.pose);
                renderMask(item.stack, itemPose, buffers, item.packedLight, item.packedOverlay,
                        item.quads, item.effect, AvaritiaShaders.COSMIC_HAND_RENDER_TYPE, false);
                buffers.endBatch(AvaritiaShaders.COSMIC_HAND_RENDER_TYPE);
            }
        } finally {
            clearDeferredHandItems();
            modelView.popPose();
            RenderSystem.setProjectionMatrix(saved, sorting);
            RenderSystem.applyModelViewMatrix();
        }
    }

    private record DeferredCosmicItem(ItemStack stack, Matrix4f pose, Matrix4f projection,
                                      List<BakedQuad> quads, int packedLight, int packedOverlay,
                                      GenesisItemShaderEffect effect) {}

    @Override
    public boolean isCustomRenderer() {
        return true;
    }

    @Override
    public @NotNull BakedModel applyTransform(@NotNull ItemDisplayContext context, @NotNull PoseStack poseStack, boolean leftFlip) {
        if (parentState instanceof PerspectiveModelState modelState) {
            var transform = modelState.getTransform(context);
            Vector3f translation = transform.getTranslation();
            Vector3f scale = transform.getScale();
            poseStack.translate(translation.x(), translation.y(), translation.z());
            poseStack.mulPose(transform.getLeftRotation());
            poseStack.scale(scale.x(), scale.y(), scale.z());
            poseStack.mulPose(transform.getRightRotation());
            if (leftFlip) {
                poseStack.mulPose(Axis.YN.rotationDegrees(180.0F));
            }
            return this;
        }
        return BakedModel.super.applyTransform(context, poseStack, leftFlip);
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(BlockState state, Direction side, @NotNull RandomSource random) {
        return Collections.emptyList();
    }

    @Override
    public boolean useAmbientOcclusion() {
        return wrapped.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return wrapped.isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        return wrapped.usesBlockLight();
    }

    @Override
    public @NotNull TextureAtlasSprite getParticleIcon() {
        return wrapped.getParticleIcon();
    }

    @Override
    public @NotNull TextureAtlasSprite getParticleIcon(@NotNull ModelData data) {
        return wrapped.getParticleIcon(data);
    }

    @Override
    public @NotNull ItemOverrides getOverrides() {
        return wrapped.getOverrides();
    }
}
