package miku.united_as_one.core;

import cpw.mods.modlauncher.api.IEnvironment;
import cpw.mods.modlauncher.api.ITransformationService;
import cpw.mods.modlauncher.api.ITransformer;

import java.util.List;
import java.util.Set;
import miku.united_as_one.core.protection.ProtectionRuntime;
import miku.united_as_one.core.protection.ServiceModCompatibility;
import org.spongepowered.asm.mixin.Mixins;

public final class GenesisTransformationService implements ITransformationService {
    static {
        if (ProtectionRuntime.isProtectedArtifact()) {
            ProtectionRuntime.classTransformer();
            ServiceModCompatibility.allowModDiscovery();
        }
    }
    public static void makeMyModLoadable() {
        ServiceModCompatibility.makeMyModLoadable(GenesisTransformationService.class);
    }
    @Override public String name() { return "genius_genesis_protection"; }
    @Override public void initialize(IEnvironment environment) {
        if (ProtectionRuntime.isProtectedArtifact()) {
            Thread thread = Thread.currentThread();
            ClassLoader previous = thread.getContextClassLoader();
            try {
                thread.setContextClassLoader(GenesisTransformationService.class.getClassLoader());
                Mixins.addConfigurations("genius_genesis.mixins.json", "genius_genesis.protection.mixins.json");
            } finally {
                thread.setContextClassLoader(previous);
            }
            makeMyModLoadable();
        }
    }
    @Override public void onLoad(IEnvironment environment, Set<String> otherServices) {
        if (ProtectionRuntime.isProtectedArtifact()) {
            ProtectionRuntime.classTransformer();
        }
    }
    @Override public List<ITransformer> transformers() {
        var transformer = ProtectionRuntime.classTransformer();
        return transformer == null ? List.of() : List.of(transformer);
    }
}
