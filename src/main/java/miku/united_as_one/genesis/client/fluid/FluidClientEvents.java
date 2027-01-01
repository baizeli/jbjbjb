package miku.united_as_one.genesis.client.fluid;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.fluid.GenesisFluidType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, value = Dist.CLIENT)
public final class FluidClientEvents {
    private FluidClientEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var player = event.player;
        var level = player.level();
        if (!level.isClientSide || !(player.getEyeInFluidType() instanceof GenesisFluidType fluid)
                || !player.isAlive()) return;

        // Two independent 10% trials per tick, with one fluid lookup and a single roll.
        int roll = level.random.nextInt(100);
        if (roll >= 19) return;
        var particle = switch (fluid.kind()) {
            case SOURCE -> ParticleTypes.BUBBLE;
            case BLACKWATER -> ParticleTypes.SQUID_INK;
            case BLOOD -> ParticleTypes.DAMAGE_INDICATOR;
        };
        for (int i = 0; i < (roll == 0 ? 2 : 1); i++) {
            level.addParticle(particle, player.getX() + level.random.nextDouble() - 0.5,
                    player.getEyeY() + level.random.nextDouble() * 0.5,
                    player.getZ() + level.random.nextDouble() - 0.5, 0, 0, 0);
        }
    }
}
