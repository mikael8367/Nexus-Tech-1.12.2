package com.mikael8367.nexustech;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

/** Runtime contract coverage for the registered, fuel-consuming radioactive generator. */
public final class RadioactiveGeneratorTest {
    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }

    private static void eq(int expected, int actual, String label) {
        if (expected != actual) throw new AssertionError(label + ": " + actual + " != " + expected);
    }

    private static byte[] resourceBytes(String path) throws Exception {
        InputStream stream = RadioactiveGeneratorTest.class.getResourceAsStream(path);
        check(stream != null, "resource exists: " + path);
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int count;
            while ((count = stream.read(buffer)) != -1) bytes.write(buffer, 0, count);
            return bytes.toByteArray();
        } finally {
            stream.close();
        }
    }

    private static String resource(String path) throws Exception {
        return new String(resourceBytes(path), StandardCharsets.UTF_8);
    }

    public static void main(String[] args) throws Exception {
        Bootstrap.register();
        net.minecraft.tileentity.TileEntity.register("test:radioactivegenerator", SpecialMachineTileTypes.RadioactiveGenerator.class);
        MachineTile.Kind kind = MachineTile.Kind.RADIOACTIVE_GENERATOR;
        check(MachineTileLogic.isFuelGenerator(kind), "radioactive generator uses finite fuel path");
        check("nexustech:radioactive_fuel_cell".equals(NexusFuelItems.RADIOACTIVE_FUEL_CELL.getRegistryName().toString()), "fuel item is namespaced and registered");
        check(NexusFuelItems.RADIOACTIVE_FUEL_CELL.getContainerItem(new ItemStack(NexusFuelItems.RADIOACTIVE_FUEL_CELL)).getItem() == Items.GLASS_BOTTLE, "fuel cell explicitly returns its glass container");
        boolean blockInRegistryList = false;
        for (MachineBlock block : ModRegistry.BLOCKS) if (block == ModRegistry.RADIOACTIVE_GENERATOR) blockInRegistryList = true;
        check(blockInRegistryList, "radioactive generator is in the block registry list");
        eq(600, MachineTileLogic.fuelDuration(kind, new ItemStack(NexusFuelItems.RADIOACTIVE_FUEL_CELL)), "one cell burns for 600 ticks");
        eq(50, MachineTileLogic.fuelFePerTick(kind), "bounded output rate");
        eq(0, MachineTileLogic.fuelDuration(kind, new ItemStack(Items.COAL)), "unrelated fuel is rejected");

        SpecialMachineTileTypes.RadioactiveGenerator tile = new SpecialMachineTileTypes.RadioactiveGenerator();
        check(tile.inventory.getSlots() == 2, "input and container-output slots exist");
        check(tile.inventory.isItemValid(0, new ItemStack(NexusFuelItems.RADIOACTIVE_FUEL_CELL)), "registered fuel can enter input slot");
        check(!tile.inventory.isItemValid(0, new ItemStack(Items.COAL)), "vanilla coal cannot enter radioactive input slot");
        tile.inventory.setStackInSlot(0, new ItemStack(NexusFuelItems.RADIOACTIVE_FUEL_CELL));
        MachineTileLogic.tickFuelGenerator(tile);
        eq(50, tile.energy, "first tick produces exactly 50 FE");
        eq(599, tile.burn, "burn duration persists after first tick");
        check(tile.inventory.getStackInSlot(0).isEmpty(), "one cell is consumed once");
        check(tile.inventory.getStackInSlot(1).getItem() == Items.GLASS_BOTTLE, "empty container is returned");

        NBTTagCompound saved = tile.writeToNBT(new NBTTagCompound());
        SpecialMachineTileTypes.RadioactiveGenerator restored = new SpecialMachineTileTypes.RadioactiveGenerator();
        restored.readFromNBT(saved);
        eq(50, restored.energy, "stored energy survives NBT round-trip");
        eq(599, restored.burn, "remaining burn survives NBT round-trip");
        check(restored.inventory.getStackInSlot(1).getItem() == Items.GLASS_BOTTLE, "returned container survives NBT round-trip");
        MachineTileLogic.tickFuelGenerator(restored);
        eq(100, restored.energy, "restored burn resumes without consuming another cell");
        eq(598, restored.burn, "restored burn advances once");

        SpecialMachineTileTypes.RadioactiveGenerator blocked = new SpecialMachineTileTypes.RadioactiveGenerator();
        blocked.inventory.setStackInSlot(0, new ItemStack(NexusFuelItems.RADIOACTIVE_FUEL_CELL));
        blocked.inventory.setStackInSlot(1, new ItemStack(Items.DIAMOND, 64));
        MachineTileLogic.tickFuelGenerator(blocked);
        check(!blocked.inventory.getStackInSlot(0).isEmpty(), "fuel is not lost when container output cannot fit");
        eq(0, blocked.burn, "blocked output does not ignite");
        eq(0, blocked.energy, "blocked output produces no energy");

        SpecialMachineTileTypes.RadioactiveGenerator nearlyFull = new SpecialMachineTileTypes.RadioactiveGenerator();
        nearlyFull.energy = nearlyFull.capacity - 49;
        nearlyFull.inventory.setStackInSlot(0, new ItemStack(NexusFuelItems.RADIOACTIVE_FUEL_CELL));
        MachineTileLogic.tickFuelGenerator(nearlyFull);
        eq(nearlyFull.capacity - 49, nearlyFull.energy, "insufficient room prevents partial free tick");
        check(!nearlyFull.inventory.getStackInSlot(0).isEmpty(), "fuel remains when a full output tick cannot fit");

        SpecialMachineTileTypes.RadioactiveGenerator fullRun = new SpecialMachineTileTypes.RadioactiveGenerator();
        fullRun.inventory.setStackInSlot(0, new ItemStack(NexusFuelItems.RADIOACTIVE_FUEL_CELL));
        for (int i = 0; i < 600; i++) MachineTileLogic.tickFuelGenerator(fullRun);
        eq(30000, fullRun.energy, "one cell yields exactly 30,000 FE total");
        eq(0, fullRun.burn, "one cell exhausts after its stated duration");
        MachineTileLogic.tickFuelGenerator(fullRun);
        eq(30000, fullRun.energy, "empty generator does not produce energy for free");

        String fuelRecipe = resource("/assets/nexustech/recipes/radioactive_fuel_cell.json");
        String machineRecipe = resource("/assets/nexustech/recipes/radioactive_generator.json");
        check(fuelRecipe.contains("minecraft:glass_bottle") && fuelRecipe.contains("nexustech:radioactive_fuel_cell"), "fuel recipe uses vanilla materials and yields registered cell");
        check(machineRecipe.contains("nexustech:radioactive_generator"), "machine crafting recipe yields registered block");
        check(resource("/assets/nexustech/blockstates/radioactive_generator.json").contains("nexustech:radioactive_generator"), "registered block has blockstate");
        check(resource("/assets/nexustech/models/block/radioactive_generator.json").contains("nexustech:blocks/radioactive_generator"), "generator model uses its own texture");
        check(resource("/assets/nexustech/models/item/radioactive_fuel_cell.json").contains("nexustech:items/radioactive_fuel_cell"), "fuel item model uses its own texture");
        byte[] icon = resourceBytes("/assets/nexustech/textures/items/radioactive_fuel_cell.png");
        check(icon.length > 8 && icon[0] == (byte) 0x89 && icon[1] == 'P' && icon[2] == 'N' && icon[3] == 'G', "generated fuel texture is a PNG");
        Bootstrap.printToSYSOUT("PASS radioactive generator: registration contract, finite fuel, container safety, persistence and assets");
    }
}
