package miku.united_as_one.genesis;

import com.mojang.logging.LogUtils;
import dev.xkmc.l2library.base.L2Registrate;
import miku.united_as_one.genesis.client.ClientSetup;
import miku.united_as_one.genesis.compat.terrablender.GenesisTerraBlender;
import miku.united_as_one.genesis.content.block.BlockRegistry;
import miku.united_as_one.genesis.content.block.workbench.MenuTypeRegistry;
import miku.united_as_one.genesis.content.effect.EffectRegistry;
import miku.united_as_one.genesis.content.entity.EntityRegistry;
import miku.united_as_one.genesis.content.fluid.FluidRegistry;
import miku.united_as_one.genesis.content.item.ItemRegistry;
import miku.united_as_one.genesis.content.recipe.RecipeSerializerRegistry;
import miku.united_as_one.genesis.content.recipe.RecipeTypeRegistry;
import miku.united_as_one.genesis.content.spell.SpellRegistry;
import miku.united_as_one.genesis.content.spell.attribute.SpellAttributesRegistry;
import miku.united_as_one.genesis.content.spell.school.SpellSchoolRegistry;
import miku.united_as_one.genesis.content.worldgen.FeatureRegistry;
import miku.united_as_one.genesis.data.config.GenesisDataConfigs;
import miku.united_as_one.genesis.datagen.DataGenerators;
import miku.united_as_one.genesis.network.GenesisNetwork;
import miku.united_as_one.genesis.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.data.loading.DatagenModLoader;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(Genesis.MOD_ID)
public class Genesis {
    public static final String MOD_ID = "genius_genesis";
    @Deprecated(forRemoval = true)
    public static final String MODID = MOD_ID;
    public static final String KEY_REMAINING_TIME = Genesis.MOD_ID + ":remaining_time";
    public static final String KEY_LIFE_TICKS = Genesis.MOD_ID + ":life_ticks";
    public static final String KEY_WEAK_TICKS = Genesis.MOD_ID + ":weak_ticks";

    public static final Logger LOGGER = LogUtils.getLogger();
    public static final L2Registrate L2_REGISTRATE = new L2Registrate(MOD_ID);

    public Genesis() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        GenesisDataConfigs.register();
        SoundRegistry.register(modBus);
        SpellAttributesRegistry.register(modBus);
        SpellSchoolRegistry.register(modBus);
        SpellRegistry.register(modBus);
        EntityRegistry.register(modBus);
        MenuTypeRegistry.register(modBus);
        EffectRegistry.register(modBus);
        GenesisParticles.register(modBus);
        RecipeTypeRegistry.register(modBus);
        RecipeSerializerRegistry.register(modBus);
        FeatureRegistry.register(modBus);
        BlockRegistry.register(modBus);
        FluidRegistry.register(modBus);
        ItemRegistry.register();
        GenesisNetwork.register();

        if (DatagenModLoader.isRunningDataGen()) modBus.addListener(DataGenerators::gather);
        modBus.addListener(Genesis::commonSetup);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientSetup.register(modBus));
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MOD_ID, path);
    }

    public static ResourceLocation rl(String path) {
        return id(path);
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Loading Genius' Genesis");
        event.enqueueWork(GenesisTerraBlender::registerBiomes);
    }
}
