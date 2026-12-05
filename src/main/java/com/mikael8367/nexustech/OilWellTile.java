package com.mikael8367.nexustech;

import javax.annotation.Nullable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.BlockFluidBase;
import net.minecraftforge.fluids.FluidActionResult;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;

/** A physical oil well: it pumps only real source blocks below a complete, loaded derrick. */
public final class OilWellTile extends MachineTile implements ITickable {
    private static final int PUMP_COST = 40;
    private static final int MAX_SCAN = 64;
    public static final int PETROLEUM_CAPACITY = 8000;
    private static final int BUCKET_AMOUNT = 1000;
    private final FluidTank petroleum = new FluidTank(PETROLEUM_CAPACITY) {
        @Override public boolean canFillFluidType(FluidStack fluid) {
            return fluid != null && fluid.getFluid() == NexusPetroleum.PETROLEUM;
        }
        @Override public boolean canDrainFluidType(FluidStack fluid) {
            return fluid != null && fluid.getFluid() == NexusPetroleum.PETROLEUM;
        }
        @Override public int fill(FluidStack resource, boolean doFill) {
            if (resource == null) return 0;
            int amount = Math.min(resource.amount, getCapacity() - getFluidAmount());
            amount = amount / BUCKET_AMOUNT * BUCKET_AMOUNT;
            if (amount <= 0) return 0;
            FluidStack wholeBuckets = resource.copy();
            wholeBuckets.amount = amount;
            return super.fill(wholeBuckets, doFill);
        }
        @Override public FluidStack drain(int maxDrain, boolean doDrain) {
            int amount = Math.min(maxDrain, getFluidAmount());
            amount = amount / BUCKET_AMOUNT * BUCKET_AMOUNT;
            return amount <= 0 ? null : super.drain(amount, doDrain);
        }
        @Override public FluidStack drain(FluidStack resource, boolean doDrain) {
            if (resource == null || resource.getFluid() != NexusPetroleum.PETROLEUM) return null;
            return drain(resource.amount, doDrain);
        }
        @Override protected void onContentsChanged() { if (world != null && !world.isRemote) markDirty(); }
    };

    public OilWellTile() { super(Kind.OIL_EXTRACTOR, 20000, 2); }

