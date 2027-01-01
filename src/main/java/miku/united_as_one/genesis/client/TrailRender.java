package miku.united_as_one.genesis.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexSorting;
import miku.bai_ze_li.genesis.api.render.effect.slash.SlashEffectManager;
import miku.bai_ze_li.genesis.api.render.shader.GenesisRenderType;
import miku.bai_ze_li.genesis.api.render.shader.GenesisShaderCompat;
import miku.bai_ze_li.genesis.api.render.particle.GlowCubeParticle;
import miku.bai_ze_li.genesis.api.render.particle.GlowParticleRenderTypes;
import miku.united_as_one.genesis.client.render.cosmic.CosmicBakedModel;
import miku.united_as_one.genesis.client.render.entity.spell.MeteorProjectileRenderer;
import miku.united_as_one.genesis.client.render.entity.spell.MeteorStarRenderer;
import miku.united_as_one.genesis.client.render.entity.spell.MeleeProjBaseRenderer;
import miku.united_as_one.genesis.client.render.entity.spell.MithrilMeleeSlashRenderer;
import miku.united_as_one.genesis.client.render.entity.spell.ThrownIronRenderer;
import miku.united_as_one.genesis.content.entity.projectile.ThrownIron;
import miku.united_as_one.genesis.combat.meleeproj.MeleeProjBase;
import miku.united_as_one.genesis.content.entity.effect.MithrilMeleeSlashEntity;
import miku.united_as_one.genesis.content.entity.spell.celestial_source.MeteorProjectileEntity;
import miku.united_as_one.genesis.content.entity.spell.celestial_source.MeteorStarEntity;
import miku.united_as_one.genesis.mixin.minecraft.client.particle.ParticleEngineAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Queue;

public final class TrailRender {
    private static final List<Entity> TRAILS = new ArrayList<>();
    private static final List<MeleeProjBase> MELEE = new ArrayList<>();
    private static final ProjectileOwners<MeleeProjBase> OWNERS = new ProjectileOwners<>(Entity::getId);
    private static ClientLevel frameLevel;
    private static RenderContext lastContext;

    public static void endFrame() {
        TRAILS.clear();
        MELEE.clear();
        OWNERS.clear();
        frameLevel = null;
        lastContext = null;
        CosmicBakedModel.clearDeferredHandItems();
    }

