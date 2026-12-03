/*
 * Based on Celeritas Extra.
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.compat.window;

import org.lwjgl.LWJGLException;
import org.lwjgl.opengl.Display;
import org.lwjgl.opengl.DisplayMode;

import com.michaelsebero.embeddiumlegacy.extra.EmbeddiumExtra;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiTextField;

/**
 * Window operations for Minecraft 1.12.2's LWJGL 2 {@link Display}.
 * <p>
 * Upstream Celeritas Extra only runs on Cleanroom and drives its SDL3 window directly. Embeddium Legacy also has to run
 * on plain Forge, so this implementation sticks to the {@code Display} API that vanilla itself uses (which Cleanroom and
 * lwjgl3ify both keep available) and gives up the two SDL-only capabilities:
 * <ul>
 *   <li>IME composition rendering in text fields: reported as "not composing";</li>
 *   <li>probing for adaptive VSync: LWJGL 2 cannot tell whether {@code *_EXT_swap_control_tear} is supported, so
 *       adaptive VSync is opt-in via {@code -Dembeddiumlegacy.adaptiveVsync=true}.</li>
 * </ul>
 */
public final class WindowCompat {

    /** LWJGL 2 reads this when it creates the native window. */
    private static final String UNDECORATED_PROPERTY = "org.lwjgl.opengl.Window.undecorated";
    private static final String ADAPTIVE_VSYNC_PROPERTY = "embeddiumlegacy.adaptiveVsync";

    private static boolean borderless;
    private static int windowedWidth = 854;
    private static int windowedHeight = 480;

    private WindowCompat() {}

    public static boolean isBorderless() {
        return borderless && !Display.isFullscreen();
    }

    /**
     * Turns borderless windowed mode on or off. LWJGL 2 recreates the native window whenever the display mode is set,
     * which is what makes the new decoration state take effect; Minecraft then notices the resize on its next frame.
     *
     * @return whether the window was changed
     */
    public static boolean setBorderless(boolean enable) {
        if (!Display.isCreated() || enable == borderless) {
            return false;
        }

        try {
            if (enable) {
                if (Display.isFullscreen()) {
                    Display.setFullscreen(false);
                }
                windowedWidth = Display.getWidth();
                windowedHeight = Display.getHeight();
                System.setProperty(UNDECORATED_PROPERTY, "true");
                DisplayMode desktop = Display.getDesktopDisplayMode();
                Display.setLocation(0, 0);
                Display.setDisplayMode(desktop);
            } else {
                System.setProperty(UNDECORATED_PROPERTY, "false");
                // -1 lets the window manager place the window again instead of pinning it to the top-left corner.
                Display.setLocation(-1, -1);
                Display.setDisplayMode(new DisplayMode(windowedWidth, windowedHeight));
            }
            borderless = enable;
            return true;
        } catch (LWJGLException | RuntimeException e) {
            EmbeddiumExtra.LOGGER.error("Could not switch borderless window mode to {}", enable, e);
            System.setProperty(UNDECORATED_PROPERTY, Boolean.toString(borderless));
            return false;
        }
    }

    /** Whether the window can be seen at all. Used to throttle rendering while minimized. */
    public static boolean isVisible() {
        return !Display.isCreated() || Display.isVisible();
    }

    /** Called when the client starts so a borderless preference from the last session is restored. */
    public static void restoreBorderless(boolean wanted) {
        if (wanted && !Minecraft.getMinecraft().isFullScreen()) {
            setBorderless(true);
        }
    }

    public static boolean supportsAdaptiveVsync() {
        return Boolean.getBoolean(ADAPTIVE_VSYNC_PROPERTY);
    }

    /** @return whether adaptive VSync (swap interval -1) was requested from the driver */
    public static boolean tryAdaptiveVsync() {
        if (!supportsAdaptiveVsync() || !Display.isCreated()) {
            return false;
        }
        try {
            Display.setSwapInterval(-1);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    public static boolean composingText() {
        return false;
    }

    /** Index of the first visible character; {@code lineScrollOffset} is made public by the access transformer. */
    public static int textScrollOffset(GuiTextField field) {
        return field.lineScrollOffset;
    }

    public static void drawTextInput(GuiTextField field, int x, int y) {
        // No native IME overlay on LWJGL 2.
    }

}
