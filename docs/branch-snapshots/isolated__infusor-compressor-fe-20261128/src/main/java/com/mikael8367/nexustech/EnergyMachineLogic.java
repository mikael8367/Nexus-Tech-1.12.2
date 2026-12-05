package com.mikael8367.nexustech;

import net.minecraft.item.ItemStack;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

/** Charging behavior shared by the generic infuser and cell-only compressor. */
final class EnergyMachineLogic {
    private EnergyMachineLogic() { }

    static boolean isChargeable(ItemStack stack, boolean cellsOnly) {
        if (stack == null || stack.isEmpty() || stack.getCount() != 1) return false;
        if (cellsOnly && stack.getItem() != NexusFuelItems.FE_CELL) return false;
        try {
            IEnergyStorage storage = stack.getCapability(CapabilityEnergy.ENERGY, null);
            return storage != null && storage.canReceive() && storage.getEnergyStored() < storage.getMaxEnergyStored();
        } catch (RuntimeException failure) { return false; }
    }

    static IEnergyStorage chargingStorage(MachineTile tile) {
        ItemStack input = tile.inventory.getSlots() == 0 ? ItemStack.EMPTY : tile.inventory.getStackInSlot(0);
        try { return input.isEmpty() ? null : input.getCapability(CapabilityEnergy.ENERGY, null); }
        catch (RuntimeException failure) { return null; }
    }

    static void tickEnergyMachine(MachineTile tile, boolean cellsOnly) {
        ItemStack input = tile.inventory.getStackInSlot(0);
        if (input.isEmpty() || input.getCount() != 1 || (cellsOnly && input.getItem() != NexusFuelItems.FE_CELL)) return;
        IEnergyStorage target = chargingStorage(tile);
        if (target == null) return;
        boolean full;
        try { full = !target.canReceive() || target.getEnergyStored() >= target.getMaxEnergyStored(); }
        catch (RuntimeException failure) { return; }
        if (!full && tile.energy > 0) {
            int offered = Math.min(1000, tile.energy);
            int simulated;
            try { simulated = Math.max(0, Math.min(offered, target.receiveEnergy(offered, true))); }
            catch (RuntimeException failure) { return; }
            if (simulated > 0) {
                int accepted = simulated;
                tile.energyTransfer = true;
                try { accepted = Math.max(0, Math.min(simulated, target.receiveEnergy(simulated, false))); }
                catch (RuntimeException ambiguousMutation) { /* Spend the simulated budget rather than risk FE duplication. */ }
                finally { tile.energyTransfer = false; }
                tile.energy -= accepted;
                tile.markDirty();
            }
        }
        try { full = !target.canReceive() || target.getEnergyStored() >= target.getMaxEnergyStored(); }
        catch (RuntimeException failure) { return; }
        if (full && tile.inventory.getStackInSlot(1).isEmpty()) {
            tile.inventory.setStackInSlot(1, input.copy());
            tile.inventory.setStackInSlot(0, ItemStack.EMPTY);
            tile.markDirty();
        }
    }
}
