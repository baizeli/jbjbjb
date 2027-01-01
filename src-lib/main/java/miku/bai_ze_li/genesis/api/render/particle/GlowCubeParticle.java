package miku.bai_ze_li.genesis.api.render.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import miku.bai_ze_li.genesis.api.render.shader.GenesisShaderCompat;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class GlowCubeParticle extends Particle {
    // Index bits 0, 1 and 2 choose the positive X, Y and Z faces, respectively.
    private static final byte[] CORNERS = {
            4, 5, 7, 6,  1, 0, 2, 3,
            5, 1, 3, 7,  0, 4, 6, 2,
            2, 6, 7, 3,  4, 0, 1, 5
    };
    private final float cubeSize;

    protected GlowCubeParticle(ClientLevel level, double x, double y, double z, double red, double green, double blue) {
        super(level, x, y, z);
        this.lifetime = 44 + this.random.nextInt(24);
        this.friction = 0.9F;
        this.gravity = 0.06F;
        this.hasPhysics = true;
        this.alpha = 1.0F;
        this.cubeSize = 0.08F + this.random.nextFloat() * 0.1F;

        this.rCol = Mth.clamp((float) red, 0.0F, 1.0F);
        this.gCol = Mth.clamp((float) green, 0.0F, 1.0F);
        this.bCol = Mth.clamp((float) blue, 0.0F, 1.0F);
        if (this.rCol + this.gCol + this.bCol <= 0.001F) {
            this.rCol = 1.0F;
            this.gCol = 1.0F;
            this.bCol = 1.0F;
        }

        double angle = this.random.nextDouble() * Math.PI * 2.0D;
        double horizontalSpeed = 0.08D + this.random.nextDouble() * 0.18D;
        this.xd = Math.cos(angle) * horizontalSpeed;
        this.yd = 0.14D + this.random.nextDouble() * 0.2D;
        this.zd = Math.sin(angle) * horizontalSpeed;
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        if (this.age++ >= this.lifetime) {
            remove();
            return;
        }

        float progress = (float) this.age / (float) this.lifetime;
        if (progress > 0.68F) {
            this.alpha = 1.0F - (progress - 0.68F) / 0.32F;
        }

        this.xd *= this.friction;
        this.yd = (this.yd - this.gravity) * this.friction;
        this.zd *= this.friction;
        move(this.xd, this.yd, this.zd);

        if (this.onGround) {
            this.xd *= 0.35D;
            this.zd *= 0.35D;
            this.yd = 0.0D;
        }

        if (this.alpha <= 0.001F) {
            remove();
        }
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTicks) {
        if (GenesisShaderCompat.hasDeferredWorldPass()) {
            return;
        }
        renderDeferred(buffer, camera, partialTicks);
    }

    public void renderDeferred(VertexConsumer buffer, Camera camera, float partialTicks) {
        Vec3 cameraPos = camera.getPosition();
        float x = (float) (Mth.lerp(partialTicks, this.xo, this.x) - (float) cameraPos.x);
        float y = (float) (Mth.lerp(partialTicks, this.yo, this.y) - (float) cameraPos.y);
        float z = (float) (Mth.lerp(partialTicks, this.zo, this.z) - (float) cameraPos.z);
        renderCube(buffer, x, y, z, cubeSize, rCol, gCol, bCol, alpha);
    }

    static void renderCube(VertexConsumer buffer, float x, float y, float z, float size,
                           float red, float green, float blue, float alpha) {
        float half = size * 0.5F;
        float x0 = x - half, x1 = x + half;
        float y0 = y - half, y1 = y + half;
        float z0 = z - half, z1 = z + half;
        for (byte corner : CORNERS) {
            buffer.vertex((corner & 1) == 0 ? x0 : x1,
                            (corner & 2) == 0 ? y0 : y1,
                            (corner & 4) == 0 ? z0 : z1)
                    .color(red, green, blue, alpha).endVertex();
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return GlowParticleRenderTypes.GLOW_CUBE;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        public Provider(SpriteSet sprites) {
        }

        @Nullable
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double red, double green, double blue) {
            return new GlowCubeParticle(level, x, y, z, red, green, blue);
        }
    }
}
