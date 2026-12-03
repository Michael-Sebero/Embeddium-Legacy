/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.client.gui;

import java.util.Locale;

import com.michaelsebero.embeddiumlegacy.extra.EmbeddiumExtra;

/** Gates the desktop screen-mode control without querying the native window. */
public final class WindowModeSupport {

    private WindowModeSupport() {}

    public static boolean canOfferBorderless() {
        return SupportHolder.AVAILABLE;
    }

    private static boolean detectSupport() {
        if (isMobileRuntime(System.getenv("POJAV_RENDERER"),
            System.getProperty("os.name", ""), System.getProperty("os.version", ""))) {
            EmbeddiumExtra.LOGGER.info("Keeping the standard fullscreen option on a mobile runtime");
            return false;
        }

        return true;
    }

    static boolean isMobileRuntime(String pojavRenderer, String osName, String osVersion) {
        // Android OpenJDK can report Linux; Zalith/Pojav also identify their renderer this way.
        return (pojavRenderer != null && !pojavRenderer.trim().isEmpty())
            || osName.toLowerCase(Locale.ROOT).contains("android")
            || osVersion.toLowerCase(Locale.ROOT).contains("android");
    }

    private static final class SupportHolder {

        // Resolve once, when the options GUI first needs the decision.
        private static final boolean AVAILABLE = detectSupport();

    }

}
