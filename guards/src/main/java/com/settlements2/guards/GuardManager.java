/*
 * Settlements 2.0: Guards - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards;

import carpet.fakes.ServerPlayerInterface;
import carpet.helpers.EntityPlayerActionPack;
import com.settlements2.core.world.Atlas;
import com.settlements2.core.world.BuildPlan;
import com.settlements2.world.PlanService;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The guards of the settlements near players: each settlement's guards come out (as Carpet fake players) while a real
 * player is near it and go when none has been for a while; one killed comes back after a while. Each tick every guard
 * thinks: a target to fight (a hostile mob near, or a player the settlement holds a grudge against), else its post or
 * its patrol.
 */
final class GuardManager {
   /** The guards in the world now (their ids). */
   static final Set<UUID> GUARDS = ConcurrentHashMap.newKeySet();
   /** The guards' names, for the chat filter. */
   static final Set<String> NAMES = ConcurrentHashMap.newKeySet();
   /** Grudges: a player's id to the settlements (site ids) holding one against them, and until which tick. */
   private static final Map<UUID, Map<Integer, Long>> GRUDGES = new ConcurrentHashMap<>();
   private static final Map<Integer, Town> TOWNS = new HashMap<>();
   /** How long a settlement's guards stay out with no player near (ticks). */
   private static final int LINGER = 30 * 20;
   private static long tick;

   private GuardManager() {
   }

   static boolean isGuard(Entity e) {
      return e instanceof ServerPlayer && GUARDS.contains(e.getUUID());
   }

   static int count() {
      return GUARDS.size();
   }

   static int towns() {
      return TOWNS.size();
   }

   private static final class Town {
      final Atlas.Site site;
      final List<Slot> slots = new ArrayList<>();
      long lastNear;

      Town(Atlas.Site site, List<Posts.Post> posts) {
         this.site = site;
         for (int i = 0; i < posts.size(); i++) {
            this.slots.add(new Slot(this, posts.get(i), "Guard" + site.id() + "_" + i));
         }
      }
   }

   private static final class Slot {
      final Town town;
      final Posts.Post post;
      final String name;
      ServerPlayer player;
      long respawnAt;
      LivingEntity target;
      int route;
      int pause;
      Vec3 last = Vec3.ZERO;
      int stuck;
      /** The path being walked (found by a helper or the server, checked), the next place on it, and what it leads to. */
      List<net.minecraft.core.BlockPos> path = List.of();
      int step;
      double[] pathFor;
      boolean asking;

      Slot(Town town, Posts.Post post, String name) {
         this.town = town;
         this.post = post;
         this.name = name;
      }
   }

   static void tick(MinecraftServer server) {
      tick++;
      if (!GuardsConfig.ENABLED.get()) {
         if (!TOWNS.isEmpty()) {
            clear();
         }

         return;
      }

      ServerLevel level = server.overworld();
      Atlas atlas = PlanService.atlas();
      if (level == null || atlas == null) {
         return;
      }

      if (tick % 20 == 0) {
         wake(level, atlas);
      }

      boolean spawned = false;
      for (Town town : TOWNS.values()) {
         for (Slot slot : town.slots) {
            if (slot.player != null && (slot.player.isRemoved() || !slot.player.isAlive())) {
               gone(slot, tick + GuardsConfig.RESPAWN_SECONDS.get() * 20L);
            }

            if (slot.player == null) {
               // (One guard made a tick: each is a player joining.)
               if (!spawned && tick >= slot.respawnAt && GUARDS.size() < GuardsConfig.MAX_GUARDS.get()) {
                  spawned = spawn(server, level, slot);
               }

               continue;
            }

            try {
               think(level, slot);
            } catch (RuntimeException e) {
               Guards.LOGGER.warn("Settlements 2.0: Guards: {} stopped thinking: {}", slot.name, e.toString());
               FakeGuards.remove(slot.player);
               gone(slot, tick + 200);
            }
         }
      }

      if (tick % 200 == 0) {
         GRUDGES.values().forEach(m -> m.values().removeIf(until -> until < tick));
         GRUDGES.values().removeIf(Map::isEmpty);
      }
   }

