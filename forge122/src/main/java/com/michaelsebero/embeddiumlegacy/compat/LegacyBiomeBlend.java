package com.michaelsebero.embeddiumlegacy.compat;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.biome.BiomeColorHelper;
import org.taumc.celeritas.CeleritasVintage;

/**
 * Biome tint blending for lookups that do not come from a chunk build (those use the section's biome cache).
 *
 * <p>Vanilla always averages a 3x3 square. Upstream Celeritas replaced the whole method to make the radius configurable.
 * Embeddium Legacy leaves the method body alone instead, so that other mods can still patch it: mods that blend biomes
 * themselves (Portium patches the very constants a radius setting would have to change) would otherwise fail to apply, and
 * with CleanMix a skipped patch is a fatal injection error, not a warning. When such a mod is installed it owns the blend
 * radius and this class steps aside.</p>
 */
public final class LegacyBiomeBlend {
    /** Mods that implement their own biome blend radius and must be left in charge of it. */
    private static final String[] BLEND_OWNER_CLASSES = {
            "com.michaelsebero.portium.client.BiomeBlend",
    };

    private static volatile Boolean externalBlend;
    private static volatile java.lang.reflect.Method externalRadius;
    private static volatile boolean radiusErrorLogged;
    private static final org.apache.logging.log4j.Logger LOGGER = org.apache.logging.log4j.LogManager.getLogger("EmbeddiumLegacy");

    private LegacyBiomeBlend() {
    }

    /** Whether Embeddium Legacy should compute the blend itself, instead of leaving vanilla's code (and any other mod's patch of it) to run. */
    public static boolean shouldHandle() {
        Boolean external = externalBlend;
        if (external == null) {
            external = detectExternalBlend();
            externalBlend = external;
        }
        return !external;
    }

    private static boolean detectExternalBlend() {
        boolean listed = false;

        try {
            // Portium's Forge mod id. The mod list is the most reliable test: this mod is a coremod, and under some launchers its
            // class loader cannot see other mods' classes even though they are loaded.
            listed = net.minecraftforge.fml.common.Loader.isModLoaded("portium");
        } catch (Throwable ignored) {
            // too early or unavailable
        }

        boolean found = listed || findOwnerClass() != null;
        LOGGER.info("Biome blending for tints: {}", found ? "Portium is installed and sets the blend radius" : "using Embeddium Legacy's own blend radius option");
        return found;
    }

    /** The class of the mod that owns the blend radius, looked up through every class loader that might see it. */
    private static Class<?> findOwnerClass() {
        ClassLoader[] loaders = {LegacyBiomeBlend.class.getClassLoader(), Thread.currentThread().getContextClassLoader(), ClassLoader.getSystemClassLoader()};

        for (String name : BLEND_OWNER_CLASSES) {
            for (ClassLoader loader : loaders) {
                if (loader == null) {
                    continue;
                }

                try {
                    return Class.forName(name, true, loader);
                } catch (Throwable ignored) {
                    // try the next loader
                }
            }

            try {
                // Cleanroom/Forge's own class loader for mods
                return Class.forName(name, true, net.minecraftforge.fml.common.Loader.instance().getModClassLoader());
            } catch (Throwable ignored) {
                // not installed
            }
        }

        return null;
    }

    /**
     * The blend radius for tints computed while a chunk is built. That is the radius of the mod that owns biome blending when
     * there is one (Portium's Biome Blend setting), else this mod's own option. Chunk meshes answer the tint lookup from the
     * section's cache, so a radius left at this mod's default of 0 would give hard biome borders whatever the other mod is set to.
     */
    public static int chunkBuildRadius() {
        if (!shouldHandle()) {
            try {
                java.lang.reflect.Method method = externalRadius;

                if (method == null) {
                    Class<?> owner = findOwnerClass();

                    if (owner == null) {
                        throw new ClassNotFoundException(BLEND_OWNER_CLASSES[0]);
                    }

                    method = owner.getMethod("effectiveRadius");
                    externalRadius = method;
                }

                return Math.max(0, (Integer) method.invoke(null));
            } catch (Throwable error) {
                if (!radiusErrorLogged) {
                    radiusErrorLogged = true;
                    LOGGER.warn("Portium is installed but its biome blend radius could not be read; using this mod's own option", error);
                }
            }
        }

        return CeleritasVintage.options().quality.legacyBiomeBlendRadius;
    }

    public static int blend(IBlockAccess blockAccess, BlockPos pos, BiomeColorHelper.ColorResolver resolver) {
        int radius = CeleritasVintage.options().quality.legacyBiomeBlendRadius;
        if (radius <= 0) {
            return resolver.getColorAtPos(blockAccess.getBiome(pos), pos);
        }

        int blockCount = (radius * 2 + 1) * (radius * 2 + 1);
        int red = 0;
        int green = 0;
        int blue = 0;

        BlockPos.MutableBlockPos mutablePos = new BlockPos.MutableBlockPos();

        for (int z = -radius; z <= radius; z++) {
            for (int x = -radius; x <= radius; x++) {
                mutablePos.setPos(pos.getX() + x, pos.getY(), pos.getZ() + z);
                int color = resolver.getColorAtPos(blockAccess.getBiome(mutablePos), mutablePos);
                red += (color & 0xFF0000) >> 16;
                green += (color & 0xFF00) >> 8;
                blue += color & 0xFF;
            }
        }

        return (red / blockCount & 255) << 16 | (green / blockCount & 255) << 8 | blue / blockCount & 255;
    }
}
