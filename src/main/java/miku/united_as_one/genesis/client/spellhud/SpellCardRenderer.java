package miku.united_as_one.genesis.client.spellhud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.gui.overlays.SpellBarOverlay;
import miku.united_as_one.genesis.client.spellhud.animation.SpellCardDraw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;

import java.util.List;

/** These references belong to a single synchronous rendering call. */
record SpellCardRenderer(GuiGraphics graphics, List<SpellSelectionManager.SelectionOption> spells,
                         LocalPlayer player, int cardX, float centerY, int selected,
                         SpellCardDetails details, int generation, int height, float referenceScale)
        implements SpellCardDraw {
    @Override
    public void card(int layer, int index, Part part, int frameKind, float x, float y,
                     float scale, float opacity, int color) {
        SpellData data = spells.get(index).spellData;
        if (opacity <= .001F || data == null || data == SpellData.EMPTY) return;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(cardX + x + 11, centerY + y + 11, layer);
            pose.scale(scale, scale, 1);
            pose.translate(-11, -11, 0);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            if (part == Part.BORDER) {
                tint(color, opacity);
                graphics.blit(SpellBarOverlay.TEXTURE, 0, 0, 0, 84, 22, 22);
            } else {
                RenderSystem.setShaderColor(1, 1, 1, opacity);
                graphics.blit(SpellBarOverlay.TEXTURE, 0, 0, 66, 84, 22, 22);
                if (part == Part.BACKGROUND)
                    graphics.blit(SpellBarOverlay.TEXTURE, 0, 0, frameKind == 1 ? 22 : 132, 84, 22, 22);
                graphics.blit(data.getSpell().getSpellIconResource(), 3, 3, 0, 0, 16, 16, 16, 16);
            }
        } finally {
            pose.popPose();
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    @Override
    public void rect(int layer, Effect effect, float x, float y, float width, float height,
                     float rotation, int color) {
        if ((color >>> 24) == 0 || width <= 0 || height <= 0) return;
        int w = Math.max(1, Math.round(width)), h = Math.max(1, Math.round(height));
        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(cardX + x, centerY + y, layer);
            if (rotation != 0) pose.mulPose(Axis.ZP.rotationDegrees(rotation));
            graphics.fill(-w / 2, -h / 2, w - w / 2, h - h / 2, color);
        } finally {
            pose.popPose();
        }
    }

    @Override
    public void afterimage(int layer, int index, float x, float y, float scale, int color) {
        SpellData data = spells.get(index).spellData;
        if ((color >>> 24) == 0 || data == null || data == SpellData.EMPTY) return;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(cardX + x, centerY + y, layer);
            pose.scale(scale, scale, 1);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            tint(color, (color >>> 24) / 255F);
            graphics.blit(SpellBarOverlay.TEXTURE, 0, 0, 66, 84, 22, 22);
            graphics.blit(data.getSpell().getSpellIconResource(), 3, 3, 0, 0, 16, 16, 16, 16);
        } finally {
            pose.popPose();
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    private static void tint(int color, float alpha) {
        RenderSystem.setShaderColor((color >> 16 & 255) / 255F, (color >> 8 & 255) / 255F,
                (color & 255) / 255F, alpha);
    }

    @Override
    public void arrow(int layer, int direction, float x, float y, int color) {
        String symbol = direction > 0 ? "▲" : "▼";
        Font font = Minecraft.getInstance().font;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(0, 0, layer);
            graphics.drawString(font, symbol, Math.round(cardX + x - font.width(symbol) - 3),
                    Math.round(centerY + y), color, true);
        } finally {
            pose.popPose();
        }
    }

    @Override
    public void info(int layer, float x, float y, float scale, float opacity) {
        SpellData data = spells.get(selected).spellData;
        if (data == null || data == SpellData.EMPTY) return;
        details.draw(graphics, data, player, generation, selected, spells.size(), cardX + x, centerY + y,
                scale, opacity, layer, height, referenceScale);
    }
}
