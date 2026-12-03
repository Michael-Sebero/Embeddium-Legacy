package com.michaelsebero.embeddiumlegacy.api.world;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.embeddedt.embeddium.impl.render.chunk.map.ChunkStatus;
import org.embeddedt.embeddium.impl.render.chunk.map.ChunkTrackerHolder;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * For mods that show client-side chunks the server never sent, such as Bobby Legacy's cached "fake" chunks.
 * <p>
 * Vanilla discovers chunks by asking the world for them, so returning one from {@code ChunkProviderClient.provideChunk}
 * is enough. Embeddium Legacy does not: it builds terrain only for chunks reported to its chunk tracker (which it feeds
 * from {@code ChunkProviderClient.loadChunk}/{@code unloadChunk}), and it gathers entities by walking the provider's
 * loaded chunks. This API covers both:
 * <ul>
 *   <li>{@link #onChunkAdded}/{@link #onChunkRemoved}: tell the renderer a position should (or no longer should) have
 *       render sections. Meshing reads it through {@code World.getChunk} as usual, and a position whose data changes
 *       later is rebuilt through {@code World.markBlockRangeForRenderUpdate}. The visibility search cannot pass a
 *       position without sections, so a mod extending the view should report every position it covers, including
 *       ones that are still empty - otherwise a single gap hides everything behind it. Positions with a real chunk
 *       are reported by Embeddium Legacy itself and removed when the server unloads them;</li>
 *   <li>{@link #registerExtraChunks}: list chunks outside the provider's map whose entities should be drawn.</li>
 * </ul>
 * All methods are for the client main thread.
 */
public final class ClientChunkApi {

    private static final List<ExtraChunkProvider> EXTRA_CHUNK_PROVIDERS = new CopyOnWriteArrayList<>();

    private ClientChunkApi() {}

    public static void onChunkAdded(World world, int chunkX, int chunkZ) {
        if (world instanceof ChunkTrackerHolder) {
            ChunkTrackerHolder.get(world).onChunkStatusAdded(chunkX, chunkZ, ChunkStatus.FLAG_ALL);
        }
    }

    public static void onChunkRemoved(World world, int chunkX, int chunkZ) {
        if (world instanceof ChunkTrackerHolder) {
            ChunkTrackerHolder.get(world).onChunkStatusRemoved(chunkX, chunkZ, ChunkStatus.FLAG_ALL);
        }
    }

    public static void registerExtraChunks(ExtraChunkProvider provider) {
        EXTRA_CHUNK_PROVIDERS.add(provider);
    }

    /** Used by Embeddium Legacy's entity gathering. */
    public static void forEachExtraChunk(World world, Consumer<Chunk> consumer) {
        for (ExtraChunkProvider provider : EXTRA_CHUNK_PROVIDERS) {
            provider.forEachChunk(world, consumer);
        }
    }

    @FunctionalInterface
    public interface ExtraChunkProvider {
        /** Passes every extra chunk of {@code world} to {@code consumer}; chunks in the provider's own map must not be repeated. */
        void forEachChunk(World world, Consumer<Chunk> consumer);
    }
}
