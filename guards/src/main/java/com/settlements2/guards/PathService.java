/*
 * Settlements 2.0: Guards - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards;

import com.settlements2.guards.common.GuardNet;
import com.settlements2.guards.common.GuardPaths;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * The guards' paths, found by helper clients where there are any (players with Settlements 2.0: Guard Helper installed),
 * else by the server itself.
 *
 * <p>Each path is asked of two helpers near it (their own game has those blocks loaded). Every answer is checked in full
 * against the server's own blocks before a guard walks it (GuardPaths.check: a few reads a step), so a helper can never
 * steer a guard: a wrong path is never walked. When the two disagree (one finds a path, the other says there is none,
 * or neither answers with one), the server finds the path itself and settles it. A helper whose answer is shown wrong
 * gets a strike; three strikes within ten minutes and it is blacklisted (kept in config/settlements2_guards-blacklist.txt)
 * and asked nothing more. Strikes, not one mistake, because an honest helper's blocks can lag a moment behind the
 * server's (a door just shut, a block just placed).
 *
 * <p>The helpers' code being open (GPL-3.0) changes nothing here: nothing a server receives can prove which code made it,
 * so nothing is trusted on the helper's word; everything is checked.
 */
final class PathService {
   /** How long a helper has to answer (ticks). */
   private static final int TIMEOUT = 60;
   private static final int STRIKES = 3;
   private static final long STRIKE_WINDOW = 10L * 60L * 20L;
   /** How near both ends of a path a helper must stand for its game to have the blocks (blocks). */
   private static final double HELPER_REACH = 64.0;

   private static final Map<Integer, Task> TASKS = new HashMap<>();
   private static final Map<UUID, Deque<Long>> STRIKE_LOG = new HashMap<>();
   private static final Set<UUID> BLACKLIST = new HashSet<>();
   private static int nextId = 1;
   private static int nextHelper;
   private static boolean loaded;
   private static long tick;

   /** Counts for /s2 guards. */
   static int byHelpers;
   static int byServer;
   static int wrong;

   private PathService() {
   }

   private static final class Task {
      final int id;
      final ServerLevel level;
      final BlockPos start;
      final BlockPos goal;
      final Consumer<List<BlockPos>> done;
      final long asked;
      final Map<UUID, List<BlockPos>> answers = new HashMap<>();
      final List<UUID> helpers = new ArrayList<>();

      Task(int id, ServerLevel level, BlockPos start, BlockPos goal, Consumer<List<BlockPos>> done, long asked) {
         this.id = id;
         this.level = level;
         this.start = start;
         this.goal = goal;
         this.done = done;
         this.asked = asked;
      }
   }

   static void register() {
      GuardNet.register();
      ServerPlayNetworking.registerGlobalReceiver(GuardNet.PathResult.TYPE, (payload, context) -> answer(context.player(), payload));
   }

   /** A path for a guard from `start` to near `goal`, handed to `done` on the server thread (an empty list: none). */
   static void find(ServerLevel level, BlockPos start, BlockPos goal, Consumer<List<BlockPos>> done) {
      load();
      List<ServerPlayer> helpers = helpers(level, start, goal);
      if (helpers.isEmpty()) {
         done.accept(serverPath(level, start, goal));
         return;
      }

      Task t = new Task(nextId++, level, start, goal, done, tick);
      TASKS.put(t.id, t);
      GuardNet.PathTask ask = new GuardNet.PathTask(t.id, start, goal, GuardPaths.MAX_NODES);
      for (ServerPlayer h : helpers) {
         t.helpers.add(h.getUUID());
         ServerPlayNetworking.send(h, ask);
      }
   }

   /** Up to two helpers near both ends, taken in turn so the work is shared. */
   private static List<ServerPlayer> helpers(ServerLevel level, BlockPos start, BlockPos goal) {
      if (!GuardsConfig.HELPERS.get()) {
         return List.of();
      }

      List<ServerPlayer> near = new ArrayList<>();
      for (ServerPlayer p : level.players()) {
         if (!GuardManager.isGuard(p) && !BLACKLIST.contains(p.getUUID()) && ServerPlayNetworking.canSend(p, GuardNet.PathTask.TYPE)
            && horizontal(p, start) <= HELPER_REACH && horizontal(p, goal) <= HELPER_REACH) {
            near.add(p);
         }
      }

      if (near.size() <= 2) {
         return near;
      }

      List<ServerPlayer> two = new ArrayList<>(2);
      for (int k = 0; k < 2; k++) {
         two.add(near.get(Math.floorMod(nextHelper++, near.size())));
      }

      return two.get(0) == two.get(1) ? List.of(two.get(0)) : two;
   }

   private static double horizontal(ServerPlayer p, BlockPos b) {
      return Math.hypot(p.getX() - b.getX(), p.getZ() - b.getZ());
   }

