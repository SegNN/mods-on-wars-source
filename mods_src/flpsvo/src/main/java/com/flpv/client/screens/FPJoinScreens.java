package com.flpv.client.screens;

import com.fpsvo.client.menu.SvoLoadFacts;
import com.mojang.blaze3d.platform.Window;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.GenericDirtMessageScreen;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

public final class FPJoinScreens {
   private static final String[] STAGES = new String[]{"СОЕДИНЕНИЕ", "ВХОД", "ПРОВЕРКА МОДОВ", "ВХОД В МИР"};
   private static final String[] DOING = new String[]{"СОЕДИНЯЕМСЯ С СЕРВЕРОМ", "ПРОВЕРЯЕМ АККАУНТ", "ПРОВЕРЯЕМ МОДЫ", "ВХОДИМ В МИР"};
   static final String AGAIN = "ЗАЙТИ СНОВА";
   static final String NOW = "ЗАЙТИ СЕЙЧАС";
   static final String MENU = "В ГЛАВНОЕ МЕНЮ";
   static final String CANCEL = "ОТМЕНА";
   static final String BUY = "КУПИТЬ МЕСТО";
   static final String LEAVE = "ВЫЙТИ ИЗ ОЧЕРЕДИ";
   private static Field status;
   private static Field packets;
   private static Field listener;
   private static Field header;
   private static Field stage;
   private static Field percent;
   private static boolean looked;
   private static Screen owner;
   private static int at;
   private static long since;
   private static String told = "";
   private static String tellOf = "";
   private static long tellSecs = -1L;
   private static String raw = "";
   private static String[] plain;
   private static int wide;
   private static int high;
   private static int second;
   private static final String[] DOWN = new String[]{
      "СЕРВЕР НЕ ОТВЕЧАЕТ", "Он выключен или перезапускается. Подождите минуту и зайдите снова.", "Он выключен или перезапускается."
   };

   private FPJoinScreens() {
   }

   static boolean handles(Screen var0) {
      return var0 instanceof ConnectScreen
         || var0 instanceof ReceivingLevelScreen
         || var0 instanceof LevelLoadingScreen
         || var0 instanceof DisconnectedScreen
         || var0 != null && (var0.getClass() == GenericDirtMessageScreen.class || var0.getClass() == ProgressScreen.class);
   }

   private static void look() {
      if (!looked) {
         looked = true;
         status = field(ConnectScreen.class, "f_95687_");
         packets = field(ReceivingLevelScreen.class, "f_202371_");
         listener = field(LevelLoadingScreen.class, "f_96138_");
         header = field(ProgressScreen.class, "f_96506_");
         stage = field(ProgressScreen.class, "f_96507_");
         percent = field(ProgressScreen.class, "f_96508_");
      }
   }

   private static Field field(Class<?> var0, String var1) {
      try {
         return ObfuscationReflectionHelper.findField(var0, var1);
      } catch (Throwable var3) {
         return null;
      }
   }

   private static Object get(Field var0, Object var1) {
      try {
         return var0 == null ? null : var0.get(var1);
      } catch (Throwable var3) {
         return null;
      }
   }

   static void paint(Screen var0, GuiGraphics var1, double var2, double var4) {
      look();
      Minecraft var6 = Minecraft.getInstance();
      Window var7 = var6.getWindow();
      boolean var8 = var6.level == null;
      boolean var9 = owner != var0;
      long var10 = Util.getMillis();
      if (var9) {
         owner = var0;
         at = 0;
         since = var10;
         tellSecs = -1L;
         FPQueue.clear();
      }

      if (var0 instanceof ConnectScreen var12) {
         connect(var12, var1, var10, var8);
      } else if (var0 instanceof ReceivingLevelScreen) {
         receive(var0, var1, var10, var8);
      } else if (var0 instanceof LevelLoadingScreen) {
         level(var0, var1, var8);
      } else if (var0 instanceof DisconnectedScreen var13) {
         lost(var13, var1, var7, var9, var8);
      } else {
         note(var0, var1, var10, var8);
      }

      hover(var7, var2, var4);
   }

   private static void connect(ConnectScreen var0, GuiGraphics var1, long var2, boolean var4) {
      if (FPQueue.waiting() && stageOf((Component)get(status, var0)) < 3) {
         queue(var0, var1, var4);
      } else {
         int var5 = Math.max(at, stageOf((Component)get(status, var0)));
         if (var5 != at) {
            at = var5;
            since = var2;
         }

         float var6 = (float)(var2 - since) / 1000.0F;
         float var7 = FPLoadView.MARKS[at];
         float var8 = at + 1 < FPLoadView.MARKS.length ? FPLoadView.MARKS[at + 1] : 1.0F;
         FPLoadView.Model var9 = FPLoading.say(
            FPLoadView.Kind.JOIN, "ПОДКЛЮЧЕНИЕ", server(), tell(at == 0 && var6 >= 8.0F ? "СЕРВЕР ПОКА НЕ ОТВЕЧАЕТ" : DOING[at], (long)var6)
         );
         var9.stages = STAGES;
         var9.stage = at;
         var9.first.label = "ОТМЕНА";
         var9.first.main = false;
         var9.first.on = button(var0) != null;
         FPLoading.paint(var1, var7 + (var8 - var7) * 0.7F * soon(var6, 3.0F), 1.0F, var4);
      }
   }

