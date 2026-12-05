package com.mikael8367.nexustech;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

/**
 * ProjectE/SSN bridge endpoint. It exposes SSN's optional IConnectable
 * capability without linking SSN classes when the mod is absent.
 *
 * SSN 2.0.1 discovers connectables by traversing this capability from its
 * network master. This tile stores the master pointer assigned by SSN.
 * It does not expose an item inventory or perform EMC transactions.
 */
public final class BridgeTile extends TileEntity {
    private static final String SSN_MOD_ID = "storagenetwork";
    private static final String SSN_VERSION = "2.0.1";
    private static final String SSN_CAPABILITIES = "mrriegel.storagenetwork.capabilities.StorageNetworkCapabilities";
    private static final String SSN_CONNECTABLE = "mrriegel.storagenetwork.api.capability.IConnectable";
    private static final String SSN_DIM_POS = "mrriegel.storagenetwork.api.data.DimPos";
    private static final String SSN_MASTER = "mrriegel.storagenetwork.block.master.TileMaster";

    private boolean hasSsnMaster;
    private int ssnMasterDimension;
    private BlockPos ssnMasterPosition;
    private transient SsnBinding ssnBinding;
    private transient Object ssnConnectable;

    private static final class SsnBinding {
        final Capability<?> capability;
        final Class<?> connectableType;
        final Class<?> dimPosType;
        final Constructor<?> dimPosConstructor;
        final Field dimensionField;
        final Method blockPosMethod;
        final Method getMasterPosMethod;

        SsnBinding(Capability<?> capability, Class<?> connectableType, Class<?> dimPosType)
                throws ReflectiveOperationException {
            this.capability = capability;
            this.connectableType = connectableType;
            this.dimPosType = dimPosType;
            this.dimPosConstructor = dimPosType.getConstructor(int.class, BlockPos.class);
            this.dimensionField = dimPosType.getField("dimension");
            this.blockPosMethod = dimPosType.getMethod("getBlockPos");
            this.getMasterPosMethod = connectableType.getMethod("getMasterPos");
            Method getPos = connectableType.getMethod("getPos");
            Method setMasterPos = connectableType.getMethod("setMasterPos", dimPosType);
            if (!connectableType.isInterface()
                    || getPos.getReturnType() != dimPosType
                    || getMasterPosMethod.getReturnType() != dimPosType
                    || setMasterPos.getReturnType() != void.class
                    || dimensionField.getType() != int.class
                    || blockPosMethod.getReturnType() != BlockPos.class) {
                throw new NoSuchMethodException("Unsupported Simple Storage Network IConnectable contract");
            }
        }

        Object dimPos(int dimension, BlockPos position) throws ReflectiveOperationException {
            return dimPosConstructor.newInstance(dimension, position.toImmutable());
        }
    }

    private SsnBinding getSsnBinding() {
        if (ssnBinding != null) return ssnBinding;
        try {
            // Forge Loader may not be initialized in isolated/headless tests.
            // Treat that state exactly like an absent optional dependency.
            if (!Loader.isModLoaded(SSN_MOD_ID)) return null;
            ModContainer mod = Loader.instance().getIndexedModList().get(SSN_MOD_ID);
            if (mod == null || !SSN_VERSION.equals(mod.getVersion())) return null;

            ClassLoader loader = BridgeTile.class.getClassLoader();
            Class<?> holder = Class.forName(SSN_CAPABILITIES, false, loader);
            Class<?> connectable = Class.forName(SSN_CONNECTABLE, false, loader);
            Class<?> dimPos = Class.forName(SSN_DIM_POS, false, loader);
            Field field = holder.getField("CONNECTABLE_CAPABILITY");
            if (!java.lang.reflect.Modifier.isStatic(field.getModifiers())
                    || field.getType() != Capability.class) return null;
            Object rawCapability = field.get(null);
            if (!(rawCapability instanceof Capability)) return null;
            ssnBinding = new SsnBinding((Capability<?>) rawCapability, connectable, dimPos);
            return ssnBinding;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            return null;
        }
    }

