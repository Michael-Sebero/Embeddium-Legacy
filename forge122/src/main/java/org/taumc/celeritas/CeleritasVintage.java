package org.taumc.celeritas;

import com.mojang.realmsclient.gui.ChatFormatting;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;

import net.minecraft.client.Minecraft;
import net.minecraft.launchwrapper.Launch;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLConstructionEvent;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.embeddedt.embeddium.impl.common.util.MathUtil;
import org.embeddedt.embeddium.impl.common.util.NativeBuffer;
import org.embeddedt.embeddium.impl.gui.SodiumGameOptions;
import com.michaelsebero.embeddiumlegacy.extra.EmbeddiumExtra;
import org.taumc.celeritas.impl.command.TogglePassCommand;
import org.taumc.celeritas.impl.render.terrain.CeleritasWorldRenderer;

@Mod(modid = CeleritasVintage.MODID, useMetadata = true, clientSideOnly = true, acceptableRemoteVersions = "*")
public class CeleritasVintage {
    /** Forge mod id of Embeddium Legacy. Mods that require this renderer should depend on this id. */
    public static final String MODID = "embeddiumlegacy";
    /**
     * Namespace of the built-in options in the option API. This is intentionally not {@link #MODID}: {@code :common}
     * is shared with upstream Celeritas and hard-codes it. Use {@code PlatformUtil.canonicalModId} to go from here to Forge.
     */
    public static final String OPTION_NAMESPACE = "celeritas";
    private static final Logger LOGGER = LogManager.getLogger("Embeddium Legacy");
    public static String VERSION;
    private static boolean mipmapDefaultHandled;
    private static final SodiumGameOptions CONFIG = loadConfig();

    @EventHandler
    public void onConstruct(FMLConstructionEvent event) {
        VERSION = Loader.instance().getIndexedModList().get(MODID).getVersion();
        MinecraftForge.EVENT_BUS.register(this);
        // Built-in Extra features (formerly the separate Celeritas Extra mod). Must happen by construction time.
        EmbeddiumExtra.construct();
    }

    @EventHandler
    public void onInit(FMLInitializationEvent event) {
        if ((Boolean) Launch.blackboard.get("fml.deobfuscatedEnvironment")) {
            ClientCommandHandler.instance.registerCommand(new TogglePassCommand());
        }
        EmbeddiumExtra.init(Loader.instance().getConfigDir());
        com.michaelsebero.embeddiumlegacy.dev.DevAutoWorld.registerIfRequested();

        // Developer aid: forces Mixin to load every mixin target now instead of when the game first needs it, so a bad
        // target or missing @Shadow member in a GUI-only mixin fails at startup rather than when a menu is opened.
        if (Boolean.getBoolean("embeddiumlegacy.mixinAudit")) {
            LOGGER.info("Running Mixin audit");
            org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
            LOGGER.info("Mixin audit finished");
            // Lets a script run "launch, audit, read the log" without anyone closing the window.
            if (Boolean.getBoolean("embeddiumlegacy.mixinAudit.exit")) {
                net.minecraftforge.fml.common.FMLCommonHandler.instance().exitJava(0, true);
            }
        }
    }

    /**
     * Mipmaps are off on a first run (see MixinGameSettingsMipmapDefault). GameSettings.saveOptions does nothing while
     * Forge is still loading, so the first client tick afterwards writes that to options.txt and remembers it.
     */
    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || mipmapDefaultHandled) {
            return;
        }
        mipmapDefaultHandled = true;
        SodiumGameOptions options = options();
        if (!options.advanced.hasAppliedMipmapDefault) {
            Minecraft.getMinecraft().gameSettings.mipmapLevels = 0;
            options.advanced.hasAppliedMipmapDefault = true;
            options.save();
            Minecraft.getMinecraft().gameSettings.saveOptions();
        }
    }

    @SubscribeEvent
    public void onF3Text(RenderGameOverlayEvent.Text event) {
        if (!Minecraft.getMinecraft().gameSettings.showDebugInfo) {
            return;
        }

        var strings = event.getRight();
        strings.add("");
        strings.add(String.format("%s%s Renderer (%s)", ChatFormatting.AQUA, "Embeddium Legacy", VERSION));

        // Embeddium: Show a lot less with reduced debug info
        if (Minecraft.getMinecraft().isReducedDebug()) {
            return;
        }

        var renderer = CeleritasWorldRenderer.instanceNullable();

        if (renderer != null) {
            strings.addAll(renderer.getDebugStrings());
        }

        for (int i = 0; i < strings.size(); i++) {
            String str = strings.get(i);

            if (str.startsWith("Allocated:")) {
                strings.add(i + 1, getNativeMemoryString());

                break;
            }
        }
    }

    private static String getNativeMemoryString() {
        return "Off-Heap: +" + MathUtil.toMib(getNativeMemoryUsage()) + "MB";
    }

    private static long getNativeMemoryUsage() {
        return ManagementFactory.getMemoryMXBean().getNonHeapMemoryUsage().getUsed() + NativeBuffer.getTotalAllocated();
    }

    public static Logger logger() {
        return LOGGER;
    }

    private static SodiumGameOptions loadConfig() {
        try {
            return SodiumGameOptions.load();
        } catch (Exception e) {
            LOGGER.error("Failed to load configuration file", e);
            LOGGER.error("Using default configuration file in read-only mode");
            SodiumGameOptions config = new SodiumGameOptions();
            config.setReadOnly();
            return config;
        }
    }

    public static SodiumGameOptions options() {
        if (CONFIG == null) {
            throw new IllegalStateException("Config not yet available");
        } else {
            return CONFIG;
        }
    }
}
