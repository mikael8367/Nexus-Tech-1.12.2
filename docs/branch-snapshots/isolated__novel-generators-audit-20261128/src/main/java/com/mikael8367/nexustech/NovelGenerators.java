package com.mikael8367.nexustech;

import javax.annotation.Nullable;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.SlotItemHandler;

/** Isolated, self-contained generators. Does not alter legacy registry or machine classes. */
@Mod.EventBusSubscriber(modid = NexusTech.MODID)
public final class NovelGenerators {
    public static final int GUI_BIOFUEL = 40;
    public static final int GUI_KINETIC = 42;
    public static final int GUI_RADIOACTIVE = 43;

    public static final Item BIO_FUEL = new Item().setRegistryName(NexusTech.MODID, "bio_fuel").setUnlocalizedName("nexustech.bio_fuel").setCreativeTab(NexusTech.CREATIVE_TAB);
    public static final Item RADIOACTIVE_CELL = new Item().setRegistryName(NexusTech.MODID, "radioactive_cell").setUnlocalizedName("nexustech.radioactive_cell").setCreativeTab(NexusTech.CREATIVE_TAB);
    public static final Item KINETIC_CRANK = new Item().setRegistryName(NexusTech.MODID, "kinetic_crank").setUnlocalizedName("nexustech.kinetic_crank").setMaxStackSize(1).setMaxDamage(128).setCreativeTab(NexusTech.CREATIVE_TAB);

    public static final GeneratorBlock BIOFUEL_BLOCK = new GeneratorBlock(Type.BIOFUEL);
    public static final GeneratorBlock KINETIC_BLOCK = new GeneratorBlock(Type.KINETIC);
    public static final GeneratorBlock RADIOACTIVE_BLOCK = new GeneratorBlock(Type.RADIOACTIVE);
    public static final GeneratorBlock[] BLOCKS = { BIOFUEL_BLOCK, KINETIC_BLOCK, RADIOACTIVE_BLOCK };
    private static boolean guiHandlerRegistered;

    private NovelGenerators() { }

    @SubscribeEvent public static void registerBlocks(RegistryEvent.Register<net.minecraft.block.Block> event) {
        for (GeneratorBlock block : BLOCKS) event.getRegistry().register(block);
        GameRegistry.registerTileEntity(NovelGeneratorsTile.BiofuelTile.class, id("novel_biofuel_generator"));
        GameRegistry.registerTileEntity(NovelGeneratorsTile.KineticTile.class, id("novel_kinetic_generator"));
        GameRegistry.registerTileEntity(NovelGeneratorsTile.RadioactiveTile.class, id("novel_radioactive_generator"));
    }

    @SubscribeEvent public static void registerItems(RegistryEvent.Register<Item> event) {
        for (GeneratorBlock block : BLOCKS) event.getRegistry().register(new ItemBlock(block).setRegistryName(block.getRegistryName()));
        event.getRegistry().register(BIO_FUEL);
        event.getRegistry().register(RADIOACTIVE_CELL);
        event.getRegistry().register(KINETIC_CRANK);
    }

    /** Install after the mod's preInit registers its legacy GUI handler. */
    @SubscribeEvent public static void installGuiHandler(TickEvent event) {
        if (event.phase == TickEvent.Phase.START && !guiHandlerRegistered && NexusTech.INSTANCE != null) {
            NetworkRegistry.INSTANCE.registerGuiHandler(NexusTech.INSTANCE, new MultiplexGuiHandler());
            guiHandlerRegistered = true;
        }
    }

    private static ResourceLocation id(String path) { return new ResourceLocation(NexusTech.MODID, path); }

    public enum Type {
        BIOFUEL("novel_biofuel_generator", 24000, 12, 200, BIO_FUEL, GUI_BIOFUEL),
        KINETIC("novel_kinetic_generator", 12000, 0, 0, null, GUI_KINETIC),
        RADIOACTIVE("novel_radioactive_generator", 120000, 100, 600, RADIOACTIVE_CELL, GUI_RADIOACTIVE);
        public final String name;
        public final int capacity, fePerTick, fuelTicks, gui;
        public final Item fuel;
        Type(String name, int capacity, int fePerTick, int fuelTicks, Item fuel, int gui) {
            this.name = name; this.capacity = capacity; this.fePerTick = fePerTick; this.fuelTicks = fuelTicks; this.fuel = fuel; this.gui = gui;
        }
        public int energyPerFuel() { return fePerTick * fuelTicks; }
    }

