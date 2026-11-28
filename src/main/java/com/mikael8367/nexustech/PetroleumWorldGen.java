package com.mikael8367.nexustech;

import java.util.Random;

import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkGenerator;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.fml.common.IWorldGenerator;

/** Sparse, chunk-local underground deposits; only vanilla stone may be replaced. */
public final class PetroleumWorldGen implements IWorldGenerator {
    private static final int OVERWORLD = 0;

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world,
                         IChunkGenerator chunkGenerator, IChunkProvider chunkProvider) {
        if (world == null || world.isRemote || world.provider.getDimension() != OVERWORLD
                || random.nextInt(32) != 0) {
            return;
        }

        // Keep the entire deposit inside the chunk currently being generated.
        int centerX = chunkX * 16 + 5 + random.nextInt(6);
        int centerZ = chunkZ * 16 + 5 + random.nextInt(6);
        int centerY = 8 + random.nextInt(25);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    int shape = dx * dx + 2 * dy * dy + dz * dz;
                    if (shape > 8 || random.nextInt(4) == 0) continue;
                    BlockPos pos = new BlockPos(centerX + dx, centerY + dy, centerZ + dz);
                    // Never replace ores, chests, structures, or any non-stone/player block.
                    if (world.isBlockLoaded(pos) && world.getBlockState(pos).getBlock() == Blocks.STONE) {
                        world.setBlockState(pos, NexusPetroleum.FLUID_BLOCK.getDefaultState(), 2);
                    }
                }
            }
        }
    }
}
