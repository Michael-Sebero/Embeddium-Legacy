/*
 * Based on Celeritas Extra.
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra;

import java.io.File;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.taumc.celeritas.api.OptionGUIConstructionEvent;
import org.taumc.celeritas.api.OptionGroupConstructionEvent;

import com.michaelsebero.embeddiumlegacy.extra.client.ExtraClientMod;
import com.michaelsebero.embeddiumlegacy.extra.client.gui.ExtraOptionsListener;

import net.minecraftforge.fml.common.Loader;

/**
 * Entry point for the Extra feature set that ships inside Embeddium Legacy.
 * <p>
 * In upstream Celeritas Extra this was a separate {@code @Mod} that had to discover which renderer was installed,
 * sniff its GUI classes for supported features and then attach itself. Here the renderer is always present and always
 * the same version, so there is nothing to detect: {@link org.taumc.celeritas.CeleritasVintage} calls these hooks
 * directly from its own lifecycle.
 */
public final class EmbeddiumExtra {

    public static final Logger LOGGER = LogManager.getLogger("Embeddium Legacy Extra");

    private EmbeddiumExtra() {}

    /**
     * Registers option pages and optional integrations. Must run no later than {@code FMLConstructionEvent}:
     * AssetMover only accepts requests up to that point.
     */
    public static void construct() {
        if (Loader.isModLoaded("assetmover")) {
            try {
                com.michaelsebero.embeddiumlegacy.extra.compat.assetmover.AssetMoverCompat
                    .registerModernCloudTexture();
                LOGGER.info("Requested the Minecraft 1.21.6 cloud texture through AssetMover");
            } catch (RuntimeException | LinkageError throwable) {
                LOGGER.error("AssetMover integration failed; the modern cloud texture was not requested", throwable);
            }
        } else {
            LOGGER.info("AssetMover is not installed; the modern cloud texture will not be downloaded");
        }

        OptionGUIConstructionEvent.BUS.addListener(ExtraOptionsListener::onOptionsConstruct);
        OptionGroupConstructionEvent.BUS.addListener(ExtraOptionsListener::onOptionGroupConstruct);
    }

    /**
     * Loads the Extra configuration on the client.
     *
     * @param configDirectory Forge's canonical configuration directory
     */
    public static void init(File configDirectory) {
        ExtraClientMod.onClientInit(configDirectory);
        LOGGER.info("Embeddium Legacy Extra initialized");
    }
}
