package com.mikael8367.nexustech;

/** Dedicated tile-entity types for the additional generators. */
public final class SpecialMachineTileTypes {
    private SpecialMachineTileTypes() { }
    public static class CreativeGenerator extends MachineTile { public CreativeGenerator() { super(Kind.CREATIVE_GENERATOR, 0, 0); } }
    public static class EnderGenerator extends MachineTile { public EnderGenerator() { super(Kind.ENDER_GENERATOR, 30000, 2); } }
    public static class XpGenerator extends MachineTile { public XpGenerator() { super(Kind.XP_GENERATOR, 16000, 2); } }
    public static class MatterGenerator extends MachineTile { public MatterGenerator() { super(Kind.MATTER_GENERATOR, 30000, 2); } }
    public static class AntimatterGenerator extends MachineTile { public AntimatterGenerator() { super(Kind.ANTIMATTER_GENERATOR, 60000, 2); } }
    public static class DimensionalGenerator extends MachineTile { public DimensionalGenerator() { super(Kind.DIMENSIONAL_GENERATOR, 24000, 0); } }
    public static class BiomassGenerator extends MachineTile { public BiomassGenerator() { super(Kind.BIOMASS_GENERATOR, 24000, 2); } }
    public static class FusionReactor extends MachineTile { public FusionReactor() { super(Kind.FUSION_REACTOR, 80000, 2); } }
    public static class HydrogenGenerator extends MachineTile { public HydrogenGenerator() { super(Kind.HYDROGEN_GENERATOR, 30000, 2); } }
    public static class SteamTurbine extends MachineTile { public SteamTurbine() { super(Kind.STEAM_TURBINE, 30000, 2); } }
    public static class EndGenerator extends MachineTile { public EndGenerator() { super(Kind.END_GENERATOR, 60000, 2); } }
    public static class StellarCollector extends MachineTile { public StellarCollector() { super(Kind.STELLAR_COLLECTOR, 20000, 0); } }
}