   /** Settlements with a real player near come out; those with none near for a while go in. */
   private static void wake(ServerLevel level, Atlas atlas) {
      List<ServerPlayer> real = new ArrayList<>();
      for (ServerPlayer p : level.players()) {
         if (!isGuard(p) && !p.isSpectator()) {
            real.add(p);
         }
      }

      int wake = GuardsConfig.WAKE_DISTANCE.get();
      for (Atlas.Site site : atlas.sites) {
         if (site.tier().pillager) {
            continue;
         }

         boolean near = false;
         for (ServerPlayer p : real) {
            if (Math.hypot(p.getX() - site.x(), p.getZ() - site.z()) <= site.reach() * 0.5 + wake) {
               near = true;
               break;
            }
         }

         Town town = TOWNS.get(site.id());
         if (near) {
            if (town == null) {
               BuildPlan plan = PlanService.planned(site);
               if (plan == null) {
                  continue;
               }

               town = new Town(site, Posts.of(site, plan, GuardsConfig.PER_SETTLEMENT.get()));
               TOWNS.put(site.id(), town);
            }

            town.lastNear = tick;
         }
      }

      for (Iterator<Town> it = TOWNS.values().iterator(); it.hasNext(); ) {
         Town town = it.next();
         if (tick - town.lastNear > LINGER) {
            for (Slot slot : town.slots) {
               if (slot.player != null) {
                  FakeGuards.remove(slot.player);
                  gone(slot, 0L);
               }
            }

            it.remove();
         }
      }
   }

   private static void gone(Slot slot, long respawnAt) {
      if (slot.player != null) {
         GUARDS.remove(slot.player.getUUID());
      }

      slot.player = null;
      slot.target = null;
      slot.respawnAt = respawnAt;
   }

   /** Every guard gone (the server stopping, or guards turned off). */
   static void clear() {
      for (Town town : TOWNS.values()) {
         for (Slot slot : town.slots) {
            if (slot.player != null) {
               FakeGuards.remove(slot.player);
               gone(slot, 0L);
            }
         }
      }

      TOWNS.clear();
   }

   private static boolean spawn(MinecraftServer server, ServerLevel level, Slot slot) {
      Posts.Post post = slot.post;
      int bx = (int)Math.floor(post.x());
      int bz = (int)Math.floor(post.z());
      // (Only where the land is there already: a guard never makes chunks generate by appearing.)
      if (!level.hasChunk(bx >> 4, bz >> 4) || server.getPlayerList().getPlayerByName(slot.name) != null) {
         return false;
      }

      double y = post.y() != Integer.MIN_VALUE ? post.y() : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
      // (Named a guard before it joins: its join line is hidden.)
      NAMES.add(slot.name);
      ServerPlayer p = FakeGuards.spawn(server, level, slot.name, post.x(), y, post.z(), post.yaw());
      if (p == null) {
         slot.respawnAt = tick + 20L * 60L;
         return false;
      }

      GUARDS.add(p.getUUID());
      slot.player = p;
      slot.route = 0;
      slot.pause = 0;
      slot.stuck = 0;
      slot.last = p.position();
      equip(p, slot.town.site);
      return true;
   }

   /** Armour and arms by the settlement's size: chainmail in hamlets and villages, iron in towns, cities and capitals. */
   private static void equip(ServerPlayer p, Atlas.Site site) {
      boolean iron = site.tier().walled();
      p.getInventory().clearContent();
      put(p, EquipmentSlot.HEAD, iron ? Items.IRON_HELMET : Items.CHAINMAIL_HELMET);
      put(p, EquipmentSlot.CHEST, iron ? Items.IRON_CHESTPLATE : Items.CHAINMAIL_CHESTPLATE);
      put(p, EquipmentSlot.LEGS, iron ? Items.IRON_LEGGINGS : Items.CHAINMAIL_LEGGINGS);
      put(p, EquipmentSlot.FEET, iron ? Items.IRON_BOOTS : Items.CHAINMAIL_BOOTS);
      put(p, EquipmentSlot.OFFHAND, Items.SHIELD);
      p.getInventory().setSelectedSlot(0);
      ItemStack sword = new ItemStack(iron ? Items.IRON_SWORD : Items.STONE_SWORD);
      sword.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
      p.getInventory().setItem(0, sword);
   }

