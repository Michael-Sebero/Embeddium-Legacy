/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.client;

import java.io.File;

import com.michaelsebero.embeddiumlegacy.extra.EmbeddiumExtra;
import com.michaelsebero.embeddiumlegacy.extra.client.gui.ExtraGameOptions;

import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.relauncher.FMLInjectionData;

/**
 * Client-side entry point that owns Embeddium Legacy Extra's configuration.
 * <p>
 * Lazily loads and caches the {@link ExtraGameOptions} backing the mod's
 * options from {@code config/embeddiumlegacy-extra.cfg}, creating the {@code config} directory
 * on first use. Invoked from {@link com.michaelsebero.embeddiumlegacy.extra.EmbeddiumExtra} during
 * initialization, on the client side only.
 */
public class ExtraClientMod {

    private static ExtraGameOptions CONFIG;
    private static File configDirectory;

    /**
     * Supplies Forge's canonical configuration directory before the options are loaded.
     */
    public static void setConfigDirectory(File directory) {
        if (directory == null)
            return;
        boolean changed = configDirectory != null && !configDirectory.toPath().toAbsolutePath().normalize()
            .equals(directory.toPath().toAbsolutePath().normalize());
        configDirectory = directory;
        // Startup VSync can access options before Forge reaches preInit. If an
        // early fallback was used, honor Forge's canonical directory now.
        if (changed && CONFIG != null)
            CONFIG = loadConfig();
    }

    /**
     * Returns the mod's client options, loading and caching them on first access.
     *
     * @return the shared {@link ExtraGameOptions} instance
     */
    public static ExtraGameOptions options() {
        if (CONFIG == null) {
            CONFIG = loadConfig();
        }
        return CONFIG;
    }

    /**
     * Loads the options from {@code config/embeddiumlegacy-extra.cfg}, creating the
     * {@code config} directory first if it does not yet exist.
     *
     * @return the freshly loaded {@link ExtraGameOptions}
     */
    private static ExtraGameOptions loadConfig() {
        if (configDirectory == null) {
            Object[] launchData = FMLInjectionData.data();
            configDirectory = launchData.length > 6 && launchData[6] instanceof File gameDirectory
                ? new File(gameDirectory, "config")
                : new File("config");
        }
        if (!configDirectory.isDirectory() && !configDirectory.mkdirs()) {
            EmbeddiumExtra.LOGGER.warn("Could not create config directory: {}", configDirectory);
        }
        File configFile = new File(configDirectory, "embeddiumlegacy-extra.cfg");
        return ExtraGameOptions.load(configFile);
    }

    /**
     * Initializes the client by eagerly loading the config; called during mod init.
     *
     * @param directory Forge's canonical configuration directory
     */
    public static void onClientInit(File directory) {
        if (FMLCommonHandler.instance().getEffectiveSide().isClient()) {
            setConfigDirectory(directory);
            EmbeddiumExtra.LOGGER.info("Initializing Embeddium Legacy Extra client...");
            var settings = options().extraSettings;
            // The window already exists by the time mods initialize, so a saved borderless preference can be applied now.
            com.michaelsebero.embeddiumlegacy.extra.compat.window.WindowCompat.restoreBorderless(settings.borderlessWindow);
            if (settings.useAdaptiveSync && net.minecraft.client.Minecraft.getMinecraft().gameSettings.enableVsync) {
                com.michaelsebero.embeddiumlegacy.extra.compat.window.WindowCompat.tryAdaptiveVsync();
            }
        }
    }

}
