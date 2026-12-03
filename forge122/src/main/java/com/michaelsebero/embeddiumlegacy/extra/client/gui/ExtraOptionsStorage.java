/*
 * Copyright (c) 2026 Pepelys
 * Copyright (c) 2026 Sumire Labs
 * SPDX-License-Identifier: LGPL-3.0-only
 */

package com.michaelsebero.embeddiumlegacy.extra.client.gui;

import org.taumc.celeritas.api.options.structure.OptionStorage;

import com.michaelsebero.embeddiumlegacy.extra.client.ExtraClientMod;

/**
 * Bridges Embeddium Legacy Extra's settings into the Celeritas options framework.
 * <p>
 * Implements {@link OptionStorage} so the options GUI can read and persist the
 * Embeddium Legacy Extra configuration; the backing {@link ExtraGameOptions}
 * instance is supplied by {@link ExtraClientMod}.
 */
public class ExtraOptionsStorage implements OptionStorage<ExtraGameOptions> {

    /**
     * Returns the live Embeddium Legacy Extra options instance backing the GUI.
     *
     * @return the current {@link ExtraGameOptions}
     */
    @Override
    public ExtraGameOptions getData() {
        return ExtraClientMod.options();
    }

    /**
     * Persists any pending changes to the Embeddium Legacy Extra options.
     */
    @Override
    public void save() {
        ExtraClientMod.options().writeChanges();
    }

}
