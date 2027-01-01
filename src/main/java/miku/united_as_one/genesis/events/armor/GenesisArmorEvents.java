package miku.united_as_one.genesis.events.armor;

import io.redspace.ironsspellbooks.api.events.SpellCooldownAddedEvent;
import io.redspace.ironsspellbooks.api.events.SpellDamageEvent;
import io.redspace.ironsspellbooks.api.events.ChangeManaEvent;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.capabilities.magic.MagicManager;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.network.casting.SyncCooldownPacket;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import io.redspace.ironsspellbooks.registries.MobEffectRegistry;
import io.redspace.ironsspellbooks.setup.PacketDistributor;
import io.redspace.ironsspellbooks.util.ParticleHelper;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.armor.GenesisArmorMaterials;
import miku.united_as_one.genesis.content.item.armor.GenesisArmorItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class GenesisArmorEvents {
    private static final float MANA_PER_DURABILITY = 10.0F;
    private static final Map<UUID, Float> MANA_REPAIR_PROGRESS = new HashMap<>();
    private static boolean processingReactiveDamage;

    private GenesisArmorEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) {
            return;
        }

        var helmet = material(event.player, EquipmentSlot.HEAD);
        if (helmet == GenesisArmorMaterials.DIVINE_METAL || helmet == GenesisArmorMaterials.VIOLET_ZENITH
                || helmet == GenesisArmorMaterials.CHAOS_SPELL) {
            event.player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, false, false));
        }
    }

    @SubscribeEvent
    public static void onSpellDamage(SpellDamageEvent event) {
        var set = combatSet(event.getEntity());
        if (set == GenesisArmorMaterials.VIOLET_ZENITH) {
            event.setAmount(event.getAmount() * 0.5F);
            return;
        }

        if (set != GenesisArmorMaterials.DIVINE_METAL) {
            return;
        }

        var school = event.getSpellDamageSource().spell().getSchoolType();
        if (school == SchoolRegistry.HOLY.get()) {
            event.setAmount(event.getAmount() * 0.1F);
        } else if (school == SchoolRegistry.BLOOD.get()) {
            event.setAmount(event.getAmount() * 0.5F);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity target = event.getEntity();

        var set = combatSet(target);
        if (set == GenesisArmorMaterials.CELESTIAL_SOURCE_SPELL) {
            float maxDamage = target.getMaxHealth() * 0.7F;
            if (event.getAmount() > maxDamage) {
                event.setAmount(maxDamage);
            }
        }

        if (processingReactiveDamage || target.level().isClientSide) {
            return;
        }

        if (set == GenesisArmorMaterials.DIVINE_METAL) {
            reflectUndeadDamage(event, target);
        } else if (set == GenesisArmorMaterials.VIOLET_ZENITH) {
            reflectVioletWave(event, target);
        }
    }

    @SubscribeEvent
    public static void onLivingKnockBack(LivingKnockBackEvent event) {
        var set = combatSet(event.getEntity());
        if (set == GenesisArmorMaterials.DIVINE_METAL || set == GenesisArmorMaterials.VIOLET_ZENITH) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onSpellCooldownAdded(SpellCooldownAddedEvent.Pre event) {
        if (!(event.getEntity() instanceof ServerPlayer player)
                || material(player, EquipmentSlot.HEAD) != GenesisArmorMaterials.VIOLET_ZENITH
                || !matchesBody(player, GenesisArmorMaterials.VIOLET_ZENITH)
                || player.getRandom().nextFloat() >= 0.3F) {
            return;
        }

        event.setEffectiveCooldown(0);
        MagicData.getPlayerMagicData(player).getPlayerCooldowns().removeCooldown(event.getSpell().getSpellId());
        PacketDistributor.sendToPlayer(player, new SyncCooldownPacket(event.getSpell().getSpellId(), 0));
    }

    @SubscribeEvent
    public static void onChangeMana(ChangeManaEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().isClientSide) {
            return;
        }

        float gainedMana = event.getNewMana() - event.getOldMana();
        if (gainedMana <= 0.0F) {
            return;
        }

        float consumedMana = repairGenesisArmorFromMana(player, gainedMana);
        if (consumedMana > 0.0F) {
            event.setNewMana(Math.max(event.getOldMana(), event.getNewMana() - consumedMana));
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        MANA_REPAIR_PROGRESS.remove(event.getEntity().getUUID());
    }

    @Nullable
    private static GenesisArmorMaterials material(LivingEntity entity, EquipmentSlot slot) {
        return entity.getItemBySlot(slot).getItem() instanceof GenesisArmorItem armor ? armor.genesisMaterial() : null;
    }

    @Nullable
    private static GenesisArmorMaterials combatSet(LivingEntity entity) {
        var helmet = material(entity, EquipmentSlot.HEAD);
        if (helmet != GenesisArmorMaterials.DIVINE_METAL && helmet != GenesisArmorMaterials.VIOLET_ZENITH
                && helmet != GenesisArmorMaterials.CELESTIAL_SOURCE_SPELL) {
            return null;
        }
        return matchesBody(entity, helmet) ? helmet : null;
    }

    private static boolean matchesBody(LivingEntity entity, GenesisArmorMaterials helmet) {
        return material(entity, EquipmentSlot.CHEST) == helmet
                && material(entity, EquipmentSlot.LEGS) == helmet
                && material(entity, EquipmentSlot.FEET) == helmet;
    }

    private static float repairGenesisArmorFromMana(ServerPlayer player, float gainedMana) {
        var armor = player.getInventory().armor;
        ItemStack first = null;
        List<ItemStack> damagedArmor = null;
        int totalDamage = 0;
        for (int i = 0; i < armor.size(); i++) {
            ItemStack stack = armor.get(i);
            if (!(stack.getItem() instanceof GenesisArmorItem)) continue;
            int damage = stack.getDamageValue();
            if (damage <= 0) continue;
            totalDamage += damage;
            if (first == null) {
                first = stack;
            } else {
                if (damagedArmor == null) {
                    damagedArmor = new ArrayList<>(armor.size());
                    damagedArmor.add(first);
                }
                damagedArmor.add(stack);
            }
        }

        if (first == null) {
            MANA_REPAIR_PROGRESS.remove(player.getUUID());
            return 0.0F;
        }

        UUID playerId = player.getUUID();
        float storedMana = MANA_REPAIR_PROGRESS.getOrDefault(playerId, 0.0F);
        float neededMana = Math.max(0.0F, totalDamage * MANA_PER_DURABILITY - storedMana);
        float consumedMana = Math.min(gainedMana, neededMana);
        if (consumedMana <= 0.0F) {
            return 0.0F;
        }

        storedMana += consumedMana;
        int remaining = damagedArmor == null ? 1 : damagedArmor.size();
        while (storedMana >= MANA_PER_DURABILITY && remaining > 0) {
            // Even a single piece consumes a random draw in the original repair sequence.
            int index = player.getRandom().nextInt(remaining);
            ItemStack stack = damagedArmor == null ? first : damagedArmor.get(index);
            stack.setDamageValue(stack.getDamageValue() - 1);
            storedMana -= MANA_PER_DURABILITY;
            if (stack.getDamageValue() <= 0) {
                if (damagedArmor != null) damagedArmor.remove(index);
                remaining--;
            }
        }

        if (remaining == 0) {
            MANA_REPAIR_PROGRESS.remove(playerId);
        } else {
            MANA_REPAIR_PROGRESS.put(playerId, storedMana);
        }
        return consumedMana;
    }

    private static void reflectUndeadDamage(LivingHurtEvent event, LivingEntity target) {
        Entity attacker = event.getSource().getEntity();
        if (!(attacker instanceof LivingEntity livingAttacker)
                || livingAttacker.getMobType() != MobType.UNDEAD
                || !livingAttacker.isAlive()) {
            return;
        }

        processingReactiveDamage = true;
        try {
            livingAttacker.addEffect(new MobEffectInstance(MobEffectRegistry.GUIDING_BOLT.get(), 100, 0));
            livingAttacker.hurt(DamageSources.get(
                    target.level(),
                    SchoolRegistry.HOLY.get().getDamageType()
            ), event.getAmount());
        } finally {
            processingReactiveDamage = false;
        }
    }

    private static void reflectVioletWave(LivingHurtEvent event, LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level)) {
            return;
        }

        spawnVioletWave(level, target);

        processingReactiveDamage = true;
        try {
            for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(3.0D))) {
                if (entity == target || !entity.isAlive()) {
                    continue;
                }
                entity.hurt(target.damageSources().magic(), event.getAmount());
            }
        } finally {
            processingReactiveDamage = false;
        }
    }

    private static void spawnVioletWave(ServerLevel level, LivingEntity center) {
        double x = center.getX();
        double y = center.getBoundingBox().getCenter().y;
        double z = center.getZ();

        MagicManager.spawnParticles(level, ParticleHelper.UNSTABLE_ENDER, x, y, z,
                25, 0.0D, 0.0D, 0.0D, 0.18D, false);
        MagicManager.spawnParticles(level, new BlastwaveParticleOptions(
                        SpellRegistry.ECHOING_STRIKES_SPELL.get().getSchoolType().getTargetingColor(),
                        2.7F
                ), x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D, true);
    }
}
