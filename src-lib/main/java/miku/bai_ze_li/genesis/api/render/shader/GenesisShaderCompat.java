package miku.bai_ze_li.genesis.api.render.shader;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;

public final class GenesisShaderCompat {
    public static final boolean IRIS_SETUP = FMLEnvironment.dist == Dist.CLIENT && ModList.get().isLoaded("oculus");
    private static final ShaderFrameState FRAME = new ShaderFrameState(IRIS_SETUP,
            () -> Oculus.enabled(), () -> Oculus.packInUse());

    private GenesisShaderCompat() {}

    public static void beginFrame(boolean renderLevel) {
        FRAME.begin(renderLevel);
    }

    public static void endFrame() {
        FRAME.end();
    }

    public static boolean shouldDeferWorldEffects() {
        return FRAME.active();
    }

    /** Called by a consumer that will draw the Lib effects after the world pass. */
    public static void markDeferredWorldPass() {
        FRAME.markDeferredPass();
    }

    public static boolean hasDeferredWorldPass() {
        return FRAME.hasDeferredPass();
    }

    // Keep all optional types out of the class loaded by servers and non-Oculus clients.
    private static final class Oculus {
        static boolean enabled() {
            var config = net.irisshaders.iris.Iris.getIrisConfig();
            return config != null && config.areShadersEnabled();
        }

        static boolean packInUse() {
            return net.irisshaders.iris.api.v0.IrisApi.getInstance().isShaderPackInUse();
        }
    }
}
