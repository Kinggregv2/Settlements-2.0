/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.mixin;

import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.TreeFeature;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** TreeFeature's own growing, private in vanilla (VanillaTrees grows trees into a buffer with it). */
@Mixin(TreeFeature.class)
public interface TreeFeatureInvoker {
   @Invoker("doPlace")
   boolean settlements2$doPlace(WorldGenLevel level, RandomSource random, BlockPos origin, BiConsumer<BlockPos, BlockState> roots,
      BiConsumer<BlockPos, BlockState> trunk, FoliagePlacer.FoliageSetter leaves
      //? if <26.3
      /*, net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration config*/
   );
}
