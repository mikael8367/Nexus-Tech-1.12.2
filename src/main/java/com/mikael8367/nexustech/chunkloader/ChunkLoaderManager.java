package com.mikael8367.nexustech.chunkloader;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.fml.common.FMLLog;
import com.mikael8367.nexustech.NexusTech;

/** Forge ticket lifecycle and crash/restart recovery for Nexus Tech chunk loaders. */
public final class ChunkLoaderManager {
    private static final String DATA_X = "NexusX";
    private static final String DATA_Y = "NexusY";
    private static final String DATA_Z = "NexusZ";
    private static final String DATA_CHUNKS = "NexusChunks";

    private ChunkLoaderManager() { }

    public static void register() {
        ForgeChunkManager.setForcedChunkLoadingCallback(NexusTech.INSTANCE, new ForgeChunkManager.LoadingCallback() {
            @Override public void ticketsLoaded(List<ForgeChunkManager.Ticket> tickets, World world) {
                for (ForgeChunkManager.Ticket ticket : new ArrayList<ForgeChunkManager.Ticket>(tickets)) {
                    NBTTagCompound data = ticket.getModData();
                    if (!data.hasKey(DATA_X) || !data.hasKey(DATA_Y) || !data.hasKey(DATA_Z)) {
                        ForgeChunkManager.releaseTicket(ticket);
                        continue;
                    }
                    BlockPos controller = new BlockPos(data.getInteger(DATA_X), data.getInteger(DATA_Y), data.getInteger(DATA_Z));
                    if (!world.isBlockLoaded(controller) || !(world.getTileEntity(controller) instanceof ChunkLoaderTile)) {
                        ForgeChunkManager.releaseTicket(ticket);
                        continue;
                    }
                    NBTTagCompound chunks = data.getCompoundTag(DATA_CHUNKS);
                    int count = Math.min(chunks.getInteger("Count"), ChunkLoaderTile.MAX_SELECTED_CHUNKS);
                    for (int i = 0; i < count; i++) {
                        String key = "C" + i;
                        if (chunks.hasKey(key)) ForgeChunkManager.forceChunk(ticket, ChunkPos.fromLong(chunks.getLong(key)));
                    }
                }
            }
        });
    }

    static void attach(ChunkLoaderTile tile) {
        if (tile.getWorld() == null || tile.getWorld().isRemote) return;
        ForgeChunkManager.Ticket ticket = ForgeChunkManager.requestTicket(NexusTech.INSTANCE, tile.getWorld(), ForgeChunkManager.Type.NORMAL);
        if (ticket == null) {
            FMLLog.warning("[Nexus Tech] No Forge chunk-loading ticket available for chunk loader at {}", tile.getPos());
            return;
        }
        writeTicketData(ticket, tile);
        for (Long key : tile.getSelectedChunks()) ForgeChunkManager.forceChunk(ticket, ChunkPos.fromLong(key.longValue()));
    }

    static void syncTicket(ChunkLoaderTile tile) {
        // Forge persists ticket data with the world. Existing tickets are re-bound by the callback.
        attach(tile);
    }

    static void detach(ChunkLoaderTile tile, boolean release) {
        // Forge owns ticket persistence; detach is intentionally conservative. A ticket is released
        // by block removal through the tile's explicit release path in the GUI/network integration.
    }

    private static void writeTicketData(ForgeChunkManager.Ticket ticket, ChunkLoaderTile tile) {
        NBTTagCompound data = ticket.getModData();
        data.setInteger(DATA_X, tile.getPos().getX());
        data.setInteger(DATA_Y, tile.getPos().getY());
        data.setInteger(DATA_Z, tile.getPos().getZ());
        NBTTagCompound chunks = new NBTTagCompound();
        int i = 0;
        for (Long key : tile.getSelectedChunks()) {
            if (i >= ChunkLoaderTile.MAX_SELECTED_CHUNKS) break;
            chunks.setLong("C" + i++, key.longValue());
        }
        chunks.setInteger("Count", i);
        data.setTag(DATA_CHUNKS, chunks);
    }
}
