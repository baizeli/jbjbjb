package miku.united_as_one.genesis.client.render.entity.player;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;

import java.util.ArrayList;

public final class PlayerShadowRenderer {
    // Packets use consumerMainThread. Both tick cleanup and rendering run on that same thread.
    private static final Int2ObjectOpenHashMap<Trail> TRAILS = new Int2ObjectOpenHashMap<>();
    private static final int FADE_TICKS = 10;
    private static final int RETENTION_TICKS = 15;

    private PlayerShadowRenderer() {
    }

    public static void updateClientState(int id, int durationTicks) {
        var level = Minecraft.getInstance().level;
        if (level == null || durationTicks <= 0) {
            TRAILS.remove(id);
            return;
        }
        Trail trail = TRAILS.get(id);
        if (trail == null) {
            trail = new Trail();
            TRAILS.put(id, trail);
        }
        trail.expires = level.getGameTime() + durationTicks;
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) TRAILS.clear();
    }

    public static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        TRAILS.clear();
    }

    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || TRAILS.isEmpty()) return;
        var level = Minecraft.getInstance().level;
        if (level == null) {
            TRAILS.clear();
            return;
        }
        long now = level.getGameTime();
        var it = TRAILS.int2ObjectEntrySet().fastIterator();
        while (it.hasNext()) {
            Trail trail = it.next().getValue();
            trail.trim(now);
            if (now > trail.expires && trail.shadows.isEmpty()) it.remove();
        }
    }

    public static void onPlayerRenderPost(RenderPlayerEvent.Post event) {
        if (TRAILS.isEmpty() || !(event.getEntity() instanceof AbstractClientPlayer player)
                || player.isSpectator() || player.isInvisible()) return;
        Trail trail = TRAILS.get(player.getId());
        if (trail == null) return;

        float partialTick = event.getPartialTick();
        double now = player.level().getGameTime() + (double) partialTick;
        Vec3 position = player.getPosition(partialTick);
        if (now <= trail.expires) trail.record(player, position, partialTick, now);
        if (trail.shadows.isEmpty() || now - trail.lastTick >= FADE_TICKS) return;
        draw(event, player, position, partialTick, now, trail.shadows);
    }

    private static final class Trail {
        private final ArrayList<Shadow> shadows = new ArrayList<>(RETENTION_TICKS + 1);
        private long expires;
        private double lastTick = Double.NEGATIVE_INFINITY;
        private Vec3 lastPosition;

        void record(AbstractClientPlayer player, Vec3 position, float partialTick, double now) {
            if (now - lastTick < 1.0D || lastPosition != null && position.distanceToSqr(lastPosition) < 0.0001D) return;
            shadows.add(new Shadow(position, player.yBodyRot, player.yHeadRot, player.getXRot(), now,
                    player.walkAnimation.position(partialTick), player.walkAnimation.speed(partialTick), player.isCrouching()));
            lastTick = now;
            lastPosition = position;
        }

        void trim(long now) {
            while (!shadows.isEmpty() && now - shadows.get(0).age >= RETENTION_TICKS) shadows.remove(0);
        }
    }

    private static void draw(RenderPlayerEvent.Post event, AbstractClientPlayer clientPlayer, Vec3 pos,
                             float partialTick, double now, ArrayList<Shadow> list) {
        EntityRenderer<?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(clientPlayer);
        if (!(renderer instanceof PlayerRenderer playerRenderer)) {
            return;
        }

        PlayerModel<AbstractClientPlayer> model = playerRenderer.getModel();
        VertexConsumer buffer = event.getMultiBufferSource()
                .getBuffer(RenderType.entityTranslucent(playerRenderer.getTextureLocation(clientPlayer)));
        PoseStack poseStack = event.getPoseStack();

        for (int i = 0; i < list.size(); i++) {
            Shadow shadow = list.get(i);
            float progress = (float) (now - shadow.age) / FADE_TICKS;
            float alpha = Math.max(0.0F, 1.0F - progress);
            if (alpha <= 0.0F) {
                continue;
            }

            poseStack.pushPose();
            poseStack.translate(shadow.pos.x - pos.x, shadow.pos.y - pos.y, shadow.pos.z - pos.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - shadow.yBodyRot));
            float scale = 1.0F - 0.2F * progress;
            poseStack.scale(scale, scale, scale);
            poseStack.scale(-1.0F, -1.0F, 1.0F);
            poseStack.translate(0.0F, -1.501F, 0.0F);

            model.crouching = shadow.crouching;
            model.prepareMobModel(clientPlayer, shadow.limbSwing, shadow.limbSwingAmount, partialTick);
            model.setupAnim(clientPlayer, shadow.limbSwing, shadow.limbSwingAmount, 0.0F,
                    shadow.yHeadRot - shadow.yBodyRot, shadow.xRot);

            float color = 1.0F - 0.5F * progress;
            model.renderToBuffer(poseStack, buffer, event.getPackedLight(), OverlayTexture.NO_OVERLAY,
                    color, color, color, alpha * 0.65F);
            poseStack.popPose();
        }

        model.crouching = clientPlayer.isCrouching();
        model.setupAnim(clientPlayer, clientPlayer.walkAnimation.position(partialTick),
                clientPlayer.walkAnimation.speed(partialTick), (float) now,
                clientPlayer.yHeadRot - clientPlayer.yBodyRot, clientPlayer.getXRot());
    }

    private record Shadow(Vec3 pos, float yBodyRot, float yHeadRot, float xRot, double age,
                          float limbSwing, float limbSwingAmount, boolean crouching) {
    }
}
