package com.mikael8367.nexustech.chunkloader;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeChunkManager;
import net.minecraftforge.fml.common.FMLLog;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.event.world.WorldEvent;
import com.mikael8367.nexustech.NexusTech;

/** Owns one Forge ticket per loader and restores it from Forge's saved ticket data. */
@Mod.EventBusSubscriber(modid = NexusTech.MODID)
public final class ChunkLoaderManager {
    private static final String DATA_X = "NexusX";
    private static final String DATA_Y = "NexusY";
    private static final String DATA_Z = "NexusZ";
    private static final String DATA_CHUNKS = "NexusChunks";
    private static final Map<String, ForgeChunkManager.Ticket> TICKETS = new HashMap<String, ForgeChunkManager.Ticket>();

    private ChunkLoaderManager() { }

    @SubscribeEvent public static void onWorldUnload(WorldEvent.Unload event) {
        World world = event.getWorld();
        if (world.isRemote) return;
        int dimension = world.provider.getDimension();
        String prefix = dimension + ":";
        java.util.Iterator<String> iterator = TICKETS.keySet().iterator();
        while (iterator.hasNext()) if (iterator.next().startsWith(prefix)) iterator.remove();
    }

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
                    NBTTagCompound chunks = data.getCompoundTag(DATA_CHUNKS);
                    int count = Math.min(Math.max(0, chunks.getInteger("Count")), ChunkLoaderTile.MAX_SELECTED_CHUNKS);
                    if (count == 0) {
                        ForgeChunkManager.releaseTicket(ticket);
                        continue;
                    }
                    TICKETS.put(key(world, controller), ticket);
                    for (int i = 0; i < count; i++) {
                        String entry = "C" + i;
                        if (chunks.hasKey(entry)) ForgeChunkManager.forceChunk(ticket, unpackChunk(chunks.getLong(entry)));
                    }
                }
            }
        });
    }

    static void attach(ChunkLoaderTile tile) {
        if (tile.getWorld() == null || tile.getWorld().isRemote) return;
        if (tile.getSelectedCount() == 0) { detach(tile, true); return; }
        String key = key(tile.getWorld(), tile.getPos());
        ForgeChunkManager.Ticket ticket = TICKETS.get(key);
        if (ticket == null) {
            ticket = ForgeChunkManager.requestTicket(NexusTech.INSTANCE, tile.getWorld(), ForgeChunkManager.Type.NORMAL);
            if (ticket == null) {
                FMLLog.log.warn("[Nexus Tech] Forge refused a chunk-loading ticket at {}", tile.getPos());
                return;
            }
            TICKETS.put(key, ticket);
        }
        updateTicket(ticket, tile);
    }

    static void syncTicket(ChunkLoaderTile tile) {
        if (tile.getWorld() == null || tile.getWorld().isRemote) return;
        attach(tile);
    }

    static void detach(ChunkLoaderTile tile, boolean release) {
        if (tile.getWorld() == null || tile.getWorld().isRemote) return;
        String key = key(tile.getWorld(), tile.getPos());
        ForgeChunkManager.Ticket ticket = TICKETS.get(key);
        if (release && ticket != null) {
            TICKETS.remove(key);
            ForgeChunkManager.releaseTicket(ticket);
        }
    }

    private static void updateTicket(ForgeChunkManager.Ticket ticket, ChunkLoaderTile tile) {
        NBTTagCompound data = ticket.getModData();
        data.setInteger(DATA_X, tile.getPos().getX());
        data.setInteger(DATA_Y, tile.getPos().getY());
        data.setInteger(DATA_Z, tile.getPos().getZ());
        NBTTagCompound chunks = new NBTTagCompound();
        int i = 0;
        for (Long packed : tile.getSelectedChunks()) {
            if (i >= ChunkLoaderTile.MAX_SELECTED_CHUNKS) break;
            ChunkPos chunkPos = unpackChunk(packed.longValue());
            chunks.setLong("C" + i++, ChunkPos.asLong(chunkPos.x, chunkPos.z));
        }
        chunks.setInteger("Count", i);
        data.setTag(DATA_CHUNKS, chunks);
        for (ChunkPos forced : new ArrayList<ChunkPos>(ticket.getChunkList())) ForgeChunkManager.unforceChunk(ticket, forced);
        for (Long packed : tile.getSelectedChunks()) {
            if (ticket.getChunkList().size() >= ChunkLoaderTile.MAX_SELECTED_CHUNKS) break;
            ForgeChunkManager.forceChunk(ticket, unpackChunk(packed.longValue()));
        }
    }

    private static ChunkPos unpackChunk(long packed) {
        return new ChunkPos((int)packed, (int)(packed >> 32));
    }

    private static String key(World world, BlockPos pos) {
        return world.provider.getDimension() + ":" + pos.getX() + ":" + pos.getY() + ":" + pos.getZ();
    }
}
