package miku.united_as_one.genesis.content.block.cauldron;

import io.redspace.ironsspellbooks.api.backwards_compat.FluidHelper;
import io.redspace.ironsspellbooks.util.ModTags;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.Arrays;
import java.util.List;

/** Four ordered layers with one shared capacity. Only executed operations can change their order. */
final class CauldronFluids implements IFluidHandler {
    static final int CAPACITY = 1000;
    private final FluidStack[] layers = new FluidStack[ArcaneCauldronRecipe.MAX_FLUIDS];
    private final Runnable changed;
    private int size;
    private int total;

    CauldronFluids(Runnable changed) {
        this.changed = changed;
    }

    int size() {
        return size;
    }

    int amount() {
        return total;
    }

    @Override
    public int getTanks() {
        return layers.length;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return tank >= 0 && tank < size ? layers[tank] : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return tank >= 0 && tank < layers.length ? CAPACITY : 0;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return tank >= 0 && tank < layers.length && !stack.isEmpty()
                && !stack.getFluid().is(ModTags.CAULDRON_FLUID_DISALLOW);
    }

    private int find(FluidStack resource) {
        for (int i = 0; i < size; i++) {
            if (FluidHelper.isSameFluidSameComponents(layers[i], resource)) return i;
        }
        return -1;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (total >= CAPACITY || !isFluidValid(0, resource)) return 0;
        int index = find(resource);
        if (index < 0 && size == layers.length) return 0;
        int amount = Math.min(resource.getAmount(), CAPACITY - total);
        if (action.execute()) {
            add(index, resource, amount);
            changed.run();
        }
        return amount;
    }

    private void add(int index, FluidStack resource, int amount) {
        if (index < 0) layers[size++] = FluidHelper.copyWithAmount(resource, amount);
        else layers[index].grow(amount);
        total += amount;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return resource.isEmpty() ? FluidStack.EMPTY : drain(find(resource), resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        return drain(size - 1, maxDrain, action);
    }

    private FluidStack drain(int index, int requested, FluidAction action) {
        if (index < 0 || requested <= 0) return FluidStack.EMPTY;
        int amount = Math.min(requested, layers[index].getAmount());
        FluidStack result = FluidHelper.copyWithAmount(layers[index], amount);
        if (action.execute()) {
            remove(index, amount);
            changed.run();
        }
        return result;
    }

    private void remove(int index, int amount) {
        total -= amount;
        if (amount < layers[index].getAmount()) {
            layers[index].shrink(amount);
        } else {
            int following = --size - index;
            if (following > 0) System.arraycopy(layers, index + 1, layers, index, following);
            layers[size] = null;
        }
    }

    // Recipes combine duplicate fluid requirements at load time. Crafting notifies once after items and fluid.
    boolean containsAll(List<FluidStack> required) {
        for (int i = 0; i < required.size(); i++) {
            FluidStack fluid = required.get(i);
            int index = find(fluid);
            if (index < 0 || layers[index].getAmount() < fluid.getAmount()) return false;
        }
        return true;
    }

    void consume(List<FluidStack> required) {
        for (int i = 0; i < required.size(); i++) {
            FluidStack fluid = required.get(i);
            remove(find(fluid), fluid.getAmount());
        }
    }

    void reset() {
        Arrays.fill(layers, null);
        size = 0;
        total = 0;
    }

    void save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (int i = 0; i < size; i++) list.add(layers[i].writeToNBT(new CompoundTag()));
        tag.put("Fluids", list);
    }

    void load(CompoundTag tag) {
        reset();
        ListTag list = tag.getList("Fluids", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && total < CAPACITY; i++) {
            FluidStack fluid = FluidStack.loadFluidStackFromNBT(list.getCompound(i));
            if (fluid.isEmpty()) continue;
            int index = find(fluid);
            if (index < 0 && size == layers.length) continue;
            add(index, fluid, Math.min(fluid.getAmount(), CAPACITY - total));
        }
    }
}
