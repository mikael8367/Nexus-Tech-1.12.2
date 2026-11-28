package com.mikael8367.nexustech;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Portable, persistent FE storage; may be charged and discharged by Forge Energy consumers. */
public final class EnergyCellItem extends Item {
    public static final int CAPACITY = 100000;
    public static final int TRANSFER_LIMIT = 1000;

    public EnergyCellItem() {
        setRegistryName(NexusTech.MODID, "fe_cell");
        setUnlocalizedName(NexusTech.MODID + ".fe_cell");
        setMaxStackSize(1);
        setCreativeTab(NexusTech.CREATIVE_TAB);
    }

    @Override
    public net.minecraftforge.common.capabilities.ICapabilityProvider initCapabilities(ItemStack stack, @Nullable NBTTagCompound nbt) {
        return new StorageProvider(nbt);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        IEnergyStorage storage = stack.getCapability(CapabilityEnergy.ENERGY, null);
        if (storage != null) tooltip.add(TextFormatting.GRAY + "FE: " + storage.getEnergyStored() + " / " + storage.getMaxEnergyStored());
    }

    private static final class StorageProvider implements ICapabilitySerializable<NBTTagCompound> {
        private final Storage storage;
        StorageProvider(@Nullable NBTTagCompound nbt) {
            storage = new Storage();
            if (nbt != null) storage.deserializeNBT(nbt);
        }
        @Override public boolean hasCapability(Capability<?> capability, @Nullable net.minecraft.util.EnumFacing facing) {
            return capability == CapabilityEnergy.ENERGY;
        }
        @Override @Nullable public <T> T getCapability(Capability<T> capability, @Nullable net.minecraft.util.EnumFacing facing) {
            return capability == CapabilityEnergy.ENERGY ? CapabilityEnergy.ENERGY.cast(storage) : null;
        }
        @Override public NBTTagCompound serializeNBT() { return storage.serializeNBT(); }
        @Override public void deserializeNBT(NBTTagCompound nbt) { storage.deserializeNBT(nbt); }
    }

    private static final class Storage implements IEnergyStorage {
        private int energy;
        @Override public int receiveEnergy(int maxReceive, boolean simulate) {
            if (maxReceive <= 0) return 0;
            int accepted = Math.min(Math.min(maxReceive, TRANSFER_LIMIT), CAPACITY - energy);
            if (!simulate) energy += accepted;
            return accepted;
        }
        @Override public int extractEnergy(int maxExtract, boolean simulate) {
            if (maxExtract <= 0) return 0;
            int extracted = Math.min(Math.min(maxExtract, TRANSFER_LIMIT), energy);
            if (!simulate) energy -= extracted;
            return extracted;
        }
        @Override public int getEnergyStored() { return energy; }
        @Override public int getMaxEnergyStored() { return CAPACITY; }
        @Override public boolean canExtract() { return energy > 0; }
        @Override public boolean canReceive() { return energy < CAPACITY; }
        NBTTagCompound serializeNBT() {
            NBTTagCompound tag = new NBTTagCompound();
            tag.setInteger("Energy", energy);
            return tag;
        }
        void deserializeNBT(NBTTagCompound tag) {
            energy = Math.max(0, Math.min(CAPACITY, tag.getInteger("Energy")));
        }
    }
}