   private static void queue(ConnectScreen var0, GuiGraphics var1, boolean var2) {
      at = 2;
      FPLoadView.Model var3 = FPLoading.say(FPLoadView.Kind.JOIN, "ОЧЕРЕДЬ", server(), FPQueue.place());
      var3.more = FPQueue.hint();
      var3.stages = STAGES;
      var3.stage = at;
      boolean var4 = button(var0) != null;
      if (FPQueue.sells()) {
         var3.first.label = "КУПИТЬ МЕСТО";
         var3.first.main = true;
         var3.first.on = true;
         var3.second.label = "ВЫЙТИ ИЗ ОЧЕРЕДИ";
         var3.second.main = false;
         var3.second.on = var4;
      } else {
         var3.first.label = "ВЫЙТИ ИЗ ОЧЕРЕДИ";
         var3.first.main = false;
         var3.first.on = var4;
      }

      FPLoading.paint(var1, FPLoadView.MARKS[2] + (FPLoadView.MARKS[3] - FPLoadView.MARKS[2]) * 0.8F * FPQueue.gone(), 0.25F, var2);
   }

   private static void receive(Screen var0, GuiGraphics var1, long var2, boolean var4) {
      boolean var5 = FPLoading.running() && FPLoading.MODEL.kind == FPLoadView.Kind.JOIN;
      float var6 = (float)(var2 - since) / 1000.0F;
      FPLoadView.Model var7 = FPLoading.say(
         var5 ? FPLoadView.Kind.JOIN : FPLoadView.Kind.NOTE,
         "ЗАГРУЗКА МИРА",
         server(),
         tell(Boolean.TRUE.equals(get(packets, var0)) ? "ГОТОВИМ МЕСТНОСТЬ" : "ПОЛУЧАЕМ МИР", (long)var6)
      );
      if (var5) {
         var7.stages = STAGES;
         var7.stage = STAGES.length - 1;
      }

      FPLoading.paint(var1, 0.78F + 0.17F * soon(var6, 5.0F), 1.0F, var4);
   }

   private static void level(Screen var0, GuiGraphics var1, boolean var2) {
      int var3 = get(listener, var0) instanceof StoringChunkProgressListener var4 ? Math.max(0, Math.min(100, var4.getProgress())) : 0;
      FPLoading.say(FPLoadView.Kind.START, "ЗАГРУЗКА МИРА", "", "ГОТОВИМ МЕСТНОСТЬ").percent = var3;
      FPLoading.paint(var1, 0.08F + 0.008F * var3, 1.0F, var2);
   }

   private static void note(Screen var0, GuiGraphics var1, long var2, boolean var4) {
      Component var5 = var0 instanceof ProgressScreen ? (Component)get(header, var0) : var0.getTitle();
      String var6 = var5 == null ? "" : words(var5);
      if (var6.isEmpty()) {
         FPLoading.paint(var1, FPLoading.running() ? Math.max(0.2F, FPLoading.front()) : 0.2F, 1.0F, var4);
      } else {
         String var7 = "";
         int var8 = -1;
         if (var0 instanceof ProgressScreen) {
            if (get(stage, var0) instanceof Component var9 && !var9.getString().equals("progress.working")) {
               var7 = words(var9);
            }

            if (get(percent, var0) instanceof Integer var11 && var11 > 0) {
               var8 = Math.min(100, var11);
            }
         }

         FPLoadView.Model var12 = FPLoading.say(var8 < 0 ? FPLoadView.Kind.NOTE : FPLoadView.Kind.START, var6, "", var7);
         var12.percent = var8;
         FPLoading.paint(var1, var8 < 0 ? 0.3F + 0.45F * soon((float)(var2 - since) / 1000.0F, 4.0F) : 0.08F + 0.008F * var8, 1.0F, var4);
      }
   }

