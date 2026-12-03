package com.michaelsebero.embeddiumlegacy.api.shader;

import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexType;
import org.jetbrains.annotations.Nullable;

/**
 * Lets a shader mod supply an extended terrain vertex format.
 * <p>
 * Shader packs read attributes (block ids, mid-texture coordinates, tangents, ...) that Embeddium Legacy's compact
 * and vanilla-like formats do not carry. Providers are consulted whenever the terrain renderer is created, so a
 * change in the answer takes effect after a renderer reload (for example when a shader pack is toggled).
 */
public interface ChunkVertexTypeProvider {

    /**
     * @param defaultType the format Embeddium Legacy would use given the user's settings
     * @return the format to use instead, or {@code null} to keep {@code defaultType}
     */
    @Nullable ChunkVertexType selectVertexType(ChunkVertexType defaultType);
}
