package com.mikael8367.nexustech;

import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.block.BlockLiquid;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Bootstrap;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DimensionType;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldType;
import net.minecraft.world.chunk.IChunkProvider;
import sun.misc.Unsafe;

/** Edge and integration tests for the wind and geothermal FE sources. */
public final class NexusRenewableGeneratorsTest extends NexusEnergyTestSupport {
    private static final BlockPos ABOVE = O.up();
    private static final BlockPos BELOW = O.down();

    static final class SkyProvider extends WorldProvider {
        SkyProvider() { hasSkyLight = true; }
        void setSky(boolean value) { hasSkyLight = value; }
        @Override public DimensionType getDimensionType() { return DimensionType.OVERWORLD; }
    }

    static final class SourceWorld extends World {
        Map<BlockPos, TileEntity> tiles;
        Map<BlockPos, IBlockState> states;
        Set<BlockPos> unloaded;
        boolean openSky = true, day = true, rain, thunder;
        int forbiddenBlockReads;
        private SourceWorld() { super(null, null, null, null, false); }
        @Override protected IChunkProvider createChunkProvider() { return null; }
        @Override protected boolean isChunkLoaded(int x, int z, boolean allowEmpty) { return true; }
        @Override public boolean isBlockLoaded(BlockPos p) { return !unloaded.contains(p); }
        @Override public TileEntity getTileEntity(BlockPos p) {
            if (unloaded.contains(p)) throw new AssertionError("queried unloaded tile " + p);
            return tiles.get(p);
        }
        @Override public IBlockState getBlockState(BlockPos p) {
            if (unloaded.contains(p)) { forbiddenBlockReads++; throw new AssertionError("queried unloaded block " + p); }
            IBlockState state = states.get(p);
            return state == null ? Blocks.AIR.getDefaultState() : state;
        }
        @Override public boolean canSeeSky(BlockPos p) { return openSky; }
        @Override public int getLightFor(EnumSkyBlock type, BlockPos p) { return openSky ? 15 : 0; }
        @Override public WorldType getWorldType() { return WorldType.DEFAULT; }
        @Override public void notifyLightSet(BlockPos p) { }
        @Override public boolean isDaytime() { return day; }
        @Override public boolean isRaining() { return rain; }
        @Override public boolean isThundering() { return thunder; }
        void put(BlockPos p, TileEntity tile) { tiles.put(p, tile); tile.setPos(p); tile.setWorld(this); }
        void setBlock(BlockPos p, IBlockState state) { states.put(p, state); }
    }

    static final class Wind extends MachineTile {
        Wind() { super(Kind.WIND_GENERATOR, 20000, 0); }
        @Override public void markDirty() { }
    }
    static final class Geothermal extends MachineTile {
        Geothermal() { super(Kind.GEOTHERMAL_GENERATOR, 20000, 0); }
        @Override public void markDirty() { }
    }

    static SourceWorld sourceWorld(boolean remote) throws Exception {
        Field field = Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        Unsafe unsafe = (Unsafe) field.get(null);
        SourceWorld world = (SourceWorld) unsafe.allocateInstance(SourceWorld.class);
        world.tiles = new HashMap<>();
        world.states = new HashMap<>();
        world.unloaded = new HashSet<>();
        // Unsafe allocation bypasses SourceWorld's field initializers too.
        world.openSky = true;
        world.day = true;
        SkyProvider provider = new SkyProvider();
        // Unsafe allocation bypasses the World constructor; make the mock's dimension explicit.
        provider.setSky(true);
        unsafe.putObject(world, unsafe.objectFieldOffset(World.class.getField("provider")), provider);
        unsafe.putBoolean(world, unsafe.objectFieldOffset(World.class.getField("isRemote")), remote);
        return world;
    }

    static void windAt(int y, boolean openSky, boolean skyDimension, boolean expected) throws Exception {
        SourceWorld world = sourceWorld(false);
        ((SkyProvider) world.provider).setSky(skyDimension);
        world.openSky = openSky;
        Wind wind = new Wind();
        world.put(new BlockPos(0, y, 0), wind);
        wind.update();
        eq(wind.energy, expected ? 16 : 0, "wind y=" + y + " openSky=" + openSky + " skyDimension=" + skyDimension);
    }

    static void testWindConditionsAndOutput() throws Exception {
        windAt(64, true, true, true);
        windAt(63, true, true, false);
        windAt(64, false, true, false);
        windAt(64, true, false, false);

        SourceWorld weather = sourceWorld(false);
        Wind wind = new Wind();
        weather.put(O, wind);
        weather.day = false;
        weather.rain = true;
        weather.thunder = true;
        wind.update();
        eq(wind.energy, 16, "wind works at night in rain/thunder");

        SourceWorld capped = sourceWorld(false);
        Wind almostFull = new Wind();
        almostFull.energy = almostFull.capacity - 5;
        capped.put(O, almostFull);
        almostFull.update();
        eq(almostFull.energy, almostFull.capacity, "wind clamps generation to remaining capacity");
        almostFull.update();
        eq(almostFull.energy, almostFull.capacity, "wind does not exceed capacity");

        SourceWorld network = sourceWorld(false);
        Wind emitter = new Wind();
        Endpoint receiver = new Endpoint(0, true, false);
        network.put(O, emitter);
        network.put(E, receiver);
        emitter.update();
        eq(receiver.energy, 16, "wind sends generated FE through adjacent energy capability");
        eq(emitter.energy, 0, "sent wind FE leaves generator buffer");

        SourceWorld unloaded = sourceWorld(false);
        Wind sheltered = new Wind();
        unloaded.put(O, sheltered);
        unloaded.unloaded.add(ABOVE);
        sheltered.update();
        eq(sheltered.energy, 0, "wind does not generate with above position unloaded");
        eq(unloaded.forbiddenBlockReads, 0, "wind never reads unloaded above block");

        SourceWorld client = sourceWorld(true);
        Wind clientWind = new Wind();
        Endpoint clientReceiver = new Endpoint(0, true, false);
        client.put(O, clientWind);
        client.put(E, clientReceiver);
        clientWind.update();
        eq(clientWind.energy, 0, "wind client-side generation disabled");
        eq(clientReceiver.energy, 0, "wind client-side network send disabled");
    }

