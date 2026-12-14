/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.mixin;

import com.settlements2.world.Decoration;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * No ravines or carved caves through a settlement (user, 2026-10-13: "ravines still cut through settlements"; 1.0
 * filled them): a chunk on a settlement's ground is not carved. The planner reads the land from the world's noise and
 * never sees the carvers, so a ravine used to open under streets and walls.
 */
@Mixin(NoiseBasedChunkGenerator.class)
public abstract class CarverMixin {
   //? if >=26.4 {
   /*@Inject(method = "generateCarvingMask", at = @At("HEAD"), cancellable = true)
   private void settlements2$noRavines(ChunkAccess chunk, net.minecraft.world.level.levelgen.blending.Blender blender, RandomState random,
      @org.jspecify.annotations.Nullable WorldGenRegion level, net.minecraft.world.level.biome.NoiseBiomeResolver biomes, net.minecraft.world.level.LevelHeightAccessor height,
      net.minecraft.world.level.levelgen.VerticalAnchor.Context anchors, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.world.level.chunk.CarvingMask> cir) {
      if (level != null && Decoration.uncarved(level, chunk)) {
         cir.setReturnValue(null);
      }
   }
   *///?} else if >=26.3 {
   @Inject(method = "generateCarvers", at = @At("HEAD"), cancellable = true)
   private void settlements2$noRavines(ChunkAccess chunk, net.minecraft.world.level.levelgen.blending.Blender blender,
      net.minecraft.world.level.levelgen.NoiseChunk noiseChunk, RandomState random, BiomeManager biomeManager, @org.jspecify.annotations.Nullable WorldGenRegion level,
      net.minecraft.world.level.levelgen.material.rule.MaterialRule materialRule, CallbackInfo ci) {
      if (level != null && Decoration.uncarved(level, chunk)) {
         ci.cancel();
      }
   }
   //?} else {
   /*@Inject(method = "applyCarvers", at = @At("HEAD"), cancellable = true)
   private void settlements2$noRavines(WorldGenRegion level, long seed, RandomState random, BiomeManager biomeManager,
      net.minecraft.world.level.StructureManager structures, ChunkAccess chunk, CallbackInfo ci) {
      if (level != null && Decoration.uncarved(level, chunk)) {
         ci.cancel();
      }
   }
   *///?}
}
