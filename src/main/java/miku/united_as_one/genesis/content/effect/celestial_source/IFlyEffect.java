package miku.united_as_one.genesis.content.effect.celestial_source;

import miku.united_as_one.genesis.Genesis;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.jetbrains.annotations.NotNull;

public final class IFlyEffect extends MobEffect {
    private static final String GRANTED_FLIGHT = Genesis.MOD_ID + ".i_fly_granted_flight";

    public IFlyEffect() {
        super(MobEffectCategory.BENEFICIAL, 0x00FF00);
    }

    @Override
    public void addAttributeModifiers(@NotNull LivingEntity entity, @NotNull AttributeMap attributes, int amplifier) {
        super.addAttributeModifiers(entity, attributes, amplifier);
        if (entity instanceof ServerPlayer player) {
            grant(player);
        }
    }

    @Override
    public void removeAttributeModifiers(@NotNull LivingEntity entity, @NotNull AttributeMap attributes, int amplifier) {
        super.removeAttributeModifiers(entity, attributes, amplifier);
        // Refreshing an existing effect also rebuilds its attribute modifiers.
        if (entity instanceof ServerPlayer player && !player.hasEffect(this)) {
            revoke(player);
        }
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(@NotNull LivingEntity entity, int amplifier) {
        // Changing game mode can reset abilities while the effect is active.
        if (entity instanceof ServerPlayer player && player.isAlive()) {
            grant(player);
        }
    }

    static void grant(ServerPlayer player) {
        var abilities = player.getAbilities();
        if (!abilities.mayfly) {
            abilities.mayfly = true;
            player.getPersistentData().putBoolean(GRANTED_FLIGHT, true);
            player.onUpdateAbilities();
        }
    }

    static void revoke(ServerPlayer player) {
        var data = player.getPersistentData();
        if (!data.getBoolean(GRANTED_FLIGHT)) {
            return;
        }
        data.remove(GRANTED_FLIGHT);
        var abilities = player.getAbilities();
        if (!player.isCreative() && !player.isSpectator() && (abilities.flying || abilities.mayfly)) {
            abilities.flying = false;
            abilities.mayfly = false;
            player.onUpdateAbilities();
        }
    }
}
