package miku.bai_ze_li.genesis.api.render.outline;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import miku.bai_ze_li.genesis.api.render.shader.GenesisShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Camera;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;

public class GenesisOutlineRenderer {
    private static final int EFFECT_COUNT = GenesisEffect.getEffectCount();
    private static final float FIXED_OUTLINE_WIDTH = 0.5F;
    private static final TextureTarget[] maskBuffers = new TextureTarget[EFFECT_COUNT];
    private static final boolean[] hasCapturedWorld = new boolean[EFFECT_COUNT];
    private static final boolean[] needsWorldColorComposite = new boolean[EFFECT_COUNT];
    private static final boolean[] hasCapturedGui = new boolean[EFFECT_COUNT];
    private static List<ItemEntity> frameItems;
    private static boolean isCapturingWorld = false;
    private static boolean isCapturingGui = false;
    private static boolean isCapturingHandMask = false;
    private static InteractionHand activeHandMaskFilter = null;
    private static int previousWorldFramebuffer = -1;
    private static int previousGuiFramebuffer = -1;
    private static DeferredHandOutline deferredHandOutline = null;
    private static DeferredWorldContext deferredWorldContext = null;
    private static Object oculusHandRendererInstance = null;
    private static Field oculusHandActiveField = null;
    private static Field oculusHandRenderingSolidField = null;
    private static final Matrix4f IDENTITY_MATRIX = new Matrix4f();

    /** Borrows the caller’s collected drops for this world pass. */
    public static void setFrameItems(List<ItemEntity> items) {
        frameItems = items;
    }

    public static void releaseBuffers() {
        for (int i = 0; i < maskBuffers.length; i++) {
            if (maskBuffers[i] != null) {
                maskBuffers[i].destroyBuffers();
                maskBuffers[i] = null;
            }
        }
        isCapturingWorld = isCapturingGui = isCapturingHandMask = false;
        activeHandMaskFilter = null;
        previousWorldFramebuffer = previousGuiFramebuffer = -1;
        resetGuiPass();
        finishWorldFrame();
    }

    private static void finishWorldFrame() {
        frameItems = null;
        deferredWorldContext = null;
        clearDeferredHandOutline();
        beginWorldPass();
    }

    private static void bindMask(int index, boolean[] captured) {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        TextureTarget mask = maskBuffers[index];
        if (mask == null) {
            mask = new TextureTarget(main.width, main.height, true, Minecraft.ON_OSX);
            maskBuffers[index] = mask;
            mask.setFilterMode(GL11.GL_LINEAR);
        } else if (mask.width != main.width || mask.height != main.height) {
            mask.resize(main.width, main.height, Minecraft.ON_OSX);
            mask.setFilterMode(GL11.GL_LINEAR);
            captured[index] = false;
        }
        mask.bindWrite(false);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        if (!captured[index]) {
            RenderSystem.clearColor(0, 0, 0, 0);
            RenderSystem.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
            captured[index] = true;
        }
    }

    public static void beginWorldPass() {
        Arrays.fill(hasCapturedWorld, false);
        Arrays.fill(needsWorldColorComposite, false);
    }

    public static void startWorldCapture(ItemStack stack, GenesisEffect effect) {
        if (!beginWorldMaskCapture(effect)) return;
        needsWorldColorComposite[effect.ordinal()] = true;
    }

    public static boolean beginWorldMaskCapture(GenesisEffect effect) {
        if (effect == null || isCapturingWorld || isCapturingGui) return false;
        // Creation and resize can change GL_FRAMEBUFFER_BINDING.
        previousWorldFramebuffer = GL30.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        bindMask(effect.ordinal(), hasCapturedWorld);
        isCapturingWorld = true;
        return true;
    }

    public static boolean beginHandMaskCapture(GenesisEffect effect, InteractionHand hand) {
        if (Minecraft.getInstance().screen != null) {
            return false;
        }
        if (!beginWorldMaskCapture(effect)) {
            return false;
        }
        isCapturingHandMask = true;
        activeHandMaskFilter = hand;
        return true;
    }

