/*
 * Settlements 2.0: Guards - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards;

import com.mojang.logging.LogUtils;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.item.ItemStack;
import org.slf4j.Logger;

/**
 * Settlements 2.0: Guards: the guards of Settlements 2's settlements, as Carpet fake players: real-looking players in
 * armour standing at the gates and patrolling the streets and walls, fighting hostile mobs and players who attack them
 * or the villagers. Server side only: players joining need nothing installed.
 */
public final class Guards implements ModInitializer {
   public static final String MOD_ID = "settlements2_guards";
   public static final Logger LOGGER = LogUtils.getLogger();

   @Override
   public void onInitialize() {
      GuardsConfig.SPEC.load(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + "-common.toml"));
      PathService.register();
      ServerTickEvents.END_SERVER_TICK.register(server -> {
         PathService.tick(server);
         GuardManager.tick(server);
      });
      ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
         GuardManager.clear();
         PathService.clear();
      });
      ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, taken, blocked) -> {
         if (source.getEntity() instanceof ServerPlayer attacker && !GuardManager.isGuard(attacker)
            && (GuardManager.isGuard(entity) || entity instanceof AbstractVillager || entity instanceof IronGolem)) {
            GuardManager.offended(attacker, entity);
         } else if (GuardManager.isGuard(entity) && source.getEntity() instanceof LivingEntity mob && !GuardManager.isGuard(mob)
            && !(mob instanceof ServerPlayer)) {
            GuardManager.hurtBy((ServerPlayer)entity, mob);
         }
      });
      // A guard killed drops nothing (no farming its armour).
      ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, amount) -> {
         if (GuardManager.isGuard(entity) && entity instanceof ServerPlayer p) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
               p.setItemSlot(slot, ItemStack.EMPTY);
            }

            p.getInventory().clearContent();
            p.experienceLevel = 0;
            p.totalExperience = 0;
            p.experienceProgress = 0.0F;
         }

         return true;
      });
      ServerMessageEvents.ALLOW_GAME_MESSAGE.register((server, message, overlay) -> !GuardsConfig.HIDE_MESSAGES.get() || !aboutGuard(message));
      CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("s2")
         .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
         .then(Commands.literal("guards").executes(c -> {
            c.getSource().sendSuccess(() -> Component.literal("Settlements 2: " + GuardManager.status()), false);
            return GuardManager.count();
         }).then(Commands.literal("selftest").executes(c -> {
            c.getSource().sendSuccess(() -> Component.literal("Settlements 2: " + GuardManager.selftest(c.getSource().getLevel())), false);
            return 1;
         })))));
      LOGGER.info("Settlements 2.0: Guards {} loaded (guards are Carpet fake players)",
         FabricLoader.getInstance().getModContainer(MOD_ID).map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?"));
   }

   /** A join, leave, death or advancement line whose first name is a guard's. */
   private static boolean aboutGuard(Component message) {
      if (!(message.getContents() instanceof TranslatableContents t)) {
         return false;
      }

      String key = t.getKey();
      if (!key.startsWith("multiplayer.player.") && !key.startsWith("death.") && !key.startsWith("chat.type.advancement.")) {
         return false;
      }

      Object[] args = t.getArgs();
      if (args.length == 0) {
         return false;
      }

      String name = args[0] instanceof Component c ? c.getString() : String.valueOf(args[0]);
      return GuardManager.NAMES.contains(name);
   }
}
