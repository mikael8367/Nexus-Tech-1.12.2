package com.mikael8367.nexustech.experiment.tenmachines;

import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Lightweight, texture-free screen shared by the ten experimental machines. */
@SideOnly(Side.CLIENT)
public final class ProcessingGui extends GuiContainer {
    private final ProcessingTile tile;

    public ProcessingGui(InventoryPlayer player, ProcessingTile tile) {
        super(new ProcessingContainer(player, tile));
        this.tile = tile;
        xSize = 176;
        ySize = 190;
    }

    @Override protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        drawDefaultBackground();
        drawRect(guiLeft, guiTop, guiLeft + xSize, guiTop + ySize, 0xFF555555);
        drawRect(guiLeft + 1, guiTop + 1, guiLeft + xSize - 1, guiTop + ySize - 1, 0xFFC6C6C6);
        drawRect(guiLeft + 5, guiTop + 5, guiLeft + xSize - 5, guiTop + 70, 0xFFB0B0B0);
        drawRect(guiLeft + 5, guiTop + 91, guiLeft + xSize - 5, guiTop + ySize - 5, 0xFFB0B0B0);
        drawSlotBackground(guiLeft + 55, guiTop + 38);
        drawSlotBackground(guiLeft + 79, guiTop + 38);
        drawSlotBackground(guiLeft + 115, guiTop + 38);
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++) drawSlotBackground(guiLeft + 7 + col * 18, guiTop + 107 + row * 18);
        for (int col = 0; col < 9; col++) drawSlotBackground(guiLeft + 7 + col * 18, guiTop + 161);
    }

    private void drawSlotBackground(int x, int y) {
        drawRect(x, y, x + 18, y + 18, 0xFF555555);
        drawRect(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }

    @Override protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        String title = I18n.format("tile.nexustech." + tile.kind().id + ".name");
        fontRenderer.drawString(title, 8, 6, 0x404040);
        fontRenderer.drawString(I18n.format("gui.nexustech.processing.energy", tile.energyStored(), ProcessingTile.CAPACITY),
                8, 19, 0x404040);
        fontRenderer.drawString(I18n.format("gui.nexustech.processing.progress"), 98, 29, 0x404040);
        int energyWidth = Math.max(0, Math.min(78, tile.energyStored() * 78 / ProcessingTile.CAPACITY));
        drawRect(8, 30, 86, 35, 0xFF444444);
        if (energyWidth > 0) drawRect(9, 31, 9 + energyWidth, 34, 0xFF36A852);
        drawRect(98, 39, 116, 47, 0xFF444444);
        int progressWidth = Math.max(0, Math.min(16, tile.progress() * 16 / ProcessingTile.TICKS));
        if (progressWidth > 0) drawRect(99, 40, 99 + progressWidth, 46, 0xFFE0B52A);
        fontRenderer.drawString(I18n.format("gui.nexustech.processing.progress.value", tile.progress(), ProcessingTile.TICKS),
                119, 40, 0x404040);
        fontRenderer.drawString(I18n.format("gui.nexustech.processing.input"), 50, 60, 0x404040);
        if (tile.kind().required(1) > 0)
            fontRenderer.drawString(I18n.format("gui.nexustech.processing.catalyst"), 80, 60, 0x404040);
        fontRenderer.drawString(I18n.format("gui.nexustech.processing.output"), 115, 60, 0x404040);
        fontRenderer.drawString(I18n.format("container.inventory"), 8, 96, 0x404040);
    }
}
