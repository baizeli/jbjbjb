package miku.united_as_one.genesis.client.network;

import miku.bai_ze_li.genesis.api.render.effect.slash.SlashEffectAPI;
import miku.united_as_one.genesis.client.render.entity.player.PlayerShadowRenderer;
import miku.united_as_one.genesis.content.particle.GenesisParticles;
import miku.united_as_one.genesis.network.packet.MeteorGlowCubePacket;
import miku.united_as_one.genesis.network.packet.PlayerAnimationPacket;
import miku.united_as_one.genesis.network.packet.PlayerShadowPacket;
import miku.united_as_one.genesis.network.packet.ResetAttackTickerPacket;
import miku.united_as_one.genesis.network.packet.SpawnSlashPacket;
import io.redspace.ironsspellbooks.render.animation.AnimationHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class ClientPacketHandlers {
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
            case BLOOD_WAR -> SlashEffectAPI.spawnOnEntity(livingAttacker, target, 0xFFBF0D0D, 10);
        }
    }

    public static void handleMeteorGlowCubePacket(MeteorGlowCubePacket packet) {
        var level = Minecraft.getInstance().level;
        if (level == null || packet.count() <= 0) return;
        var type = GenesisParticles.GLOW_CUBE.get();
        MeteorCubeBurst.emit(packet, (x, y, z, r, g, b) -> level.addParticle(type, x, y, z, r, g, b));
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
}