    static ProjectileOwners<MeleeProjBase> projectiles(ClientLevel level) {
        if (frameLevel == level) return OWNERS;
        // Model previews can run outside a level render. Never retain that level or its entities.
        var preview = new ProjectileOwners<MeleeProjBase>(Entity::getId);
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof MeleeProjBase melee && melee.isAlive()) {
                preview.include(melee.getOwnerUUID(), melee, melee.isHeldByOwner());
            }
        }
        return preview;
    }

    private static void collectTrails(ClientLevel level, boolean deferred) {
        frameLevel = level;
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof MeleeProjBase melee) {
                if (!melee.isAlive()) continue;
                MELEE.add(melee);
                OWNERS.include(melee.getOwnerUUID(), melee, melee.isHeldByOwner());
            } else if (!deferred || !(entity instanceof ThrownIron || entity instanceof MeteorProjectileEntity
                    || entity instanceof MeteorStarEntity || entity instanceof MithrilMeleeSlashEntity)) {
                continue;
            }
            // Keep world iteration order for transparent effects, including melee trails.
            TRAILS.add(entity);
        }
    }

    public static void captureLevelRenderContext(PoseStack poseStack, float partialTick, Camera camera, Matrix4f projectionMatrix) {
        endFrame();
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        GenesisShaderCompat.markDeferredWorldPass();
        boolean deferred = shouldDeferWorldEffects();
        collectTrails(level, deferred);
        if (!deferred && MELEE.isEmpty()) return;
        lastContext = new RenderContext(
                new Matrix4f(poseStack.last().pose()),
                new Matrix4f(projectionMatrix),
                partialTick,
                camera.getPosition()
        );
    }

    public static boolean shouldDeferWorldEffects() {
        return GenesisShaderCompat.shouldDeferWorldEffects();
    }

    public static void renderTrail() {
        Minecraft minecraft = Minecraft.getInstance();
        RenderContext context = lastContext;
        if (context == null || frameLevel != minecraft.level || minecraft.player == null) return;

        RenderSystem.backupProjectionMatrix();
        PoseStack modelViewStack = RenderSystem.getModelViewStack();
        modelViewStack.pushPose();

        try {
            Camera camera = minecraft.gameRenderer.getMainCamera();
            RenderSystem.setProjectionMatrix(context.projection, VertexSorting.DISTANCE_TO_ORIGIN);

            modelViewStack.setIdentity();
            modelViewStack.mulPoseMatrix(context.modelView);
            RenderSystem.applyModelViewMatrix();

            minecraft.getMainRenderTarget().bindWrite(false);
            MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();

            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);

            float renderPartialTicks = context.partialTick;
            Vec3 cameraPos = context.cameraPos;
            if (!TRAILS.isEmpty()) {
                PoseStack pose = new PoseStack();
                for (Entity entity : TRAILS) {
                    if (entity.isRemoved()) continue;
                    if (entity instanceof MeleeProjBase melee) {
                        MeleeProjBaseRenderer.renderDeferred(melee, renderPartialTicks, pose, bufferSource, cameraPos);
                    } else {
                        renderEntityTrail(entity, renderPartialTicks, pose, bufferSource, cameraPos);
                    }
                }
                bufferSource.endBatch();
                if (!MELEE.isEmpty()) {
                    for (MeleeProjBase melee : MELEE) {
                        if (melee.isAlive()) {
                            MeleeProjBaseRenderer.renderWarp(melee, renderPartialTicks, pose, bufferSource, cameraPos);
                        }
                    }
                    bufferSource.endBatch();
                }
            }
            if (GenesisShaderCompat.hasDeferredWorldPass()) {
                SlashEffectManager.render(new PoseStack(), bufferSource, renderPartialTicks);
                bufferSource.endBatch(GenesisRenderType.ribbon);
                CosmicBakedModel.flushDeferredHandItems(bufferSource);
                renderGlowCubes(minecraft, camera, renderPartialTicks);
            }
        } finally {
            modelViewStack.popPose();
            RenderSystem.restoreProjectionMatrix();
            RenderSystem.applyModelViewMatrix();
            lastContext = null;
        }
    }

    private static void renderEntityTrail(Entity entity, float partialTicks, PoseStack pose,
                                          MultiBufferSource bufferSource, Vec3 cameraPos) {
        pose.pushPose();
        try {
            pose.translate(Mth.lerp(partialTicks, entity.xOld, entity.getX()) - cameraPos.x,
                    Mth.lerp(partialTicks, entity.yOld, entity.getY()) - cameraPos.y,
                    Mth.lerp(partialTicks, entity.zOld, entity.getZ()) - cameraPos.z);
            if (entity instanceof ThrownIron iron) {
                ThrownIronRenderer.renderTrailOnly(iron, partialTicks, pose, bufferSource);
            } else if (entity instanceof MeteorProjectileEntity projectile) {
                MeteorProjectileRenderer.renderTrailOnly(projectile, partialTicks, pose, bufferSource);
                MeteorProjectileRenderer.renderStarOnly(projectile, partialTicks, pose, bufferSource, true, cameraPos);
            } else if (entity instanceof MeteorStarEntity star) {
                MeteorStarRenderer.renderTrailOnly(star, partialTicks, pose, bufferSource);
                MeteorStarRenderer.renderStarOnly(star, partialTicks, pose, bufferSource, true, cameraPos);
            } else if (entity instanceof MithrilMeleeSlashEntity slash) {
                MithrilMeleeSlashRenderer.renderSlash(slash, partialTicks, pose, bufferSource, true);
            }
        } finally {
            pose.popPose();
        }
    }

    private static void renderGlowCubes(Minecraft minecraft, Camera camera, float partialTicks) {
        Map<ParticleRenderType, Queue<Particle>> particles = ((ParticleEngineAccessor) minecraft.particleEngine).getParticles();
        boolean hasGlowCube = false;
        for (Queue<Particle> queue : particles.values()) {
            for (Particle particle : queue) {
                if (particle instanceof GlowCubeParticle) {
                    hasGlowCube = true;
                    break;
                }
            }
            if (hasGlowCube) {
                break;
            }
        }
        if (!hasGlowCube) {
            return;
        }

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder bufferBuilder = tesselator.getBuilder();
        GlowParticleRenderTypes.GLOW_CUBE.begin(bufferBuilder, minecraft.getTextureManager());
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        try {
            for (Queue<Particle> queue : particles.values()) {
                for (Particle particle : queue) {
                    if (particle instanceof GlowCubeParticle glowCube) {
                        glowCube.renderDeferred(bufferBuilder, camera, partialTicks);
                    }
                }
            }
        } finally {
            GlowParticleRenderTypes.GLOW_CUBE.end(tesselator);
            RenderSystem.enableCull();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
        }
    }

    private record RenderContext(Matrix4f modelView, Matrix4f projection, float partialTick, Vec3 cameraPos) {}
}