    public static final class GeneratorBlock extends BlockContainer {
        public final Type type;
        GeneratorBlock(Type type) {
            super(Material.IRON);
            this.type = type;
            setRegistryName(NexusTech.MODID, type.name);
            setUnlocalizedName(NexusTech.MODID + "." + type.name);
            setCreativeTab(NexusTech.CREATIVE_TAB);
            setHardness(3.5F); setResistance(10.0F);
            if (type == Type.RADIOACTIVE) setLightLevel(0.25F);
        }
        @Override public TileEntity createNewTileEntity(World world, int meta) {
            switch (type) {
                case BIOFUEL: return new NovelGeneratorsTile.BiofuelTile();
                case KINETIC: return new NovelGeneratorsTile.KineticTile();
                default: return new NovelGeneratorsTile.RadioactiveTile();
            }
        }
        @Override public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                EnumHand hand, EnumFacing side, float hitX, float hitY, float hitZ) {
            TileEntity raw = world.getTileEntity(pos);
            if (!(raw instanceof NovelGeneratorsTile.GeneratorTile)) return true;
            NovelGeneratorsTile.GeneratorTile tile = (NovelGeneratorsTile.GeneratorTile) raw;
            ItemStack held = player.getHeldItem(hand);
            if (type == Type.KINETIC && !held.isEmpty() && held.getItem() == KINETIC_CRANK) {
                if (!world.isRemote && tile.addKineticInput(240) > 0) {
                    held.damageItem(1, player);
                    player.getCooldownTracker().setCooldown(KINETIC_CRANK, 4);
                }
                return true;
            }
            if (!world.isRemote) player.openGui(NexusTech.INSTANCE, type.gui, world, pos.getX(), pos.getY(), pos.getZ());
            return true;
        }
        @Override public void breakBlock(World world, BlockPos pos, IBlockState state) {
            if (!world.isRemote) {
                TileEntity tile = world.getTileEntity(pos);
                if (tile instanceof NovelGeneratorsTile.GeneratorTile) {
                    ItemStack fuel = ((NovelGeneratorsTile.GeneratorTile) tile).inventory.getStackInSlot(0);
                    if (!fuel.isEmpty()) InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(), fuel.copy());
                }
            }
            super.breakBlock(world, pos, state);
        }
    }

    private static boolean isNovelGuiId(int id) {
        return id == GUI_BIOFUEL || id == GUI_KINETIC || id == GUI_RADIOACTIVE;
    }

    private static final class MultiplexGuiHandler implements IGuiHandler {
        private final MachineGuiHandler legacy = new MachineGuiHandler();
        @Override public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
            if (isNovelGuiId(id)) {
                BlockPos pos = new BlockPos(x, y, z);
                if (!world.isBlockLoaded(pos)) return null;
                TileEntity tile = world.getTileEntity(pos);
                return tile instanceof NovelGeneratorsTile.GeneratorTile && ((NovelGeneratorsTile.GeneratorTile) tile).type.gui == id
                        ? new NovelGeneratorsContainer(player.inventory, (NovelGeneratorsTile.GeneratorTile) tile) : null;
            }
            return legacy.getServerGuiElement(id, player, world, x, y, z);
        }
        @Override public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
            if (isNovelGuiId(id)) {
                BlockPos pos = new BlockPos(x, y, z);
                if (!world.isBlockLoaded(pos)) return null;
                TileEntity tile = world.getTileEntity(pos);
                if (!(tile instanceof NovelGeneratorsTile.GeneratorTile) || ((NovelGeneratorsTile.GeneratorTile) tile).type.gui != id) return null;
                try {
                    Class<?> client = Class.forName("com.mikael8367.nexustech.NovelGeneratorsClient");
                    return client.getMethod("createGui", EntityPlayer.class, NovelGeneratorsTile.GeneratorTile.class).invoke(null, player, tile);
                } catch (ReflectiveOperationException failure) {
                    throw new IllegalStateException("Novel generator GUI could not be opened", failure);
                }
            }
            return legacy.getClientGuiElement(id, player, world, x, y, z);
        }
    }
}
