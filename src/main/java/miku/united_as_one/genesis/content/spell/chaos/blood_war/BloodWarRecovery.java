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
    private static final String DAMAGE_CLEANER = Genesis.MOD_ID + ":damage_cleaner";
    private static final String SPELL_POWER_CLEANER = Genesis.MOD_ID + ":spell_power_cleaner";

    private static final UUID DAMAGE_CLEANER_UUID = UUID.fromString("093bc6f5-60ed-4c0e-9ffb-dcc654248270");
    private static final UUID SPELL_POWER_CLEANER_UUID = UUID.fromString("cd0e2cd9-2ba1-4bcb-ae3d-d7690bf3e495");

    static void recover(ServerPlayer player) {
        applyWeakness(player);
        TeleportTarget target = resolveSafeSpawn(player);
        teleportEntityTo(player, target, calculateSpawnYaw(target));
        preventWallClipping(player, target.level());
    }

    private static void applyWeakness(LivingEntity living) {
        // 应用虚弱效果
        AttributeInstance attackDamageInstance = living.getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeInstance spellPowerInstance = living.getAttribute(AttributeRegistry.SPELL_POWER.get());

        if (attackDamageInstance == null || spellPowerInstance == null)
            return;

        // 清空原有修饰符
        attackDamageInstance.removeModifiers();
        spellPowerInstance.removeModifiers();

        // 将攻击力设为0
        attackDamageInstance.addPermanentModifier(
                new AttributeModifier(DAMAGE_CLEANER_UUID, DAMAGE_CLEANER,
                        -1, AttributeModifier.Operation.MULTIPLY_TOTAL)
        );

        // 将法术能效设为0
        spellPowerInstance.addPermanentModifier(
                new AttributeModifier(SPELL_POWER_CLEANER_UUID, SPELL_POWER_CLEANER,
                        -1, AttributeModifier.Operation.MULTIPLY_TOTAL)
        );
    }

    static void removeWeakness(LivingEntity living) {
        AttributeInstance attackDamageInstance = living.getAttribute(Attributes.ATTACK_DAMAGE);
        AttributeInstance spellPowerInstance = living.getAttribute(AttributeRegistry.SPELL_POWER.get());

        if (attackDamageInstance == null || spellPowerInstance == null)
            return;

        // 移除用于虚弱的属性修饰符
        attackDamageInstance.removeModifier(DAMAGE_CLEANER_UUID);
        spellPowerInstance.removeModifier(SPELL_POWER_CLEANER_UUID);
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
