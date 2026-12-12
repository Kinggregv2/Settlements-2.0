/*
 * Settlements 2.0: Guards - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards.mixin;

import com.settlements2.guards.GuardsApi;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Guards pick nothing up (the experience of what they kill stays for the players). */
@Mixin(ExperienceOrb.class)
public abstract class OrbPickupMixin {
   @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
   private void settlements2$guardsLeaveIt(Player player, CallbackInfo ci) {
      if (GuardsApi.isGuard(player)) {
         ci.cancel();
      }
   }
}
