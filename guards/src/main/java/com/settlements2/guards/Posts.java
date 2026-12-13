/*
 * Settlements 2.0: Guards - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards;

import com.settlements2.core.city.archetype.Tier;
import com.settlements2.core.world.Atlas;
import com.settlements2.core.world.BuildPlan;
import com.settlements2.core.world.StreetLayout;
import com.settlements2.core.world.WallLayout;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Where a settlement's guards stand and walk, from its plan: two at each town gate (inside it, facing out), patrols
 * round its streets (from lamp to lamp) and along its walls' walks.
 */
final class Posts {
   enum Kind {
      GATE,
      STREET,
      WALL
   }

   /**
    * One guard's duty: a post (home, the way it faces) and, for a patrol, its route. A route point's y is
    * the height a guard stands at (the street, a wall's walk), or Integer.MIN_VALUE where the ground decides.
    */
   record Post(Kind kind, double x, int y, double z, float yaw, List<double[]> route) {
   }

   private Posts() {
   }

   /** The posts of a settlement, the most important first (gates, then streets, then walls), at most `max`. */
   static List<Post> of(Atlas.Site site, BuildPlan plan, int max) {
      List<Post> gates = new ArrayList<>();
      List<Post> streets = new ArrayList<>();
      List<Post> walls = new ArrayList<>();
      if (GuardsConfig.GATES.get() && plan.walls != null) {
         for (WallLayout.Gate g : plan.walls.gates) {
            gate(site, g, gates);
         }
      }

      if (GuardsConfig.STREETS.get() && plan.streets != null) {
         int patrols = switch (site.tier()) {
            case HAMLET -> 1;
            case VILLAGE -> 2;
            case MARKET_TOWN, TOWN -> 3;
            case CITY -> 4;
            default -> 6;
         };
         streets(site, plan.streets.lamps, patrols, streets);
      }

      if (GuardsConfig.WALLS.get() && plan.walls != null && site.tier().walled()) {
         int patrols = site.tier() == Tier.CAPITAL || site.tier() == Tier.CITY ? 4 : 2;
         walls(site, plan.walls.pieces, patrols, walls);
      }

      // Mixed so that a small cap still gets some of each: a gate pair, a street patrol, a wall patrol, and so on.
      List<Post> out = new ArrayList<>();
      int gi = 0;
      int si = 0;
      int wi = 0;
      while (out.size() < max && (gi < gates.size() || si < streets.size() || wi < walls.size())) {
         for (int k = 0; k < 2 && gi < gates.size() && out.size() < max; k++) {
            out.add(gates.get(gi++));
         }

         if (si < streets.size() && out.size() < max) {
            out.add(streets.get(si++));
         }

         if (wi < walls.size() && out.size() < max) {
            out.add(walls.get(wi++));
         }
      }

      return out;
   }

   /** Two guards just inside a gate, either side of its way, facing out of the town. */
   private static void gate(Atlas.Site site, WallLayout.Gate g, List<Post> out) {
      double len = Math.hypot(g.dx(), g.dz());
      if (len < 1e-6) {
         return;
      }

      double dx = g.dx() / len;
      double dz = g.dz() / len;
      // The wall's normal; inside is the side nearer the settlement's middle.
      double nx = -dz;
      double nz = dx;
      if ((site.x() - g.x()) * nx + (site.z() - g.z()) * nz < 0) {
         nx = -nx;
         nz = -nz;
      }

      float yaw = yaw(-nx, -nz);
      double side = Math.max(1.5, g.half() + 1.0);
      for (int s = -1; s <= 1; s += 2) {
         out.add(new Post(Kind.GATE, g.x() + nx * 4.0 + dx * side * s, Integer.MIN_VALUE, g.z() + nz * 4.0 + dz * side * s, yaw, List.of()));
      }
   }

