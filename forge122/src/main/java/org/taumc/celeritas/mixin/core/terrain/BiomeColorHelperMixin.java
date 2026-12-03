package org.taumc.celeritas.mixin.core.terrain;

import com.michaelsebero.embeddiumlegacy.compat.LegacyBiomeBlend;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.biome.BiomeColorHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.taumc.celeritas.impl.world.cloned.CeleritasBlockAccess;

/**
 * Biome tint lookups: use the chunk-build biome cache when meshing, and a configurable blend radius otherwise.
 *
 * <p>Upstream Celeritas replaces {@code getColorAtPos} outright with {@code @Overwrite}. That makes any other mod that
 * touches the same method fail to apply (Portium's biome-blend mixin, for one, patches vanilla's -1/1/9 constants, which
 * an overwrite removes) and takes the whole game down with a mixin error. This version only injects at the head of the
 * method, and does not touch its constants either: patching the same constants as another mod is a conflict that
 * CleanMix turns into a fatal error. The configurable radius is applied by {@link LegacyBiomeBlend}, which steps aside when
 * another mod blends biomes itself.</p>
 */
@Mixin(value = BiomeColorHelper.class, priority = 1200)
public class BiomeColorHelperMixin {
    @Inject(method = "getColorAtPos", at = @At("HEAD"), cancellable = true)
    private static void celeritas$blendBiomeColor(IBlockAccess blockAccess, BlockPos pos, BiomeColorHelper.ColorResolver resolver,
                                                  CallbackInfoReturnable<Integer> cir) {
        if (blockAccess instanceof CeleritasBlockAccess) {
            // While a chunk is being meshed, use the section's own biome cache instead of sampling the world again.
            cir.setReturnValue(((CeleritasBlockAccess) blockAccess).getBlockTint(pos, resolver));
        } else if (LegacyBiomeBlend.shouldHandle()) {
            cir.setReturnValue(LegacyBiomeBlend.blend(blockAccess, pos, resolver));
        }
    }
}
