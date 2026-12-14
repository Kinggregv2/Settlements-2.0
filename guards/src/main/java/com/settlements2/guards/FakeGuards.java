/*
 * Settlements 2.0: Guards - licensed under the GNU General Public License v3.0.
 */
package com.settlements2.guards;

import carpet.patches.EntityPlayerMPFake;
import carpet.patches.FakeClientConnection;
import com.mojang.authlib.GameProfile;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Set;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundRotateHeadPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;

/**
 * Carpet's fake players, made as Carpet makes them for /player spawn, but with an offline profile of their own name: no
 * account is looked up online (a guard never wears a real person's name and skin), and nothing saved for that name is
 * loaded. The game's own default skins are dealt out by each guard's id, so they look like players without skins of
 * their own.
 */
final class FakeGuards {
   private static Constructor<EntityPlayerMPFake> make;
   private static EntityDataAccessor<Byte> customisation;

   private FakeGuards() {
   }

   @SuppressWarnings("unchecked")
   private static void init() throws ReflectiveOperationException {
      if (make == null) {
         make = EntityPlayerMPFake.class.getDeclaredConstructor(MinecraftServer.class, ServerLevel.class, GameProfile.class, ClientInformation.class,
            boolean.class);
         make.setAccessible(true);
         Field f = Avatar.class.getDeclaredField("DATA_PLAYER_MODE_CUSTOMISATION");
         f.setAccessible(true);
         customisation = (EntityDataAccessor<Byte>)f.get(null);
      }
   }

   /** A guard named `name` standing at x, y, z facing `yaw`, or null where Carpet's fake player cannot be made. */
   static ServerPlayer spawn(MinecraftServer server, ServerLevel level, String name, double x, double y, double z, float yaw) {
      try {
         init();
         GameProfile profile = new GameProfile(UUIDUtil.createOfflinePlayerUUID(name), name);
         EntityPlayerMPFake p = make.newInstance(server, level, profile, ClientInformation.createDefault(), false);
         p.fixStartingPosition = () -> p.snapTo(x, y, z, yaw, 0.0F);
         server.getPlayerList().placeNewPlayer(new FakeClientConnection(PacketFlow.SERVERBOUND), p,
            new CommonListenerCookie(profile, 0, p.clientInformation(), false
               //? if >=26.4
               /*, new net.minecraft.server.network.ClientDebugInfo()*/
            ));
         p.stopRiding();
         p.teleportTo(level, x, y, z, Set.of(), yaw, 0.0F, true);
         p.setHealth(p.getMaxHealth());
         p.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(0.6F);
         p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
         server.getPlayerList().broadcastAll(new ClientboundRotateHeadPacket(p, (byte)(yaw * 256.0F / 360.0F)), level.dimension());
         p.getEntityData().set(customisation, (byte)127);
         return p;
      } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
         Guards.LOGGER.warn("Settlements 2.0: Guards: a guard could not be made ({}): is Carpet {} the version this was built for?", e.toString(),
            net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("carpet").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?"));
         return null;
      }
   }

   /** The guard gone from the world (as a fake player leaving the game). */
   static void remove(ServerPlayer p) {
      if (p instanceof EntityPlayerMPFake fake && !p.isRemoved()) {
         p.getInventory().clearContent();
         fake.kill(net.minecraft.network.chat.Component.literal("Off duty"));
      }
   }
}
