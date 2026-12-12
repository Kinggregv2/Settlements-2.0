/*
 * Settlements 2 - licensed under the GNU General Public License v3.0.
 */
package com.settlements2;

import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;

/**
 * Settlements 2: realms with capitals, cities, towns, villages and hamlets, pillager lands between them, and the roads
 * joining them, generated with the world. Settlements are planned when the overworld first generates and built chunk by
 * chunk, of vanilla blocks only.
 */
public final class Settlements2 implements ModInitializer {
   public static final String MOD_ID = "settlements2";
   public static final Logger LOGGER = LogUtils.getLogger();

   /** Run as the overworld loads, before Settlements 2's own planning starts (Roads' bar). */
   public static final List<Consumer<ServerLevel>> LEVEL_LOAD_FIRST = new CopyOnWriteArrayList<>();
   /** Run as the overworld loads, after Settlements 2 has started (and held a new world for) its planning (Roads' plan). */
   public static final List<Consumer<ServerLevel>> LEVEL_LOAD_LAST = new CopyOnWriteArrayList<>();

   @Override
   public void onInitialize() {
      S2Config.SPEC.load(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + "-common.toml"));
      // The castles in the world are the prebuilt templates; the planner's own castle code only authors them.
      com.settlements2.core.world.CastleWalls.PREBUILT = true;
      // (And laid from their NBT where the mod carries it; the smoke checks them against the old way.)
      com.settlements2.core.world.CastleBlocks.CASTLE_NBT = com.settlements2.world.CastlePieces::carried;
      com.settlements2.core.world.CastleBlocks.CASTLE_CHECK = Smoke.on();
      S2Events.register();
      if (Smoke.on()) {
         Smoke.watch();
      }

      LOGGER.info("Settlements 2 {} loaded (planner core: watabou's city generator, ported)",
         FabricLoader.getInstance().getModContainer(MOD_ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?"));
   }
}
