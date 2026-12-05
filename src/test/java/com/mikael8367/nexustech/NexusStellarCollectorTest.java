package com.mikael8367.nexustech;

import net.minecraft.init.Bootstrap;
import net.minecraftforge.energy.CapabilityEnergy;

/** Star collector gating, finite buffer, registration, and output contract. */
public final class NexusStellarCollectorTest {
    private static void check(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
    private static void eq(int expected, int actual, String message) {
        if (expected != actual) throw new AssertionError(message + ": " + actual + " != " + expected);
    }
    private static final class Tile extends SpecialMachineTileTypes.StellarCollector {
        @Override public void markDirty() { }
    }
    public static void main(String[] args) throws Exception {
        Bootstrap.register();
        NexusEnergyTestSupport.setupCapability();
        check(StellarCollectorLogic.canCollectStarlight(true, false, false, false, true, true, 4), "clear night sky collects");
        check(!StellarCollectorLogic.canCollectStarlight(false, false, false, false, true, true, 4), "no-sky dimension rejected");
        check(!StellarCollectorLogic.canCollectStarlight(true, true, false, false, true, true, 15), "daytime rejected");
        check(!StellarCollectorLogic.canCollectStarlight(true, false, true, false, true, true, 4), "rain rejected");
        check(!StellarCollectorLogic.canCollectStarlight(true, false, false, true, true, true, 4), "thunder rejected");
        check(!StellarCollectorLogic.canCollectStarlight(true, false, false, false, false, true, 4), "unloaded sky position rejected");
        check(!StellarCollectorLogic.canCollectStarlight(true, false, false, false, true, false, 4), "roof rejected");
        check(!StellarCollectorLogic.canCollectStarlight(true, false, false, false, true, true, 0), "zero skylight rejected");
        Tile tile = new Tile();
        StellarCollectorLogic.tickStellarCollector(tile, false);
        eq(0, tile.energy, "no generation without stars");
        StellarCollectorLogic.tickStellarCollector(tile, true);
        eq(12, tile.energy, "12 FE generated per eligible tick");
        tile.energy = tile.capacity - 5;
        StellarCollectorLogic.tickStellarCollector(tile, true);
        eq(tile.capacity, tile.energy, "generation clamped at finite buffer");
        check(tile.getCapability(CapabilityEnergy.ENERGY, null).canExtract(), "collector exposes stored FE");
        check(!tile.getCapability(CapabilityEnergy.ENERGY, null).canReceive(), "collector cannot inject external energy");
        Bootstrap.printToSYSOUT("PASS stellar collector environment, finite storage, and capability checks");
    }
}
