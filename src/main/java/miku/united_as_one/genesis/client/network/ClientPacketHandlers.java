package miku.united_as_one.genesis.client.network;

import miku.bai_ze_li.genesis.api.render.effect.slash.SlashEffectAPI;
import miku.united_as_one.genesis.client.render.entity.player.PlayerShadowRenderer;
import miku.united_as_one.genesis.registries.GenesisParticles;
import miku.united_as_one.genesis.network.packet.MeteorGlowCubePacket;
import miku.united_as_one.genesis.network.packet.PlayerAnimationPacket;
import miku.united_as_one.genesis.network.packet.PlayerShadowPacket;
import miku.united_as_one.genesis.network.packet.ResetAttackTickerPacket;
import miku.united_as_one.genesis.network.packet.SpawnSlashPacket;
import io.redspace.ironsspellbooks.render.animation.AnimationHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class ClientPacketHandlers {
    private static final int[] METEOR_CUBE_COLORS = {
            0xFF1E1E, 0xFF8C00, 0xFFE600, 0x20FF40, 0x00E5FF, 0x245CFF, 0xB020FF, 0xFF22C8
    };

    private ClientPacketHandlers() {
    }

    public static void resetAttackTicker(ResetAttackTickerPacket packet) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.resetAttackStrengthTicker();
    }

    public static void handleSlashPacket(SpawnSlashPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }

        Entity attacker = minecraft.level.getEntity(packet.attackerId());
        Entity target = minecraft.level.getEntity(packet.targetId());
        if (!(attacker instanceof LivingEntity livingAttacker) || target == null) return;

        switch (packet.kind()) {
            case MITHRIL -> SlashEffectAPI.spawnOnEntity(livingAttacker, target, 0xFFAEEBFF);
            case BLOOD_WAR -> {
                // Each effect rolls its own direction and tilt.
                for (int i = 0; i < 10; i++) {
                    SlashEffectAPI.spawnOnEntity(livingAttacker, target, 0xFFBF0D0D);
                }
            }
        }
    }

    public static void handleMeteorGlowCubePacket(MeteorGlowCubePacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || packet.count() <= 0) {
            return;
        }

        RandomSource random = RandomSource.create(packet.seed());
        for (int i = 0; i < packet.count(); i++) {
            float[] color = colorFromInt(METEOR_CUBE_COLORS[random.nextInt(METEOR_CUBE_COLORS.length)]);
            minecraft.level.addParticle(GenesisParticles.GLOW_CUBE.get(),
                    packet.x() + (random.nextDouble() - 0.5D) * 0.65D,
                    packet.y() + random.nextDouble() * 0.5D,
                    packet.z() + (random.nextDouble() - 0.5D) * 0.65D,
                    color[0],
                    color[1],
                    color[2]);
        }
    }

    public static void handlePlayerShadowPacket(PlayerShadowPacket packet) {
        PlayerShadowRenderer.updateClientState(packet.entityId(), packet.durationTicks());
    }

    public static void handlePlayerAnimationPacket(PlayerAnimationPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }

        Entity entity = minecraft.level.getEntity(packet.entityId());
        if (entity instanceof AbstractClientPlayer player) {
            AnimationHelper.animatePlayerStart(player, packet.animation());
        }
    }

    private static float[] colorFromInt(int color) {
        return new float[]{
                ((color >> 16) & 0xFF) / 255.0F,
                ((color >> 8) & 0xFF) / 255.0F,
                (color & 0xFF) / 255.0F
        };
    }
}
