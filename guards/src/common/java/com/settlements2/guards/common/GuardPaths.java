/*
 * Settlements 2.0: Guards - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards.common;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A guard's walking path over the blocks, shared by the server (Settlements 2.0: Guards) and the helper clients
 * (Settlements 2.0: Guard Helper), which run the very same code:
 * <ul>
 *    <li>{@link #find}: an A* search from one standing place to near another. Deterministic (ties broken by cost, then
 *    by position): the same blocks give the same path on every machine.</li>
 *    <li>{@link #check}: whether a path is one a guard can walk, step by step, against the server's own blocks. It costs
 *    a few reads a step, against the search's thousands: a helper's answer is checked in full, never trusted.</li>
 * </ul>
 * A path is only ever a list of places; the guard walking it is the server's alone.
 */
public final class GuardPaths {
   /** The places searched at most (a guard's patrol leg is a few dozen blocks). */
   public static final int MAX_NODES = 6000;
   /** The longest path accepted (places). */
   public static final int MAX_LENGTH = 512;
   /** How near the goal a path may end: within one block across and two up or down. */
   private static final int REACH_XZ = 1;
   private static final int REACH_Y = 2;

   private GuardPaths() {
   }

   /** The result of checking a path. */
   public enum Check {
      /** A path a guard can walk from the start to near the goal. */
      VALID,
      /** Not walkable, not from the start or not to the goal: a wrong answer. */
      INVALID,
      /** Too long for its ends (walkable, but not an answer the server takes). */
      TOO_LONG,
      /** It crosses land the server has not loaded: it cannot be checked now (nobody's fault). */
      UNCHECKABLE
   }

   /** Whether a guard can stand at `feet`: solid ground under it (nothing taller than a block), room for its body. */
   public static boolean standable(BlockGetter level, BlockPos feet) {
      BlockPos below = feet.below();
      BlockState ground = level.getBlockState(below);
      VoxelShape shape = ground.getCollisionShape(level, below);
      if (shape.isEmpty() || shape.max(Direction.Axis.Y) > 1.0 || hurts(ground)) {
         return false;
      }

      return passable(level, feet, true) && passable(level, feet.above(), false);
   }

   /** Whether a guard's body fits in a block: nothing to bump into (a carpet or a snow layer under the feet is fine), no fluid. */
   private static boolean passable(BlockGetter level, BlockPos pos, boolean feet) {
      BlockState s = level.getBlockState(pos);
      if (!s.getFluidState().isEmpty() || hurts(s)) {
         return false;
      }

      VoxelShape shape = s.getCollisionShape(level, pos);
      return shape.isEmpty() || feet && shape.max(Direction.Axis.Y) <= 0.2;
   }

   private static boolean hurts(BlockState s) {
      return s.is(Blocks.CACTUS) || s.is(Blocks.MAGMA_BLOCK) || s.is(BlockTags.CAMPFIRES) || s.is(Blocks.SWEET_BERRY_BUSH) || s.is(Blocks.POWDER_SNOW)
         || s.is(BlockTags.FIRE) || s.is(Blocks.LAVA) || s.is(Blocks.COBWEB);
   }

   /**
    * Whether a guard standing at `a` can step to `b`: a neighbour across (diagonal only on the level, with both corners
    * clear), one up (with room over its head) or up to three down (falling past nothing).
    */
   public static boolean step(BlockGetter level, BlockPos a, BlockPos b) {
      int dx = b.getX() - a.getX();
      int dy = b.getY() - a.getY();
      int dz = b.getZ() - a.getZ();
      if (Math.abs(dx) > 1 || Math.abs(dz) > 1 || dx == 0 && dz == 0 || dy > 1 || dy < -3 || !standable(level, b)) {
         return false;
      }

      boolean diagonal = dx != 0 && dz != 0;
      if (diagonal) {
         if (dy != 0) {
            return false;
         }

         BlockPos sideA = new BlockPos(a.getX() + dx, a.getY(), a.getZ());
         BlockPos sideB = new BlockPos(a.getX(), a.getY(), a.getZ() + dz);
         return passable(level, sideA, true) && passable(level, sideA.above(), false) && passable(level, sideB, true)
            && passable(level, sideB.above(), false);
      }

      if (dy == 1) {
         // (Jumping: room over its head where it stands.)
         return passable(level, a.above(2), false);
      }

      // Down: the way over the edge clear from its own height to where it lands.
      for (int y = a.getY() + 1; y > b.getY() + 1; y--) {
         if (!passable(level, new BlockPos(b.getX(), y, b.getZ()), false)) {
            return false;
         }
      }

      return true;
   }

