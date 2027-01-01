package miku.united_as_one.genesis.client.tooltip;

import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.item.Scroll;
import miku.united_as_one.genesis.Genesis;
import miku.bai_ze_li.genesis.api.render.shader.GenesisItemShaderEffect;
import miku.bai_ze_li.genesis.api.render.shader.GenesisItemShaderRegistry;
import miku.united_as_one.genesis.client.gui.manuscript.SpellLearningBackground;
import miku.united_as_one.genesis.content.spell.school.SpellSchoolRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector4f;

@Mod.EventBusSubscriber(modid = Genesis.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ScrollTooltipEvents {
    private static final GenesisItemShaderEffect CELESTIAL_SCROLL =
            new GenesisItemShaderEffect(15, .6F, new Vector4f(.1F, .1F, .1F, 1));

    public static void registerShaderResolver() {
        GenesisItemShaderRegistry.registerResolver(stack -> {
            if (!(stack.getItem() instanceof Scroll)) return null;
            try {
                var spell = ISpellContainer.getOrCreate(stack).getSpellAtIndex(0).getSpell();
                return SpellSchoolRegistry.CELESTIAL_SOURCE.get().equals(spell.getSchoolType()) ? CELESTIAL_SCROLL : null;
            } catch (RuntimeException invalidScroll) {
                return null;
            }
        });
    }

    private ScrollTooltipEvents() {
    }

    @SubscribeEvent
    public static void onTooltipColor(RenderTooltipEvent.Color event) {
        int cosmicType = resolveCosmicType(event.getItemStack());
        if (cosmicType == 0 || !CosmicBackground.isAvailable()) {
            return;
        }

        int width = 0;
        int height = event.getComponents().size() == 1 ? -2 : 0;
        for (ClientTooltipComponent component : event.getComponents()) {
            width = Math.max(width, component.getWidth(event.getFont()));
            height += component.getHeight();
        }
        if (width <= 0 || height <= 0) {
            return;
        }

        event.setBackground(0);
        GuiGraphics graphics = event.getGraphics();
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0.0F, 0.0F, 400.0F);
            CosmicBackground.render(
                    graphics.pose(), graphics.bufferSource(), width + 3, height + 3,
                    event.getX() + width / 2.0, event.getY() + height / 2.0,
                    15728880, cosmicType);
        } finally {
            graphics.pose().popPose();
        }
    }

    private static int resolveCosmicType(ItemStack stack) {
        if (!(stack.getItem() instanceof Scroll)) {
            return 0;
        }
        try {
            ISpellContainer container = ISpellContainer.getOrCreate(stack);
            for (var slot : container.getActiveSpells()) {
                var school = slot.getSpell().getSchoolType();
                if (school.equals(SpellSchoolRegistry.CHAOS.get())) {
                    return SpellLearningBackground.CHAOS.cosmicType();
                }
                if (school.equals(SpellSchoolRegistry.CELESTIAL_SOURCE.get())) {
                    return SpellLearningBackground.CELESTIAL_SOURCE.cosmicType();
                }
            }
        } catch (RuntimeException ignored) {
            // Invalid or incomplete scroll data keeps the vanilla tooltip background.
        }
        return 0;
    }
}
