package org.taumc.celeritas.mixin.features.options;

import net.minecraft.client.settings.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.taumc.celeritas.CeleritasVintage;

/**
 * Embeddium Legacy: mipmaps start out off on a first run. The saved options file would otherwise bring back vanilla's
 * default of 4 levels, which Forge also re-reads after mods have loaded, so this applies on every load until
 * {@link CeleritasVintage} records that the default was applied. From then on the player's own value stands.
 */
@Mixin(GameSettings.class)
public class MixinGameSettingsMipmapDefault {
    @Inject(method = "loadOptions", at = @At("RETURN"))
    private void celeritas$mipmapsOffOnFirstRun(CallbackInfo ci) {
        try {
            if (!CeleritasVintage.options().advanced.hasAppliedMipmapDefault) {
                ((GameSettings) (Object) this).mipmapLevels = 0;
            }
        } catch (Throwable ignored) {
            // Too early for the config to be readable; Forge loads the options again once mods are up.
        }
    }
}
