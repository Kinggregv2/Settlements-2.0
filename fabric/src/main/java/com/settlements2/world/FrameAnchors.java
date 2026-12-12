/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * A prebuilt template's item frames hung on the blocks they were made on, turned with it (ChatGPT's generic item-frame
 * anchor helper, delivered as `MineItemFrameProcessor` with the mine entrances; the fish markets need it too): in 1.21.1
 * a placed frame keeps the anchor (TileX, TileY, TileZ) saved in the template, not the turned one, so it hangs in the
 * wrong place. Its anchor set to the transformed block. A painting too (the castle NBT round trip, 2026-11-05): placed
 * by its middle, which lies on a block's edge where it is an even number of blocks wide or high, it hung a block off;
 * set from its anchor's middle, it hangs where it was made. Placement only: never saved in a datapack (its type is NOP).
 * Since 26.1 the game moves a hanging entity's block_pos with the template itself, so this does nothing any more.
 */
final class FrameAnchors implements StructureProcessor {
   static final FrameAnchors INSTANCE = new FrameAnchors();

   private FrameAnchors() {
   }

   @Override
   public com.mojang.serialization.MapCodec<? extends StructureProcessor> codec() {
      return net.minecraft.world.level.levelgen.structure.templatesystem.NopProcessor.MAP_CODEC;
   }
}
