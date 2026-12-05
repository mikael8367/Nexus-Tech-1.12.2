package com.mikael8367.nexustech;

import net.minecraft.init.Bootstrap;

/** Regression coverage for FE endpoint and world lookup failures. */
public final class EnergyNetworkFailureRegressionTest extends NexusEnergyTestSupport {
    static void negativeReceiveResult() throws Exception {
        FakeWorld w = world(false); Generator generator = new Generator(); generator.energy = 200;
        final int[] firstCalls = {0};
        Endpoint first = new Endpoint(0, true, false) {
            @Override public int receiveEnergy(int amount, boolean simulate) {
                firstCalls[0]++;
                return super.receiveEnergy(amount, simulate);
            }
        };
        first.receiveLimit = 40;
        Endpoint invalid = new Endpoint(0, true, false) {
            int calls;
            @Override public int receiveEnergy(int amount, boolean simulate) {
                calls++;
                if (!simulate) energy += Math.min(20, amount);
                return -25;
            }
        };
        final int[] laterCalls = {0};
        Endpoint later = new Endpoint(0, true, false) {
            @Override public int receiveEnergy(int amount, boolean simulate) {
                laterCalls[0]++;
                return super.receiveEnergy(amount, simulate);
            }
        };
        later.receiveLimit = 30;
        w.put(O, generator); w.put(O.down(), first); w.put(O.up(), invalid); w.put(O.north(), later);

        eq(EnergyNetwork.send(w, O, O, 100, true, false), 70,
                "simulation clamps negative response and continues to later endpoint");
        eq(first.energy + invalid.energy + later.energy, 0, "negative-response simulation mutates no sink");
        eq(firstCalls[0], 1, "first endpoint simulated once");
        eq(laterCalls[0], 1, "later endpoint still simulated");

        generator.update();
        eq(generator.energy, 100, "negative actual response reserves the full sender offer");
        eq(first.energy, 40, "earlier successful actual transfer retained");
        eq(invalid.energy, 20, "mutation before negative response retained");
        eq(later.energy, 0, "later endpoint untouched after ambiguous actual response");
        eq(firstCalls[0], 2, "first endpoint actual transfer");
        eq(laterCalls[0], 1, "later endpoint not called during actual transfer");
        ok(generator.energy + first.energy + invalid.energy + later.energy <= 200,
                "negative actual response cannot duplicate FE");
    }

    static void worldLookupFailures() throws Exception {
        for (boolean failLoaded : new boolean[]{true, false}) {
            FakeWorld w = world(false); Generator generator = new Generator(); generator.energy = 200;
            Endpoint first = new Endpoint(0, true, false); first.receiveLimit = 40;
            Endpoint later = new Endpoint(0, true, false);
            w.put(O, generator); w.put(O.down(), first); w.put(O.north(), later);
            w.failPosition = O.up(); w.failLoaded = failLoaded;
            generator.update();
            eq(generator.energy, 100, "world failure reserves actual push offer");
            eq(first.energy, 40, "earlier sink remains credited");
            eq(later.energy, 0, "later sink not touched after lookup failure");
            ok(generator.energy + first.energy + later.energy <= 200, "world failure cannot duplicate FE");
            w.failPosition = null;
            eq(EnergyNetwork.send(w, O, O, 1, true, false), 1, "guard released after world failure");

            FakeWorld p = world(false); Crusher crusher = new Crusher();
            Endpoint source = new Endpoint(100, false, true); source.extractLimit = 40;
            Endpoint remaining = new Endpoint(100, false, true);
            p.put(O, crusher); p.put(O.down(), source); p.put(O.north(), remaining);
            p.failPosition = O.up(); p.failLoaded = failLoaded;
            int moved = EnergyNetwork.pull(p, O, O, 100, false, true);
            eq(moved, 40, "world failure preserves earlier known pull");
            eq(source.energy, 60, "earlier source debited");
            eq(remaining.energy, 100, "later source not touched");
            p.failPosition = null;
            eq(EnergyNetwork.pull(p, O, O, 1, true, true), 1, "pull guard released");
        }
    }

    public static void main(String[] args) throws Exception {
        Bootstrap.register(); setupCapability();
        negativeReceiveResult(); worldLookupFailures();
        Bootstrap.printToSYSOUT("PASS negative FE response and world lookup regressions");
    }
}
