package com.michaelsebero.embeddiumlegacy.api.shader;

import net.minecraft.block.state.IBlockState;

/**
 * Marker for {@code BufferBuilder}s that Embeddium Legacy fills with plain vanilla {@code BLOCK} vertices while meshing a
 * section (fluids and blocks with special renderers go through them) and converts afterwards.
 * <p>
 * Shader mods that widen the vertex format of ordinary buffer builders must not do so for these: the conversion reads the
 * vanilla layout. Per-block data for such quads is supplied through {@link BlockAwareChunkVertexEncoder} instead.
 * <p>
 * Code that draws something on behalf of another block while a block is being rendered (for example the water of a
 * waterlogged block, drawn from the block's own {@code renderBlock}) can say so with {@link #pushBlockContext} and
 * {@link #popBlockContext}, so that shader mods see those quads as that block's: as water rather than as the plant in it.
 */
public interface VanillaFormatBufferBuilder {

    /**
     * Until {@link #popBlockContext()}, quads drawn at the current block position, into any layer, are attributed to
     * {@code state} instead of the block being meshed. Cheap, and a no-op returning {@code false} when no shader mod is
     * listening, outside a block, or when a context is already pushed (no nesting).
     *
     * @param fluid whether the quads are a fluid's, as opposed to a block model's
     * @return whether the context was pushed; call {@link #popBlockContext()} only if it was
     */
    default boolean pushBlockContext(IBlockState state, boolean fluid) {
        return false;
    }

    /** Ends what {@link #pushBlockContext} began: following quads belong to the block being meshed again. */
    default void popBlockContext() {
    }
}
