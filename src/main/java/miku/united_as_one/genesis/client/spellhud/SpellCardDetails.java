package miku.united_as_one.genesis.client.spellhud;

import com.mojang.blaze3d.vertex.PoseStack;
import io.redspace.ironsspellbooks.api.spells.SpellData;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.Arrays;
import java.util.Locale;

/** The player's effective stats and spell-specific text may change between ticks. */
final class SpellCardDetails {
    private static final int FIXED_ROWS = 9;
    private static final int ROW_HEIGHT = 10;
    private FormattedCharSequence[] lines = new FormattedCharSequence[16];
    private int[] widths = new int[lines.length];
    private int rows, maxWidth;
    private int playerId, tick, generation, selected, baseLevel, remaining, total;
    private String powerText;
    private float power;

    void clear() {
        Arrays.fill(lines, null);
        rows = 0;
        powerText = null;
    }

    void draw(GuiGraphics graphics, SpellData data, LocalPlayer player, int bookGeneration, int slot,
              int count, float right, float top, float scale, float opacity, int layer,
              int height, float referenceScale) {
        Font font = Minecraft.getInstance().font;
        var cd = ClientMagicData.getCooldowns().getSpellCooldowns().get(data.getSpell().getSpellId());
        int timeLeft = cd == null ? 0 : Math.max(0, cd.getCooldownRemaining());
        int duration = cd == null ? data.getSpell().getSpellCooldown() : cd.getSpellCooldown();
        if (rows == 0 || generation != bookGeneration || slot != selected || tick != player.tickCount
                || playerId != player.getId() || baseLevel != data.getLevel()
                || remaining != timeLeft || total != duration) {
            tick = player.tickCount;
            playerId = player.getId();
            generation = bookGeneration;
            selected = slot;
            baseLevel = data.getLevel();
            remaining = timeLeft;
            total = duration;
            refresh(font, data, player, count);
        }

        SpellDetailLayout layout = SpellDetailLayout.fit(right, top, scale, maxWidth + 1,
                rows * ROW_HEIGHT, height, referenceScale);
        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(layout.right(), layout.top(), layer);
            pose.scale(layout.scale(), layout.scale(), 1);
            int alpha = Math.round(255 * opacity) << 24;
            for (int i = 0; i < rows; i++) {
                int color = alpha | (i == 0 ? 0xFFF4F4 : 0xFFC8C8);
                graphics.drawString(font, lines[i], -widths[i], i * ROW_HEIGHT, color, true);
            }
        } finally {
            pose.popPose();
        }
    }

    private void refresh(Font font, SpellData data, LocalPlayer player, int count) {
        var spell = data.getSpell();
        int level = spell.getLevelFor(baseLevel, player);
        var extra = spell.getUniqueInfo(level, player);
        int size = FIXED_ROWS + extra.size();
        if (lines.length < size) {
            lines = new FormattedCharSequence[size];
            widths = new int[size];
        } else if (size < rows) {
            Arrays.fill(lines, size, rows, null);
        }
        float currentPower = spell.getSpellPower(level, player);
        if (powerText == null || Float.compare(currentPower, power) != 0) {
            power = currentPower;
            powerText = String.format(Locale.ROOT, "%.2f", power);
        }
        maxWidth = rows = 0;
        add(font, spell.getDisplayName(player));
        add(font, Component.literal((selected + 1) + " / " + count));
        add(font, Component.translatable("gui.genius_genesis.spell_stack.level", level, spell.getMaxLevel()));
        add(font, Component.translatable("gui.genius_genesis.spell_stack.rarity", spell.getRarity(level).getDisplayName()));
        add(font, Component.translatable("gui.genius_genesis.spell_stack.mana", spell.getManaCost(level)));
        add(font, Component.translatable("gui.genius_genesis.spell_stack.cooldown", seconds(remaining), seconds(total)));
        add(font, Component.translatable("gui.genius_genesis.spell_stack.cast_time", seconds(spell.getEffectiveCastTime(level, player))));
        add(font, Component.translatable("gui.genius_genesis.spell_stack.spell_power", powerText));
        add(font, Component.translatable("gui.genius_genesis.spell_stack.recast", spell.getRecastCount(level, player)));
        for (int i = 0; i < extra.size(); i++) add(font, extra.get(i));
    }

    private void add(Font font, Component line) {
        FormattedCharSequence text = line.getVisualOrderText();
        lines[rows] = text;
        widths[rows] = font.width(text);
        maxWidth = Math.max(maxWidth, widths[rows++]);
    }

    static String seconds(int ticks) {
        ticks = Math.max(0, ticks);
        int fraction = ticks % 20 * 5;
        return ticks / 20 + (fraction < 10 ? ".0" : ".") + fraction;
    }
}
