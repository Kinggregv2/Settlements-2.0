/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.world;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Settlements are built of vanilla blocks only: whatever other mods add to the game (their woods, trees, signs), none of
 * their blocks is placed by Settlements 2.
 */
public final class Vanilla {
   private Vanilla() {
   }

   /** Whether a block is the game's own (the minecraft namespace). */
   public static boolean is(Block block) {
      return "minecraft".equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace());
   }

   public static boolean is(BlockState state) {
      return is(state.getBlock());
   }

   /** `state` if it is vanilla, else `fallback`. */
   public static BlockState or(BlockState state, BlockState fallback) {
      return state == null || is(state) ? state : fallback;
   }
}