    static void testGeothermalSourceRulesAndOutput() throws Exception {
        SourceWorld valid = sourceWorld(false);
        Geothermal geothermal = new Geothermal();
        Endpoint receiver = new Endpoint(0, true, false);
        valid.put(O, geothermal);
        valid.put(E, receiver);
        IBlockState lavaSource = Blocks.LAVA.getDefaultState().withProperty(BlockLiquid.LEVEL, Integer.valueOf(0));
        valid.setBlock(BELOW, lavaSource);
        geothermal.update();
        eq(receiver.energy, 24, "source lava below generates and sends 24 FE/t");
        eq(geothermal.energy, 0, "geothermal output drained into network");
        ok(valid.getBlockState(BELOW) == lavaSource, "geothermal does not consume or replace lava");
        geothermal.update();
        eq(receiver.energy, 48, "unconsumed lava source continues generating");
        ok(valid.getBlockState(BELOW) == lavaSource, "lava remains unchanged across ticks");

        SourceWorld flowing = sourceWorld(false);
        Geothermal noFlowing = new Geothermal();
        flowing.put(O, noFlowing);
        flowing.setBlock(BELOW, Blocks.FLOWING_LAVA.getDefaultState().withProperty(BlockLiquid.LEVEL, Integer.valueOf(1)));
        noFlowing.update();
        eq(noFlowing.energy, 0, "flowing lava with LEVEL>0 is not a source");

        SourceWorld adjacent = sourceWorld(false);
        Geothermal notBelow = new Geothermal();
        adjacent.put(O, notBelow);
        adjacent.setBlock(O.east(), lavaSource);
        notBelow.update();
        eq(notBelow.energy, 0, "lava beside generator does not qualify");

        SourceWorld absent = sourceWorld(false);
        Geothermal noLava = new Geothermal();
        absent.put(O, noLava);
        noLava.update();
        eq(noLava.energy, 0, "no lava source means no output");

        SourceWorld full = sourceWorld(false);
        Geothermal almostFull = new Geothermal();
        almostFull.energy = almostFull.capacity - 7;
        full.put(O, almostFull);
        full.setBlock(BELOW, lavaSource);
        almostFull.update();
        eq(almostFull.energy, almostFull.capacity, "geothermal clamps generation to remaining capacity");
        almostFull.update();
        eq(almostFull.energy, almostFull.capacity, "geothermal cannot exceed capacity");

        SourceWorld unloaded = sourceWorld(false);
        Geothermal guarded = new Geothermal();
        unloaded.put(O, guarded);
        unloaded.unloaded.add(BELOW);
        guarded.update();
        eq(guarded.energy, 0, "unloaded block below gives no geothermal output");
        eq(unloaded.forbiddenBlockReads, 0, "geothermal does not query unloaded chunk below");

        SourceWorld client = sourceWorld(true);
        Geothermal clientGeothermal = new Geothermal();
        Endpoint clientReceiver = new Endpoint(0, true, false);
        client.put(O, clientGeothermal);
        client.put(E, clientReceiver);
        client.setBlock(BELOW, lavaSource);
        clientGeothermal.update();
        eq(clientGeothermal.energy, 0, "geothermal client-side generation disabled");
        eq(clientReceiver.energy, 0, "geothermal client-side network send disabled");
        ok(client.getBlockState(BELOW) == lavaSource, "client does not consume lava");
    }

    static JsonObject readJson(String path) throws Exception {
        java.io.InputStream stream = NexusRenewableGeneratorsTest.class.getResourceAsStream(path);
        ok(stream != null, "resource exists: " + path);
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader).getAsJsonObject();
        }
    }

    static void testAssetsAndRecipes() throws Exception {
        String[] names = { "wind_generator", "geothermal_generator" };
        for (String name : names) {
            readJson("/assets/nexustech/blockstates/" + name + ".json");
            readJson("/assets/nexustech/models/block/" + name + ".json");
            readJson("/assets/nexustech/models/item/" + name + ".json");
            JsonObject recipe = readJson("/assets/nexustech/recipes/" + name + ".json");
            ok("minecraft:crafting_shaped".equals(recipe.get("type").getAsString()), name + " shaped recipe type");
            ok(("nexustech:" + name).equals(recipe.getAsJsonObject("result").get("item").getAsString()), name + " recipe result");
        }
    }

    public static void main(String[] args) throws Exception {
        Bootstrap.register();
        setupCapability();
        testWindConditionsAndOutput();
        testGeothermalSourceRulesAndOutput();
        testAssetsAndRecipes();
        Bootstrap.printToSYSOUT("PASS wind/geothermal source, edge, server, capacity, network and asset checks");
    }
}
