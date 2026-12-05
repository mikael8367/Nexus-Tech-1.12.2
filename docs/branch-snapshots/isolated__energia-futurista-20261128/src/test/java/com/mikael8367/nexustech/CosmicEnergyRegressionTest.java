package com.mikael8367.nexustech;

import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/** Standalone regression checks for finite generation, fuel gates and dimension rule. */
public final class CosmicEnergyRegressionTest {
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static void equal(int actual, int expected, String message) {
        if (actual != expected) throw new AssertionError(message + ": " + actual + " != " + expected);
    }
    public static void main(String[] args) {
        Bootstrap.register();
        check(CosmicEnergyTile.dimensionAllowed(-1, true), "Nether allowed");
        check(CosmicEnergyTile.dimensionAllowed(1, true), "End allowed");
        check(!CosmicEnergyTile.dimensionAllowed(0, true), "Overworld blocked");
        check(CosmicEnergyTile.dimensionAllowed(0, false), "ordinary dimension gate disabled");
        equal(CosmicEnergyTile.generationAmount(800, 320), 320, "one full generation step");
        equal(CosmicEnergyTile.generationAmount(100, 320), 0, "no partial step at buffer edge");
        equal(CosmicEnergyTile.generationAmount(0, 800), 0, "full buffer produces no energy");
        equal(CosmicEnergyTile.generationAmount(50, 0), 0, "zero rate is inert");

        CosmicEnergyTile.StellarCollector stellar = new CosmicEnergyTile.StellarCollector();
        CosmicEnergyTile.SingularityGenerator singularity = new CosmicEnergyTile.SingularityGenerator();
        CosmicEnergyTile.QuantumReactor quantum = new CosmicEnergyTile.QuantumReactor();
        CosmicEnergyTile.DimensionalReactor dimensional = new CosmicEnergyTile.DimensionalReactor();
        CosmicEnergyTile.DarkMatterGenerator dark = new CosmicEnergyTile.DarkMatterGenerator();
        CosmicEnergyTile.CosmicReactor cosmic = new CosmicEnergyTile.CosmicReactor();
        check(stellar.inventory.getSlots() == 0, "solar collector has no fuel slot");
        check(singularity.inventory.isItemValid(0, new ItemStack(NexusFuelItems.MATTER_CELL)), "singularity cell accepted");
        check(quantum.inventory.isItemValid(0, new ItemStack(NexusFuelItems.HYDROGEN_CELL)), "quantum core cell accepted");
        check(dimensional.inventory.isItemValid(0, new ItemStack(Items.DRAGON_BREATH)), "dimensional fuel accepted");
        check(dark.inventory.isItemValid(0, new ItemStack(NexusFuelItems.ANTIMATTER_CELL)), "dark matter fuel accepted");
        check(cosmic.inventory.isItemValid(0, new ItemStack(NexusFuelItems.STEAM_CELL)), "cosmic fuel accepted");
        check(!singularity.inventory.isItemValid(0, new ItemStack(Items.COAL)), "wrong fuel rejected");
        equal(stellar.capacity, 64000, "collector storage cap");
        equal(singularity.capacity, 192000, "singularity storage cap");
        equal(quantum.capacity, 288000, "quantum storage cap");
        equal(dimensional.capacity, 240000, "dimensional storage cap");
        equal(dark.capacity, 240000, "dark matter storage cap");
        equal(cosmic.capacity, 480000, "cosmic storage cap");
        System.out.println("PASS cosmic energy regression: six tile classes, fuel validity, finite buffers and dimensional gate");
    }
}
