package com.mikael8367.nexustech;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public final class MachineBlock extends Block {
    final MachineTile.Kind kind;
    public MachineBlock(String name, MachineTile.Kind kind) {
        super(Material.IRON);
        this.kind = kind;
        setRegistryName(NexusTech.MODID, name);
        setUnlocalizedName(NexusTech.MODID + "." + name);
        if (hasPartialModel()) {
            // Block caches fullBlock before kind is initialized; update it for all partial models.
            fullBlock = false;
            if (kind == MachineTile.Kind.CABLE) {
                setLightOpacity(0);
            } else {
                // A non-cube rendering model must still block sky light like a solid roof.
                setLightOpacity(15);
                useNeighborBrightness = true;
            }
        }
        setHardness(3.0F); setResistance(10.0F); setCreativeTab(NexusTech.CREATIVE_TAB);
    }
    private boolean hasPartialModel() {
        return kind == MachineTile.Kind.CABLE || kind == MachineTile.Kind.SOLAR
                || kind == MachineTile.Kind.GENERATOR || kind == MachineTile.Kind.TURBINE
                || kind == MachineTile.Kind.BATTERY;
    }
    @Override public boolean isOpaqueCube(IBlockState state) { return !hasPartialModel() && super.isOpaqueCube(state); }
    @Override public boolean isFullCube(IBlockState state) { return !hasPartialModel() && super.isFullCube(state); }
    @Override public boolean hasTileEntity(IBlockState state) { return true; }
    @Override public TileEntity createTileEntity(World world, IBlockState state) {
        switch (kind) {
            case CABLE: return new MachineTile.Cable();
            case SOLAR: return new MachineTile.Solar();
            case GENERATOR: return new MachineTile.Generator();
            case TURBINE: return new MachineTile.Turbine();
            case BATTERY: return new MachineTile.Battery();
            case FURNACE: return new MachineTile.Furnace();
            case CRUSHER: return new MachineTile.Crusher();
            case COMPRESSOR: return new MachineTile.Compressor();
            case ENERGY_INFUSER: return new MachineTile.EnergyInfuser();
            case ENERGY_COMPRESSOR: return new MachineTile.EnergyCompressor();
            case LAVA_GENERATOR: return new MachineTile.LavaGenerator();
            case WIND_GENERATOR: return new MachineTile.WindGenerator();
            case GEOTHERMAL_GENERATOR: return new MachineTile.GeothermalGenerator();
            case OIL_EXTRACTOR: return new OilWellTile();
            case DIESEL_REFINERY: return new MachineTile.DieselRefinery();
            case DIESEL_GENERATOR: return new MachineTile.DieselGenerator();
            case WIRELESS_TRANSMITTER: return new MachineTile.WirelessTransmitter();
            case CREATIVE_GENERATOR: return new SpecialMachineTileTypes.CreativeGenerator();
            case ENDER_GENERATOR: return new SpecialMachineTileTypes.EnderGenerator();
            case XP_GENERATOR: return new SpecialMachineTileTypes.XpGenerator();
            case MATTER_GENERATOR: return new SpecialMachineTileTypes.MatterGenerator();
            case ANTIMATTER_GENERATOR: return new SpecialMachineTileTypes.AntimatterGenerator();
            case DIMENSIONAL_GENERATOR: return new SpecialMachineTileTypes.DimensionalGenerator();
            case BIOMASS_GENERATOR: return new SpecialMachineTileTypes.BiomassGenerator();
            case FUSION_REACTOR: return new SpecialMachineTileTypes.FusionReactor();
            case HYDROGEN_GENERATOR: return new SpecialMachineTileTypes.HydrogenGenerator();
            case STEAM_TURBINE: return new SpecialMachineTileTypes.SteamTurbine();
            case END_GENERATOR: return new SpecialMachineTileTypes.EndGenerator();
            case STELLAR_COLLECTOR: return new SpecialMachineTileTypes.StellarCollector();
            case KINETIC_GENERATOR: return new SpecialMachineTileTypes.KineticGenerator();
            case SINGULARITY_GENERATOR: return new SpecialMachineTileTypes.SingularityGenerator();
            case QUANTUM_GENERATOR: return new SpecialMachineTileTypes.QuantumGenerator();
            case DARK_MATTER_GENERATOR: return new SpecialMachineTileTypes.DarkMatterGenerator();
            case RADIOACTIVE_GENERATOR: return new SpecialMachineTileTypes.RadioactiveGenerator();
            case COSMIC_GENERATOR: return new SpecialMachineTileTypes.CosmicGenerator();
            case ENERGY_INFUSER: return new MachineTile.EnergyInfuser();
            case ENERGY_REGULATOR: return new MachineTile.EnergyRegulator();
            case ENERGY_STABILIZER: return new MachineTile.EnergyStabilizer();
            default: throw new IllegalStateException();
        }
    }
    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing side, float x, float y, float z) {
        if (kind == MachineTile.Kind.CABLE) return false;
        if (kind == MachineTile.Kind.OIL_EXTRACTOR) {
            TileEntity tile = world.getTileEntity(pos);
            if (tile instanceof OilWellTile && ((OilWellTile) tile).tryFillBucket(player, hand)) return true;
        }
        if (!world.isRemote && world.getTileEntity(pos) instanceof MachineTile) player.openGui(NexusTech.INSTANCE, 0, world, pos.getX(), pos.getY(), pos.getZ());
        return true;
    }
    @Override public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (!world.isRemote && tile instanceof MachineTile) {
            MachineTile machine = (MachineTile)tile;
            for (int i = 0; i < machine.inventory.getSlots(); i++) {
                ItemStack stack = machine.inventory.getStackInSlot(i);
                if (!stack.isEmpty()) world.spawnEntity(new EntityItem(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack.copy()));
            }
            world.updateComparatorOutputLevel(pos, this);
        }
        super.breakBlock(world, pos, state);
    }
}
