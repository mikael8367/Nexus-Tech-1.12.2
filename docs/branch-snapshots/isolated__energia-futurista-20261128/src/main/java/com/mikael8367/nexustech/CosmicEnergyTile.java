package com.mikael8367.nexustech;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;

/** Finite endgame generators using the existing FE capability and GUI. */
public abstract class CosmicEnergyTile extends MachineTile {
    private static final int MAX_PUSH_PER_TICK = 1000;
    private final int rate, duration;
    private final Item fuelItem;
    private final boolean solar, outsideOverworld;

    protected CosmicEnergyTile(Kind kind, int capacity, int rate, int duration,
                               Item fuelItem, boolean solar, boolean outsideOverworld) {
        super(kind, capacity, solar ? 0 : 2);
        this.rate = Math.max(0, rate);
        this.duration = Math.max(0, duration);
        this.fuelItem = fuelItem;
        this.solar = solar;
        this.outsideOverworld = outsideOverworld;
    }

    @Override public void update() {
        if (world == null || world.isRemote || !world.isBlockLoaded(pos)) return;
        if (!dimensionAllowed(world.provider.getDimension(), outsideOverworld)) return;
        if (solar) tickSolar(); else tickFuel();
        pushStoredEnergy();
    }

    private void tickSolar() {
        if (!world.provider.hasSkyLight() || !world.isDaytime() || world.isRaining() || world.isThundering()) return;
        BlockPos sky = pos.up();
        if (!world.isBlockLoaded(sky) || !world.canSeeSky(sky)
                || world.getLightFor(EnumSkyBlock.SKY, sky) < 15) return;
        generate(rate);
    }

    private void tickFuel() {
        if (rate <= 0 || duration <= 0 || capacity - energy < rate) return;
        if (burn <= 0) {
            ItemStack fuel = inventory.getStackInSlot(0);
            if (fuel.isEmpty() || fuel.getItem() != fuelItem) return;
            ItemStack remainder = fuelItem.getContainerItem(fuel);
            if (remainder == null) remainder = ItemStack.EMPTY;
            if (!remainder.isEmpty() && !MachineTileLogic.outputFits(this, remainder)) return;
            fuel.shrink(1);
            if (fuel.isEmpty()) inventory.setStackInSlot(0, ItemStack.EMPTY);
            if (!remainder.isEmpty()) MachineTileLogic.addOutput(this, remainder);
            burn = burnTotal = duration;
        }
        burn--;
        generate(rate);
        markDirty();
    }

    private void generate(int amount) {
        int generated = generationAmount(capacity - energy, amount);
        if (generated > 0) { energy += generated; markDirty(); }
    }

    private void pushStoredEnergy() {
        int offered = Math.min(energy, MAX_PUSH_PER_TICK);
        if (offered <= 0) return;
        energy -= offered;
        markDirty();
        int moved = 0;
        try { moved = EnergyNetwork.send(world, pos, pos, offered, false, false); }
        catch (RuntimeException ambiguousFailure) { moved = offered; }
        finally {
            // Ambiguous endpoint failures are treated as consumed, preferring loss to duplication.
            int refund = Math.max(0, offered - Math.max(0, Math.min(offered, moved)));
            energy = Math.min(capacity, energy + refund);
            markDirty();
        }
    }

    static int generationAmount(int free, int rate) {
        return free < rate || rate <= 0 ? 0 : Math.min(free, rate);
    }
    static boolean dimensionAllowed(int dimension, boolean outsideOverworld) {
        return !outsideOverworld || dimension != 0;
    }

    public static final class StellarCollector extends CosmicEnergyTile {
        public StellarCollector() { super(Kind.SOLAR, 64000, 160, 0, null, true, false); }
    }
    public static final class SingularityGenerator extends CosmicEnergyTile {
        public SingularityGenerator() { super(Kind.MATTER_GENERATOR, 192000, 320, 600, NexusFuelItems.MATTER_CELL, false, false); }
    }
    public static final class QuantumReactor extends CosmicEnergyTile {
        public QuantumReactor() { super(Kind.FUSION_REACTOR, 288000, 480, 600, NexusFuelItems.HYDROGEN_CELL, false, false); }
    }
    public static final class DimensionalReactor extends CosmicEnergyTile {
        public DimensionalReactor() { super(Kind.END_GENERATOR, 240000, 400, 600, Items.DRAGON_BREATH, false, true); }
    }
    public static final class DarkMatterGenerator extends CosmicEnergyTile {
        public DarkMatterGenerator() { super(Kind.ANTIMATTER_GENERATOR, 240000, 400, 600, NexusFuelItems.ANTIMATTER_CELL, false, false); }
    }
    public static final class CosmicReactor extends CosmicEnergyTile {
        public CosmicReactor() { super(Kind.STEAM_TURBINE, 480000, 800, 600, NexusFuelItems.STEAM_CELL, false, false); }
    }
}
