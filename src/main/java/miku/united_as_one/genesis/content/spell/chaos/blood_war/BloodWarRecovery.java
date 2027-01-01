package miku.united_as_one.genesis.content.spell.chaos.blood_war;

import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import miku.united_as_one.genesis.Genesis;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.ITeleporter;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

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
        teleportEntityTo(player, target, calculateSpawnYaw(target));
        preventWallClipping(player, target.level());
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

    private record TeleportTarget(
            ServerLevel level,
            BlockPos anchorPos,   // 床/锚/世界出生点的方块坐标
            Vec3 position,        // 实际可站立位置
            float yaw
    ) {}

    private static TeleportTarget resolveSafeSpawn(ServerPlayer player) {
        // 尝试获取玩家重生点
        BlockPos respawnPos = player.getRespawnPosition();
        float respawnAngle = player.getRespawnAngle();
        boolean forced = player.isRespawnForced();
        ResourceKey<Level> dimension = player.getRespawnDimension();

        // 回退到世界出生点
        ServerLevel targetLevel = player.server.getLevel(dimension);
        if (targetLevel == null || respawnPos == null) {
            targetLevel = player.server.overworld();
            respawnPos = targetLevel.getSharedSpawnPos();
            respawnAngle = targetLevel.getSharedSpawnAngle();
            forced = false; // 回退后不再是强制重生
        }

        // 计算可站立位置
        Optional<Vec3> pos = Player.findRespawnPositionAndUseSpawnBlock(
                targetLevel, respawnPos, respawnAngle, forced, true);

        if (pos.isEmpty()) {
            targetLevel = player.server.overworld();
            respawnPos = targetLevel.getSharedSpawnPos();
            respawnAngle = targetLevel.getSharedSpawnAngle();
            pos = Optional.of(Vec3.atBottomCenterOf(respawnPos));
        }

        return new TeleportTarget(targetLevel, respawnPos, pos.get(), respawnAngle);
    }

    private static void teleportEntityTo(ServerPlayer entity, TeleportTarget target, float finalYaw) {
        if (entity.level().dimension() != target.level().dimension()) {
            entity.changeDimension(target.level(), new ITeleporter() {
                @Override
                public Entity placeEntity(Entity entity, ServerLevel currentWorld, ServerLevel destWorld,
                                          float yaw, Function<Boolean, Entity> repositionEntity) {
                    Entity moved = repositionEntity.apply(false);
                    moved.moveTo(target.position().x, target.position().y, target.position().z, finalYaw, 0.0F);
                    return moved;
                }
            });
        } else {
            entity.teleportTo(target.position().x, target.position().y, target.position().z);
            entity.setYRot(finalYaw);
            entity.setXRot(0.0F);
        }
    }

    private static float calculateSpawnYaw(TeleportTarget target) {
        BlockState blockAtSpawn = target.level().getBlockState(target.anchorPos());

        // 计算朝向
        boolean isAnchor = blockAtSpawn.is(Blocks.RESPAWN_ANCHOR);
        float finalYaw;
        if (!blockAtSpawn.is(BlockTags.BEDS) && !isAnchor) {
            finalYaw = target.yaw();
        } else {
            Vec3 toCenter = Vec3.atBottomCenterOf(target.anchorPos()).subtract(target.position()).normalize();
            finalYaw = (float) Mth.wrapDegrees(
                    Mth.atan2(toCenter.z, toCenter.x) * (180F / (float) Math.PI) - 90.0F
            );
        }
        return finalYaw;
    }

    private static void preventWallClipping(ServerPlayer serverPlayer, ServerLevel targetLevel) {
        // 防卡墙
        while (!targetLevel.noCollision(serverPlayer) && serverPlayer.getY() < targetLevel.getMaxBuildHeight()) {
            serverPlayer.setPos(serverPlayer.getX(), serverPlayer.getY() + 1.0, serverPlayer.getZ());
        }
    }
}
