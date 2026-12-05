package com.mikael8367.nexustech;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fluids.FluidRegistry;

@Mod(modid = NexusTech.MODID, name = NexusTech.NAME, version = NexusTech.VERSION, acceptedMinecraftVersions = "[1.12.2]")
public class NexusTech {
    // Forge requires this before pre-initialization to register the universal bucket.
    static { FluidRegistry.enableUniversalBucket(); }
    public static final String MODID = "nexustech", NAME = "Nexus Tech", VERSION = "1.0";
    public static final int GUI_TEN_MACHINES = 2;
    public static final int GUI_CHUNK_LOADER = 3;
    public static SimpleNetworkWrapper NETWORK;
    public static final CreativeTabs CREATIVE_TAB = new CreativeTabs(MODID) {
        @Override public ItemStack getTabIconItem() {
            // Resolve the registered block item only when the creative inventory requests it.
            return new ItemStack(ModRegistry.SOLAR);
        }
    };
    @Mod.Instance(MODID) public static NexusTech INSTANCE;
    @SidedProxy(clientSide = "com.mikael8367.nexustech.ClientProxy", serverSide = "com.mikael8367.nexustech.CommonProxy")
    public static CommonProxy proxy;

    @Mod.EventHandler public void preInit(FMLPreInitializationEvent event) {
        NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(MODID);
        NETWORK.registerMessage(com.mikael8367.nexustech.chunkloader.PacketToggleChunk.Handler.class, com.mikael8367.nexustech.chunkloader.PacketToggleChunk.class, 0, Side.SERVER);
        NexusPetroleum.register();
        com.mikael8367.nexustech.chunkloader.ChunkLoaderManager.register();
        ModRegistry.registerTiles();
        com.mikael8367.nexustech.digitalmine.DigitalMineRegistry.registerTiles();
        com.mikael8367.nexustech.ores.OreRegistry.registerWorldGenerator();
        net.minecraftforge.fml.common.registry.GameRegistry.registerWorldGenerator(new PetroleumWorldGen(), 0);
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new MachineGuiHandler());
    }

    @Mod.EventHandler public void init(FMLInitializationEvent event) {
        com.mikael8367.nexustech.ores.OreRegistry.init();
    }
}
