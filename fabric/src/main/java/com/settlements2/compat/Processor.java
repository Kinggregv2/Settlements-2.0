/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * A structure processor set by the mod at placing only, never written out (its type is NOP). 26.2 made processors an
 * interface and passes the block's own place in the template instead of its original info; the mod's processors
 * override the 26.2 form, processBlock(level, offset, pos, ownPos, info, settings).
 */
//? if >=26.2 {
public abstract class Processor implements StructureProcessor {
   @Override
   public com.mojang.serialization.MapCodec<? extends StructureProcessor> codec() {
      return net.minecraft.world.level.levelgen.structure.templatesystem.NopProcessor.MAP_CODEC;
   }

   @Override
   public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos, BlockPos ownPos,
      StructureTemplate.StructureBlockInfo info, StructurePlaceSettings settings) {
      return info;
   }
}
//?} else {
/*public abstract class Processor extends StructureProcessor {
   @Override
   protected net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType<?> getType() {
      return net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorType.NOP;
   }

   @Override
   public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos,
      StructureTemplate.StructureBlockInfo original, StructureTemplate.StructureBlockInfo info, StructurePlaceSettings settings) {
      return this.processBlock(level, offset, pos, original.pos(), info, settings);
   }

   public StructureTemplate.StructureBlockInfo processBlock(LevelReader level, BlockPos offset, BlockPos pos, BlockPos ownPos,
      StructureTemplate.StructureBlockInfo info, StructurePlaceSettings settings) {
      return info;
   }
}
*///?}
