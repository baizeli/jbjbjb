package miku.bai_ze_li.genesis;

import com.mojang.logging.LogUtils;
import miku.bai_ze_li.genesis.api.events.SlashEffectEvents;
import miku.bai_ze_li.genesis.api.render.shader.GenesisShaderCompat;
import miku.bai_ze_li.genesis.internal.GenesisBootstrap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(GenesisLib.MODID)
public final class GenesisLib {
    public static final String MODID = "genesis_api";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GenesisLib() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::commonSetup);

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> GenesisLib::registerClientEvents);
    }

    private static void registerClientEvents() {
        MinecraftForge.EVENT_BUS.addListener(SlashEffectEvents::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(SlashEffectEvents::onRenderLevelStage);
        MinecraftForge.EVENT_BUS.addListener(SlashEffectEvents::onLevelUnload);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        GenesisBootstrap.init();
    }

    public static boolean shouldDeferWorldEffects() {
        return GenesisShaderCompat.shouldDeferWorldEffects();
    }
}
