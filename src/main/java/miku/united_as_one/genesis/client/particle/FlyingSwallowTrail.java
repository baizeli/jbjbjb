package miku.united_as_one.genesis.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import org.jetbrains.annotations.Nullable;

/** A count-zero vanilla particle packet carries the six-block displacement as its velocity. */
public final class FlyingSwallowTrail implements ParticleProvider<SimpleParticleType> {
    private static final int STEPS = 600;

    @Override
    public @Nullable Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                             double dx, double dy, double dz) {
        double lengthSqr = dx * dx + dy * dy + dz * dz;
        if (!(lengthSqr > 0 && lengthSqr <= 36.01)) return null;
        for (int i = 0; i <= STEPS; i++) {
            double t = (double) i / STEPS;
            level.addParticle(ParticleTypes.CLOUD, x + dx * t, y + dy * t, z + dz * t, 0, 0, 0);
        }
        return null;
    }
}
