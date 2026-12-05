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

/** Isolated block implementation for the six endgame generator tiles. */
public final class CosmicEnergyMachineBlock extends Block {
    public enum Type { STELLAR, SINGULARITY, QUANTUM, DIMENSIONAL, DARK_MATTER, COSMIC }
    private final Type type;

    /** The shared machine GUI validates the tile against the kind owned by this block. */
    public MachineTile.Kind machineKind() {
        switch (type) {
            case STELLAR: return MachineTile.Kind.SOLAR;
            case SINGULARITY: return MachineTile.Kind.MATTER_GENERATOR;
            case QUANTUM: return MachineTile.Kind.FUSION_REACTOR;
            case DIMENSIONAL: return MachineTile.Kind.END_GENERATOR;
            case DARK_MATTER: return MachineTile.Kind.ANTIMATTER_GENERATOR;
            case COSMIC: return MachineTile.Kind.STEAM_TURBINE;
            default: throw new IllegalStateException("Unknown cosmic machine type: " + type);
        }
    }

    public CosmicEnergyMachineBlock(String name, Type type) {
        super(Material.IRON);
        this.type = type;
        setRegistryName(NexusTech.MODID, name);
        setUnlocalizedName(NexusTech.MODID + "." + name);
        setHardness(5.0F);
        setResistance(15.0F);
        setCreativeTab(NexusTech.CREATIVE_TAB);
    }

    @Override public boolean hasTileEntity(IBlockState state) { return true; }
    @Override public TileEntity createTileEntity(World world, IBlockState state) {
        switch (type) {
            case STELLAR: return new CosmicEnergyTile.StellarCollector();
            case SINGULARITY: return new CosmicEnergyTile.SingularityGenerator();
            case QUANTUM: return new CosmicEnergyTile.QuantumReactor();
            case DIMENSIONAL: return new CosmicEnergyTile.DimensionalReactor();
            case DARK_MATTER: return new CosmicEnergyTile.DarkMatterGenerator();
            case COSMIC: return new CosmicEnergyTile.CosmicReactor();
            default: throw new IllegalStateException("Unknown cosmic machine type: " + type);
        }
    }
    @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state,
            EntityPlayer player, EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof MachineTile)
            player.openGui(NexusTech.INSTANCE, 0, world, pos.getX(), pos.getY(), pos.getZ());
        return true;
    }
    @Override public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity tile = world.getTileEntity(pos);
        if (!world.isRemote && tile instanceof MachineTile) {
            MachineTile machine = (MachineTile)tile;
            for (int slot = 0; slot < machine.inventory.getSlots(); slot++) {
                ItemStack stack = machine.inventory.getStackInSlot(slot);
                if (!stack.isEmpty()) world.spawnEntity(new EntityItem(world,
                        pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, stack.copy()));
            }
            world.updateComparatorOutputLevel(pos, this);
        }
        super.breakBlock(world, pos, state);
    }
}
