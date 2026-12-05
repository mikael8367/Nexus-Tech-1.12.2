package com.mikael8367.nexustech.chunkloader;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.BlockPos;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraftforge.common.util.Constants;

/** Persistent state for a Nexus Tech chunk loader. All mutations are server-side. */
public class ChunkLoaderTile extends TileEntity {
    public static final int MAX_SELECTED_CHUNKS = 16;
    private final Set<Long> selectedChunks = new LinkedHashSet<Long>();
    private UUID owner;

    public UUID getOwner() { return owner; }
    public boolean mayConfigure(UUID player) { return owner == null || owner.equals(player); }
    public int getSelectedCount() { return selectedChunks.size(); }
    public Set<Long> getSelectedChunks() { return new LinkedHashSet<Long>(selectedChunks); }

    public boolean toggleChunk(int chunkX, int chunkZ, UUID player) {
        if (world == null || world.isRemote || !mayConfigure(player)) return false;
        ChunkPos target = new ChunkPos(chunkX, chunkZ);
        ChunkPos origin = new ChunkPos(pos);
        if (target.equals(origin)) return false;
        long key = ChunkPos.asLong(chunkX, chunkZ);
        if (selectedChunks.contains(key)) {
            selectedChunks.remove(key);
            ChunkLoaderManager.syncTicket(this);
            markDirty();
            world.notifyBlockUpdate(pos, world.getBlockState(pos), world.getBlockState(pos), 3);
            return true;
        }
        if (selectedChunks.size() >= MAX_SELECTED_CHUNKS) return false;
        if (owner == null) owner = player;
        selectedChunks.add(key);
        ChunkLoaderManager.syncTicket(this);
        markDirty();
        world.notifyBlockUpdate(pos, world.getBlockState(pos), world.getBlockState(pos), 3);
        return true;
    }

    @Override public void onLoad() {
        super.onLoad();
        if (world != null && !world.isRemote && !selectedChunks.isEmpty()) ChunkLoaderManager.attach(this);
    }

    @Override public void onChunkUnload() {
        if (world != null && !world.isRemote) ChunkLoaderManager.detach(this, false);
        super.onChunkUnload();
    }


    public void release() {
        if (world != null && !world.isRemote) ChunkLoaderManager.detach(this, true);
    }

    @Override public NBTTagCompound getUpdateTag() { return writeToNBT(new NBTTagCompound()); }

    @Override public void handleUpdateTag(NBTTagCompound tag) { readFromNBT(tag); }

    @Override public SPacketUpdateTileEntity getUpdatePacket() { return new SPacketUpdateTileEntity(pos, 1, getUpdateTag()); }

    @Override public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) { readFromNBT(packet.getNbtCompound()); }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (owner != null) tag.setString("Owner", owner.toString());
        NBTTagList list = new NBTTagList();
        for (Long key : selectedChunks) {
            NBTTagCompound entry = new NBTTagCompound();
            entry.setLong("Chunk", key.longValue());
            list.appendTag(entry);
        }
        tag.setTag("SelectedChunks", list);
        return tag;
    }

    @Override public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        owner = null;
        if (tag.hasKey("Owner")) {
            try { owner = UUID.fromString(tag.getString("Owner")); }
            catch (IllegalArgumentException ignored) { owner = null; }
        }
        selectedChunks.clear();
        NBTTagList list = tag.getTagList("SelectedChunks", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount() && selectedChunks.size() < MAX_SELECTED_CHUNKS; i++)
            selectedChunks.add(list.getCompoundTagAt(i).getLong("Chunk"));
    }
}
