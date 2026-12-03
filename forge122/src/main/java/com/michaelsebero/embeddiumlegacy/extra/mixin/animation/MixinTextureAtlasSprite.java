/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.mixin.animation;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.michaelsebero.embeddiumlegacy.extra.client.AnimationControl;
import com.michaelsebero.embeddiumlegacy.extra.client.ExtraClientMod;

import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/**
 * Filters sprite ticks without injecting into TextureMap's update loop, which LoliASM overwrites.
 * Naughthirium can keep selecting visible sprites and clearing their active flags as usual.
 */
@Mixin(TextureAtlasSprite.class)
public abstract class MixinTextureAtlasSprite {

    @Unique private AnimationControl.Category celeritasExtra$animationCategory;

    @WrapMethod(method = "updateAnimation()V")
    private void celeritasExtra$controlAnimation(Operation<Void> original) {
        if (celeritasExtra$animationCategory == null) {
            celeritasExtra$animationCategory = AnimationControl
                .classify(((TextureAtlasSprite) (Object) this).getIconName());
        }
        if (AnimationControl.shouldAnimateCategory(ExtraClientMod.options().animationSettings,
            celeritasExtra$animationCategory)) {
            original.call();
        }
    }

}
