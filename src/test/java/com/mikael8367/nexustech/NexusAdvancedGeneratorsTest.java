package com.mikael8367.nexustech;

import net.minecraft.block.BlockLiquid;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;

/** Regression coverage for appended finite generators and bounded kinetic output. */
public final class NexusAdvancedGeneratorsTest {
    private static void check(boolean ok, String label) { if (!ok) throw new AssertionError(label); }
    private static void eq(int expected, int actual, String label) {
        if (expected != actual) throw new AssertionError(label + ": " + actual + " != " + expected);
    }
    public static void main(String[] args) throws Exception {
        Bootstrap.register();
        check(MachineTileLogic.isFuelGenerator(MachineTile.Kind.SINGULARITY_GENERATOR), "singularity joins bounded fuel path");
        check(MachineTileLogic.isFuelGenerator(MachineTile.Kind.QUANTUM_GENERATOR), "quantum joins bounded fuel path");
        check(MachineTileLogic.isFuelGenerator(MachineTile.Kind.DARK_MATTER_GENERATOR), "dark matter joins bounded fuel path");
        eq(500, MachineTileLogic.fuelDuration(MachineTile.Kind.SINGULARITY_GENERATOR, new ItemStack(Items.NETHER_STAR)), "star burn duration");
        eq(80, MachineTileLogic.fuelFePerTick(MachineTile.Kind.SINGULARITY_GENERATOR), "singularity rate");
        eq(200, MachineTileLogic.fuelDuration(MachineTile.Kind.QUANTUM_GENERATOR, new ItemStack(Items.DIAMOND)), "diamond burn duration");
        eq(16, MachineTileLogic.fuelFePerTick(MachineTile.Kind.QUANTUM_GENERATOR), "quantum rate");
        eq(200, MachineTileLogic.fuelDuration(MachineTile.Kind.DARK_MATTER_GENERATOR, new ItemStack(Items.GHAST_TEAR)), "tear burn duration");
        eq(30, MachineTileLogic.fuelFePerTick(MachineTile.Kind.DARK_MATTER_GENERATOR), "dark matter rate");
        eq(0, MachineTileLogic.fuelDuration(MachineTile.Kind.SINGULARITY_GENERATOR, new ItemStack(Items.COAL)), "singularity rejects unrelated fuel");
        eq(0, MachineTileLogic.fuelDuration(MachineTile.Kind.QUANTUM_GENERATOR, new ItemStack(Items.NETHER_STAR)), "quantum rejects unrelated fuel");
        eq(0, MachineTileLogic.fuelDuration(MachineTile.Kind.DARK_MATTER_GENERATOR, new ItemStack(Items.DIAMOND)), "dark matter rejects unrelated fuel");

        SpecialMachineTileTypes.SingularityGenerator singularity = new SpecialMachineTileTypes.SingularityGenerator();
        singularity.inventory.setStackInSlot(0, new ItemStack(Items.NETHER_STAR));
        check(singularity.inventory.isItemValid(0, new ItemStack(Items.NETHER_STAR)), "star accepted");
        MachineTileLogic.tickFuelGenerator(singularity);
        eq(80, singularity.energy, "singularity emits capped FE on first tick");
        eq(499, singularity.burn, "finite burn decremented once");
        check(singularity.inventory.getStackInSlot(0).isEmpty(), "star consumed exactly once");
        singularity.energy = singularity.capacity - 79;
        singularity.burn = 0;
        singularity.inventory.setStackInSlot(0, new ItemStack(Items.NETHER_STAR));
        MachineTileLogic.tickFuelGenerator(singularity);
        eq(1, singularity.inventory.getStackInSlot(0).getCount(), "fuel not consumed when full tick does not fit");
        eq(0, singularity.burn, "burn does not start when full tick does not fit");
        check(singularity.energy <= singularity.capacity, "energy remains within capacity");

        SpecialMachineTileTypes.QuantumGenerator quantum = new SpecialMachineTileTypes.QuantumGenerator();
        quantum.inventory.setStackInSlot(0, new ItemStack(Items.DIAMOND));
        MachineTileLogic.tickFuelGenerator(quantum);
        eq(16, quantum.energy, "quantum emits FE");
        SpecialMachineTileTypes.DarkMatterGenerator dark = new SpecialMachineTileTypes.DarkMatterGenerator();
        dark.inventory.setStackInSlot(0, new ItemStack(Items.GHAST_TEAR));
        MachineTileLogic.tickFuelGenerator(dark);
        eq(30, dark.energy, "dark matter emits FE");

        NexusRenewableGeneratorsTest.SourceWorld world = NexusRenewableGeneratorsTest.sourceWorld(false);
        SpecialMachineTileTypes.KineticGenerator kinetic = new SpecialMachineTileTypes.KineticGenerator() { @Override public void markDirty() { } };
        world.put(new BlockPos(0, 64, 0), kinetic);
        MachineTileLogic.tickKineticGenerator(kinetic);
        eq(0, kinetic.energy, "no flow, no kinetic output");
        world.setBlock(new BlockPos(1, 64, 0), Blocks.FLOWING_WATER.getDefaultState().withProperty(BlockLiquid.LEVEL, 1));
        MachineTileLogic.tickKineticGenerator(kinetic);
        eq(12, kinetic.energy, "one flowing face yields 12 FE");
        for (EnumFacing face : new EnumFacing[] { EnumFacing.NORTH, EnumFacing.SOUTH, EnumFacing.WEST }) {
            world.setBlock(new BlockPos(0, 64, 0).offset(face), Blocks.FLOWING_WATER.getDefaultState().withProperty(BlockLiquid.LEVEL, 2));
        }
        MachineTileLogic.tickKineticGenerator(kinetic);
        eq(60, kinetic.energy, "four-flowing-face output is 48 FE and remains additive");
        kinetic.energy = kinetic.capacity - 2;
        MachineTileLogic.tickKineticGenerator(kinetic);
        eq(kinetic.capacity, kinetic.energy, "kinetic output clamps to finite capacity");
        kinetic.energy = 0;
        for (EnumFacing face : EnumFacing.VALUES) world.setBlock(new BlockPos(0, 64, 0).offset(face), Blocks.AIR.getDefaultState());
        world.setBlock(new BlockPos(0, 65, 0), Blocks.WATER.getDefaultState());
        MachineTileLogic.tickKineticGenerator(kinetic);
        eq(0, kinetic.energy, "source water does not count as kinetic flow");
        Bootstrap.printToSYSOUT("PASS appended generators, explicit fuels, finite storage, and kinetic flow bounds");
    }
}
