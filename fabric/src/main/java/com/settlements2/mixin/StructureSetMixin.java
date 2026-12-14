/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.mixin;

import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Mixin;

/**
 * No vanilla villages on a settlement's ground, nor where the user turned them off (see VillageFilter): from 26.4 a
 * structure start is tried in StructureSet (before, in ChunkGeneratorMixin).
 */
@Mixin(StructureSet.class)
public abstract class StructureSetMixin {
   //? if >=26.4 {
   /*@org.spongepowered.asm.mixin.injection.Inject(method = "tryGenerateStructure", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), cancellable = true)
   private static void settlements2$noVillages(net.minecraft.core.Holder<net.minecraft.world.level.levelgen.structure.Structure> structure,
      net.minecraft.world.level.chunk.ChunkGenerator generator, net.minecraft.core.HolderGetter.Provider registries, net.minecraft.world.level.levelgen.RandomState random,
      net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates, long seed, net.minecraft.world.level.ChunkPos chunkPos,
      net.minecraft.world.level.LevelHeightAccessor heightAccessor, net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,
      net.minecraft.world.level.biome.Climate.Sampler sampler,
      org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.world.level.levelgen.structure.StructureStart> cir) {
      if (com.settlements2.world.VillageFilter.suppressed(structure) || com.settlements2.world.VillageFilter.onSettlement(structure, generator, chunkPos)) {
         cir.setReturnValue(null);
      }
   }
   *///?}
}
