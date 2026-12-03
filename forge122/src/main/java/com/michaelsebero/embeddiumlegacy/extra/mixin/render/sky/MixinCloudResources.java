/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.mixin.render.sky;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.michaelsebero.embeddiumlegacy.extra.client.ExtraClientMod;
import com.michaelsebero.embeddiumlegacy.extra.client.render.cloud.ModernCloudAssets;

import net.minecraft.client.resources.IResourcePack;
import net.minecraft.client.resources.SimpleReloadableResourceManager;

/** Makes the texture available at the standard path to any existing cloud renderer. */
@Mixin(SimpleReloadableResourceManager.class)
public class MixinCloudResources {

    @ModifyVariable(method = "reloadResources", at = @At("HEAD"), argsOnly = true)
    private List<IResourcePack> celeritasExtra$addCloudTexture(List<IResourcePack> packs) {
        return ModernCloudAssets.withCloudTexture(packs,
            ExtraClientMod.options().renderSettings.modernClouds);
    }

}
