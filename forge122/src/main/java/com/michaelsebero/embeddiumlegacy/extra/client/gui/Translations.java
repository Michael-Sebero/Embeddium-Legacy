/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.client.gui;

import com.michaelsebero.embeddiumlegacy.extra.util.Jdk;
import java.util.Map;

import net.minecraft.client.resources.I18n;

/** Resolves upstream tooltip keys and legacy .lang newline escapes. */
public final class Translations {

    private static final Map<String, String> TOOLTIPS = Jdk.ofEntries(
        Jdk.entry("tile.water.name", "sodium-extra.option.animate_water.tooltip"),
        Jdk.entry("tile.lava.name", "sodium-extra.option.animate_lava.tooltip"),
        Jdk.entry("tile.fire.name", "sodium-extra.option.animate_fire.tooltip"),
        Jdk.entry("tile.portal.name", "sodium-extra.option.animate_portal.tooltip"),
        Jdk.entry("subtitles.weather.rain", "sodium-extra.option.rain_splash.tooltip"),
        Jdk.entry("subtitles.block.generic.break", "sodium-extra.option.block_break.tooltip"),
        Jdk.entry("subtitles.block.generic.hit", "sodium-extra.option.block_breaking.tooltip"),
        Jdk.entry("soundCategory.weather", "sodium-extra.option.rain_snow.tooltip"),
        Jdk.entry("options.renderClouds", "celeritasextra.option.clouds.tooltip"),
        Jdk.entry("item.frame.name", "sodium-extra.option.item_frames.tooltip"),
        Jdk.entry("entity.ArmorStand.name", "sodium-extra.option.armor_stands.tooltip"),
        Jdk.entry("entity.Painting.name", "sodium-extra.option.paintings.tooltip"),
        Jdk.entry("tile.pistonBase.name", "sodium-extra.option.piston.tooltip"));
    private Translations() {}

    public static String tooltipKey(String nameKey) {
        return TOOLTIPS.getOrDefault(nameKey, nameKey + ".tooltip");
    }

    public static String format(String key, Object... arguments) {
        return decodeNewlines(I18n.format(key, arguments));
    }

    public static String decodeNewlines(String value) {
        return value.replace("\\n", "\n");
    }

}