   private static void answer(ServerPlayer from, GuardNet.PathResult payload) {
      Task t = TASKS.get(payload.id());
      // (Answers to questions not asked of this player are dropped.)
      if (t == null || !t.helpers.contains(from.getUUID()) || t.answers.containsKey(from.getUUID())) {
         return;
      }

      t.answers.put(from.getUUID(), List.copyOf(payload.path()));
      if (t.answers.size() == t.helpers.size()) {
         settle(t);
      }
   }

   static void tick(MinecraftServer server) {
      tick++;
      for (Iterator<Task> it = new ArrayList<>(TASKS.values()).iterator(); it.hasNext(); ) {
         Task t = it.next();
         if (tick - t.asked > TIMEOUT) {
            settle(t);
         }
      }
   }

   /** The answers in: each checked, the best valid path taken; a disagreement settled by the server's own search. */
   private static void settle(Task t) {
      TASKS.remove(t.id);
      List<BlockPos> bestPath = null;
      List<UUID> none = new ArrayList<>();
      for (Map.Entry<UUID, List<BlockPos>> e : t.answers.entrySet()) {
         List<BlockPos> path = e.getValue();
         if (path.isEmpty()) {
            none.add(e.getKey());
            continue;
         }

         GuardPaths.Check check = GuardPaths.check(t.level, p -> t.level.hasChunk(p.getX() >> 4, p.getZ() >> 4), t.start, t.goal, path);
         switch (check) {
            case VALID -> {
               if (bestPath == null || path.size() < bestPath.size()) {
                  bestPath = path;
               }
            }
            // (A path to nowhere, through walls or not from the guard: a wrong answer.)
            case INVALID, TOO_LONG -> strike(t.level.getServer(), e.getKey(), "a path that does not hold (" + check + ")");
            case UNCHECKABLE -> {
            }
         }
      }

      if (bestPath != null) {
         // (A helper saying "no path" where another found one that holds was wrong.)
         for (UUID u : none) {
            strike(t.level.getServer(), u, "no path where there is one");
         }

         byHelpers++;
         t.done.accept(bestPath);
         return;
      }

      // No valid answer (they disagree, say there is none, or did not answer in time): the server searches itself, and a
      // helper that said "none" where the server finds one was wrong.
      List<BlockPos> own = serverPath(t.level, t.start, t.goal);
      if (!own.isEmpty()) {
         for (UUID u : none) {
            strike(t.level.getServer(), u, "no path where there is one");
         }
      }

      t.done.accept(own);
   }

   private static List<BlockPos> serverPath(ServerLevel level, BlockPos start, BlockPos goal) {
      byServer++;
      return GuardPaths.find(level, start, goal, GuardPaths.MAX_NODES);
   }

   private static void strike(MinecraftServer server, UUID who, String why) {
      wrong++;
      Deque<Long> log = STRIKE_LOG.computeIfAbsent(who, k -> new ArrayDeque<>());
      log.addLast(tick);
      while (!log.isEmpty() && tick - log.peekFirst() > STRIKE_WINDOW) {
         log.removeFirst();
      }

      ServerPlayer p = server.getPlayerList().getPlayer(who);
      String name = p == null ? who.toString() : p.getGameProfile().name();
      Guards.LOGGER.warn("Settlements 2.0: Guards: helper {} answered wrong: {} ({} of {} strikes)", name, why, log.size(), STRIKES);
      if (log.size() >= STRIKES && BLACKLIST.add(who)) {
         Guards.LOGGER.warn("Settlements 2.0: Guards: helper {} blacklisted: it is asked nothing more", name);
         save();
      }
   }

   private static Path file() {
      return FabricLoader.getInstance().getConfigDir().resolve("settlements2_guards-blacklist.txt");
   }

   private static void load() {
      if (loaded) {
         return;
      }

      loaded = true;
      try {
         if (Files.exists(file())) {
            for (String line : Files.readAllLines(file(), StandardCharsets.UTF_8)) {
               String s = line.strip();
               if (!s.isEmpty() && !s.startsWith("#")) {
                  try {
                     BLACKLIST.add(UUID.fromString(s.split("\\s+")[0]));
                  } catch (IllegalArgumentException e) {
                     // (A line that is no player's id.)
                  }
               }
            }
         }
      } catch (IOException e) {
         Guards.LOGGER.warn("Settlements 2.0: Guards: cannot read the helpers' blacklist: {}", e.toString());
      }
   }

   private static void save() {
      StringBuilder b = new StringBuilder("# Helpers blacklisted for wrong answers (one player id a line). Delete a line to forgive one.\n");
      for (UUID u : BLACKLIST) {
         b.append(u).append('\n');
      }

      try {
         Files.writeString(file(), b.toString(), StandardCharsets.UTF_8);
      } catch (IOException e) {
         Guards.LOGGER.warn("Settlements 2.0: Guards: cannot write the helpers' blacklist: {}", e.toString());
      }
   }

   static void clear() {
      TASKS.clear();
   }

   static String status() {
      return "paths found by helpers " + byHelpers + ", by the server " + byServer + "; wrong answers " + wrong + "; blacklisted " + BLACKLIST.size();
   }
}
