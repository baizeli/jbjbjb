package miku.bai_ze_li.genesis.api.render.tooltip;

import miku.bai_ze_li.genesis.GenesisLib;
import miku.bai_ze_li.genesis.api.annotation.GenesisTooltipParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.LevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GenesisLib.MODID, value = Dist.CLIENT)
public final class TooltipParticleHandler {
    private record Style(TooltipParticleSystem.ParticleConfig particles, int rate) {}

    private static final ClassValue<Style> STYLES = new ClassValue<>() {
        @Override
        protected Style computeValue(Class<?> type) {
            var annotation = type.getAnnotation(GenesisTooltipParticles.class);
            if (annotation == null) return null;
            return new Style(GenesisTooltipParticlePresets.create(annotation.preset()), Math.max(1, annotation.spawnRate()));
        }
    };

    private static int ticks;
    private static Item lastSpawned;
    private static long lastFrame = System.nanoTime();

    private TooltipParticleHandler() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase == TickEvent.Phase.END) {
            ticks++;
            lastSpawned = null;
        }
    }

    // Listen only to Pre. The base event also receives Color for this same tooltip.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderTooltip(RenderTooltipEvent.Pre event) {
        var stack = event.getItemStack();
        var item = stack.getItem();
        var style = STYLES.get(item.getClass());
        TooltipParticleSystem.ParticleConfig config;
        boolean spawn;
        if (style != null) {
            config = style.particles;
            spawn = ticks % style.rate == 0;
        } else if (item instanceof ITooltipParticleItem custom) {
            config = custom.getParticleConfig();
            if (config == null) return;
            spawn = ticks % Math.max(1, custom.getParticleSpawnRate()) == 0 && custom.shouldSpawnParticles(stack);
        } else {
            return;
        }
        // A tooltip can render many times before the next client tick.
        if (spawn && item != lastSpawned) {
            lastSpawned = item;
            TooltipParticleSystem.getInstance().spawnParticlesInTooltip(0, 0, event.getScreenWidth(), event.getScreenHeight(), config);
        }
        draw(event.getGraphics());
    }

    @SubscribeEvent
    public static void onRenderGameOverlay(RenderGuiOverlayEvent.Post event) {
        if (event.getOverlay() == VanillaGuiOverlay.HOTBAR.type() && Minecraft.getInstance().screen == null) {
            draw(event.getGuiGraphics());
        }
    }

    private static void draw(GuiGraphics graphics) {
        var particles = TooltipParticleSystem.getInstance();
        long now = System.nanoTime();
        float elapsed = Math.min((now - lastFrame) * 1.0e-9F, 0.05F);
        lastFrame = now;
        if (particles.isEmpty()) return;
        particles.update(elapsed);
        particles.render(graphics, 1);
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            TooltipParticleSystem.getInstance().clear();
            ticks = 0;
            lastSpawned = null;
            lastFrame = System.nanoTime();
        }
    }
}