   /** Patrols from lamp to lamp: each a loop of up to 10 lamps, nearest next, starting from lamps spread round the town. */
   private static void streets(Atlas.Site site, List<StreetLayout.Lamp> lamps, int patrols, List<Post> out) {
      if (lamps.isEmpty()) {
         return;
      }

      List<StreetLayout.Lamp> left = new ArrayList<>(lamps);
      left.sort(Comparator.comparingDouble(l -> Math.hypot(l.x() - site.x(), l.z() - site.z())));
      for (int p = 0; p < patrols && !left.isEmpty(); p++) {
         // Starts spread out: the lamp left farthest from the starts so far (the first at the middle).
         StreetLayout.Lamp start = p == 0 ? left.get(0) : farthest(left, out);
         List<double[]> route = new ArrayList<>();
         StreetLayout.Lamp at = start;
         left.remove(at);
         route.add(new double[]{at.x() + 0.5, at.floor() + 1, at.z() + 0.5});
         while (route.size() < 10 && !left.isEmpty()) {
            StreetLayout.Lamp next = null;
            double best = Double.MAX_VALUE;
            for (StreetLayout.Lamp l : left) {
               double d = Math.hypot(l.x() - at.x(), l.z() - at.z());
               if (d < best) {
                  best = d;
                  next = l;
               }
            }

            if (next == null || best > 40.0) {
               break;
            }

            left.remove(next);
            at = next;
            route.add(new double[]{at.x() + 0.5, at.floor() + 1, at.z() + 0.5});
         }

         double[] first = route.get(0);
         out.add(new Post(Kind.STREET, first[0], Integer.MIN_VALUE, first[2], 0.0F, route));
      }
   }

   private static StreetLayout.Lamp farthest(List<StreetLayout.Lamp> left, List<Post> starts) {
      StreetLayout.Lamp best = left.get(0);
      double far = -1.0;
      for (StreetLayout.Lamp l : left) {
         double near = Double.MAX_VALUE;
         for (Post p : starts) {
            near = Math.min(near, Math.hypot(l.x() - p.x(), l.z() - p.z()));
         }

         if (near > far) {
            far = near;
            best = l;
         }
      }

      return best;
   }

   /** Patrols on the longest stone walls' walks: back and forth along a piece, clear of the towers at its ends. */
   private static void walls(Atlas.Site site, List<WallLayout.Piece> pieces, int patrols, List<Post> out) {
      List<WallLayout.Piece> stone = new ArrayList<>();
      for (WallLayout.Piece p : pieces) {
         if (p.kind() == WallLayout.Kind.STONE && Math.hypot(p.bx() - p.ax(), p.bz() - p.az()) >= 16.0) {
            stone.add(p);
         }
      }

      stone.sort(Comparator.comparingDouble((WallLayout.Piece p) -> -Math.hypot(p.bx() - p.ax(), p.bz() - p.az())));
      // Every few pieces, so the patrols are spread round the walls.
      int step = Math.max(1, stone.size() / Math.max(1, patrols));
      for (int i = 0, n = 0; i < stone.size() && n < patrols; i += step, n++) {
         WallLayout.Piece p = stone.get(i);
         double len = Math.hypot(p.bx() - p.ax(), p.bz() - p.az());
         double ux = (p.bx() - p.ax()) / len;
         double uz = (p.bz() - p.az()) / len;
         // (Off the merlons on the outer edge: half a block in from the wall's middle line.)
         double ix = -p.ox() * 0.5;
         double iz = -p.oz() * 0.5;
         double[] a = {p.ax() + ux * 5.0 + ix, p.top() + 1, p.az() + uz * 5.0 + iz};
         double[] b = {p.bx() - ux * 5.0 + ix, p.top() + 1, p.bz() - uz * 5.0 + iz};
         out.add(new Post(Kind.WALL, a[0], p.top() + 1, a[2], yaw(p.ox(), p.oz()), List.of(a, b)));
      }
   }

   /** Minecraft's yaw facing along (dx, dz). */
   static float yaw(double dx, double dz) {
      return (float)(Math.toDegrees(Math.atan2(-dx, dz)));
   }
}
