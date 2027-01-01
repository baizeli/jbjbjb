package miku.united_as_one.genesis.content.fluid;

import miku.united_as_one.genesis.client.fluid.GenesisFluidExtension;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidType;

import java.util.function.Consumer;

public final class GenesisFluidType extends FluidType {
    public enum Kind {
        SOURCE, BLACKWATER, BLOOD
    }

    private final Kind kind;
    private final ResourceLocation still;
    private final ResourceLocation flowing;

    GenesisFluidType(Properties properties, Kind kind, ResourceLocation still, ResourceLocation flowing) {
        super(properties);
        this.kind = kind;
        this.still = still;
        this.flowing = flowing;
    }

    public Kind kind() {
        return kind;
    }

    public ResourceLocation still() {
        return still;
    }

    public ResourceLocation flowing() {
        return flowing;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
        // Forge calls this from super(), before these fields have been assigned.
        consumer.accept(new GenesisFluidExtension(this));
    }
}
