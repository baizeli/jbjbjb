package miku.united_as_one.genesis.client.spellhud;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import io.redspace.ironsspellbooks.api.magic.SpellSelectionManager;
import io.redspace.ironsspellbooks.compat.Curios;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import miku.united_as_one.genesis.client.spellhud.animation.HudFrame;
import miku.united_as_one.genesis.client.spellhud.animation.SpellBookCache;
import miku.united_as_one.genesis.client.spellhud.animation.SpellBook;
import miku.united_as_one.genesis.client.spellhud.animation.SpellCardEngine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

import java.util.ArrayList;
import java.util.List;

public final class SpellCardHudOverlay {
    private static final int CARD_SIZE = 22;
    private static final int EDGE_MARGIN = 13;
    private static final SpellBookCache BOOK_CACHE = new SpellBookCache();
    public static final IGuiOverlay OVERLAY = (gui, graphics, ticks, width, height) -> render(graphics, width, height);

    private SpellCardHudOverlay() {}

    public static void render(GuiGraphics graphics, int screenWidth, int screenHeight) {
        if (!SpellCardHudClientEvents.shouldRenderReplacement()) return;
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (minecraft.options.hideGui || player == null || player.isSpectator()) {
            resetTransientState();
            return;
        }

        SpellSelectionManager manager = ClientMagicData.getSpellSelectionManager();
        List<SpellSelectionManager.SelectionOption> spells = manager.getAllSpells();
        if (spells.isEmpty()) {
            resetTransientState();
            return;
        }
        float scale = SpellCardHudState.referenceScale(minecraft.getWindow().getGuiScale());
        int width = SpellCardHudState.referenceViewport(screenWidth, scale);
        int height = SpellCardHudState.referenceViewport(screenHeight, scale);
        int selected = Mth.clamp(manager.getGlobalSelectionIndex(), 0, spells.size() - 1);
        long now = SpellCardHudClock.nowMillis();
        List<SpellBook.CardDefinition> definitions = new ArrayList<>(spells.size());
        float[] cooldowns = new float[spells.size()];
        for (int i = 0; i < spells.size(); i++) {
            var option = spells.get(i);
            var spell = option.spellData.getSpell();
            definitions.add(new SpellBook.CardDefinition(spell.getSpellId(),
                    SpellSchoolColors.colorFor(spell.getSchoolType().getId().toString()),
                    Curios.SPELLBOOK_SLOT.equals(option.slot) ? 1 : 0));
            cooldowns[i] = ClientMagicData.getCooldownPercent(spell);
        }
        SpellCardEngine engine = SpellCardHudClientEvents.effects();
        SpellBook changed = BOOK_CACHE.update(definitions);
        if (changed != null) engine.configureSpellBook(changed);
        engine.update(new HudFrame(BOOK_CACHE.generation(), now, SpellCardHudClientEvents.isEnabled(), selected,
                ClientMagicData.isCasting(), Mth.clamp(ClientMagicData.getCastCompletionPercent(), 0, 1),
                height, SpellCardHudClientEvents.animation().consumeSelectionSignal(now), cooldowns));
        if (engine.hudVisibility() <= .0001F) return;

        int cardX = SpellCardHudState.cardX(width, CARD_SIZE, EDGE_MARGIN);
        float centerY = height * .5F - CARD_SIZE * .5F;
        PoseStack pose = graphics.pose();
        graphics.enableScissor(0, 0, screenWidth, screenHeight);
        pose.pushPose();
        try {
            pose.scale(scale, scale, 1);
            pose.translate(engine.horizontalOffset(), 0, 0);
            engine.draw(new SpellCardRenderer(graphics, spells, player, cardX, centerY, selected));
        } finally {
            pose.popPose();
            graphics.disableScissor();
            RenderSystem.setShaderColor(1, 1, 1, 1);
        }
    }

    public static void resetTransientState() {
        SpellCardHudClientEvents.animation().reset();
        SpellCardHudClientEvents.effects().resetTransientState();
        BOOK_CACHE.clear();
    }

    public static void playSelectionSound(int previous, int selected, int count) {
        if (!SpellCardHudClientEvents.isEnabled() || count <= 1 || previous == selected) return;
        int direction = SpellCardAnimationState.signedDistance(selected, previous, count) < 0 ? -1 : 1;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        float variation = (minecraft.player.getRandom().nextFloat() - .5F) * .10F;
        float pitch = 1.32F + (direction < 0 ? .04F : -.02F) + variation;
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.STONE_BUTTON_CLICK_ON, pitch, .42F));
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.TRIPWIRE_CLICK_ON, pitch * 1.08F, .14F));
    }
}
