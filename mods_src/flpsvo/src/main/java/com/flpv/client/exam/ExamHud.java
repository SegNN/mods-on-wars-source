package com.flpv.client.exam;

import com.flpv.FLPV;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.hud.ExamKeys;
import com.flpv.client.kpk.MinimapHud;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.FLPVWorldProjection;
import com.flpv.client.ui.MineText;
import com.flpv.ivf.IvfFleet;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ExamHud {
   private static final long EXIT_HOLD_MS = 10000L;
   private static final int GOLD = -998837;
   private static final int EDGE = -267120630;
   private static final int OK = -6501508;
   private static final int W = 186;
   private static final int PAD = 8;
   private static long shiftFrom;
   private static boolean exitSent;
   private static int ticks;
   private static double lastX;
   private static double lastZ;
   private static double moveX;
   private static double moveZ;
   private static double speed;
   private static double gone;
   private static double startY = Double.NaN;
   private static double best = 1.0E9;
   private static boolean haveLast;
   private static boolean engineAsked;
   private static int bestFor = -1;
   private static long landFrom;
   private static String head = "";
   private static String title = "";
   private static String metres = "";
   private static String clock = "";
   private static String notes = "";
   private static String mark = "";
   private static List<String> say = List.of();
   private static boolean amber;
   private static boolean late;
   private static List<ExamGuide.Row> keys = List.of();
   private static int landing = -1;
   private static int wrapUnit;
   private static float shownH;
   private static float upTo;
   private static float quiet = 1.0F;
   private static long lastNanos;
   private static final String SLOW = "Медленнее %s м/с";
   private static final String EXIT = "Выйти: держать %s 10 с";
   private static List<String[]> end = List.of();
   private static int endUnit;

   private ExamHud() {
   }

   static void began() {
      engineAsked = false;
      haveLast = false;
      moveZ = 0.0;
      moveX = 0.0;
      gone = 0.0;
      speed = 0.0;
      startY = Double.NaN;
      bestFor = -1;
      landFrom = 0L;
      upTo = 0.0F;
      shownH = 0.0F;
      ticks = 0;
      landing = -1;
   }

   static void ended() {
      landFrom = 0L;
      landing = -1;
      shiftFrom = 0L;
      exitSent = false;
      end = List.of();
   }

   static float landed(long var0) {
      return landFrom == 0L ? 0.0F : Mth.clamp((float)(var0 - landFrom) / (1000.0F * Math.max(1, ExamClient.landSeconds)), 0.0F, 1.0F);
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && ExamClient.active) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.level != null) {
            try {
               shiftExit(var1, System.currentTimeMillis());
               measure(var1);
               if (ticks++ % 2 == 0) {
                  words(var1, System.currentTimeMillis());
               }
            } catch (Throwable var3) {
               FLPV.LOGGER.error("Exam HUD failed", var3);
               ExamClient.active = false;
            }
         }
      }
   }

   private static void measure(Minecraft var0) {
      Entity var1 = var0.player.getRootVehicle();
      double var2 = var1.getX();
      double var4 = var1.getZ();
      if (haveLast) {
         double var6 = var2 - lastX;
         double var8 = var4 - lastZ;
         double var10 = Math.sqrt(var6 * var6 + var8 * var8);
         if (var10 < 20.0) {
            moveX = moveX + (var6 - moveX) * 0.35;
            moveZ = moveZ + (var8 - moveZ) * 0.35;
            gone += var10;
         }

         speed = Math.sqrt(moveX * moveX + moveZ * moveZ) * 20.0;
      }

      haveLast = true;
      lastX = var2;
      lastZ = var4;
      if (ExamClient.kind == 3) {
         if (ExamClient.phase == 1 && var1 != var0.player && Double.isNaN(startY)) {
            startY = var1.getY();
         }

         if (ExamKeys.down("key.ivf_helicopter.engine_1") || ExamKeys.down("key.ivf_helicopter.engine_2")) {
            engineAsked = true;
         }
      }
   }

   private static double heading(Minecraft var0) {
      Entity var1 = var0.player.getVehicle();
      if (var1 != null && ExamClient.kind == 2) {
         double[] var2 = IvfFleet.renderedPose(var0.player.getRootVehicle(), 1.0F);
         if (var2 != null && var2.length >= 7) {
            double var3 = 2.0 * (var2[3] * var2[5] + var2[4] * var2[6]);
            double var5 = 1.0 - 2.0 * (var2[3] * var2[3] + var2[4] * var2[4]);
            if (var3 * var3 + var5 * var5 > 0.001) {
               return Math.toDegrees(Math.atan2(var5, var3)) - 90.0;
            }
         }
      }

      return var1 != null && speed > 3.0 && ExamClient.kind != 3 ? Math.toDegrees(Math.atan2(moveZ, moveX)) - 90.0 : var0.gameRenderer.getMainCamera().getYRot();
   }

   private static String clock(int var0) {
      return var0 / 60 + ":" + (var0 % 60 < 10 ? "0" : "") + var0 % 60;
   }

   private static String name(int var0) {
      return switch (var0) {
         case 1 -> "Экзамен: оружие";
         case 2 -> "Экзамен: вождение";
         case 3 -> "Экзамен: авиация";
         default -> "Полоса препятствий";
      };
   }

   private static void words(Minecraft var0, long var1) {
      int var3 = ExamClient.kind;
      int var4 = Math.max(0, ExamClient.secondsLeft - (int)((var1 - ExamClient.stateAt) / 1000L));
      head = name(var3);
      clock = clock(var4);
      late = var4 < 60;
      amber = false;
      landing = -1;
      mark = "";
      metres = "";
      keys = List.of();
      notes = note(ExamClient.outs, ExamClient.flips);
      ExamMarkers.Route var6 = ExamMarkers.route();
      String var5;
      if (var3 == 1) {
         boolean var7 = ExamClient.p1 < ExamClient.n1;
         title = ExamClient.n2 <= 0 ? "Стрельба" : (var7 ? "Ствол 1 из 2" : "Ствол 2 из 2");
         var5 = "Бейте по мишеням, осталось попаданий: " + (var7 ? ExamClient.n1 - ExamClient.p1 : Math.max(0, ExamClient.n2 - ExamClient.p2));
         if (var1 - ExamClient.startedAt < 25000L) {
            keys = ExamGuide.keys(var3);
         }
      } else if (ExamClient.phase == 0) {
         title = var3 == 3 ? "Вертолёт подаётся" : "Машина подаётся";
         var5 = "Подождите: вас посадят на место " + (var3 == 3 ? "пилота" : "водителя");
      } else if (var6 != null && !var6.preview() && var6.next() <= var6.last()) {
         var5 = way(var0, var6, var3, var1);
      } else {
         title = head;
         var5 = ExamClient.task;
      }

      if (ExamClient.flipped) {
         var5 = "Техника на боку: сейчас её поставят на колёса";
         amber = true;
      }

      wrap(var5);
   }

   private static String note(int var0, int var1) {
      return var0 + var1 == 0
         ? ""
         : "Ошибки: " + (var0 > 0 ? "выезд из зоны " + var0 : "") + (var0 > 0 && var1 > 0 ? ", " : "") + (var1 > 0 ? "переворот " + var1 : "");
   }

   private static String way(Minecraft var0, ExamMarkers.Route var1, int var2, long var3) {
      Entity var5 = var0.player.getRootVehicle();
      int var6 = Math.max(0, var1.next());
      int var7 = var1.last();
      double var8 = var1.x()[var6] - var5.getX();
      double var10 = var1.y()[var6] - var5.getY();
      double var12 = var1.z()[var6] - var5.getZ();
      double var14 = Math.sqrt(var8 * var8 + var12 * var12);
      boolean var16 = var6 == var7;
      int var17 = var2 == 4 ? 1 : 0;
      String var18 = var6 + 1 - var17 + " из " + (var7 - var17);
      title = var2 == 3 ? (var16 ? "Посадка" : "Кольцо " + var18) : (var16 ? "Финиш" : (var2 == 2 ? "Ворота " : "Метка ") + var18);
      mark = var2 == 3 ? (var16 ? "Посадка" : "Кольцо " + (var6 + 1)) : (var16 ? "Финиш" : (var2 == 2 ? "Ворота " : "Метка ") + (var6 + 1 - var17));
      metres = Math.round(Math.sqrt(var14 * var14 + var10 * var10)) + " м";
      double var19 = var14 < 1.0 ? 0.0 : Mth.wrapDegrees(Math.toDegrees(Math.atan2(var12, var8)) - 90.0 - heading(var0));
      if (ExamClient.warn < 0 && var1.corridor() > 0.0F) {
         double var21 = var1.corridor() - off(var1, var5.getX(), var5.getZ());
         if (var21 < Math.max(3.0, var1.corridor() * 0.2)) {
            amber = true;
            return "Край зоны через " + Math.max(1L, Math.round(var21)) + " м: вернитесь на линию меток";
         }
      }

      if (var2 == 3 && !Double.isNaN(startY) && var6 == 0 && var5.getY() - startY < 4.0 && var14 > var1.markR()) {
         return takeOff(var5);
      } else if (var2 == 3 && var16) {
         return land(var1, var5, var14, Math.abs(var10), var19, var3);
      } else {
         landFrom = 0L;
         if (bestFor != var6) {
            bestFor = var6;
            best = 1.0E9;
         }

         double var27 = var2 == 3 ? Math.sqrt(var14 * var14 + var10 * var10) : var14;
         double var23 = var16 ? var1.finalR() : var1.markR();
         best = Math.min(best, var27);
         if (best < var23 * 3.0 && var27 > best + var23 * 1.2) {
            amber = true;
            return var2 == 3
               ? "Мимо кольца: развернитесь и пройдите сквозь него"
               : (var2 == 2 ? "Мимо ворот: вернитесь и проедьте между столбами" : "Мимо метки: вернитесь к ней");
         } else if (var2 != 3) {
            if (var2 == 2 && gone < 3.0 && var6 == 0) {
               keys = ExamGuide.keys(var2);
               return "Заведите двигатель и поезжайте к светлым воротам";
            } else if (var16) {
               return ExamGuide.turn(var19) + ": " + (var2 == 2 ? "заедьте" : "забегите") + " в клетчатый круг";
            } else if (var2 == 2 && snake(var1, var6)) {
               return "Змейка: повороты идут по очереди в разные стороны";
            } else {
               double var28 = var1.turn(var6);
               return ExamGuide.turn(var19)
                  + (Math.abs(var28) > 30.0 ? (var2 == 2 ? ", за воротами " : ", потом ") + (var28 > 0.0 ? "направо" : "налево") : "");
            }
         } else {
            if (var6 < 2) {
               keys = airKeys();
            }

            String var25 = var10 > 4.0 ? ", выше на " + Math.round(var10) + " м" : (var10 < -4.0 ? ", ниже на " + Math.round(-var10) + " м" : "");
            return var25.isEmpty() && Math.abs(var19) < 12.0 ? "Прямо, сквозь кольцо" : ExamGuide.turn(var19) + var25;
         }
      }
   }

   private static List<ExamGuide.Row> airKeys() {
      List var0 = ExamGuide.keys(3);
      return var0.size() > 2 ? var0.subList(1, var0.size() - 1) : var0;
   }

   private static String takeOff(Entity var0) {
      String var1 = ExamGuide.up();
      String var2 = ExamGuide.engine();
      if (!engineAsked && var0.getY() - startY < 0.6) {
         title = "Запуск";
         if (var2 != null) {
            keys = List.of(new ExamGuide.Row("Запустить двигатели", var2));
         }

         return "Запустите двигатели: винт раскручивается не сразу";
      } else {
         title = "Взлёт";
         ArrayList var3 = new ArrayList();
         if (var1 != null) {
            var3.add(new ExamGuide.Row("Вверх", var1));
         }

         if (ExamGuide.down() != null) {
            var3.add(new ExamGuide.Row("Вниз", ExamGuide.down()));
         }

         if (ExamGuide.hover() != null) {
            var3.add(new ExamGuide.Row("Висеть на месте", ExamGuide.hover()));
         }

         keys = var3;
         return "Держите вверх, пока вертолёт не оторвётся от земли";
      }
   }

   private static String land(ExamMarkers.Route var0, Entity var1, double var2, double var4, double var6, long var8) {
      int var10 = ExamClient.landMask;
      double var11 = Math.sqrt(speed * speed + Math.pow((var1.getY() - var1.yo) * 20.0, 2.0));
      landing = var10 >= 0 ? var10 : (var2 <= var0.finalR() ? 1 : 0) | (var4 <= 4.0 ? 2 : 0) | (var11 <= ExamClient.landSpeed ? 4 : 0);
      ArrayList var13 = new ArrayList();
      if (ExamGuide.down() != null) {
         var13.add(new ExamGuide.Row("Вниз", ExamGuide.down()));
      }

      if (ExamGuide.hover() != null) {
         var13.add(new ExamGuide.Row("Висеть на месте", ExamGuide.hover()));
      }

      keys = var13;
      if (landing == 7) {
         if (landFrom == 0L) {
            landFrom = var8;
         }

         return "Держите так " + ExamClient.landSeconds + " с";
      } else {
         landFrom = 0L;
         if ((landing & 1) == 0) {
            return ExamGuide.turn(var6) + ", к площадке с буквой H";
         } else {
            return (landing & 4) == 0 ? "Гасите скорость над площадкой" : "Плавно вниз, до самой земли";
         }
      }
   }

   private static boolean snake(ExamMarkers.Route var0, int var1) {
      for (int var2 = Math.max(0, var1 - 1); var2 <= var1; var2++) {
         double var3 = var0.turn(var2);
         double var5 = var0.turn(var2 + 1);
         double var7 = var0.turn(var2 + 2);
         if (Math.abs(var3) > 20.0
            && Math.abs(var5) > 20.0
            && Math.abs(var7) > 20.0
            && var3 * var5 < 0.0
            && var5 * var7 < 0.0
            && Math.hypot(var0.x()[var1 + 1] - var0.x()[var1], var0.z()[var1 + 1] - var0.z()[var1]) < 40.0) {
            return true;
         }
      }

      return false;
   }

   private static double off(ExamMarkers.Route var0, double var1, double var3) {
      double var5 = 1.0E9;
      double var7 = var0.startX();
      double var9 = var0.startZ();

      for (int var11 = 0; var11 <= var0.last(); var11++) {
         double var12 = var0.x()[var11] - var7;
         double var14 = var0.z()[var11] - var9;
         double var16 = var12 * var12 + var14 * var14;
         double var18 = var16 < 1.0E-9 ? 0.0 : Mth.clamp(((var1 - var7) * var12 + (var3 - var9) * var14) / var16, 0.0, 1.0);
         var5 = Math.min(var5, Math.hypot(var7 + var12 * var18 - var1, var9 + var14 * var18 - var3));
         var7 = var0.x()[var11];
         var9 = var0.z()[var11];
      }

      return var5;
   }

   private static void wrap(String var0) {
      say = lines(var0, 170.0F, 3);
   }

   private static List<String> lines(String var0, float var1, int var2) {
      ArrayList var3 = new ArrayList();
      StringBuilder var4 = new StringBuilder();
      int var5 = BattleHud.unit();

      for (String var9 : var0.split(" ")) {
         if (var4.length() > 0 && MineText.width(var4 + " " + var9, 7.0F, var5) > var1) {
            var3.add(var4.toString());
            var4.setLength(0);
            if (var3.size() == var2) {
               return var3;
            }
         }

         if (var4.length() > 0) {
            var4.append(' ');
         }

         var4.append(var9);
      }

      if (var4.length() > 0) {
         var3.add(var4.toString());
      }

      return var3;
   }

   private static void shiftExit(Minecraft var0, long var1) {
      int var3 = ExamClient.kind;
      if ((var3 == 2 || var3 == 3) && var0.screen == null && var0.options.keyShift.isDown()) {
         if (shiftFrom == 0L) {
            shiftFrom = var1;
         }

         if (var1 - shiftFrom >= 10000L && !exitSent) {
            exitSent = true;
            AppsClient.send("exam", 3, var0x -> {});
         }
      } else {
         shiftFrom = 0L;
         exitSent = false;
      }
   }

   @SubscribeEvent
   public static void onRenderGui(Post var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null && var1.level != null && !var1.options.hideGui) {
         boolean var2 = ExamMarkers.route() != null || ExamMarkers.courseStart() != null;
         if (ExamClient.active() || var2) {
            GuiGraphics var3 = var0.getGuiGraphics();
            long var4 = System.currentTimeMillis();
            long var6 = System.nanoTime();
            float var8 = Mth.clamp((float)(var6 - lastNanos) / 1.0E9F, 0.0F, 0.1F);
            lastNanos = var6;
            BattleHud.push(var3);

            try {
               RenderSystem.disableDepthTest();
               int var9 = BattleHud.width();
               int var10 = BattleHud.height();
               if (var1.screen == null && var2) {
                  pointer(var1, var3, var9, var10, var0.getPartialTick(), var8, var4);
               }

               if (ExamClient.active) {
                  if (wrapUnit != BattleHud.unit()) {
                     wrapUnit = BattleHud.unit();
                     words(var1, var4);
                  }

                  card(var3, var10, var8, var4);
                  warning(var3, var9, var10, var4);
               } else if (ExamClient.active()) {
                  result(var3, var9, var10, var4);
               }
            } catch (Throwable var14) {
               FLPV.LOGGER.error("Exam HUD failed", var14);
               ExamClient.active = false;
               ExamClient.endAt = 0L;
               ExamMarkers.clear();
            } finally {
               RenderSystem.enableDepthTest();
               BattleHud.pop(var3);
            }
         }
      }
   }

   public static boolean onTheRight() {
      return ExamClient.active && (ExamClient.kind == 2 || ExamClient.kind == 3);
   }

   private static int top(int var0) {
      return Math.max(34, Math.round(var0 * 0.09F));
   }

   private static void card(GuiGraphics var0, int var1, float var2, long var3) {
      float var5 = Mth.clamp((float)(var3 - ExamClient.startedAt) / 300.0F, 0.0F, 1.0F);
      float var6 = var5 * (2.0F - var5);
      boolean var7 = onTheRight();
      int var8 = Math.round((1.0F - var6) * 14.0F);
      int var9 = var7 ? BattleHud.width() - 8 - 186 + var8 : 8 - var8;
      int var10 = var7 ? Math.max(top(var1), Math.round(MinimapHud.bottom(Minecraft.getInstance()) / BattleHud.unit()) + 4) : top(var1);
      boolean var11 = ExamClient.kind == 1;
      int var12 = keys.size();
      int var13 = landing >= 0 ? 3 : 0;
      long var14 = shiftFrom == 0L ? 0L : var3 - shiftFrom;
      boolean var16 = var14 > 400L;
      boolean var17 = var3 - ExamClient.startedAt < 20000L || var11;
      float var18 = 34
         + (var11 ? 26 : 9)
         + say.size() * 9
         + (var12 > 0 ? 5 + var12 * 13 : 0)
         + (var13 > 0 ? 4 + var13 * 10 : 0)
         + (var12 + var13 > 0 ? 3 : 0)
         + (notes.isEmpty() ? 0 : 10)
         + (var16 ? 15 : (var17 ? 10 : 0))
         + 3;
      shownH = shownH <= 0.0F ? var18 : shownH + (var18 - shownH) * (1.0F - (float)Math.exp(-var2 * 16.0F));
      BattleHud.plate(var0, var9, var10, 186, Math.round(shownH), BattleHud.fade(-2307672, var6), 620756991);
      int var19 = var9 + 8;
      int var20 = var9 + 186 - 8;
      int var21 = var10 + 7;
      BattleHud.small(var0, head, var19, var21 + BattleHud.smallDrop(), BattleHud.fade(-2307672, var6), true);
      float var22 = late ? 0.6F + 0.4F * Math.abs(Mth.sin((float)var3 / 260.0F)) : 1.0F;
      BattleHud.text(var0, clock, var20 - BattleHud.width(clock), var21, BattleHud.fade(late ? -46532 : -1, var6 * var22), true);
      var21 += 14;
      float var23 = Mth.clamp(1.0F - (float)(var3 - ExamMarkers.passedAt()) / 700.0F, 0.0F, 1.0F);
      int var24 = 170 - (metres.isEmpty() ? 0 : BattleHud.width(metres) + 8);
      BattleHud.text(
         var0, BattleHud.fit(title, var24), var19, var21, BattleHud.fade(var23 > 0.0F && metres.length() > 0 ? mix(-1, -6501508, var23) : -1, var6), true
      );
      if (!metres.isEmpty()) {
         BattleHud.text(var0, metres, var20 - BattleHud.width(metres), var21, BattleHud.fade(-998837, var6), true);
      }

      var21 += 13;
      if (var11) {
         var21 = gun(var0, ExamClient.label1, ExamClient.p1, ExamClient.n1, var19, var20, var21, var6);
         var21 = gun(var0, ExamClient.label2, ExamClient.p2, ExamClient.n2, var19, var20, var21, var6);
      } else {
         steps(var0, var19, var20, var21, var6, var2, var3);
         var21 += 9;
      }

      for (String var26 : say) {
         BattleHud.small(var0, var26, var19, var21, BattleHud.fade(amber ? -998837 : -3094857, var6), true);
         var21 += 9;
      }

      if (var12 > 0) {
         var21 += 5;
         int var38 = 0;

         for (ExamGuide.Row var27 : keys) {
            var38 = Math.max(var38, capsWidth(var27));
         }

         for (ExamGuide.Row var42 : keys) {
            int var28 = var19;

            for (String var32 : var42.caps()) {
               ExamKeys.keycap(var0, var32, var28, var21, var6);
               var28 += ExamKeys.capWidth(var32) + 2;
            }

            BattleHud.small(var0, var42.text(), var19 + var38 + 5, var21 + 3, BattleHud.fade(-1, var6), true);
            var21 += 13;
         }
      }

      if (var13 > 0) {
         var21 += 4;
         check(var0, var19, var21, (landing & 1) != 0, "Над площадкой", var6);
         check(var0, var19, var21 + 10, (landing & 2) != 0, "У самой земли", var6);
         check(
            var0,
            var19,
            var21 + 20,
            (landing & 4) != 0,
            "Медленнее %s м/с".formatted(Float.toString(Math.round(ExamClient.landSpeed * 10.0F) / 10.0F).replace('.', ',')),
            var6
         );
         var21 += 30;
      }

      if (var12 + var13 > 0) {
         var21 += 3;
      }

      if (!notes.isEmpty()) {
         BattleHud.small(var0, notes, var19, var21, BattleHud.fade(-998837, var6), true);
         var21 += 10;
      }

      if (var16) {
         int var39 = (int)Math.max(0L, (10000L - var14 + 999L) / 1000L);
         BattleHud.small(
            var0, exitSent ? "Выходим с экзамена" : "Выход с экзамена: держите ещё " + var39 + " с", var19, var21, BattleHud.fade(-46532, var6), true
         );
         bar(var0, var19, var21 + 9, var20, (float)var14 / 10000.0F, -46532, var6);
      } else if (var17) {
         BattleHud.small(
            var0,
            var11 ? "Выйти с экзамена: /exitexam" : (ExamClient.kind == 4 ? "Только бегом, без техники" : "Выйти: держать %s 10 с".formatted(shift())),
            var19,
            var21,
            BattleHud.fade(-6056318, var6),
            true
         );
      }
   }

   private static String shift() {
      String var0 = ExamKeys.of(Minecraft.getInstance().options.keyShift);
      return var0 == null ? "SHIFT" : var0;
   }

   private static int capsWidth(ExamGuide.Row var0) {
      int var1 = -2;

      for (String var5 : var0.caps()) {
         var1 += ExamKeys.capWidth(var5) + 2;
      }

      return var1;
   }

   private static int gun(GuiGraphics var0, String var1, int var2, int var3, int var4, int var5, int var6, float var7) {
      if (var3 <= 0) {
         return var6;
      } else {
         boolean var8 = var2 >= var3;
         String var9 = Math.min(var2, var3) + " из " + var3;
         BattleHud.small(
            var0,
            MineText.fit(var1, 7.0F, BattleHud.unit(), var5 - var4 - BattleHud.smallWidth(var9) - 6),
            var4,
            var6,
            BattleHud.fade(var8 ? -6501508 : -1, var7),
            true
         );
         BattleHud.small(var0, var9, var5 - BattleHud.smallWidth(var9), var6, BattleHud.fade(var8 ? -6501508 : -998837, var7), true);
         bar(var0, var4, var6 + 8, var5, (float)var2 / var3, var8 ? -6501508 : -998837, var7);
         return var6 + 13;
      }
   }

   private static void bar(GuiGraphics var0, int var1, int var2, int var3, float var4, int var5, float var6) {
      var0.fill(var1, var2, var3, var2 + 2, BattleHud.fade(956301311, var6));
      var0.fill(var1, var2, var1 + Math.round((var3 - var1) * Mth.clamp(var4, 0.0F, 1.0F)), var2 + 2, BattleHud.fade(var5, var6));
   }

   private static void steps(GuiGraphics var0, int var1, int var2, int var3, float var4, float var5, long var6) {
      int var8 = Math.max(1, ExamClient.n1);
      int var9 = Math.min(var8, ExamClient.p1);
      upTo = upTo + (var9 - upTo) * (1.0F - (float)Math.exp(-var5 * 10.0F));
      int var10 = var2 - var1;
      if (var8 > 24) {
         bar(var0, var1, var3, var2, upTo / var8, -998837, var4);
      } else {
         float var11 = (var10 + 2.0F) / var8;
         float var12 = 0.35F + 0.35F * Math.abs(Mth.sin((float)var6 / 420.0F));

         for (int var13 = 0; var13 < var8; var13++) {
            int var14 = var1 + Math.round(var13 * var11);
            int var15 = var1 + Math.round((var13 + 1) * var11) - 2;
            var0.fill(var14, var3, var15, var3 + 3, BattleHud.fade(956301311, var4));
            float var16 = Mth.clamp(upTo - var13, 0.0F, 1.0F);
            if (var13 == var9) {
               var0.fill(var14, var3, var15, var3 + 3, BattleHud.fade(-998837, var4 * var12));
            }

            if (var16 > 0.02F) {
               var0.fill(var14, var3, var14 + Math.round((var15 - var14) * var16), var3 + 3, BattleHud.fade(-998837, var4));
            }
         }
      }
   }

   private static void check(GuiGraphics var0, int var1, int var2, boolean var3, String var4, float var5) {
      int var6 = BattleHud.fade(var3 ? -6501508 : -7700624, var5);
      var0.fill(var1, var2, var1 + 6, var2 + 1, var6);
      var0.fill(var1, var2 + 5, var1 + 6, var2 + 6, var6);
      var0.fill(var1, var2 + 1, var1 + 1, var2 + 5, var6);
      var0.fill(var1 + 5, var2 + 1, var1 + 6, var2 + 5, var6);
      if (var3) {
         var0.fill(var1 + 2, var2 + 2, var1 + 4, var2 + 4, var6);
      }

      BattleHud.small(var0, var4, var1 + 11, var2 + 0.5F, BattleHud.fade(var3 ? -6501508 : -1, var5), true);
   }

   private static int mix(int var0, int var1, float var2) {
      int var3 = Math.round((var0 >> 16 & 0xFF) + ((var1 >> 16 & 0xFF) - (var0 >> 16 & 0xFF)) * var2);
      int var4 = Math.round((var0 >> 8 & 0xFF) + ((var1 >> 8 & 0xFF) - (var0 >> 8 & 0xFF)) * var2);
      int var5 = Math.round((var0 & 0xFF) + ((var1 & 0xFF) - (var0 & 0xFF)) * var2);
      return 0xFF000000 | var3 << 16 | var4 << 8 | var5;
   }

   private static void warning(GuiGraphics var0, int var1, int var2, long var3) {
      int var5 = ExamClient.warn;
      if (var5 >= 0) {
         String var6 = ExamClient.kind == 1 ? "Вернитесь на место сдачи" : "Вернитесь на линию меток";
         String var7 = "иначе экзамен провален";
         String var8 = Integer.toString(var5);
         int var9 = BattleHud.unit();
         float var10 = 20.0F;
         float var11 = MineText.width(var8, var10, var9);
         int var12 = Math.max(BattleHud.width(var6), BattleHud.smallWidth(var7));
         int var13 = var12 + Math.round(var11) + 34;
         int var14 = (var1 - var13) / 2;
         int var15 = Math.round(var2 * 0.17F);
         float var16 = 0.55F + 0.45F * Math.abs(Mth.sin((float)var3 / 200.0F));
         var0.fill(var14, var15, var14 + var13, var15 + 32, BattleHud.fade(-10873840, 0.35F * var16));
         BattleHud.plate(var0, var14, var15, var13, 32, BattleHud.fade(-46532, var16), BattleHud.fade(-46532, 0.5F));
         MineText.draw(var0, var8, var14 + 11, var15 + 9, var10, var9, -46532, true);
         BattleHud.text(var0, var6, var14 + 23 + var11, var15 + 9, -1, true);
         BattleHud.small(var0, var7, var14 + 23 + var11, var15 + 20, -3094857, true);
      }
   }

   private static void pointer(Minecraft var0, GuiGraphics var1, int var2, int var3, float var4, float var5, long var6) {
      ExamMarkers.Route var8 = ExamMarkers.route();
      double[] var9 = ExamMarkers.courseStart();
      Vec3 var18 = var0.player.getPosition(var4);
      double var10;
      double var12;
      double var14;
      String var16;
      String var17;
      boolean var19;
      if (var8 != null) {
         boolean var20 = var8.preview();
         int var21 = var20 ? 0 : Mth.clamp(var8.next(), 0, var8.last());
         boolean var22 = var8.kind() == 3 && var21 < var8.last();
         var10 = var8.x()[var21];
         var14 = var8.z()[var21];
         var12 = var8.y()[var21] + (var22 ? var8.markR() + 1.6 : (var8.kind() == 4 && var21 < var8.last() ? 4.6 : (var8.kind() == 3 ? 3.0 : 5.0)));
         if (!var20 && (!ExamClient.active || ExamClient.phase == 0)) {
            return;
         }

         var16 = var20 ? ExamMarkers.caption().replace("ЭКЗАМЕН", "Экзамен") : mark;
         var17 = var20 ? Math.round(Math.sqrt(var18.distanceToSqr(var10, var8.y()[var21], var14))) + " м" : metres;
         var19 = var18.distanceToSqr(var10, var8.y()[var21], var14) > (var22 ? 256.0 : 81.0);
      } else {
         var10 = var9[0];
         var12 = var9[1] + 5.0;
         var14 = var9[2];
         var16 = "Старт полосы";
         double var35 = var18.distanceToSqr(var10, var9[1], var14);
         var17 = Math.round(Math.sqrt(var35)) + " м";
         var19 = var35 > 36.0;
      }

      Vec3 var36 = FLPVWorldProjection.project(new Vec3(var10, var12, var14), var2, var3);
      boolean var37 = var36 != null && var36.x > 20.0 && var36.x < var2 - 20 && var36.y > 24.0 && var36.y < var3 - 44;
      if (var37) {
         double var40 = Math.hypot(var36.x - var2 / 2.0, var36.y - var3 / 2.0);
         quiet = quiet + ((var19 ? (var40 < 26.0 ? 0.4F : 1.0F) : 0.0F) - quiet) * (1.0F - (float)Math.exp(-var5 * 9.0F));
         if (!(quiet < 0.03F)) {
            float var43 = (float)var36.y - 12.0F;
            BattleHud.centered(var1, var16, (float)var36.x, var43 - 9.0F, BattleHud.fade(-1, quiet), true);
            BattleHud.small(var1, var17, (float)var36.x - BattleHud.smallWidth(var17) / 2.0F, var43 + 1.0F, BattleHud.fade(-998837, quiet), true);
         }
      } else if (var8 != null && !var8.preview()) {
         float var23;
         float var38;
         if (var36 != null) {
            var38 = (float)var36.x - var2 / 2.0F;
            var23 = (float)var36.y - var3 / 2.0F;
         } else {
            double var24 = Math.toRadians(
               Mth.wrapDegrees(Math.toDegrees(Math.atan2(var14 - var18.z, var10 - var18.x)) - 90.0 - var0.gameRenderer.getMainCamera().getYRot())
            );
            var38 = (float)Math.sin(var24);
            var23 = (float)Math.abs(Math.cos(var24)) * 0.35F;
         }

         float var42 = Math.max(0.001F, Mth.sqrt(var38 * var38 + var23 * var23));
         var38 /= var42;
         var23 /= var42;
         float var25 = var2 / 2.0F - 34.0F;
         float var26 = var3 / 2.0F - 64.0F;
         float var27 = Math.min(
            Math.abs(var38) < 1.0E-4F ? 1000000.0F : var25 / Math.abs(var38), Math.abs(var23) < 1.0E-4F ? 1000000.0F : var26 / Math.abs(var23)
         );
         float var28 = var2 / 2.0F + var38 * var27;
         float var29 = var3 / 2.0F + var23 * var27;
         if (var28 < 218.0F && var29 < top(var3) + shownH + 20.0F) {
            var29 = top(var3) + shownH + 20.0F;
         }

         float var30 = 0.5F + 0.5F * Mth.sin((float)var6 / 240.0F);
         float var31 = 2.5F * var30;
         arrow(var1, var28 + var38 * var31, var29 + var23 * var31, var38, var23, 0.8F + 0.2F * var30);
         float var32 = BattleHud.smallWidth(var16);
         float var33 = BattleHud.smallWidth(var17);
         float var34 = var23 > 0.6F ? -27.0F : 12.0F;
         BattleHud.small(var1, var16, Mth.clamp(var28 - var32 / 2.0F, 6.0F, var2 - 6.0F - var32), var29 + var34, -1, true);
         BattleHud.small(var1, var17, Mth.clamp(var28 - var33 / 2.0F, 6.0F, var2 - 6.0F - var33), var29 + var34 + 9.0F, -998837, true);
      }
   }

   private static void arrow(GuiGraphics var0, float var1, float var2, float var3, float var4, float var5) {
      var0.flush();
      Matrix4f var6 = var0.pose().last().pose();
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.disableCull();
      RenderSystem.setShader(GameRenderer::getPositionColorShader);
      BufferBuilder var7 = Tesselator.getInstance().getBuilder();
      var7.begin(Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
      head(var7, var6, var1, var2, var3, var4, 11.0F, 9.5F, BattleHud.fade(-267120630, var5));
      head(var7, var6, var1, var2, var3, var4, 8.6F, 7.2F, BattleHud.fade(-2307672, var5));
      head(var7, var6, var1 - var3 * 3.6F, var2 - var4 * 3.6F, var3, var4, 3.8F, 5.2F, BattleHud.fade(-267120630, var5));
      BufferUploader.drawWithShader(var7.end());
      RenderSystem.enableCull();
   }

   private static void head(BufferBuilder var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      var0.vertex(var1, var2 + var4 * var6, var3 + var5 * var6, 0.0F).color(var8).endVertex();
      var0.vertex(var1, var2 - var4 * var6 * 0.5F - var5 * var7, var3 - var5 * var6 * 0.5F + var4 * var7, 0.0F).color(var8).endVertex();
      var0.vertex(var1, var2 - var4 * var6 * 0.5F + var5 * var7, var3 - var5 * var6 * 0.5F - var4 * var7, 0.0F).color(var8).endVertex();
   }

   private static void endWords() {
      ArrayList var0 = new ArrayList();
      int var1 = ExamClient.endKind;
      String var2 = ExamClient.endText;

      for (String var6 : new String[]{"Экзамен провален: ", "Полоса не пройдена: ", " Деньги возвращены."}) {
         var2 = var2.replace(var6, "");
      }

      if (ExamClient.endPassed) {
         var2 = switch (var1) {
            case 1 -> "Лицензия на оружие у вас";
            case 2 -> "Права на наземную технику у вас";
            case 3 -> "Права на авиацию у вас";
            default -> var2;
         };
      } else if (!var2.isEmpty()) {
         var2 = var2.substring(0, 1).toUpperCase(Locale.ROOT) + var2.substring(1);
         if (var2.indexOf(46) == var2.length() - 1) {
            var2 = var2.substring(0, var2.length() - 1);
         }
      }

      for (String var9 : lines(var2, 212.0F, 3)) {
         var0.add(new String[]{var9});
      }

      if (ExamClient.endMoney >= 0) {
         var0.add(new String[]{var1 == 1 ? "Попаданий" : "Пройдено", ExamClient.endDone + " из " + ExamClient.endTotal});
         var0.add(new String[]{"Время", clock(ExamClient.endSpent) + (ExamClient.endLimit > 0 ? " из " + clock(ExamClient.endLimit) : "")});
         if (ExamClient.endOuts > 0) {
            var0.add(new String[]{"Выезды из зоны", Integer.toString(ExamClient.endOuts)});
         }

         if (ExamClient.endFlips > 0) {
            var0.add(new String[]{"Перевороты", Integer.toString(ExamClient.endFlips)});
         }

         if (!ExamClient.endPassed && ExamClient.endMoney > 0) {
            var0.add(new String[]{"Деньги", ExamClient.endMoney == 2 ? "Возвращены" : "Не возвращаются"});
         }
      }

      if (!ExamClient.endPassed) {
         for (String var10 : lines(ExamGuide.advice(var1, ExamClient.endText), 212.0F, 2)) {
            if (!var10.isEmpty()) {
               var0.add(new String[]{"!" + var10});
            }
         }
      }

      end = var0;
      endUnit = BattleHud.unit();
   }

   private static void result(GuiGraphics var0, int var1, int var2, long var3) {
      if (end.isEmpty() || endUnit != BattleHud.unit()) {
         endWords();
      }

      long var5 = var3 - ExamClient.endAt;
      float var7 = Mth.clamp((float)var5 / 260.0F, 0.0F, 1.0F);
      float var8 = Mth.clamp((float)(9000L - var5) / 500.0F, 0.0F, 1.0F);
      float var9 = var7 * (2.0F - var7) * var8;
      if (!(var9 <= 0.02F)) {
         boolean var10 = ExamClient.endPassed;
         int var11 = !var10 && ExamClient.endPause > 0 ? (int)Math.max(0L, ExamClient.endPause - var5 / 1000L) : 0;
         int var12 = BattleHud.unit();
         int var13 = var10 ? -6501508 : -46532;
         boolean var14 = !var10 && ExamClient.endMoney >= 0;
         short var15 = 232;
         int var16 = 38 + end.size() * 11 + (var14 ? 12 : 0) + 4;
         int var17 = (var1 - var15) / 2;
         int var18 = Math.round(var2 * 0.19F + (1.0F - var7) * 10.0F);
         BattleHud.plate(var0, var17, var18, var15, var16, BattleHud.fade(var13, var9), BattleHud.fade(-1, 0.14F * var9));
         int var19 = var17 + 10;
         int var20 = var18 + 10;
         int var21 = BattleHud.fade(var13, var9);
         int var22 = BattleHud.fade(-15462390, var9);
         var0.fill(var19, var20, var19 + 17, var20 + 17, var21);
         float var23 = Mth.clamp((float)(var5 - 160L) / 260.0F, 0.0F, 1.0F);
         if (var10) {
            int var24 = Math.round(11.0F * var23);

            for (int var25 = 0; var25 < var24; var25++) {
               int var26 = var19 + 3 + var25;
               int var27 = var25 < 4 ? var20 + 8 + var25 : var20 + 11 - (var25 - 3);
               var0.fill(var26, var27 - 1, var26 + 1, var27 + 2, var22);
            }
         } else {
            int var30 = Math.round(9.0F * var23);

            for (int var32 = 0; var32 < var30; var32++) {
               var0.fill(
                  var19 + 4 + var32, var20 + 4 + var32 - 1 + (var32 == 0 ? 1 : 0), var19 + 5 + var32, var20 + 4 + var32 + 2 - (var32 == 8 ? 1 : 0), var22
               );
               var0.fill(
                  var19 + 12 - var32, var20 + 4 + var32 - 1 + (var32 == 0 ? 1 : 0), var19 + 13 - var32, var20 + 4 + var32 + 2 - (var32 == 8 ? 1 : 0), var22
               );
            }
         }

         String var31 = ExamClient.endKind == 4 ? (var10 ? "Полоса пройдена" : "Полоса не пройдена") : (var10 ? "Экзамен сдан" : "Экзамен не сдан");
         float var33 = MineText.width(var31, 15.0F, var12) > var15 - 46 ? 10.0F : 15.0F;
         MineText.draw(var0, var31, var17 + 36, var18 + 18.5F - MineText.caps(var33, var12) / 2.0F, var33, var12, BattleHud.fade(-1, var9), true);
         int var34 = var18 + 36;

         for (String[] var28 : end) {
            if (var28.length == 1) {
               boolean var29 = var28[0].startsWith("!");
               BattleHud.small(var0, var29 ? var28[0].substring(1) : var28[0], var17 + 10, var34, BattleHud.fade(var29 ? -2307672 : -1, var9), true);
            } else {
               BattleHud.small(var0, var28[0], var17 + 10, var34, BattleHud.fade(-5003631, var9), true);
               BattleHud.small(var0, var28[1], var17 + var15 - 10 - BattleHud.smallWidth(var28[1]), var34, BattleHud.fade(-1, var9), true);
            }

            var34 += 11;
         }

         if (var14) {
            String var36 = var11 > 0 ? "Новая попытка через " + clock(var11) : "Можно пробовать снова";
            BattleHud.small(var0, var36, var17 + 10, var34 + 1, BattleHud.fade(-998837, var9), true);
         }

         var0.fill(
            var17 + 6,
            var18 + var16 - 1,
            var17 + 6 + Math.round((var15 - 12) * (1.0F - (float)var5 / 9000.0F)),
            var18 + var16,
            BattleHud.fade(var13, var9 * 0.7F)
         );
      }
   }
}
