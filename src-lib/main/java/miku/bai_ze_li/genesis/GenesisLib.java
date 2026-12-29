package miku.bai_ze_li.genesis;

import com.mojang.logging.LogUtils;
import miku.bai_ze_li.genesis.api.events.SlashEffectEvents;
import miku.bai_ze_li.genesis.internal.GenesisBootstrap;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;

@Mod(GenesisLib.MODID)
public final class GenesisLib {
    private static final boolean IRIS_Setup = ModList.get().isLoaded("oculus");

    private static MethodHandle GET_CONFIG;
    private static MethodHandle ARE_SHADERS_ENABLED;
    private static MethodHandle GET_API_INSTANCE;
    private static MethodHandle IS_SHADER_PACK_IN_USE;
    private static boolean wasInit;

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
        if (!IRIS_Setup) {
            return false;
        }

        try {
            if (!wasInit) { // TODO: 可能有bug，记得验证边界情况
                wasInit = true;
                Class<?> irisConfigClass = Class.forName("net.irisshaders.iris.config.IrisConfig");
                Class<?> irisClass = Class.forName("net.irisshaders.iris.Iris");
                Class<?> irisApiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");

                MethodHandles.Lookup lookup = MethodHandles.publicLookup();

                GET_CONFIG = lookup.unreflect(irisClass.getMethod("getIrisConfig"));
                ARE_SHADERS_ENABLED = lookup.unreflect(irisConfigClass.getMethod("areShadersEnabled"));
                GET_API_INSTANCE = lookup.unreflect(irisApiClass.getMethod("getInstance"));
                IS_SHADER_PACK_IN_USE = lookup.unreflect(irisApiClass.getMethod("isShaderPackInUse"));
            }

            if (!(boolean)ARE_SHADERS_ENABLED.invoke(GET_CONFIG.invoke())) {
                return false;
            }
            return (boolean) IS_SHADER_PACK_IN_USE.invoke(GET_API_INSTANCE.invoke());
        } catch (Throwable ignored) {
            return false;
        }
    }
}
