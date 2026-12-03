package com.michaelsebero.embeddiumlegacy.api.shader;

import org.embeddedt.embeddium.impl.render.ShaderModBridge;
import org.embeddedt.embeddium.impl.render.chunk.vertex.format.ChunkVertexType;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Entry point for shader mods.
 * <p>
 * Upstream Celeritas deliberately has no addon API, so shader mods that are not compiled into it have to reach the
 * renderer through mixins on internal classes. Embeddium Legacy keeps that door open but also offers this API for the
 * three things a shader mod needs from the terrain renderer: knowing what the shader mod is doing
 * ({@link ShaderPipelineProvider}), replacing terrain programs ({@link TerrainProgramProvider}) and extending the
 * vertex format ({@link ChunkVertexTypeProvider}).
 * <p>
 * Register during mod initialization. All query methods are safe to call from any thread.
 * <p>
 * If no {@link ShaderPipelineProvider} is registered the queries fall back to the Iris API
 * ({@code net.irisshaders.iris.api.v0.IrisApi}), so a shader mod that already implements it keeps working unchanged.
 */
public final class ShaderModApi {

    private static final List<TerrainProgramProvider> PROGRAM_PROVIDERS = new CopyOnWriteArrayList<>();
    private static final List<ChunkVertexTypeProvider> VERTEX_TYPE_PROVIDERS = new CopyOnWriteArrayList<>();

    private static volatile @Nullable ShaderPipelineProvider pipeline;

    private ShaderModApi() {}

    // ----- registration ------------------------------------------------------------------------------------------

    /** Registers the pipeline provider. A second registration replaces the first. */
    public static void registerPipeline(ShaderPipelineProvider provider) {
        pipeline = provider;
    }

    public static void registerTerrainPrograms(TerrainProgramProvider provider) {
        PROGRAM_PROVIDERS.add(provider);
    }

    public static void registerVertexTypes(ChunkVertexTypeProvider provider) {
        VERTEX_TYPE_PROVIDERS.add(provider);
    }

    // ----- queries used by Embeddium Legacy ----------------------------------------------------------------------

    /** @return whether a shader mod is installed, whether or not it has a pack active */
    public static boolean isShaderModPresent() {
        return pipeline != null || ShaderModBridge.isShaderModPresent();
    }

    public static boolean isShaderPackActive() {
        var provider = pipeline;
        return provider != null ? provider.isShaderPackActive() : ShaderModBridge.areShadersEnabled();
    }

    /**
     * Without a registered provider this goes through the Iris API; an installed shader mod that cannot be queried
     * is treated as being in its shadow pass, so camera-based tweaks stay off rather than corrupting the shadow map.
     */
    public static boolean isRenderingShadowPass() {
        var provider = pipeline;
        return provider != null ? provider.isRenderingShadowPass() : ShaderModBridge.isRenderingShadowPass();
    }

    public static @Nullable Object createShaderPackScreen(@Nullable Object parentScreen) {
        var provider = pipeline;
        return provider != null ? provider.createShaderPackScreen(parentScreen) : ShaderModBridge.openShaderScreen(parentScreen);
    }

    /** @return the providers to ask, in registration order */
    public static List<TerrainProgramProvider> terrainProgramProviders() {
        return PROGRAM_PROVIDERS;
    }

    /** Applies every registered {@link ChunkVertexTypeProvider}; the first one to answer wins. */
    public static ChunkVertexType selectVertexType(ChunkVertexType defaultType) {
        for (var provider : VERTEX_TYPE_PROVIDERS) {
            var type = provider.selectVertexType(defaultType);
            if (type != null) {
                return type;
            }
        }
        return defaultType;
    }
}
