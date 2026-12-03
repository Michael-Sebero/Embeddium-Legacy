/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.mixin.particle;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.michaelsebero.embeddiumlegacy.extra.client.ExtraClientMod;

import net.minecraft.client.renderer.EntityRenderer;

/**
 * Suppresses the rain-splash particle pass when particles or rain splashes are disabled.
 */
@Mixin(EntityRenderer.class)
public class MixinEntityRendererRainSplash {

    @Inject(method = "addRainParticles()V", at = @At("HEAD"), cancellable = true)
    private void celeritasExtra$addRainParticles(CallbackInfo ci) {
        if (!ExtraClientMod.options().particleSettings.particles
            || !ExtraClientMod.options().particleSettings.rainSplash) {
            ci.cancel();
        }
    }

}
