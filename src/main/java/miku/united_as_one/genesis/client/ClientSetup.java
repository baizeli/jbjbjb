package miku.united_as_one.genesis.client;

import com.tterrag.registrate.util.entry.FluidEntry;
import miku.bai_ze_li.genesis.api.render.particle.GlowCubeParticle;
import miku.united_as_one.genesis.client.gui.workbench.ArcaneWorkbenchScreen;
import miku.united_as_one.genesis.client.particle.FlyingSwallowTrail;
import miku.united_as_one.genesis.client.particle.OverlordParticle;
import miku.united_as_one.genesis.client.render.block.ArcaneCauldronRenderer;
import miku.united_as_one.genesis.client.render.cosmic.CosmicAtlas;
import miku.united_as_one.genesis.client.render.cosmic.CosmicModelLoader;
import miku.united_as_one.genesis.client.render.entity.player.PlayerShadowRenderer;
import miku.united_as_one.genesis.client.spellhud.SpellCardHudClientEvents;
import miku.united_as_one.genesis.client.tooltip.ScrollTooltipEvents;
import miku.united_as_one.genesis.content.block.BlockEntityRegistry;
import miku.united_as_one.genesis.content.block.workbench.MenuTypeRegistry;
import miku.united_as_one.genesis.content.fluid.FluidRegistry;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import miku.united_as_one.genesis.content.recipe.RecipeTypeRegistry;
import miku.united_as_one.genesis.registries.GenesisParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.RecipeBookCategories;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RegisterRecipeBookCategoriesEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import java.util.stream.Stream;

public final class ClientSetup {

    private ClientSetup() {
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(ClientSetup::clientSetup);
        modBus.addListener(ClientSetup::registerRecipeCategories);
        modBus.addListener(ClientSetup::registerGeometryLoaders);
        modBus.addListener(CosmicAtlas::onStitched);
        modBus.addListener(ClientSetup::registerBlockEntityRenderers);
        modBus.addListener(ClientSetup::registerParticleProviders);
        modBus.addListener(SpellCardHudClientEvents::registerKeyMapping);
        modBus.addListener(SpellCardHudClientEvents::registerOverlay);
        modBus.addListener(SpellCardHudClientEvents::registerReloadListener);
        MinecraftForge.EVENT_BUS.addListener(SpellCardHudClientEvents::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(SpellCardHudClientEvents::onLoggingOut);
        MinecraftForge.EVENT_BUS.addListener(AutoSwingClientEvents::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(AutoSwingClientEvents::onLogout);
        MinecraftForge.EVENT_BUS.addListener(AutoSwingClientEvents::onRenderHand);
        MinecraftForge.EVENT_BUS.addListener(AutoSwingClientEvents::onRightClickItem);
        MinecraftForge.EVENT_BUS.addListener(AutoSwingClientEvents::onRightClickBlock);
        MinecraftForge.EVENT_BUS.addListener(AutoSwingClientEvents::onEntityInteract);
        MinecraftForge.EVENT_BUS.addListener(AutoSwingClientEvents::onEntityInteractSpecific);
        MinecraftForge.EVENT_BUS.addListener(AutoSwingClientEvents::onLeftClickBlock);
        MinecraftForge.EVENT_BUS.addListener(AutoSwingClientEvents::onAttackEntity);
        MinecraftForge.EVENT_BUS.addListener(PlayerShadowRenderer::onClientLoggingOut);
        MinecraftForge.EVENT_BUS.addListener(PlayerShadowRenderer::onLevelUnload);
        MinecraftForge.EVENT_BUS.addListener(PlayerShadowRenderer::onClientTick);
        MinecraftForge.EVENT_BUS.addListener(PlayerShadowRenderer::onPlayerRenderPost);
    }

    private static void registerRecipeCategories(RegisterRecipeBookCategoriesEvent event) {
        // Custom workstations have their own recipe displays and no vanilla crafting-book page.
        event.registerRecipeCategoryFinder(RecipeTypeRegistry.ARCANE_WORKBENCH.get(), recipe -> RecipeBookCategories.UNKNOWN);
        event.registerRecipeCategoryFinder(RecipeTypeRegistry.ARCANE_CAULDRON.get(), recipe -> RecipeBookCategories.UNKNOWN);
    }

    private static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> Stream.of(
                ItemRegistry.THUNDER_LONGBOW.get(),
                ItemRegistry.FROST_LONGBOW.get(),
                ItemRegistry.WITCHCRAFT_BOW.get(),
                ItemRegistry.FLAME_BOW.get()
        ).forEach(ClientSetup::registerBowProperties));
        event.enqueueWork(() -> MenuScreens.register(MenuTypeRegistry.ARCANE_WORKBENCH.get(), ArcaneWorkbenchScreen::new));
        event.enqueueWork(ScrollTooltipEvents::registerShaderResolver);
        event.enqueueWork(ClientSetup::registerFluidRenderLayers);
    }

    private static void registerBowProperties(Item bow) {
        ItemProperties.register(bow, new ResourceLocation("pull"), (stack, level, livingEntity, seed) -> {
            if (livingEntity == null || livingEntity.getUseItem() != stack) {
                return 0.0F;
            }
            return (float) (stack.getUseDuration() - livingEntity.getUseItemRemainingTicks()) / 20.0F;
        });

        ItemProperties.register(bow, new ResourceLocation("pulling"), (stack, level, livingEntity, seed) ->
                livingEntity != null && livingEntity.isUsingItem() && livingEntity.getUseItem() == stack ? 1.0F : 0.0F);
    }

    private static void registerFluidRenderLayers() {
        RenderType renderType = RenderType.translucent();
        registerFluidRenderLayer(FluidRegistry.SOURCE_FLUID, renderType);
        registerFluidRenderLayer(FluidRegistry.BLACKWATER_FLUID, renderType);
        registerFluidRenderLayer(FluidRegistry.BLOOD_FLUID, renderType);
    }

    private static void registerFluidRenderLayer(FluidEntry<? extends ForgeFlowingFluid> fluid, RenderType renderType) {
        ItemBlockRenderTypes.setRenderLayer(fluid.getSource(), renderType);
        fluid.getBlock().ifPresent(block -> ItemBlockRenderTypes.setRenderLayer(block, renderType));
    }

    private static void registerGeometryLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register("cosmic", CosmicModelLoader.INSTANCE);
    }

    private static void registerBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(BlockEntityRegistry.ARCANE_CAULDRON.get(), ArcaneCauldronRenderer::new);
    }

    private static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpecial(GenesisParticles.FLYING_SWALLOW_TRAIL.get(), new FlyingSwallowTrail());
        Minecraft.getInstance().particleEngine.register(GenesisParticles.GLOW_CUBE.get(), GlowCubeParticle.Provider::new);
        Minecraft.getInstance().particleEngine.register(GenesisParticles.OVERLORD_PARTICLE.get(), OverlordParticle.Provider::new);
    }
}