    public static void stopHandMaskCapture() {
        isCapturingHandMask = false;
        activeHandMaskFilter = null;
        stopWorldMaskCapture();
    }

    public static boolean isHandMaskCaptureActive() {
        return isCapturingHandMask;
    }

    public static boolean shouldSkipHandMask(InteractionHand hand) {
        return isCapturingHandMask && activeHandMaskFilter != null && activeHandMaskFilter != hand;
    }

    public static void queueDeferredHandOutline(Matrix4f pose, Matrix3f normal, Matrix4f projection,
                                                float partialTick, int packedLight) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) {
            deferredHandOutline = null;
            return;
        }

        GenesisEffect main = GenesisItemOutlineRegistry.resolve(player.getMainHandItem());
        GenesisEffect off = GenesisItemOutlineRegistry.resolve(player.getOffhandItem());
        if (main == null && off == null) {
            deferredHandOutline = null;
            return;
        }

        deferredHandOutline = new DeferredHandOutline(
                new Matrix4f(pose),
                new Matrix3f(normal),
                new Matrix4f(projection),
                partialTick, packedLight, main, off
        );
    }

    public static void clearDeferredHandOutline() {
        deferredHandOutline = null;
    }

    public static void captureLevelRenderContext(PoseStack poseStack, float partialTick,
                                                 Camera camera, Matrix4f projectionMatrix) {
        if (Minecraft.getInstance().screen != null) {
            deferredWorldContext = null;
            return;
        }
        deferredWorldContext = new DeferredWorldContext(
                new Matrix4f(poseStack.last().pose()),
                new Matrix4f(projectionMatrix),
                partialTick,
                camera.getPosition()
        );
    }

    public static void renderDeferredOutlines(float partialTicks, ItemInHandRenderer itemInHandRenderer,
                                              LightTexture lightTexture) {
        Minecraft mc = Minecraft.getInstance();
        try {
            if (mc.level == null || mc.player == null || mc.screen != null) return;
            MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
            if (anyCaptured(hasCapturedWorld)) {
                buffers.endBatch();
                flushWorldPass(OutlineCompositePass.HAND);
            }
            if (deferredHandOutline == null && frameItems != null && frameItems.isEmpty()) return;

            RenderSystem.backupProjectionMatrix();
            PoseStack modelView = RenderSystem.getModelViewStack();
            modelView.pushPose();
            lightTexture.turnOnLightLayer();
            try {
                if (deferredWorldContext != null) {
                    renderDeferredDroppedItems(mc, buffers, modelView, deferredWorldContext);
                    flushWorldPass(OutlineCompositePass.FIXED_WORLD);
                }
                if (deferredHandOutline != null) {
                    renderDeferredHandOutline(mc, itemInHandRenderer, buffers, modelView);
                    flushWorldPass(OutlineCompositePass.HAND);
                }
            } finally {
                lightTexture.turnOffLightLayer();
                modelView.popPose();
                RenderSystem.restoreProjectionMatrix();
                RenderSystem.applyModelViewMatrix();
            }
        } finally {
            finishWorldFrame();
        }
    }

    private static void renderDeferredDroppedItems(Minecraft mc, MultiBufferSource.BufferSource buffers,
                                                   PoseStack modelView, DeferredWorldContext context) {
        float partialTick = context.partialTick;
        Vec3 cameraPos = context.cameraPos;
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        // Standalone Lib users need no additional hooks. The main mod supplies its existing frame scan.
        Iterable<? extends Entity> candidates = frameItems != null ? frameItems : mc.level.entitiesForRendering();
        PoseStack pose = null;
        for (Entity entity : candidates) {
            if (!(entity instanceof ItemEntity item) || item.isRemoved()) continue;
            GenesisEffect effect = GenesisItemOutlineRegistry.resolve(item.getItem());
            if (effect == null) continue;
            EntityRenderer<? super ItemEntity> renderer = dispatcher.getRenderer(item);
            if (!(renderer instanceof ItemEntityRenderer itemRenderer)) continue;

            if (pose == null) {
                buffers.endBatch();
                RenderSystem.setProjectionMatrix(context.projection, VertexSorting.DISTANCE_TO_ORIGIN);
                modelView.setIdentity();
                modelView.mulPoseMatrix(context.modelView);
                RenderSystem.applyModelViewMatrix();
                pose = new PoseStack();
            }
            pose.setIdentity();
            pose.translate(Mth.lerp(partialTick, item.xOld, item.getX()) - cameraPos.x,
                    Mth.lerp(partialTick, item.yOld, item.getY()) - cameraPos.y,
                    Mth.lerp(partialTick, item.zOld, item.getZ()) - cameraPos.z);
            int packedLight = dispatcher.getPackedLightCoords(item, partialTick);
            if (!beginWorldMaskCapture(effect)) continue;
            try {
                itemRenderer.render(item, 0.0F, partialTick, pose, buffers, packedLight);
                buffers.endBatch();
            } finally {
                stopWorldMaskCapture();
            }
        }
    }

    private static void renderDeferredHandOutline(Minecraft mc, ItemInHandRenderer itemInHandRenderer,
                                                  MultiBufferSource.BufferSource bufferSource,
                                                  PoseStack modelViewStack) {
        DeferredHandOutline frame = deferredHandOutline;
        LocalPlayer player = mc.player;
        if (frame == null || player == null) {
            return;
        }

        RenderSystem.setProjectionMatrix(frame.projection, VertexSorting.DISTANCE_TO_ORIGIN);
        modelViewStack.setIdentity();
        RenderSystem.applyModelViewMatrix();

        renderDeferredHandMask(player, itemInHandRenderer, bufferSource, frame, InteractionHand.MAIN_HAND);
        renderDeferredHandMask(player, itemInHandRenderer, bufferSource, frame, InteractionHand.OFF_HAND);
    }

    private static void renderDeferredHandMask(LocalPlayer player, ItemInHandRenderer itemInHandRenderer,
                                               MultiBufferSource.BufferSource bufferSource,
                                               DeferredHandOutline frame, InteractionHand hand) {
        GenesisEffect effect = hand == InteractionHand.MAIN_HAND ? frame.main : frame.off;
        if (effect == null) {
            return;
        }

        bufferSource.endBatch();
        if (!beginHandMaskCapture(effect, hand)) {
            return;
        }

        PoseStack handPose = new PoseStack();
        handPose.last().pose().set(frame.pose);
        handPose.last().normal().set(frame.normal);
        OculusHandState oculusState = beginOculusHandMaskState();
        try {
            itemInHandRenderer.renderHandsWithItems(frame.partialTick, handPose, bufferSource, player, frame.packedLight);
            bufferSource.endBatch();
        } finally {
            restoreOculusHandMaskState(oculusState);
            stopHandMaskCapture();
        }
    }

    private static OculusHandState beginOculusHandMaskState() {
        try {
            if (oculusHandRendererInstance == null || oculusHandActiveField == null || oculusHandRenderingSolidField == null) {
                Class<?> handRendererClass = Class.forName("net.irisshaders.iris.pathways.HandRenderer");
                Field instanceField = handRendererClass.getField("INSTANCE");
                oculusHandActiveField = handRendererClass.getDeclaredField("ACTIVE");
                oculusHandRenderingSolidField = handRendererClass.getDeclaredField("renderingSolid");
                oculusHandActiveField.setAccessible(true);
                oculusHandRenderingSolidField.setAccessible(true);
                oculusHandRendererInstance = instanceField.get(null);
            }

            boolean previousActive = oculusHandActiveField.getBoolean(oculusHandRendererInstance);
            boolean previousRenderingSolid = oculusHandRenderingSolidField.getBoolean(oculusHandRendererInstance);
            oculusHandActiveField.setBoolean(oculusHandRendererInstance, false);
            oculusHandRenderingSolidField.setBoolean(oculusHandRendererInstance, true);
            return new OculusHandState(previousActive, previousRenderingSolid);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            return null;
        }
    }

    private static void restoreOculusHandMaskState(OculusHandState state) {
        if (state == null || oculusHandRendererInstance == null
                || oculusHandActiveField == null || oculusHandRenderingSolidField == null) {
            return;
        }

        try {
            oculusHandActiveField.setBoolean(oculusHandRendererInstance, state.active);
            oculusHandRenderingSolidField.setBoolean(oculusHandRendererInstance, state.renderingSolid);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
        }
    }

    public static void stopWorldCapture() {
        stopWorldMaskCapture();
    }

    public static void stopWorldMaskCapture() {
        if (!isCapturingWorld) return;
        restoreFramebuffer(previousWorldFramebuffer);
        previousWorldFramebuffer = -1;
        restoreCommonState();
        isCapturingWorld = false;
    }

    public static void flushWorldPass() {
        flushWorldPass(OutlineCompositePass.HAND);
    }

    private static void flushWorldPass(OutlineCompositePass pass) {
        if (!anyCaptured(hasCapturedWorld)) return;
        try {
            if (Minecraft.getInstance().screen == null) composite(pass, hasCapturedWorld);
        } finally {
            beginWorldPass();
        }
    }

    public static void startGuiCapture(ItemStack stack, GenesisEffect effect) {
        startGuiMaskCapture(effect);
    }

    public static void startGuiMaskCapture(GenesisEffect effect) {
        beginGuiMaskCapture(effect);
    }

    public static boolean beginGuiMaskCapture(GenesisEffect effect) {
        if (effect == null || isCapturingWorld || isCapturingGui) return false;
        previousGuiFramebuffer = GL30.glGetInteger(GL30.GL_FRAMEBUFFER_BINDING);
        bindMask(effect.ordinal(), hasCapturedGui);
        isCapturingGui = true;
        return true;
    }

    public static void stopGuiCapture() {
        stopGuiMaskCapture();
    }

    public static void stopGuiMaskCapture() {
        if (!isCapturingGui) return;
        isCapturingGui = false;
        restoreFramebuffer(previousGuiFramebuffer);
        previousGuiFramebuffer = -1;
        restoreCommonState();
    }

    public static void flushGuiCapture() {
        stopGuiCapture();
        flushGuiPass();
    }

    public static void flushGuiPass() {
        if (isCapturingGui) stopGuiCapture();
        if (!anyCaptured(hasCapturedGui)) return;
        try {
            composite(OutlineCompositePass.GUI, hasCapturedGui);
        } finally {
            resetGuiPass();
        }
    }

    private static boolean anyCaptured(boolean[] captured) {
        for (boolean value : captured) if (value) return true;
        return false;
    }

    private static void composite(OutlineCompositePass pass, boolean[] captured) {
        ShaderInstance shader = GenesisShaders.getGenesisOutline();
        if (shader == null) return;

        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        Matrix4f projection = new Matrix4f(RenderSystem.getProjectionMatrix());
        VertexSorting sorting = RenderSystem.getVertexSorting();
        PoseStack modelView = RenderSystem.getModelViewStack();
        modelView.pushPose();
        try {
            RenderSystem.setProjectionMatrix(IDENTITY_MATRIX, VertexSorting.ORTHOGRAPHIC_Z);
            modelView.setIdentity();
            RenderSystem.applyModelViewMatrix();
            main.bindWrite(pass != OutlineCompositePass.GUI);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            for (int i = 0; i < EFFECT_COUNT; i++) {
                if (!captured[i]) continue;
                TextureTarget mask = maskBuffers[i];
                if (mask == null || mask.width != main.width || mask.height != main.height) continue;
                int color = mask.getColorTextureId();
                if (pass != OutlineCompositePass.GUI && needsWorldColorComposite[i]) drawTexture(color);

                RenderSystem.setShader(() -> shader);
                shader.setSampler("DiffuseSampler", color);
                shader.setSampler("DepthSampler", mask.getDepthTextureId());
                applyGlobalUniforms(shader, i, main, pass);
                drawQuad();
            }
        } finally {
            modelView.popPose();
            RenderSystem.applyModelViewMatrix();
            RenderSystem.setProjectionMatrix(projection, sorting);
            main.bindWrite(false);
            restoreCommonState();
        }
    }

    private static void drawTexture(int textureId) {
        RenderSystem.setShader(net.minecraft.client.renderer.GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, textureId);
        drawQuad();
    }

    private static void resetGuiPass() {
        Arrays.fill(hasCapturedGui, false);
    }

    private static void restoreCommonState() {
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.activeTexture(org.lwjgl.opengl.GL13.GL_TEXTURE0);
        RenderSystem.bindTexture(0);
    }

    private static void restoreFramebuffer(int framebuffer) {
        if (framebuffer >= 0) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, framebuffer);
        } else {
            Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
        }
    }

    private static void applyGlobalUniforms(ShaderInstance shader, int effectIdx, RenderTarget target, OutlineCompositePass pass) {
        boolean isGui = pass == OutlineCompositePass.GUI;
        if (shader.getUniform("ScreenSize") != null) shader.getUniform("ScreenSize").set((float) target.width, (float) target.height);
        if (shader.getUniform("Time") != null) shader.getUniform("Time").set((float) (System.currentTimeMillis() % 24000L) / 1000.0F);

        switch (effectIdx) {
            case 0:
                setVec4(shader, "OutlineColor", 0.8F, 0.05F, 0.05F);
                setVec4(shader, "SecondaryColor", 0.02F, 0.02F, 0.02F);
                if (shader.getUniform("ColorMode") != null) shader.getUniform("ColorMode").set(1.0F);
                break;
            case 1:
                setVec4(shader, "OutlineColor", 0.1F, 0.5F, 1.0F);
                setVec4(shader, "SecondaryColor", 0.7F, 0.9F, 1.0F);
                if (shader.getUniform("ColorMode") != null) shader.getUniform("ColorMode").set(1.0F);
                break;
            default:
                setVec4(shader, "OutlineColor", 1.0F, 1.0F, 1.0F);
                if (shader.getUniform("ColorMode") != null) shader.getUniform("ColorMode").set(2.0F);
        }

        float outlineWidth = pass == OutlineCompositePass.HAND ? 1.0F : FIXED_OUTLINE_WIDTH;
        if (shader.getUniform("OutlineWidth") != null) shader.getUniform("OutlineWidth").set(outlineWidth);
        if (shader.getUniform("Softness") != null) shader.getUniform("Softness").set(isGui ? 0.65F : 1.35F);
        if (shader.getUniform("DepthWeight") != null) shader.getUniform("DepthWeight").set(isGui ? 0.0F : 1.15F);
        if (shader.getUniform("GlowStrength") != null) shader.getUniform("GlowStrength").set(isGui ? 0.18F : 0.55F);
        if (shader.getUniform("DistanceScale") != null) shader.getUniform("DistanceScale").set(1.0F);
        if (shader.getUniform("Opacity") != null) shader.getUniform("Opacity").set(isGui ? 0.9F : 0.95F);
    }

    private static void setVec4(ShaderInstance shader, String uniform, float r, float g, float b) {
        if (shader.getUniform(uniform) != null) shader.getUniform(uniform).set(r, g, b, 1.0F);
    }

    private static void drawQuad() {
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        builder.vertex(-1.0D, -1.0D, 0.0D).uv(0.0F, 0.0F).endVertex();
        builder.vertex(1.0D, -1.0D, 0.0D).uv(1.0F, 0.0F).endVertex();
        builder.vertex(1.0D, 1.0D, 0.0D).uv(1.0F, 1.0F).endVertex();
        builder.vertex(-1.0D, 1.0D, 0.0D).uv(0.0F, 1.0F).endVertex();
        BufferUploader.drawWithShader(builder.end());
    }

    private record DeferredHandOutline(Matrix4f pose, Matrix3f normal, Matrix4f projection,
                                       float partialTick, int packedLight, GenesisEffect main, GenesisEffect off) {}

    private record DeferredWorldContext(Matrix4f modelView, Matrix4f projection, float partialTick, Vec3 cameraPos) {}

    private record OculusHandState(boolean active, boolean renderingSolid) {}

    private enum OutlineCompositePass {
        FIXED_WORLD,
        HAND,
        GUI
    }
}

