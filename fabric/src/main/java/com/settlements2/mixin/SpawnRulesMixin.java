/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.mixin;

import com.settlements2.S2Events;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No animals spawned by the game inside a castle's walls or on its green (S2Events.blocksSpawn). */
@Mixin(Mob.class)
public abstract class SpawnRulesMixin {
   @Inject(method = "checkSpawnRules", at = @At("HEAD"), cancellable = true)
   private void settlements2$castleLand(LevelAccessor level, EntitySpawnReason reason, CallbackInfoReturnable<Boolean> cir) {
      if (S2Events.blocksSpawn((Mob)(Object)this, level, reason)) {
         cir.setReturnValue(false);
      }
   }
}
