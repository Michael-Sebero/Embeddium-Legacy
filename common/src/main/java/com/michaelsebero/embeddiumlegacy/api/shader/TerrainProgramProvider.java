package com.michaelsebero.embeddiumlegacy.api.shader;

import org.embeddedt.embeddium.impl.gl.shader.GlProgram;
import org.embeddedt.embeddium.impl.render.chunk.ShaderChunkRenderer;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkShaderInterface;
import org.embeddedt.embeddium.impl.render.chunk.shader.ChunkShaderOptions;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a shader mod replace the terrain shader program for a render pass.
 * <p>
 * Celeritas's own Iris fork gets here by mixing into {@code ShaderChunkRenderer}. This hook is the supported
 * alternative: {@link ShaderChunkRenderer} asks every registered provider before it compiles its own program.
 * <p>
 * <strong>Ownership:</strong> the renderer never caches, binds-for-keeps or deletes what a provider returns. The
 * provider owns its programs, must cache them itself, and must delete them when they are no longer valid (a pack was
 * unloaded, the GL context was recreated). Because the renderer asks again on every pass of every frame, returning
 * {@code null} when no pack is active, and a cached program otherwise, must both be cheap.
 */
public interface TerrainProgramProvider {

    /**
     * @param options  the pass and shader constants Embeddium Legacy would compile with
     * @param renderer the renderer asking; exposes the device, fog service and pass configuration
     * @return the program to draw this pass with, or {@code null} to let the next provider (or Embeddium Legacy's own
     * program) decide
     */
    @Nullable GlProgram<ChunkShaderInterface> getProgram(ChunkShaderOptions options, ShaderChunkRenderer renderer);
}
