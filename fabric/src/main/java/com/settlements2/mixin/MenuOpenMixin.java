/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.mixin;

import com.settlements2.S2Events;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A container a player opens: the bandits' and pirates' map tokens in it become maps (TreasureMaps). */
@Mixin(ServerPlayer.class)
public abstract class MenuOpenMixin {
   @Inject(method = "initMenu", at = @At("HEAD"))
   private void settlements2$opened(AbstractContainerMenu menu, CallbackInfo ci) {
      S2Events.onContainerOpen((ServerPlayer)(Object)this, menu);
   }
}
