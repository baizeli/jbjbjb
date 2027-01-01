package miku.united_as_one.genesis.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.redspace.ironsspellbooks.gui.overlays.ScreenTooltipOverlay;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.block.cauldron.ArcaneCauldronBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidStack;
import org.joml.Matrix4f;
import org.joml.Vector2i;

import java.util.ArrayList;
import java.util.List;

public class ArcaneCauldronRenderer implements BlockEntityRenderer<ArcaneCauldronBlockEntity> {
    private final ItemRenderer itemRenderer;

    public ArcaneCauldronRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ArcaneCauldronBlockEntity cauldron, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Level level = cauldron.getLevel();
        if (level == null) return;
        float fluidOffset = cauldron.fluidHeight();
        boolean boiling = cauldron.isBoiling();
        if (boiling) renderFluid(cauldron, poseStack, bufferSource, packedLight, fluidOffset);
        if (!cauldron.isEmpty()) {
            float time = boiling ? level.getGameTime() + partialTick : 15.0F;
            int light = LevelRenderer.getLightColor(level, cauldron.getBlockPos());
            int seed = (int) cauldron.getBlockPos().asLong();
            for (int i = 0; i < cauldron.getContainerSize(); i++) {
                ItemStack stack = cauldron.getItem(i);
                if (stack.isEmpty()) continue;
                int offset = i * 587;
                boolean even = (offset & 1) == 0;
                float scale = 1 + offset % 88 * 0.001F;
                float x = floatingPosition((time + offset) * (even ? 0.0075F : 0.025F * scale));
                float z = floatingPosition((time + offset + 4356) * (even ? 0.025F : 0.0075F * scale));
                float rotation = (time + i * 213) / (i + 1) * 1.5F;
                poseStack.pushPose();
                try {
                    poseStack.translate(x, fluidOffset + i * 0.01F, z);
                    poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
                    poseStack.mulPose(Axis.XP.rotationDegrees(90));
                    poseStack.scale(0.4F, 0.4F, 0.4F);
                    itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, packedOverlay,
                            poseStack, bufferSource, level, seed);
                } finally {
                    poseStack.popPose();
                }
            }
        }
        renderLookTooltip(cauldron);
    }

    private static float floatingPosition(float phase) {
        return Mth.lerp((Math.abs(phase % 2 - 1) + 1) / 2, -0.2F, 0.75F);
    }

    private void renderFluid(ArcaneCauldronBlockEntity cauldron, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, float fluidOffset) {
        Matrix4f pose = poseStack.last().pose();
        float totalFluid = cauldron.getFluidAmount();
        float runningFluid = totalFluid;
        float yOffset = 0.0F;
        float padding = 1.0F / 16.0F;
        int blockLight = packedLight >> 4 & 15;
        var spriteAtlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);

        for (int layer = 0; layer < cauldron.layerCount(); layer++) {
            FluidStack fluid = cauldron.layer(layer);
            int luminosity = Math.max(blockLight, fluid.getFluid().getFluidType().getLightLevel(fluid));
            int fluidLight = packedLight & 0xF00000 | luminosity << 4;
            IClientFluidTypeExtensions clientFluid = IClientFluidTypeExtensions.of(fluid.getFluid());
            TextureAtlasSprite texture = spriteAtlas.apply(clientFluid.getStillTexture(fluid.getFluid().defaultFluidState(), cauldron.getLevel(), cauldron.getBlockPos()));
            VertexConsumer consumer = texture.wrap(bufferSource.getBuffer(RenderType.translucent()));
            int color = clientFluid.getTintColor(fluid) & clientFluid.getTintColor(
                    fluid.getFluid().defaultFluidState(), cauldron.getLevel(), cauldron.getBlockPos());
            float red = (color >> 16 & 255) / 255.0F;
            float green = (color >> 8 & 255) / 255.0F;
            float blue = (color & 255) / 255.0F;
            float opacity = runningFluid / totalFluid;
            runningFluid -= fluid.getAmount();

            consumer.vertex(pose, 1 - padding, fluidOffset + yOffset, padding).color(red, green, blue, opacity).uv(1 - padding, padding).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(fluidLight).normal(0, 1, 0).endVertex();
            consumer.vertex(pose, padding, fluidOffset + yOffset, padding).color(red, green, blue, opacity).uv(padding, padding).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(fluidLight).normal(0, 1, 0).endVertex();
            consumer.vertex(pose, padding, fluidOffset + yOffset, 1 - padding).color(red, green, blue, opacity).uv(padding, 1 - padding).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(fluidLight).normal(0, 1, 0).endVertex();
            consumer.vertex(pose, 1 - padding, fluidOffset + yOffset, 1 - padding).color(red, green, blue, opacity).uv(1 - padding, 1 - padding).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(fluidLight).normal(0, 1, 0).endVertex();
            yOffset += 0.001F;
        }
    }

    private void renderLookTooltip(ArcaneCauldronBlockEntity cauldron) {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.isCrouching()) {
            return;
        }

        if (Math.abs(player.getX() - cauldron.getBlockPos().getX()) >= 5
                || Math.abs(player.getY() - cauldron.getBlockPos().getY()) >= 5
                || Math.abs(player.getZ() - cauldron.getBlockPos().getZ()) >= 5) {
            return;
        }

        if (!(Minecraft.getInstance().hitResult instanceof BlockHitResult hit)
                || !hit.getBlockPos().equals(cauldron.getBlockPos())) {
            return;
        }

        List<Component> text = new ArrayList<>();
        text.add(Component.translatable("block." + Genesis.MOD_ID + ".arcane_cauldron").withStyle(ChatFormatting.UNDERLINE, ChatFormatting.WHITE));
        if (cauldron.layerCount() == 0) {
            text.add(Component.translatable("ui.irons_spellbooks.empty").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        } else {
            for (int i = cauldron.layerCount() - 1; i >= 0; i--) {
                FluidStack fluid = cauldron.layer(i);
                var name = fluid.getFluid().getFluidType().getDescription(fluid).copy().withStyle(ChatFormatting.DARK_AQUA);
                text.add(Component.literal("  ").append(name).append(": ")
                        .append(Component.literal(fluid.getAmount() + " mB").withStyle(ChatFormatting.GOLD)));
            }
        }
        ScreenTooltipOverlay.renderTooltip(text, (screenWidth, screenHeight, mouseX, mouseY, tooltipWidth, tooltipHeight) -> new Vector2i(screenWidth / 2 + 30, screenHeight / 2 - tooltipHeight / 2));
    }
}
