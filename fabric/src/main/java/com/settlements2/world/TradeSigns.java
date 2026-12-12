/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.world;

import com.settlements2.core.world.Houses;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * A ChatGPT trade template's sign says whether it is a shop or a workshop (the user's 0y.45, 2026-11-02: "let people
 * know which is workshop and shop on signboards"): a sign whose first line is a trade (Houses.tradeKind) gets "Shop" or
 * "Workshop" in its first empty line, and "MAP_SHOP" reads "MAP SHOP".
 */
final class TradeSigns implements StructureProcessor {
   static final TradeSigns INSTANCE = new TradeSigns();
   private static final Pattern TEXT = Pattern.compile("\"text\":\"([^\"]*)\"");

   private TradeSigns() {
   }

   /** A sign line's plain text (its JSON's text, or the line as it is). */
   private static String text(String line) {
      Matcher m = TEXT.matcher(line);
      return m.find() ? m.group(1) : line.replace("\"", "");
   }

   /** A plain line as a sign's JSON text. */
   private static StringTag line(String text) {
      return StringTag.valueOf("{\"text\":\"" + text + "\"}");
   }

   /** A sign's side (`front_text` or `back_text`) with its trade's kind added, or null where it names no trade. */
   static CompoundTag marked(CompoundTag side) {
      ListTag messages = side.getListOrEmpty("messages");
      if (messages.size() < 2) {
         return null;
      }

      String first = text(messages.getStringOr(0, ""));
      String kind = Houses.tradeKind(first);
      if (kind == null) {
         return null;
      }

      ListTag out = messages.copy();
      out.set(0, line(first.replace('_', ' ')));
      for (int i = 1; i < out.size(); i++) {
         if (text(out.getStringOr(i, "")).isBlank()) {
            out.set(i, line(kind));
            break;
         }
      }

      CompoundTag copy = side.copy();
      copy.put("messages", out);
      return copy;
   }

   @Override
   public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos, BlockPos ownPos,
      StructureTemplate.StructureBlockInfo placed, StructurePlaceSettings settings) {
      if (placed == null || placed.nbt() == null || !placed.nbt().getCompound("front_text").isPresent()) {
         return placed;
      }

      CompoundTag front = marked(placed.nbt().getCompoundOrEmpty("front_text"));
      if (front == null) {
         return placed;
      }

      CompoundTag nbt = placed.nbt().copy();
      nbt.put("front_text", front);
      return new StructureTemplate.StructureBlockInfo(placed.pos(), placed.state(), nbt);
   }

   @Override
   public com.mojang.serialization.MapCodec<? extends StructureProcessor> codec() {
      // (Never written out: set by the mod at placing only.)
      return net.minecraft.world.level.levelgen.structure.templatesystem.NopProcessor.MAP_CODEC;
   }
}
