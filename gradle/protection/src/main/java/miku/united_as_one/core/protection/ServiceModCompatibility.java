package miku.united_as_one.core.protection;

import sun.misc.Unsafe;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.lang.module.Configuration;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.*;

public final class ServiceModCompatibility {
    public static final String JAR_NAME_MARKER = "genius_genesis";
    private ServiceModCompatibility() {}

    public static void makeMyModLoadable(Class<?> serviceClass) {
        allowModDiscovery();
        String moduleName = serviceClass.getModule().getName();
        if (moduleName == null) return; // Exploded development classes are not a named service module.
        try {
            Class<?> launcher = Class.forName("cpw.mods.modlauncher.Launcher");
            Class<?> handlerType = Class.forName("cpw.mods.modlauncher.ModuleLayerHandler");
            Object instance = lookup(launcher).findStaticVarHandle(launcher, "INSTANCE", launcher).get();
            if (instance == null) throw new IllegalStateException("ModLauncher has not been initialized");
            Object handler = lookup(launcher).findVarHandle(launcher, "moduleLayerHandler", handlerType).get(instance);
            var layers = (EnumMap<?, ?>) lookup(handlerType)
                    .findVarHandle(handlerType, "completedLayers", EnumMap.class).get(handler);
            Class<?> infoType = Class.forName("cpw.mods.modlauncher.ModuleLayerHandler$LayerInfo");
            VarHandle layerHandle = lookup(infoType).findVarHandle(infoType, "layer", ModuleLayer.class);

            Field unsafeField = Unsafe.class.getDeclaredField("theUnsafe");
            unsafeField.setAccessible(true);
            Unsafe unsafe = (Unsafe) unsafeField.get(null);
            long namesOffset = unsafe.objectFieldOffset(Configuration.class.getDeclaredField("nameToModule"));
            long modulesOffset = unsafe.objectFieldOffset(Configuration.class.getDeclaredField("modules"));
            for (Object info : layers.values()) {
                Configuration config = ((ModuleLayer) layerHandle.get(info)).configuration();
                Map<?, ?> names = (Map<?, ?>) unsafe.getObject(config, namesOffset);
                Set<?> modules = (Set<?>) unsafe.getObject(config, modulesOffset);
                if (names == null || modules == null) throw new IllegalStateException("unexpected module configuration");
                if (!names.containsKey(moduleName)) continue;
                Map<Object, Object> updatedNames = new HashMap<>(names);
                Set<Object> updatedModules = new HashSet<>(modules);
                updatedModules.remove(updatedNames.remove(moduleName));
                unsafe.putObject(config, namesOffset, updatedNames);
                unsafe.putObject(config, modulesOffset, updatedModules);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new ProtectionException("Forge service/mod coexistence is incompatible with this launcher/JVM", e);
        }
    }

    public static void allowModDiscovery() {
        try {
            Class<?> discoverer = Class.forName("net.minecraftforge.fml.loading.ModDirTransformerDiscoverer");
            List<?> found = (List<?>) lookup(discoverer).findStaticVarHandle(discoverer, "found", List.class).get();
            found.removeIf(namedPath -> {
                try {
                    Path[] paths = (Path[]) namedPath.getClass().getMethod("paths").invoke(namedPath);
                    // Match the JAR filename: matching the entire path could remove unrelated services
                    // when the parent directory itself happens to be named Genius_genesis.
                    return paths.length > 0 && paths[0].getFileName().toString().contains(JAR_NAME_MARKER);
                } catch (ReflectiveOperationException e) {
                    throw new ProtectionException("cannot inspect discovered transformation service", e);
                }
            });
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new ProtectionException("cannot re-enable the Genius Genesis JAR as a normal mod", e);
        }
    }

    private static MethodHandles.Lookup lookup(Class<?> type) throws IllegalAccessException {
        return MethodHandles.privateLookupIn(type, MethodHandles.lookup());
    }
}

