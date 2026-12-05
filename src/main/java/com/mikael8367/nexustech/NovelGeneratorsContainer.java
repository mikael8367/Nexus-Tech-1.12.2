package com.mikael8367.nexustech;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;
import com.mikael8367.nexustech.NovelGeneratorsTile.GeneratorTile;

    public final class NovelGeneratorsContainer extends Container {
        final GeneratorTile tile;
        private final int[] last = { Integer.MIN_VALUE, Integer.MIN_VALUE };
        public NovelGeneratorsContainer(InventoryPlayer player, GeneratorTile tile) {
            this.tile = tile;
            if (tile.type.fuel != null) addSlotToContainer(new SlotItemHandler(tile.inventory, 0, 80, 35));
            for (int row = 0; row < 3; row++) for (int col = 0; col < 9; col++)
                addSlotToContainer(new Slot(player, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            for (int col = 0; col < 9; col++) addSlotToContainer(new Slot(player, col, 8 + col * 18, 142));
        }
        @Override public boolean canInteractWith(EntityPlayer player) {
            return tile.getWorld() != null && !tile.isInvalid() && tile.getWorld().isBlockLoaded(tile.getPos())
                    && tile.getWorld().getTileEntity(tile.getPos()) == tile
                    && player.getDistanceSq(tile.getPos().getX() + .5, tile.getPos().getY() + .5, tile.getPos().getZ() + .5) <= 64.0;
        }
        private int field(int index) { return index == 0 ? tile.getEnergy() : tile.getBurn(); }
        private void sendField(IContainerListener listener, int field, int value) {
            listener.sendWindowProperty(this, field * 2, value & 0xffff);
            listener.sendWindowProperty(this, field * 2 + 1, (value >>> 16) & 0xffff);
        }
        @Override public void addListener(IContainerListener listener) {
            super.addListener(listener);
            for (int i = 0; i < 2; i++) sendField(listener, i, field(i));
        }
        @Override public void detectAndSendChanges() {
            super.detectAndSendChanges();
            for (int i = 0; i < 2; i++) {
                int value = field(i);
                if (last[i] != value) { for (IContainerListener listener : listeners) sendField(listener, i, value); last[i] = value; }
            }
        }
        @Override public void updateProgressBar(int id, int value) {
            if (id < 0 || id >= 4) return;
            int field = id / 2, old = field(field);
            tile.setClientField(field, (id & 1) == 0 ? (old & 0xffff0000) | (value & 0xffff) : (old & 0xffff) | ((value & 0xffff) << 16));
        }
        @Override public ItemStack transferStackInSlot(EntityPlayer player, int index) { return ItemStack.EMPTY; }
    }
