package com.mikael8367.nexustech;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Standalone regression tests for WirelessEnergy's bounded FE transfer policy. */
public final class WirelessEnergyTest {
    private WirelessEnergyTest() { }

    public static void main(String[] args) {
        testDistanceAndBudgetLimits();
        testIdentityDeduplication();
        testSimulationAndInvalidInputs();
        testReentrancyGuard();
        testAmbiguousReceiverFailureIsConservative();
        testNegativeReceiverResponseIsConservative();
        testCanReceiveFailureAfterEarlierTransfer();
        System.out.println("WirelessEnergyTest: all tests passed");
    }

    private static void testDistanceAndBudgetLimits() {
        FakeEndpoint near = new FakeEndpoint(3, 0, 0, 900);
        FakeEndpoint outsideHardLimit = new FakeEndpoint(17, 0, 0, 2000);
        List<WirelessEnergy.Endpoint> endpoints = Arrays.<WirelessEnergy.Endpoint>asList(
                near, outsideHardLimit);
        int moved = WirelessEnergy.transferForTest(0, 0, 0, 5000, 10000, false, endpoints);
        check(moved == 900, "hard max range and amount must be enforced");
        check(near.stored == 900, "near receiver must accept available FE");
        check(outsideHardLimit.stored == 0, "out-of-range endpoint must not be called");

        FakeEndpoint capped = new FakeEndpoint(1, 0, 0, 5000);
        moved = WirelessEnergy.transferForTest(0, 0, 0, 1500, 16, false,
                Arrays.<WirelessEnergy.Endpoint>asList(capped));
        check(moved == WirelessEnergy.MAX_TRANSFER, "per-call transfer cap must be 1000 FE");
        check(capped.stored == WirelessEnergy.MAX_TRANSFER, "receiver must only be offered the cap");
    }

    private static void testIdentityDeduplication() {
        FakeEndpoint receiver = new FakeEndpoint(2, 0, 0, 1000);
        List<WirelessEnergy.Endpoint> endpoints = new ArrayList<WirelessEnergy.Endpoint>();
        endpoints.add(receiver);
        endpoints.add(receiver);
        int moved = WirelessEnergy.transferForTest(0, 0, 0, 1000, 16, false, endpoints);
        check(moved == 1000, "same endpoint must not be counted more than once");
        check(receiver.calls == 1, "duplicate identity must only receive one callback");
    }

    private static void testSimulationAndInvalidInputs() {
        FakeEndpoint receiver = new FakeEndpoint(1, 0, 0, 50);
        int simulated = WirelessEnergy.transferForTest(0, 0, 0, 100, 16, true,
                Arrays.<WirelessEnergy.Endpoint>asList(receiver));
        check(simulated == 50, "simulation should report receiver capacity");
        check(receiver.stored == 0, "simulation must not mutate receiver state");
        check(receiver.calls == 1, "simulation should query receiver once");
        check(WirelessEnergy.transferForTest(0, 0, 0, 0, 16, false,
                Arrays.<WirelessEnergy.Endpoint>asList(receiver)) == 0,
                "zero budget must not transfer");
        check(WirelessEnergy.transferForTest(0, 0, 0, 10, -5, false,
                Arrays.<WirelessEnergy.Endpoint>asList(receiver)) == 0,
                "negative range is clamped to zero");
    }

    private static void testReentrancyGuard() {
        final FakeEndpoint receiver = new FakeEndpoint(1, 0, 0, 100);
        receiver.onReceive = new Runnable() {
            @Override public void run() {
                int nested = WirelessEnergy.transferForTest(1, 0, 0, 100, 16, false,
                        Arrays.<WirelessEnergy.Endpoint>asList(receiver));
                check(nested == 0, "recursive transfer must be blocked");
            }
        };
        int moved = WirelessEnergy.transferForTest(0, 0, 0, 20, 16, false,
                Arrays.<WirelessEnergy.Endpoint>asList(receiver));
        check(moved == 20, "outer transfer should remain intact");
        check(receiver.calls == 1, "nested attempt must not call receiver again");
    }

    private static void testAmbiguousReceiverFailureIsConservative() {
        final FakeEndpoint broken = new FakeEndpoint(1, 0, 0, 100);
        broken.throwAfterAccept = true;
        FakeEndpoint later = new FakeEndpoint(2, 0, 0, 100);
        int moved = WirelessEnergy.transferForTest(0, 0, 0, 10, 16, false,
                Arrays.<WirelessEnergy.Endpoint>asList(broken, later));
        check(moved == 10, "ambiguous mutation must consume the remaining source budget");
        check(broken.stored == 10, "throwing receiver may have mutated before failing");
        check(later.stored == 0, "later endpoints must not cause an unsafe retry");
    }

