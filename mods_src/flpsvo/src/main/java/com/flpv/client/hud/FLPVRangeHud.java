package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.ui.FLPVMilUi;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.gunsmith.FLPVRangeGun;
import com.mojang.blaze3d.platform.Window;
import com.tacz.guns.api.event.common.GunFireEvent;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;
import org.joml.Vector4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVRangeHud {
   static final int RING = 16;
   private static final double[] HX = new double[16];
   private static final double[] HY = new double[16];
   private static final double[] HZ = new double[16];
   private static final float[] OX = new float[16];
   private static final float[] OY = new float[16];
   private static final float[] DIST = new float[16];
   private static final int[] SCORE = new int[16];
   private static final boolean[] HEAD = new boolean[16];
   private static final boolean[] PELLET = new boolean[16];
   private static final long[] KEY = new long[16];
   private static final long[] AT = new long[16];
   private static int next;
   private static int stored;
   private static int inSeries;
   private static final long IDLE_MS = 45000L;
   private static final long LINGER_MS = 6000L;
   private static final long FLOAT_MS = 1500L;
   private static final long MARK_MS = 320L;
   private static final long FLASH_MS = 450L;
   private static int shots;
   private static int hits;
   private static int points;
   private static int lastShotScore;
   private static long seriesStart;
   private static long lastActivity;
   private static long lastHitTick = Long.MIN_VALUE;
   private static long lastHitAt;
   private static long lastFrame;
   private static long hitsFlashAt;
   private static long shotsFlashAt;
   private static String gunId = "";
   private static String gunName = "";
   private static float shown;
   private static float accShown;
   private static int group = -1;
   private static String sShots = "0";
   private static String sHits = "0";
   private static String sAcc = "—";
   private static String sPoints = "0";
   private static String sGroup = "—";
   private static String sTime = "0:00";
   private static String sLast = "";
   private static int timeShown = -1;
   private static int lastColor = -7634833;
   private static final int ACCENT = -2307672;
   private static final int W = 182;
   private static final int H = 140;
   private static final String[] ICON_RETICLE = new String[]{
      "....#....", "..#####..", ".#..#..#.", ".#.....#.", "###.#.###", ".#.....#.", ".#..#..#.", "..#####..", "....#...."
   };
   private static final Matrix4f PROJ = new Matrix4f();
   private static final Matrix4f VIEW = new Matrix4f();
   private static final Vector4f TMP = new Vector4f();
   private static double camX;
   private static double camY;
   private static double camZ;
   private static long viewAt;
   private static final long[] DRAWN = new long[16];

   private FLPVRangeHud() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onFire(GunFireEvent var0) {
      if (var0.getLogicalSide() == LogicalSide.CLIENT) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var0.getShooter() == var1.player) {
            ItemStack var2 = var0.getGunItemStack();
            if (FLPVRangeGun.is(var2)) {
               shot(FLPVRangeGun.gunIdOf(var2), nameOf(var2));
            }
         }
      }
   }

   public static void shot(String var0, String var1) {
      long var2 = System.currentTimeMillis();
      if (var2 - lastActivity > 45000L || !var0.equals(gunId)) {
         reset(var0, var1, var2);
      }

      shots++;
      shotsFlashAt = var2;
      lastActivity = var2;
      refreshStrings();
   }

   private static void reset(String var0, String var1, long var2) {
      gunId = var0 == null ? "" : var0;
      gunName = var1 == null ? "" : var1;
      lastShotScore = 0;
      points = 0;
      hits = 0;
      shots = 0;
      inSeries = 0;
      group = -1;
      seriesStart = var2;
      lastHitTick = Long.MIN_VALUE;
      accShown = 0.0F;
      timeShown = -1;
      sLast = "";
      lastColor = -7634833;
   }

   public static void hit(FriendlyByteBuf var0) {
      double var1 = var0.readDouble();
      double var3 = var0.readDouble();
      double var5 = var0.readDouble();
      long var7 = var0.readLong();
      float var9 = var0.readFloat();
      float var10 = var0.readFloat();
      byte var11 = var0.readByte();
      boolean var12 = var0.readByte() != 0;
      float var13 = var0.readFloat();
      long var14 = var0.readVarLong();
      long var16 = System.currentTimeMillis();
      if (var16 - lastActivity > 45000L) {
         ItemStack var18 = Minecraft.getInstance().player == null ? ItemStack.EMPTY : Minecraft.getInstance().player.getMainHandItem();
         reset(FLPVRangeGun.is(var18) ? FLPVRangeGun.gunIdOf(var18) : gunId, FLPVRangeGun.is(var18) ? nameOf(var18) : gunName, var16);
      }

      boolean var22 = var14 == lastHitTick;
      lastHitTick = var14;
      if (var22) {
         if (var11 > lastShotScore) {
            points = points + (var11 - lastShotScore);
            lastShotScore = var11;
         }
      } else {
         hits++;
         points += var11;
         lastShotScore = var11;
         hitsFlashAt = var16;
      }

      if (shots < hits) {
         shots = hits;
      }

      int var19 = next;
      HX[var19] = var1;
      HY[var19] = var3;
      HZ[var19] = var5;
      KEY[var19] = var7;
      OX[var19] = var9;
      OY[var19] = var10;
      SCORE[var19] = var11;
      HEAD[var19] = var12;
      PELLET[var19] = var22;
      DIST[var19] = var13;
      AT[var19] = var16;
      next = (var19 + 1) % 16;
      stored = Math.min(16, stored + 1);
      inSeries = Math.min(16, inSeries + 1);
      lastActivity = var16;
      lastHitAt = var16;
      group = groupOf(var7);
      sLast = (var12 ? "ГОЛОВА" : String.valueOf((int)var11)) + " · " + Math.round(var13) + " м";
      lastColor = colorOf(var11, var12);
      refreshStrings();
      if (!var22) {
         Minecraft var20 = Minecraft.getInstance();
         float var21 = var12 ? 2.0F : 0.85F + var11 * 0.1F;
         var20.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)SoundEvents.NOTE_BLOCK_BELL.get(), var21, var11 < 9 && !var12 ? 0.3F : 0.45F));
      }
   }

   private static int groupOf(long var0) {
      float[] var2 = new float[5];
      float[] var3 = new float[5];
      int var4 = 0;

      for (int var5 = 0; var5 < inSeries && var4 < 5; var5++) {
         int var6 = Math.floorMod(next - 1 - var5, 16);
         if (KEY[var6] == var0) {
            var2[var4] = OX[var6];
            var3[var4] = OY[var6];
            var4++;
         }
      }

      if (var4 < 3) {
         return -1;
      } else {
         double var9 = 0.0;

         for (int var7 = 0; var7 < var4; var7++) {
            for (int var8 = var7 + 1; var8 < var4; var8++) {
               var9 = Math.max(var9, Math.hypot(var2[var7] - var2[var8], var3[var7] - var3[var8]));
            }
         }

         return (int)Math.round(var9 * 100.0);
      }
   }

   private static void refreshStrings() {
      sShots = String.valueOf(shots);
      sHits = String.valueOf(hits);
      sAcc = shots == 0 ? "—" : Math.round(hits * 100.0F / shots) + "%";
      sPoints = hits == 0 ? "0" : points + " / " + String.format(Locale.ROOT, "%.1f", (float)points / hits);
      sGroup = group < 0 ? "—" : group + " см";
   }

   private static String nameOf(ItemStack var0) {
      String var1 = ChatFormatting.stripFormatting(var0.getHoverName().getString());
      return var1 == null ? "" : var1;
   }

   public static int colorOf(int var0, boolean var1) {
      if (var1) {
         return -37024;
      } else if (var0 >= 10) {
         return -998837;
      } else if (var0 >= 8) {
         return -8529089;
      } else {
         return var0 >= 5 ? -3094857 : -91574;
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      inSeries = 0;
      stored = 0;
      lastActivity = 0L;
      shown = 0.0F;
      reset("", "", 0L);
   }

   public static int hitCount() {
      return stored;
   }

   private static int slot(int var0) {
      return Math.floorMod(next - 1 - var0, 16);
   }

   public static double hitX(int var0) {
      return HX[slot(var0)];
   }

   public static double hitY(int var0) {
      return HY[slot(var0)];
   }

   public static double hitZ(int var0) {
      return HZ[slot(var0)];
   }

   public static long hitAge(int var0, long var1) {
      return var1 - AT[slot(var0)];
   }

   public static int hitColor(int var0) {
      int var1 = slot(var0);
      return colorOf(SCORE[var1], HEAD[var1]);
   }

   public static float hitDistance(int var0) {
      return DIST[slot(var0)];
   }

   public static boolean recentHit(long var0) {
      return stored > 0 && var0 - lastHitAt < 1500L;
   }

   public static String seriesText() {
      return "shots " + shots + " hits " + hits + " points " + points + " group " + group;
   }

   public static void captureView(Matrix4f var0, Matrix4f var1, double var2, double var4, double var6) {
      PROJ.set(var0);
      VIEW.set(var1);
      camX = var2;
      camY = var4;
      camZ = var6;
      viewAt = System.currentTimeMillis();
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && !var1.options.hideGui) {
         long var2 = System.currentTimeMillis();
         float var4 = lastFrame == 0L ? 0.016F : Math.min(0.1F, (float)(var2 - lastFrame) / 1000.0F);
         lastFrame = var2;
         boolean var5 = FLPVRangeGun.is(var1.player.getMainHandItem());
         boolean var6 = var5 || shots > 0 && var2 - lastActivity < 6000L;
         if (var1.screen != null && !(var1.screen instanceof ChatScreen)) {
            var6 = false;
         }

         shown = var6 ? Math.min(1.0F, shown + var4 / 0.22F) : Math.max(0.0F, shown - var4 / 0.35F);
         boolean var7 = stored > 0 && var2 - lastHitAt < 1500L;
         if (!(shown <= 0.0F) || var7) {
            if (var5 && shots == 0 && gunName.isEmpty()) {
               gunName = nameOf(var1.player.getMainHandItem());
            }

            try {
               Window var8 = var1.getWindow();
               float var9 = Math.max(2.0F, (float)Math.round(var8.getHeight() / 440.0F));
               if (shown > 0.0F) {
                  drawPanel(var0, var1, var9, var2, var4);
               }

               if (var7 && (var1.screen == null || var1.screen instanceof ChatScreen)) {
                  drawMarks(var0, var1, var9, var2);
               }
            } catch (Throwable var10) {
               FLPV.LOGGER.error("Range HUD failed", var10);
               shown = 0.0F;
               stored = 0;
            }
         }
      }
   }

   private static void drawPanel(Post var0, Minecraft var1, float var2, long var3, float var5) {
      Window var6 = var1.getWindow();
      int var7 = Math.max(1, Math.round(var6.getHeight() / var2));
      float var8 = 1.0F - (1.0F - shown) * (1.0F - shown);
      int var9 = Math.round((8.0F - (1.0F - var8) * 14.0F) * var2);
      int var10 = Math.round(Math.max(150.0F, var7 * 0.4F) * var2);
      FLPVPixelCanvas var11 = FLPVPixelCanvas.anchored(var0.getGuiGraphics(), var9, var10, 182, 140, var2);
      var11.begin();

      try {
         var11.alpha = var8;
         FLPVMilUi.plate(var11, 0.0F, 0.0F, 182.0F, 140.0F, 2, FLPVMilUi.TONE_PANEL);
         FLPVMilUi.tile(var11, 5.0F, 5.0F, 17, -2307672, ICON_RETICLE, null, 1);
         var11.text("ТИР", 27.0F, 4.0F, 10.0F, 7.5F, -3094857);
         var11.text(shots == 0 ? "ГОТОВ К СТРЕЛЬБЕ" : "СЕРИЯ", 27.0F, 14.0F, 8.0F, 5.0F, shots == 0 ? -8529089 : -7634833);
         String var12 = gunName;
         if (!var12.isEmpty()) {
            float var13 = 86.0F;
            if (var11.textWidth(var12, 5.2F) > var13) {
               var12 = shorten(var11, var12, var13);
            }

            var11.text(var12, 0.0F, 6.0F, 175.0F, 10.0F, FLPVPixelCanvas.Align.RIGHT, 5.2F, -7634833);
         }

         var11.rect(5.0F, 26.0F, 172.0F, 1.0F, -14014943);
         drawCard(var11, 6.0F, 31.0F, var3);
         float var22 = 62.0F;
         float var14 = 182.0F - var22 - 7.0F;
         row(var11, var22, 31.0F, var14, "ВЫСТРЕЛЫ", sShots, flash(-3094857, shotsFlashAt, var3));
         row(var11, var22, 44.0F, var14, "ПОПАДАНИЯ", sHits, flash(-3094857, hitsFlashAt, var3));
         float var15 = shots == 0 ? 0.0F : (float)hits / shots;
         accShown = accShown + (var15 - accShown) * Math.min(1.0F, var5 * 8.0F);
         int var16 = shots == 0 ? -7634833 : (var15 >= 0.7F ? -8529089 : (var15 >= 0.4F ? -998837 : -91574));
         row(var11, var22, 57.0F, var14, "ТОЧНОСТЬ", sAcc, var16);
         FLPVMilUi.gauge(var11, var22, 69.0F, var14, 6.0F, accShown, var16 == -7634833 ? -2307672 : var16, 4);
         row(var11, var22, 78.0F, var14, "ОЧКИ / СРЕДН.", sPoints, -3094857);
         row(var11, var22, 91.0F, var14, "КУЧНОСТЬ", sGroup, group < 0 ? -7634833 : (group <= 15 ? -8529089 : (group <= 30 ? -998837 : -3094857)));
         int var17 = shots == 0 ? 0 : (int)((Math.min(var3, lastActivity + 1000L) - seriesStart) / 1000L);
         if (var17 != timeShown) {
            timeShown = var17;
            sTime = var17 / 60 + ":" + (var17 % 60 < 10 ? "0" : "") + var17 % 60;
         }

         row(var11, var22, 104.0F, var14, "ВРЕМЯ", sTime, -3094857);
         var11.rect(5.0F, 120.0F, 172.0F, 15.0F, -15527665);
         float var18 = lastHitAt == 0L ? 0.0F : Math.max(0.0F, 1.0F - (float)(var3 - lastHitAt) / 600.0F);
         if (var18 > 0.0F) {
            var11.rect(5.0F, 120.0F, 172.0F, 15.0F, FLPVPixelCanvas.withAlpha(lastColor, 0.22F * var18));
         }

         var11.rect(5.0F, 120.0F, 2.0F, 15.0F, sLast.isEmpty() ? -12962771 : lastColor);
         if (sLast.isEmpty()) {
            var11.text("Огонь по мишеням: очки над целью", 10.0F, 120.0F, 168.0F, 15.0F, FLPVPixelCanvas.Align.LEFT, 5.0F, -7634833);
         } else {
            var11.text("ПОСЛЕДНИЙ", 10.0F, 120.0F, 60.0F, 15.0F, FLPVPixelCanvas.Align.LEFT, 5.0F, -7634833);
            var11.text(sLast, 0.0F, 120.0F, 173.0F, 15.0F, FLPVPixelCanvas.Align.RIGHT, 7.0F, lastColor);
         }

         var11.alpha = 1.0F;
      } finally {
         var11.end();
      }
   }

   private static int flash(int var0, long var1, long var3) {
      long var5 = var3 - var1;
      return var1 != 0L && var5 <= 350L ? FLPVPixelCanvas.mix(-998837, var0, (float)var5 / 350.0F) : var0;
   }

   private static void row(FLPVPixelCanvas var0, float var1, float var2, float var3, String var4, String var5, int var6) {
      var0.text(var4, var1, var2, var3, 12.0F, FLPVPixelCanvas.Align.LEFT, 5.0F, -7634833);
      var0.text(var5, var1, var2, var3, 12.0F, FLPVPixelCanvas.Align.RIGHT, 7.0F, var6);
   }

   private static String shorten(FLPVPixelCanvas var0, String var1, float var2) {
      int var3 = var1.length();

      while (var3 > 1 && var0.textWidth(var1.substring(0, var3) + "..", 5.2F) > var2) {
         var3--;
      }

      return var1.substring(0, var3) + "..";
   }

   private static void drawCard(FLPVPixelCanvas var0, float var1, float var2, long var3) {
      var0.rect(var1, var2, 50.0F, 74.0F, -15922166);
      var0.outlineThin(var1, var2, 50.0F, 74.0F, -13291478);
      float var5 = var1 + 25.0F;
      float var6 = var2 + 4.0F + 32.447998F;
      int var7 = -13354706;
      int var8 = -11775687;
      int var9 = 1441325768;
      var0.rect(var5 - 9.0F, var6 - 32.447998F, 18.0F, 17.0F, var7);
      var0.rect(var5 - 15.0F, var6 - 11.327997F, 30.0F, 37.44F, var7);
      var0.rect(var5 - 12.0F, var6 - 14.448F, 24.0F, 43.44F, var7);
      float var10 = 10.5F;
      var0.rect(var5 - var10, var6 - var10, var10 * 2.0F, var10 * 2.0F, var8);
      var0.ring(var5, var6, 0.0F, 1.92F, -1997487541);

      for (byte var11 = 3; var11 <= 7; var11 += 2) {
         var0.ring(var5, var6, 0.04F * var11 * 48.0F - 0.35F, 0.04F * var11 * 48.0F + 0.35F, var9);
      }

      var0.rect(var5 - 0.5F, var2 + 2.0F, 1.0F, 70.0F, 536870911);
      var0.rect(var1 + 2.0F, var6 - 0.5F, 46.0F, 1.0F, 536870911);
      int var23 = Math.min(inSeries, 10);
      float var12 = var0.alpha;

      for (int var13 = var23 - 1; var13 >= 0; var13--) {
         int var14 = Math.floorMod(next - 1 - var13, 16);
         if (!PELLET[var14] || var13 <= 0) {
            float var15 = Math.max(var1 + 1.5F, Math.min(var1 + 50.0F - 1.5F, var5 + OX[var14] * 48.0F));
            float var16 = Math.max(var2 + 1.5F, Math.min(var2 + 74.0F - 1.5F, var6 - OY[var14] * 48.0F));
            int var17 = colorOf(SCORE[var14], HEAD[var14]);
            var0.alpha = var12 * (var13 == 0 ? 1.0F : 0.85F - var13 * 0.05F);
            float var18 = var13 == 0 ? 1.5F : 1.0F;
            var0.rect(var15 - var18 - 0.5F, var16 - var18 - 0.5F, var18 * 2.0F + 1.0F, var18 * 2.0F + 1.0F, -872415232);
            var0.rect(var15 - var18, var16 - var18, var18 * 2.0F, var18 * 2.0F, var17);
            if (var13 == 0) {
               long var19 = var3 - AT[var14];
               if (var19 < 700L) {
                  float var21 = (float)var19 / 700.0F;
                  var0.alpha = var12 * (1.0F - var21);
                  float var22 = 2.0F + var21 * 6.0F;
                  var0.ring(var15, var16, var22 - 0.6F, var22, var17);
               }
            }
         }
      }

      var0.alpha = var12;
      var0.text("10 ПОСЛ.", var1, var2 + 74.0F + 1.0F, 50.0F, 8.0F, FLPVPixelCanvas.Align.CENTER, 4.4F, -7634833);
   }

   private static void drawMarks(Post var0, Minecraft var1, float var2, long var3) {
      Window var5 = var1.getWindow();
      int var6 = Math.max(1, Math.round(var5.getWidth() / var2));
      int var7 = Math.max(1, Math.round(var5.getHeight() / var2));
      FLPVPixelCanvas var8 = FLPVPixelCanvas.anchored(var0.getGuiGraphics(), 0, 0, var6, var7, var2);
      var8.begin();

      try {
         long var9 = var3 - lastHitAt;
         if (var9 < 320L) {
            float var11 = (float)var9 / 320.0F;
            var8.alpha = 1.0F - var11 * var11;
            float var12 = var5.getWidth() / var2 / 2.0F;
            float var13 = var5.getHeight() / var2 / 2.0F;
            float var14 = 3.0F + var11 * 2.5F;
            float var15 = var14 + 3.5F;

            for (int var16 = 0; var16 < 4; var16++) {
               float var17 = (var16 & 1) == 0 ? -0.7071F : 0.7071F;
               float var18 = var16 < 2 ? -0.7071F : 0.7071F;
               var8.line(var12 + var17 * var14, var13 + var18 * var14, var12 + var17 * var15, var13 + var18 * var15, 1.0F, lastColor);
            }
         }

         if (var3 - viewAt < 500L) {
            int var31 = var5.getWidth();
            int var32 = var5.getHeight();
            int var33 = 0;

            for (int var34 = 0; var34 < stored; var34++) {
               int var35 = slot(var34);
               long var36 = var3 - AT[var35];
               if (var36 >= 1500L) {
                  break;
               }

               if (!PELLET[var35] && !shownOver(var35, var33)) {
                  DRAWN[var33++] = KEY[var35];
                  float var37 = (float)var36 / 1500.0F;
                  double var19 = 0.55 + 0.35 * (1.0 - (1.0 - var37) * (1.0 - var37));
                  TMP.set((float)(HX[var35] - camX), (float)(HY[var35] + var19 - camY), (float)(HZ[var35] - camZ), 1.0F);
                  VIEW.transform(TMP);
                  PROJ.transform(TMP);
                  if (!(TMP.w <= 0.05F)) {
                     float var21 = (TMP.x / TMP.w * 0.5F + 0.5F) * var31 / var2;
                     float var22 = (0.5F - TMP.y / TMP.w * 0.5F) * var32 / var2;
                     if (!(var21 < -40.0F) && !(var22 < -40.0F) && !(var21 > var6 + 40) && !(var22 > var7 + 40)) {
                        float var23 = Math.min(1.0F, (float)var36 / 90.0F);
                        float var24 = var36 > 1050L ? (float)(1500L - var36) / 450.0F : 1.0F;
                        var8.alpha = var23 * var24;
                        int var25 = colorOf(SCORE[var35], HEAD[var35]);
                        String var26 = HEAD[var35] ? "ГОЛОВА" : String.valueOf(SCORE[var35]);
                        float var27 = HEAD[var35] ? 8.5F : (SCORE[var35] >= 10 ? 12.5F : 10.5F);
                        shadowText(var8, var26, var21 - 50.0F, var22 - 15.0F, 100.0F, 15.0F, var27, var25);
                        shadowText(var8, Math.round(DIST[var35]) + " м", var21 - 50.0F, var22 + 1.0F, 100.0F, 9.0F, 5.4F, -2108220);
                     }
                  }
               }
            }
         }

         var8.alpha = 1.0F;
      } finally {
         var8.end();
      }
   }

   private static boolean shownOver(int var0, int var1) {
      for (int var2 = 0; var2 < var1; var2++) {
         if (DRAWN[var2] == KEY[var0]) {
            return true;
         }
      }

      return false;
   }

   private static void shadowText(FLPVPixelCanvas var0, String var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      float var8 = var0.alpha;
      var0.alpha = var8 * 0.8F;
      var0.text(var1, var2 + 0.8F, var3 + 0.8F, var4, var5, FLPVPixelCanvas.Align.CENTER, var6, -16777216);
      var0.alpha = var8;
      var0.text(var1, var2, var3, var4, var5, FLPVPixelCanvas.Align.CENTER, var6, var7);
   }
}
