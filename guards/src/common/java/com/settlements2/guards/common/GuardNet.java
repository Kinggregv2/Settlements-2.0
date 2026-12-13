/*
 * Settlements 2.0: Guards - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards.common;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * What the server and its helper clients say to each other: a path to find (from the server), and the path found (from
 * a helper). Nothing else passes: a helper can only answer the questions it is asked, and every answer is checked.
 */
public final class GuardNet {
   private static boolean registered;

   private GuardNet() {
   }

   /** Server to helper: find a guard's path from `start` to near `goal`, searching at most `maxNodes` places. */
   public record PathTask(int id, BlockPos start, BlockPos goal, int maxNodes) implements CustomPacketPayload {
      public static final Type<PathTask> TYPE = new Type<>(Identifier.fromNamespaceAndPath("settlements2_guards", "path_task"));
      public static final StreamCodec<RegistryFriendlyByteBuf, PathTask> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, PathTask::id,
         BlockPos.STREAM_CODEC, PathTask::start,
         BlockPos.STREAM_CODEC, PathTask::goal,
         ByteBufCodecs.VAR_INT, PathTask::maxNodes,
         PathTask::new);

      @Override
      public Type<PathTask> type() {
         return TYPE;
      }
   }

   /** Helper to server: the path found for task `id` (empty: none found). */
   public record PathResult(int id, List<BlockPos> path) implements CustomPacketPayload {
      public static final Type<PathResult> TYPE = new Type<>(Identifier.fromNamespaceAndPath("settlements2_guards", "path_result"));
      public static final StreamCodec<RegistryFriendlyByteBuf, PathResult> CODEC = StreamCodec.composite(
         ByteBufCodecs.VAR_INT, PathResult::id,
         // (No list longer than the longest path the server takes: a helper cannot flood it.)
         BlockPos.STREAM_CODEC.apply(ByteBufCodecs.collection(ArrayList::new, GuardPaths.MAX_LENGTH)), PathResult::path,
         PathResult::new);

      @Override
      public Type<PathResult> type() {
         return TYPE;
      }
   }

   /** The two kinds of message, registered once (by the server's mod or the helper, whichever loads first). */
   public static synchronized void register() {
      if (registered) {
         return;
      }

      registered = true;
      PayloadTypeRegistry.clientboundPlay().register(PathTask.TYPE, PathTask.CODEC);
      PayloadTypeRegistry.serverboundPlay().register(PathResult.TYPE, PathResult.CODEC);
   }
}
