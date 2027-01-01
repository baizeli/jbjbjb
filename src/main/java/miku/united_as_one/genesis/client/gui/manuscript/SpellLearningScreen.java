package miku.united_as_one.genesis.client.gui.manuscript;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.redspace.ironsspellbooks.IronsSpellbooks;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import io.redspace.ironsspellbooks.registries.SoundRegistry;
import io.redspace.ironsspellbooks.render.RenderHelper;
import miku.united_as_one.genesis.client.tooltip.CosmicBackground;
import miku.united_as_one.genesis.content.item.spell.ManuscriptItem;
import miku.united_as_one.genesis.network.GenesisNetwork;
import miku.united_as_one.genesis.network.packet.LearnSpellPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import org.jetbrains.annotations.NotNull;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public final class SpellLearningScreen extends Screen {
    private static final String RESEARCH = "textures/gui/eldritch_research_screen/";
    private static final ResourceLocation WINDOW = ResourceLocation.fromNamespaceAndPath(IronsSpellbooks.MODID, RESEARCH + "window.png");
    private static final ResourceLocation FRAME = ResourceLocation.fromNamespaceAndPath(IronsSpellbooks.MODID, RESEARCH + "spell_frame.png");
    private static final int WIDTH = 252, HEIGHT = 256;
    private static final int INNER_X = 9, INNER_Y = 18, INNER_WIDTH = 234, INNER_HEIGHT = 229;
    private static final Component LEARNED = Component.translatable("ui.irons_spellbooks.research_already_learned")
            .withStyle(ChatFormatting.DARK_AQUA);

    private final ManuscriptItem manuscript;
    private final InteractionHand hand;
    private final SpellLearningBackground background;
    private final LearningHold hold = new LearningHold();
    private final List<Node> nodes = new ArrayList<>();
    private int left, top, pressedButton;
    private int tooltipSlot = -1;
    private List<FormattedCharSequence> tooltip;
    private boolean tooltipLearned;

    private SpellLearningScreen(ManuscriptItem manuscript, InteractionHand hand) {
        super(manuscript.getDescription());
        this.hand = hand;
        this.manuscript = manuscript;
        this.background = switch (manuscript.kind()) {
            case CHAOS -> SpellLearningBackground.CHAOS;
            case CELESTIAL_SOURCE -> SpellLearningBackground.CELESTIAL_SOURCE;
        };
    }

    public static void open(ManuscriptItem manuscript, InteractionHand hand) {
        Minecraft.getInstance().setScreen(new SpellLearningScreen(manuscript, hand));
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        nodes.clear();
        hold.stop();
        tooltipSlot = -1;
        float step = Mth.TWO_PI / 6, radius = 35, circumference = 0, angle = .5F;
        var school = manuscript.kind().school();
        Node last = null;
        for (AbstractSpell spell : SpellRegistry.getEnabledSpells()) {
            if (!school.equals(spell.getSchoolType())) continue;
            if (circumference > radius * Mth.TWO_PI) {
                radius += 40;
                step = 35 / radius;
                angle -= step;
                circumference = 0;
            }
            angle += step;
            int x = left + WIDTH / 2 - 8 + (int) (radius * Mth.cos(angle));
            int y = top + HEIGHT / 2 - 8 + (int) (radius * Mth.sin(angle));
            last = new Node(spell, x, y, last);
            nodes.add(last);
            circumference += radius * step * 1.1F;
        }
        refreshLearned();
    }

    private void refreshLearned() {
        if (minecraft == null || minecraft.player == null) return;
        var data = ClientMagicData.getSyncedSpellData(minecraft.player);
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            node.learned = data.isSpellLearned(node.spell);
        }
    }

    @Override
    public void tick() {
        super.tick();
        refreshLearned();
        if (hold.slot() < 0) return;
        Node node = nodes.get(hold.slot());
        if (minecraft == null || minecraft.player == null || node.learned
                || !minecraft.player.getItemInHand(hand).is(manuscript)) {
            hold.stop();
            return;
        }
        if (hold.tick()) {
            GenesisNetwork.CHANNEL.sendToServer(new LearnSpellPacket(hand, node.spell.getSpellId()));
        } else if (minecraft.player.tickCount % 2 == 0) {
            float pitch = Mth.lerp(hold.progress(), .5F, 1.5F);
            minecraft.player.playNotifySound(SoundEvents.SOUL_ESCAPE, SoundSource.MASTER, 1, pitch);
            minecraft.player.playNotifySound(SoundRegistry.UI_TICK.get(), SoundSource.MASTER, 1, pitch);
        }
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.fillGradient(0, 0, width, height, -1072689136, -804253680);
        if (minecraft == null || minecraft.player == null) return;
        int x = left + INNER_X, y = top + INNER_Y;
        drawBackground(graphics, x, y);
        graphics.enableScissor(x, y, x + INNER_WIDTH, y + INNER_HEIGHT);
        try {
            drawConnections(graphics, minecraft.player.tickCount + partialTick);
            for (int i = 0; i < nodes.size(); i++) {
                Node node = nodes.get(i);
                graphics.blit(node.spell.getSpellIconResource(), node.x, node.y, 0, 0, 16, 16, 16, 16);
                if (i == hold.slot()) {
                    graphics.fill(node.x, node.y, node.x + Mth.ceil(16 * hold.progress()), node.y + 16, 0x7FF441FF);
                }
                graphics.blit(FRAME, node.x - 8, node.y - 8, node.learned ? 32 : 0, 0, 32, 32, 64, 32);
            }
        } finally {
            graphics.disableScissor();
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(WINDOW, left, top, 0, 0, WIDTH, HEIGHT);
        int slot = hovered(mouseX, mouseY);
        if (slot >= 0) graphics.renderTooltip(font, tooltip(slot), mouseX, mouseY);
    }

    private List<FormattedCharSequence> tooltip(int slot) {
        Node node = nodes.get(slot);
        if (slot == tooltipSlot && tooltipLearned == node.learned) return tooltip;
        tooltipSlot = slot;
        tooltipLearned = node.learned;
        tooltip = new ArrayList<>();
        var name = node.spell.getDisplayName(null).withStyle(node.learned ? ChatFormatting.DARK_AQUA : ChatFormatting.RED)
                .withStyle(ChatFormatting.UNDERLINE);
        tooltip.add(name.getVisualOrderText());
        String guide = node.spell.getComponentId() + ".guide";
        if (I18n.exists(guide)) {
            tooltip.addAll(font.split(Component.translatable(guide).withStyle(ChatFormatting.GRAY), 180));
        }
        tooltip.add(FormattedCharSequence.EMPTY);
        tooltip.add((node.learned ? LEARNED : Component.translatable("ui.genius_genesis.research_warning", title)
                .withStyle(ChatFormatting.RED)).getVisualOrderText());
        return tooltip;
    }

    private void drawConnections(GuiGraphics graphics, float ticks) {
        if (nodes.size() < 2) return;
        float pulse = Mth.sin(ticks * .1F);
        float glow = pulse * pulse * .8F + .2F;
        VertexConsumer out = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f matrix = graphics.pose().last().pose();
        for (int i = 1; i < nodes.size(); i++) {
            Node from = nodes.get(i - 1), to = nodes.get(i);
            endpoint(out, matrix, from, to.ox, to.oy, glow);
            endpoint(out, matrix, to, to.ox, to.oy, glow);
            endpoint(out, matrix, to, -to.ox, -to.oy, glow);
            endpoint(out, matrix, from, -to.ox, -to.oy, glow);
        }
        graphics.flush();
    }

    private void endpoint(VertexConsumer out, Matrix4f matrix, Node node, float dx, float dy, float glow) {
        float x = node.x + 8 + dx, y = node.y + 8 + dy;
        int u = (int) (x - left), v = (int) (y - top);
        float fadeX = Mth.clamp(Math.min(u, WIDTH - u) / 40F, 0, 1);
        float fadeY = Mth.clamp(Math.min(v, HEIGHT - v) / 40F, 0, 1);
        float lit = node.learned ? glow : 0;
        out.vertex(matrix, x, y, 0).color((135 + lit * 109) / 255, (154 - lit * 89) / 255,
                (174 + lit * 81) / 255, Mth.sqrt(fadeX * fadeY) * .5F).endVertex();
    }

    private void drawBackground(GuiGraphics graphics, int x, int y) {
        if (CosmicBackground.isAvailable()) {
            CosmicBackground.render(graphics.pose(), graphics.bufferSource(), INNER_WIDTH, INNER_HEIGHT,
                    x + INNER_WIDTH * .5, y + INNER_HEIGHT * .5, 15728880, background.cosmicType());
            return;
        }
        float alpha = (Mth.sin(minecraft.player.tickCount * .02F) + 1) * .25F + .15F;
        var quad = RenderHelper.quadBuilder().vertex(x, y + INNER_HEIGHT).vertex(x + INNER_WIDTH, y + INNER_HEIGHT)
                .vertex(x + INNER_WIDTH, y).vertex(x, y).color(0, 0, 0, alpha);
        quad.build(graphics, RenderType.endPortal());
        quad.build(graphics, RenderType.guiOverlay());
    }

    private int hovered(double x, double y) {
        if (x < left + INNER_X || x >= left + INNER_X + INNER_WIDTH
                || y < top + INNER_Y || y >= top + INNER_Y + INNER_HEIGHT) return -1;
        for (int i = 0; i < nodes.size(); i++) {
            Node node = nodes.get(i);
            if (x >= node.x - 2 && x < node.x + 18 && y >= node.y - 2 && y < node.y + 18) return i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int slot = hovered(mouseX, mouseY);
        if (slot >= 0 && !nodes.get(slot).learned && minecraft != null && minecraft.player != null
                && minecraft.player.getItemInHand(hand).is(manuscript)) {
            hold.start(slot);
            pressedButton = button;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == pressedButton && hold.slot() >= 0) {
            hold.stop();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (minecraft != null && minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode))) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static final class Node {
        final AbstractSpell spell;
        final int x, y;
        final float ox, oy;
        boolean learned;

        Node(AbstractSpell spell, int x, int y, Node last) {
            this.spell = spell;
            this.x = x;
            this.y = y;
            float dx = last == null ? 0 : x - last.x, dy = last == null ? 0 : y - last.y;
            float length = Mth.sqrt(dx * dx + dy * dy);
            ox = length == 0 ? 0 : -dy / length * 1.5F;
            oy = length == 0 ? 0 : dx / length * 1.5F;
        }
    }
}
