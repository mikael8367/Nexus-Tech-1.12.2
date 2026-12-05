package com.mikael8367.nexustech;

import net.minecraft.item.ItemStack;
import net.minecraftforge.energy.IEnergyStorage;

/** Compatibility adapter for an unconnected experimental energy machine. */
final class EnergyMachineLogic {
    private EnergyMachineLogic() { }

    static boolean isChargeable(ItemStack stack, boolean cellsOnly) {
        // No FE cell exists in this snapshot. Do not accept a substitute item.
        return !cellsOnly && stack != null && !stack.isEmpty() && stack.getCount() == 1
                && EnergyProcessorLogic.canAcceptItem(stack);
    }

    static IEnergyStorage chargingStorage(MachineTile tile) {
        return tile == null || tile.inventory.getSlots() == 0 ? null
                : EnergyProcessorLogic.itemStorage(tile.inventory.getStackInSlot(0));
    }

    static void tickEnergyMachine(MachineTile tile, boolean cellsOnly) {
        if (tile == null || cellsOnly || tile.inventory.getSlots() < 2) return;
        ItemStack input = tile.inventory.getStackInSlot(0);
        if (input.isEmpty() || input.getCount() != 1) return;
        EnergyProcessorLogic.tickInfuser(tile);
    }
}