   private static String words(Component var0) {
      String var1 = var0.getContents() instanceof TranslatableContents var2 ? var2.getKey() : "";
      switch (var1) {
         case "menu.savingLevel":
            return "СОХРАНЯЕМ МИР";
         case "selectWorld.data_read":
            return "ЧИТАЕМ МИР";
         case "createWorld.preparing":
            return "СОЗДАЁМ МИР";
         default:
            String var4 = var0.getString().strip().toUpperCase(Locale.ROOT);
            int var5 = var4.length();

            while (var5 > 0 && (var4.charAt(var5 - 1) == '.' || var4.charAt(var5 - 1) == 8230)) {
               var5--;
            }

            return var4.substring(0, var5);
      }
   }

   private static void lost(DisconnectedScreen var0, GuiGraphics var1, Window var2, boolean var3, boolean var4) {
      boolean var5 = !FPLoading.running();
      String var6 = var0.getTitle().getContents() instanceof TranslatableContents var7 ? var7.getKey() : "";
      if (var3) {
         Component var10 = FPScreensEvents.reason(var0);
         raw = var10 == null ? "" : var10.getString().replaceAll("§.", "").replace("\r", "");
         plain = plain(raw, key(var10), "connect.failed".equals(var6));
         boolean var12 = plain == null && raw.startsWith("ПЕРЕЗАПУСК СЕРВЕРА");
         FPReturn.lost(var12 || plain != null && plain[2] != null, var12);
         wide = 0;
      }

      FPLoadView.Model var11 = FPLoading.say(
         FPLoadView.Kind.LOST, plain != null ? plain[0] : ("connect.failed".equals(var6) ? "ВОЙТИ НЕ УДАЛОСЬ" : "СОЕДИНЕНИЕ ПРЕРВАНО"), "", ""
      );
      var11.first.on = FPReturn.known();
      var11.first.main = true;
      var11.first.label = FPReturn.on() ? "ЗАЙТИ СЕЙЧАС" : "ЗАЙТИ СНОВА";
      var11.second.on = true;
      var11.second.main = !var11.first.on;
      var11.second.label = "В ГЛАВНОЕ МЕНЮ";
      int var13 = FPReturn.on() ? FPReturn.left() : -1;
      if (wide != var2.getWidth() || high != var2.getHeight() || second != var13) {
         wide = var2.getWidth();
         high = var2.getHeight();
         second = var13;
         FPLoading.VIEW.reason(var11, lines(), wide, high);
      }

      if (var5) {
         FPLoading.put(0.24F);
      }

      float var9 = 0.93F - FPLoading.front();
      FPLoading.paint(var1, 0.93F, FPLoadArt.clamp(var9 / 0.3F), var4);
   }

   private static String key(Component var0) {
      while (var0 != null && var0.getContents() instanceof TranslatableContents var1) {
         if (!(var1.getKey().equals("disconnect.genericReason") && var1.getArgs().length != 0 && var1.getArgs()[0] instanceof Component var4)) {
            return var1.getKey();
         }

         var0 = var4;
      }

      return "";
   }

   private static String[] plain(String var0, String var1, boolean var2) {
      switch (var1) {
         case "multiplayer.disconnect.server_shutdown":
            return new String[]{"СЕРВЕР ЗАКРЫЛСЯ", "Скорее всего, это перезапуск. Подождите пару минут и зайдите снова.", "Скорее всего, это перезапуск."};
         case "multiplayer.disconnect.server_full":
            return new String[]{"СЕРВЕР ЗАПОЛНЕН", "Свободных мест нет. Подождите, пока кто-нибудь выйдет, и зайдите снова.", "Свободных мест пока нет."};
         case "multiplayer.disconnect.slow_login":
            return new String[]{
               "СЛИШКОМ ДОЛГИЙ ВХОД", "Игра не успела загрузиться за отведённое время. Зайдите снова.", "Игра не успела загрузиться за отведённое время."
            };
         case "multiplayer.disconnect.duplicate_login":
            return new String[]{"ВХОД С ДРУГОГО МЕСТА", "Под вашим ником вошли в игру ещё раз, прежний вход закрыт.", null};
         case "disconnect.unknownHost":
            return new String[]{"СЕРВЕР НЕ НАЙДЕН", "Проверьте интернет и зайдите снова.", "Похоже, пропал интернет."};
         default:
            String var3 = var0.toLowerCase(Locale.ROOT);
            if (var3.contains("connection refused")
               || var3.contains("no further information")
               || var3.contains("connection timed out")
               || var3.contains("connecttimeout")
               || var3.contains("getsockopt")) {
               return DOWN;
            } else if (var1.equals("disconnect.timeout") || var3.contains("readtimeout")) {
               return new String[]{"СВЯЗЬ ОБОРВАЛАСЬ", "Сервер перестал отвечать. Проверьте интернет и зайдите снова.", "Сервер перестал отвечать."};
            } else if (!var1.equals("disconnect.endOfStream")
               && !var3.contains("connection reset")
               && !var3.contains("forcibly closed")
               && !var3.contains("broken pipe")
               && !var3.contains("closedchannel")
               && !var3.contains("принудительно разорвал")
               && !var3.contains("разорвала установленное")) {
               return null;
            } else {
               return var2
                  ? DOWN
                  : new String[]{"СВЯЗЬ ОБОРВАЛАСЬ", "Зайдите снова. Если это повторится, проверьте интернет.", "Сервер перезапускается, или пропала сеть."};
            }
      }
   }

