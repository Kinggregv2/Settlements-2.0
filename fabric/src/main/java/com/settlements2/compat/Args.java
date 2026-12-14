/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.compat;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;

/** Command arguments: from 26.4 the game only takes its own argument types (Brigadier's are refused). */
public final class Args {
   private Args() {
   }

   public static ArgumentType<Integer> integer(int min, int max) {
      //? if >=26.4 {
      /*return net.minecraft.commands.arguments.IntegerArgument.integer(min, max);
      *///?} else {
      return com.mojang.brigadier.arguments.IntegerArgumentType.integer(min, max);
      //?}
   }

   public static int getInteger(CommandContext<?> ctx, String name) {
      //? if >=26.4 {
      /*return net.minecraft.commands.arguments.IntegerArgument.getInteger(ctx, name);
      *///?} else {
      return com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, name);
      //?}
   }

   public static ArgumentType<String> word() {
      //? if >=26.4 {
      /*return net.minecraft.commands.arguments.StringArgument.word();
      *///?} else {
      return com.mojang.brigadier.arguments.StringArgumentType.word();
      //?}
   }

   public static String getString(CommandContext<?> ctx, String name) {
      //? if >=26.4 {
      /*return net.minecraft.commands.arguments.StringArgument.getString(ctx, name);
      *///?} else {
      return com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, name);
      //?}
   }
}