    private static void testNegativeReceiverResponseIsConservative() {
        final FakeEndpoint broken = new FakeEndpoint(1, 0, 0, 100);
        broken.negativeAfterAccept = true;
        FakeEndpoint later = new FakeEndpoint(2, 0, 0, 100);
        int moved = WirelessEnergy.transferForTest(0, 0, 0, 10, 16, false,
                Arrays.<WirelessEnergy.Endpoint>asList(broken, later));
        check(moved == 10, "negative actual response must consume the reserved source budget");
        check(broken.stored == 10, "negative receiver may have mutated before responding");
        check(later.stored == 0 && later.calls == 0,
                "later endpoints must not receive after an ambiguous negative response");
    }

    private static void testCanReceiveFailureAfterEarlierTransfer() {
        final FakeEndpoint first = new FakeEndpoint(1, 0, 0, 4);
        final FakeEndpoint brokenSimulation = new FakeEndpoint(2, 0, 0, 100);
        brokenSimulation.onCanReceive = new Runnable() {
            @Override public void run() { brokenSimulation.probeMutations++; }
        };
        brokenSimulation.throwFromCanReceive = true;
        final FakeEndpoint lastSimulation = new FakeEndpoint(3, 0, 0, 100);
        int simulated = WirelessEnergy.transferForTest(0, 0, 0, 10, 16, true,
                Arrays.<WirelessEnergy.Endpoint>asList(first, brokenSimulation, lastSimulation));
        check(simulated == 10, "simulation should skip failed canReceive and continue");
        check(first.stored == 0 && brokenSimulation.stored == 0 && lastSimulation.stored == 0,
                "canReceive simulation must not store energy");
        check(lastSimulation.calls == 1, "simulation should continue after canReceive failure");
        check(brokenSimulation.probeMutations == 1, "failed simulation probe was invoked");

        final FakeEndpoint actualFirst = new FakeEndpoint(1, 0, 0, 4);
        final FakeEndpoint brokenActual = new FakeEndpoint(2, 0, 0, 100);
        brokenActual.onCanReceive = new Runnable() {
            @Override public void run() { brokenActual.stored += 2; }
        };
        brokenActual.throwFromCanReceive = true;
        final FakeEndpoint actualLast = new FakeEndpoint(3, 0, 0, 100);
        final int sourceBefore = 20;
        int moved = WirelessEnergy.transferForTest(0, 0, 0, 10, 16, false,
                Arrays.<WirelessEnergy.Endpoint>asList(actualFirst, brokenActual, actualLast));
        int sourceAfter = sourceBefore - moved;
        check(moved == 10, "real canReceive failure must consume the entire budget");
        check(actualFirst.stored == 4, "earlier successful transfer must be retained");
        check(brokenActual.stored == 2, "ambiguous canReceive mutation must be retained");
        check(actualLast.calls == 0, "later endpoints must not run after real callback failure");
        check(sourceAfter + actualFirst.stored + brokenActual.stored + actualLast.stored <= sourceBefore,
                "ambiguous canReceive failure must not duplicate energy");
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class FakeEndpoint implements WirelessEnergy.Endpoint {
        private final Object identity = new Object();
        private final int x, y, z, capacity;
        private int stored;
        private int calls;
        private boolean throwAfterAccept;
        private boolean negativeAfterAccept;
        private boolean throwFromCanReceive;
        private int probeMutations;
        private Runnable onCanReceive;
        private Runnable onReceive;

        FakeEndpoint(int x, int y, int z, int capacity) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.capacity = capacity;
        }

        @Override public Object identity() { return identity; }
        @Override public int x() { return x; }
        @Override public int y() { return y; }
        @Override public int z() { return z; }
        @Override public boolean canReceive() {
            if (onCanReceive != null) onCanReceive.run();
            if (throwFromCanReceive) throw new IllegalStateException("simulated canReceive failure");
            return stored < capacity;
        }
        @Override public int receive(int amount, boolean simulate) {
            calls++;
            if (onReceive != null) onReceive.run();
            int accepted = Math.min(amount, capacity - stored);
            if (!simulate) stored += accepted;
            if (throwAfterAccept) throw new IllegalStateException("simulated ambiguous mutation");
            if (negativeAfterAccept) return -1;
            return accepted;
        }
    }
}
