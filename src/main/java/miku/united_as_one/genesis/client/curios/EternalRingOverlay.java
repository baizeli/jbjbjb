package miku.united_as_one.genesis.client.curios;

import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.compat.curios.GenesisCurios;
import miku.united_as_one.genesis.content.item.curios.EternalRing;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class EternalRingOverlay {
    private EternalRingOverlay() {
    }

    @SubscribeEvent
    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Pre event) {
        if (!VanillaGuiOverlay.FROSTBITE.id().equals(event.getOverlay().id())) return;
        if (GenesisCurios.has(Minecraft.getInstance().player, EternalRing::test)) {
            event.setCanceled(true);
        }
    }
}
