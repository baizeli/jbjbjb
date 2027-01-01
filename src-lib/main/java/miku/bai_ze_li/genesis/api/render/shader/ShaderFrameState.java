package miku.bai_ze_li.genesis.api.render.shader;

import java.util.function.BooleanSupplier;

/** Render-thread state. All effects in one frame must agree on which pass draws them. */
final class ShaderFrameState {
    private final boolean installed;
    private final BooleanSupplier enabled;
    private final BooleanSupplier packInUse;
    private boolean inFrame;
    private boolean active;
    private boolean deferredPass;

    ShaderFrameState(boolean installed, BooleanSupplier enabled, BooleanSupplier packInUse) {
        this.installed = installed;
        this.enabled = enabled;
        this.packInUse = packInUse;
    }

    void begin(boolean renderLevel) {
        deferredPass = false;
        active = renderLevel && probe();
        inFrame = true;
    }

    void end() {
        inFrame = false;
        deferredPass = false;
    }

    boolean active() {
        return inFrame ? active : probe();
    }

    void markDeferredPass() {
        deferredPass = inFrame && active;
    }

    boolean hasDeferredPass() {
        return deferredPass;
    }

    private boolean probe() {
        try {
            return installed && enabled.getAsBoolean() && packInUse.getAsBoolean();
        } catch (LinkageError | RuntimeException unavailable) {
            // The optional renderer may be reloading. Retry on the next frame.
            return false;
        }
    }
}