   private static List<String> lines() {
      String var0 = FPReturn.line();
      if (plain == null) {
         if (var0.isEmpty()) {
            return List.of(raw.split("\n"));
         } else {
            ArrayList var3 = new ArrayList<>(List.of(raw.split("\n")));
            var3.add("");
            var3.add(var0);
            return var3;
         }
      } else if (FPReturn.on()) {
         return List.of(plain[2], var0);
      } else if (!var0.isEmpty()) {
         return List.of(var0);
      } else {
         ArrayList var1 = new ArrayList();
         var1.add(plain[1]);
         if (!raw.matches("(?s).*[A-Za-z]{4}.*")) {
            return var1;
         } else {
            String var2 = raw.replaceAll("[\\w.$]+(Exception|Error): ?", "")
               .replaceAll("[\\w.-]*/?\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?", "")
               .replaceAll("[\\s:,/]+$", "")
               .strip();
            if (!var2.isEmpty() && var2.length() <= 160) {
               var1.add("");
               var1.add(var2);
            }

            return var1;
         }
      }
   }

   private static void hover(Window var0, double var1, double var3) {
      FPLoadView.Model var5 = FPLoading.MODEL;
      if (var5.first.on || var5.second.on) {
         FPLoadView.Button var6 = under(var0, var1, var3);
         float var7 = 1.0F - (float)Math.exp(-FPLoading.lately() * 14.0F);
         var5.first.hover = var5.first.hover + ((var6 == var5.first ? 1.0F : 0.0F) - var5.first.hover) * var7;
         var5.second.hover = var5.second.hover + ((var6 == var5.second ? 1.0F : 0.0F) - var5.second.hover) * var7;
      }
   }

   private static FPLoadView.Button under(Window var0, double var1, double var3) {
      double var5 = var0.getGuiScale();
      return FPLoading.VIEW.at(FPLoading.MODEL, var0.getWidth(), var0.getHeight(), var1 * var5, var3 * var5);
   }

   static void press(Screen var0, double var1, double var3, int var5) {
      Minecraft var6 = Minecraft.getInstance();
      if (var5 == 0 && owner == var0 && FPLoading.running()) {
         FPLoadView.Button var7 = under(var6.getWindow(), var1, var3);
         if (var7 != null) {
            var6.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            String var8 = var7.label;
            switch (var8) {
               case "КУПИТЬ МЕСТО":
                  FPQueue.buy();
                  break;
               case "ОТМЕНА":
               case "ВЫЙТИ ИЗ ОЧЕРЕДИ":
                  AbstractButton var10 = button(var0);
                  if (var10 != null) {
                     var10.onPress();
                  }
                  break;
               case "ЗАЙТИ СНОВА":
               case "ЗАЙТИ СЕЙЧАС":
                  FPReturn.go(var0);
                  break;
               case "В ГЛАВНОЕ МЕНЮ":
                  FPReturn.stop();
                  var6.setScreen(new TitleScreen());
            }
         }
      }
   }

   private static AbstractButton button(Screen var0) {
      for (GuiEventListener var2 : var0.children()) {
         if (var2 instanceof AbstractButton var3 && var3.visible && var3.active) {
            return var3;
         }
      }

      return null;
   }

   static int stageOf(Component var0) {
      if (var0 != null && var0.getContents() instanceof TranslatableContents var1) {
         String var4 = var1.getKey();

         return switch (var4) {
            case "connect.encrypting", "connect.authorizing" -> 1;
            case "connect.negotiating" -> 2;
            case "connect.joining" -> 3;
            default -> 0;
         };
      } else {
         return 0;
      }
   }

   private static String server() {
      return Minecraft.getInstance().hasSingleplayerServer() ? "ОДИНОЧНАЯ ИГРА" : SvoLoadFacts.server(FPLastServer.address(), FPLastServer.data());
   }

   private static String tell(String var0, long var1) {
      if (var1 != tellSecs || !tellOf.equals(var0)) {
         tellSecs = var1;
         tellOf = var0;
         told = var1 < 1L ? var0 : var0 + " · " + var1 + " С";
      }

      return told;
   }

   private static float soon(float var0, float var1) {
      return 1.0F - (float)Math.exp(-var0 / var1);
   }
}
