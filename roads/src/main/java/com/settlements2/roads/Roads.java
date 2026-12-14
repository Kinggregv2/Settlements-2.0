/*
 * Settlements 2.0: Roads - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.roads;

import com.mojang.logging.LogUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.level.ServerLevel;
import org.slf4j.Logger;

/**
 * Settlements 2.0: Roads (docs/ROADS.md §11, the user's R15 of 2026-11-11): the roads between Settlements 2's
 * settlements, planned when a new world is made (over Settlements 2's radius, after its towns) and built as the chunks
 * generate. Step 0: the mod, its settings and its bar on the loading screen; the routing comes in the steps after.
 */
public final class Roads implements ModInitializer {
   public static final String MOD_ID = "settlements2_roads";
   public static final Logger LOGGER = LogUtils.getLogger();

   @Override
   public void onInitialize() {
      RoadsConfig.SPEC.load(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + "-common.toml"));
      // (Started before Settlements 2's own planning, so both bars are on the screen from the start; the waiting and the
      // road planning after Settlements 2's, see RoadService.)
      com.settlements2.Settlements2.LEVEL_LOAD_FIRST.add(Roads::onLevelLoad);
      com.settlements2.Settlements2.LEVEL_LOAD_LAST.add(Roads::onLevelLoadLast);
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STOPPED.register(server -> onServerStopped());
      // (1h.16: the structures foreseen checked as their chunks are made.)
      //? if >=26.1 {
      net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.CHUNK_LOAD.register(StructureKeep::onChunkLoad);
      //?} else {
      /*net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents.CHUNK_GENERATE.register((level, chunk) -> StructureKeep.onChunkLoad(level, chunk, true));
      *///?}
      // (1h.18: /s2 roads, finding hubs, signposts, milestones, bridges, inns and camps.)
      net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> RoadCommands.register(dispatcher));
      // (Step 5: the roads built into each chunk as it is decorated, after its settlements.)
      com.settlements2.world.Decoration.addLayer(new RoadBuilder());
      // (Step 9: the smoke run builds a roadside inn and a camp too.)
      if (com.settlements2.Smoke.on()) {
         com.settlements2.Smoke.AFTER.add(Roadside::smoke);
         // (1h.16: the structures foreseen checked on a sample of chunks.)
         com.settlements2.Smoke.AFTER.add(StructureKeep::sample);
      }
      LOGGER.info("Settlements 2.0: Roads {} loaded (roads over Settlements 2's radius)",
         FabricLoader.getInstance().getModContainer(MOD_ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?"));
   }

   private static void onLevelLoad(ServerLevel level) {
      if (RoadsConfig.ENABLED.get()) {
         RoadService.start(level);
      }
   }

   private static void onLevelLoadLast(ServerLevel level) {
      if (RoadsConfig.ENABLED.get()) {
         RoadService.plan(level);
      }
   }

   private static void onServerStopped() {
      StructureKeep.report();
      RoadService.stop();
   }
}
