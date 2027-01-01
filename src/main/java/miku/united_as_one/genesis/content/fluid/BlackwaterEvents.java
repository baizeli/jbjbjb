package miku.united_as_one.genesis.content.fluid;

import miku.united_as_one.genesis.Genesis;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public final class BlackwaterEvents {
    private BlackwaterEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        var player = event.player;
        if (event.phase != TickEvent.Phase.END || player.tickCount % 10 != 0 || player.level().isClientSide) return;
        // Only a source at the player's feet deals damage. Flowing blackwater is harmless.
        if (player.level().getFluidState(player.blockPosition()).getType() == FluidRegistry.BLACKWATER_FLUID.getSource()
                && !player.hasEffect(MobEffects.WATER_BREATHING)) {
            player.hurt(player.damageSources().magic(), 4);
        }
    }
}
