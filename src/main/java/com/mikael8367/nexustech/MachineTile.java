package com.mikael8367.nexustech;
import javax.annotation.Nullable;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.world.EnumSkyBlock;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.items.IItemHandler;
public abstract class MachineTile extends TileEntity implements ITickable{
public enum Kind{CABLE,SOLAR,GENERATOR,TURBINE,BATTERY,FURNACE,CRUSHER,COMPRESSOR,LAVA_GENERATOR,WIND_GENERATOR,GEOTHERMAL_GENERATOR,OIL_EXTRACTOR,DIESEL_REFINERY,DIESEL_GENERATOR,CREATIVE_GENERATOR,ENDER_GENERATOR,XP_GENERATOR,MATTER_GENERATOR,ANTIMATTER_GENERATOR,DIMENSIONAL_GENERATOR,BIOMASS_GENERATOR,FUSION_REACTOR,HYDROGEN_GENERATOR,STEAM_TURBINE,END_GENERATOR,WIRELESS_TRANSMITTER,STELLAR_COLLECTOR,KINETIC_GENERATOR,SINGULARITY_GENERATOR,QUANTUM_GENERATOR,DARK_MATTER_GENERATOR,ENERGY_INFUSER,ENERGY_REGULATOR,ENERGY_STABILIZER,RADIOACTIVE_GENERATOR,COSMIC_GENERATOR}
public static final int FURNACE_TIME = 200,FURNACE_COST = 20;
public static final int LAVA_BURN_TIME = 1000,LAVA_FE_PER_TICK = 40;
public final Kind kind;
public final int capacity;
int energy,burn,burnTotal,cook;
private boolean energyTransfer;
private int regulatorReceiveBudget = 128, regulatorExtractBudget = 128;
private long regulatorBudgetTick = Long.MIN_VALUE;
ItemStack cookingInput = ItemStack.EMPTY;
public final ItemStackHandler inventory;
private final IItemHandler automation = new IItemHandler(){
@Override public int getSlots(){return inventory.getSlots();}
@Override public ItemStack getStackInSlot(int slot){return inventory.getStackInSlot(slot);}
@Override public int getSlotLimit(int slot){return inventory.getSlotLimit(slot);}
@Override public boolean isItemValid(int slot,ItemStack stack){
return slot == 0 && inventory.isItemValid(slot,stack);
}
@Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){
return slot == 0 ? inventory.insertItem(slot,stack,simulate): stack;
}
@Override public ItemStack extractItem(int slot,int amount,boolean simulate){
boolean emptyGeneratorBucket = kind == Kind.GENERATOR && slot == 0
&& !inventory.getStackInSlot(0).isEmpty()
&& inventory.getStackInSlot(0).getItem()== Items.BUCKET;
return(isOutputMachine()&& (slot == 1 || (kind == Kind.DIESEL_REFINERY && slot == 2)))|| emptyGeneratorBucket
? inventory.extractItem(slot,amount,simulate): ItemStack.EMPTY;
}
};
private final IEnergyStorage storage = new Storage(null);
private final IEnergyStorage[] sided = new IEnergyStorage[6];
protected MachineTile(Kind kind,int capacity,int slots){
this.kind = kind;this.capacity = capacity;
inventory = new ItemStackHandler(slots){
@Override protected void onContentsChanged(int slot){if(world != null && !world.isRemote)markDirty();}
@Override public int getSlotLimit(int slot){return kind == Kind.ENERGY_INFUSER ? 1 : super.getSlotLimit(slot);}
@Override public boolean isItemValid(int slot,ItemStack stack){
if(kind == Kind.ENERGY_INFUSER)return slot == 0 && EnergyProcessorLogic.canAcceptItem(stack);
if(kind == Kind.GENERATOR)return slot == 0 && TileEntityFurnace.getItemBurnTime(stack)> 0;
if(kind == Kind.FURNACE)return slot == 0 && !FurnaceRecipes.instance().getSmeltingResult(stack).isEmpty();
if(kind == Kind.CRUSHER || kind == Kind.COMPRESSOR || kind == Kind.OIL_EXTRACTOR || kind == Kind.DIESEL_REFINERY)return slot == 0 && !MachineTileLogic.processResult(kind,stack).isEmpty();
if(kind == Kind.LAVA_GENERATOR)return slot == 0 && !stack.isEmpty()&& stack.getItem()== Items.LAVA_BUCKET;
if(MachineTileLogic.isFuelGenerator(kind))return slot == 0 && MachineTileLogic.fuelDuration(kind,stack)> 0;
return false;
}
@Override public ItemStack insertItem(int slot,ItemStack stack,boolean simulate){
if(!isItemValid(slot,stack))return stack;
return super.insertItem(slot,stack,simulate);
}
};
for(EnumFacing face : EnumFacing.VALUES)sided[face.ordinal()] = new Storage(face);
}
public static class Cable extends MachineTile{public Cable(){super(Kind.CABLE,0,0);}}
public static class Solar extends MachineTile{public Solar(){super(Kind.SOLAR,10000,0);}}
public static class Generator extends MachineTile{public Generator(){super(Kind.GENERATOR,20000,1);}}
public static class Turbine extends MachineTile{public Turbine(){super(Kind.TURBINE,10000,0);}}
public static class Battery extends MachineTile{public Battery(){super(Kind.BATTERY,100000,0);}}
public static class Furnace extends MachineTile{public Furnace(){super(Kind.FURNACE,20000,2);}}
public static class Crusher extends MachineTile{public Crusher(){super(Kind.CRUSHER,20000,2);}}
public static class Compressor extends MachineTile{public Compressor(){super(Kind.COMPRESSOR,20000,2);}}
public static class LavaGenerator extends MachineTile{public LavaGenerator(){super(Kind.LAVA_GENERATOR,20000,2);}}
public static class WindGenerator extends MachineTile{public WindGenerator(){super(Kind.WIND_GENERATOR,20000,0);}}
public static class GeothermalGenerator extends MachineTile{public GeothermalGenerator(){super(Kind.GEOTHERMAL_GENERATOR,20000,0);}}
public static class OilExtractor extends MachineTile{public OilExtractor(){super(Kind.OIL_EXTRACTOR,20000,2);}}
public static class DieselRefinery extends MachineTile{public DieselRefinery(){super(Kind.DIESEL_REFINERY,20000,3);}}
public static class DieselGenerator extends MachineTile{public DieselGenerator(){super(Kind.DIESEL_GENERATOR,60000,2);}}
public static class WirelessTransmitter extends MachineTile{public WirelessTransmitter(){super(Kind.WIRELESS_TRANSMITTER,20000,0);}}
public static class StellarCollector extends MachineTile{public StellarCollector(){super(Kind.STELLAR_COLLECTOR,20000,0);}}
public static class KineticGenerator extends MachineTile{public KineticGenerator(){super(Kind.KINETIC_GENERATOR,20000,0);}}
public static class SingularityGenerator extends MachineTile{public SingularityGenerator(){super(Kind.SINGULARITY_GENERATOR,80000,2);}}
public static class QuantumGenerator extends MachineTile{public QuantumGenerator(){super(Kind.QUANTUM_GENERATOR,20000,2);}}
public static class DarkMatterGenerator extends MachineTile{public DarkMatterGenerator(){super(Kind.DARK_MATTER_GENERATOR,30000,2);}}
public static class EnergyInfuser extends MachineTile{public EnergyInfuser(){super(Kind.ENERGY_INFUSER,10000,2);}}
public static class EnergyRegulator extends MachineTile{public EnergyRegulator(){super(Kind.ENERGY_REGULATOR,20000,0);}}
public static class EnergyStabilizer extends MachineTile{public EnergyStabilizer(){super(Kind.ENERGY_STABILIZER,20000,0);}}
final net.minecraft.world.World logicWorld(){return world;}
final net.minecraft.util.math.BlockPos logicPos(){return pos;}
private boolean isOutputMachine(){return inventory.getSlots()> 1;}
private void refreshRegulatorBudget(){
if(kind == Kind.ENERGY_REGULATOR && world != null){
long now = world.getTotalWorldTime();
if(now != regulatorBudgetTick){regulatorBudgetTick = now;regulatorReceiveBudget = 128;regulatorExtractBudget = 128;}
}
}
@Override public boolean hasCapability(Capability<?> capability,@Nullable EnumFacing facing){
return capability == CapabilityEnergy.ENERGY ||(capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && inventory.getSlots()> 0)|| super.hasCapability(capability,facing);
}
@Override public <T> T getCapability(Capability<T> capability,@Nullable EnumFacing facing){
if(capability == CapabilityEnergy.ENERGY)return CapabilityEnergy.ENERGY.cast(facing == null ? storage : sided[facing.ordinal()]);
if(capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY && inventory.getSlots()> 0)return CapabilityItemHandler.ITEM_HANDLER_CAPABILITY.cast(automation);
return super.getCapability(capability,facing);
}
private final class Storage implements IEnergyStorage{
private final EnumFacing side;
Storage(EnumFacing side){this.side = side;}
@Override public int receiveEnergy(int maxReceive,boolean simulate){
if(maxReceive <= 0 || world == null || world.isRemote || !world.isBlockLoaded(pos)|| energyTransfer || !canReceive())return 0;
if(kind == Kind.CABLE)return side == null ? 0
: EnergyNetwork.send(world,pos,pos.offset(side),maxReceive,simulate,false);
if(kind == Kind.CREATIVE_GENERATOR)return 0;
refreshRegulatorBudget();
int perCall = kind == Kind.ENERGY_REGULATOR ? regulatorReceiveBudget : 1000;
int n = Math.min(Math.min(maxReceive,perCall),capacity - energy);
if(!simulate && n > 0){energy += n;if(kind == Kind.ENERGY_REGULATOR)regulatorReceiveBudget -= n;markDirty();}
return n;
}
@Override public int extractEnergy(int maxExtract,boolean simulate){
if(maxExtract <= 0 || world == null || world.isRemote || !world.isBlockLoaded(pos)|| energyTransfer || !canExtract())return 0;
if(kind == Kind.CABLE)return side == null ? 0
: EnergyNetwork.pull(world,pos,pos.offset(side),maxExtract,simulate,true);
if(kind == Kind.CREATIVE_GENERATOR)return Math.min(maxExtract,1000);
refreshRegulatorBudget();
int perCall = kind == Kind.ENERGY_REGULATOR ? regulatorExtractBudget : 1000;
int n = Math.min(Math.min(maxExtract,perCall),energy);
if(!simulate && n > 0){energy -= n;if(kind == Kind.ENERGY_REGULATOR)regulatorExtractBudget -= n;markDirty();}
return n;
}
@Override public int getEnergyStored(){
return kind == Kind.CABLE ? extractEnergy(Integer.MAX_VALUE,true): kind == Kind.CREATIVE_GENERATOR ? 1000 : energy;
}
@Override public int getMaxEnergyStored(){
if(kind == Kind.CREATIVE_GENERATOR)return 1000;
if(kind != Kind.CABLE)return capacity;
int available = getEnergyStored();
int free = receiveEnergy(Integer.MAX_VALUE - available,true);
return available + free;
}
@Override public boolean canExtract(){return(kind == Kind.CABLE && side != null)|| kind == Kind.BATTERY || kind == Kind.SOLAR || kind == Kind.GENERATOR || kind == Kind.TURBINE || kind == Kind.LAVA_GENERATOR || kind == Kind.WIND_GENERATOR || kind == Kind.GEOTHERMAL_GENERATOR || kind == Kind.CREATIVE_GENERATOR || MachineTileLogic.isFuelGenerator(kind)|| kind == Kind.DIMENSIONAL_GENERATOR || kind == Kind.WIRELESS_TRANSMITTER || kind == Kind.STELLAR_COLLECTOR || kind == Kind.KINETIC_GENERATOR || kind == Kind.ENERGY_REGULATOR;}
@Override public boolean canReceive(){return(kind == Kind.CABLE && side != null)|| kind == Kind.BATTERY || kind == Kind.FURNACE || kind == Kind.CRUSHER || kind == Kind.COMPRESSOR || kind == Kind.OIL_EXTRACTOR || kind == Kind.DIESEL_REFINERY || kind == Kind.WIRELESS_TRANSMITTER || kind == Kind.ENERGY_INFUSER || kind == Kind.ENERGY_REGULATOR || kind == Kind.ENERGY_STABILIZER;}
}
@Override public void update(){
if(world == null || world.isRemote || !world.isBlockLoaded(pos)|| energyTransfer)return;
switch(kind){
case SOLAR:
if(world.provider.hasSkyLight()&& world.isDaytime()&& !world.isRaining()&& !world.isThundering()&& world.isBlockLoaded(pos.up())&& world.canSeeSky(pos.up())&& world.getLightFor(EnumSkyBlock.SKY,pos.up())>= 15)MachineTileLogic.generate(this,20);
break;
case TURBINE: if(MachineTileLogic.flowingWater(this))MachineTileLogic.generate(this,30);break;
case GENERATOR: MachineTileLogic.tickGenerator(this);break;
case FURNACE: MachineTileLogic.tickFurnace(this);break;
case CRUSHER: case COMPRESSOR: case DIESEL_REFINERY: MachineTileLogic.tickProcessor(this);break;
case OIL_EXTRACTOR: if (!(this instanceof OilWellTile)) MachineTileLogic.tickProcessor(this);break;
case LAVA_GENERATOR: MachineTileLogic.tickLavaGenerator(this);break;
case WIND_GENERATOR: MachineTileLogic.tickWindGenerator(this);break;
case GEOTHERMAL_GENERATOR: MachineTileLogic.tickGeothermalGenerator(this);break;
case CREATIVE_GENERATOR: break;
case DIMENSIONAL_GENERATOR: MachineTileLogic.tickDimensionalGenerator(this);break;
case STELLAR_COLLECTOR: StellarCollectorLogic.tickStellarCollector(this,StellarCollectorLogic.hasStarlight(world,pos.up()));break;
case KINETIC_GENERATOR: MachineTileLogic.tickKineticGenerator(this);break;
case ENERGY_INFUSER: EnergyProcessorLogic.tickInfuser(this);break;
case DIESEL_GENERATOR: case ENDER_GENERATOR: case XP_GENERATOR: case MATTER_GENERATOR: case ANTIMATTER_GENERATOR:
case BIOMASS_GENERATOR: case FUSION_REACTOR: case HYDROGEN_GENERATOR: case STEAM_TURBINE: case END_GENERATOR:
case SINGULARITY_GENERATOR: case QUANTUM_GENERATOR: case DARK_MATTER_GENERATOR: case RADIOACTIVE_GENERATOR: case COSMIC_GENERATOR:
MachineTileLogic.tickFuelGenerator(this);break;
default: break;
}
if(kind == Kind.BATTERY || kind == Kind.FURNACE || kind == Kind.CRUSHER || kind == Kind.COMPRESSOR || kind == Kind.OIL_EXTRACTOR || kind == Kind.DIESEL_REFINERY || kind == Kind.ENERGY_INFUSER || kind == Kind.ENERGY_STABILIZER){
int request = Math.min(capacity - energy,kind == Kind.BATTERY ? 128 : (kind == Kind.ENERGY_INFUSER ? 64 : (kind == Kind.ENERGY_STABILIZER ? 128 : 100)));
if(request > 0){
energyTransfer = true;
try{
int received = EnergyNetwork.pull(world,pos,pos,request,false,kind != Kind.BATTERY);
if(received > 0){energy += received;markDirty();}
}finally{energyTransfer = false;}
}
}
if(kind == Kind.CREATIVE_GENERATOR){
EnergyNetwork.send(world,pos,pos,100,false,false);
}
if(kind == Kind.WIRELESS_TRANSMITTER){
int available = Math.min(energy,100);
if(available > 0){
energyTransfer = true;
energy -= available;
markDirty();
int moved = available;
try{moved = WirelessEnergy.send(world,pos,available,WirelessEnergy.MAX_DISTANCE,false);}
finally{energy += available - moved;markDirty();energyTransfer = false;}
}
}
if(kind == Kind.SOLAR || kind == Kind.TURBINE || kind == Kind.GENERATOR || kind == Kind.BATTERY || kind == Kind.LAVA_GENERATOR || kind == Kind.WIND_GENERATOR || kind == Kind.GEOTHERMAL_GENERATOR || MachineTileLogic.isFuelGenerator(kind)|| kind == Kind.DIMENSIONAL_GENERATOR || kind == Kind.STELLAR_COLLECTOR || kind == Kind.KINETIC_GENERATOR || kind == Kind.ENERGY_STABILIZER){
int available = Math.min(energy,kind == Kind.BATTERY ? 128 : (kind == Kind.ENERGY_STABILIZER ? 64 : 100));
if(available > 0){
energyTransfer = true;
energy -= available;
markDirty();
int moved = available;
try{
moved = EnergyNetwork.send(world,pos,pos,available,false,kind == Kind.BATTERY);
}finally{
energy += available - moved;
markDirty();
energyTransfer = false;
}
}
}
}
@Override public NBTTagCompound writeToNBT(NBTTagCompound nbt){
super.writeToNBT(nbt);
nbt.setInteger("Energy",energy);nbt.setInteger("Burn",burn);nbt.setInteger("BurnTotal",burnTotal);nbt.setInteger("Cook",cook);
nbt.setTag("Inventory",inventory.serializeNBT());
if(!cookingInput.isEmpty())nbt.setTag("CookingInput",cookingInput.writeToNBT(new NBTTagCompound()));
return nbt;
}
@Override public void readFromNBT(NBTTagCompound nbt){
super.readFromNBT(nbt);
energy = Math.max(0,Math.min(capacity,nbt.getInteger("Energy")));
burn = Math.max(0,nbt.getInteger("Burn"));burnTotal = Math.max(0,nbt.getInteger("BurnTotal"));
cook = Math.max(0,Math.min(FURNACE_TIME - 1,nbt.getInteger("Cook")));
if(nbt.hasKey("Inventory",10)){
NBTTagCompound savedInventory = nbt.getCompoundTag("Inventory").copy();
savedInventory.setInteger("Size",inventory.getSlots());
inventory.deserializeNBT(savedInventory);
}
cookingInput = nbt.hasKey("CookingInput",10)? new ItemStack(nbt.getCompoundTag("CookingInput")): ItemStack.EMPTY;
}
int field(int index){switch(index){case 0: return energy;case 1: return burn;case 2: return burnTotal;case 3: return cook;default: return 0;}}
void setField(int index,int value){switch(index){case 0: energy = value;break;case 1: burn = value;break;case 2: burnTotal = value;break;case 3: cook = value;break;default: break;}}
}
