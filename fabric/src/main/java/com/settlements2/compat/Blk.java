/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.compat;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Blocks and items whose names differ by version (26.2 groups the colours and the copper ages). */
public final class Blk {
   private Blk() {
   }

   //? if >=26.2 {
   public static final Block WHITE_WOOL = Blocks.WOOL.white();
   public static final Block RED_WOOL = Blocks.WOOL.red();
   public static final Block GRAY_WOOL = Blocks.WOOL.gray();
   public static final Block CYAN_WOOL = Blocks.WOOL.cyan();
   public static final Block BLACK_WOOL = Blocks.WOOL.black();
   public static final Block WHITE_CARPET = Blocks.CARPET.white();
   public static final Block WHITE_BED = Blocks.BED.white();
   public static final Block WHITE_BANNER = Blocks.BANNER.white();
   public static final Block WHITE_WALL_BANNER = Blocks.WALL_BANNER.white();
   public static final Block RED_WALL_BANNER = Blocks.WALL_BANNER.red();
   public static final Block WAXED_LIGHTNING_ROD = Blocks.LIGHTNING_ROD.waxed().unaffected();
   public static final Block WAXED_CUT_COPPER = Blocks.CUT_COPPER.waxed().unaffected();
   public static final Block WAXED_WEATHERED_CUT_COPPER = Blocks.CUT_COPPER.waxed().weathered();
   public static final Block WAXED_OXIDIZED_CUT_COPPER = Blocks.CUT_COPPER.waxed().oxidized();
   public static final Block WAXED_CUT_COPPER_SLAB = Blocks.CUT_COPPER_SLAB.waxed().unaffected();
   public static final Block WAXED_WEATHERED_CUT_COPPER_SLAB = Blocks.CUT_COPPER_SLAB.waxed().weathered();
   public static final Block WAXED_OXIDIZED_CUT_COPPER_SLAB = Blocks.CUT_COPPER_SLAB.waxed().oxidized();
   public static final Block WAXED_CUT_COPPER_STAIRS = Blocks.CUT_COPPER_STAIRS.waxed().unaffected();
   public static final Block WAXED_WEATHERED_CUT_COPPER_STAIRS = Blocks.CUT_COPPER_STAIRS.waxed().weathered();
   public static final Block WAXED_OXIDIZED_CUT_COPPER_STAIRS = Blocks.CUT_COPPER_STAIRS.waxed().oxidized();
   public static final Item WHITE_WOOL_ITEM = Items.WOOL.white();
   public static final Item WHITE_BANNER_ITEM = Items.BANNER.white();
   public static final Item COPPER_BLOCK_ITEM = Items.COPPER_BLOCK.weathering().unaffected();

   public static Block banner(DyeColor colour) {
      return Blocks.BANNER.pick(colour);
   }
   //?} else {
   /*public static final Block WHITE_WOOL = Blocks.WHITE_WOOL;
   public static final Block RED_WOOL = Blocks.RED_WOOL;
   public static final Block GRAY_WOOL = Blocks.GRAY_WOOL;
   public static final Block CYAN_WOOL = Blocks.CYAN_WOOL;
   public static final Block BLACK_WOOL = Blocks.BLACK_WOOL;
   public static final Block WHITE_CARPET = Blocks.WHITE_CARPET;
   public static final Block WHITE_BED = Blocks.WHITE_BED;
   public static final Block WHITE_BANNER = Blocks.WHITE_BANNER;
   public static final Block WHITE_WALL_BANNER = Blocks.WHITE_WALL_BANNER;
   public static final Block RED_WALL_BANNER = Blocks.RED_WALL_BANNER;
   public static final Block WAXED_LIGHTNING_ROD = Blocks.WAXED_LIGHTNING_ROD;
   public static final Block WAXED_CUT_COPPER = Blocks.WAXED_CUT_COPPER;
   public static final Block WAXED_WEATHERED_CUT_COPPER = Blocks.WAXED_WEATHERED_CUT_COPPER;
   public static final Block WAXED_OXIDIZED_CUT_COPPER = Blocks.WAXED_OXIDIZED_CUT_COPPER;
   public static final Block WAXED_CUT_COPPER_SLAB = Blocks.WAXED_CUT_COPPER_SLAB;
   public static final Block WAXED_WEATHERED_CUT_COPPER_SLAB = Blocks.WAXED_WEATHERED_CUT_COPPER_SLAB;
   public static final Block WAXED_OXIDIZED_CUT_COPPER_SLAB = Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB;
   public static final Block WAXED_CUT_COPPER_STAIRS = Blocks.WAXED_CUT_COPPER_STAIRS;
   public static final Block WAXED_WEATHERED_CUT_COPPER_STAIRS = Blocks.WAXED_WEATHERED_CUT_COPPER_STAIRS;
   public static final Block WAXED_OXIDIZED_CUT_COPPER_STAIRS = Blocks.WAXED_OXIDIZED_CUT_COPPER_STAIRS;
   public static final Item WHITE_WOOL_ITEM = Items.WHITE_WOOL;
   public static final Item WHITE_BANNER_ITEM = Items.WHITE_BANNER;
   public static final Item COPPER_BLOCK_ITEM = Items.COPPER_BLOCK;

   public static Block banner(DyeColor colour) {
      return switch (colour) {
         case WHITE -> Blocks.WHITE_BANNER;
         case ORANGE -> Blocks.ORANGE_BANNER;
         case MAGENTA -> Blocks.MAGENTA_BANNER;
         case LIGHT_BLUE -> Blocks.LIGHT_BLUE_BANNER;
         case YELLOW -> Blocks.YELLOW_BANNER;
         case LIME -> Blocks.LIME_BANNER;
         case PINK -> Blocks.PINK_BANNER;
         case GRAY -> Blocks.GRAY_BANNER;
         case LIGHT_GRAY -> Blocks.LIGHT_GRAY_BANNER;
         case CYAN -> Blocks.CYAN_BANNER;
         case PURPLE -> Blocks.PURPLE_BANNER;
         case BLUE -> Blocks.BLUE_BANNER;
         case BROWN -> Blocks.BROWN_BANNER;
         case GREEN -> Blocks.GREEN_BANNER;
         case RED -> Blocks.RED_BANNER;
         case BLACK -> Blocks.BLACK_BANNER;
      };
   }
   *///?}
}
