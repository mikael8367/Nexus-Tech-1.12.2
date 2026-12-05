package com.mikael8367.nexustech.chunkloader;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.Item;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.GameRegistry;
import com.mikael8367.nexustech.NexusTech;

public class ChunkLoaderBlock extends Block {
    public ChunkLoaderBlock() {
        super(Material.IRON);
        setRegistryName(new ResourceLocation(NexusTech.MODID, "chunk_loader"));
        setUnlocalizedName(NexusTech.MODID + ".chunk_loader");
        setHardness(3.0F);
        setResistance(10.0F);
        setCreativeTab(NexusTech.CREATIVE_TAB);
    }

    @Override public boolean hasTileEntity(IBlockState state) { return true; }
    @Override public TileEntity createTileEntity(World world, IBlockState state) { return new ChunkLoaderTile(); }
    @Override public EnumBlockRenderType getRenderType(IBlockState state) { return EnumBlockRenderType.MODEL; }

    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
            EntityPlayer player, EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof ChunkLoaderTile && ((ChunkLoaderTile) tile).mayConfigure(player.getUniqueID()))
                openClientGui(pos);
            return true;
        }
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof ChunkLoaderTile)) return false;
        ChunkLoaderTile loader = (ChunkLoaderTile) tile;
        if (!loader.mayConfigure(player.getUniqueID())) {
            player.sendMessage(new net.minecraft.util.text.TextComponentTranslation("message.nexustech.chunk_loader.not_owner"));
            return true;
        }
        player.sendMessage(new net.minecraft.util.text.TextComponentTranslation(
                "message.nexustech.chunk_loader.status", loader.getSelectedCount(), ChunkLoaderTile.MAX_SELECTED_CHUNKS));
        return true;
    }

    @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
    private static void openClientGui(BlockPos pos) {
        net.minecraft.client.Minecraft.getMinecraft().displayGuiScreen(new ChunkLoaderGui(pos));
    }

    @Override public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof ChunkLoaderTile) ((ChunkLoaderTile) tile).release();
        super.breakBlock(world, pos, state);
    }
}
