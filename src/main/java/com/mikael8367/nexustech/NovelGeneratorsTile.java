package com.mikael8367.nexustech;

import javax.annotation.Nullable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

public final class NovelGeneratorsTile {
    private NovelGeneratorsTile() { }
    public static class GeneratorTile extends TileEntity implements ITickable {
        public final NovelGenerators.Type type;
        public final ItemStackHandler inventory;
        private int energy, burn, burnTotal;
        private boolean exporting;
        private final IEnergyStorage storage = new IEnergyStorage() {
            @Override public int receiveEnergy(int maxReceive, boolean simulate) { return 0; }
            @Override public int extractEnergy(int maxExtract, boolean simulate) {
                if (world == null || world.isRemote || exporting || maxExtract <= 0) return 0;
                int amount = Math.min(Math.min(maxExtract, 1000), energy);
                if (!simulate && amount > 0) { energy -= amount; markDirty(); }
                return amount;
            }
            @Override public int getEnergyStored() { return energy; }
            @Override public int getMaxEnergyStored() { return type.capacity; }
            @Override public boolean canExtract() { return true; }
            @Override public boolean canReceive() { return false; }
        };
        private final IItemHandler inputOnly = new IItemHandler() {
            @Override public int getSlots() { return 1; }
            @Override public ItemStack getStackInSlot(int slot) { return slot == 0 ? inventory.getStackInSlot(0).copy() : ItemStack.EMPTY; }
            @Override public int getSlotLimit(int slot) { return slot == 0 ? inventory.getSlotLimit(0) : 0; }
            @Override public boolean isItemValid(int slot, ItemStack stack) { return slot == 0 && type.fuel != null && !stack.isEmpty() && stack.getItem() == type.fuel; }
            @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return isItemValid(slot, stack) ? inventory.insertItem(0, stack, simulate) : stack;
            }
            @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        };
        protected GeneratorTile(NovelGenerators.Type type) {
            this.type = type;
            this.inventory = new ItemStackHandler(1) {
                @Override public boolean isItemValid(int slot, ItemStack stack) {
                    return slot == 0 && type.fuel != null && !stack.isEmpty() && stack.getItem() == type.fuel;
                }
                @Override protected void onContentsChanged(int slot) { if (world != null && !world.isRemote) markDirty(); }
            };
        }
        @Override public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
            return capability == CapabilityEnergy.ENERGY || (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && type.fuel != null) || super.hasCapability(capability, facing);
        }
        @Override public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
            if (capability == CapabilityEnergy.ENERGY) return CapabilityEnergy.ENERGY.cast(storage);
            if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && type.fuel != null)
                return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(inputOnly);
            return super.getCapability(capability, facing);
        }
        @Override public void update() {
            if (world == null || world.isRemote || exporting || !world.isBlockLoaded(pos)) return;
            if (type.fuel != null && energy < type.capacity) burnFuelTick();
            exportEnergy();
        }
        private void burnFuelTick() {
            if (burn <= 0) {
                ItemStack stack = inventory.getStackInSlot(0);
                if (stack.isEmpty() || stack.getItem() != type.fuel) return;
                inventory.extractItem(0, 1, false);
                burn = type.fuelTicks;
                burnTotal = type.fuelTicks;
            }
            if (burn > 0 && energy < type.capacity) {
                energy += Math.min(type.fePerTick, type.capacity - energy);
                burn--;
                markDirty();
            }
        }
        private void exportEnergy() {
            if (energy <= 0 || exporting || world == null || world.isRemote
                    || isInvalid() || !world.isBlockLoaded(pos)) return;
            int remaining = 100;
            exporting = true;
            try {
                for (EnumFacing side : EnumFacing.VALUES) {
                    if (remaining <= 0 || energy <= 0) break;
                    BlockPos adjacent = pos.offset(side);
                    if (!world.isBlockLoaded(adjacent)) continue;

                    final IEnergyStorage receiver;
                    try {
                        TileEntity target = world.getTileEntity(adjacent);
                        if (target == null
                                || !target.hasCapability(CapabilityEnergy.ENERGY, side.getOpposite())) continue;
                        receiver = target.getCapability(CapabilityEnergy.ENERGY, side.getOpposite());
                        if (receiver == null || !receiver.canReceive()) continue;
                    } catch (RuntimeException brokenEndpoint) {
                        // Capability discovery failed before any source energy was reserved.
                        continue;
                    }

                    int request = Math.min(remaining, energy);
                    if (request <= 0) break;

                    // Reserve before invoking foreign code: receiveEnergy may mutate and then throw.
                    energy -= request;
                    final int reported;
                    try {
                        reported = receiver.receiveEnergy(request, false);
                    } catch (RuntimeException ambiguousTransfer) {
                        // The receiver may already have accepted FE. Keep the reservation and stop.
                        remaining -= request;
                        markDirty();
                        break;
                    }

                    if (reported < 0) {
                        // A negative response violates IEnergyStorage's contract; its mutation is unknown.
                        remaining -= request;
                        markDirty();
                        break;
                    }

                    int accepted = Math.min(request, reported);
                    energy += request - accepted;
                    remaining -= accepted;
                }
            } finally {
                exporting = false;
            }
            if (remaining < 100) markDirty();
        }
        /** A single manual crank stroke is paid for by one durability point. */
        int addKineticInput(int amount) {
            if (type != NovelGenerators.Type.KINETIC || world == null || world.isRemote || amount <= 0) return 0;
            int accepted = Math.min(amount, type.capacity - energy);
            if (accepted > 0) { energy += accepted; markDirty(); }
            return accepted;
        }
        public int getEnergy() { return energy; }
        public int getBurn() { return burn; }
        void setClientField(int field, int value) {
            if (field == 0) energy = Math.max(0, Math.min(type.capacity, value));
            if (field == 1) burn = Math.max(0, Math.min(type.fuelTicks, value));
        }
        @Override public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
            super.writeToNBT(nbt);
            nbt.setInteger("NovelEnergy", energy); nbt.setInteger("NovelBurn", burn); nbt.setInteger("NovelBurnTotal", burnTotal);
            nbt.setTag("NovelInventory", inventory.serializeNBT());
            return nbt;
        }
        @Override public void readFromNBT(NBTTagCompound nbt) {
            super.readFromNBT(nbt);
            energy = Math.max(0, Math.min(type.capacity, nbt.getInteger("NovelEnergy")));
            burn = Math.max(0, Math.min(type.fuelTicks, nbt.getInteger("NovelBurn")));
            burnTotal = Math.max(0, Math.min(type.fuelTicks, nbt.getInteger("NovelBurnTotal")));
            if (nbt.hasKey("NovelInventory", 10)) {
                NBTTagCompound saved = nbt.getCompoundTag("NovelInventory").copy();
                saved.setInteger("Size", 1);
                inventory.deserializeNBT(saved);
                ItemStack savedFuel = inventory.getStackInSlot(0);
                if (!savedFuel.isEmpty() && (type.fuel == null || savedFuel.getItem() != type.fuel)) {
                    inventory.setStackInSlot(0, ItemStack.EMPTY);
                } else if (!savedFuel.isEmpty()) {
                    int maxCount = Math.min(inventory.getSlotLimit(0), savedFuel.getMaxStackSize());
                    if (savedFuel.getCount() > maxCount) {
                        ItemStack boundedFuel = savedFuel.copy();
                        boundedFuel.setCount(maxCount);
                        inventory.setStackInSlot(0, boundedFuel);
                    }
                }
            }
        }
    }
    public static final class BiofuelTile extends GeneratorTile { public BiofuelTile() { super(NovelGenerators.Type.BIOFUEL); } }
    public static final class KineticTile extends GeneratorTile { public KineticTile() { super(NovelGenerators.Type.KINETIC); } }
    public static final class RadioactiveTile extends GeneratorTile { public RadioactiveTile() { super(NovelGenerators.Type.RADIOACTIVE); } }



}
