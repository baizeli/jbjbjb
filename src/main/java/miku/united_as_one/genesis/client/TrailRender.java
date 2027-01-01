package miku.united_as_one.genesis.client;

import com.mojang.blaze3d.vertex.PoseStack;
import miku.bai_ze_li.genesis.api.render.WorldRenderFrame;
import miku.bai_ze_li.genesis.api.render.outline.GenesisOutlineRenderer;
import miku.bai_ze_li.genesis.api.render.shader.GenesisShaderCompat;
import miku.united_as_one.genesis.client.render.cosmic.CosmicBakedModel;
import miku.united_as_one.genesis.client.render.entity.spell.MeteorProjectileRenderer;
import miku.united_as_one.genesis.client.render.entity.spell.MeteorStarRenderer;
import miku.united_as_one.genesis.client.render.entity.spell.MeleeProjBaseRenderer;
import miku.united_as_one.genesis.client.render.entity.spell.MithrilMeleeSlashRenderer;
import miku.united_as_one.genesis.client.render.entity.spell.ThrownIronRenderer;
import miku.united_as_one.genesis.combat.meleeproj.MeleeProjBase;
import miku.united_as_one.genesis.content.entity.effect.MithrilMeleeSlashEntity;
import miku.united_as_one.genesis.content.entity.projectile.ThrownIron;
import miku.united_as_one.genesis.content.entity.spell.celestial_source.MeteorProjectileEntity;
import miku.united_as_one.genesis.content.entity.spell.celestial_source.MeteorStarEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class TrailRender {
    private static final List<ItemEntity> DROPS = new ArrayList<>();
    private static final List<Entity> TRAILS = new ArrayList<>();
    private static final List<MeleeProjBase> MELEE = new ArrayList<>();
    private static final ProjectileOwners<MeleeProjBase> OWNERS = new ProjectileOwners<>(Entity::getId);
    private static ClientLevel frameLevel;

    public static void endFrame() {
        DROPS.clear();
        TRAILS.clear();
        MELEE.clear();
        OWNERS.clear();
        frameLevel = null;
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
            if (entity instanceof ItemEntity item) {
                DROPS.add(item);
                continue;
            }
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

    public static void beginFrame() {
        endFrame();
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        collectTrails(level, shouldDeferWorldEffects());
        GenesisOutlineRenderer.setFrameItems(DROPS);
    }

    public static boolean shouldDeferWorldEffects() {
        return GenesisShaderCompat.shouldDeferWorldEffects();
    }

    public static void renderTrail() {
        if (TRAILS.isEmpty()) return;
        Minecraft minecraft = Minecraft.getInstance();
        WorldRenderFrame frame = WorldRenderFrame.current();
        if (frame == null || frameLevel != minecraft.level || minecraft.player == null) return;

        frame.beginWorldDraw(minecraft);
        try {
            MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
            float partialTick = frame.partialTick();
            Vec3 cameraPos = frame.cameraPos();
            PoseStack pose = new PoseStack();
            for (Entity entity : TRAILS) {
                if (entity.isRemoved()) continue;
                if (entity instanceof MeleeProjBase melee) {
                    MeleeProjBaseRenderer.renderDeferred(melee, partialTick, pose, buffers, cameraPos);
                } else {
                    renderEntityTrail(entity, partialTick, pose, buffers, cameraPos);
                }
            }
            buffers.endBatch();
            for (MeleeProjBase melee : MELEE) {
                if (melee.isAlive()) MeleeProjBaseRenderer.renderWarp(melee, partialTick, pose, buffers, cameraPos);
            }
        } finally {
            frame.endWorldDraw();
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
}
