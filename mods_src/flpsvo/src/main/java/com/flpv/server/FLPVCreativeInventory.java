package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.server.admin.FLPVCreativeLog;
import java.nio.file.Path;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangeGameModeEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVCreativeInventory {
   public static final String NORMAL = "flpv_inv_normal";
   public static final String CREATIVE = "flpv_inv_creative";
   public static final String FLAG = "flpv_inv_in_creative";
   private static FLPVCreativeInventory.Config config;

   private FLPVCreativeInventory() {
   }

   public static synchronized FLPVCreativeInventory.Config config() {
      if (config == null) {
         Path var0 = FLPVJson.dir().resolve("creative_inventory.json");
         FLPVCreativeInventory.Config var1 = FLPVJson.read(var0, FLPVCreativeInventory.Config.class);
         if (var1 == null) {
            var1 = new FLPVCreativeInventory.Config();
            FLPVJson.write(var0, var1, true);
         }

         config = var1;
      }

      return config;
   }

   public static synchronized void resetForTests() {
      config = null;
   }

   private static CompoundTag persisted(Player var0) {
      CompoundTag var1 = var0.getPersistentData();
      if (!var1.contains("PlayerPersisted")) {
         var1.put("PlayerPersisted", new CompoundTag());
      }

      return var1.getCompound("PlayerPersisted");
   }

   public static boolean inCreativeInventory(Player var0) {
      return var0 != null && persisted(var0).getBoolean("flpv_inv_in_creative");
   }

   public static boolean enter(ServerPlayer var0) {
      CompoundTag var1 = persisted(var0);
      if (var1.getBoolean("flpv_inv_in_creative")) {
         return false;
      } else {
         Inventory var2 = var0.getInventory();
         FLPVCreativeLog.lookNow(var0);
         var1.put("flpv_inv_normal", var2.save(new ListTag()));
         var2.clearContent();
         var2.load(var1.getList("flpv_inv_creative", 10));
         var1.remove("flpv_inv_creative");
         var1.putBoolean("flpv_inv_in_creative", true);
         finish(var0);
         return true;
      }
   }

   public static boolean leave(ServerPlayer var0) {
      CompoundTag var1 = persisted(var0);
      if (!var1.getBoolean("flpv_inv_in_creative")) {
         return false;
      } else {
         Inventory var2 = var0.getInventory();
         FLPVCreativeLog.lookNow(var0);
         var1.put("flpv_inv_creative", var2.save(new ListTag()));
         var2.clearContent();
         var2.load(var1.getList("flpv_inv_normal", 10));
         var1.remove("flpv_inv_normal");
         var1.putBoolean("flpv_inv_in_creative", false);
         finish(var0);
         return true;
      }
   }

   private static void finish(ServerPlayer var0) {
      var0.getInventory().setChanged();
      var0.containerMenu.setCarried(ItemStack.EMPTY);
      var0.inventoryMenu.broadcastFullState();
      if (var0.containerMenu != var0.inventoryMenu) {
         var0.containerMenu.broadcastFullState();
      }

      FLPVCreativeLog.rebase(var0);
      MinecraftServer var1 = var0.getServer();
      if (var1 != null) {
         var1.tell(new TickTask(var1.getTickCount() + 1, () -> {
            if (var0.connection != null) {
               var0.inventoryMenu.broadcastFullState();
            }
         }));
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void modeChanged(PlayerChangeGameModeEvent var0) {
      if (!var0.isCanceled() && var0.getEntity() instanceof ServerPlayer var1 && config().enabled) {
         try {
            GameType var5 = var0.getCurrentGameMode();
            GameType var3 = var0.getNewGameMode();
            if (var3 == GameType.CREATIVE && var5 != GameType.CREATIVE) {
               if (enter(var1)) {
                  FLPV.LOGGER.info("[CreativeInv] {}: the ordinary inventory is put away, the creative one is in", var1.getGameProfile().getName());
               }
            } else if (var5 == GameType.CREATIVE && var3 != GameType.CREATIVE && leave(var1)) {
               FLPV.LOGGER.info("[CreativeInv] {}: the creative inventory is put away, the ordinary one is back", var1.getGameProfile().getName());
            }
         } catch (Throwable var4) {
            FLPV.LOGGER.warn("Creative inventory swap of {} failed", var1.getGameProfile().getName(), var4);
         }
      }
   }

   public static final class Config {
      public boolean enabled = true;
   }
}
