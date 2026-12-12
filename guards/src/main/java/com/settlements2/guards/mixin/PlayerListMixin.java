/*
 * Settlements 2.0: Guards - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.settlements2.guards.GuardsApi;
import java.util.List;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Guards take no player's place: a full server is full of real players only. */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
   @WrapOperation(method = "canPlayerLogin", at = @At(value = "INVOKE", target = "Ljava/util/List;size()I"))
   private int settlements2$realPlayers(List<?> players, Operation<Integer> original) {
      return original.call(players) - GuardsApi.count();
   }
}
