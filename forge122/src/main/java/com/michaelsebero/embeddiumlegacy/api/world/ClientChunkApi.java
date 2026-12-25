package com.michaelsebero.embeddiumlegacy.api.world;

import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import org.embeddedt.embeddium.impl.render.chunk.map.ChunkStatus;
import org.embeddedt.embeddium.impl.render.chunk.map.ChunkTrackerHolder;
import org.taumc.celeritas.impl.render.terrain.CeleritasWorldRenderer;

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
 *   <li>{@link #onChunkSettled}: a reported position got its chunk, or turned out to have none. Prefer it to
 *       {@code markBlockRangeForRenderUpdate}, which rebuilds the 3x3 chunks around every arrival: a chunk is built
 *       only once all eight neighbours are there, so this builds each one when its last neighbour settles;</li>
 *   <li>{@link #rebuildChunk}: a chunk or its neighbours were replaced by others while it was on screen;</li>
 *   <li>{@link ExtraChunkProvider#isChunkMissing}: tells a position that will stay empty from one that is still
 *       loading. Chunks beside a missing one are built with that edge closed; without this they stay invisible;</li>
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

    /**
     * The position now holds different chunk data than before, or is known to stay empty (see
     * {@link ExtraChunkProvider#isChunkMissing}). Builds it and those of its neighbours that have nothing left to wait for.
     */
    public static void onChunkSettled(World world, int chunkX, int chunkZ) {
        CeleritasWorldRenderer renderer = CeleritasWorldRenderer.instanceNullable();
        if (renderer != null) {
            renderer.onChunkSettled(world, chunkX, chunkZ);
        }
    }

    /** Builds this one chunk again, reading it and its neighbours afresh. */
    public static void rebuildChunk(World world, int chunkX, int chunkZ) {
        CeleritasWorldRenderer renderer = CeleritasWorldRenderer.instanceNullable();
        if (renderer != null) {
            renderer.rebuildChunk(world, chunkX, chunkZ);
        }
    }

    /** Whether some provider knows that the position, which has no chunk, is not going to get one soon. */
    public static boolean isChunkMissing(World world, int chunkX, int chunkZ) {
        for (ExtraChunkProvider provider : EXTRA_CHUNK_PROVIDERS) {
            if (provider.isChunkMissing(world, chunkX, chunkZ)) {
                return true;
            }
        }
        return false;
    }

    /** See {@link ExtraChunkProvider#isSectionEnclosed}. */
    public static boolean isSectionEnclosed(World world, int chunkX, int sectionY, int chunkZ) {
        for (ExtraChunkProvider provider : EXTRA_CHUNK_PROVIDERS) {
            if (provider.isSectionEnclosed(world, chunkX, sectionY, chunkZ)) {
                return true;
            }
        }
        return false;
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
        /**
         * Passes every extra chunk of {@code world} that may hold entities to {@code consumer}, once per frame; chunks in
         * the provider's own map must not be repeated.
         */
        void forEachChunk(World world, Consumer<Chunk> consumer);

        /**
         * Asked only about positions without a chunk. Return true if none is on its way; once that changes, or once it
         * becomes true, call {@link ClientChunkApi#onChunkSettled}.
         */
        default boolean isChunkMissing(World world, int chunkX, int chunkZ) {
            return false;
        }

        /**
         * Return true for a section known to consist of opaque full blocks and to touch only such blocks. It is then marked
         * done without being meshed. Must be cheap; returning false is always correct.
         */
        default boolean isSectionEnclosed(World world, int chunkX, int sectionY, int chunkZ) {
            return false;
        }
    }
}
