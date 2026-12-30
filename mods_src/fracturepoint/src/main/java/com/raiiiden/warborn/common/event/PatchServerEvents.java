package com.raiiiden.warborn.common.event;

import com.raiiiden.warborn.common.network.ApplyPatchPacket;
import com.raiiiden.warborn.common.network.ModNetworking;
import com.raiiiden.warborn.common.network.PatchCatalogPacket;
import com.raiiiden.warborn.common.network.PatchTexturePacket;
import com.raiiiden.warborn.common.patch.PatchApplication;
import com.raiiiden.warborn.common.patch.PatchConfig;
import com.raiiiden.warborn.common.patch.PatchData;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@EventBusSubscriber(
   modid = "fracturepoint",
   bus = Bus.FORGE
)
public final class PatchServerEvents {
   private static final Logger LOGGER = LogManager.getLogger();

   private PatchServerEvents() {
   }

   @SubscribeEvent
   public static void onServerStarting(ServerStartingEvent event) {
      PatchConfig.load();
   }

   @SubscribeEvent
   public static void onPlayerLogin(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         sendCatalogToPlayer(player);
      }
   }

   @SubscribeEvent
   public static void onPlayerRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         sendCatalogToPlayer(player);
      }
   }

   public static void reloadAndBroadcast(MinecraftServer server) {
      PatchConfig.load();

      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         sendCatalogToPlayer(player);
      }

      LOGGER.info("[FracturePoint] Patch config reloaded, catalog sent to {} players", server.getPlayerList().getPlayerCount());
   }

   public static void sendCatalogToPlayer(ServerPlayer player) {
      List<PatchCatalogPacket.PatchEntry> entries = new ArrayList<>();

      for (PatchData patch : PatchConfig.getPatches()) {
         entries.add(
            new PatchCatalogPacket.PatchEntry(
               patch.id(),
               patch.slot(),
               patch.profile(),
               patch.offsetX(),
               patch.offsetY(),
               patch.offsetZ(),
               patch.scale(),
               patch.rotX(),
               patch.rotY(),
               patch.rotZ(),
               patch.textureHash() != null ? patch.textureHash() : "",
               patch.texture() != null ? patch.texture() : ""
            )
         );
      }

      ModNetworking.sendToPlayer(new PatchCatalogPacket(PatchConfig.getConfigVersion(), entries), player);
   }

   public static void handleTextureRequest(ServerPlayer player, String patchId) {
      if (player != null && patchId != null && !patchId.isEmpty()) {
         if (patchId.length() <= 64) {
            PatchData patch = PatchConfig.getPatchById(patchId);
            if (patch != null) {
               byte[] png = PatchConfig.getTextureBytes(patchId);
               if (png != null && png.length != 0) {
                  ModNetworking.sendToPlayer(new PatchTexturePacket(patchId, png), player);
               } else {
                  LOGGER.debug("[FracturePoint] Texture request for patch '{}' has no server PNG", patchId);
               }
            }
         }
      }
   }

   public static void handleApplyPatch(ServerPlayer player, String patchId, ApplyPatchPacket.Mode mode) {
      if (player != null) {
         if (mode == ApplyPatchPacket.Mode.REMOVE_ALL || patchId == null || patchId.isEmpty()) {
            PatchApplication.removeAll(player, true);
         } else if (mode == ApplyPatchPacket.Mode.REMOVE_ONE) {
            if (!PatchApplication.removeOne(player, patchId, true)) {
               player.sendSystemMessage(Component.translatable("warborn.message.patch_not_on_armor", new Object[]{patchId}));
            }
         } else {
            PatchData patchData = PatchConfig.getPatchById(patchId);
            String slot = patchData != null ? patchData.slot() : "?";
            PatchApplication.Result result = PatchApplication.apply(player, patchId, true);
            if (result != PatchApplication.Result.SUCCESS) {
               player.sendSystemMessage(PatchApplication.messageFor(result, patchId, slot));
            }
         }
      }
   }
}
