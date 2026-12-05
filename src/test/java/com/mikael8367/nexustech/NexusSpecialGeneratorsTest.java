package com.mikael8367.nexustech;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;

/** Standalone registration, fuel-contract, burn, and persistence regression checks. */
public final class NexusSpecialGeneratorsTest {
    private static void check(boolean ok, String label) { if (!ok) throw new AssertionError(label); }
    private static void eq(int expected, int actual, String label) { if (expected != actual) throw new AssertionError(label + ": " + actual + " != " + expected); }
    private static void fuel(MachineTile.Kind kind, ItemStack stack, int duration, int rate) {
        eq(duration, MachineTileLogic.fuelDuration(kind, stack), kind + " fuel duration");
        eq(rate, MachineTileLogic.fuelFePerTick(kind), kind + " FE/t");
    }
    public static void main(String[] args) {
        Bootstrap.register();
        net.minecraft.tileentity.TileEntity.register("test:cosmicgenerator", SpecialMachineTileTypes.CosmicGenerator.class);
        MachineTile.Kind[] expected = { MachineTile.Kind.CREATIVE_GENERATOR, MachineTile.Kind.ENDER_GENERATOR,
                MachineTile.Kind.XP_GENERATOR, MachineTile.Kind.MATTER_GENERATOR, MachineTile.Kind.ANTIMATTER_GENERATOR,
                MachineTile.Kind.DIMENSIONAL_GENERATOR, MachineTile.Kind.BIOMASS_GENERATOR, MachineTile.Kind.FUSION_REACTOR,
                MachineTile.Kind.HYDROGEN_GENERATOR, MachineTile.Kind.STEAM_TURBINE, MachineTile.Kind.END_GENERATOR };
        Set<String> blockIds = new HashSet<String>();
        for (MachineBlock block : ModRegistry.BLOCKS) {
            check(blockIds.add(block.getRegistryName().toString()), "duplicate block ID " + block.getRegistryName());
            check(((MachineTile) block.createTileEntity(null, block.getDefaultState())).kind == block.kind, "tile mapping " + block.getRegistryName());
        }
        eq(36, blockIds.size(), "machine block registration count");
        check(ModRegistry.BLOCKS[26] == ModRegistry.STELLAR_COLLECTOR, "new block appended without reordering existing IDs");
        check(ModRegistry.BLOCKS[27] == ModRegistry.KINETIC_GENERATOR && ModRegistry.BLOCKS[28] == ModRegistry.SINGULARITY_GENERATOR
                && ModRegistry.BLOCKS[29] == ModRegistry.QUANTUM_GENERATOR && ModRegistry.BLOCKS[30] == ModRegistry.DARK_MATTER_GENERATOR,
                "experimental generator IDs appended after all existing entries");
        check(ModRegistry.BLOCKS[31] == ModRegistry.ENERGY_INFUSER && ModRegistry.BLOCKS[32] == ModRegistry.ENERGY_REGULATOR
                && ModRegistry.BLOCKS[33] == ModRegistry.ENERGY_STABILIZER
                && ModRegistry.BLOCKS[34] == ModRegistry.RADIOACTIVE_GENERATOR
                && ModRegistry.BLOCKS[35] == ModRegistry.COSMIC_GENERATOR,
                "new cosmic generator appended without reordering prior IDs");
        check(new ResourceLocation("nexustech", "stellar_collector").equals(ModRegistry.STELLAR_COLLECTOR.getRegistryName()), "stable stellar collector ID");
        String[] ids = { "creative_generator", "ender_generator", "xp_generator", "matter_generator", "antimatter_generator", "dimensional_generator", "biomass_generator", "fusion_reactor", "hydrogen_generator", "steam_turbine", "end_generator" };
        for (int i = 0; i < expected.length; i++) {
            check(ModRegistry.BLOCKS[11 + i].kind == expected[i], "append-only kind order " + ids[i]);
            check(new ResourceLocation("nexustech", ids[i]).equals(ModRegistry.BLOCKS[11 + i].getRegistryName()), "stable block ID " + ids[i]);
        }
        check(NexusFuelItems.MATTER_CELL != NexusFuelItems.ANTIMATTER_CELL, "matter and antimatter are distinct items");
        check(NexusFuelItems.HYDROGEN_CELL != NexusFuelItems.STEAM_CELL, "hydrogen and steam are distinct items");
        check(NexusFuelItems.COSMIC_CELL != NexusFuelItems.ANTIMATTER_CELL, "cosmic and antimatter cells are distinct items");
        check(NexusFuelItems.MATTER_CELL.getRegistryName().equals(new ResourceLocation("nexustech", "matter_cell")), "registered matter cell");
        check(NexusFuelItems.ANTIMATTER_CELL.getRegistryName().equals(new ResourceLocation("nexustech", "antimatter_cell")), "registered antimatter cell");
        check(NexusFuelItems.HYDROGEN_CELL.getRegistryName().equals(new ResourceLocation("nexustech", "hydrogen_cell")), "registered hydrogen cell");
        check(NexusFuelItems.STEAM_CELL.getRegistryName().equals(new ResourceLocation("nexustech", "steam_cell")), "registered steam cell");
        check(NexusFuelItems.COSMIC_CELL.getRegistryName().equals(new ResourceLocation("nexustech", "cosmic_cell")), "registered cosmic cell");

        fuel(MachineTile.Kind.ENDER_GENERATOR, new ItemStack(Items.ENDER_PEARL), 100, 32);
        fuel(MachineTile.Kind.XP_GENERATOR, new ItemStack(Items.EXPERIENCE_BOTTLE), 80, 12);
        fuel(MachineTile.Kind.MATTER_GENERATOR, new ItemStack(NexusFuelItems.MATTER_CELL), 200, 20);
        fuel(MachineTile.Kind.ANTIMATTER_GENERATOR, new ItemStack(NexusFuelItems.ANTIMATTER_CELL), 200, 100);
        fuel(MachineTile.Kind.BIOMASS_GENERATOR, new ItemStack(Items.WHEAT), 120, 10);
        fuel(MachineTile.Kind.FUSION_REACTOR, new ItemStack(NexusFuelItems.HYDROGEN_CELL), 200, 150);
        fuel(MachineTile.Kind.HYDROGEN_GENERATOR, new ItemStack(NexusFuelItems.HYDROGEN_CELL), 100, 35);
        fuel(MachineTile.Kind.STEAM_TURBINE, new ItemStack(NexusFuelItems.STEAM_CELL), 100, 60);
        fuel(MachineTile.Kind.END_GENERATOR, new ItemStack(Items.DRAGON_BREATH), 150, 80);
        eq(0, MachineTileLogic.fuelDuration(MachineTile.Kind.ENDER_GENERATOR, new ItemStack(Items.COAL)), "reject unrelated fuel");
        eq(0, MachineTileLogic.fuelDuration(MachineTile.Kind.BIOMASS_GENERATOR, new ItemStack(Items.DIAMOND)), "reject non-biomass");
        check(NexusFuelItems.MATTER_CELL.getContainerItem(new ItemStack(NexusFuelItems.MATTER_CELL)).getItem() == Items.GLASS_BOTTLE, "matter cell leaves bottle");
        check(NexusFuelItems.ANTIMATTER_CELL.getContainerItem(new ItemStack(NexusFuelItems.ANTIMATTER_CELL)).getItem() == Items.GLASS_BOTTLE, "antimatter cell leaves bottle");
        check(NexusFuelItems.COSMIC_CELL.getContainerItem(new ItemStack(NexusFuelItems.COSMIC_CELL)).getItem() == Items.GLASS_BOTTLE, "cosmic cell returns its glass bottle");

        SpecialMachineTileTypes.XpGenerator xp = new SpecialMachineTileTypes.XpGenerator();
        xp.inventory.setStackInSlot(0, new ItemStack(Items.EXPERIENCE_BOTTLE));
        check(xp.inventory.isItemValid(0, new ItemStack(Items.EXPERIENCE_BOTTLE)), "XP accepts Bottle o' Enchanting");
        check(!xp.inventory.isItemValid(0, new ItemStack(Items.GLASS_BOTTLE)), "XP rejects empty bottle");
        MachineTileLogic.tickFuelGenerator(xp);
        eq(12, xp.energy, "XP bottle generates FE immediately");
        eq(79, xp.burn, "XP remaining burn");
        check(xp.inventory.getStackInSlot(0).isEmpty(), "XP bottle consumed");
        check(xp.inventory.getStackInSlot(1).getItem() == Items.GLASS_BOTTLE, "XP bottle returns empty glass bottle");

        SpecialMachineTileTypes.MatterGenerator matter = new SpecialMachineTileTypes.MatterGenerator();
        matter.inventory.setStackInSlot(0, new ItemStack(NexusFuelItems.MATTER_CELL));
        MachineTileLogic.tickFuelGenerator(matter);
        eq(20, matter.energy, "matter FE output");
        eq(1, matter.inventory.getStackInSlot(1).getCount(), "matter container returned once");
        SpecialMachineTileTypes.EndGenerator end = new SpecialMachineTileTypes.EndGenerator();
        end.inventory.setStackInSlot(0, new ItemStack(Items.DRAGON_BREATH));
        check(!end.inventory.isItemValid(0, new ItemStack(Items.ENDER_PEARL)), "End generator rejects pearl: distinct from Ender generator");
        SpecialMachineTileTypes.CosmicGenerator cosmic = new SpecialMachineTileTypes.CosmicGenerator();
        check(cosmic.inventory.isItemValid(0, new ItemStack(NexusFuelItems.COSMIC_CELL)), "cosmic generator accepts cosmic cell");
        check(!cosmic.inventory.isItemValid(0, new ItemStack(Items.NETHER_STAR)), "cosmic generator rejects raw star");
        cosmic.inventory.setStackInSlot(0, new ItemStack(NexusFuelItems.COSMIC_CELL));
        MachineTileLogic.tickFuelGenerator(cosmic);
        eq(40, cosmic.energy, "cosmic generator produces only with consumed cell");
        eq(199, cosmic.burn, "cosmic burn duration is persisted in tile state");
        check(cosmic.inventory.getStackInSlot(0).isEmpty(), "cosmic cell consumed once");
        check(cosmic.inventory.getStackInSlot(1).getItem() == Items.GLASS_BOTTLE, "cosmic cell bottle returned");
        NBTTagCompound saved = cosmic.writeToNBT(new NBTTagCompound());
        SpecialMachineTileTypes.CosmicGenerator restored = new SpecialMachineTileTypes.CosmicGenerator();
        restored.readFromNBT(saved);
        eq(40, restored.energy, "cosmic stored energy restored from NBT");
        eq(199, restored.burn, "cosmic remaining burn restored from NBT");
        check(restored.inventory.getStackInSlot(1).getItem() == Items.GLASS_BOTTLE, "cosmic output inventory restored from NBT");
        MachineTileLogic.tickFuelGenerator(restored);
        eq(80, restored.energy, "restored cosmic burn resumes without another cell");
        SpecialMachineTileTypes.CosmicGenerator emptyCosmic = new SpecialMachineTileTypes.CosmicGenerator();
        MachineTileLogic.tickFuelGenerator(emptyCosmic);
        eq(0, emptyCosmic.energy, "empty cosmic generator cannot create free energy");
        eq(0, emptyCosmic.burn, "empty cosmic generator cannot begin a burn");
        SpecialMachineTileTypes.CreativeGenerator creative = new SpecialMachineTileTypes.CreativeGenerator();
        eq(0, creative.capacity, "creative generator has no finite buffer");
        check(!MachineTileLogic.isFuelGenerator(MachineTile.Kind.CREATIVE_GENERATOR), "creative source is not fuel-based");
        check(!MachineTileLogic.isFuelGenerator(MachineTile.Kind.DIMENSIONAL_GENERATOR), "dimensional source is passive");
        Bootstrap.printToSYSOUT("PASS registration, distinct fuels, XP bottle remainder, cosmic burn/persistence, and creative-source contracts");
    }
}
