package com.mikael8367.nexustech;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** Sole registration owner for the additive Cosmic Energy blocks and tiles. */
@Mod.EventBusSubscriber(modid = NexusTech.MODID)
public final class CosmicEnergyRegistry {
    public static final CosmicEnergyMachineBlock STELLAR = new CosmicEnergyMachineBlock("stellar_collector", CosmicEnergyMachineBlock.Type.STELLAR);
    public static final CosmicEnergyMachineBlock SINGULARITY = new CosmicEnergyMachineBlock("singularity_generator", CosmicEnergyMachineBlock.Type.SINGULARITY);
    public static final CosmicEnergyMachineBlock QUANTUM = new CosmicEnergyMachineBlock("quantum_reactor", CosmicEnergyMachineBlock.Type.QUANTUM);
    public static final CosmicEnergyMachineBlock DIMENSIONAL = new CosmicEnergyMachineBlock("dimensional_reactor", CosmicEnergyMachineBlock.Type.DIMENSIONAL);
    public static final CosmicEnergyMachineBlock DARK_MATTER = new CosmicEnergyMachineBlock("dark_matter_generator", CosmicEnergyMachineBlock.Type.DARK_MATTER);
    public static final CosmicEnergyMachineBlock COSMIC = new CosmicEnergyMachineBlock("cosmic_reactor", CosmicEnergyMachineBlock.Type.COSMIC);
    public static final CosmicEnergyMachineBlock[] BLOCKS = { STELLAR, SINGULARITY, QUANTUM, DIMENSIONAL, DARK_MATTER, COSMIC };

    private CosmicEnergyRegistry() { }

    @SubscribeEvent public static void registerBlocks(RegistryEvent.Register<Block> event) {
        for (Block block : BLOCKS) event.getRegistry().register(block);
        GameRegistry.registerTileEntity(CosmicEnergyTile.StellarCollector.class, id("stellar_collector"));
        GameRegistry.registerTileEntity(CosmicEnergyTile.SingularityGenerator.class, id("singularity_generator"));
        GameRegistry.registerTileEntity(CosmicEnergyTile.QuantumReactor.class, id("quantum_reactor"));
        GameRegistry.registerTileEntity(CosmicEnergyTile.DimensionalReactor.class, id("dimensional_reactor"));
        GameRegistry.registerTileEntity(CosmicEnergyTile.DarkMatterGenerator.class, id("dark_matter_generator"));
        GameRegistry.registerTileEntity(CosmicEnergyTile.CosmicReactor.class, id("cosmic_reactor"));
    }

    @SubscribeEvent public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Block block : BLOCKS) event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
    }

    private static ResourceLocation id(String path) { return new ResourceLocation(NexusTech.MODID, path); }
}
