package com.flpv.client.hud;

import com.flpv.FLPV;
import com.flpv.client.FLPVKeyMappings;
import com.flpv.client.exam.ExamClient;
import com.flpv.client.gui.FLPVTruckerScreen;
import com.flpv.client.gui.reforger.ReforgerInventoryScreen;
import com.flpv.client.kpk.ClientEvents;
import com.flpv.client.kpz.FLPVKpzClient;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.flpv.client.ui.UiFont;
import com.mojang.blaze3d.platform.Window;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.Commands;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderGuiEvent.Post;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.loading.FMLPaths;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVRecruitPathHud {
   private static volatile boolean active;
   private static volatile int step;
   private static volatile int total = 8;
   private static volatile int progress;
   private static volatile int need = 1;
   private static volatile int kind;
   private static volatile int npcRole;
   private static volatile String title = "";
   private static volatile String hint = "";
   private static volatile String ammo = "";
   private static volatile String guide = "";
   private static volatile long changedAt;
   private static volatile String doneTitle = "";
   private static volatile String doneReward = "";
   private static volatile long doneAt;
   private static volatile String finishReward = "";
   private static volatile long finishedAt;
   private static volatile boolean bookOn;
   private static volatile String bookTitle = "";
   private static volatile String bookDesc = "";
   private static volatile String bookProgress = "";
   private static volatile String bookNext = "";
   private static volatile int bookDone;
   private static volatile int bookTotal;
   private static volatile float bookFrac;
   private static Boolean hidden;
   private static float low;
   private static float lowest;

   private FLPVRecruitPathHud() {
   }

   private static Path hideFile() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("quest_hud.txt");
   }

   public static boolean hidden() {
      if (hidden == null) {
         try {
            hidden = Files.exists(hideFile()) && Files.readString(hideFile()).trim().equals("hidden");
         } catch (Exception var1) {
            hidden = false;
         }
      }

      return hidden;
   }

   public static void setHidden(boolean var0) {
      hidden = var0;

      try {
         Files.createDirectories(hideFile().getParent());
         Files.writeString(hideFile(), var0 ? "hidden" : "shown");
      } catch (Exception var2) {
         FLPV.LOGGER.debug("quest HUD state not saved", var2);
      }
   }

   @SubscribeEvent
   public static void onClientCommands(RegisterClientCommandsEvent var0) {
      var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal("hidequest").executes(var0x -> {
         setHidden(true);
         LocalPlayer var1 = Minecraft.getInstance().player;
         if (var1 != null) {
            var1.displayClientMessage(Component.literal("§7Задания слева сверху скрыты. Вернуть: §f/showquest"), false);
         }

         return 1;
      }));
      var0.getDispatcher().register((LiteralArgumentBuilder)Commands.literal("showquest").executes(var0x -> {
         setHidden(false);
         LocalPlayer var1 = Minecraft.getInstance().player;
         if (var1 != null) {
            var1.displayClientMessage(Component.literal("§7Задания слева сверху снова видны. Скрыть: §f/hidequest"), false);
         }

         return 1;
      }));
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            boolean var2 = var1.readBoolean();
            if (!var2) {
               active = false;
               npcRole = 0;
               ammo = "";
               PathMark.clear();
               return;
            }

            int var3 = var1.readVarInt();
            total = var1.readVarInt();
            title = var1.readUtf(60);
            hint = var1.readUtf(300).replace("{kpk}", ClientEvents.TOGGLE.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT));
            String var4 = FLPVKeyMappings.QUICK_ACCESS.getTranslatedKeyMessage().getString().toUpperCase(Locale.ROOT);
            hint = hint.replace("клавиша Y ", "клавиша " + var4 + " ").replace("ещё раз Y ", "ещё раз " + var4 + " ");
            progress = var1.readVarInt();
            need = Math.max(1, var1.readVarInt());
            kind = var1.readByte();
            npcRole = var1.readVarInt();
            ammo = var1.readUtf(60);
            guide = var1.isReadable() ? var1.readUtf(20) : "";
            PathMark.read(var1);
            if (!active || var3 != step) {
               changedAt = System.currentTimeMillis();
            }

            step = var3;
            active = true;
            break;
         case 2:
            doneTitle = var1.readUtf(60);
            doneReward = var1.readUtf(120);
            doneAt = System.currentTimeMillis();
            break;
         case 3:
            finishReward = var1.readUtf(120);
            finishedAt = System.currentTimeMillis();
            break;
         case 4:
            bookOn = var1.readBoolean();
            if (!bookOn) {
               return;
            }

            bookTitle = var1.readUtf(80);
            bookDesc = var1.readUtf(300);
            bookProgress = var1.readUtf(120);
            bookDone = var1.readVarInt();
            bookTotal = var1.readVarInt();
            bookNext = var1.readUtf(40);
            bookFrac = var1.readFloat();
      }
   }

   public static boolean targets(int var0) {
      return active && var0 != 0 && var0 == npcRole;
   }

   public static String highlightAmmo() {
      return active ? ammo : "";
   }

   public static boolean active() {
      return active;
   }

   public static float bottom() {
      return lowest;
   }

   public static boolean guides(String var0) {
      return active && var0.equals(guide);
   }

   public static float pulse() {
      return 0.5F + 0.5F * (float)Math.sin(System.currentTimeMillis() / 210.0);
   }

   public static void testGuide(String var0) {
      active = !var0.isEmpty();
      guide = var0;
      title = var0;
   }

   public static int step() {
      return step;
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      active = false;
      npcRole = 0;
      ammo = "";
      PathMark.clear();
      doneAt = 0L;
      finishedAt = 0L;
      bookOn = false;
      FLPVTruckerScreen.clear();
   }

   private static void shadow(
      FLPVPixelCanvas var0, String var1, float var2, float var3, float var4, float var5, FLPVPixelCanvas.Align var6, float var7, int var8
   ) {
      low = Math.max(low, var3 + var5);
      float var9 = var0.alpha;
      var0.alpha = var9 * 0.85F;
      var0.text(var1, var2 + 0.9F, var3 + 0.9F, var4, var5, var6, var7, -16777216);
      var0.alpha = var9;
      var0.text(var1, var2, var3, var4, var5, var6, var7, var8);
   }

   private static List<String> wrap(FLPVPixelCanvas var0, String var1, float var2, float var3, int var4) {
      ArrayList var5 = new ArrayList();
      StringBuilder var6 = new StringBuilder();

      for (String var10 : var1.split(" ")) {
         String var11 = var6.length() == 0 ? var10 : var6 + " " + var10;
         if (var0.textWidth(var11, var2) > var3 && var6.length() > 0) {
            var5.add(var6.toString());
            var6 = new StringBuilder(var10);
            if (var5.size() == var4) {
               break;
            }
         } else {
            var6 = new StringBuilder(var11);
         }
      }

      if (var5.size() < var4 && var6.length() > 0) {
         var5.add(var6.toString());
      }

      return var5;
   }

   private static void drawBook(FLPVPixelCanvas var0, float var1, float var2, float var3) {
      boolean var5 = bookDone >= bookTotal;
      shadow(var0, var5 ? "ГОТОВО К ПОВЫШЕНИЮ" : "ТЕКУЩЕЕ ЗАДАНИЕ", var1, var2, var3, 10.0F, FLPVPixelCanvas.Align.LEFT, 7.5F, var5 ? -10885750 : -3752786);
      shadow(var0, bookTitle.toUpperCase(Locale.ROOT), var1, var2 + 9.0F, var3 + 40.0F, 14.0F, FLPVPixelCanvas.Align.LEFT, 11.0F, -1);
      float var6 = var2 + 24.0F;

      for (String var8 : wrap(var0, bookDesc, 7.0F, var3, 3)) {
         shadow(var0, var8, var1, var6, var3, 9.0F, FLPVPixelCanvas.Align.LEFT, 7.0F, -2305342);
         var6 += 9.0F;
      }

      if (!bookProgress.isEmpty()) {
         shadow(var0, bookProgress, var1, var6 + 1.0F, var3 + 40.0F, 12.0F, FLPVPixelCanvas.Align.LEFT, 10.0F, -998837);
         float var9 = 120.0F;
         float var10 = var6 + 14.0F;
         var0.rect(var1 + 0.8F, var10 + 0.8F, var9, 2.5F, -1728053248);
         var0.rect(var1, var10, var9, 2.5F, -13291478);
         var0.rect(var1, var10, var9 * Math.max(0.0F, Math.min(1.0F, bookFrac)), 2.5F, -998837);
         var6 += 19.0F;
      }

      shadow(
         var0,
         "ВЫПОЛНЕНО " + bookDone + "/" + bookTotal + " · ДЛЯ ПОВЫШЕНИЯ ДО: " + bookNext.toUpperCase(Locale.ROOT),
         var1,
         var6 + 1.0F,
         var3 + 80.0F,
         10.0F,
         FLPVPixelCanvas.Align.LEFT,
         7.0F,
         -3752786
      );
   }

   private static void drawTruck(FLPVPixelCanvas var0, float var1, float var2, float var3) {
      boolean var4 = FLPVTruckerScreen.phase() == 1;
      int var5 = FLPVTruckerScreen.unload();
      int var6 = FLPVTruckerScreen.unloadNeed();
      int var7 = FLPVTruckerScreen.secondsLeft();
      int var8 = FLPVTruckerScreen.distance();
      shadow(var0, "ДАЛЬНОБОЙ", var1, var2, var3, 10.0F, FLPVPixelCanvas.Align.LEFT, 8.0F, -2307672);
      boolean var9 = FLPVTruckerScreen.phase() == 2;
      String var10 = var4 ? "ГРУЗ ВЫГРУЖЕН" : (var9 ? "ПОГРУЗКА" : (var5 > 0 ? "РАЗГРУЗКА" : "ВЕЗИТЕ ГРУЗ"));
      shadow(var0, var10, var1, var2 + 10.0F, var3 + 40.0F, 14.0F, FLPVPixelCanvas.Align.LEFT, 11.0F, var4 ? -10885750 : -1);
      String var11 = var4
         ? "Вернитесь к дальнобойщику за наградой · " + var8 + " м"
         : (var9 ? "Фура стоит в круге у дальнобойщика" : "Зона «" + FLPVTruckerScreen.zone() + "» · " + var8 + " м");
      shadow(var0, var11, var1, var2 + 25.0F, var3 + 60.0F, 9.0F, FLPVPixelCanvas.Align.LEFT, 7.0F, -2305342);
      float var12 = var2 + 35.0F;
      if (!var4) {
         if (var9) {
            int var13 = FLPVTruckerScreen.loaded();
            int var14 = FLPVTruckerScreen.loadNeed();
            shadow(var0, "Погрузка: " + clock(Math.max(0, var14 - var13)), var1, var12, var3 + 40.0F, 12.0F, FLPVPixelCanvas.Align.LEFT, 10.0F, -998837);
            float var15 = 120.0F;
            float var16 = var12 + 13.0F;
            var0.rect(var1 + 0.8F, var16 + 0.8F, var15, 2.5F, -1728053248);
            var0.rect(var1, var16, var15, 2.5F, -13291478);
            var0.rect(var1, var16, var15 * Math.min(1.0F, (float)var13 / Math.max(1, var14)), 2.5F, -998837);
            var12 += 18.0F;
         } else if (var5 > 0) {
            shadow(var0, "Стойте в зоне: " + clock(Math.max(0, var6 - var5)), var1, var12, var3 + 40.0F, 12.0F, FLPVPixelCanvas.Align.LEFT, 10.0F, -998837);
            float var17 = 120.0F;
            float var18 = var12 + 13.0F;
            var0.rect(var1 + 0.8F, var18 + 0.8F, var17, 2.5F, -1728053248);
            var0.rect(var1, var18, var17, 2.5F, -13291478);
            var0.rect(var1, var18, var17 * Math.min(1.0F, (float)var5 / var6), 2.5F, -998837);
            var12 += 18.0F;
         } else {
            shadow(var0, "Осталось " + clock(var7), var1, var12, var3 + 40.0F, 12.0F, FLPVPixelCanvas.Align.LEFT, 10.0F, var7 < 300 ? -1096636 : -998837);
            var12 += 13.0F;
         }
      }

      shadow(var0, "НАГРАДА " + FLPVTruckerScreen.reward() + " $", var1, var12 + 1.0F, var3 + 40.0F, 10.0F, FLPVPixelCanvas.Align.LEFT, 7.0F, -3752786);
   }

   private static String clock(int var0) {
      return String.format("%02d:%02d", var0 / 60, var0 % 60);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onRenderGui(Post var0) {
      lowest = low;
      low = 0.0F;
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null
         && var1.level != null
         && !var1.options.hideGui
         && !hidden()
         && !FLPVTab.open()
         && !(var1.screen instanceof ReforgerInventoryScreen)) {
         long var2 = System.currentTimeMillis();
         boolean var4 = finishedAt != 0L && var2 - finishedAt < 9000L;
         if (active || var4 || bookOn || FLPVTruckerScreen.active()) {
            if (!FLPVKpzClient.jailed()) {
               if (!ExamClient.active()) {
                  float var5 = CockpitHud.block(var0.getPartialTick());
                  HudState.clean();
                  UiFont.enter();

                  try {
                     if (var5 > 0.01F) {
                        draw(var0, var1, var2, var4, var5);
                     }

                     if (var5 < 0.99F && CockpitHud.task() == 1) {
                        drawShort(var0, var1, 1.0F - var5);
                     }
                  } catch (Throwable var10) {
                     FLPV.LOGGER.error("Recruit path HUD failed", var10);
                     active = false;
                  } finally {
                     UiFont.exit();
                  }
               }
            }
         }
      }
   }

   private static void drawShort(Post var0, Minecraft var1, float var2) {
      String var5 = "";
      String var3;
      String var4;
      if (active) {
         var3 = "ЗАДАНИЕ " + step + "/" + total;
         var4 = title;
         if (kind != 0) {
            var5 = kind == 2 ? clock(Math.min(need, progress)) + " / " + clock(need) : Math.min(need, progress) + " / " + need;
         }
      } else if (FLPVTruckerScreen.active()) {
         int var6 = FLPVTruckerScreen.phase();
         int var7 = FLPVTruckerScreen.unload();
         var3 = "ДАЛЬНОБОЙ";
         var4 = var6 == 1
            ? "Вернитесь за наградой, " + FLPVTruckerScreen.distance() + " м"
            : (var6 == 2 ? "Погрузка" : (var7 > 0 ? "Разгрузка" : FLPVTruckerScreen.zone() + ", " + FLPVTruckerScreen.distance() + " м"));
         var5 = var6 == 1
            ? ""
            : (
               var6 == 2
                  ? clock(Math.max(0, FLPVTruckerScreen.loadNeed() - FLPVTruckerScreen.loaded()))
                  : (var7 > 0 ? clock(Math.max(0, FLPVTruckerScreen.unloadNeed() - var7)) : "Осталось " + clock(FLPVTruckerScreen.secondsLeft()))
            );
      } else {
         if (!bookOn) {
            return;
         }

         var3 = bookDone >= bookTotal ? "ГОТОВО К ПОВЫШЕНИЮ" : "ЗАДАНИЕ";
         var4 = bookTitle;
         var5 = bookProgress;
      }

      Window var13 = var1.getWindow();
      float var14 = Math.max(2.0F, (float)Math.round(var13.getHeight() / 440.0F));
      FLPVPixelCanvas var8 = FLPVPixelCanvas.anchored(
         var0.getGuiGraphics(),
         Math.round((var2 - 1.0F) * 220.0F * var14),
         0,
         Math.max(1, Math.round(var13.getWidth() / var14)),
         Math.max(1, Math.round(var13.getHeight() / var14)),
         var14
      );
      var8.begin();
      float var9 = Math.max(0.0F, HiddenHud.bottom(var1) / var14 - 6.0F);

      try {
         shadow(var8, var3, 8.0F, 10.0F + var9, 200.0F, 9.0F, FLPVPixelCanvas.Align.LEFT, 6.5F, -3752786);
         shadow(var8, var4.toUpperCase(Locale.ROOT), 8.0F, 18.0F + var9, 240.0F, 11.0F, FLPVPixelCanvas.Align.LEFT, 9.0F, -1);
         if (!var5.isEmpty()) {
            shadow(var8, var5, 8.0F, 29.0F + var9, 200.0F, 10.0F, FLPVPixelCanvas.Align.LEFT, 8.0F, -998837);
         }
      } finally {
         var8.end();
      }
   }

   private static void draw(Post var0, Minecraft var1, long var2, boolean var4, float var5) {
      Window var6 = var1.getWindow();
      float var7 = Math.max(2.0F, (float)Math.round(var6.getHeight() / 440.0F));
      int var8 = Math.max(1, Math.round(var6.getWidth() / var7));
      int var9 = Math.max(1, Math.round(var6.getHeight() / var7));
      FLPVPixelCanvas var10 = FLPVPixelCanvas.anchored(var0.getGuiGraphics(), Math.round((var5 - 1.0F) * 330.0F * var7), 0, var8, var9, var7);
      var10.begin();

      try {
         float var11 = 8.0F;
         float var12 = Math.max(Math.max(34.0F, var9 * 0.09F), HiddenHud.bottom(var1) / var7 + 12.0F);
         float var13 = 200.0F;
         shadow(var10, "/hidequest — скрыть меню", var11, var12 - 9.0F, var13, 8.0F, FLPVPixelCanvas.Align.LEFT, 5.5F, -7634833);
         if (!active && !var4) {
            if (FLPVTruckerScreen.active()) {
               drawTruck(var10, var11, var12, var13);
            } else {
               drawBook(var10, var11, var12, var13);
            }

            return;
         }

         if (!var4 || active) {
            float var29 = Math.min(1.0F, (float)(var2 - changedAt) / 350.0F);
            var10.alpha = 0.25F + 0.75F * var29;
            float var15 = var11 - (1.0F - var29) * 14.0F;
            shadow(var10, "ПУТЬ НОВОБРАНЦА", var15, var12, var13, 10.0F, FLPVPixelCanvas.Align.LEFT, 8.0F, -2307672);
            float var16 = var12 + 11.0F;
            float var17 = 2.5F;
            float var18 = Math.min(21.0F, 305.0F / Math.max(1, total) - var17);
            float var19 = 0.55F + 0.45F * (float)Math.abs(Math.sin(var2 / 420.0));

            for (int var20 = 1; var20 <= total; var20++) {
               float var21 = var15 + (var20 - 1) * (var18 + var17);
               var10.rect(var21 + 0.8F, var16 + 0.8F, var18, 3.5F, -1728053248);
               int var22 = var20 < step ? -10885750 : (var20 == step ? -998837 : -13291478);
               if (var20 == step) {
                  float var23 = var10.alpha;
                  var10.alpha = var23 * var19;
                  var10.rect(var21, var16, var18, 3.5F, var22);
                  var10.alpha = var23;
               } else {
                  var10.rect(var21, var16, var18, 3.5F, var22);
               }
            }

            float var30 = var16 + 7.0F;
            shadow(var10, "ЗАДАНИЕ " + step + "/" + total, var15, var30, var13, 10.0F, FLPVPixelCanvas.Align.LEFT, 7.5F, -3752786);
            shadow(var10, title.toUpperCase(Locale.ROOT), var15, var30 + 9.0F, var13, 16.0F, FLPVPixelCanvas.Align.LEFT, 13.0F, -1);
            float var31 = var30 + 26.0F;

            for (String var35 : wrap(var10, hint, 7.5F, var13, 4)) {
               shadow(var10, var35, var15, var31, var13, 10.0F, FLPVPixelCanvas.Align.LEFT, 7.5F, -2305342);
               var31 += 9.5F;
            }

            if (kind != 0) {
               int var33 = Math.min(need, progress);
               String var36 = kind == 2 ? clock(var33) + " / " + clock(need) : var33 + " / " + need;
               shadow(var10, var36, var15, var31 + 2.0F, var13, 14.0F, FLPVPixelCanvas.Align.LEFT, 12.0F, -998837);
               float var24 = 120.0F;
               float var25 = var31 + 17.0F;
               var10.rect(var15 + 0.8F, var25 + 0.8F, var24, 2.5F, -1728053248);
               var10.rect(var15, var25, var24, 2.5F, -13291478);
               var10.rect(var15, var25, var24 * Math.min(1.0F, (float)var33 / need), 2.5F, -998837);
               var31 += 22.0F;
            }

            var10.alpha = 1.0F;
            if (doneAt != 0L && var2 - doneAt < 4500L) {
               float var34 = Math.min(1.0F, (float)(4500L - (var2 - doneAt)) / 700.0F);
               var10.alpha = var34;
               float var37 = var31 + 4.0F;
               shadow(
                  var10, "ВЫПОЛНЕНО: " + doneTitle.toUpperCase(Locale.ROOT), var11, var37, var13 + 60.0F, 11.0F, FLPVPixelCanvas.Align.LEFT, 8.5F, -10885750
               );
               if (!doneReward.isEmpty()) {
                  shadow(var10, doneReward, var11, var37 + 11.0F, var13 + 60.0F, 11.0F, FLPVPixelCanvas.Align.LEFT, 8.5F, -998837);
               }

               var10.alpha = 1.0F;
            }

            return;
         }

         float var14 = Math.min(1.0F, (float)(9000L - (var2 - finishedAt)) / 1000.0F);
         var10.alpha = var14;
         shadow(var10, "ПУТЬ НОВОБРАНЦА", var11, var12, var13, 10.0F, FLPVPixelCanvas.Align.LEFT, 8.0F, -2307672);
         shadow(var10, "ПРОЙДЕН", var11, var12 + 11.0F, var13, 20.0F, FLPVPixelCanvas.Align.LEFT, 18.0F, -10885750);
         if (!finishReward.isEmpty()) {
            shadow(var10, finishReward, var11, var12 + 32.0F, var13, 11.0F, FLPVPixelCanvas.Align.LEFT, 9.0F, -998837);
         }

         shadow(var10, "ДАЛЬШЕ: ОТЧЁТНАЯ КНИГА И КОМАНДИР", var11, var12 + 45.0F, var13, 10.0F, FLPVPixelCanvas.Align.LEFT, 7.5F, -2305342);
         var10.alpha = 1.0F;
      } finally {
         var10.end();
      }
   }
}
