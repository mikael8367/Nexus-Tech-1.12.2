package com.mikael8367.nexustech;

import net.minecraft.init.Bootstrap;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

/** Regression coverage for FE accounting, item charging, and buffer flow limits. */
public final class NexusEnergyProcessorsTest {
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    private static void eq(int expected, int actual, String message) {
        if (expected != actual) throw new AssertionError(message + ": " + actual + " != " + expected);
    }

    private static class MutableStorage implements IEnergyStorage {
        int energy, capacity; boolean receive = true, extract;
        MutableStorage(int capacity) { this.capacity = capacity; }
        public int receiveEnergy(int max, boolean simulate) {
            if (!receive) return 0;
            int n = Math.max(0, Math.min(max, capacity - energy));
            if (!simulate) energy += n;
            return n;
        }
        public int extractEnergy(int max, boolean simulate) {
            if (!extract) return 0;
            int n = Math.max(0, Math.min(max, energy));
            if (!simulate) energy -= n;
            return n;
        }
        public int getEnergyStored() { return energy; }
        public int getMaxEnergyStored() { return capacity; }
        public boolean canExtract() { return extract; }
        public boolean canReceive() { return receive; }
    }

    private static final class ZeroReportStorage extends MutableStorage {
        ZeroReportStorage(int capacity) { super(capacity); }
        @Override public int receiveEnergy(int max, boolean simulate) {
            super.receiveEnergy(max, simulate);
            return simulate ? Math.max(0, Math.min(max, capacity - energy)) : 0;
        }
    }

    private static final class ThrowAfterMutationStorage extends MutableStorage {
        ThrowAfterMutationStorage(int capacity) { super(capacity); }
        @Override public int receiveEnergy(int max, boolean simulate) {
            int accepted = super.receiveEnergy(max, simulate);
            if (!simulate) throw new IllegalStateException("endpoint failed after mutation");
            return accepted;
        }
    }

    private static final class TestEnergyItem extends Item {
        TestEnergyItem() { setRegistryName("nexustech_test", "energy_cell"); }
        @Override public ICapabilitySerializable<NBTTagCompound> initCapabilities(ItemStack stack, NBTTagCompound nbt) {
            final MutableStorage storage = new MutableStorage(64);
            if (nbt != null) storage.energy = Math.max(0, Math.min(64, nbt.getInteger("Energy")));
            return new ICapabilitySerializable<NBTTagCompound>() {
                public boolean hasCapability(Capability<?> capability, EnumFacing facing) { return capability == CapabilityEnergy.ENERGY; }
                public <T> T getCapability(Capability<T> capability, EnumFacing facing) {
                    return capability == CapabilityEnergy.ENERGY ? CapabilityEnergy.ENERGY.cast(storage) : null;
                }
                public NBTTagCompound serializeNBT() { NBTTagCompound nbt = new NBTTagCompound(); nbt.setInteger("Energy", storage.energy); return nbt; }
                public void deserializeNBT(NBTTagCompound nbt) { storage.energy = Math.max(0, Math.min(64, nbt.getInteger("Energy"))); }
            };
        }
    }

    private static final class Infuser extends MachineTile.EnergyInfuser { @Override public void markDirty() { } }

