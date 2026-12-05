package com.mikael8367.nexustech.chunkloader;

import java.io.IOException;
import java.util.Set;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.client.Minecraft;
import com.mikael8367.nexustech.NexusTech;

public class ChunkLoaderGui extends GuiScreen {
    private final BlockPos controller;
    private final int centerX, centerZ;
    private static final int CELL = 18;
    private static final int RADIUS = 4;
    private int gridLeft, gridTop;

    public ChunkLoaderGui(BlockPos controller) {
        this.controller = controller;
        ChunkPos center = new ChunkPos(controller);
        centerX = center.x;
        centerZ = center.z;
    }

    @Override public void initGui() {
        gridLeft = (width - (RADIUS * 2 + 1) * CELL) / 2;
        gridTop = (height - (RADIUS * 2 + 1) * CELL) / 2;
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawCenteredString(fontRenderer, "Nexus Tech - Chunk Loader", width / 2, gridTop - 34, 0xFFFFFF);
        drawCenteredString(fontRenderer, "Select up to 16 chunks", width / 2, gridTop - 20, 0xAAAAAA);
        Set<Long> selected = selectedChunks();
        for (int dz = -RADIUS; dz <= RADIUS; dz++) {
            for (int dx = -RADIUS; dx <= RADIUS; dx++) {
                int cx = centerX + dx, cz = centerZ + dz;
                int x = gridLeft + (dx + RADIUS) * CELL;
                int y = gridTop + (dz + RADIUS) * CELL;
                boolean active = selected.contains(ChunkPos.asLong(cx, cz));
                boolean origin = dx == 0 && dz == 0;
                int color = origin ? 0xFFB08020 : active ? 0xFF287A38 : 0xFF444444;
                drawRect(x, y, x + CELL - 2, y + CELL - 2, color);
                if (origin) drawCenteredString(fontRenderer, "X", x + 8, y + 4, 0xFFFFFF);
            }
        }
        drawCenteredString(fontRenderer, "Selected: " + selected.size() + "/16", width / 2,
                gridTop + (RADIUS * 2 + 1) * CELL + 8, 0xFFFFFF);
        drawCenteredString(fontRenderer, "Tap a cell to load/unload it", width / 2,
                gridTop + (RADIUS * 2 + 1) * CELL + 21, 0xAAAAAA);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @SuppressWarnings("unchecked")
    private Set<Long> selectedChunks() {
        if (mc.world == null || !mc.world.isBlockLoaded(controller)) return java.util.Collections.emptySet();
        if (!(mc.world.getTileEntity(controller) instanceof ChunkLoaderTile)) return java.util.Collections.emptySet();
        return ((ChunkLoaderTile) mc.world.getTileEntity(controller)).getSelectedChunks();
    }

    @Override protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (mouseButton != 0) return;
        int dx = (mouseX - gridLeft) / CELL - RADIUS;
        int dz = (mouseY - gridTop) / CELL - RADIUS;
        if (mouseX < gridLeft || mouseY < gridTop || dx < -RADIUS || dx > RADIUS || dz < -RADIUS || dz > RADIUS) return;
        if (dx == 0 && dz == 0) return;
        if ((mouseX - gridLeft) % CELL >= CELL - 2 || (mouseY - gridTop) % CELL >= CELL - 2) return;
        NexusTech.NETWORK.sendToServer(new PacketToggleChunk(controller, centerX + dx, centerZ + dz));
    }

    @Override public boolean doesGuiPauseGame() { return false; }
}