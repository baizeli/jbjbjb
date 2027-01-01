package miku.united_as_one.genesis.client.network;

import miku.united_as_one.genesis.network.packet.MeteorGlowCubePacket;
import net.minecraft.util.RandomSource;

final class MeteorCubeBurst {
    private static final int[] COLORS = {
            0xFF1E1E, 0xFF8C00, 0xFFE600, 0x20FF40, 0x00E5FF, 0x245CFF, 0xB020FF, 0xFF22C8
    };

    private MeteorCubeBurst() {}

    static void emit(MeteorGlowCubePacket packet, Sink sink) {
        RandomSource random = RandomSource.create(packet.seed());
        for (int i = 0; i < packet.count(); i++) {
            int color = COLORS[random.nextInt(COLORS.length)];
            sink.add(packet.x() + (random.nextDouble() - 0.5D) * 0.65D,
                    packet.y() + random.nextDouble() * 0.5D,
                    packet.z() + (random.nextDouble() - 0.5D) * 0.65D,
                    (color >> 16 & 255) / 255.0F, (color >> 8 & 255) / 255.0F, (color & 255) / 255.0F);
        }
    }

    @FunctionalInterface
    interface Sink {
        void add(double x, double y, double z, float red, float green, float blue);
    }
}