   private static int cost(BlockPos a, BlockPos b) {
      boolean diagonal = a.getX() != b.getX() && a.getZ() != b.getZ();
      int dy = b.getY() - a.getY();
      return (diagonal ? 14 : 10) + (dy > 0 ? 5 : dy < 0 ? 2 : 0);
   }

   private static int estimate(BlockPos p, BlockPos goal) {
      int dx = Math.abs(p.getX() - goal.getX());
      int dz = Math.abs(p.getZ() - goal.getZ());
      return 10 * Math.max(dx, dz) + 4 * Math.min(dx, dz);
   }

   public static boolean reaches(BlockPos p, BlockPos goal) {
      return Math.abs(p.getX() - goal.getX()) <= REACH_XZ && Math.abs(p.getZ() - goal.getZ()) <= REACH_XZ
         && Math.abs(p.getY() - goal.getY()) <= REACH_Y;
   }

   /** The longest path accepted between two ends: a few times the way across, and never over MAX_LENGTH. */
   public static int longest(BlockPos start, BlockPos goal) {
      int across = Math.abs(start.getX() - goal.getX()) + Math.abs(start.getZ() - goal.getZ());
      return Math.min(MAX_LENGTH, 3 * across + 32);
   }

   private record Node(BlockPos pos, int g, int f) {
   }

   /**
    * A path from `start` (where the guard stands) to near `goal`, start included, or an empty list where none is found
    * within `maxNodes` places.
    */
   public static List<BlockPos> find(BlockGetter level, BlockPos start, BlockPos goal, int maxNodes) {
      int budget = Math.min(MAX_NODES, Math.max(1, maxNodes));
      PriorityQueue<Node> open = new PriorityQueue<>((x, y) -> x.f != y.f ? Integer.compare(x.f, y.f)
         : x.g != y.g ? Integer.compare(y.g, x.g) : Long.compare(x.pos.asLong(), y.pos.asLong()));
      Map<Long, Integer> best = new HashMap<>();
      Map<Long, BlockPos> from = new HashMap<>();
      open.add(new Node(start, 0, estimate(start, goal)));
      best.put(start.asLong(), 0);
      int seen = 0;
      while (!open.isEmpty() && seen < budget) {
         Node n = open.poll();
         if (n.g != best.getOrDefault(n.pos.asLong(), Integer.MAX_VALUE)) {
            continue;
         }

         seen++;
         if (reaches(n.pos, goal)) {
            List<BlockPos> path = new ArrayList<>();
            for (BlockPos p = n.pos; p != null; p = from.get(p.asLong())) {
               path.add(p);
            }

            Collections.reverse(path);
            return path.size() <= longest(start, goal) ? path : List.of();
         }

         // (In a fixed order: the same on every machine.)
         for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
               if (dx == 0 && dz == 0) {
                  continue;
               }

               for (int dy = 1; dy >= -3; dy--) {
                  BlockPos next = n.pos.offset(dx, dy, dz);
                  if (!step(level, n.pos, next)) {
                     continue;
                  }

                  int g = n.g + cost(n.pos, next);
                  if (g < best.getOrDefault(next.asLong(), Integer.MAX_VALUE)) {
                     best.put(next.asLong(), g);
                     from.put(next.asLong(), n.pos);
                     open.add(new Node(next, g, g + estimate(next, goal)));
                  }

                  // (One landing a column: the highest a guard can step to.)
                  break;
               }
            }
         }
      }

      return List.of();
   }

   /**
    * A path checked against `level` (the server's blocks): it starts where the guard stands, every step is one a guard
    * can take, it ends near the goal, and it is not too long for its ends. `loaded` says whether a place's land is
    * there to check.
    */
   public static Check check(BlockGetter level, java.util.function.Predicate<BlockPos> loaded, BlockPos start, BlockPos goal, List<BlockPos> path) {
      if (path.isEmpty() || !path.get(0).equals(start) || !reaches(path.get(path.size() - 1), goal)) {
         return Check.INVALID;
      }

      if (path.size() > longest(start, goal)) {
         return Check.TOO_LONG;
      }

      for (BlockPos p : path) {
         if (!loaded.test(p)) {
            return Check.UNCHECKABLE;
         }
      }

      for (int i = 1; i < path.size(); i++) {
         if (!step(level, path.get(i - 1), path.get(i))) {
            return Check.INVALID;
         }
      }

      return Check.VALID;
   }
}
