package miku.united_as_one.genesis.content.spell.chaos.blood_war;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import miku.united_as_one.genesis.Genesis;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;
import java.util.UUID;

final class BloodWarRecovery {
    private static final AttributeModifier DAMAGE_CLEANER = new AttributeModifier(
            UUID.fromString("093bc6f5-60ed-4c0e-9ffb-dcc654248270"), Genesis.MOD_ID + ":damage_cleaner",
            -1, AttributeModifier.Operation.MULTIPLY_TOTAL);
    private static final AttributeModifier SPELL_POWER_CLEANER = new AttributeModifier(
            UUID.fromString("cd0e2cd9-2ba1-4bcb-ae3d-d7690bf3e495"), Genesis.MOD_ID + ":spell_power_cleaner",
            -1, AttributeModifier.Operation.MULTIPLY_TOTAL);

    static void recover(ServerPlayer player) {
        setWeakness(player, true);
        TeleportTarget target = resolveSafeSpawn(player);
        var level = target.level();
        Vec3 pos = target.position();
        var dimensions = player.getDimensions(Pose.STANDING);
        while (pos.y < level.getMaxBuildHeight() && !level.noCollision(player, dimensions.makeBoundingBox(pos))) {
            pos = pos.add(0, 1, 0);
        }

        // Resolve the final landing before sending the position packet, including across dimensions.
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        player.teleportTo(level, pos.x, pos.y, pos.z, calculateSpawnYaw(target), 0.0F);
    }

    static void setWeakness(LivingEntity living, boolean active) {
        updateModifier(living.getAttribute(Attributes.ATTACK_DAMAGE), DAMAGE_CLEANER, active);
        updateModifier(living.getAttribute(AttributeRegistry.SPELL_POWER.get()), SPELL_POWER_CLEANER, active);
    }

    private static void updateModifier(AttributeInstance attribute, AttributeModifier modifier, boolean active) {
        if (attribute == null) return;
        // A -100% total multiplier already suppresses equipment and other mods' bonuses.
        attribute.removeModifier(modifier.getId());
        if (active) attribute.addPermanentModifier(modifier);
    }

    private record TeleportTarget(ServerLevel level, BlockPos anchorPos, Vec3 position, float yaw) {}

    private static TeleportTarget resolveSafeSpawn(ServerPlayer player) {
        var overworld = player.server.overworld();
        var level = player.server.getLevel(player.getRespawnDimension());
        BlockPos spawn = player.getRespawnPosition();
        boolean forced = player.isRespawnForced();
        float yaw = player.getRespawnAngle();
        if (level == null || spawn == null) {
            level = overworld;
            spawn = overworld.getSharedSpawnPos();
            yaw = overworld.getSharedSpawnAngle();
            forced = false;
        }
        Optional<Vec3> pos = Player.findRespawnPositionAndUseSpawnBlock(level, spawn, yaw, forced, true);
        if (pos.isPresent()) return new TeleportTarget(level, spawn, pos.get(), yaw);

        BlockPos fallback = overworld.getSharedSpawnPos();
        return new TeleportTarget(overworld, fallback, Vec3.atBottomCenterOf(fallback), overworld.getSharedSpawnAngle());
    }

    private static float calculateSpawnYaw(TeleportTarget target) {
        BlockState block = target.level().getBlockState(target.anchorPos());
        if (!block.is(BlockTags.BEDS) && !block.is(Blocks.RESPAWN_ANCHOR)) return target.yaw();
        Vec3 toCenter = Vec3.atBottomCenterOf(target.anchorPos()).subtract(target.position()).normalize();
        return (float) Mth.wrapDegrees(Mth.atan2(toCenter.z, toCenter.x) * (180F / Math.PI) - 90.0);
    }

    private BloodWarRecovery() {}
}
