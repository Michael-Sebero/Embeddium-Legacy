package com.michaelsebero.embeddiumlegacy.api.render;

import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import java.util.function.BiPredicate;

/**
 * Hooks into how Embeddium Legacy meshes sections, for what vanilla mods do by patching {@code RenderChunk#rebuildChunk}
 * (which Embeddium Legacy replaces).
 */
public final class ChunkMeshingHooks {

    @SuppressWarnings("unchecked")
    private static volatile BiPredicate<IBlockAccess, BlockPos>[][] layerPredicates = new BiPredicate[BlockRenderLayer.values().length][0];

    /**
     * Also renders a block in {@code layer} where {@code predicate} says so, although its {@code canRenderInLayer} says no:
     * its {@code renderBlock} is called with that layer set, for a mod's dispatcher hook to draw something there (the
     * water of a waterlogged block, in the translucent layer). Register during mod loading. The predicate runs on chunk
     * builder threads, for every non-air block that doesn't render in the layer, so it must be cheap and thread-safe;
     * {@code pos} is mutable and must not be kept.
     */
    public static synchronized void addLayerPredicate(BlockRenderLayer layer, BiPredicate<IBlockAccess, BlockPos> predicate) {
        BiPredicate<IBlockAccess, BlockPos>[][] copy = layerPredicates.clone();
        BiPredicate<IBlockAccess, BlockPos>[] old = copy[layer.ordinal()];
        BiPredicate<IBlockAccess, BlockPos>[] grown = java.util.Arrays.copyOf(old, old.length + 1);
        grown[old.length] = predicate;
        copy[layer.ordinal()] = grown;
        layerPredicates = copy;
    }

    /** Internal: whether a registered predicate puts the block at {@code pos} into {@code layer}. */
    public static boolean extraLayer(BlockRenderLayer layer, IBlockAccess world, BlockPos pos) {
        BiPredicate<IBlockAccess, BlockPos>[] predicates = layerPredicates[layer.ordinal()];
        for (int i = 0; i < predicates.length; i++) {
            if (predicates[i].test(world, pos)) {
                return true;
            }
        }
        return false;
    }

    /** Internal: whether any predicate is registered, so the meshing loop can skip the checks entirely. */
    public static boolean hasLayerPredicates() {
        for (BiPredicate<IBlockAccess, BlockPos>[] predicates : layerPredicates) {
            if (predicates.length > 0) {
                return true;
            }
        }
        return false;
    }

    private ChunkMeshingHooks() {}
}
