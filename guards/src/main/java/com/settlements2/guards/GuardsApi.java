/*
 * Settlements 2.0: Guards - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/** What the mixins ask of the guards. */
public final class GuardsApi {
   private GuardsApi() {
   }

   public static boolean isGuard(Entity e) {
      return GuardManager.isGuard(e);
   }

   public static int count() {
      return GuardManager.count();
   }

   public static List<ServerPlayer> withoutGuards(List<ServerPlayer> players) {
      if (GuardManager.count() == 0) {
         return players;
      }

      List<ServerPlayer> out = new ArrayList<>(players.size());
      for (ServerPlayer p : players) {
         if (!GuardManager.isGuard(p)) {
            out.add(p);
         }
      }

      return out;
   }
}