    private Object getSsnConnectable() {
        if (ssnConnectable != null) return ssnConnectable;
        final SsnBinding binding = getSsnBinding();
        if (binding == null) return null;
        try {
            ssnConnectable = Proxy.newProxyInstance(binding.connectableType.getClassLoader(),
                new Class<?>[] { binding.connectableType }, new InvocationHandler() {
                    @Override public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
                        String name = method.getName();
                        if ("getPos".equals(name)) {
                            World currentWorld = getWorld();
                            if (currentWorld == null || currentWorld.provider == null) return null;
                            return binding.dimPos(currentWorld.provider.getDimension(), getPos());
                        }
                        if ("getMasterPos".equals(name)) {
                            if (!hasSsnMaster || ssnMasterPosition == null) return null;
                            return binding.dimPos(ssnMasterDimension, ssnMasterPosition);
                        }
                        if ("setMasterPos".equals(name)) {
                            setSsnMaster(args == null ? null : args[0], binding);
                            return null;
                        }
                        if ("toString".equals(name)) return "NexusTechStorageBridge[" + getPos() + "]";
                        if ("hashCode".equals(name)) return System.identityHashCode(proxy);
                        if ("equals".equals(name)) return proxy == (args == null ? null : args[0]);
                        throw new UnsupportedOperationException("Unsupported SSN connectable method: " + name);
                    }
                });
            return ssnConnectable;
        } catch (RuntimeException | LinkageError ex) {
            return null;
        }
    }

    private void setSsnMaster(Object value, SsnBinding binding) {
        hasSsnMaster = false;
        ssnMasterPosition = null;
        if (value == null) {
            hasSsnMaster = false;
            ssnMasterPosition = null;
            markDirty();
            return;
        }
        try {
            if (!binding.dimPosType.isInstance(value)) {
                hasSsnMaster = false;
                ssnMasterPosition = null;
                markDirty();
                return;
            }
            int dimension = binding.dimensionField.getInt(value);
            Object rawPosition = binding.blockPosMethod.invoke(value);
            if (!(rawPosition instanceof BlockPos)) {
                markDirty();
                return;
            }
            BlockPos position = ((BlockPos) rawPosition).toImmutable();
            if (getWorld() == null || position.equals(getPos()) || dimension != getWorld().provider.getDimension()) {
                hasSsnMaster = false;
                ssnMasterPosition = null;
                markDirty();
                return;
            }
            hasSsnMaster = true;
            ssnMasterDimension = dimension;
            ssnMasterPosition = position;
            markDirty();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // Fail closed: a malformed optional-mod value must not become a network pointer.
            markDirty();
        }
    }

    /** True after SSN's network traversal has assigned this bridge to a master. */
    public boolean isConnectedToSsnNetwork() {
        World currentWorld = getWorld();
        if (!hasSsnMaster || ssnMasterPosition == null || currentWorld == null
                || currentWorld.isRemote || ssnMasterDimension != currentWorld.provider.getDimension()
                || !currentWorld.isBlockLoaded(ssnMasterPosition)) return false;
        TileEntity master = currentWorld.getTileEntity(ssnMasterPosition);
        return master != null && !master.isInvalid() && SSN_MASTER.equals(master.getClass().getName());
    }

    private void refreshSsnMasterAt(BlockPos masterPosition) {
        World currentWorld = getWorld();
        if (currentWorld == null || currentWorld.isRemote || masterPosition == null
                || !currentWorld.isBlockLoaded(masterPosition)) return;
        TileEntity master = currentWorld.getTileEntity(masterPosition);
        if (master == null || master.isInvalid() || !SSN_MASTER.equals(master.getClass().getName())) {
            if (masterPosition.equals(ssnMasterPosition)) {
                hasSsnMaster = false;
                ssnMasterPosition = null;
                markDirty();
            }
            return;
        }
        try {
            Method refresh = master.getClass().getMethod("refreshNetwork");
            refresh.invoke(master);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
            // A refresh failure must never break block placement or world updates.
        }
    }

    /**
     * Ask an already-connected adjacent SSN master to rebuild its graph after
     * this bridge's neighbors change. The SSN block also receives its normal
     * neighbor notification; this is an additional safe refresh for table-side
     * changes and chunk reloads.
     */
    public void refreshAdjacentSsnNetwork() {
        World currentWorld = getWorld();
        SsnBinding binding = getSsnBinding();
        if (currentWorld == null || currentWorld.isRemote || binding == null) return;
        for (EnumFacing side : EnumFacing.values()) {
            BlockPos neighborPos = getPos().offset(side);
            if (!currentWorld.isBlockLoaded(neighborPos)) continue;
            TileEntity neighbor = currentWorld.getTileEntity(neighborPos);
            if (neighbor == null || neighbor.isInvalid()) continue;
            BlockPos masterPosition = null;

            if (SSN_MASTER.equals(neighbor.getClass().getName())) {
                masterPosition = neighborPos;
            } else if (neighbor.hasCapability(binding.capability, side.getOpposite())) {
                try {
                    Object connectable = neighbor.getCapability((Capability) binding.capability, side.getOpposite());
                    if (connectable != null && binding.connectableType.isInstance(connectable)) {
                        Object master = binding.getMasterPosMethod.invoke(connectable);
                        if (master != null && binding.dimPosType.isInstance(master)
                                && binding.dimensionField.getInt(master) == currentWorld.provider.getDimension()) {
                            Object raw = binding.blockPosMethod.invoke(master);
                            if (raw instanceof BlockPos) masterPosition = ((BlockPos) raw).toImmutable();
                        }
                    }
                } catch (ReflectiveOperationException | RuntimeException | LinkageError ignored) {
                    // Ignore incompatible or transient neighbor data.
                }
            }

            if (masterPosition != null) refreshSsnMasterAt(masterPosition);
        }
        if (hasSsnMaster && ssnMasterPosition != null
                && ssnMasterDimension == currentWorld.provider.getDimension()) {
            refreshSsnMasterAt(ssnMasterPosition);
        }
    }

    @Override public void onLoad() {
        super.onLoad();
        if (getWorld() != null && !getWorld().isRemote) refreshAdjacentSsnNetwork();
    }

    @Override public void onChunkUnload() {
        if (getWorld() != null && !getWorld().isRemote && hasSsnMaster
                && ssnMasterPosition != null
                && ssnMasterDimension == getWorld().provider.getDimension()) {
            refreshSsnMasterAt(ssnMasterPosition);
        }
        super.onChunkUnload();
    }

    @Override public boolean hasCapability(Capability<?> capability, EnumFacing facing) {
        SsnBinding binding = getSsnBinding();
        return (binding != null && capability == binding.capability && getSsnConnectable() != null)
                || super.hasCapability(capability, facing);
    }

    @Override @SuppressWarnings("unchecked")
    public <T> T getCapability(Capability<T> capability, EnumFacing facing) {
        SsnBinding binding = getSsnBinding();
        if (binding != null && capability == binding.capability) {
            Object connectable = getSsnConnectable();
            if (connectable != null) return (T) connectable;
        }
        return super.getCapability(capability, facing);
    }

    @Override public NBTTagCompound writeToNBT(NBTTagCompound compound) {
        super.writeToNBT(compound);
        compound.setBoolean("ssnHasMaster", hasSsnMaster && ssnMasterPosition != null);
        if (hasSsnMaster && ssnMasterPosition != null) {
            compound.setInteger("ssnMasterDimension", ssnMasterDimension);
            compound.setInteger("ssnMasterX", ssnMasterPosition.getX());
            compound.setInteger("ssnMasterY", ssnMasterPosition.getY());
            compound.setInteger("ssnMasterZ", ssnMasterPosition.getZ());
        }
        return compound;
    }

    @Override public void readFromNBT(NBTTagCompound compound) {
        super.readFromNBT(compound);
        hasSsnMaster = compound.getBoolean("ssnHasMaster")
                && compound.hasKey("ssnMasterDimension")
                && compound.hasKey("ssnMasterX")
                && compound.hasKey("ssnMasterY")
                && compound.hasKey("ssnMasterZ");
        if (hasSsnMaster) {
            ssnMasterDimension = compound.getInteger("ssnMasterDimension");
            ssnMasterPosition = new BlockPos(compound.getInteger("ssnMasterX"),
                    compound.getInteger("ssnMasterY"), compound.getInteger("ssnMasterZ"));
        } else {
            ssnMasterPosition = null;
        }
        ssnConnectable = null;
        ssnBinding = null;
    }
}
