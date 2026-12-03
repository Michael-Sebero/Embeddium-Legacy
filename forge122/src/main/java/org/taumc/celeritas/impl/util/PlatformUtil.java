package org.taumc.celeritas.impl.util;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import org.jetbrains.annotations.Nullable;
import org.taumc.celeritas.CeleritasVintage;

import java.io.File;

public class PlatformUtil {

    public static boolean isLoadValid() {
        //TODO Implement. Doesn't seem to be used outside of shaders
        return true;
    }

    /** The option namespace of the built-in Extra pages. */
    public static final String EXTRA_NAMESPACE = "embeddiumlegacy_extra";

    public static boolean modPresent(String modid) {
        return Loader.isModLoaded(canonicalModId(modid));
    }

    /**
     * Maps the option API's built-in namespaces ("celeritas", and the legacy "embeddium" alias) onto this mod's real
     * Forge mod id. The option API keeps those namespaces so {@code :common} stays identical to upstream; everything
     * that talks to Forge's mod list must go through here instead of using the namespace directly.
     */
    public static String canonicalModId(String modId) {
        // (The built-in Extra pages register under their own namespace; they belong to this mod too, so they get its name and logo.)
        return ("celeritas".equals(modId) || "embeddium".equals(modId) || EXTRA_NAMESPACE.equals(modId)) ? CeleritasVintage.MODID : modId;
    }

    public static @Nullable ModContainer getModContainer(String modId) {
        return Loader.instance().getIndexedModList().get(canonicalModId(modId));
    }

    public static String getModName(String modId) {
        ModContainer container = getModContainer(modId);

        if (container == null) {
            return modId;
        }

        // (Short enough for the options sidebar, which cuts longer names off without an ellipsis.)
        return EXTRA_NAMESPACE.equals(modId) ? "Embeddium Extra" : container.getName();
    }

    public static File getConfigDir() {
        return Loader.instance().getConfigDir();
    }

    public static File getGameDir() {
        return Minecraft.getMinecraft().gameDir;
    }
}
