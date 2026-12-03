/*
 * Based on Celeritas Extra.
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.compat;

import com.michaelsebero.embeddiumlegacy.api.shader.ShaderModApi;

/**
 * Keeps camera-based optimizations (render distance limits, fog, culling tweaks) out of a shader mod's light-space
 * shadow pass.
 * <p>
 * Upstream Celeritas Extra located Iris by class name and invoked its API through method handles. Here the question
 * goes to {@link ShaderModApi}, which Oculus Legacy (or any other shader mod) registers with directly.
 */
public final class ShaderPassCompat {

    private ShaderPassCompat() {}

    /** @return whether any shader mod is installed, regardless of whether a pack is active */
    public static boolean hasIris() {
        return ShaderModApi.isShaderModPresent();
    }

    public static boolean isShadowPass() {
        return ShaderModApi.isRenderingShadowPass();
    }

}
