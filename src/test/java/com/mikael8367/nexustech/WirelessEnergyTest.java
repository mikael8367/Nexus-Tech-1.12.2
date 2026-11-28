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

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class FakeEndpoint implements WirelessEnergy.Endpoint {
        private final Object identity = new Object();
        private final int x, y, z, capacity;
        private int stored;
        private int calls;
        private boolean throwAfterAccept;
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
        @Override public boolean canReceive() { return stored < capacity; }
        @Override public int receive(int amount, boolean simulate) {
            calls++;
            if (onReceive != null) onReceive.run();
            int accepted = Math.min(amount, capacity - stored);
            if (!simulate) stored += accepted;
            if (throwAfterAccept) throw new IllegalStateException("simulated ambiguous mutation");
            return accepted;
        }
    }
}
