/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.mixin.background_fps;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.michaelsebero.embeddiumlegacy.extra.client.BackgroundFrameLimiter;

import net.minecraft.client.renderer.EntityRenderer;

@Mixin(EntityRenderer.class)
public class MixinEntityRenderer {

    @Inject(method = "updateCameraAndRender", at = @At("HEAD"), cancellable = true)
    private void celeritasExtra$skipBackgroundDraw(float partialTicks, long finishTimeNano, CallbackInfo ci) {
        if (!BackgroundFrameLimiter.shouldRender())
            ci.cancel();
    }

}
