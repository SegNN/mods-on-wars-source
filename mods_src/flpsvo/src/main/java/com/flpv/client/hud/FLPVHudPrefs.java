package com.flpv.client.hud;

import com.flpv.apps.FLPVJson;
import java.nio.file.Path;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class FLPVHudPrefs {
   private static FLPVHudPrefs.File file;

   private FLPVHudPrefs() {
   }

   private static Path path() {
      return FLPVJson.dir().resolve("hud.json");
   }

   private static synchronized FLPVHudPrefs.File get() {
      if (file == null) {
         FLPVHudPrefs.File var0 = FLPVJson.read(path(), FLPVHudPrefs.File.class);
         file = var0 != null ? var0 : new FLPVHudPrefs.File();
      }

      return file;
   }

   public static boolean capturePlate() {
      return get().capturePlate;
   }

   public static synchronized void toggleCapturePlate() {
      get().capturePlate = !get().capturePlate;
      FLPVJson.write(path(), file, true);
   }

   public static boolean stunRing() {
      return get().stunRing;
   }

   public static synchronized void toggleStunRing() {
      get().stunRing = !get().stunRing;
      FLPVJson.write(path(), file, true);
   }

   public static boolean cleanCockpit() {
      return get().cleanCockpit;
   }

   public static synchronized void toggleCleanCockpit() {
      get().cleanCockpit = !get().cleanCockpit;
      FLPVJson.write(path(), file, true);
   }

   public static boolean wipeBar() {
      return get().wipeBar;
   }

   public static synchronized void toggleWipeBar() {
      get().wipeBar = !get().wipeBar;
      FLPVJson.write(path(), file, true);
   }

   public static float alertVolume() {
      float var0 = get().alertVolume;
      return var0 < 0.0F ? 0.0F : Math.min(var0, 1.0F);
   }

   public static synchronized void setAlertVolume(float var0) {
      get().alertVolume = Math.max(0.0F, Math.min(1.0F, Math.round(var0 * 10.0F) / 10.0F));
      FLPVJson.write(path(), file, true);
   }

   public static boolean scoreboard() {
      return get().scoreboard;
   }

   public static synchronized void setScoreboard(boolean var0) {
      if (get().scoreboard != var0) {
         file.scoreboard = var0;
         FLPVJson.write(path(), file, true);
      }
   }

   private static final class File {
      boolean capturePlate = true;
      boolean wipeBar = true;
      boolean scoreboard = true;
      float alertVolume = 0.7F;
      boolean stunRing = true;
      boolean cleanCockpit = true;
   }
}
