package com.mikael8367.nexustech;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;

/** Conditions and bounded generation for the stellar collector. */
final class StellarCollectorLogic {
    private StellarCollectorLogic() {}
    /** Star collector requires an exposed night sky and positive skylight. */
    static boolean canCollectStarlight(boolean hasSkyLight, boolean daytime, boolean raining,
            boolean thundering, boolean aboveLoaded, boolean skyVisible, int skyLight) {
        return hasSkyLight && !daytime && !raining && !thundering && aboveLoaded && skyVisible && skyLight > 0;
    }
    static boolean hasStarlight(World world, BlockPos above) {
        if (!world.provider.hasSkyLight() || world.isDaytime() || world.isRaining() || world.isThundering()
                || !world.isBlockLoaded(above)) return false;
        return canCollectStarlight(true, false, false, false, true,
                world.canSeeSky(above), world.getLightFor(EnumSkyBlock.SKY, above));
    }
    static void tickStellarCollector(MachineTile tile, boolean starrySky) {
        if (starrySky) MachineTileLogic.generate(tile, 12);
    }
}
