/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.compat;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;

/**
 * The world's noise read a point at a time (the planner reads the land without generating chunks; NoiseTerrain). 26.3
 * rebuilt the density functions (samplers bound to a context, cell interpolation as a function to strip); before, the
 * router's functions are computed at a single point directly.
 */
public final class Noise {
   private Noise() {
   }

   /** A density function bound to the world's noises, read at a block. */
   public interface Point {
      double at(int x, int y, int z);
   }

   /** The world's climate sampler, for reading biomes at single places. */
   public static Climate.Sampler climate(RandomState random) {
      //? if >=26.3 {
      return random.createClimateSampler(net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED);
      //?} else {
      /*return random.sampler();
      *///?}
   }

   /** The biome at a quart position. */
   public static Holder<Biome> biome(BiomeSource source, Climate.Sampler climate, int qx, int qy, int qz) {
      //? if >=26.3 {
      return source.createResolver(climate).getNoiseBiome(qx, qy, qz);
      //?} else {
      /*return source.getNoiseBiome(qx, qy, qz, climate);
      *///?}
   }

   /** The router's preliminary surface: a height, read at x, z. */
   public static Point surface(RandomState random) {
      //? if >=26.3 {
      return point(random, router(random).chunkSurfaceLevel());
      //?} else {
      /*return point(router(random).preliminarySurfaceLevel());
      *///?}
   }

   /** The router's final density: solid above 0. */
   public static Point finalDensity(RandomState random) {
      //? if >=26.3 {
      return point(random, router(random).finalDensity());
      //?} else {
      /*return point(router(random).finalDensity());
      *///?}
   }

   private static NoiseRouter router(RandomState random) {
      return ((com.settlements2.mixin.RandomStateAccessor)(Object)random).settlements2$router();
   }

   //? if >=26.3 {
   private static final net.minecraft.world.level.levelgen.densityfunction.SamplerContext POINT =
      net.minecraft.world.level.levelgen.densityfunction.SamplerContext.EMPTY_UNCACHED;

   private static Point point(RandomState random, net.minecraft.world.level.levelgen.densityfunction.DensityFunction f) {
      // (Read a point at a time, without the generator's cell interpolation, which samples a whole cell for each point.)
      var sampler = random.getSampler(pointwise(f));
      return (x, y, z) -> sampler.sampleValue(POINT, x, y, z);
   }

   /** A density function without its cell interpolation (and its references inlined), for reading single points. */
   private static net.minecraft.world.level.levelgen.densityfunction.DensityFunction pointwise(net.minecraft.world.level.levelgen.densityfunction.DensityFunction f) {
      net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule rule = new net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule() {
         @Override
         public net.minecraft.world.level.levelgen.densityfunction.DensityFunction rewrite(net.minecraft.world.level.levelgen.densityfunction.DensityFunction function) {
            function = net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule.INLINE_REFERENCE.rewrite(function);
            for (var input = uninterpolated(function); input != null; input = uninterpolated(function)) {
               function = net.minecraft.world.level.levelgen.densityfunction.DfRewriteRule.INLINE_REFERENCE.rewrite((net.minecraft.world.level.levelgen.densityfunction.DensityFunction)input);
            }

            return function.rewriteChildren(this);
         }
      };
      try {
         return rule.rewrite(f);
      } catch (RuntimeException e) {
         com.settlements2.Settlements2.LOGGER.warn("Settlements 2: the land is read through the generator's interpolation ({})", e.toString());
         return f;
      }
   }

   //?} else {
   /*private static Point point(net.minecraft.world.level.levelgen.DensityFunction f) {
      // (The router's cell interpolations compute their input directly at a single point.)
      return (x, y, z) -> f.compute(new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(x, y, z));
   }
   *///?}

   /** The function a cell interpolation wraps (26.3 on), or null if the function isn't one. */
   private static Object uninterpolated(Object function) {
      //? if >=26.4 {
      /*return function instanceof net.minecraft.world.level.levelgen.densityfunction.op.upscale.UpscaleFunction u ? u.input() : null;
      *///?} else if >=26.3 {
      return function instanceof net.minecraft.world.level.levelgen.densityfunction.op.InterpolatedFunction i ? i.input() : null;
      //?} else {
      /*return null;
      *///?}
   }

   /** Where the generator puts the world's spawn (Free TerraForged's own spawn where it generates the world). */
   public static net.minecraft.core.BlockPos origin(net.minecraft.world.level.chunk.ChunkGenerator generator, RandomState random) {
      //? if >=26.3 {
      return generator.getOrigin(random).getMiddleBlockPosition(0);
      //?} else {
      /*return random.sampler().findSpawnPosition();
      *///?}
   }
}
