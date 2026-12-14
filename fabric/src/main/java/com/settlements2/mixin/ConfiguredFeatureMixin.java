/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.mixin;

import com.settlements2.world.Decoration;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Trees, plants, lakes and the like are not placed on a settlement's ground (see {@link Decoration}). Since 26.1 every
 * kind of feature is its own record with its own place method: each of the game's is hooked.
 */
//? if >=26.3 {
@Mixin({
   BambooFeature.class, BlockBlobFeature.class, BlockColumnFeature.class, BlockPileFeature.class, BlueIceFeature.class,
   BonusChestFeature.class, ChorusPlantFeature.class, CoralClawFeature.class, CoralTreeFeature.class,
   DeltaFeature.class, DiskFeature.class, EndGatewayFeature.class, EndIslandFeature.class, EndPlatformFeature.class,
   EndPodiumFeature.class, EndSpikeFeature.class, FallenTreeFeature.class, FillLayerFeature.class, FossilFeature.class,
   GeodeFeature.class, HugeFungusFeature.class, IcebergFeature.class, LakeFeature.class,
   //? if <26.4 {
   LargeDripstoneFeature.class,
   //?}
   MonsterRoomFeature.class, MultifaceGrowthFeature.class, NoOpFeature.class, OreFeature.class, OverlayFeature.class,
   ProjectedRandomPatchySquare.class, RandomBooleanSelectorFeature.class, RandomNeighborSpreadFeature.class,
   RandomSelectorFeature.class, ReplaceBlobsFeature.class, ReplaceBlockFeature.class, RootSystemFeature.class,
   ScatteredOreFeature.class, SculkPatchFeature.class, SequenceFeature.class, SimpleBlockFeature.class,
   SimpleRandomSelectorFeature.class, SingleBlockPillarFeature.class, SnowAndFreezeFeature.class,
   SpeleothemClusterFeature.class, SpeleothemFeature.class, SpikeFeature.class, SpringFeature.class,
   SteppedColumnClusterFeature.class, TemplateFeature.class, TreeFeature.class, UnderwaterMagmaFeature.class,
   VegetationPatchFeature.class, VinesFeature.class, VoidStartPlatformFeature.class,
   WeightedRandomSelectorFeature.class
})
//?} else {
/*@Mixin(ConfiguredFeature.class)
*///?}
public abstract class ConfiguredFeatureMixin {
   @Inject(method = "place", at = @At("HEAD"), cancellable = true)
   private void settlements2$leaveOut(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
      Object self = this;
      if (Decoration.blocked(pos, com.settlements2.compat.Feat.kind(self)) || Decoration.fell(level, self, random, pos)) {
         cir.setReturnValue(false);
      }
   }
}
