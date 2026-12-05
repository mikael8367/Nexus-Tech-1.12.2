package com.mikael8367.nexustech.chunkloader;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class ChunkLoaderContainer extends Container {
    private final EntityPlayer player;
    private final World world;
    private final BlockPos pos;

    public ChunkLoaderContainer(EntityPlayer player, World world, BlockPos pos) {
        this.player = player;
        this.world = world;
        this.pos = pos;
    }

    @Override public boolean canInteractWith(EntityPlayer candidate) {
        return candidate == player && world.isBlockLoaded(pos)
                && candidate.getDistanceSq(pos) <= 64.0D
                && world.getTileEntity(pos) instanceof ChunkLoaderTile;
    }
}