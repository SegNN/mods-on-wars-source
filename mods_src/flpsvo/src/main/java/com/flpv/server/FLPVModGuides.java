package com.flpv.server;

import com.flpv.FLPV;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVModGuides {
   private FLPVModGuides() {
   }

   public static boolean isGuide(ItemStack var0) {
      if (var0 != null && !var0.isEmpty()) {
         ResourceLocation var1 = BuiltInRegistries.ITEM.getKey(var0.getItem());
         if (var1 == null) {
            return false;
         } else {
            String var2 = var1.getNamespace();
            String var3 = var1.getPath().toLowerCase(Locale.ROOT);
            boolean var4 = var3.contains("handbook") || var3.contains("manual") || var3.contains("guide");
            return var2.equals("parcool")
               ? var4 || var3.contains("book")
               : var4 && (var2.equals("mts") || var2.startsWith("mts") || var2.equals("mtsofficialpack") || var3.startsWith("mts"));
         }
      } else {
         return false;
      }
   }

   public static int strip(ServerPlayer var0) {
      Inventory var1 = var0.getInventory();
      int var2 = 0;

      for (int var3 = 0; var3 < var1.getContainerSize(); var3++) {
         if (isGuide(var1.getItem(var3))) {
            var1.setItem(var3, ItemStack.EMPTY);
            var2++;
         }
      }

      return var2;
   }

   @SubscribeEvent
   public static void tick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END && var0.player instanceof ServerPlayer var1 && var1.tickCount % 40 == 7) {
         if (strip(var1) > 0) {
            var1.containerMenu.broadcastChanges();
         }
      }
   }

   @SubscribeEvent
   public static void aboutToStart(ServerAboutToStartEvent var0) {
      try {
         Path var1 = FMLPaths.CONFIGDIR.get().resolve("mtsconfig.json");
         if (!Files.isRegularFile(var1)) {
            return;
         }

         String var2 = Files.readString(var1, StandardCharsets.UTF_8);
         Matcher var3 = Pattern.compile("(\"giveManualsOnJoin\"\\s*:\\s*\\{[^}]*?\"value\"\\s*:\\s*)true").matcher(var2);
         if (!var3.find()) {
            return;
         }

         Files.writeString(var1, var3.replaceFirst("$1false"), StandardCharsets.UTF_8);
         FLPV.LOGGER.info("[FLPV] Immersive Vehicles: giveManualsOnJoin switched off in config/mtsconfig.json (from the next start)");
      } catch (Throwable var4) {
         FLPV.LOGGER.warn("[FLPV] cannot switch off the manuals of Immersive Vehicles", var4);
      }
   }
}
