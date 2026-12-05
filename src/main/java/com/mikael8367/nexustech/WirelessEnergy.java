package com.mikael8367.nexustech;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

/** Bounded, server-only wireless FE delivery to already-loaded tile entities. */
public final class WirelessEnergy {
    /** Hard bound: at most the 3x3 chunks intersecting this radius are considered. */
    public static final int MAX_DISTANCE = 16;
    /** Per-call safety bound; callers may request a smaller amount. */
    public static final int MAX_TRANSFER = 1000;
    /** Bounds work even if nearby chunks contain unusually many tile entities. */
    static final int MAX_CANDIDATES = 1024;

    private static final ThreadLocal<Boolean> ACTIVE = new ThreadLocal<Boolean>();

    private WirelessEnergy() { }

    /**
     * Deliver up to {@code amount} FE from an already-reserved source budget to
     * loaded FE receivers within {@code maxDistance} blocks of {@code sourcePos}.
     * This method never extracts from the source: the caller must reserve/debit
     * the budget before calling and restore {@code amount - returned} afterward.
     *
     * @return FE accepted, capped at the caller's request and {@link #MAX_TRANSFER}.
     *         If a real receiver throws after an ambiguous mutation, the remaining
     *         budget is conservatively reported as spent to avoid energy duplication.
     */
    public static int send(World world, BlockPos sourcePos, int amount,
                           int maxDistance, boolean simulate) {
        if (world == null || sourcePos == null || world.isRemote || amount <= 0
                || Boolean.TRUE.equals(ACTIVE.get()) || !(world instanceof WorldServer)
                || !world.isBlockLoaded(sourcePos)) return 0;

        final int budget = Math.min(amount, MAX_TRANSFER);
        final int radius = clamp(maxDistance, 0, MAX_DISTANCE);
        final int sourceX = sourcePos.getX();
        final int sourceY = sourcePos.getY();
        final int sourceZ = sourcePos.getZ();
        final long radiusSquared = (long) radius * (long) radius;
        ACTIVE.set(Boolean.TRUE);
        try {
            ChunkProviderServer provider = ((WorldServer) world).getChunkProvider();
            List<Endpoint> endpoints = new ArrayList<Endpoint>();
            Set<TileEntity> seenTiles = Collections.newSetFromMap(
                    new IdentityHashMap<TileEntity, Boolean>());
            int minChunkX = (sourceX - radius) >> 4;
            int maxChunkX = (sourceX + radius) >> 4;
            int minChunkZ = (sourceZ - radius) >> 4;
            int maxChunkZ = (sourceZ + radius) >> 4;
            int examined = 0;
            outer:
            for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
                for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                    // getLoadedChunk is a lookup only; unlike provideChunk/getChunk,
                    // it does not generate or force-load a chunk.
                    Chunk chunk = provider.getLoadedChunk(chunkX, chunkZ);
                    if (chunk == null) continue;
                    for (TileEntity tile : chunk.getTileEntityMap().values()) {
                        if (++examined > MAX_CANDIDATES) break outer;
                        if (tile == null || tile.isInvalid() || tile.getWorld() != world
                                || !seenTiles.add(tile)) continue;
                        BlockPos pos = tile.getPos();
                        if (pos == null || pos.equals(sourcePos)) continue;
                        long dx = (long) pos.getX() - sourceX;
                        long dy = (long) pos.getY() - sourceY;
                        long dz = (long) pos.getZ() - sourceZ;
                        if (dx * dx + dy * dy + dz * dz > radiusSquared) continue;
                        endpoints.add(new TileEndpoint(world, tile));
                    }
                }
            }
            return transferUnsafe(sourceX, sourceY, sourceZ, budget, radius,
                    simulate, endpoints);
        } finally {
            ACTIVE.remove();
        }
    }

    private static int transferUnsafe(int sourceX, int sourceY, int sourceZ,
                                      int amount, int maxDistance, boolean simulate,
                                      Iterable<? extends Endpoint> endpoints) {
        int budget = Math.min(Math.max(amount, 0), MAX_TRANSFER);
        int radius = clamp(maxDistance, 0, MAX_DISTANCE);
        if (budget == 0 || endpoints == null) return 0;
        long radiusSquared = (long) radius * (long) radius;
        Set<Object> visited = Collections.newSetFromMap(
                new IdentityHashMap<Object, Boolean>());
        int moved = 0;
        for (Endpoint endpoint : endpoints) {
            if (endpoint == null || moved >= budget) continue;
            try {
                Object identity = endpoint.identity();
                if (identity == null || !visited.add(identity)) continue;
                long dx = (long) endpoint.x() - sourceX;
                long dy = (long) endpoint.y() - sourceY;
                long dz = (long) endpoint.z() - sourceZ;
                if (dx * dx + dy * dy + dz * dz > radiusSquared) continue;
                if (!endpoint.canReceive()) continue;
                int offered = budget - moved;
                int accepted = endpoint.receive(offered, simulate);
                if (accepted < 0) {
                    // A negative response violates IEnergyStorage. The endpoint may
                    // already have mutated, so never try another endpoint with this budget.
                    return simulate ? moved : budget;
                }
                moved += clamp(accepted, 0, offered);
            } catch (RuntimeException invalidEndpoint) {
                // Any endpoint callback may mutate before throwing. On a real
                // transfer the full source budget is ambiguous: consume it and stop.
                if (!simulate) return budget;
                // Simulation has no source debit; skip this endpoint and continue.
            }
        }
        return moved;
    }

    // Package-private seam: lets the standalone regression suite exercise the
    // exact transfer policy with fake FE endpoints, without loading Minecraft.
    static int transferForTest(int sourceX, int sourceY, int sourceZ, int amount,
                               int maxDistance, boolean simulate,
                               Iterable<? extends Endpoint> endpoints) {
        if (Boolean.TRUE.equals(ACTIVE.get())) return 0;
        ACTIVE.set(Boolean.TRUE);
        try {
            return transferUnsafe(sourceX, sourceY, sourceZ, amount, maxDistance,
                    simulate, endpoints);
        } finally {
            ACTIVE.remove();
        }
    }

    interface Endpoint {
        Object identity();
        int x();
        int y();
        int z();
        boolean canReceive();
        int receive(int amount, boolean simulate);
    }

    private static final class TileEndpoint implements Endpoint {
        private final World world;
        private final TileEntity tile;

        TileEndpoint(World world, TileEntity tile) {
            this.world = world;
            this.tile = tile;
        }

        @Override public Object identity() { return tile; }
        @Override public int x() { return tile.getPos().getX(); }
        @Override public int y() { return tile.getPos().getY(); }
        @Override public int z() { return tile.getPos().getZ(); }

        private boolean loadedAndValid() {
            BlockPos pos = tile.getPos();
            return pos != null && !tile.isInvalid() && tile.getWorld() == world
                    && world.isBlockLoaded(pos);
        }

        private boolean excludedWirelessTarget() {
            if (!(tile instanceof MachineTile)) return false;
            MachineTile.Kind kind = ((MachineTile) tile).kind;
            // Never bounce FE back into a source, cable network, or another transmitter.
            return kind == MachineTile.Kind.CABLE || kind == MachineTile.Kind.WIRELESS_TRANSMITTER
                    || kind == MachineTile.Kind.SOLAR || kind == MachineTile.Kind.TURBINE
                    || kind == MachineTile.Kind.GENERATOR || kind == MachineTile.Kind.LAVA_GENERATOR
                    || kind == MachineTile.Kind.WIND_GENERATOR || kind == MachineTile.Kind.GEOTHERMAL_GENERATOR
                    || kind == MachineTile.Kind.CREATIVE_GENERATOR || kind == MachineTile.Kind.DIMENSIONAL_GENERATOR
                    || MachineTileLogic.isFuelGenerator(kind);
        }

        @Override public boolean canReceive() {
            if (!loadedAndValid() || excludedWirelessTarget()) return false;
            for (EnumFacing side : EnumFacing.VALUES) {
                IEnergyStorage storage = tile.getCapability(CapabilityEnergy.ENERGY, side);
                if (storage != null && storage.canReceive()) return true;
            }
            return false;
        }

        @Override public int receive(int amount, boolean simulate) {
            if (!loadedAndValid() || excludedWirelessTarget()) return 0;
            for (EnumFacing side : EnumFacing.VALUES) {
                IEnergyStorage storage = tile.getCapability(CapabilityEnergy.ENERGY, side);
                if (storage == null || !storage.canReceive()) continue;
                int accepted = storage.receiveEnergy(amount, simulate);
                // Stop on every non-zero response, including an invalid negative one.
                // Retrying another face could credit the same endpoint twice.
                if (accepted != 0) return accepted;
            }
            return 0;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
