/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.compat;

import com.settlements2.mixin.TreeFeatureInvoker;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * The world's features across versions. From 26.3 a feature is itself configured (Registries.FEATURE, a TreeFeature is
 * a tree with its trunk and leaves) and its kind is its codec; before, a ConfiguredFeature held the kind (a Feature) and
 * its configuration. A configured feature is passed around as Object, its kind as Object (compared by identity).
 */
public final class Feat {
   private Feat() {
   }

   private static volatile Set<Object> growing;
   private static volatile Set<Object> planting;

   /** The configured feature registered as `id` (minecraft:oak and the like). */
   public static ResourceKey<?> key(Identifier id) {
      //? if >=26.3 {
      return ResourceKey.create(Registries.FEATURE, id);
      //?} else {
      /*return ResourceKey.create(Registries.CONFIGURED_FEATURE, id);
      *///?}
   }

   /** The configured feature of a key from key() or TreeFeatures, or null. */
   @SuppressWarnings({"unchecked", "rawtypes"})
   public static Object configured(WorldGenLevel level, ResourceKey<?> key) {
      //? if >=26.3 {
      return level.registryAccess().lookupOrThrow(Registries.FEATURE).getOptional((ResourceKey)key).orElse(null);
      //?} else {
      /*return level.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE).getOptional((ResourceKey)key).orElse(null);
      *///?}
   }

   /** The configured features a placed feature places, nested selectors included. */
   public static Stream<Object> features(PlacedFeature placed) {
      //? if >=26.1 {
      return placed.getFeatures().map(h -> (Object)h.value());
      //?} else {
      /*return placed.getFeatures().map(f -> (Object)f);
      *///?}
   }

   /** The kind of a configured feature. */
   public static Object kind(Object configured) {
      //? if >=26.3 {
      return ((net.minecraft.world.level.levelgen.feature.Feature)configured).codec();
      //?} else {
      /*return ((net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>)configured).feature();
      *///?}
   }

   /** The kind of what a placed feature places. */
   public static Object kind(PlacedFeature placed) {
      return kind(placed.feature().value());
   }

   public static boolean isTree(Object configured) {
      //? if >=26.3 {
      return configured instanceof net.minecraft.world.level.levelgen.feature.TreeFeature;
      //?} else {
      /*return configured instanceof net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?> f
         && f.config() instanceof net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
      *///?}
   }

   /** Whether a kind is a tree's (not a huge mushroom's). */
   public static boolean treeKind(Object kind) {
      //? if >=26.3 {
      return kind == net.minecraft.world.level.levelgen.feature.TreeFeature.CODEC;
      //?} else {
      /*return kind == net.minecraft.world.level.levelgen.feature.Feature.TREE;
      *///?}
   }

   /** The kinds that grow trees and huge mushrooms (Free TerraForged's templates and bushes too). */
   public static Set<Object> growing() {
      Set<Object> set = growing;
      if (set == null) {
         set = Collections.newSetFromMap(new IdentityHashMap<>());
         //? if >=26.3 {
         set.add(net.minecraft.world.level.levelgen.feature.TreeFeature.CODEC);
         set.add(net.minecraft.world.level.levelgen.feature.HugeRedMushroomFeature.CODEC);
         set.add(net.minecraft.world.level.levelgen.feature.HugeBrownMushroomFeature.CODEC);
         set.add(net.minecraft.world.level.levelgen.feature.BambooFeature.CODEC);
         //?} else {
         /*set.add(net.minecraft.world.level.levelgen.feature.Feature.TREE);
         set.add(net.minecraft.world.level.levelgen.feature.Feature.HUGE_RED_MUSHROOM);
         set.add(net.minecraft.world.level.levelgen.feature.Feature.HUGE_BROWN_MUSHROOM);
         set.add(net.minecraft.world.level.levelgen.feature.Feature.BAMBOO);
         *///?}
         for (String id : new String[]{"freeterraforged:template", "freeterraforged:bush"}) {
            kindNamed(Identifier.parse(id)).ifPresent(set::add);
         }

         growing = set;
      }

      return set;
   }

