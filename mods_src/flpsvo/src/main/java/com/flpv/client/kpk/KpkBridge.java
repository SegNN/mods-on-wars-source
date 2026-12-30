package com.flpv.client.kpk;

import com.flpv.client.FLPVClientData;
import net.minecraft.resources.ResourceLocation;

public final class KpkBridge {
   private KpkBridge() {
   }

   public static void mapSynced() {
      MapStore.release();
   }

   public static ResourceLocation mapPicture() {
      MapStore.tick();
      if (MapStore.state() == MapStore.State.READY && !showsSampleMap()) {
         MapStore.magnifyWithPixels(false);
         return MapStore.texture();
      } else {
         return null;
      }
   }

   public static boolean markVehicle(double var0, double var2, String var4) {
      if (MapMarkers.all().size() >= 64) {
         return false;
      } else {
         Navigation.setVehicle(var4 != null && !var4.isEmpty() ? var4 : "ТЕХНИКА", var0, var2, 180);
         return true;
      }
   }

   public static int mapDownloadPercent() {
      return FLPVClientData.mapSyncPercent();
   }

   public static boolean showsSampleMap() {
      return "default".equals(MapStore.source());
   }
}
