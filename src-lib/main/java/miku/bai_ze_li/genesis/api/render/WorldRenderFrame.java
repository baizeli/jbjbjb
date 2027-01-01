package miku.bai_ze_li.genesis.api.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import miku.bai_ze_li.genesis.api.render.effect.slash.SlashEffectManager;
import miku.bai_ze_li.genesis.api.render.particle.GlowCubeParticle;
import miku.bai_ze_li.genesis.api.render.particle.GlowParticleRenderTypes;
import miku.bai_ze_li.genesis.api.render.shader.GenesisRenderType;
import miku.bai_ze_li.genesis.api.render.shader.GenesisShaderCompat;
import miku.bai_ze_li.genesis.internal.mixin.client.ParticleEngineAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.Queue;

/** One camera snapshot shared by outlines, world effects and the main mod's trails. */
public final class WorldRenderFrame {
    private static WorldRenderFrame current;
    private final Matrix4f modelView;
    private final Matrix4f projection;
    private final float partialTick;
    private final Vec3 cameraPos;

    private WorldRenderFrame(PoseStack pose, Matrix4f projection, float partialTick, Vec3 cameraPos) {
        this.modelView = new Matrix4f(pose.last().pose());
        this.projection = new Matrix4f(projection);
        this.partialTick = partialTick;
        this.cameraPos = cameraPos;
    }

    public static void capture(PoseStack pose, float partialTick, Camera camera, Matrix4f projection) {
        current = new WorldRenderFrame(pose, projection, partialTick, camera.getPosition());
        GenesisShaderCompat.markDeferredWorldPass();
    }

    public static @Nullable WorldRenderFrame current() {
        return current;
    }

    public static void clear() {
        current = null;
    }

    public float partialTick() {
        return partialTick;
    }

    public Vec3 cameraPos() {
        return cameraPos;
    }

    public void applyMatrices(PoseStack modelViewStack) {
        RenderSystem.setProjectionMatrix(projection, VertexSorting.DISTANCE_TO_ORIGIN);
        modelViewStack.setIdentity();
        modelViewStack.mulPoseMatrix(modelView);
        RenderSystem.applyModelViewMatrix();
    }

    public void beginWorldDraw(Minecraft minecraft) {
        RenderSystem.backupProjectionMatrix();
        PoseStack stack = RenderSystem.getModelViewStack();
        stack.pushPose();
        applyMatrices(stack);
        minecraft.getMainRenderTarget().bindWrite(false);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
    }

    public void endWorldDraw() {
        RenderSystem.getModelViewStack().popPose();
        RenderSystem.restoreProjectionMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    /** Iris can replace the particle pass. Lib owns its effects even without the main mod. */
    public static void renderDeferredEffects() {
        WorldRenderFrame frame = current;
        if (frame == null || !GenesisShaderCompat.hasDeferredWorldPass()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) return;
        Queue<Particle> cubes = ((ParticleEngineAccessor) minecraft.particleEngine)
                .getParticles().get(GlowParticleRenderTypes.GLOW_CUBE);
        boolean drawCubes = cubes != null && !cubes.isEmpty();
        if (!drawCubes && SlashEffectManager.isEmpty()) return;

        frame.beginWorldDraw(minecraft);
        try {
            if (!SlashEffectManager.isEmpty()) {
                MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
                SlashEffectManager.render(new PoseStack(), buffers, frame.partialTick);
                buffers.endBatch(GenesisRenderType.ribbon);
            }
            if (drawCubes) frame.renderGlowCubes(minecraft, cubes);
        } finally {
            frame.endWorldDraw();
        }
    }

    private void renderGlowCubes(Minecraft minecraft, Queue<Particle> cubes) {
        Camera camera = minecraft.gameRenderer.getMainCamera();
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        GlowParticleRenderTypes.GLOW_CUBE.begin(buffer, minecraft.getTextureManager());
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        try {
            for (Particle particle : cubes) {
                if (particle instanceof GlowCubeParticle cube && particle.isAlive()) {
                    cube.renderDeferred(buffer, camera, partialTick);
                }
            }
        } finally {
            GlowParticleRenderTypes.GLOW_CUBE.end(tesselator);
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
        }
    }
}
