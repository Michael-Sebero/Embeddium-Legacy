package org.taumc.celeritas.impl.loader.common;

import net.minecraft.client.Minecraft;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.ModContainer;
import org.taumc.celeritas.CeleritasVintage;
import org.taumc.celeritas.impl.util.PlatformUtil;

import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

public class ModLogoUtil {
    private static final Set<String> erroredLogos = new HashSet<>();

    public static ResourceLocation registerLogo(String modId) {
        if (erroredLogos.contains(modId)) return null;

        ModContainer container = PlatformUtil.getModContainer(modId);
        if (container == null) return null;

        // Our own logo ships under the renderer's original "celeritas" asset domain (kept so lang/texture files stay
        // identical to upstream); every other mod keeps its icon at the root of its own domain.
        ResourceLocation location;
        if (CeleritasVintage.MODID.equals(container.getModId())) {
            location = new ResourceLocation("celeritas", "textures/gui/icon.png");
        } else {
            location = new ResourceLocation(modId, "icon.png");
        }

        try {
            Minecraft.getMinecraft().getResourceManager().getResource(location);
            return location;
        } catch (IOException e) {
            erroredLogos.add(modId);
            CeleritasVintage.logger().error("Exception reading logo for " + modId, e);
            return null;
        }
    }
}
