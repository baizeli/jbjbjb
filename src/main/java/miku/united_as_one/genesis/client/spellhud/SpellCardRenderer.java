package miku.united_as_one.genesis.client.spellhud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.capabilities.magic.CooldownInstance;
import io.redspace.ironsspellbooks.gui.overlays.SpellBarOverlay;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import miku.united_as_one.genesis.client.spellhud.animation.SpellCardDraw;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** These references belong to a single synchronous rendering call. */
record SpellCardRenderer(GuiGraphics graphics, List<SpellSelectionManager.SelectionOption> spells,
                         LocalPlayer player, int cardX, float centerY, int selected) implements SpellCardDraw {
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
        AbstractSpell spell = data.getSpell();
        int level = spell.getLevelFor(data.getLevel(), player);
        CooldownInstance cd = ClientMagicData.getCooldowns().getSpellCooldowns().get(spell.getSpellId());
        int total = cd == null ? spell.getSpellCooldown() : cd.getSpellCooldown();
        int remaining = cd == null ? 0 : Math.max(0, cd.getCooldownRemaining());
        List<Component> lines = new ArrayList<>();
        lines.add(spell.getDisplayName(player));
        lines.add(Component.literal((selected + 1) + " / " + spells.size()));
        lines.add(Component.translatable("gui.genius_genesis.spell_stack.level", level, spell.getMaxLevel()));
        lines.add(Component.translatable("gui.genius_genesis.spell_stack.rarity", spell.getRarity(level).getDisplayName()));
        lines.add(Component.translatable("gui.genius_genesis.spell_stack.mana", spell.getManaCost(level)));
        lines.add(Component.translatable("gui.genius_genesis.spell_stack.cooldown", seconds(remaining), seconds(total)));
        lines.add(Component.translatable("gui.genius_genesis.spell_stack.cast_time", seconds(spell.getEffectiveCastTime(level, player))));
        lines.add(Component.translatable("gui.genius_genesis.spell_stack.spell_power", String.format(Locale.ROOT, "%.2f", spell.getSpellPower(level, player))));
        lines.add(Component.translatable("gui.genius_genesis.spell_stack.recast", spell.getRecastCount(level, player)));
        lines.addAll(spell.getUniqueInfo(level, player));
        Font font = Minecraft.getInstance().font;
        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(cardX + x, centerY + y, layer);
            pose.scale(scale, scale, 1);
            for (int i = 0; i < lines.size(); i++) {
                Component line = lines.get(i);
                int color = Math.round(255 * opacity) << 24 | (i == 0 ? 0xFFF4F4 : 0xFFC8C8);
                graphics.drawString(font, line, -font.width(line), i * 10, color, true);
            }
        } finally {
            pose.popPose();
        }
    }

    private static String seconds(int ticks) {
        return String.format(Locale.ROOT, "%.2f", Math.max(0, ticks) / 20F);
    }
}
