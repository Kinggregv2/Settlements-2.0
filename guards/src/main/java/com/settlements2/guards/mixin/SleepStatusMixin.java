/*
 * Settlements 2.0: Guards - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards.mixin;

import com.settlements2.guards.GuardsApi;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.SleepStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Guards do not count for skipping the night (they never sleep). */
@Mixin(SleepStatus.class)
public abstract class SleepStatusMixin {
   @ModifyVariable(method = "update", at = @At("HEAD"), argsOnly = true)
   private List<ServerPlayer> settlements2$noGuards(List<ServerPlayer> players) {
      return GuardsApi.withoutGuards(players);
   }

   @ModifyVariable(method = "areEnoughDeepSleeping", at = @At("HEAD"), argsOnly = true)
   private List<ServerPlayer> settlements2$noGuardsDeep(List<ServerPlayer> players) {
      return GuardsApi.withoutGuards(players);
   }
}
