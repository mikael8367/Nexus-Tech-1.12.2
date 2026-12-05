package com.mikael8367.nexustech;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import com.mikael8367.nexustech.experiment.tenmachines.ExperimentalRegistry;
import com.mikael8367.nexustech.chunkloader.ChunkLoaderBlock;
import com.mikael8367.nexustech.chunkloader.ChunkLoaderTile;

@Mod.EventBusSubscriber(modid = NexusTech.MODID)
public final class ModRegistry {
    public static final BridgeBlock BRIDGE = new BridgeBlock();
    public static final ChunkLoaderBlock CHUNK_LOADER = new ChunkLoaderBlock();
    public static final MachineBlock CABLE = new MachineBlock("energy_cable", MachineTile.Kind.CABLE);
    public static final MachineBlock SOLAR = new MachineBlock("solar_panel", MachineTile.Kind.SOLAR);
    public static final MachineBlock GENERATOR = new MachineBlock("coal_generator", MachineTile.Kind.GENERATOR);
    public static final MachineBlock TURBINE = new MachineBlock("electric_turbine", MachineTile.Kind.TURBINE);
    public static final MachineBlock BATTERY = new MachineBlock("battery", MachineTile.Kind.BATTERY);
    public static final MachineBlock FURNACE = new MachineBlock("electric_furnace", MachineTile.Kind.FURNACE);
    public static final MachineBlock CRUSHER = new MachineBlock("electric_crusher", MachineTile.Kind.CRUSHER);
    public static final MachineBlock COMPRESSOR = new MachineBlock("electric_compressor", MachineTile.Kind.COMPRESSOR);
    public static final MachineBlock LAVA_GENERATOR = new MachineBlock("lava_generator", MachineTile.Kind.LAVA_GENERATOR);
    public static final MachineBlock WIND_GENERATOR = new MachineBlock("wind_generator", MachineTile.Kind.WIND_GENERATOR);
    public static final MachineBlock GEOTHERMAL_GENERATOR = new MachineBlock("geothermal_generator", MachineTile.Kind.GEOTHERMAL_GENERATOR);
    public static final MachineBlock OIL_EXTRACTOR = new MachineBlock("oil_extractor", MachineTile.Kind.OIL_EXTRACTOR);
    public static final MachineBlock DIESEL_REFINERY = new MachineBlock("diesel_refinery", MachineTile.Kind.DIESEL_REFINERY);
    public static final MachineBlock DIESEL_GENERATOR = new MachineBlock("diesel_generator", MachineTile.Kind.DIESEL_GENERATOR);
    public static final MachineBlock CREATIVE_GENERATOR = new MachineBlock("creative_generator", MachineTile.Kind.CREATIVE_GENERATOR);
    public static final MachineBlock ENDER_GENERATOR = new MachineBlock("ender_generator", MachineTile.Kind.ENDER_GENERATOR);
    public static final MachineBlock XP_GENERATOR = new MachineBlock("xp_generator", MachineTile.Kind.XP_GENERATOR);
    public static final MachineBlock MATTER_GENERATOR = new MachineBlock("matter_generator", MachineTile.Kind.MATTER_GENERATOR);
    public static final MachineBlock ANTIMATTER_GENERATOR = new MachineBlock("antimatter_generator", MachineTile.Kind.ANTIMATTER_GENERATOR);
    public static final MachineBlock DIMENSIONAL_GENERATOR = new MachineBlock("dimensional_generator", MachineTile.Kind.DIMENSIONAL_GENERATOR);
    public static final MachineBlock BIOMASS_GENERATOR = new MachineBlock("biomass_generator", MachineTile.Kind.BIOMASS_GENERATOR);
    public static final MachineBlock FUSION_REACTOR = new MachineBlock("fusion_reactor", MachineTile.Kind.FUSION_REACTOR);
    public static final MachineBlock HYDROGEN_GENERATOR = new MachineBlock("hydrogen_generator", MachineTile.Kind.HYDROGEN_GENERATOR);
    public static final MachineBlock STEAM_TURBINE = new MachineBlock("steam_turbine", MachineTile.Kind.STEAM_TURBINE);
    public static final MachineBlock END_GENERATOR = new MachineBlock("end_generator", MachineTile.Kind.END_GENERATOR);
    public static final MachineBlock WIRELESS_TRANSMITTER = new MachineBlock("wireless_transmitter", MachineTile.Kind.WIRELESS_TRANSMITTER);
    public static final MachineBlock STELLAR_COLLECTOR = new MachineBlock("stellar_collector", MachineTile.Kind.STELLAR_COLLECTOR);
    public static final MachineBlock KINETIC_GENERATOR = new MachineBlock("kinetic_generator", MachineTile.Kind.KINETIC_GENERATOR);
    public static final MachineBlock SINGULARITY_GENERATOR = new MachineBlock("singularity_generator", MachineTile.Kind.SINGULARITY_GENERATOR);
    public static final MachineBlock QUANTUM_GENERATOR = new MachineBlock("quantum_generator", MachineTile.Kind.QUANTUM_GENERATOR);
    public static final MachineBlock DARK_MATTER_GENERATOR = new MachineBlock("dark_matter_generator", MachineTile.Kind.DARK_MATTER_GENERATOR);
    public static final MachineBlock RADIOACTIVE_GENERATOR = new MachineBlock("radioactive_generator", MachineTile.Kind.RADIOACTIVE_GENERATOR);
    public static final MachineBlock ENERGY_INFUSER = new MachineBlock("energy_infuser", MachineTile.Kind.ENERGY_INFUSER);
    public static final MachineBlock ENERGY_REGULATOR = new MachineBlock("energy_regulator", MachineTile.Kind.ENERGY_REGULATOR);
    public static final MachineBlock ENERGY_STABILIZER = new MachineBlock("energy_stabilizer", MachineTile.Kind.ENERGY_STABILIZER);
    public static final MachineBlock COSMIC_GENERATOR = new MachineBlock("cosmic_generator", MachineTile.Kind.COSMIC_GENERATOR);
    public static final MachineBlock[] BLOCKS = { CABLE, SOLAR, GENERATOR, TURBINE, BATTERY, FURNACE, CRUSHER, COMPRESSOR, LAVA_GENERATOR, WIND_GENERATOR, GEOTHERMAL_GENERATOR, CREATIVE_GENERATOR, ENDER_GENERATOR, XP_GENERATOR, MATTER_GENERATOR, ANTIMATTER_GENERATOR, DIMENSIONAL_GENERATOR, BIOMASS_GENERATOR, FUSION_REACTOR, HYDROGEN_GENERATOR, STEAM_TURBINE, END_GENERATOR, WIRELESS_TRANSMITTER, OIL_EXTRACTOR, DIESEL_REFINERY, DIESEL_GENERATOR, STELLAR_COLLECTOR, KINETIC_GENERATOR, SINGULARITY_GENERATOR, QUANTUM_GENERATOR, DARK_MATTER_GENERATOR, ENERGY_INFUSER, ENERGY_REGULATOR, ENERGY_STABILIZER, RADIOACTIVE_GENERATOR, COSMIC_GENERATOR };
    private ModRegistry() { }
    @SubscribeEvent public static void blocks(RegistryEvent.Register<Block> event) {
        for (Block block : BLOCKS) event.getRegistry().register(block);
        ExperimentalRegistry.registerBlocks(event.getRegistry());
        event.getRegistry().register(BRIDGE);
        event.getRegistry().register(CHUNK_LOADER);
        event.getRegistry().register(NexusPetroleum.FLUID_BLOCK);
    }
    @SubscribeEvent public static void items(RegistryEvent.Register<Item> event) {
        for (Block block : BLOCKS) event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        ExperimentalRegistry.registerItems(event.getRegistry());
        event.getRegistry().register(new ItemBlock(BRIDGE).setRegistryName(BRIDGE.getRegistryName()));
        event.getRegistry().register(new ItemBlock(CHUNK_LOADER).setRegistryName(CHUNK_LOADER.getRegistryName()));
    }
    public static void registerTiles() {
        GameRegistry.registerTileEntity(BridgeTile.class, id("storage_bridge"));
        GameRegistry.registerTileEntity(ChunkLoaderTile.class, id("chunk_loader"));
        ExperimentalRegistry.registerTiles();
        GameRegistry.registerTileEntity(MachineTile.Cable.class, id("energy_cable"));
        GameRegistry.registerTileEntity(MachineTile.Solar.class, id("solar_panel"));
        GameRegistry.registerTileEntity(MachineTile.Generator.class, id("coal_generator"));
        GameRegistry.registerTileEntity(MachineTile.Turbine.class, id("electric_turbine"));
        GameRegistry.registerTileEntity(MachineTile.Battery.class, id("battery"));
        GameRegistry.registerTileEntity(MachineTile.Furnace.class, id("electric_furnace"));
        GameRegistry.registerTileEntity(MachineTile.Crusher.class, id("electric_crusher"));
        GameRegistry.registerTileEntity(MachineTile.Compressor.class, id("electric_compressor"));
        GameRegistry.registerTileEntity(MachineTile.LavaGenerator.class, id("lava_generator"));
        GameRegistry.registerTileEntity(MachineTile.WindGenerator.class, id("wind_generator"));
        GameRegistry.registerTileEntity(MachineTile.GeothermalGenerator.class, id("geothermal_generator"));
        GameRegistry.registerTileEntity(OilWellTile.class, id("oil_extractor"));
        GameRegistry.registerTileEntity(MachineTile.DieselRefinery.class, id("diesel_refinery"));
        GameRegistry.registerTileEntity(MachineTile.DieselGenerator.class, id("diesel_generator"));
        GameRegistry.registerTileEntity(MachineTile.WirelessTransmitter.class, id("wireless_transmitter"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.CreativeGenerator.class, id("creative_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.EnderGenerator.class, id("ender_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.XpGenerator.class, id("xp_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.MatterGenerator.class, id("matter_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.AntimatterGenerator.class, id("antimatter_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.DimensionalGenerator.class, id("dimensional_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.BiomassGenerator.class, id("biomass_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.FusionReactor.class, id("fusion_reactor"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.HydrogenGenerator.class, id("hydrogen_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.SteamTurbine.class, id("steam_turbine"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.EndGenerator.class, id("end_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.StellarCollector.class, id("stellar_collector"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.KineticGenerator.class, id("kinetic_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.SingularityGenerator.class, id("singularity_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.QuantumGenerator.class, id("quantum_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.DarkMatterGenerator.class, id("dark_matter_generator"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.RadioactiveGenerator.class, id("radioactive_generator"));
        GameRegistry.registerTileEntity(MachineTile.EnergyInfuser.class, id("energy_infuser"));
        GameRegistry.registerTileEntity(MachineTile.EnergyRegulator.class, id("energy_regulator"));
        GameRegistry.registerTileEntity(MachineTile.EnergyStabilizer.class, id("energy_stabilizer"));
        GameRegistry.registerTileEntity(SpecialMachineTileTypes.CosmicGenerator.class, id("cosmic_generator"));
    }
    private static ResourceLocation id(String path) { return new ResourceLocation(NexusTech.MODID, path); }
}
