package org.taumc.celeritas.impl.render.terrain.compile;

import com.michaelsebero.embeddiumlegacy.api.shader.BlockAwareChunkVertexEncoder;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexEncoder;

import java.util.ArrayList;
import java.util.List;

/**
 * Tells the {@link BlockAwareChunkVertexEncoder}s of one chunk build context which block is being meshed.
 * <p>
 * Disabled (every method returns immediately) unless the vertex type in use asks for block context, so the default
 * renderer pays nothing for this.
 */
public final class BlockContextBroadcaster {
    private final boolean enabled;
    private final List<BlockAwareChunkVertexEncoder> encoders = new ArrayList<>(4);

    private boolean inBlock;
    private IBlockState state;
    private IBlockAccess world;
    private BlockPos pos;
    private boolean fluid;

    public BlockContextBroadcaster(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return this.enabled;
    }

    /** Registered with {@code ChunkBuildBuffers#setEncoderListener}. */
    public void onEncoderCreated(ChunkVertexEncoder encoder) {
        if (this.enabled && encoder instanceof BlockAwareChunkVertexEncoder) {
            BlockAwareChunkVertexEncoder aware = (BlockAwareChunkVertexEncoder) encoder;
            this.encoders.add(aware);
            // Encoders appear the first time a pass gets a quad, which can be in the middle of a block.
            if (this.inBlock) {
                aware.beginBlock(this.state, this.world, this.pos, this.fluid);
            }
        }
    }

    public void begin(IBlockState state, IBlockAccess world, BlockPos pos, boolean fluid) {
        if (!this.enabled) {
            return;
        }
        this.inBlock = true;
        this.state = state;
        this.world = world;
        this.pos = pos;
        this.fluid = fluid;
        for (int i = 0; i < this.encoders.size(); i++) {
            this.encoders.get(i).beginBlock(state, world, pos, fluid);
        }
    }

    public void end() {
        if (!this.enabled || !this.inBlock) {
            return;
        }
        for (int i = 0; i < this.encoders.size(); i++) {
            this.encoders.get(i).endBlock();
        }
        this.inBlock = false;
        this.state = null;
        this.world = null;
        this.pos = null;
    }
}
