package miku.united_as_one.genesis.content.item.weapon;

import miku.united_as_one.genesis.Genesis;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public final class FlyingSwallowEvents {
    private FlyingSwallowEvents() {
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (event.getEntity() instanceof Player player
                && player.level().getGameTime() < player.getPersistentData().getLong(FlyingSwallowThroughWillow.FALL_IMMUNITY)) {
            event.setCanceled(true);
        }
    }
}
