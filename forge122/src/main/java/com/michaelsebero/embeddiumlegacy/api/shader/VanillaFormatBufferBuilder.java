package com.michaelsebero.embeddiumlegacy.api.shader;

/**
 * Marker for {@code BufferBuilder}s that Embeddium Legacy fills with plain vanilla {@code BLOCK} vertices while meshing a
 * section (fluids and blocks with special renderers go through them) and converts afterwards.
 * <p>
 * Shader mods that widen the vertex format of ordinary buffer builders must not do so for these: the conversion reads the
 * vanilla layout. Per-block data for such quads is supplied through {@link BlockAwareChunkVertexEncoder} instead.
 */
public interface VanillaFormatBufferBuilder {
}
