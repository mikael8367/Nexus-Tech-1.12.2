package com.mikael8367.nexustech.experiment.tenmachines;

import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.Callable;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import sun.misc.Unsafe;

public final class TenMachinesMoreTest extends TenMachinesTest {
 public static void main(String[] args)throws Exception {
  Bootstrap.register();caps();ExperimentalRegistry.registerTiles();
  FakeWorld w=world(false);ProcessingTile t=machine(MachineKind.DYE_MIXER,w);IItemHandler h=inv(t);
  ok(!h.insertItem(0,new ItemStack(Items.DYE,1,2),false).isEmpty(),"wrong input metadata");ok(!h.insertItem(1,new ItemStack(Items.DYE,1,4),false).isEmpty(),"wrong second metadata");
  ItemStack tagged=new ItemStack(Items.DYE,1,4);tagged.setTagCompound(new NBTTagCompound());ok(!h.insertItem(0,tagged,false).isEmpty(),"reject tags");
  ok(!h.insertItem(2,new ItemStack(Items.DYE,1,4),false).isEmpty(),"output insertion rejected");
  h.insertItem(0,new ItemStack(Items.DYE,2,4),false);charge(t,2000);tick(t,100);eq(energy(t).getEnergyStored(),2000,"missing second input costs nothing");
  h.insertItem(1,new ItemStack(Items.DYE,1,2),false);tick(t,20);eq(t.progress(),20,"progress before save");
  NBTTagCompound save=t.writeToNBT(new NBTTagCompound());ProcessingTile restored=machine(MachineKind.DYE_MIXER,w);restored.readFromNBT(save);eq(restored.progress(),20,"progress restored");eq(energy(restored).getEnergyStored(),1600,"energy restored");tick(restored,80);same(inv(restored).getStackInSlot(2),new ItemStack(Items.DYE,2,6),"restored cycle");ok(h.extractItem(0,1,false).isEmpty(),"stale handle");
  // Output incompatibility and capacity reject production and energy debit.
  FakeWorld q=world(false);ProcessingTile full=machine(MachineKind.BONE_MILL,q);IItemHandler fi=inv(full);fi.insertItem(0,new ItemStack(Items.BONE,23),false);charge(full,20000);tick(full,2000);eq(fi.getStackInSlot(2).getCount(),30,"ten cycles consume buffer");charge(full,20000);tick(full,1000);eq(fi.getStackInSlot(2).getCount(),60,"20 cycles");charge(full,6000);tick(full,100);eq(fi.getStackInSlot(2).getCount(),63,"21 cycles");int e=energy(full).getEnergyStored();tick(full,200);eq(energy(full).getEnergyStored(),e,"full output no FE");eq(fi.getStackInSlot(0).getCount(),2,"full output retains inputs");
  // A crafted incompatible output blocks completion without consuming FE.
  FakeWorld z=world(false);ProcessingTile incompatible=machine(MachineKind.BONE_MILL,z);inv(incompatible).insertItem(0,new ItemStack(Items.BONE),false);charge(incompatible,2000);
  NBTTagCompound altered=incompatible.writeToNBT(new NBTTagCompound());net.minecraft.nbt.NBTTagCompound wrong=new NBTTagCompound();new ItemStack(Items.IRON_INGOT,3).writeToNBT(wrong);wrong.setByte("Slot",(byte)2);altered.getTagList("Inventory",10).appendTag(wrong);incompatible.readFromNBT(altered);tick(incompatible,100);eq(energy(incompatible).getEnergyStored(),2000,"incompatible output no energy");eq(inv(incompatible).getStackInSlot(0).getCount(),1,"incompatible output preserves ingredient");
  // Reentrant NBT read and energy insertion in markDirty are not allowed to alter an in-flight operation.
  FakeWorld re=world(false);ProcessingTile locked=machine(MachineKind.SUGAR_MILL,re);NBTTagCompound inject=new NBTTagCompound();inject.setInteger("Energy",20000);inject.setInteger("Progress",99);
  re.onDirty=()->{locked.readFromNBT(inject);eq(energy(locked).receiveEnergy(100,false),0,"busy refuses reentrant FE");ok(!inv(locked).insertItem(0,new ItemStack(Items.REEDS),false).isEmpty(),"busy refuses reentrant item");};
  inv(locked).insertItem(0,new ItemStack(Items.REEDS),false);eq(energy(locked).getEnergyStored(),0,"reentrant NBT ignored");eq(locked.progress(),0,"reentrant progress ignored");eq(inv(locked).getStackInSlot(0).getCount(),1,"reentrant item ignored");
  // Pause resumes with the already paid progress, then a changed input resets it.
  charge(locked,100);tick(locked,10);eq(locked.progress(),5,"energy shortage pauses");charge(locked,1000);tick(locked,1);eq(locked.progress(),6,"energy restore resumes");
  // Client inventory is a non-authoritative replica for GUI slot synchronization.
  FakeWorld client=world(true);ProcessingTile ct=machine(MachineKind.SUGAR_MILL,client);ok(inv(ct).insertItem(0,new ItemStack(Items.REEDS),false).isEmpty(),"client slot replica accepts update");eq(inv(ct).getStackInSlot(0).getCount(),1,"client slot mirrored");eq(energy(ct).receiveEnergy(100,false),0,"client FE blocked");tick(ct,200);ok(inv(ct).getStackInSlot(2).isEmpty(),"client update blocked");
  FakeWorld feedWorld=world(false); ProcessingTile fed=machine(MachineKind.SUGAR_MILL,feedWorld); IItemHandler feed=inv(fed); feed.insertItem(0,new ItemStack(Items.REEDS),false); charge(fed,2000); tick(fed,50); feed.insertItem(0,new ItemStack(Items.REEDS),false); eq(fed.progress(),50,"same ingredient insertion preserves progress"); tick(fed,50); eq(feed.getStackInSlot(2).getCount(),1,"continuous feed completes cycle");
   FakeWorld u=world(false);ProcessingTile reset=machine(MachineKind.PAPER_PRESS,u);inv(reset).insertItem(0,new ItemStack(Items.REEDS,4),false);charge(reset,2000);tick(reset,10);inv(reset).extractItem(0,1,false);eq(reset.progress(),0,"input mutation resets progress");u.loaded=false;eq(energy(reset).receiveEnergy(10,false),0,"unloaded refused");
  // Reentrant removal after handler commit must conserve transferred items: the
  // source receives its remainder and the committed tile contents drop once.
  FakeWorld transferWorld=world(false);ProcessingTile transfer=machine(MachineKind.SUGAR_MILL,transferWorld);IItemHandler transferInv=inv(transfer);
  transferWorld.onDirty=()->transfer.requestDrops(transferWorld,POS);
  ItemStack transferRemainder=transferInv.insertItem(0,new ItemStack(Items.REEDS,2),false);
  ok(transferRemainder.isEmpty(),"transfer committed before reentrant removal");
  eq(transferWorld.drops.size(),1,"reentrant transfer drops committed stack once");
  same(transferWorld.drops.get(0),new ItemStack(Items.REEDS,2),"reentrant input conserved");
  ok(transferInv.getStackInSlot(0).isEmpty(),"reentrant broken machine is cleared");
  FakeWorld extractWorld=world(false);ProcessingTile extracting=machine(MachineKind.BONE_MILL,extractWorld);IItemHandler extractInv=inv(extracting);
  extractInv.insertItem(0,new ItemStack(Items.BONE),false);charge(extracting,2000);tick(extracting,100);
  extractWorld.onDirty=()->extracting.requestDrops(extractWorld,POS);
  ItemStack extracted=extractInv.extractItem(2,1,false);
  eq(extracted.getCount(),1,"extract transfer completes once");same(extracted,new ItemStack(Items.DYE,1,15),"extracted item returned");
  eq(extractWorld.drops.size(),1,"reentrant extraction drops only remaining stack");
  same(extractWorld.drops.get(0),new ItemStack(Items.DYE,2,15),"reentrant output remainder conserved");
  // Reentrant block removal during a processing tick is not an item transfer; committed contents drop once.
  FakeWorld d=world(false);ProcessingTile breaking=machine(MachineKind.BONE_MILL,d);IItemHandler bi=inv(breaking);bi.insertItem(0,new ItemStack(Items.BONE),false);charge(breaking,2000);tick(breaking,99);
  d.onDirty=()->{ok(bi.getStackInSlot(0).isEmpty(),"callback sees ingredient consumed");same(bi.getStackInSlot(2),new ItemStack(Items.DYE,3,15),"callback sees complete result");ok(bi.extractItem(2,1,false).isEmpty(),"busy blocks callback extraction");breaking.requestDrops(d,POS);breaking.requestDrops(d,POS);};
  tick(breaking,1);eq(d.drops.size(),1,"single drop");same(d.drops.get(0),new ItemStack(Items.DYE,3,15),"drop only result");ok(bi.extractItem(2,1,false).isEmpty(),"broken stale handler");breaking.requestDrops(d,POS);eq(d.drops.size(),1,"repeat break no duplication");
  FakeWorld n=world(false);ProcessingTile clamp=machine(MachineKind.BONE_MILL,n);NBTTagCompound bad=new NBTTagCompound();bad.setInteger("Energy",Integer.MAX_VALUE);bad.setInteger("Progress",Integer.MAX_VALUE);clamp.readFromNBT(bad);eq(energy(clamp).getEnergyStored(),20000,"NBT energy clamp");eq(clamp.progress(),99,"NBT progress clamp");
  Bootstrap.printToSYSOUT("PASS ten machines assertions="+assertions);
 }
}
