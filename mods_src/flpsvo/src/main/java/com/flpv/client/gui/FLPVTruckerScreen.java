package com.flpv.client.gui;

import com.flpv.client.gui.work.HaulApp;
import com.flpv.client.kpk.AppHostScreen;
import com.flpv.client.pvd.PvdMarks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class FLPVTruckerScreen extends AppHostScreen {
   private static volatile boolean on;
   private static volatile int phase;
   private static volatile int left;
   private static volatile int unload;
   private static volatile int unloadNeed = 120;
   private static volatile int reward;
   private static volatile String zone = "";
   private static volatile double tx;
   private static volatile double tz;
   private static volatile long receivedAt;
   private static volatile float radius;
   private static volatile int floorY = 64;
   private static volatile int loaded;
   private static volatile int loadNeed = 60;
   private static final String MARK = "truck";
   private static volatile int supply;
   private static volatile int ammo;

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = var1.readInt();
         byte var3 = var1.readByte();
         String var4 = var1.readUtf(600);
         int var5 = var1.readVarInt();
         ArrayList var6 = new ArrayList();

         for (int var7 = 0; var7 < var5 && var7 < 32; var7++) {
            var6.add(new HaulApp.Offer(var1.readUtf(40), var1.readVarInt(), var1.readVarInt()));
         }

         HaulApp.Terms var10 = var1.isReadable()
            ? new HaulApp.Terms(var1.readVarInt(), var1.readVarInt(), var1.readVarInt(), var1.readVarInt(), var1.readVarInt())
            : new HaulApp.Terms(-1, -1, -1, -1, 0);
         if (var1.isReadable()) {
            ((List<HaulApp.Offer>)var6).replaceAll(var1x -> new HaulApp.Offer(var1x.zone(), var1x.distance(), var1x.reward(), var1.readVarInt(), var1.readVarInt()));
         }

         Minecraft.getInstance().setScreen(new FLPVTruckerScreen(var2, var3, var4, var6, var10));
      } else if (var0 == 2) {
         boolean var8 = var1.readBoolean();
         if (!var8) {
            clear();
            return;
         }

         phase = var1.readByte();
         zone = var1.readUtf(40);
         left = var1.readVarInt();
         unload = var1.readVarInt();
         unloadNeed = Math.max(1, var1.readVarInt());
         reward = var1.readVarInt();
         tx = var1.readDouble();
         tz = var1.readDouble();
         if (var1.readableBytes() > 0) {
            radius = var1.readFloat();
            floorY = var1.readInt();
            loaded = var1.readVarInt();
            loadNeed = Math.max(1, var1.readVarInt());
         }

         supply = var1.isReadable() ? var1.readVarInt() : 0;
         ammo = var1.isReadable() ? var1.readVarInt() : 0;
         receivedAt = System.currentTimeMillis();
         on = true;
         int var9 = phase == 1 && Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getBlockY() : floorY;
         PvdMarks.set(
            "truck",
            new Vec3(tx, var9 + 1.0, tz),
            0.0,
            15778379,
            phase == 2 ? "Погрузка" : (phase == 1 ? "Дальнобойщик" : "Разгрузка"),
            phase == 2 ? "встаньте в круг" : (phase == 1 ? "заберите деньги" : (cargo().isEmpty() ? zone : cargo()))
         );
      }
   }

   public static String cargo() {
      return cargo(supply, ammo);
   }

   public static String cargo(int var0, int var1) {
      return var0 + var1 == 0 ? "" : (var0 == 0 ? "боеприпасы " + var1 : (var1 == 0 ? "снабжение " + var0 : "снабжение " + var0 + ", боеприпасы " + var1));
   }

   public static void clear() {
      on = false;
      PvdMarks.clear("truck");
   }

   public static boolean active() {
      return on;
   }

   public static boolean returning() {
      return on && phase == 1;
   }

   public static double[] circle() {
      return on && phase != 1 && !(radius <= 0.0F) ? new double[]{tx, tz, radius, floorY} : null;
   }

   public static float progress() {
      return phase == 2 ? Math.min(1.0F, (float)loaded / loadNeed) : Math.min(1.0F, (float)unload / Math.max(1, unloadNeed));
   }

   public static int loaded() {
      return loaded;
   }

   public static int loadNeed() {
      return loadNeed;
   }

   public static int phase() {
      return phase;
   }

   public static String zone() {
      return zone;
   }

   public static int secondsLeft() {
      return (int)Math.max(0L, left - (System.currentTimeMillis() - receivedAt) / 1000L);
   }

   public static int unload() {
      return unload;
   }

   public static int unloadNeed() {
      return unloadNeed;
   }

   public static int reward() {
      return reward;
   }

   public static int distance() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      return var0 == null ? 0 : (int)Math.hypot(tx - var0.getX(), tz - var0.getZ());
   }

   private FLPVTruckerScreen(int var1, int var2, String var3, List<HaulApp.Offer> var4, HaulApp.Terms var5) {
      super(Component.literal("Дальнобойщик"), var5x -> new HaulApp(var5x, var1, var2, var3, var4, var5));
   }
}
