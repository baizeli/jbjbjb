package miku.united_as_one.genesis.compat.curios;

import miku.united_as_one.genesis.Genesis;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID)
public final class CurioCacheEvents {
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void changed(CurioChangeEvent event) {
        GenesisCurios.invalidate(event.getEntity());
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.Clone event) {
        GenesisCurios.invalidate(event.getOriginal());
        GenesisCurios.invalidate(event.getEntity());
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        // The original level owns this entry even if the player has already changed dimensions.
        if (event.getEntity() instanceof LivingEntity living) {
            GenesisCurios.invalidate(event.getLevel(), living);
        }
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof Level level) GenesisCurios.unload(level);
    }

    private CurioCacheEvents() {
    }
}
