package com.mikael8367.nexustech;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.BlockFluidClassic;

/** Registry and public compatibility API for the petroleum fluid. */
public final class NexusPetroleum {
    private static final String NAME = "nexustech_petroleum";
    private static final ResourceLocation WATER_STILL = new ResourceLocation("minecraft", "blocks/water_still");
    private static final ResourceLocation WATER_FLOW = new ResourceLocation("minecraft", "blocks/water_flow");

    public static final Fluid PETROLEUM = new Fluid(NAME, WATER_STILL, WATER_FLOW)
            .setUnlocalizedName(NAME)
            .setDensity(950)
            .setViscosity(2200)
            .setTemperature(300)
            .setColor(0xFF352719);

    /*
     * Do not instantiate BlockFluidClassic in a static field initializer.
     * Its constructor creates a FluidStack and Forge rejects that stack until
     * PETROLEUM has been registered in FluidRegistry.
     */
    public static BlockFluidClassic FLUID_BLOCK;
    private static boolean registered;

    private NexusPetroleum() { }

    private static BlockFluidClassic createBlock() {
        return (BlockFluidClassic) new BlockFluidClassic(PETROLEUM, Material.WATER)
                .setRegistryName(NexusTech.MODID, NAME)
                .setUnlocalizedName(NexusTech.MODID + "." + NAME)
                .setCreativeTab(NexusTech.CREATIVE_TAB);
    }

    /** Register the fluid before constructing its block; called during pre-initialization. */
    public static synchronized void register() {
        if (registered) return;

        Fluid existing = FluidRegistry.getFluid(NAME);
        if (existing != null && existing != PETROLEUM) {
            throw new IllegalStateException("Fluid registry name already occupied: " + NAME);
        }
        if (existing == null && !FluidRegistry.registerFluid(PETROLEUM)) {
            throw new IllegalStateException("Could not register fluid: " + NAME);
        }
        if (!FluidRegistry.addBucketForFluid(PETROLEUM)) {
            throw new IllegalStateException("Could not register universal bucket for: " + NAME);
        }

        // BlockFluidClassic constructs a FluidStack internally, so this must
        // happen strictly after FluidRegistry.registerFluid above.
        FLUID_BLOCK = createBlock();
        registered = true;
    }

    /** Returns true only when Forge's universal bucket contains this fluid. */
    public static boolean isBucket(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return false;
        FluidStack contained = FluidUtil.getFluidContained(stack);
        return contained != null && contained.getFluid() == PETROLEUM;
    }
}
