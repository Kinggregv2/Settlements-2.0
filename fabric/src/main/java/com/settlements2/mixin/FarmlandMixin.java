/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.mixin;

import com.settlements2.world.FieldWater;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The fields of temperate and cold settlements stay moist without water (FieldWater). */
//? if >=26.1 {
@Mixin(net.minecraft.world.level.block.FarmlandBlock.class)
//?} else {
/*@Mixin(net.minecraft.world.level.block.FarmBlock.class)
*///?}
public abstract class FarmlandMixin {
   @Inject(method = "isNearWater", at = @At("HEAD"), cancellable = true)
   private static void settlements2$fieldWater(LevelReader level, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
      if (FieldWater.watered(pos)) {
         cir.setReturnValue(true);
      }
   }
}
