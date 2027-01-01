package miku.united_as_one.genesis.content.particle;

import miku.united_as_one.genesis.Genesis;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class GenesisParticles {
    private static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, Genesis.MOD_ID);

    public static final RegistryObject<SimpleParticleType> GLOW_CUBE =
            PARTICLE_TYPES.register("glow_cube", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> OVERLORD_PARTICLE =
            PARTICLE_TYPES.register("overlord_particle", () -> new SimpleParticleType(false));

    public static final RegistryObject<SimpleParticleType> FLYING_SWALLOW_TRAIL =
            PARTICLE_TYPES.register("flying_swallow_trail", () -> new SimpleParticleType(true));

    private GenesisParticles() {
    }

    public static void register(IEventBus modBus) {
        PARTICLE_TYPES.register(modBus);
    }
}
