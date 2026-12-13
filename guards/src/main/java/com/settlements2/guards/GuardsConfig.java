/*
 * Settlements 2.0: Guards - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards;

import com.settlements2.config.ModConfigSpec;

/** The guards' settings (config/settlements2_guards-common.toml). */
public final class GuardsConfig {
   public static final ModConfigSpec SPEC;
   public static final ModConfigSpec.BooleanValue ENABLED;
   public static final ModConfigSpec.IntValue MAX_GUARDS;
   public static final ModConfigSpec.IntValue PER_SETTLEMENT;
   public static final ModConfigSpec.IntValue WAKE_DISTANCE;
   public static final ModConfigSpec.IntValue RESPAWN_SECONDS;
   public static final ModConfigSpec.BooleanValue GATES;
   public static final ModConfigSpec.BooleanValue STREETS;
   public static final ModConfigSpec.BooleanValue WALLS;
   public static final ModConfigSpec.BooleanValue FIGHT_MOBS;
   public static final ModConfigSpec.BooleanValue FIGHT_PLAYERS;
   public static final ModConfigSpec.IntValue GRUDGE_SECONDS;
   public static final ModConfigSpec.BooleanValue HIDE_MESSAGES;
   public static final ModConfigSpec.BooleanValue HELPERS;

   static {
      ModConfigSpec.Builder b = new ModConfigSpec.Builder();
      ENABLED = b.comment("Guards in the settlements (as Carpet fake players).").define("enabled", true);
      MAX_GUARDS = b.comment("Guards in the whole world at once. Each is a fake player: it costs about what a real player does.")
         .defineInRange("maxGuards", 24, 0, 200);
      PER_SETTLEMENT = b.comment("Guards in one settlement at most (capitals and cities have the most, hamlets one).")
         .defineInRange("perSettlement", 8, 1, 40);
      WAKE_DISTANCE = b.comment("A settlement's guards come out when a player is within this many blocks of its edge, and go",
         "when none has been for a while.").defineInRange("wakeDistance", 64, 16, 512);
      RESPAWN_SECONDS = b.comment("A guard killed is replaced after this many seconds.").defineInRange("respawnSeconds", 120, 5, 3600);
      GATES = b.comment("Guards standing at the town gates.").define("gates", true);
      STREETS = b.comment("Guards patrolling the streets.").define("streets", true);
      WALLS = b.comment("Guards patrolling the town walls.").define("walls", true);
      FIGHT_MOBS = b.comment("Guards attack hostile mobs near them.").define("fightMobs", true);
      FIGHT_PLAYERS = b.comment("Guards turn on a player who hurts a guard, a villager or an iron golem.").define("fightPlayers", true);
      GRUDGE_SECONDS = b.comment("How long a settlement's guards stay after such a player.").defineInRange("grudgeSeconds", 300, 10, 36000);
      HIDE_MESSAGES = b.comment("No chat lines for guards joining, leaving, dying or making advancements.").define("hideMessages", true);
      HELPERS = b.comment("Ask players who have Settlements 2.0: Guard Helper installed to find the guards' paths (each answer is checked",
         "in full by the server; a helper answering wrong three times in ten minutes is blacklisted). Off: the server finds them all.")
         .define("helpers", true);
      SPEC = b.build();
   }

   private GuardsConfig() {
   }
}
