/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.client;

import com.michaelsebero.embeddiumlegacy.extra.client.gui.ExtraGameOptions.ResolvedFog;

import net.minecraft.client.Minecraft;

public final class DimensionFog {

    private DimensionFog() {}

    public static ResolvedFog current() {
        var world = Minecraft.getMinecraft().world;
        var settings = ExtraClientMod.options().renderSettings;
        return world == null
            ? new ResolvedFog(settings.fog, settings.fogStart, settings.fogDistance)
            : settings.resolveFog(world.provider.getDimension());
    }

}
