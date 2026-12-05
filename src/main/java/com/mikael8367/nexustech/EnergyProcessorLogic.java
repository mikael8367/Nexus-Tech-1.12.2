package com.mikael8367.nexustech;

import net.minecraft.item.ItemStack;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

/** Energy processing that never creates FE: infuser debits only acknowledged item acceptance. */
final class EnergyProcessorLogic {
    static final int INFUSER_FE_PER_TICK = 32;
    private EnergyProcessorLogic() { }

    static IEnergyStorage itemStorage(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        try { return stack.hasCapability(CapabilityEnergy.ENERGY, null)
                ? stack.getCapability(CapabilityEnergy.ENERGY, null) : null; }
        catch (RuntimeException brokenCapability) { return null; }
    }

    static boolean canAcceptItem(ItemStack stack) {
        IEnergyStorage storage = itemStorage(stack);
        if (storage == null) return false;
        try { return storage.canReceive() && storage.getMaxEnergyStored() > storage.getEnergyStored(); }
        catch (RuntimeException brokenCapability) { return false; }
    }

    /**
     * Settle the debit against both the actual response and observed stored-energy delta.
     * Simulation is advisory; a capability that mutates then returns zero/throws must not
     * let an item gain FE for free. A dishonest endpoint that changes more than offered is
     * capped to the bounded offer; Forge capabilities are expected to honor their contract.
     */
    static int chargeItem(IEnergyStorage target, int available, int limit) {
        if (target == null || available <= 0 || limit <= 0) return 0;
        final int offered = Math.min(available, limit);
        final int before;
        final int simulated;
        try {
            if (!target.canReceive()) return 0;
            before = target.getEnergyStored();
            simulated = clamp(target.receiveEnergy(offered, true), offered);
            if (simulated <= 0) return 0;
        } catch (RuntimeException brokenCapability) {
            return 0;
        }

        int reported = 0;
        try { reported = target.receiveEnergy(simulated, false); }
        catch (RuntimeException mutatedThenFailed) { /* settle from observable delta below */ }
        int observed = 0;
        try { observed = clamp(target.getEnergyStored() - before, offered); }
        catch (RuntimeException brokenEnergyRead) { /* use a valid reported acceptance if available */ }
        return Math.max(clamp(reported, offered), observed);
    }

    private static int clamp(int value, int upper) { return Math.max(0, Math.min(value, upper)); }

    static void tickInfuser(MachineTile tile) {
        if (tile.energy <= 0) return;
        ItemStack input = tile.inventory.getStackInSlot(0);
        IEnergyStorage target = itemStorage(input);
        int accepted = chargeItem(target, tile.energy, INFUSER_FE_PER_TICK);
        if (accepted > 0) { tile.energy -= accepted; tile.markDirty(); }
        input = tile.inventory.getStackInSlot(0);
        if (input.isEmpty() || !isFull(input)) return;
        if (tile.inventory.getStackInSlot(1).isEmpty()) {
            tile.inventory.setStackInSlot(1, input.copy());
            tile.inventory.setStackInSlot(0, ItemStack.EMPTY);
            tile.markDirty();
        }
    }

    private static boolean isFull(ItemStack stack) {
        IEnergyStorage storage = itemStorage(stack);
        if (storage == null) return false;
        try { return storage.getEnergyStored() >= storage.getMaxEnergyStored(); }
        catch (RuntimeException brokenCapability) { return false; }
    }
}
