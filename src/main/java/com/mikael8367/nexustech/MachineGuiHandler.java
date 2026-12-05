package com.mikael8367.nexustech;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import com.mikael8367.nexustech.experiment.tenmachines.ProcessingBlock;
import com.mikael8367.nexustech.experiment.tenmachines.ProcessingContainer;
import com.mikael8367.nexustech.experiment.tenmachines.ProcessingTile;

public final class MachineGuiHandler implements IGuiHandler {
    @Override public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        if (!world.isBlockLoaded(pos)) return null;
        if (id == com.mikael8367.nexustech.digitalmine.DigitalMineRegistry.GUI_ID)
            return com.mikael8367.nexustech.digitalmine.DigitalMineGuiHooks.server(id, player, world, x, y, z);
        if (id == com.mikael8367.nexustech.nuclear.NuclearGuiHooks.GUI_ID)
            return com.mikael8367.nexustech.nuclear.NuclearGuiHooks.server(id, player, world, x, y, z);
        if (id == NexusTech.GUI_TEN_MACHINES) {
            TileEntity tile = world.getTileEntity(pos);
            if (!(tile instanceof ProcessingTile)
                    || !(world.getBlockState(pos).getBlock() instanceof ProcessingBlock)
                    || ((ProcessingBlock)world.getBlockState(pos).getBlock()).kind() != ((ProcessingTile)tile).kind()) return null;
            ProcessingContainer container = new ProcessingContainer(player.inventory, (ProcessingTile)tile);
            return container.canInteractWith(player) ? container : null;
        }
        if (id == NexusTech.GUI_CHUNK_LOADER) {
            TileEntity tile = world.getTileEntity(pos);
            if (!(tile instanceof com.mikael8367.nexustech.chunkloader.ChunkLoaderTile)) return null;
            com.mikael8367.nexustech.chunkloader.ChunkLoaderContainer container =
                    new com.mikael8367.nexustech.chunkloader.ChunkLoaderContainer(player, world, pos);
            return container.canInteractWith(player) ? container : null;
        }
        if (id == 1) {
            TileEntity bridge = world.getTileEntity(pos);
            if (!(bridge instanceof BridgeTile)) return null;
            BridgeContainer container = new BridgeContainer(player, (BridgeTile) bridge);
            return container.canInteractWith(player) ? container : null;
        }
        if (id != 0) return null;
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof MachineTile) || ((MachineTile)tile).kind == MachineTile.Kind.CABLE
                || !(world.getBlockState(pos).getBlock() instanceof MachineBlock)
                || ((MachineBlock) world.getBlockState(pos).getBlock()).kind != ((MachineTile) tile).kind) return null;
        MachineContainer container = new MachineContainer(player.inventory, (MachineTile)tile);
        return container.canInteractWith(player) ? container : null;
    }
    @Override public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return NexusTech.proxy.clientGui(id, player, world, x, y, z);
    }
}
