package dev.vfxlab;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public final class MossSources {
    private MossSources() {}

    public static boolean exposed(Level level, BlockPos pos) {
        return level.hasChunkAt(pos) && level.getBlockState(pos).is(Blocks.MOSS_BLOCK)
                && level.getBlockState(pos.above()).isAir();
    }
}
