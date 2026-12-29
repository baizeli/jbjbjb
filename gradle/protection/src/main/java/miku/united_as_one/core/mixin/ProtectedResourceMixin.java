package miku.united_as_one.core.mixin;

import miku.united_as_one.core.protection.NativeTextureResources;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.io.IOException;
import java.io.InputStream;

/** Enabled only by the manifest of an explicitly protected artifact. */
@Mixin(Resource.class)
public abstract class ProtectedResourceMixin {
    @Inject(method = "open()Ljava/io/InputStream;", at = @At("RETURN"), cancellable = true)
    private void geniusProtection$open(CallbackInfoReturnable<InputStream> callback) throws IOException {
        callback.setReturnValue(NativeTextureResources.open(callback.getReturnValue()));
    }
}