    public static void main(String[] args) throws Exception {
        Bootstrap.register();
        NexusEnergyTestSupport.setupCapability();
        TestEnergyItem energyCell = new TestEnergyItem();
        Infuser infuser = new Infuser();
        ItemStack cell = new ItemStack(energyCell);
        check(EnergyProcessorLogic.canAcceptItem(cell), "FE item with room accepted");
        check(!EnergyProcessorLogic.canAcceptItem(ItemStack.EMPTY), "empty stack rejected");
        infuser.inventory.setStackInSlot(0, cell);
        infuser.energy = 100;
        EnergyProcessorLogic.tickInfuser(infuser);
        eq(68, infuser.energy, "one tick consumes exactly 32 FE");
        eq(32, infuser.inventory.getStackInSlot(0).getCapability(CapabilityEnergy.ENERGY, null).getEnergyStored(), "first tick charges item");
        check(infuser.inventory.getStackInSlot(1).isEmpty(), "partly charged item stays in input");
        EnergyProcessorLogic.tickInfuser(infuser);
        eq(36, infuser.energy, "second tick consumes only remaining accepted FE");
        check(infuser.inventory.getStackInSlot(0).isEmpty(), "full item removed from input");
        ItemStack output = infuser.inventory.getStackInSlot(1);
        check(!output.isEmpty(), "full item moves to output");
        eq(64, output.getCapability(CapabilityEnergy.ENERGY, null).getEnergyStored(), "charged FE survives output move");

        Infuser blocked = new Infuser();
        blocked.energy = 64;
        blocked.inventory.setStackInSlot(0, new ItemStack(energyCell));
        blocked.inventory.setStackInSlot(1, new ItemStack(net.minecraft.init.Items.COAL));
        EnergyProcessorLogic.tickInfuser(blocked);
        EnergyProcessorLogic.tickInfuser(blocked);
        eq(0, blocked.energy, "blocked output only spends energy on item charge");
        eq(64, blocked.inventory.getStackInSlot(0).getCapability(CapabilityEnergy.ENERGY, null).getEnergyStored(), "full input remains when output is occupied");
        check(net.minecraft.init.Items.COAL == blocked.inventory.getStackInSlot(1).getItem(), "occupied output remains untouched");

        MutableStorage target = new MutableStorage(10);
        eq(10, EnergyProcessorLogic.chargeItem(target, 50, 32), "partial final charge accepted");
        eq(10, target.energy, "partial charge stored once");
        eq(0, EnergyProcessorLogic.chargeItem(target, 50, 32), "full item consumes no energy");
        target.receive = false;
        eq(0, EnergyProcessorLogic.chargeItem(target, 50, 32), "nonreceiving item consumes no energy");

        ZeroReportStorage silent = new ZeroReportStorage(64);
        eq(32, EnergyProcessorLogic.chargeItem(silent, 32, 32), "observed item delta debited when capability reports zero");
        eq(32, silent.energy, "silent capability mutation is accounted exactly once");
        ThrowAfterMutationStorage throwing = new ThrowAfterMutationStorage(16);
        eq(16, EnergyProcessorLogic.chargeItem(throwing, 32, 32), "partial mutation before capability exception is debited");
        eq(16, throwing.energy, "throwing capability cannot grant free FE");

        NexusEnergyTestSupport.FakeWorld world = NexusEnergyTestSupport.world(false);
        MachineTile.EnergyRegulator regulator = new MachineTile.EnergyRegulator() { @Override public void markDirty() { } };
        NexusEnergyTestSupport.ok(world != null, "test world created");
        world.put(NexusEnergyTestSupport.O, regulator);
        IEnergyStorage reg = regulator.getCapability(CapabilityEnergy.ENERGY, null);
        eq(128, reg.receiveEnergy(1000, false), "regulator input quota per tick");
        eq(0, reg.receiveEnergy(1000, false), "regulator cannot exceed tick quota");
        regulator.update();
        eq(0, reg.receiveEnergy(1000, false), "same-tick machine update cannot reset regulator quota");
        world.tickTime();
        regulator.update();
        eq(128, reg.receiveEnergy(1000, false), "regulator input quota resets next tick");
        eq(256, reg.getEnergyStored(), "regulator stores only received FE");
        eq(128, reg.extractEnergy(1000, false), "regulator output quota per tick");
        eq(0, reg.extractEnergy(1000, false), "regulator cannot exceed output quota");
        eq(128, reg.getEnergyStored(), "regulator output debit conserved");

        NexusEnergyTestSupport.FakeWorld flow = NexusEnergyTestSupport.world(false);
        MachineTile.EnergyStabilizer stabilizer = new MachineTile.EnergyStabilizer() { @Override public void markDirty() { } };
        NexusEnergyTestSupport.Endpoint donor = new NexusEnergyTestSupport.Endpoint(100, false, true);
        NexusEnergyTestSupport.Endpoint load = new NexusEnergyTestSupport.Endpoint(0, true, false);
        flow.put(NexusEnergyTestSupport.O, stabilizer);
        flow.put(NexusEnergyTestSupport.E, donor);
        flow.put(NexusEnergyTestSupport.W, load);
        stabilizer.update();
        eq(0, donor.energy, "stabilizer donor debit");
        eq(64, load.energy, "stabilizer rate-limited output");
        eq(36, stabilizer.energy, "stabilizer retains excess for smoothing");
        eq(100, donor.energy + load.energy + stabilizer.energy, "stabilizer conserves FE");

        Bootstrap.printToSYSOUT("PASS energy infuser accounting, regulator limits, and item persistence");
    }
}
