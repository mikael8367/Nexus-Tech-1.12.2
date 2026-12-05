package com.mikael8367.nexustech.experiment.tenmachines;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

/** Server-authoritative inventory view for every experimental processor. */
public final class ProcessingContainer extends Container {
    private static final int MACHINE_SLOTS = 3;
    private final ProcessingTile tile;
    private final int[] lastFields = { Integer.MIN_VALUE, Integer.MIN_VALUE };

    public ProcessingContainer(InventoryPlayer player, ProcessingTile tile) {
        this.tile = tile;
        addSlotToContainer(new SlotItemHandler(tile.itemHandler(), 0, 56, 39));
        addSlotToContainer(new SlotItemHandler(tile.itemHandler(), 1, 80, 39));
        addSlotToContainer(new SlotItemHandler(tile.itemHandler(), 2, 116, 39) {
            @Override public boolean isItemValid(ItemStack stack) { return false; }
        });
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++)
                addSlotToContainer(new Slot(player, col + row * 9 + 9, 8 + col * 18, 108 + row * 18));
        for (int col = 0; col < 9; col++)
            addSlotToContainer(new Slot(player, col, 8 + col * 18, 162));
    }

    @Override public boolean canInteractWith(EntityPlayer player) {
        return tile.isAvailableForGui() && player.world == tile.getWorld()
                && player.getDistanceSq(tile.getPos().getX() + .5, tile.getPos().getY() + .5,
                        tile.getPos().getZ() + .5) <= 64.0;
    }

    @Override public void addListener(IContainerListener listener) {
        super.addListener(listener);
        listener.sendWindowProperty(this, 0, tile.guiField(0));
        listener.sendWindowProperty(this, 1, tile.guiField(1));
        lastFields[0] = tile.guiField(0);
        lastFields[1] = tile.guiField(1);
    }

    @Override public void detectAndSendChanges() {
        super.detectAndSendChanges();
        for (int field = 0; field < 2; field++) {
            int value = tile.guiField(field);
            if (lastFields[field] != value) {
                for (IContainerListener listener : listeners) listener.sendWindowProperty(this, field, value);
                lastFields[field] = value;
            }
        }
    }

    @Override public void updateProgressBar(int id, int value) {
        if (id == 0 || id == 1) tile.setGuiField(id, value);
    }

    /**
     * Container.mergeItemStack mutates the object returned by Slot.getStack(). An
     * item-handler slot returns a copy, so use simulate/commit insertion instead.
     */
    private int insertIntoMachine(ItemStack playerStack) {
        if (playerStack.isEmpty()) return 0;
        int before = playerStack.getCount();
        ItemStack remaining = playerStack.copy();
        for (int machineSlot = 0; machineSlot < 2 && !remaining.isEmpty(); machineSlot++) {
            if (!tile.itemHandler().isItemValid(machineSlot, remaining)) continue;
            ItemStack simulated = tile.itemHandler().insertItem(machineSlot, remaining, true);
            if (simulated.getCount() >= remaining.getCount()) continue;
            remaining = tile.itemHandler().insertItem(machineSlot, remaining, false);
        }
        int moved = before - remaining.getCount();
        if (moved > 0) playerStack.shrink(moved);
        return moved;
    }

    @Override public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        if (index < 0 || index >= inventorySlots.size() || !canInteractWith(player)) return ItemStack.EMPTY;
        Slot source = inventorySlots.get(index);
        if (!source.getHasStack()) return ItemStack.EMPTY;
        ItemStack sourceStack = source.getStack();
        ItemStack original = sourceStack.copy();
        if (index < MACHINE_SLOTS) {
            if (!mergeItemStack(sourceStack, MACHINE_SLOTS, inventorySlots.size(), true)) return ItemStack.EMPTY;
            int moved = original.getCount() - sourceStack.getCount();
            if (moved <= 0) return ItemStack.EMPTY;
            // Removing through the item handler (not by replacing a copy returned by it)
            // keeps output extraction authoritative and prevents lost/duplicated remainders.
            ItemStack extracted = source.decrStackSize(moved);
            if (extracted.isEmpty()) return ItemStack.EMPTY;
            source.onTake(player, extracted);
            return original;
        }

        int movedToMachine = insertIntoMachine(sourceStack);
        boolean moved = movedToMachine > 0;
        if (!moved) {
            if (index < MACHINE_SLOTS + 27)
                moved = mergeItemStack(sourceStack, MACHINE_SLOTS + 27, inventorySlots.size(), false);
            else
                moved = mergeItemStack(sourceStack, MACHINE_SLOTS, MACHINE_SLOTS + 27, false);
        }
        if (!moved || sourceStack.getCount() == original.getCount()) return ItemStack.EMPTY;
        if (sourceStack.isEmpty()) source.putStack(ItemStack.EMPTY);
        else source.onSlotChanged();
        source.onTake(player, sourceStack);
        return original;
    }
}
