package com.michaelsebero.embeddiumlegacy.api.shader;

import org.jetbrains.annotations.Nullable;

/**
 * Describes what a shader mod (such as Oculus Legacy) is currently doing, so Embeddium Legacy and its built-in Extra
 * features can adapt without knowing anything about the shader mod's classes.
 * <p>
 * Register an implementation with {@link ShaderModApi#registerPipeline(ShaderPipelineProvider)}. Every method may be
 * called from the render thread many times per frame and must be cheap.
 */
public interface ShaderPipelineProvider {

    /** @return whether a shader pack is currently in control of rendering */
    boolean isShaderPackActive();

    /**
     * @return whether the frame is currently rendering the shadow map from the light's point of view. Camera-based
     * optimizations (render distance limits, fog changes, entity culling) must not apply there.
     */
    boolean isRenderingShadowPass();

    /**
     * Builds the shader pack selection screen.
     *
     * @param parentScreen the screen to return to, typed as {@code Object} because {@code :common} is Minecraft-agnostic
     * @return a {@code GuiScreen}, or {@code null} if the shader mod has no such screen
     */
    @Nullable Object createShaderPackScreen(@Nullable Object parentScreen);
}
