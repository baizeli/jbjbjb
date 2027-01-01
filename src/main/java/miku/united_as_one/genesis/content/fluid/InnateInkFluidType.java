package miku.united_as_one.genesis.content.fluid;

import miku.united_as_one.genesis.client.fluid.GenesisFluidExtension;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidType;

import java.util.function.Consumer;

public final class InnateInkFluidType extends FluidType {
    public InnateInkFluidType() { super(Properties.create()); }

    @Override
    public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
        consumer.accept(GenesisFluidExtension.innateInk());
    }
}
