package com.michaelsebero.embeddiumlegacy.api.shader;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

/**
 * Implemented by a {@link org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexEncoder} that needs to know
 * which block the quads it is about to encode belong to, for example to write a shader pack's block id into each vertex.
 * <p>
 * The encoder's {@link org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexType} must also return
 * {@code true} from {@code usesBlockContext()}; without that, no context is tracked and these methods are never called.
 * <p>
 * Contract for every block (or fluid) of a section, on the chunk builder thread that owns the encoder:
 * <ol>
 *   <li>{@link #beginBlock} is called before any of its quads are encoded;</li>
 *   <li>zero or more quads are encoded, possibly across several encoders (one per render pass);</li>
 *   <li>{@link #endBlock} is called afterwards.</li>
 * </ol>
 * An encoder created while a block is in progress receives {@code beginBlock} for that block immediately, so it never
 * encodes a quad without context. Quads that vanilla's own renderers produce (fluids, blocks with special renderers)
 * are encoded after the whole section has been walked, but they are still bracketed by the block that made them.
 * <p>
 * <strong>Do not retain {@code pos}:</strong> it is a mutable position that Embeddium Legacy reuses.
 */
public interface BlockAwareChunkVertexEncoder {

    /**
     * @param state the block's state, already the extended state, as passed to the model
     * @param world a view of the area being meshed; only valid for the duration of the section build
     * @param pos   the block's world position (transient, see above)
     * @param fluid whether the quads about to come are a fluid's, as opposed to a block model's
     */
    void beginBlock(IBlockState state, IBlockAccess world, BlockPos pos, boolean fluid);

    void endBlock();
}