   private static void put(ServerPlayer p, EquipmentSlot slot, Item item) {
      ItemStack stack = new ItemStack(item);
      stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
      p.setItemSlot(slot, stack);
   }

   private static void think(ServerLevel level, Slot slot) {
      ServerPlayer p = slot.player;
      EntityPlayerActionPack pack = ((ServerPlayerInterface)p).getActionPack();
      if ((tick + slot.name.hashCode()) % 20 == 0) {
         // Fed, rested (no phantoms) and carrying nothing but its arms (no loot gathered).
         p.getFoodData().setFoodLevel(20);
         p.getFoodData().setSaturation(5.0F);
         p.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
         for (int i = 1; i < p.getInventory().getContainerSize(); i++) {
            if (i < 36) {
               p.getInventory().setItem(i, ItemStack.EMPTY);
            }
         }
      }

      if ((tick + slot.name.hashCode()) % 10 == 0) {
         slot.target = target(level, slot);
      }

      LivingEntity t = slot.target;
      if (t != null && (!t.isAlive() || t.isRemoved() || t.level() != p.level() || home(slot).distanceTo(t.position()) > 40.0)) {
         slot.target = t = null;
      }

      if (t != null) {
         pack.lookAt(t.getEyePosition());
         double d = p.distanceTo(t);
         if (d > 2.5) {
            walk(level, slot, pack, t.getX(), t.getZ(), true, t.position());
         } else {
            pack.setForward(0.0F);
            pack.setSprinting(false);
         }

         // (A hit on the target itself, never Carpet's click, which mines the block a guard looks at when it misses.)
         if (d <= 3.0 && p.getAttackStrengthScale(0.5F) >= 0.95F && p.hasLineOfSight(t)) {
            p.attack(t);
            p.swingAndResetAttackStrength(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
         }

         return;
      }

      Posts.Post post = slot.post;
      double[] dest = post.route().isEmpty() ? new double[]{post.x(), post.y(), post.z()} : post.route().get(slot.route % post.route().size());
      double dx = dest[0] - p.getX();
      double dz = dest[2] - p.getZ();
      if (Math.hypot(dx, dz) > 1.2) {
         if (followPath(level, slot, pack, dest)) {
            return;
         }

         walk(level, slot, pack, dest[0], dest[2], false, null);
         return;
      }

      pack.setForward(0.0F);
      pack.setSprinting(false);
      slot.stuck = 0;
      if (!post.route().isEmpty()) {
         if (slot.pause <= 0) {
            slot.pause = 40 + Math.floorMod(slot.name.hashCode() + slot.route * 31, 80);
         } else if (--slot.pause <= 0) {
            slot.route++;
         }
      } else {
         // At its post: facing out, or at a player standing close.
         ServerPlayer near = level.getNearestPlayer(p, 6.0) instanceof ServerPlayer sp && !isGuard(sp) ? sp : null;
         if (near != null) {
            pack.lookAt(near.getEyePosition());
         } else {
            pack.look(post.yaw(), 0.0F);
         }
      }
   }

   /**
    * Walking the path to `dest`: asked for once (of the helpers or the server, PathService) when the guard sets off; while
    * it is being found, or where there is none, the guard walks straight as before (false).
    */
   private static boolean followPath(ServerLevel level, Slot slot, EntityPlayerActionPack pack, double[] dest) {
      ServerPlayer p = slot.player;
      if (slot.pathFor == null || !java.util.Arrays.equals(slot.pathFor, dest)) {
         slot.pathFor = dest;
         slot.path = List.of();
         slot.step = 0;
         net.minecraft.core.BlockPos start = net.minecraft.core.BlockPos.containing(p.getX(), p.getY() + 0.5, p.getZ());
         int gx = (int)Math.floor(dest[0]);
         int gz = (int)Math.floor(dest[2]);
         if (!level.hasChunk(gx >> 4, gz >> 4) || !com.settlements2.guards.common.GuardPaths.standable(level, start)) {
            return false;
         }

         net.minecraft.core.BlockPos goal = stand(level, gx, gz, dest[1]);
         if (goal == null) {
            return false;
         }

         slot.asking = true;
         ServerPlayer asker = p;
         PathService.find(level, start, goal, path -> {
            // (Still the same guard going the same way: else the answer is for nothing.)
            if (slot.player == asker && java.util.Arrays.equals(slot.pathFor, dest)) {
               slot.path = path;
               slot.step = path.isEmpty() ? 0 : 1;
            }

            slot.asking = false;
         });
      }

      if (slot.path.isEmpty() || slot.step >= slot.path.size()) {
         return false;
      }

      net.minecraft.core.BlockPos next = slot.path.get(slot.step);
      double nx = next.getX() + 0.5;
      double nz = next.getZ() + 0.5;
      if (Math.hypot(nx - p.getX(), nz - p.getZ()) < 0.45 && Math.abs(p.getY() - next.getY()) < 1.2) {
         slot.step++;
         if (slot.step >= slot.path.size()) {
            return false;
         }

         next = slot.path.get(slot.step);
         nx = next.getX() + 0.5;
         nz = next.getZ() + 0.5;
      }

      pack.look(Posts.yaw(nx - p.getX(), nz - p.getZ()), 0.0F);
      pack.setForward(1.0F);
      pack.setSprinting(false);
      if (next.getY() > p.getY() + 0.5 && p.onGround()) {
         pack.start(EntityPlayerActionPack.ActionType.JUMP, EntityPlayerActionPack.Action.once());
      }

      if (tick % 20 == 0) {
         slot.stuck = p.position().distanceToSqr(slot.last) < 0.25 ? slot.stuck + 1 : 0;
         slot.last = p.position();
      }

      if (slot.stuck >= 8) {
         // (Off its path for long: put on the next place of it.)
         slot.stuck = 0;
         p.teleportTo(nx, next.getY(), nz);
      }

      return true;
   }

   /**
    * The nearest place a guard can stand at a post or patrol stop (x, z; at height y, or the ground there): the stop itself
    * may be a lamp post, so the places round it, and a few blocks down from the top, are tried.
    */
   private static net.minecraft.core.BlockPos stand(ServerLevel level, int x, int z, double y) {
      for (int r = 0; r <= 2; r++) {
         for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
               if (Math.max(Math.abs(dx), Math.abs(dz)) != r) {
                  continue;
               }

               int top = y != Integer.MIN_VALUE ? (int)y + 1
                  : level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x + dx, z + dz);
               for (int fy = top; fy >= top - 6; fy--) {
                  net.minecraft.core.BlockPos at = new net.minecraft.core.BlockPos(x + dx, fy, z + dz);
                  if (com.settlements2.guards.common.GuardPaths.standable(level, at)) {
                     return at;
                  }
               }
            }
         }
      }

      return null;
   }

   /** The guard's own place: its post, or where its patrol is going. */
   private static Vec3 home(Slot slot) {
      Posts.Post post = slot.post;
      double[] at = post.route().isEmpty() ? new double[]{post.x(), 0, post.z()} : post.route().get(slot.route % post.route().size());
      return new Vec3(at[0], slot.player.getY(), at[2]);
   }

   /** Walking straight for x, z, jumping what it runs into; stuck for long, it is put there. */
   private static void walk(ServerLevel level, Slot slot, EntityPlayerActionPack pack, double x, double z, boolean sprint, Vec3 chase) {
      ServerPlayer p = slot.player;
      if (chase == null) {
         pack.look(Posts.yaw(x - p.getX(), z - p.getZ()), 0.0F);
      }

      pack.setForward(1.0F);
      pack.setSprinting(sprint);
      if (p.horizontalCollision && p.onGround() || p.isInWater()) {
         pack.start(EntityPlayerActionPack.ActionType.JUMP, EntityPlayerActionPack.Action.once());
      }

      if (tick % 20 == 0) {
         if (p.position().distanceToSqr(slot.last) < 0.25) {
            slot.stuck++;
         } else {
            slot.stuck = 0;
         }

         slot.last = p.position();
      }

      // Stuck for 8 seconds (behind a house, in a hole): a patrol goes on from its next stop, a guard to its post.
      if (slot.stuck >= 8 && chase == null) {
         slot.stuck = 0;
         int bx = (int)Math.floor(x);
         int bz = (int)Math.floor(z);
         if (level.hasChunk(bx >> 4, bz >> 4)) {
            double[] dest = slot.post.route().isEmpty() ? null : slot.post.route().get(slot.route % slot.post.route().size());
            double y = dest != null && dest[1] != Integer.MIN_VALUE ? dest[1]
               : slot.post.route().isEmpty() && slot.post.y() != Integer.MIN_VALUE ? slot.post.y()
               : level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            p.teleportTo(x, y, z);
         }
      } else if (slot.stuck >= 8) {
         // (Chasing and stuck: it gives up the chase.)
         slot.target = null;
         slot.stuck = 0;
      }
   }

   /** What a guard fights: a player its settlement holds a grudge against, else the nearest hostile mob it can see. */
   private static LivingEntity target(ServerLevel level, Slot slot) {
      ServerPlayer p = slot.player;
      int site = slot.town.site.id();
      if (GuardsConfig.FIGHT_PLAYERS.get() && !GRUDGES.isEmpty()) {
         for (ServerPlayer other : level.players()) {
            Map<Integer, Long> g = GRUDGES.get(other.getUUID());
            if (g != null && g.getOrDefault(site, -1L) >= tick && !isGuard(other) && !other.isSpectator() && !other.isCreative()
               && other.distanceTo(p) <= 24.0 && other.isAlive()) {
               return other;
            }
         }
      }

      if (slot.target != null && slot.target.isAlive() && p.distanceTo(slot.target) <= 20.0) {
         return slot.target;
      }

      if (!GuardsConfig.FIGHT_MOBS.get()) {
         return null;
      }

      LivingEntity best = null;
      double bestD = Double.MAX_VALUE;
      for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(p.blockPosition()).inflate(16.0, 6.0, 16.0),
         e -> e instanceof Enemy && e.isAlive() && !(e instanceof ServerPlayer))) {
         double d = e.distanceToSqr(p);
         if (d < bestD && p.hasLineOfSight(e)) {
            bestD = d;
            best = e;
         }
      }

      return best;
   }

   /**
    * A player hurt a guard, a villager or an iron golem: the settlements whose land it happened on (or near) hold a
    * grudge against them, and its guards near come for them.
    */
   static void offended(ServerPlayer attacker, LivingEntity victim) {
      if (!GuardsConfig.FIGHT_PLAYERS.get() || isGuard(attacker) || attacker.isCreative() || attacker.isSpectator()) {
         return;
      }

      long until = tick + GuardsConfig.GRUDGE_SECONDS.get() * 20L;
      for (Town town : TOWNS.values()) {
         if (Math.hypot(victim.getX() - town.site.x(), victim.getZ() - town.site.z()) <= town.site.reach() * 0.5 + 32.0) {
            GRUDGES.computeIfAbsent(attacker.getUUID(), k -> new ConcurrentHashMap<>()).put(town.site.id(), until);
         }
      }
   }

   /** A guard hurt by a mob fights back at once. */
   static void hurtBy(ServerPlayer guard, LivingEntity attacker) {
      for (Town town : TOWNS.values()) {
         for (Slot slot : town.slots) {
            if (slot.player == guard && GuardsConfig.FIGHT_MOBS.get()) {
               slot.target = attacker;
            }
         }
      }
   }

   /**
    * The path search and its checker tried on every guard out: a path found to where it is going must check as valid;
    * the same path with one place moved, cut short or not from the guard must not (what a spoofed helper might send).
    */
   static String selftest(ServerLevel level) {
      int found = 0;
      int valid = 0;
      int caught = 0;
      int tampered = 0;
      StringBuilder why = new StringBuilder();
      for (Town town : TOWNS.values()) {
         for (Slot slot : town.slots) {
            ServerPlayer p = slot.player;
            if (p == null) {
               continue;
            }

            Posts.Post post = slot.post;
            double[] dest = post.route().isEmpty() ? new double[]{post.x(), post.y(), post.z()} : post.route().get((slot.route + 1) % post.route().size());
            int gx = (int)Math.floor(dest[0]);
            int gz = (int)Math.floor(dest[2]);
            if (!level.hasChunk(gx >> 4, gz >> 4)) {
               continue;
            }

            net.minecraft.core.BlockPos start = net.minecraft.core.BlockPos.containing(p.getX(), p.getY() + 0.5, p.getZ());
            net.minecraft.core.BlockPos goal = stand(level, gx, gz, dest[1]);
            if (goal == null) {
               why.append(" [").append(slot.name).append(": no place to stand at ").append(gx).append(", ").append(gz).append("]");
               continue;
            }
            List<net.minecraft.core.BlockPos> path = com.settlements2.guards.common.GuardPaths.find(level, start, goal, com.settlements2.guards.common.GuardPaths.MAX_NODES);
            if (path.size() < 3) {
               why.append(" [").append(slot.name).append(": from ").append(start.toShortString()).append(com.settlements2.guards.common.GuardPaths.standable(level, start) ? "" : " (not standable: " + level.getBlockState(start.below()) + " / "
                     + level.getBlockState(start) + " / " + level.getBlockState(start.above()) + ", guard at y " + String.format("%.2f", p.getY()) + ")")
                  .append(" to ").append(goal.toShortString()).append(", ").append(path.size()).append(" places]");
               continue;
            }

            found++;
            java.util.function.Predicate<net.minecraft.core.BlockPos> loaded = b -> level.hasChunk(b.getX() >> 4, b.getZ() >> 4);
            if (com.settlements2.guards.common.GuardPaths.check(level, loaded, start, goal, path) == com.settlements2.guards.common.GuardPaths.Check.VALID) {
               valid++;
            }

            List<List<net.minecraft.core.BlockPos>> bad = new ArrayList<>();
            List<net.minecraft.core.BlockPos> moved = new ArrayList<>(path);
            moved.set(path.size() / 2, path.get(path.size() / 2).above(6));
            bad.add(moved);
            bad.add(path.subList(0, path.size() / 2));
            List<net.minecraft.core.BlockPos> elsewhere = new ArrayList<>(path);
            elsewhere.set(0, start.offset(3, 0, 3));
            bad.add(elsewhere);
            List<net.minecraft.core.BlockPos> jump = new ArrayList<>(path);
            jump.remove(path.size() / 2);
            jump.remove(path.size() / 2);
            bad.add(jump);
            for (List<net.minecraft.core.BlockPos> b : bad) {
               tampered++;
               if (com.settlements2.guards.common.GuardPaths.check(level, loaded, start, goal, b) != com.settlements2.guards.common.GuardPaths.Check.VALID) {
                  caught++;
               }
            }
         }
      }

      return "path selftest: " + found + " paths found, " + valid + " checked valid; " + caught + " of " + tampered + " tampered paths rejected" + why;
   }

   static String status() {
      StringBuilder b = new StringBuilder();
      b.append(GUARDS.size()).append(" guards out in ").append(TOWNS.size()).append(" settlements; ").append(PathService.status());
      for (Town town : TOWNS.values()) {
         int out = 0;
         for (Slot slot : town.slots) {
            out += slot.player != null ? 1 : 0;
         }

         b.append("\n  ").append(town.site.tier().id).append(" #").append(town.site.id()).append(" at ").append((int)town.site.x()).append(", ")
            .append((int)town.site.z()).append(": ").append(out).append(" of ").append(town.slots.size());
         for (Slot slot : town.slots) {
            if (slot.player != null) {
               b.append("\n    ").append(slot.name).append(' ').append(slot.post.kind()).append(" at ").append(slot.player.blockPosition().toShortString())
                  .append(slot.target != null ? ", fighting " + slot.target.getName().getString() + " " + String.format("%.1f", slot.player.distanceTo(slot.target))
                     + " strength " + String.format("%.2f", slot.player.getAttackStrengthScale(0.5F)) : "");
            }
         }
      }

      return b.toString();
   }
}
