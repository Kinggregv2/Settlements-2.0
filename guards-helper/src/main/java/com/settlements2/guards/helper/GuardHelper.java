/*
 * Settlements 2.0: Guard Helper - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards.helper;

import com.mojang.logging.LogUtils;
import com.settlements2.guards.common.GuardNet;
import com.settlements2.guards.common.GuardPaths;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;

/**
 * Settlements 2.0: Guard Helper: answers a Settlements 2.0: Guards server's path questions with the same search the
 * server would run (GuardPaths.find), over the blocks this game has loaded. It only sends back a list of places; the
 * server checks it and decides what its guards do.
 */
public final class GuardHelper implements ClientModInitializer {
   private static final Logger LOGGER = LogUtils.getLogger();
   /** Questions answered at most a second (a server cannot use more of this game's time than that). */
   private static final int PER_SECOND = 20;
   private static long second;
   private static int answered;

   @Override
   public void onInitializeClient() {
      GuardNet.register();
      ClientPlayNetworking.registerGlobalReceiver(GuardNet.PathTask.TYPE, (task, context) -> answer(context.client(), task));
      LOGGER.info("Settlements 2.0: Guard Helper loaded: guards' paths are found here for servers that ask");
   }

   /** Searched on the game's own thread (where its blocks are read safely), within the budget asked and its own. */
   private static void answer(Minecraft client, GuardNet.PathTask task) {
      ClientLevel level = client.level;
      if (level == null) {
         return;
      }

      long now = System.currentTimeMillis() / 1000L;
      if (now != second) {
         second = now;
         answered = 0;
      }

      if (++answered > PER_SECOND) {
         // (Too many asked: no answer; the server finds that path itself.)
         return;
      }

      List<BlockPos> path = GuardPaths.find(level, task.start(), task.goal(), Math.min(task.maxNodes(), GuardPaths.MAX_NODES));
      ClientPlayNetworking.send(new GuardNet.PathResult(task.id(), path));
   }
}
