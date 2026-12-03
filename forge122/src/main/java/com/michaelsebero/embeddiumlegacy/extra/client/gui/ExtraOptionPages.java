/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.client.gui;

import org.taumc.celeritas.api.options.OptionIdentifier;

/**
 * Holds the {@link OptionIdentifier} constants that identify the option pages
 * contributed by Embeddium Legacy Extra.
 * <p>
 * Each identifier pairs the {@code embeddiumlegacy_extra} namespace with a page key and
 * serves as a stable handle for the extra pages when they are registered into the
 * Celeritas options GUI by {@link ExtraOptionsListener}. The pages cover
 * animations, particles, sky/clouds, weather/fog, rendering, HUD and interface settings. Legacy page identifiers remain available
 * for callers of the individual page factories.
 */
public class ExtraOptionPages {

    public static final OptionIdentifier<Void> ANIMATION = OptionIdentifier.create("embeddiumlegacy_extra", "animation");
    public static final OptionIdentifier<Void> PARTICLE = OptionIdentifier.create("embeddiumlegacy_extra", "particle");
    public static final OptionIdentifier<Void> SKY_CLOUDS = OptionIdentifier.create("embeddiumlegacy_extra", "sky_clouds");
    public static final OptionIdentifier<Void> WEATHER_FOG = OptionIdentifier.create("embeddiumlegacy_extra", "weather_fog");
    public static final OptionIdentifier<Void> HUD = OptionIdentifier.create("embeddiumlegacy_extra", "hud");
    public static final OptionIdentifier<Void> DETAILS = OptionIdentifier.create("embeddiumlegacy_extra", "details");
    public static final OptionIdentifier<Void> RENDER = OptionIdentifier.create("embeddiumlegacy_extra", "render");
    public static final OptionIdentifier<Void> EXTRAS = OptionIdentifier.create("embeddiumlegacy_extra", "extra");
    public static final OptionIdentifier<Void> SKY = OptionIdentifier.create("embeddiumlegacy_extra", "sky");
    public static final OptionIdentifier<Void> CLOUDS = OptionIdentifier.create("embeddiumlegacy_extra", "clouds");
    public static final OptionIdentifier<Void> FOG = OptionIdentifier.create("embeddiumlegacy_extra", "fog");
    public static final OptionIdentifier<Void> DIMENSION_FOG = OptionIdentifier.create("embeddiumlegacy_extra",
        "dimension_fog");
    public static final OptionIdentifier<Void> ENTITIES = OptionIdentifier.create("embeddiumlegacy_extra", "entities");
    public static final OptionIdentifier<Void> BLOCKS = OptionIdentifier.create("embeddiumlegacy_extra", "blocks");
    public static final OptionIdentifier<Void> OVERLAY = OptionIdentifier.create("embeddiumlegacy_extra", "overlay");
    public static final OptionIdentifier<Void> MISC = EXTRAS;

}
