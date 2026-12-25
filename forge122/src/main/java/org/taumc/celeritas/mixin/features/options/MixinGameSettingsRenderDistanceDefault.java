package org.taumc.celeritas.mixin.features.options;

import net.minecraft.client.settings.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Embeddium Legacy: the default render distance is 12. Bobby Legacy has its own (33) and mirrors it into options.txt,
 * where it would remain the setting after Bobby is removed; a value past the slider's end can only have come from there.
 */
@Mixin(GameSettings.class)
public class MixinGameSettingsRenderDistanceDefault {
    private static final int CELERITAS$DEFAULT_RENDER_DISTANCE = 12;

    @Shadow
    public int renderDistanceChunks;

    @Inject(method = "loadOptions", at = @At("RETURN"))
    private void celeritas$defaultRenderDistance(CallbackInfo ci) {
        float sliderMax = Math.max(32.0F, GameSettings.Options.RENDER_DISTANCE.getValueMax());
        // Looked up as a class file because the options are first read before Forge knows which mods are present.
        if (this.renderDistanceChunks > sliderMax
                && GameSettings.class.getClassLoader().getResource("com/michaelsebero/bobby/Bobby.class") == null) {
            this.renderDistanceChunks = CELERITAS$DEFAULT_RENDER_DISTANCE;
        }
    }
}
