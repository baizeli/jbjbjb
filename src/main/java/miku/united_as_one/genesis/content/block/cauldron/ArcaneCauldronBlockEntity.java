package miku.united_as_one.genesis.content.block.cauldron;

import miku.united_as_one.genesis.content.block.BlockEntityRegistry;
import miku.united_as_one.genesis.content.particle.GenesisParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

import static io.redspace.ironsspellbooks.registries.ItemRegistry.ARCANE_ESSENCE;

public class ArcaneCauldronBlockEntity extends BlockEntity implements WorldlyContainer {
    public static final int INPUT_SIZE = ArcaneCauldronRecipe.MAX_INGREDIENTS;
    public static final int COOK_TIME = 100;
    private static final int[] SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};
    private static final int CRAFT_EVENT = 1;
    private static final int[] COLORS = {0xFF4FD8, 0x7CFF6B, 0x51E8FF, 0xFFE45C, 0xB66CFF, 0xFF6A3D, 0xFFFFFF};

    private final NonNullList<ItemStack> items = NonNullList.withSize(INPUT_SIZE, ItemStack.EMPTY);
    private final CauldronFluids fluids = new CauldronFluids(this::setChanged);
    private final int[] cookTimes = new int[INPUT_SIZE];
    private int occupied;
    private int pending;
    private boolean heating;
    private LazyOptional<IFluidHandler> fluidHandler;
    private LazyOptional<IItemHandler> inputHandler;
    private LazyOptional<IItemHandler> outputHandler;
    private LazyOptional<IItemHandler> unsidedHandler;

    public ArcaneCauldronBlockEntity(BlockPos pos, BlockState state) {
        super(BlockEntityRegistry.ARCANE_CAULDRON.get(), pos, state);
        createHandlers();
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ArcaneCauldronBlockEntity cauldron) {
        if (cauldron.pending == 0) return;
        boolean boiling = cauldron.isBoiling();
        if (!boiling && !cauldron.heating) return;
        cauldron.heating = boiling;
        int completed = 0;
        for (int mask = cauldron.pending; mask != 0; mask &= mask - 1) {
            int slot = Integer.numberOfTrailingZeros(mask);
            if (!boiling) cauldron.cookTimes[slot] = 0;
            else if (++cauldron.cookTimes[slot] == COOK_TIME) completed |= 1 << slot;
        }
        // Progress belongs to the save file. Clients only need visible item and fluid changes.
        level.blockEntityChanged(pos);
        if (completed != 0) {
            cauldron.pending &= ~completed;
            level.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.7F, 1.2F);
        }
    }

    public static void clientTick(Level level, BlockPos pos, BlockState state, ArcaneCauldronBlockEntity cauldron) {
        if (!cauldron.isBoiling()) return;
        level.addParticle(ParticleTypes.BUBBLE_POP, pos.getX() + Mth.randomBetween(level.random, 0.2F, 0.8F),
                pos.getY() + cauldron.fluidHeight(), pos.getZ() + Mth.randomBetween(level.random, 0.2F, 0.8F), 0, 0, 0);
    }

    InteractionResult handleUse(Level level, Player player, InteractionHand hand) {
        if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
        ItemStack held = player.getItemInHand(hand);
        if (held.is(ARCANE_ESSENCE.get())) {
            var match = findRecipe(held);
            if (match != null) {
                craft(server, player, held, match);
                return InteractionResult.SUCCESS;
            }
        } else if (!held.isEmpty()) {
            if (CauldronContainers.interact(server, worldPosition, fluids, player, hand)) return InteractionResult.SUCCESS;
            if (isValidInput(held)) {
                int slot = Integer.numberOfTrailingZeros(~occupied);
                if (slot < INPUT_SIZE) {
                    setItem(slot, held.copyWithCount(1));
                    if (!player.getAbilities().instabuild) held.shrink(1);
                }
                return InteractionResult.SUCCESS;
            }
        }
        if (occupied != 0 && hand == InteractionHand.MAIN_HAND && (held.isEmpty() || player.isCrouching())) {
            ItemStack taken = removeItem(Integer.numberOfTrailingZeros(occupied), 1);
            if (held.isEmpty()) player.setItemInHand(hand, taken);
            else player.getInventory().placeItemBackInInventory(taken);
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.CONSUME;
    }

    public boolean isValidInput(ItemStack stack) {
        return level != null && !stack.isEmpty() && !stack.is(ARCANE_ESSENCE.get())
                && CauldronRecipes.get(level).accepts(stack);
    }

    public boolean canCraftWith(ItemStack catalyst) {
        return findRecipe(catalyst) != null;
    }

    private @Nullable CauldronRecipes.Match findRecipe(ItemStack catalyst) {
        if (level == null || occupied == 0 || pending != 0 || !catalyst.is(ARCANE_ESSENCE.get())) return null;
        return CauldronRecipes.get(level).find(items, occupied, fluids, catalyst);
    }

    private void craft(ServerLevel level, Player player, ItemStack essence, CauldronRecipes.Match match) {
        ArcaneCauldronRecipe recipe = match.recipe();
        ItemStack result = recipe.getResultItem(level.registryAccess());
        if (!player.getAbilities().instabuild) essence.shrink(recipe.getEssenceCost());
        recipe.consumeFluids(fluids);
        for (int mask = occupied; mask != 0; mask &= mask - 1) {
            int slot = Integer.numberOfTrailingZeros(mask);
            ItemStack stack = items.get(slot);
            stack.shrink(1);
            if (slot == match.slot() && !stack.isEmpty()) player.getInventory().placeItemBackInInventory(stack);
            replace(slot, stack.isEmpty() ? ItemStack.EMPTY : stack);
        }
        replace(match.slot(), result);
        setChanged();
        level.blockEvent(worldPosition, getBlockState().getBlock(), CRAFT_EVENT, level.random.nextInt(256));
        level.playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1, 1);
    }

    @Override
    public boolean triggerEvent(int id, int seed) {
        if (id != CRAFT_EVENT) return super.triggerEvent(id, seed);
        if (level != null && level.isClientSide) {
            RandomSource random = RandomSource.create(seed);
            for (int i = 0; i < 24; i++) {
                int color = COLORS[random.nextInt(COLORS.length)];
                level.addParticle(GenesisParticles.GLOW_CUBE.get(),
                        worldPosition.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.35,
                        worldPosition.getY() + 0.95 + random.nextDouble() * 0.15,
                        worldPosition.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.35,
                        (color >> 16 & 255) / 255.0, (color >> 8 & 255) / 255.0, (color & 255) / 255.0);
            }
        }
        return true;
    }

    public boolean isBoiling() {
        return fluids.amount() > 0;
    }

    public int getFluidAmount() {
        return fluids.amount();
    }

    public float fluidHeight() {
        return Mth.lerp(fluids.amount() / (float) CauldronFluids.CAPACITY, 0.25F, 0.9F);
    }

    public int layerCount() {
        return fluids.size();
    }

    /** Read-only view, as with IFluidHandler.getFluidInTank. */
    public FluidStack layer(int index) {
        return fluids.getFluidInTank(index);
    }

    private void createHandlers() {
        fluidHandler = LazyOptional.of(() -> fluids);
        inputHandler = LazyOptional.of(() -> new SidedInvWrapper(this, Direction.UP));
        outputHandler = LazyOptional.of(() -> new SidedInvWrapper(this, Direction.DOWN));
        unsidedHandler = LazyOptional.of(() -> new SidedInvWrapper(this, null));
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, @Nullable Direction side) {
        if (!isRemoved() && cap == ForgeCapabilities.FLUID_HANDLER) return fluidHandler.cast();
        if (!isRemoved() && cap == ForgeCapabilities.ITEM_HANDLER) {
            if (side == null) return unsidedHandler.cast();
            return side == Direction.DOWN ? outputHandler.cast() : inputHandler.cast();
        }
        return super.getCapability(cap, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        fluidHandler.invalidate();
        inputHandler.invalidate();
        outputHandler.invalidate();
        unsidedHandler.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        createHandlers();
    }

    @Override
    public int[] getSlotsForFace(Direction side) {
        return SLOTS;
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return index >= 0 && index < INPUT_SIZE && items.get(index).isEmpty() && isValidInput(stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction side) {
        return side != Direction.DOWN && canPlaceItem(index, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction side) {
        return side == null || side == Direction.DOWN;
    }

    @Override
    public int getContainerSize() {
        return INPUT_SIZE;
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return occupied == 0;
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot >= 0 && slot < INPUT_SIZE ? items.get(slot) : ItemStack.EMPTY;
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack removed = ContainerHelper.removeItem(items, slot, amount);
        if (!removed.isEmpty()) {
            if (items.get(slot).isEmpty()) replace(slot, ItemStack.EMPTY);
            setChanged();
        }
        return removed;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack old = getItem(slot);
        if (!old.isEmpty()) replace(slot, ItemStack.EMPTY);
        return old;
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= INPUT_SIZE) return;
        replace(slot, stack);
        setChanged();
    }

    private void replace(int slot, ItemStack stack) {
        items.set(slot, stack);
        cookTimes[slot] = 0;
        if (stack.isEmpty()) {
            occupied &= ~(1 << slot);
            pending &= ~(1 << slot);
        } else {
            occupied |= 1 << slot;
            pending |= 1 << slot;
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        reset();
        fluids.reset();
        setChanged();
    }

    private void reset() {
        items.clear();
        Arrays.fill(cookTimes, 0);
        occupied = pending = 0;
        heating = false;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (level instanceof ServerLevel server) {
            server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        writeContents(tag);
        tag.putIntArray("CookTimes", cookTimes.clone());
        byte[] cooked = new byte[INPUT_SIZE];
        for (int i = 0; i < INPUT_SIZE; i++) {
            if (cookTimes[i] == COOK_TIME) cooked[i] = 1;
        }
        tag.putByteArray("Cooked", cooked);
    }

    private void writeContents(CompoundTag tag) {
        ContainerHelper.saveAllItems(tag, items);
        fluids.save(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        readContents(tag);
        int[] times = tag.getIntArray("CookTimes");
        byte[] cooked = tag.getByteArray("Cooked");
        for (int i = 0; i < INPUT_SIZE; i++) {
            if (items.get(i).isEmpty()) continue;
            int time = i < times.length ? Mth.clamp(times[i], 0, COOK_TIME) : 0;
            if (i < cooked.length && cooked[i] != 0) time = COOK_TIME;
            cookTimes[i] = time;
            if (time == COOK_TIME) pending &= ~(1 << i);
            else if (time > 0) heating = true;
        }
    }

    private void readContents(CompoundTag tag) {
        reset();
        ContainerHelper.loadAllItems(tag, items);
        for (int i = 0; i < INPUT_SIZE; i++) {
            if (!items.get(i).isEmpty()) occupied |= 1 << i;
        }
        pending = occupied;
        fluids.load(tag);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        writeContents(tag);
        return tag;
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet) {
        if (packet.getTag() != null) readContents(packet.getTag());
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        readContents(tag);
    }
}
