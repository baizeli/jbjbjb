package miku.united_as_one.genesis.content.fluid;

import com.tterrag.registrate.util.entry.FluidEntry;
import io.redspace.ironsspellbooks.fluids.NoopFluid;
import miku.united_as_one.genesis.Genesis;
import miku.united_as_one.genesis.content.item.CreativeTabRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.common.SoundActions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class FluidRegistry {
    private static final DeferredRegister<FluidType> FLUID_TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, Genesis.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, Genesis.MOD_ID);
    public static final RegistryObject<FluidType> INNATE_INK_TYPE = FLUID_TYPES.register("innate_ink", InnateInkFluidType::new);
    public static final RegistryObject<Fluid> INNATE_INK = FLUIDS.register("innate_ink", () -> new NoopFluid(
            new ForgeFlowingFluid.Properties(INNATE_INK_TYPE, FluidRegistry.INNATE_INK, FluidRegistry.INNATE_INK)
                    .bucket(() -> Items.AIR)));

    public static final TagKey<Fluid> SOURCE_FLUID_TAG = FluidTags.create(Genesis.id("source_fluid"));
    public static final FluidEntry<ForgeFlowingFluid.Flowing> SOURCE_FLUID = fluid(
            "source_fluid", GenesisFluidType.Kind.SOURCE,
            FluidTags.WATER,
            SOURCE_FLUID_TAG);
    public static final FluidEntry<ForgeFlowingFluid.Flowing> BLACKWATER_FLUID = fluid(
            "blackwater_fluid", GenesisFluidType.Kind.BLACKWATER,
            FluidTags.WATER);
    public static final FluidEntry<ForgeFlowingFluid.Flowing> BLOOD_FLUID = fluid(
            "blood_fluid", GenesisFluidType.Kind.BLOOD,
            FluidTags.WATER);

    private FluidRegistry() {
    }

    public static void register(IEventBus bus) {
        FLUID_TYPES.register(bus);
        FLUIDS.register(bus);
    }

    @SafeVarargs
    private static FluidEntry<ForgeFlowingFluid.Flowing> fluid(
            String name,
            GenesisFluidType.Kind kind,
            TagKey<Fluid>... tags
    ) {
        ResourceLocation stillTexture = Genesis.id("block/" + name + "_still");
        ResourceLocation flowingTexture = Genesis.id("block/" + name + "_flow");
        return Genesis.L2_REGISTRATE
                .fluid(name, stillTexture, flowingTexture, (properties, still, flowing) -> new GenesisFluidType(properties, kind, still, flowing))
                .properties(properties -> properties.canConvertToSource(true)
                        .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                        .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY))
                .fluidProperties(properties -> properties
                        .levelDecreasePerBlock(1)
                        .tickRate(5)
                        .slopeFindDistance(4)
                        .explosionResistance(100.0F))
                .source(ForgeFlowingFluid.Source::new)
                .tag(tags)
                .bucket()
                .tab(CreativeTabRegistry.GENIUS_GENESIS_BLOCK)
                .build()
                .register();
    }
}