    @Override public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing side) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY
                || super.hasCapability(capability, side);
    }

    @Override public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing side) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(petroleum);
        return super.getCapability(capability, side);
    }

    /** Preserve stored petroleum as filled Forge buckets when the machine is broken. */
    public void dropStoredPetroleum() {
        if (world == null || world.isRemote || !world.isBlockLoaded(pos)) return;
        while (petroleum.getFluidAmount() >= BUCKET_AMOUNT) {
            FluidStack contents = petroleum.drain(BUCKET_AMOUNT, false);
            if (contents == null || contents.amount != BUCKET_AMOUNT) return;
            ItemStack bucket = FluidUtil.getFilledBucket(contents);
            if (bucket.isEmpty()) return;
            EntityItem drop = new EntityItem(world, pos.getX() + 0.5, pos.getY() + 0.5,
                    pos.getZ() + 0.5, bucket);
            if (!world.spawnEntity(drop)) return;
            petroleum.drain(BUCKET_AMOUNT, true);
        }
    }

    @Override public void update() {
        super.update();
        if (world == null || world.isRemote || !world.isBlockLoaded(pos) || !hasDerrick()) return;
        if (energy < PUMP_COST || petroleum.getCapacity() - petroleum.getFluidAmount() < 1000) return;
        BlockPos source = findTopmostOilSource();
        if (source == null) return;
        IBlockState state = world.getBlockState(source);
        if (state.getBlock() != NexusPetroleum.FLUID_BLOCK || state.getValue(BlockFluidBase.LEVEL) != 0) return;
        // Consume only the exact registered petroleum source block, never a flowing block or arbitrary block.
        if (world.setBlockToAir(source)) {
            petroleum.fill(new FluidStack(NexusPetroleum.PETROLEUM, 1000), true);
            energy -= PUMP_COST;
            markDirty();
        }
    }

    private boolean hasDerrick() {
        // Four iron-bar legs two blocks tall, with an iron-block crown. All checks are loaded-only.
        for (net.minecraft.util.EnumFacing face : net.minecraft.util.EnumFacing.HORIZONTALS) {
            BlockPos lower = pos.up().offset(face), upper = lower.up();
            if (!world.isBlockLoaded(lower) || !world.isBlockLoaded(upper)) return false;
            if (world.getBlockState(lower).getBlock() != Blocks.IRON_BARS
                    || world.getBlockState(upper).getBlock() != Blocks.IRON_BARS) return false;
        }
        BlockPos crown = pos.up(3);
        return world.isBlockLoaded(crown) && world.getBlockState(crown).getBlock() == Blocks.IRON_BLOCK;
    }

    @Nullable private BlockPos findTopmostOilSource() {
        for (int depth = 1; depth <= MAX_SCAN && pos.getY() - depth >= 0; depth++) {
            BlockPos probe = pos.down(depth);
            if (!world.isBlockLoaded(probe)) return null;
            IBlockState state = world.getBlockState(probe);
            if (state.getBlock() == NexusPetroleum.FLUID_BLOCK) {
                return state.getValue(BlockFluidBase.LEVEL) == 0 ? probe : null;
            }
            // The bore may be empty air; any other material ends the bore, so the well cannot tunnel through terrain.
            if (!state.getBlock().isAir(state, world, probe)) return null;
        }
        return null;
    }

    /** Read-only tank telemetry for the GUI; never mutates the fluid inventory. */
    public int petroleumAmount() { return petroleum.getFluidAmount(); }

    /** True only when the same bounded, loaded-only checks used by the pump can succeed now. */
    public boolean canPumpForGui() {
        if (world == null || !world.isBlockLoaded(pos) || energy < PUMP_COST
                || petroleum.getCapacity() - petroleum.getFluidAmount() < 1000 || !hasDerrick()) return false;
        return findTopmostOilSource() != null;
    }

    /** Fill vanilla/Forge universal buckets from this well without losing fluid if the inventory is full. */
    public boolean tryFillBucket(EntityPlayer player, EnumHand hand) {
        if (world == null || world.isRemote || !world.isBlockLoaded(pos)) return false;
        ItemStack held = player.getHeldItem(hand);
        if (held.isEmpty() || petroleum.getFluidAmount() < 1000) return false;
        FluidActionResult result = FluidUtil.tryFillContainer(held, petroleum, 1000, player, true);
        if (!result.isSuccess()) return false;
        ItemStack filled = result.getResult();
        if (held.getCount() == 1) {
            player.setHeldItem(hand, filled);
        } else if (player.inventory.addItemStackToInventory(filled.copy())) {
            // The filled bucket is safely in the inventory; only now consume one empty container.
            held.shrink(1);
        } else {
            EntityItem drop = new EntityItem(player.world, player.posX, player.posY, player.posZ, filled.copy());
            if (!player.world.spawnEntity(drop)) {
                // The world rejected the output entity. Restore the drained fluid and leave
                // the held stack untouched so this operation remains lossless.
                int restored = petroleum.fill(new FluidStack(NexusPetroleum.PETROLEUM, BUCKET_AMOUNT), true);
                if (restored != BUCKET_AMOUNT)
                    throw new IllegalStateException("Could not roll back rejected petroleum bucket output");
                return false;
            }
            held.shrink(1);
        }
        markDirty();
        return true;
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        super.writeToNBT(nbt);
        nbt.setTag("PetroleumTank", petroleum.writeToNBT(new NBTTagCompound()));
        return nbt;
    }

    @Override public void readFromNBT(NBTTagCompound nbt) {
        super.readFromNBT(nbt);
        if (nbt.hasKey("PetroleumTank", 10)) petroleum.readFromNBT(nbt.getCompoundTag("PetroleumTank"));
    }
}
