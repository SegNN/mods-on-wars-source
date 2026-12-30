package com.flpv.client.screens.dev;

import com.flpv.client.screens.FPFreeModeScreen;
import com.flpv.client.screens.FPLastServer;
import com.flpv.client.screens.FPQueue;
import com.flpv.client.screens.FPTips;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.RenderTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FPScreensDevShots {
   private static final String OUT = System.getProperty("flpv.devshots");
   private static final Logger LOG = LoggerFactory.getLogger("FLPV/DevShots");
   private static final FPScreensDevShots.Res[] RES = new FPScreensDevShots.Res[]{
      new FPScreensDevShots.Res(1920, 1080, 2), new FPScreensDevShots.Res(1280, 720, 3)
   };
   private static final List<FPScreensDevShots.Step> steps = new ArrayList<>();
   private static final List<String> names = new ArrayList<>();
   private static int idx = -1;
   private static long stepStart;
   private static FPScreensDevShots.Res forced;
   private static int origScale = -1;
   private static long firstOverlayAt = -1L;
   private static int firstPhase;
   private static boolean started;
   private static boolean busy;
   private static Field fbw;
   private static Field fbh;
   private static Field mx;
   private static Field my;

   private FPScreensDevShots() {
   }

   @SubscribeEvent
   public static void onRender(RenderTickEvent var0) {
      if (OUT != null) {
         Minecraft var1 = Minecraft.getInstance();
         if (var0.phase == Phase.START) {
            apply(var1);
            parkMouse(var1);
         } else if (!busy) {
            busy = true;

            try {
               if (!started) {
                  firstStart(var1);
                  return;
               }

               if (idx >= 0 && idx < steps.size()) {
                  long var2 = System.currentTimeMillis();
                  if (stepStart == 0L) {
                     stepStart = var2;
                     LOG.info("[DevShots] step {}: {}", idx, names.get(idx));
                  }

                  if (steps.get(idx).run(var2 - stepStart)) {
                     idx++;
                     stepStart = 0L;
                  }

                  return;
               }
            } catch (Throwable var7) {
               LOG.error("[DevShots] step {} failed", idx, var7);
               idx++;
               stepStart = 0L;
               return;
            } finally {
               busy = false;
            }
         }
      }
   }

   private static void firstStart(Minecraft var0) {
      long var1 = System.currentTimeMillis();
      boolean var3 = var0.getOverlay() != null && var0.getOverlay().getClass().getName().endsWith("ForgeLoadingOverlay");
      if (var3) {
         if (firstOverlayAt < 0L) {
            firstOverlayAt = var1;
         }

         long var4 = var1 - firstOverlayAt;
         if (firstPhase == 0 && var4 > 2500L) {
            shot(var0, null, "00_first_start_overlay_native");
            firstPhase = 1;
         } else if (firstPhase == 1 && var4 > 3000L) {
            force(var0, RES[0]);
            firstPhase = 2;
         } else if (firstPhase == 2 && var4 > 4200L) {
            shot(var0, RES[0], "00_first_start_overlay");
            force(var0, RES[1]);
            firstPhase = 3;
         } else if (firstPhase == 3 && var4 > 5400L) {
            shot(var0, RES[1], "00_first_start_overlay");
            unforce(var0);
            firstPhase = 4;
         }
      } else {
         if (var0.getOverlay() == null && var0.screen != null) {
            if (forced != null) {
               unforce(var0);
            }

            started = true;
            build(var0);
            idx = 0;
            LOG.info("[DevShots] menu up ({}), {} steps, output {}", new Object[]{var0.screen.getClass().getName(), steps.size(), OUT});
         }
      }
   }

   private static void add(String var0, FPScreensDevShots.Step var1) {
      names.add(var0);
      steps.add(var1);
   }

   private static void act(String var0, Runnable var1) {
      add(var0, var1x -> {
         var1.run();
         return true;
      });
   }

   private static void waitMs(long var0) {
      add("wait " + var0, var2 -> var2 >= var0);
   }

   private static void waitFor(String var0, BooleanSupplier var1, long var2) {
      add("wait for " + var0, var4 -> {
         if (var1.getAsBoolean()) {
            LOG.info("[DevShots] ok: {} after {} ms", var0, var4);
            return true;
         } else if (var4 > var2) {
            LOG.warn("[DevShots] TIMEOUT: {} (screen {})", var0, Minecraft.getInstance().screen);
            return true;
         } else {
            return false;
         }
      });
   }

   private static void shotStep(FPScreensDevShots.Res var0, String var1) {
      add("shot " + var1, var2 -> {
         shot(Minecraft.getInstance(), var0, var1);
         return true;
      });
   }

   private static void buildV2(Minecraft var0) {
      FPScreensDevShots.Res var1 = RES[1];
      act("force " + var1.tag(), () -> force(var0, var1));
      waitMs(1000L);
      act("reload resource packs", var0::reloadResourcePacks);
      waitFor("reload overlay", () -> var0.getOverlay() instanceof LoadingOverlay, 5000L);
      waitMs(1500L);
      waitFor("tip fully shown", () -> FPTips.alpha(Util.getMillis()) >= 0.99F, 8000L);
      shotStep(var1, "01_loading_overlay_v2");
      waitFor("reload finished", () -> var0.getOverlay() == null, 240000L);
      waitMs(1000L);
      act("connect NO_TG_LINK", () -> connect(var0, 25599));
      waitFor("free-mode screen (telegram)", () -> var0.screen instanceof FPFreeModeScreen, 15000L);
      waitMs(1300L);
      shotStep(var1, "04_kick_free_telegram_v2");
      act("menu", () -> var0.setScreen(new TitleScreen()));
      waitMs(800L);
      act("connect NO_TG_GROUP", () -> connect(var0, 25598));
      waitFor("free-mode screen (channels)", () -> var0.screen instanceof FPFreeModeScreen, 15000L);
      waitMs(1300L);
      shotStep(var1, "05_kick_free_channels_v2");
      act("unforce", () -> unforce(var0));
      waitMs(500L);
      act("done", () -> {
         LOG.info("[DevShots] DONE");
         var0.stop();
      });
   }

   private static void buildQueue(Minecraft var0) {
      waitFor("the game has loaded", () -> var0.getOverlay() == null, 240000L);

      for (FPScreensDevShots.Res var4 : RES) {
         act("force " + var4.tag(), () -> force(var0, var4));
         waitMs(800L);
         act("connect to the line", () -> connect(var0, 25597));
         waitFor("the line is told", FPQueue::waiting, 20000L);
         waitMs(1500L);
         shotStep(var4, "07_queue_start");
         waitMs(9000L);
         shotStep(var4, "07b_queue_closer");
         waitMs(11000L);
         shotStep(var4, "07c_queue_next");
         act("leave the line", () -> pressFirstButton(var0.screen));
         waitFor("left", () -> !(var0.screen instanceof ConnectScreen), 5000L);
         waitMs(500L);
         act("connect with a seat", () -> connect(var0, 25596));
         waitFor("the line is told", FPQueue::waiting, 20000L);
         waitMs(1500L);
         shotStep(var4, "08_queue_own_seat");
         act("menu", () -> pressFirstButton(var0.screen));
         waitMs(800L);
      }

      act("unforce", () -> unforce(var0));
      act("done", () -> {
         LOG.info("[DevShots] DONE");
         var0.stop();
      });
   }

   private static void build(Minecraft var0) {
      if ("queue".equals(System.getProperty("flpv.devshots.only"))) {
         buildQueue(var0);
      } else if ("v2".equals(System.getProperty("flpv.devshots.only"))) {
         buildV2(var0);
      } else {
         act("self-check", FPScreensDevShots::selfCheck);
         act("force " + RES[0].tag(), () -> force(var0, RES[0]));
         waitMs(1000L);
         shotStep(RES[0], "00_main_menu");
         act("reload resource packs", var0::reloadResourcePacks);
         waitFor("reload overlay", () -> var0.getOverlay() instanceof LoadingOverlay, 5000L);
         waitMs(1800L);
         shotStep(RES[0], "01_loading_overlay");
         act("force " + RES[1].tag(), () -> force(var0, RES[1]));
         waitMs(900L);
         shotStep(RES[1], "01_loading_overlay");
         waitFor("reload finished", () -> var0.getOverlay() == null, 240000L);
         waitMs(1500L);

         for (int var1 = 0; var1 < RES.length; var1++) {
            FPScreensDevShots.Res var2 = RES[var1];
            boolean var3 = var1 == 0;
            act("force " + var2.tag(), () -> force(var0, var2));
            waitMs(800L);
            shotStep(var2, "00_main_menu");
            act("connect hold", () -> connect(var0, 25597));
            waitFor("connect screen", () -> var0.screen instanceof ConnectScreen, 3000L);
            waitMs(2600L);
            shotStep(var2, "02_connect");
            act("press cancel", () -> pressFirstButton(var0.screen));
            waitFor("connect screen closed by cancel", () -> !(var0.screen instanceof ConnectScreen), 3000L);
            act("log after cancel", () -> LOG.info("[DevShots] after cancel: screen {}", var0.screen == null ? null : var0.screen.getClass().getName()));
            act("receiving level", () -> var0.setScreen(new ReceivingLevelScreen()));
            waitMs(1800L);
            shotStep(var2, "03_world_loading");
            act("level loading 40%", () -> var0.setScreen(new LevelLoadingScreen(fakeProgress(40))));
            waitMs(900L);
            shotStep(var2, "03b_world_loading_singleplayer");
            act("menu", () -> var0.setScreen(new TitleScreen()));
            waitMs(600L);
            act("connect NO_TG_LINK", () -> connect(var0, 25599));
            waitFor("free-mode screen (telegram)", () -> var0.screen instanceof FPFreeModeScreen, 15000L);
            waitMs(1300L);
            shotStep(var2, "04_kick_free_telegram");
            if (var3) {
               act(
                  "press Зайти снова",
                  () -> LOG.info(
                     "[DevShots] rejoin pressed: {} (last address {})",
                     var0.screen instanceof FPFreeModeScreen var1x && var1x.press("Зайти снова"),
                     FPLastServer.address()
                  )
               );
               waitFor("rejoin opened the connect screen", () -> var0.screen instanceof ConnectScreen, 3000L);
               waitFor("kicked again after rejoin", () -> var0.screen instanceof FPFreeModeScreen, 15000L);
               act("press В меню", () -> LOG.info("[DevShots] menu pressed: {}", var0.screen instanceof FPFreeModeScreen var1x && var1x.press("В меню")));
               waitMs(500L);
               act("log after menu", () -> LOG.info("[DevShots] after В меню: screen {}", var0.screen == null ? null : var0.screen.getClass().getName()));
            }

            act("connect NO_TG_GROUP", () -> connect(var0, 25598));
            waitFor("free-mode screen (channels)", () -> var0.screen instanceof FPFreeModeScreen, 15000L);
            waitMs(1300L);
            shotStep(var2, "05_kick_free_channels");
            if (var3) {
               act("connect NO_TG_GROUP old text", () -> connect(var0, 25595));
               waitFor("free-mode screen (old group text)", () -> var0.screen instanceof FPFreeModeScreen, 15000L);
               waitMs(1000L);
               act(
                  "log old text",
                  () -> LOG.info("[DevShots] old group text -> {}", var0.screen instanceof FPFreeModeScreen var1x ? var1x.missing() : var0.screen)
               );
               shotStep(var2, "05b_kick_free_channels_old_guard_text");
            }

            act("connect other kick", () -> connect(var0, 25596));
            waitFor("disconnected screen (other)", () -> var0.screen instanceof DisconnectedScreen, 15000L);
            waitMs(1200L);
            shotStep(var2, "06_kick_other");
            act("menu", () -> var0.setScreen(new TitleScreen()));
            waitMs(600L);
         }

         act("unforce", () -> unforce(var0));
         waitMs(500L);
         act("done", () -> {
            LOG.info("[DevShots] DONE");
            var0.stop();
         });
      }
   }

   private static void selfCheck() {
      String[] var0 = new String[]{
         "§c§l━━━\n§6§l   НЕТ ДОСТУПА   \n§c§l━━━\n\n§fБесплатный режим: привяжи Telegram в личном кабинете на сайте frontpole.ru и зайди снова.\n\n§c§l━━━",
         "§c§l━━━\n§6§l   НЕТ ДОСТУПА   \n§c§l━━━\n\n§fБесплатный режим: подпишись на Telegram-каналы @frontpole и @frontpolefree и зайди снова.\n\n§c§l━━━",
         "§c§l━━━\n§6§l   НЕТ ДОСТУПА   \n§c§l━━━\n\n§fБесплатный режим: вступи в Telegram-группу проекта и зайди снова.\n\n§c§l━━━",
         "§c§l━━━\n§6§l   НЕТ ДОСТУПА   \n§c§l━━━\n\n§fДля входа на этот сервер нужен §eприватный доступ§f.\n\n§c§l━━━",
         "§cПропуск не принят.\n§fПерезапустите игру через лаунчер FrontPole."
      };

      for (String var4 : var0) {
         String var5 = FPFreeModeScreen.freeModeSentence(Component.literal(var4));
         LOG.info("[DevShots] self-check: sentence={} missing={}", var5, var5 == null ? "-" : FPFreeModeScreen.missingOf(var5));
      }
   }

   private static void connect(Minecraft var0, int var1) {
      String var2 = "127.0.0.1:" + var1;
      ConnectScreen.startConnecting(
         new JoinMultiplayerScreen(new TitleScreen()), var0, ServerAddress.parseString(var2), new ServerData("FrontPole (стенд)", var2, false), false
      );
   }

   private static void pressFirstButton(Screen var0) {
      if (var0 != null) {
         for (GuiEventListener var2 : var0.children()) {
            if (var2 instanceof AbstractButton var3) {
               LOG.info(
                  "[DevShots] pressing «{}» at {},{} {}x{}",
                  new Object[]{var3.getMessage().getString(), var3.getX(), var3.getY(), var3.getWidth(), var3.getHeight()}
               );
               var3.onPress();
               return;
            }
         }
      }
   }

   private static StoringChunkProgressListener fakeProgress(int var0) {
      StoringChunkProgressListener var1 = new StoringChunkProgressListener(11);
      var1.updateSpawnPos(new ChunkPos(0, 0));
      var1.start();
      short var2 = 529;
      int var3 = var2 * var0 / 100 + 1;
      int var4 = 0;

      for (int var5 = -11; var5 <= 11 && var4 < var3; var5++) {
         for (int var6 = -11; var6 <= 11 && var4 < var3; var4++) {
            var1.onStatusChange(new ChunkPos(var5, var6), ChunkStatus.FULL);
            var6++;
         }
      }

      return var1;
   }

   private static void fields() {
      if (fbw == null) {
         fbw = ObfuscationReflectionHelper.findField(Window.class, "f_85361_");
         fbh = ObfuscationReflectionHelper.findField(Window.class, "f_85362_");
         mx = ObfuscationReflectionHelper.findField(MouseHandler.class, "f_91507_");
         my = ObfuscationReflectionHelper.findField(MouseHandler.class, "f_91508_");
      }
   }

   private static void force(Minecraft var0, FPScreensDevShots.Res var1) {
      fields();
      if (origScale < 0) {
         origScale = (Integer)var0.options.guiScale().get();
      }

      forced = var1;
      apply(var0);
      LOG.info(
         "[DevShots] framebuffer {}x{}, gui scale {} -> gui {}x{}",
         new Object[]{
            var0.getWindow().getWidth(), var0.getWindow().getHeight(), var0.getWindow().getGuiScale(), var0.getWindow().getGuiScaledWidth(), var0.getWindow().getGuiScaledHeight()
         }
      );
   }

   private static void apply(Minecraft var0) {
      if (forced != null) {
         try {
            Window var1 = var0.getWindow();
            if (var1.getWidth() != forced.w || var1.getHeight() != forced.h || (Integer)var0.options.guiScale().get() != forced.scale) {
               fbw.setInt(var1, forced.w);
               fbh.setInt(var1, forced.h);
               var0.options.guiScale().set(forced.scale);
               var0.resizeDisplay();
            }
         } catch (Throwable var2) {
            LOG.error("[DevShots] resize failed", var2);
            forced = null;
         }
      }
   }

   private static void unforce(Minecraft var0) {
      fields();
      forced = null;

      try {
         Window var1 = var0.getWindow();
         int[] var2 = new int[1];
         int[] var3 = new int[1];
         GLFW.glfwGetFramebufferSize(var1.getWindow(), var2, var3);
         fbw.setInt(var1, var2[0]);
         fbh.setInt(var1, var3[0]);
         if (origScale >= 0) {
            var0.options.guiScale().set(origScale);
         }

         var0.resizeDisplay();
      } catch (Throwable var4) {
         LOG.error("[DevShots] unforce failed", var4);
      }
   }

   private static void parkMouse(Minecraft var0) {
      try {
         fields();
         mx.setDouble(var0.mouseHandler, -100.0);
         my.setDouble(var0.mouseHandler, -100.0);
      } catch (Throwable var2) {
      }
   }

   private static void shot(Minecraft var0, FPScreensDevShots.Res var1, String var2) {
      File var3 = new File(OUT);
      var3.mkdirs();
      String var4 = var1 != null ? var1.tag() : var0.getWindow().getWidth() + "x" + var0.getWindow().getHeight() + "_gui" + (int)var0.getWindow().getGuiScale();
      File var5 = new File(var3, var4 + "_" + var2 + ".png");

      try {
         NativeImage var6 = Screenshot.takeScreenshot(var0.getMainRenderTarget());

         try {
            var6.writeToFile(var5);
            LOG.info(
               "[DevShots] saved {} ({}x{}) screen={} overlay={}",
               new Object[]{
                  var5,
                  var6.getWidth(),
                  var6.getHeight(),
                  var0.screen == null ? null : var0.screen.getClass().getSimpleName(),
                  var0.getOverlay() == null ? null : var0.getOverlay().getClass().getSimpleName()
               }
            );
         } catch (Throwable var10) {
            if (var6 != null) {
               try {
                  var6.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }
            }

            throw var10;
         }

         if (var6 != null) {
            var6.close();
         }
      } catch (Throwable var11) {
         LOG.error("[DevShots] screenshot {} failed", var5, var11);
      }
   }

   private record Res(int w, int h, int scale) {
      String tag() {
         return this.w + "x" + this.h + "_gui" + this.scale;
      }
   }

   private interface Step {
      boolean run(long var1);
   }
}
