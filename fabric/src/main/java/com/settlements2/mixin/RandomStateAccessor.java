/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.mixin;

import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The world's noise router (the planner reads the land from it without generating chunks; NoiseTerrain). */
@Mixin(RandomState.class)
public interface RandomStateAccessor {
   @Accessor("router")
   NoiseRouter settlements2$router();
}