   /** The kinds that scatter plants (grass, ferns, flowers, bushes, patches of them). */
   public static Set<Object> planting() {
      Set<Object> set = planting;
      if (set == null) {
         set = Collections.newSetFromMap(new IdentityHashMap<>());
         //? if >=26.3 {
         set.add(net.minecraft.world.level.levelgen.feature.ProjectedRandomPatchySquare.CODEC);
         set.add(net.minecraft.world.level.levelgen.feature.RandomNeighborSpreadFeature.CODEC);
         set.add(net.minecraft.world.level.levelgen.feature.WaterloggedVegetationPatchFeature.CODEC);
         set.add(net.minecraft.world.level.levelgen.feature.SimpleBlockFeature.CODEC);
         set.add(net.minecraft.world.level.levelgen.feature.VegetationPatchFeature.CODEC);
         set.add(net.minecraft.world.level.levelgen.feature.BlockColumnFeature.CODEC);
         //?} else {
         /*set.add(net.minecraft.world.level.levelgen.feature.Feature.WATERLOGGED_VEGETATION_PATCH);
         set.add(net.minecraft.world.level.levelgen.feature.Feature.SIMPLE_BLOCK);
         set.add(net.minecraft.world.level.levelgen.feature.Feature.VEGETATION_PATCH);
         set.add(net.minecraft.world.level.levelgen.feature.Feature.BLOCK_COLUMN);
         *///?}
         //? if <26.1 {
         /*set.add(net.minecraft.world.level.levelgen.feature.Feature.RANDOM_PATCH);
         set.add(net.minecraft.world.level.levelgen.feature.Feature.FLOWER);
         set.add(net.minecraft.world.level.levelgen.feature.Feature.NO_BONEMEAL_FLOWER);
         *///?}
         planting = set;
      }

      return set;
   }

   private static java.util.Optional<?> kindNamed(Identifier id) {
      //? if >=26.3 {
      return BuiltInRegistries.FEATURE_TYPE.getOptional(id);
      //?} else {
      /*return BuiltInRegistries.FEATURE.getOptional(id);
      *///?}
   }

   /** A tree's trunk (null where `configured` is no tree). */
   public static BlockState trunk(Object configured, WorldGenLevel level, RandomSource random, BlockPos pos) {
      //? if >=26.3 {
      return configured instanceof net.minecraft.world.level.levelgen.feature.TreeFeature tree ? tree.trunkProvider().value().getState(level, random, pos) : null;
      //?} else {
      /*var tree = tree(configured);
      return tree == null ? null : state(tree.trunkProvider, level, random, pos);
      *///?}
   }

   /** A tree's leaves (null where `configured` is no tree). */
   public static BlockState leaves(Object configured, WorldGenLevel level, RandomSource random, BlockPos pos) {
      //? if >=26.3 {
      return configured instanceof net.minecraft.world.level.levelgen.feature.TreeFeature tree ? tree.foliageProvider().value().getState(level, random, pos) : null;
      //?} else {
      /*var tree = tree(configured);
      return tree == null ? null : state(tree.foliageProvider, level, random, pos);
      *///?}
   }

   //? if <26.3 {
   /*private static net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration tree(Object configured) {
      return configured instanceof net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?> f
         && f.config() instanceof net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration tree ? tree : null;
   }
   *///?}

   private static BlockState state(net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider provider, WorldGenLevel level, RandomSource random, BlockPos pos) {
      //? if >=26.1 {
      return provider.getState(level, random, pos);
      //?} else {
      /*return provider.getState(random, pos);
      *///?}
   }

   /** A tree grown by vanilla's own code (roots and trunk into `put`, leaves into `leaves`); whether it grew. */
   public static boolean grow(Object configured, WorldGenLevel level, RandomSource random, BlockPos origin, BiConsumer<BlockPos, BlockState> put,
      FoliagePlacer.FoliageSetter leaves) {
      //? if >=26.3 {
      return ((TreeFeatureInvoker)configured).settlements2$doPlace(level, random, origin, put, put, leaves);
      //?} else {
      /*var f = (net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?>)configured;
      return ((TreeFeatureInvoker)f.feature()).settlements2$doPlace(level, random, origin, put, put, leaves,
         (net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration)f.config());
      *///?}
   }
}
