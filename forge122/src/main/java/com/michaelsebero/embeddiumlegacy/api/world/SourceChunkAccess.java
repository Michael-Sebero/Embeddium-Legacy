package com.michaelsebero.embeddiumlegacy.api.world;

import net.minecraft.world.chunk.Chunk;

import javax.annotation.Nullable;

/**
 * Implemented by the {@code IBlockAccess} that Embeddium Legacy hands to block renderers while meshing a section. It is
 * neither a {@code World} nor a {@code ChunkCache}, so mods that keep per-chunk data of their own (capabilities, extra
 * block layers) can reach the chunk through this instead.
 * <p>
 * The chunk is the live one, as vanilla's {@code ChunkCache} gives it. Chunk builder threads may only read data that is
 * safe to read concurrently. A section is rebuilt when a render update is marked for it, as in vanilla.
 */
public interface SourceChunkAccess {

    /** The chunk the area being meshed was taken from, or {@code null} outside that area. */
    @Nullable
    Chunk getSourceChunk(int chunkX, int chunkZ);
}
