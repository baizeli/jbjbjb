package miku.united_as_one.genesis.content.effect.celestial_source;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.effect.EffectRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public final class FlightEvents {
    private FlightEvents() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            IFlyEffect.revoke(player);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            IFlyEffect.revoke(player);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        reconcile(event);
    }

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        reconcile(event);
    }

    private static void reconcile(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.hasEffect(EffectRegistry.I_FLY.get())) {
                IFlyEffect.grant(player);
            } else {
                IFlyEffect.revoke(player);
            }
        }
    }
}
