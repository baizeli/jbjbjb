package miku.bai_ze_li.genesis.api.render.effect.slash;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import miku.bai_ze_li.genesis.api.render.shader.GenesisRenderType;
import miku.bai_ze_li.genesis.api.render.shader.GenesisShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.Random;

public class SlashEffect {
    private static final float RADIUS = 1.0F;
    private static final int LIFETIME = 18;
    private static final int SEGMENTS = 20;
    private static final Random RANDOM = new Random();
    private static final Section[] ARC = buildArc();

    private int age = 0;
    private final Vec3 center;
    private final float yaw;
    private final float pitch;
    private final float slashTilt;
    private final boolean leftToRight;
    private final float glowR;
    private final float glowG;
    private final float glowB;
    private final float coreR;
    private final float coreG;
    private final float coreB;
    private final int color;

    public SlashEffect(Vec3 center, float yaw, float pitch) {
        this(center, yaw, pitch, 0xFF4AA6FF);
    }

    public SlashEffect(Vec3 center, float yaw, float pitch, int argbColor) {
        this.center = center;
        this.color = argbColor;
        this.yaw = yaw;
        this.pitch = pitch;
        this.leftToRight = RANDOM.nextBoolean();
        float baseTilt = 15.0F + RANDOM.nextFloat() * 45.0F;
        this.slashTilt = leftToRight ? -baseTilt : baseTilt;

        float r = ((argbColor >> 16) & 0xFF) / 255.0F;
        float g = ((argbColor >> 8) & 0xFF) / 255.0F;
        float b = (argbColor & 0xFF) / 255.0F;
        this.glowR = r;
        this.glowG = g;
        this.glowB = b;
        this.coreR = Mth.clamp(1.2F + r * 1.3F, 0.0F, 3.0F);
        this.coreG = Mth.clamp(1.2F + g * 1.3F, 0.0F, 3.0F);
        this.coreB = Mth.clamp(1.2F + b * 1.3F, 0.0F, 3.0F);
    }

    public void tick() {
        age++;
    }

    public boolean isFinished() {
        return age >= LIFETIME;
    }

    boolean sharesUniforms(SlashEffect other, boolean usesTime) {
        return color == other.color && (!usesTime || age == other.age);
    }

    public void render(PoseStack poseStack, MultiBufferSource buffer, float partialTick) {
        // The stage selects immediate or deferred rendering before it submits the batch.
        if (isFinished()) {
            return;
        }

        float exactAge = age + partialTick;
        float progress = exactAge / (float) LIFETIME;
        if (progress >= 1.0F) {
            return;
        }

        float alpha = smoothStep(0.0F, 0.18F, progress) * (1.0F - smoothStep(0.62F, 1.0F, progress));
        if (alpha <= 0.01F) {
            return;
        }

        float cleaveProgress = cleaveChannel(exactAge);
        ShaderInstance ribbonShader = GenesisShaders.getRibbonShader();
        GenesisShaders.setTime(ribbonShader, exactAge);
        GenesisShaders.setSlashColors(ribbonShader, glowR, glowG, glowB, coreR, coreG, coreB);
        VertexConsumer vc = buffer.getBuffer(GenesisRenderType.ribbon);

        Vec3 camPos = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        poseStack.pushPose();
        try {
            poseStack.translate(center.x - camPos.x, center.y - camPos.y, center.z - camPos.z);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - yaw));
            poseStack.mulPose(Axis.XP.rotationDegrees(-pitch));
            poseStack.mulPose(Axis.ZP.rotationDegrees(slashTilt));
            poseStack.scale(4.8F, 1.05F, 1.0F);
            drawRibbon(vc, poseStack.last().pose(), cleaveProgress, leftToRight ? 1.0F : 0.0F, alpha);
        } finally {
            poseStack.popPose();
        }
    }

    // POSITION_COLOR_TEX packs each color component into one unsigned byte.
    // The shader applies the 1.14 overshoot after unpacking this normalized value.
    static float cleaveChannel(float exactAge) {
        return smoothStep(0.0F, 7.0F, exactAge);
    }

    static void drawRibbon(VertexConsumer vc, Matrix4f matrix, float r, float g, float alpha) {
        Section a = ARC[0];
        for (int i = 1; i <= SEGMENTS; i++) {
            Section b = ARC[i];
            emitVertex(vc, matrix, a.leftX, a.leftY, a.u, 0, r, g, alpha);
            emitVertex(vc, matrix, b.leftX, b.leftY, b.u, 0, r, g, alpha);
            emitVertex(vc, matrix, b.rightX, b.rightY, b.u, 1, r, g, alpha);
            emitVertex(vc, matrix, a.leftX, a.leftY, a.u, 0, r, g, alpha);
            emitVertex(vc, matrix, b.rightX, b.rightY, b.u, 1, r, g, alpha);
            emitVertex(vc, matrix, a.rightX, a.rightY, a.u, 1, r, g, alpha);
            a = b;
        }
    }

    private record Section(float leftX, float leftY, float rightX, float rightY, float u) {}

    private static Section[] buildArc() {
        Section[] sections = new Section[SEGMENTS + 1];
        for (int i = 0; i <= SEGMENTS; i++) {
            float t = i / (float) SEGMENTS;
            float x = Mth.lerp(t, -RADIUS, RADIUS);
            float y = arcY(t);
            float prevT = Math.max(0.0F, t - 1.0F / SEGMENTS);
            float nextT = Math.min(1.0F, t + 1.0F / SEGMENTS);
            float prevX = Mth.lerp(prevT, -RADIUS, RADIUS);
            float nextX = Mth.lerp(nextT, -RADIUS, RADIUS);
            float prevY = arcY(prevT);
            float nextY = arcY(nextT);
            float dx = nextX - prevX;
            float dy = nextY - prevY;
            float invLen = Mth.invSqrt(dx * dx + dy * dy);
            float normalX = -dy * invLen;
            float normalY = dx * invLen;
            float taper = Mth.sin(t * Mth.PI);
            float halfWidth = (0.10F + 0.90F * (float) Math.pow(taper, 0.55F)) * 0.42F;
            float leftX = x + normalX * halfWidth;
            float leftY = y + normalY * halfWidth;
            float rightX = x - normalX * halfWidth;
            float rightY = y - normalY * halfWidth;

            sections[i] = new Section(leftX, leftY, rightX, rightY, t);
        }
        return sections;
    }

    private static float arcY(float t) {
        return Mth.sin((t - 0.5F) * Mth.PI) * 0.23F + Mth.sin(t * Mth.PI) * 0.08F;
    }

    private static void emitVertex(VertexConsumer vc, Matrix4f matrix, float x, float y, float u, float v, float r, float g, float alpha) {
        vc.vertex(matrix, x, y, 0.0F).color(r, g, 1.0F, alpha).uv(u, v).endVertex();
    }

    private static float smoothStep(float edge0, float edge1, float value) {
        float t = Mth.clamp((value - edge0) / (edge1 - edge0), 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }
}
