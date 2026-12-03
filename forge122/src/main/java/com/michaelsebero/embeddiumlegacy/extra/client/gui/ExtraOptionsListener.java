/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.client.gui;

import java.util.List;

import org.embeddedt.embeddium.impl.gui.framework.TextComponent;
import org.taumc.celeritas.api.OptionGUIConstructionEvent;
import org.taumc.celeritas.api.OptionGroupConstructionEvent;
import org.taumc.celeritas.api.options.control.CyclingControl;
import org.taumc.celeritas.api.options.structure.*;

import com.michaelsebero.embeddiumlegacy.extra.EmbeddiumExtra;

/**
 * Hooks into the Celeritas options GUI so Embeddium Legacy Extra can extend it.
 * <p>
 * Two construction events are handled:
 * - {@link OptionGUIConstructionEvent} adds the Embeddium Legacy Extra pages built by
 * {@link ExtraGameOptionPages}.
 * - {@link OptionGroupConstructionEvent} rewrites the vanilla WINDOW group,
 * swapping the plain Fullscreen and VSync boolean toggles for richer
 * three-way cycling controls.
 */
public class ExtraOptionsListener {

    private static final ExtraOptionsStorage celeritasExtraOpts = new ExtraOptionsStorage();

    /**
     * Registers every Embeddium Legacy Extra option page when the Celeritas options GUI is built.
     *
     * @param event the GUI construction event the pages are added to
     */
    public static void onOptionsConstruct(OptionGUIConstructionEvent event) {
        EmbeddiumExtra.LOGGER.info("Registering Embeddium Legacy Extra options pages");

        var pages = ExtraGameOptionPages.registeredPages();
        pages.forEach(event::addPage);
        EmbeddiumExtra.LOGGER.info("Successfully registered {} Embeddium Legacy Extra option pages", pages.size());
    }

    /**
     * Replaces vanilla boolean toggles in the WINDOW group with enhanced cycling controls:
     * - Fullscreen → 3-way Screen Mode on compatible desktop runtimes
     * - VSync → 3-way VSync (Off / On / Adaptive)
     */
    public static void onOptionGroupConstruct(OptionGroupConstructionEvent event) {
        if (!event.getId().matches(StandardOptions.Group.WINDOW)) {
            return;
        }

        List<Option<?>> options = event.getOptions();
        for (int i = 0; i < options.size(); i++) {
            Option<?> option = options.get(i);
            if (option.getId() == null)
                continue;

            if (option.getId().matches(StandardOptions.Option.FULLSCREEN)) {
                if (WindowModeSupport.canOfferBorderless()) {
                    options.set(i, createScreenModeOption());
                    EmbeddiumExtra.LOGGER.debug("Replaced Fullscreen option with screen mode control");
                }
            } else if (option.getId().matches(StandardOptions.Option.VSYNC)) {
                options.set(i, createVSyncOption());
                EmbeddiumExtra.LOGGER.debug("Replaced VSync option with adaptive VSync control");
            }
        }
    }

    /**
     * Builds the replacement for the vanilla Fullscreen toggle: a three-way
     * cycling control over {@link ExtraGameOptions.ScreenMode} offering
     * windowed, borderless, and fullscreen modes.
     *
     * @return the configured screen-mode option
     */
    private static OptionImpl<ExtraGameOptions, ExtraGameOptions.ScreenMode> createScreenModeOption() {
        return OptionDefaults
            .register(OptionImpl.createBuilder(ExtraGameOptions.ScreenMode.class, celeritasExtraOpts)
                .setId(StandardOptions.Option.FULLSCREEN.cast())
                .setName(TextComponent.literal(Translations.format("sodium.extras.options.screen.title")))
                .setTooltip(TextComponent.literal(
                    Translations.format("sodium.extras.options.screen.desc")))
                .setControl(option -> new CyclingControl<>(option, ExtraGameOptions.ScreenMode.class,
                    new TextComponent[]{
                        TextComponent.literal(ExtraGameOptions.ScreenMode.WINDOWED.getLocalizedName()),
                        TextComponent.literal(ExtraGameOptions.ScreenMode.BORDERLESS.getLocalizedName()),
                        TextComponent.literal(ExtraGameOptions.ScreenMode.FULLSCREEN.getLocalizedName())
                    }))
                .setBinding(ExtraGameOptions.ScreenMode::apply,
                    ExtraGameOptions.ScreenMode::getCurrent)
                .build(), ExtraGameOptions.ScreenMode.WINDOWED);
    }

    /**
     * Builds the replacement for the vanilla VSync toggle: a three-way cycling
     * control over {@link ExtraGameOptions.VerticalSyncOption} offering
     * off, on, and adaptive modes.
     *
     * @return the configured vertical-sync option
     */
    private static OptionImpl<ExtraGameOptions, ExtraGameOptions.VerticalSyncOption> createVSyncOption() {
        return OptionDefaults
            .register(OptionImpl.createBuilder(ExtraGameOptions.VerticalSyncOption.class, celeritasExtraOpts)
                .setId(StandardOptions.Option.VSYNC.cast())
                .setName(TextComponent.translatable("options.vsync"))
                .setTooltip(TextComponent.literal(
                    Translations.format("celeritasextra.option.vsync.tooltip")))
                .setControl(option -> new CyclingControl<>(option, ExtraGameOptions.VerticalSyncOption.class,
                    new TextComponent[]{
                        TextComponent.literal(ExtraGameOptions.VerticalSyncOption.OFF.getLocalizedName()),
                        TextComponent.literal(ExtraGameOptions.VerticalSyncOption.ON.getLocalizedName()),
                        TextComponent.literal(ExtraGameOptions.VerticalSyncOption.ADAPTIVE.getLocalizedName())
                    }))
                .setBinding(ExtraGameOptions.VerticalSyncOption::apply,
                    ExtraGameOptions.VerticalSyncOption::getCurrent)
                .setImpact(OptionImpact.VARIES)
                .build(), ExtraGameOptions.VerticalSyncOption.ON);
    }

}
