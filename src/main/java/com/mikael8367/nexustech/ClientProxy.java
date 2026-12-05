package com.mikael8367.nexustech;

import net.minecraft.block.Block;
import com.mikael8367.nexustech.experiment.tenmachines.ExperimentalClientModels;
import com.mikael8367.nexustech.experiment.tenmachines.ProcessingBlock;
import com.mikael8367.nexustech.experiment.tenmachines.ProcessingContainer;
import com.mikael8367.nexustech.experiment.tenmachines.ProcessingGui;
import com.mikael8367.nexustech.experiment.tenmachines.ProcessingTile;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = NexusTech.MODID, value = Side.CLIENT)
public class ClientProxy extends CommonProxy {
    @SubscribeEvent public static void models(ModelRegistryEvent event) {
        ExperimentalClientModels.registerModels();
        for (Block block : ModRegistry.BLOCKS) ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(block), 0, new ModelResourceLocation(block.getRegistryName(), "inventory"));
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(ModRegistry.BRIDGE), 0, new ModelResourceLocation(ModRegistry.BRIDGE.getRegistryName(), "inventory"));
        ModelLoader.setCustomStateMapper(NexusPetroleum.FLUID_BLOCK, new StateMapperBase() {
            @Override
            protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                return new ModelResourceLocation("forge:fluid", NexusPetroleum.PETROLEUM.getName());
            }
        });
        for (Item fuel : new Item[] { NexusFuelItems.MATTER_CELL, NexusFuelItems.ANTIMATTER_CELL, NexusFuelItems.HYDROGEN_CELL, NexusFuelItems.STEAM_CELL, NexusFuelItems.RADIOACTIVE_FUEL_CELL, NexusFuelItems.COSMIC_CELL, DieselItems.CRUDE_OIL_BOTTLE, DieselItems.DIESEL_BOTTLE, GuideBookItem.GUIDE_BOOK })
            ModelLoader.setCustomModelResourceLocation(fuel, 0, new ModelResourceLocation(fuel.getRegistryName(), "inventory"));
    }
    @Override public Object clientGui(int id, EntityPlayer player, World world, int x, int y, int z) {
        if (id == com.mikael8367.nexustech.digitalmine.DigitalMineRegistry.GUI_ID)
            return com.mikael8367.nexustech.digitalmine.DigitalMineClient.gui(id, player, world, x, y, z);
        if (id == com.mikael8367.nexustech.nuclear.NuclearGuiHooks.GUI_ID)
            return com.mikael8367.nexustech.nuclear.NuclearClient.gui(id, player, world, x, y, z);
        BlockPos pos = new BlockPos(x, y, z);
        if (!world.isBlockLoaded(pos)) return null;
        if (id == com.mikael8367.nexustech.digitalmine.DigitalMineRegistry.GUI_ID)
            return com.mikael8367.nexustech.digitalmine.DigitalMineClient.gui(id, player, world, x, y, z);
        if (id == com.mikael8367.nexustech.nuclear.NuclearGuiHooks.GUI_ID)
            return com.mikael8367.nexustech.nuclear.NuclearClient.gui(id, player, world, x, y, z);
        if (id == NexusTech.GUI_TEN_MACHINES) {
            TileEntity tile = world.getTileEntity(pos);
            if (!(tile instanceof ProcessingTile)
                    || !(world.getBlockState(pos).getBlock() instanceof ProcessingBlock)
                    || ((ProcessingBlock)world.getBlockState(pos).getBlock()).kind() != ((ProcessingTile)tile).kind()) return null;
            ProcessingContainer container = new ProcessingContainer(player.inventory, (ProcessingTile)tile);
            return container.canInteractWith(player)
                    ? new ProcessingGui(player.inventory, (ProcessingTile)tile) : null;
        }
        if (id == 1) {
            TileEntity bridge = world.getTileEntity(pos);
            return bridge instanceof BridgeTile ? new BridgeGui(player, (BridgeTile) bridge) : null;
        }
        if (id != 0) return null;
        TileEntity tile = world.getTileEntity(pos);
        if (!(tile instanceof MachineTile) || ((MachineTile) tile).kind == MachineTile.Kind.CABLE
                || !(world.getBlockState(pos).getBlock() instanceof MachineBlock)
                || ((MachineBlock) world.getBlockState(pos).getBlock()).kind != ((MachineTile) tile).kind) return null;
        MachineContainer container = new MachineContainer(player.inventory, (MachineTile) tile);
        return container.canInteractWith(player) ? new MachineGui(player.inventory, (MachineTile) tile) : null;
    }
}
