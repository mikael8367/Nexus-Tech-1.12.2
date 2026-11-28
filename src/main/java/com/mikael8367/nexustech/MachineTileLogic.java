package com.mikael8367.nexustech;

import static com.mikael8367.nexustech.MachineTile.*;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fluids.FluidStack;

/** Internal machine recipes and ticking logic, operating on the original tile. */
final class MachineTileLogic {
    private MachineTileLogic() {}
    static void generate(MachineTile tile, int amount) {
        int n = Math.min(amount, tile.capacity - tile.energy);
        if (n > 0) { tile.energy += n; tile.markDirty(); }
    }
    /** Adjacent flowing vanilla water powers the turbine. */
    static boolean flowingWater(MachineTile tile) {
        for (EnumFacing face : EnumFacing.VALUES) {
            BlockPos p = tile.logicPos().offset(face);
            if (!tile.logicWorld().isBlockLoaded(p)) continue;
            IBlockState state = tile.logicWorld().getBlockState(p);
            if ((state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.FLOWING_WATER) && state.getValue(BlockLiquid.LEVEL) > 0) return true;
        }
        return false;
    }
    static void tickGenerator(MachineTile tile) {
        if (tile.capacity - tile.energy < 40) return; // pause both ignition and burn until a full tick fits
        if (tile.burn <= 0) {
            ItemStack fuel = tile.inventory.getStackInSlot(0);
            int duration = TileEntityFurnace.getItemBurnTime(fuel);
            if (duration <= 0) return;
            ItemStack remainder = fuel.getItem().getContainerItem(fuel);
            if (!remainder.isEmpty() && fuel.getCount() != 1) return;
            fuel.shrink(1);
            if (fuel.isEmpty()) tile.inventory.setStackInSlot(0, remainder);
            tile.burn = tile.burnTotal = duration;
        }
        tile.burn--; generate(tile, 40); tile.markDirty();
    }
    static boolean canSmelt(MachineTile tile) {
        ItemStack input = tile.inventory.getStackInSlot(0);
        if (input.isEmpty()) return false;
        ItemStack result = FurnaceRecipes.instance().getSmeltingResult(input);
        if (result.isEmpty()) return false;
        ItemStack out = tile.inventory.getStackInSlot(1);
        if (out.isEmpty()) return result.getCount() <= Math.min(result.getMaxStackSize(), tile.inventory.getSlotLimit(1));
        return ItemStack.areItemsEqual(out, result) && ItemStack.areItemStackTagsEqual(out, result)
                && out.getCount() + result.getCount() <= Math.min(out.getMaxStackSize(), tile.inventory.getSlotLimit(1));
    }
    static void tickFurnace(MachineTile tile) {
        ItemStack current = tile.inventory.getStackInSlot(0);
        if (!ItemStack.areItemsEqual(current, tile.cookingInput) || !ItemStack.areItemStackTagsEqual(current, tile.cookingInput)) {
            tile.cookingInput = current.copy();
            if (!tile.cookingInput.isEmpty()) tile.cookingInput.setCount(1);
            tile.cook = 0; tile.markDirty();
        }
        if (!canSmelt(tile)) { if (tile.cook != 0) { tile.cook = 0; tile.markDirty(); } return; }
        if (tile.energy < FURNACE_COST) return; // pause, do not lose progress
        tile.energy -= FURNACE_COST; tile.cook++;
        if (tile.cook >= FURNACE_TIME) {
            ItemStack input = tile.inventory.getStackInSlot(0);
            ItemStack result = FurnaceRecipes.instance().getSmeltingResult(input).copy();
            ItemStack out = tile.inventory.getStackInSlot(1);
            if (out.isEmpty()) tile.inventory.setStackInSlot(1, result); else out.grow(result.getCount());
            input.shrink(1); tile.cook = 0;
        }
        tile.markDirty();
    }
    // Vanilla recipes use the requested items and coal metadata 0.
    static ItemStack processResult(Kind kind, ItemStack input) {
        if (input.isEmpty()) return ItemStack.EMPTY;
        if (kind == Kind.CRUSHER) {
            if (input.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.COBBLESTONE) && input.getMetadata() == 0) return new ItemStack(Blocks.GRAVEL);
            if (input.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.GRAVEL) && input.getMetadata() == 0) return new ItemStack(Blocks.SAND);
            if (input.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.IRON_ORE) && input.getMetadata() == 0) return new ItemStack(Items.IRON_INGOT, 2);
            if (input.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.GOLD_ORE) && input.getMetadata() == 0) return new ItemStack(Items.GOLD_INGOT, 2);
        } else if (kind == Kind.DIESEL_REFINERY) {
            // Preserve the original crude-oil bottle recipe; the liquid bucket path is validated below.
            if (input.getItem() == DieselItems.CRUDE_OIL_BOTTLE || isPetroleumBucket(input)) return new ItemStack(DieselItems.DIESEL_BOTTLE);
        } else if (kind == Kind.COMPRESSOR) {
            if (input.getItem() == Items.COAL && input.getMetadata() == 0) return new ItemStack(Blocks.COAL_BLOCK);
            if (input.getItem() == Items.IRON_INGOT) return new ItemStack(Blocks.IRON_BLOCK);
            if (input.getItem() == Items.GOLD_INGOT) return new ItemStack(Blocks.GOLD_BLOCK);
            if (input.getItem() == Items.CLAY_BALL) return new ItemStack(Blocks.CLAY);
        }
        return ItemStack.EMPTY;
    }
    static int processInputCount(MachineTile tile, ItemStack input) {
        return tile.kind == Kind.COMPRESSOR ? (input.getItem() == Items.CLAY_BALL ? 4 : 9) : 1;
    }
    static boolean outputFits(MachineTile tile, ItemStack result) { return outputFitsSlot(tile, 1, result); }
    private static boolean outputFitsSlot(MachineTile tile, int slot, ItemStack result) {
        if (result.isEmpty() || slot >= tile.inventory.getSlots()) return false;
        ItemStack out = tile.inventory.getStackInSlot(slot);
        if (out.isEmpty()) return result.getCount() <= Math.min(result.getMaxStackSize(), tile.inventory.getSlotLimit(slot));
        return ItemStack.areItemsEqual(out, result) && ItemStack.areItemStackTagsEqual(out, result)
                && out.getCount() + result.getCount() <= Math.min(out.getMaxStackSize(), tile.inventory.getSlotLimit(slot));
    }
    private static void addOutput(MachineTile tile, int slot, ItemStack result) {
        ItemStack out = tile.inventory.getStackInSlot(slot);
        if (out.isEmpty()) tile.inventory.setStackInSlot(slot, result.copy()); else out.grow(result.getCount());
    }
    static void addOutput(MachineTile tile, ItemStack result) { addOutput(tile, 1, result); }

    static boolean isPetroleumBucket(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !NexusPetroleum.isBucket(stack)) return false;
        FluidStack contained = net.minecraftforge.fluids.FluidUtil.getFluidContained(stack);
        return contained != null && contained.getFluid() == NexusPetroleum.PETROLEUM
                && contained.amount >= net.minecraftforge.fluids.Fluid.BUCKET_VOLUME;
    }
    static void tickProcessor(MachineTile tile) {
        ItemStack input = tile.inventory.getStackInSlot(0);
        if (!ItemStack.areItemsEqual(input, tile.cookingInput) || !ItemStack.areItemStackTagsEqual(input, tile.cookingInput)) {
            tile.cookingInput = input.copy();
            if (!tile.cookingInput.isEmpty()) tile.cookingInput.setCount(1);
            tile.cook = 0; tile.markDirty();
        }
        ItemStack result = processResult(tile.kind, input);
        boolean returnEmptyBucket = tile.kind == Kind.DIESEL_REFINERY && isPetroleumBucket(input);
        if (result.isEmpty() || input.getCount() < processInputCount(tile, input) || !outputFits(tile, result)
                || (returnEmptyBucket && !outputFitsSlot(tile, 2, new ItemStack(Items.BUCKET)))) {
            if (tile.cook != 0) { tile.cook = 0; tile.markDirty(); }
            return;
        }
        if (tile.energy < FURNACE_COST) return;
        tile.energy -= FURNACE_COST; tile.cook++;
        if (tile.cook >= FURNACE_TIME) {
            addOutput(tile, result);
            if (returnEmptyBucket) addOutput(tile, 2, new ItemStack(Items.BUCKET));
            input.shrink(processInputCount(tile, input));
            tile.cook = 0;
        }
        tile.markDirty();
    }
    /** A kinetic rotor harvests adjacent flowing-water faces; sources and unloaded neighbors never count. */
    static int flowingWaterFaces(MachineTile tile) {
        int faces = 0;
        for (EnumFacing face : EnumFacing.VALUES) {
            BlockPos p = tile.logicPos().offset(face);
            if (!tile.logicWorld().isBlockLoaded(p)) continue;
            IBlockState state = tile.logicWorld().getBlockState(p);
            if ((state.getBlock() == Blocks.WATER || state.getBlock() == Blocks.FLOWING_WATER)
                    && state.getValue(BlockLiquid.LEVEL) > 0) faces++;
        }
        return faces;
    }

    /** Output is proportional to visible flowing-water contacts and capped at 48 FE/t. */
    static void tickKineticGenerator(MachineTile tile) {
        int faces = flowingWaterFaces(tile);
        generate(tile, Math.min(48, faces * 12));
    }

    /** Wind generation is independent of time and weather, but requires loaded sky access above Y=63. */
    static void tickWindGenerator(MachineTile tile) {
        if (tile.logicPos().getY() < 64 || !tile.logicWorld().provider.hasSkyLight()) return;
        BlockPos skyPos = tile.logicPos().up();
        if (!tile.logicWorld().isBlockLoaded(skyPos) || !tile.logicWorld().canSeeSky(skyPos)) return;
        generate(tile, 16);
    }
    /** Geothermal generation uses an unconsumed vanilla source-lava block directly below. */
    static void tickGeothermalGenerator(MachineTile tile) {
        BlockPos lavaPos = tile.logicPos().down();
        if (!tile.logicWorld().isBlockLoaded(lavaPos)) return;
        IBlockState state = tile.logicWorld().getBlockState(lavaPos);
        if (state.getBlock() == Blocks.LAVA && state.getValue(BlockLiquid.LEVEL) == 0) generate(tile, 24);
    }
    static boolean isFuelGenerator(Kind kind) {
        return kind == Kind.DIESEL_GENERATOR || kind == Kind.ENDER_GENERATOR || kind == Kind.XP_GENERATOR || kind == Kind.MATTER_GENERATOR
                || kind == Kind.ANTIMATTER_GENERATOR || kind == Kind.BIOMASS_GENERATOR || kind == Kind.FUSION_REACTOR
                || kind == Kind.HYDROGEN_GENERATOR || kind == Kind.STEAM_TURBINE || kind == Kind.END_GENERATOR
                || kind == Kind.SINGULARITY_GENERATOR || kind == Kind.QUANTUM_GENERATOR || kind == Kind.DARK_MATTER_GENERATOR
                || kind == Kind.RADIOACTIVE_GENERATOR || kind == Kind.COSMIC_GENERATOR;
    }

    /** Duration is measured in server ticks and only accepts the explicitly supported real items. */
    static int fuelDuration(Kind kind, ItemStack input) {
        if (input == null || input.isEmpty()) return 0;
        net.minecraft.item.Item item = input.getItem();
        switch (kind) {
            case DIESEL_GENERATOR: return item == DieselItems.DIESEL_BOTTLE ? 300 : 0;
            case ENDER_GENERATOR: return item == Items.ENDER_PEARL ? 100 : 0;
            case XP_GENERATOR: return item == Items.EXPERIENCE_BOTTLE ? 80 : 0;
            case MATTER_GENERATOR: return item == NexusFuelItems.MATTER_CELL ? 200 : 0;
            case ANTIMATTER_GENERATOR: return item == NexusFuelItems.ANTIMATTER_CELL ? 200 : 0;
            case BIOMASS_GENERATOR:
                if (item == Items.WHEAT_SEEDS || item == Items.MELON_SEEDS || item == Items.PUMPKIN_SEEDS || item == Items.BEETROOT_SEEDS) return 40;
                if (item == Items.CARROT || item == Items.POTATO || item == Items.BEETROOT || item == Items.REEDS) return 80;
                if (item == Items.WHEAT || item == Items.MELON || item == Items.APPLE || item == Items.BREAD) return 120;
                return 0;
            case FUSION_REACTOR: return item == NexusFuelItems.HYDROGEN_CELL ? 200 : 0;
            case HYDROGEN_GENERATOR: return item == NexusFuelItems.HYDROGEN_CELL ? 100 : 0;
            case STEAM_TURBINE: return item == NexusFuelItems.STEAM_CELL ? 100 : 0;
            case END_GENERATOR: return item == Items.DRAGON_BREATH ? 150 : 0;
            case SINGULARITY_GENERATOR: return item == Items.NETHER_STAR ? 500 : 0;
            case QUANTUM_GENERATOR: return item == Items.DIAMOND ? 200 : 0;
            case DARK_MATTER_GENERATOR: return item == Items.GHAST_TEAR ? 200 : 0;
            case RADIOACTIVE_GENERATOR: return item == NexusFuelItems.RADIOACTIVE_FUEL_CELL ? 600 : 0;
            case COSMIC_GENERATOR: return item == NexusFuelItems.COSMIC_CELL ? 200 : 0;
            default: return 0;
        }
    }

    static int fuelFePerTick(Kind kind) {
        switch (kind) {
            case DIESEL_GENERATOR: return 40;
            case ENDER_GENERATOR: return 32;
            case XP_GENERATOR: return 12;
            case MATTER_GENERATOR: return 20;
            case ANTIMATTER_GENERATOR: return 100;
            case BIOMASS_GENERATOR: return 10;
            case FUSION_REACTOR: return 150;
            case HYDROGEN_GENERATOR: return 35;
            case STEAM_TURBINE: return 60;
            case END_GENERATOR: return 80;
            case SINGULARITY_GENERATOR: return 80;
            case QUANTUM_GENERATOR: return 16;
            case DARK_MATTER_GENERATOR: return 30;
            case RADIOACTIVE_GENERATOR: return 50;
            case COSMIC_GENERATOR: return 40;
            default: return 0;
        }
    }

    private static ItemStack fuelContainer(Kind kind, ItemStack input) {
        if (kind == Kind.XP_GENERATOR) return new ItemStack(Items.GLASS_BOTTLE);
        return input.getItem().getContainerItem(input);
    }

    /** Consumes one real fuel per burn and transactionally returns any container item. */
    static void tickFuelGenerator(MachineTile tile) {
        if (tile.kind == Kind.END_GENERATOR && tile.logicWorld().provider.getDimension() != 1) return;
        int rate = fuelFePerTick(tile.kind);
        if (rate <= 0 || tile.capacity - tile.energy < rate) return;
        if (tile.burn <= 0) {
            ItemStack fuel = tile.inventory.getStackInSlot(0);
            int duration = fuelDuration(tile.kind, fuel);
            if (duration <= 0) return;
            ItemStack remainder = fuelContainer(tile.kind, fuel);
            if (!remainder.isEmpty() && !outputFits(tile, remainder)) return;
            fuel.shrink(1);
            if (fuel.isEmpty()) tile.inventory.setStackInSlot(0, ItemStack.EMPTY);
            if (!remainder.isEmpty()) addOutput(tile, remainder);
            tile.burn = tile.burnTotal = duration;
        }
        tile.burn--;
        generate(tile, rate);
        tile.markDirty();
    }

    /** The dimensional source is passive but only works outside the Overworld. */
    static void tickDimensionalGenerator(MachineTile tile) {
        if (tile.logicWorld().provider.getDimension() != 0) generate(tile, 15);
    }

    static void tickLavaGenerator(MachineTile tile) {
        if (tile.capacity - tile.energy < LAVA_FE_PER_TICK) return;
        if (tile.burn <= 0) {
            ItemStack input = tile.inventory.getStackInSlot(0);
            ItemStack bucket = new ItemStack(Items.BUCKET);
            if (input.isEmpty() || input.getItem() != Items.LAVA_BUCKET || !outputFits(tile, bucket)) return;
            input.shrink(1);
            if (input.isEmpty()) tile.inventory.setStackInSlot(0, ItemStack.EMPTY);
            addOutput(tile, bucket);
            tile.burn = tile.burnTotal = LAVA_BURN_TIME;
        }
        tile.burn--; generate(tile, LAVA_FE_PER_TICK); tile.markDirty();
    }
}
