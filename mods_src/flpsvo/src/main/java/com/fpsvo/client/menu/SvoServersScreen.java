package com.fpsvo.client.menu;

import com.flpv.client.gui.menu.FLPVTitleBaseScreen;
import com.flpv.client.ui.MineText;
import com.fpsvo.FPSVO;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import net.minecraft.ChatFormatting;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.navigation.CommonInputs;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.ServerStatusPinger;
import net.minecraft.client.multiplayer.ServerData.ServerPackStatus;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.server.LanServer;
import net.minecraft.client.server.LanServerDetection.LanServerDetector;
import net.minecraft.client.server.LanServerDetection.LanServerList;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

public final class SvoServersScreen extends Screen {
   private static final int SAND = -2307672;
   private static final int SAND_HI = -990520;
   private static final int INK = -15068147;
   private static final int TEXT = -1055018;
   private static final int MUTED = -6056318;
   private static final int DIM = -9542829;
   private static final int BAD = -2068385;
   private static final int STRIP = -871757560;
   private static final int LINE = -12963544;
   private static final int CELL = -13423838;
   private static final int PANEL = -133034228;
   private static final int CARD = -535095533;
   private static final int FIELD = -15988216;
   private static final int NIGHT = 526350;
   private static final float X = 96.0F;
   private static final float W = 1040.0F;
   private static final float STRIP_H = 96.0F;
   private static final float OURS_Y = 158.0F;
   private static final float OURS_H = 150.0F;
   private static final float HEAD_Y = 340.0F;
   private static final float LIST_Y = 376.0F;
   private static final float ROW = 88.0F;
   private static final float STEP = 96.0F;
   private static final float EMPTY_H = 118.0F;
   private static final float LAN_H = 52.0F;
   private static final float T_PLAY = 58.0F;
   private static final float T_ROW = 39.0F;
   private static final float T_VALUE = 29.0F;
   private static final float T_SMALL = 20.0F;
   private static final int PLAY = 0;
   private static final int OURS = 1;
   private static final int JOIN = 2;
   private static final int DELETE = 6;
   private static final int BACK = 8;
   private static final int BAR = 9;
   private static final int OK = 10;
   private static final int CANCEL = 11;
   private static final int PACK = 12;
   private static final int ROWS = 16;
   private static final String[] ACTIONS = new String[]{"ПОДКЛЮЧИТЬСЯ", "ПО АДРЕСУ", "ДОБАВИТЬ", "ИЗМЕНИТЬ", "УДАЛИТЬ", "ОБНОВИТЬ"};
   private static final int CLOSED = 0;
   private static final int DIRECT = 1;
   private static final int ADD = 2;
   private static final int EDIT = 3;
   private static final int ASKED = 0;
   private static final int SILENT = 1;
   private static final int HERE = 2;
   private static final int OTHER = 3;
   public static List<ServerData> testServers;
   public static List<LanServer> testWorlds = List.of();
   public static float[] testPointer;
   private static boolean broken = Boolean.getBoolean("flpv.vanillaServers");
   private static ThreadPoolExecutor pool;
   private final Screen back;
   private final boolean fromHome;
   private final List<SvoServersScreen.Spot> spots = new ArrayList<>();
   private final float[] hover = new float[16];
   private int hovered = -1;
   private float k = 1.0F;
   private float dw = 1920.0F;
   private float dh = 1080.0F;
   private long openedAt;
   private long lastFrame;
   private boolean running;
   private volatile ServerStatusPinger pinger;
   private ServerList servers;
   private LanServerList lan;
   private LanServerDetector detector;
   private List<LanServer> worlds = List.of();
   private final List<SvoServersScreen.Row> rows = new ArrayList<>();
   private int own;
   private SvoServersScreen.Row selected;
   private String again;
   private long pressedAt;
   private long sureAt;
   private boolean deleteHeld;
   private float scroll;
   private float scrollTo;
   private float grab;
   private boolean dragging;
   private volatile ServerData pingData;
   private volatile boolean pingFailed;
   private long pingAt;
   private int online = -1;
   private int max = -1;
   private long ping = -1L;
   private int form;
   private int shown;
   private float formOpen;
   private SvoServersScreen.Field[] fields = new SvoServersScreen.Field[0];
   private SvoServersScreen.Field focus;
   private SvoServersScreen.Row edited;
   private ServerPackStatus pack = ServerPackStatus.PROMPT;
   private String wrong = "";

   public SvoServersScreen(Screen var1) {
      super(Component.literal("СЕТЕВАЯ ИГРА"));
      this.back = var1;
      this.fromHome = var1 instanceof SvoHomeScreen;
   }

   public static Screen open(Screen var0) {
      return (Screen)(broken ? new JoinMultiplayerScreen(var0) : new SvoServersScreen(var0));
   }

   public static void backdrop(GuiGraphics var0, int var1, int var2) {
      Minecraft var3 = Minecraft.getInstance();
      float var4 = (float)var3.mouseHandler.xpos() / Math.max(1, var3.getWindow().getScreenWidth());
      float var5 = (float)var3.mouseHandler.ypos() / Math.max(1, var3.getWindow().getScreenHeight());
      if (!SvoMenuScene.paint(var0, var4 * 2.0F - 1.0F, var5 * 2.0F - 1.0F)) {
         var0.fill(0, 0, var1, var2, -16053751);
      }
   }

   private void fail(Throwable var1) {
      if (!broken) {
         broken = true;
         FPSVO.LOGGER.error("fpsvo: our list of servers failed, the one of the game opens instead", var1);
         Minecraft var2 = Minecraft.getInstance();
         var2.tell(() -> {
            if (var2.screen == this) {
               var2.setScreen(new JoinMultiplayerScreen(this.back));
            }
         });
      }
   }

   protected void init() {
      try {
         if (this.openedAt == 0L) {
            this.openedAt = Util.getMillis();
            if (!this.fromHome) {
               SvoMenuData.refresh();
            }
         }

         if (!this.running && !broken) {
            this.start();
         }
      } catch (Throwable var2) {
         this.fail(var2);
      }
   }

   private void start() {
      this.running = true;
      this.pinger = new ServerStatusPinger();
      this.servers = new ServerList(this.minecraft);
      if (testServers != null) {
         for (ServerData var2 : testServers) {
            this.servers.add(var2, false);
         }

         this.worlds = testWorlds;
      } else {
         this.servers.load();
         this.worlds = List.of();
         this.lan = new LanServerList();

         try {
            this.detector = new LanServerDetector(this.lan);
            this.detector.start();
         } catch (Exception var3) {
            FPSVO.LOGGER.warn("fpsvo: the worlds of the local network are not looked for: {}", var3.toString());
         }

         this.ask();
      }

      this.fill();
      if (this.again != null) {
         for (SvoServersScreen.Row var5 : this.rows) {
            if (this.again.equals(var5.data.ip)) {
               (this.selected = var5).pick = 1.0F;
            }
         }
      }

      this.again = null;
   }

   public void removed() {
      this.running = false;
      if (this.detector != null) {
         this.detector.interrupt();
      }

      this.detector = null;
      if (this.pinger != null) {
         this.pinger.removeAll();
      }

      this.pinger = null;
      this.again = this.selected == null ? null : this.selected.data.ip;
      this.selected = null;

      for (SvoServersScreen.Row var2 : this.rows) {
         var2.close();
      }

      this.rows.clear();
      this.own = 0;
      this.dragging = false;
      this.sureAt = 0L;
   }

   private static void async(Runnable var0) {
      if (pool == null) {
         pool = new ThreadPoolExecutor(5, 5, 20L, TimeUnit.SECONDS, new LinkedBlockingQueue<>(), var0x -> {
            Thread var1 = new Thread(var0x, "fpsvo-servers-ping");
            var1.setDaemon(true);
            return var1;
         });
         pool.allowCoreThreadTimeOut(true);
      }

      pool.execute(var0);
   }

   private void ask() {
      this.pingAt = Util.getMillis();
      this.pingFailed = false;
      ServerStatusPinger var1 = this.pinger;
      ServerData var2 = this.pingData = new ServerData(SvoMenuData.config().serverName, SvoMenuData.serverAddress(), false);
      async(() -> {
         try {
            if (var1 == this.pinger) {
               var1.pingServer(var2, () -> {});
            }
         } catch (Throwable var4) {
            if (var2 == this.pingData) {
               this.pingFailed = true;
            }
         }
      });
   }

   private void fill() {
      ArrayList<SvoServersScreen.Row> var1 = new ArrayList<>(this.rows);
      this.rows.clear();

      for (int var2 = 0; var2 < this.servers.size(); var2++) {
         ServerData var3 = this.servers.get(var2);
         if (!own(var3.ip)) {
            SvoServersScreen.Row var4 = null;

            for (SvoServersScreen.Row var6 : var1) {
               if (var6.data == var3) {
                  var4 = var6;
               }
            }

            if (var4 == null) {
               var4 = new SvoServersScreen.Row(var3, null);
            }

            var4.index = var2;
            this.rows.add(var4);
         }
      }

      this.own = this.rows.size();

      for (LanServer var9 : this.worlds) {
         SvoServersScreen.Row var11 = null;

         for (SvoServersScreen.Row var13 : var1) {
            if (var13.world != null && var13.world.getAddress().equals(var9.getAddress())) {
               var11 = var13;
            }
         }

         this.rows.add(var11 != null ? var11 : new SvoServersScreen.Row(new ServerData(var9.getMotd(), var9.getAddress(), true), var9));
      }

      for (SvoServersScreen.Row var10 : var1) {
         if (!this.rows.contains(var10)) {
            var10.close();
         }
      }

      if (!this.rows.contains(this.selected)) {
         this.selected = null;
      }
   }

   private static boolean own(String var0) {
      return same(var0, SvoMenuData.serverAddress()) || same(var0, SvoMenuData.config().serverAddress);
   }

   private static boolean same(String var0, String var1) {
      if (var0 != null && var1 != null && !var1.isBlank()) {
         ServerAddress var2 = ServerAddress.parseString(var0.trim());
         ServerAddress var3 = ServerAddress.parseString(var1.trim());
         return var2.getPort() == var3.getPort() && var2.getHost().equalsIgnoreCase(var3.getHost());
      } else {
         return false;
      }
   }

   private void save() {
      if (testServers == null) {
         this.servers.save();
      }
   }

   private static boolean cannot(Component var0) {
      return var0 != null && var0.getContents() instanceof TranslatableContents var1 && var1.getKey().startsWith("multiplayer.status.cannot_");
   }

   private static String plain(String var0) {
      String var1 = var0 == null ? null : ChatFormatting.stripFormatting(var0);
      if (var1 == null) {
         return "";
      } else {
         var1 = var1.replaceAll("\\s+", " ").trim();
         return var1.length() > 160 ? var1.substring(0, 160) : var1;
      }
   }

   private void play() {
      this.connect(new ServerData(SvoMenuData.config().serverName, SvoMenuData.serverAddress(), false));
   }

   private void join() {
      if (this.selected == null) {
         this.play();
      } else {
         this.connect(this.selected.data);
      }
   }

   private void connect(ServerData var1) {
      ConnectScreen.startConnecting(this, this.minecraft, ServerAddress.parseString(var1.ip), var1, false);
   }

   private void press(SvoServersScreen.Row var1) {
      long var2 = Util.getMillis();
      boolean var4 = var1 == this.selected && var2 - this.pressedAt < 250L;
      this.pressedAt = var2;
      this.choose(var1);
      if (var4) {
         this.join();
      }
   }

   private void choose(SvoServersScreen.Row var1) {
      this.selected = var1;
      this.sureAt = 0L;
   }

   private void step(int var1) {
      int var2 = Mth.clamp((this.selected == null ? -1 : this.rows.indexOf(this.selected)) + var1, -1, this.rows.size() - 1);
      this.choose(var2 < 0 ? null : this.rows.get(var2));
      this.show();
   }

   private void move(int var1) {
      int var2 = this.rows.indexOf(this.selected);
      int var3 = var2 + var1;
      if (var2 >= 0 && var2 < this.own && var3 >= 0 && var3 < this.own) {
         int var4 = this.selected.index;
         int var5 = this.rows.get(var3).index;
         ServerData var6 = this.servers.get(var4);
         this.servers.replace(var4, this.servers.get(var5));
         this.servers.replace(var5, var6);
         this.save();
         this.fill();
         this.show();
      }
   }

   private void delete() {
      if (this.selected != null && this.selected.world == null) {
         long var1 = Util.getMillis();
         if (this.sureAt == 0L) {
            this.sureAt = var1;
         } else if (var1 - this.sureAt >= 350L) {
            int var3 = this.rows.indexOf(this.selected);
            this.servers.remove(this.selected.data);
            this.save();
            this.fill();
            this.choose(this.own == 0 ? null : this.rows.get(Math.min(var3, this.own - 1)));
         }
      }
   }

   private void refresh() {
      this.removed();
      SvoMenuData.refresh();
      this.start();
   }

   private void action(int var1) {
      switch (var1) {
         case 0:
            this.join();
            break;
         case 1:
            this.form(1);
            break;
         case 2:
            this.form(2);
            break;
         case 3:
            this.form(3);
            break;
         case 4:
            this.delete();
            break;
         default:
            this.refresh();
      }
   }

   private boolean can(int var1) {
      return var1 != 3 && var1 != 4 || this.selected != null && this.selected.world == null;
   }

   private void form(int var1) {
      ServerData var2 = var1 == 3 ? this.selected.data : null;
      String var3 = this.minecraft.options.lastMpIp;
      SvoServersScreen.Field var4 = new SvoServersScreen.Field(
         "АДРЕС", "АДРЕС ИЛИ IP:ПОРТ", 128, var2 != null ? var2.ip : (var1 == 1 && !own(var3) ? var3 : "")
      );
      SvoServersScreen.Field var5 = var1 == 1
         ? null
         : new SvoServersScreen.Field("НАЗВАНИЕ", "", 32, var2 != null ? var2.name : I18n.get("selectServer.defaultName", new Object[0]));
      this.fields = var5 == null ? new SvoServersScreen.Field[]{var4} : new SvoServersScreen.Field[]{var5, var4};
      this.pack = var2 == null ? ServerPackStatus.PROMPT : var2.getResourcePackStatus();
      this.edited = var1 == 3 ? this.selected : null;
      this.wrong = "";
      this.sureAt = 0L;
      this.form = this.shown = var1;
      this.focus(this.fields[0]);
      if (var1 != 3) {
         this.focus.box.moveCursorToEnd();
         this.focus.box.setHighlightPos(0);
      }
   }

   private void focus(SvoServersScreen.Field var1) {
      this.focus = var1;
      var1.typed = Util.getMillis();

      for (SvoServersScreen.Field var5 : this.fields) {
         var5.box.setFocused(var5 == var1);
      }
   }

   private void submit() {
      String var1 = this.fields[this.fields.length - 1].box.getValue().trim();
      String var2 = this.form == 1 ? "" : this.fields[0].box.getValue().trim();
      this.wrong = this.form != 1 && var2.isEmpty() ? "НУЖНО НАЗВАНИЕ" : (ServerAddress.isValidAddress(var1) ? "" : "НЕ ПОХОЖЕ НА АДРЕС");
      if (this.wrong.isEmpty()) {
         int var3 = this.form;
         this.form = 0;
         if (var3 == 1) {
            if (testServers == null) {
               this.minecraft.options.lastMpIp = var1;
               this.minecraft.options.save();
               ServerData var7 = this.servers.get(var1);
               if (own(var1)) {
                  var7 = new ServerData(SvoMenuData.config().serverName, var1, false);
               } else if (var7 == null) {
                  var7 = new ServerData(I18n.get("selectServer.defaultName", new Object[0]), var1, false);
                  this.servers.add(var7, true);
                  this.save();
               }

               this.connect(var7);
            }
         } else {
            ServerData var4 = new ServerData(var2, var1, false);
            var4.setResourcePackStatus(this.pack);
            if (var3 == 3) {
               if (!this.rows.contains(this.edited)) {
                  return;
               }

               if (var1.equals(this.edited.data.ip)) {
                  var4 = this.edited.data;
                  this.edited.data.name = var2;
                  var4.setResourcePackStatus(this.pack);
                  this.edited.named();
               } else {
                  this.servers.replace(this.edited.index, var4);
               }
            } else if (!own(var1)) {
               ServerData var5 = this.servers.unhide(var1);
               if (var5 != null) {
                  var5.copyNameIconFrom(var4);
                  var5.setResourcePackStatus(this.pack);
                  var4 = var5;
               } else {
                  this.servers.add(var4, false);
               }
            }

            this.save();
            this.fill();
            this.choose(null);

            for (SvoServersScreen.Row var6 : this.rows) {
               if (var6.data == var4) {
                  this.choose(var6);
               }
            }

            this.show();
         }
      } else {
         this.focus(this.form != 1 && var2.isEmpty() ? this.fields[0] : this.fields[this.fields.length - 1]);
      }
   }

   public void tick() {
      if (this.minecraft.level == null) {
         FLPVTitleBaseScreen.keepMenuMusic();
      }

      if (!broken && this.running) {
         try {
            this.pinger.tick();
            long var1 = Util.getMillis();
            ServerData var3 = this.pingData;
            if (var3 != null && var3.players != null) {
               this.online = var3.players.online();
               this.max = var3.players.max();
               if (var3.ping >= 0L) {
                  this.ping = var3.ping;
               }
            }

            if (testServers == null && var1 - this.pingAt > 30000L) {
               if (var3 == null || var3.players == null) {
                  this.online = this.max = -1;
                  this.ping = -1L;
               }

               this.ask();
            }

            List var4 = this.lan != null && testServers == null ? this.lan.takeDirtyServers() : null;
            if (var4 != null) {
               this.worlds = var4;
               this.fill();
            }

            for (SvoServersScreen.Row var6 : this.rows) {
               var6.look(var1);
            }

            if (this.sureAt != 0L && var1 - this.sureAt > 4000L) {
               this.sureAt = 0L;
            }
         } catch (Throwable var7) {
            this.fail(var7);
         }
      }
   }

   public void onClose() {
      this.minecraft.setScreen(this.back);
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (broken || !this.running) {
         return super.keyPressed(var1, var2, var3);
      } else if (this.form == 0) {
         switch (var1) {
            case 261:
               if (!this.deleteHeld) {
                  this.delete();
               }

               this.deleteHeld = true;
               break;
            case 264:
            case 265:
               if (hasShiftDown()) {
                  this.move(var1 == 264 ? 1 : -1);
               } else {
                  this.step(var1 == 264 ? 1 : -1);
               }
               break;
            case 266:
            case 267:
               this.step(var1 == 267 ? 5 : -5);
               break;
            case 294:
               this.refresh();
               break;
            default:
               if (!CommonInputs.selected(var1)) {
                  return super.keyPressed(var1, var2, var3);
               }

               this.join();
         }

         return true;
      } else {
         if (var1 == 256) {
            this.form = 0;
         } else if (var1 == 257 || var1 == 335) {
            this.submit();
         } else if (var1 != 258 && var1 != 264 && var1 != 265) {
            if (this.focus.box.keyPressed(var1, var2, var3)) {
               this.focus.typed = Util.getMillis();
               this.wrong = "";
            }
         } else {
            this.focus(this.fields[this.focus == this.fields[0] ? this.fields.length - 1 : 0]);
         }

         return true;
      }
   }

   public boolean keyReleased(int var1, int var2, int var3) {
      if (var1 == 261) {
         this.deleteHeld = false;
      }

      return super.keyReleased(var1, var2, var3);
   }

   public boolean charTyped(char var1, int var2) {
      if (this.form == 0) {
         return super.charTyped(var1, var2);
      } else {
         if (this.focus.box.charTyped(var1, var2)) {
            this.focus.typed = Util.getMillis();
            this.wrong = "";
         }

         return true;
      }
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      float var6 = (float)this.minecraft.getWindow().getGuiScale();
      float var7 = (float)var1 * var6 / this.k;
      float var8 = (float)var3 * var6 / this.k;
      if (var5 == 0 && !broken && this.running) {
         if (this.form != 0) {
            for (SvoServersScreen.Field var12 : this.fields) {
               if (var12.over(var7, var8)) {
                  this.focus(var12);
                  var12.click(var7);
                  return true;
               }
            }
         }

         for (int var13 = this.spots.size() - 1; var13 >= 0; var13--) {
            SvoServersScreen.Spot var14 = this.spots.get(var13);
            if (var14.over(var7, var8)) {
               if (var14.action != null) {
                  if (var14.id == 9) {
                     this.grab = var8;
                  } else {
                     this.click(var14.id != 1 && var14.id < 16 ? 1.0F : 1.4F, var14.id != 1 && var14.id < 16 ? 1.0F : 0.12F);
                  }

                  var14.action.run();
               }

               return true;
            }
         }

         return true;
      } else {
         return super.mouseClicked(var1, var3, var5);
      }
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (!this.dragging) {
         return super.mouseDragged(var1, var3, var5, var6, var8);
      } else {
         float var10 = (float)(var3 * this.minecraft.getWindow().getGuiScale()) / this.k;
         float var11 = this.bottom() - 376.0F;
         float var12 = this.far();
         float var13 = var11 - this.thumb(var11);
         if (var13 > 1.0F) {
            this.scroll = this.scrollTo = Mth.clamp((var10 - 376.0F - this.grab) / var13 * var12, 0.0F, var12);
         }

         return true;
      }
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      this.dragging = false;
      return super.mouseReleased(var1, var3, var5);
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (this.form == 0) {
         this.scrollTo = Mth.clamp(this.scrollTo - (float)var5 * 96.0F, 0.0F, this.far());
      }

      return true;
   }

   private void click(float var1, float var2) {
      this.minecraft
         .getSoundManager()
         .play(
            var2 >= 1.0F
               ? SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, var1)
               : SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_BUTTON_CLICK.value(), var1, var2)
         );
   }

   private float bottom() {
      return this.dh - 96.0F - 28.0F;
   }

   private float place(int var1) {
      return var1 < this.own ? var1 * 96.0F : this.lanLine() + 52.0F + (var1 - this.own) * 96.0F;
   }

   private float lanLine() {
      return this.own == 0 ? 118.0F : this.own * 96.0F;
   }

   private float far() {
      return Math.max(0.0F, this.lanLine() + 52.0F + (this.rows.size() - this.own) * 96.0F - 8.0F - (this.bottom() - 376.0F));
   }

   private float thumb(float var1) {
      return Math.max(46.0F, var1 * var1 / (var1 + this.far()));
   }

   private void show() {
      int var1 = this.rows.indexOf(this.selected);
      float var2 = var1 < 0 ? 0.0F : this.place(var1);
      this.scrollTo = Mth.clamp(Mth.clamp(this.scrollTo, var2 + 88.0F - (this.bottom() - 376.0F), var2), 0.0F, this.far());
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      if (broken) {
         var1.fill(0, 0, this.width, this.height, -16053751);
      } else {
         try {
            this.draw(var1, var2, var3);
         } catch (Throwable var6) {
            this.fail(var6);
         }
      }
   }

   private void draw(GuiGraphics var1, int var2, int var3) {
      Window var4 = this.minecraft.getWindow();
      float var5 = (float)var4.getGuiScale();
      float var6 = var4.getWidth();
      float var7 = var4.getHeight();
      this.k = Math.max(0.2F, Math.min(var6 / 1920.0F, var7 / 1080.0F));
      this.dw = var6 / this.k;
      this.dh = var7 / this.k;
      float var8 = var2 * var5 / this.k;
      float var9 = var3 * var5 / this.k;
      if (testPointer != null) {
         var8 = testPointer[0];
         var9 = testPointer[1];
      }

      long var10 = Util.getMillis();
      float var12 = Math.min(0.1F, (float)(var10 - this.lastFrame) / 1000.0F);
      float var13 = (float)(var10 - this.openedAt) / 1000.0F;
      this.lastFrame = var10;
      if (!SvoMenuScene.paint(var1, var8 / this.dw * 2.0F - 1.0F, var9 / this.dh * 2.0F - 1.0F)) {
         var1.fill(0, 0, this.width, this.height, -16053751);
      }

      PoseStack var14 = var1.pose();
      var14.pushPose();

      try {
         var14.scale(1.0F / var5, 1.0F / var5, 1.0F);
         this.spots.clear();
         float var15 = this.fromHome ? come(var13, 0) : 1.0F;
         float var16 = this.dw * Mth.lerp(var15, 0.24F, 0.44F);
         float var17 = this.dw * Mth.lerp(var15, 0.47F, 0.8F);
         int var18 = 526350 | (int)Mth.lerp(var15, 128.0F, 160.0F) << 24;
         this.side(var1, 0.0F, 0.0F, var16, this.dh, -871888882, var18);
         this.side(var1, var16, 0.0F, var17, this.dh, var18, 526350);
         this.down(var1, this.dw * 0.6F, 0.0F, this.dw, 170.0F, 1879574542, 526350);
         float var19 = this.form == 0 ? var8 : -1000000.0F;
         float var20 = this.form == 0 ? var9 : -1000000.0F;
         float var21 = come(var13, 0);
         this.text(var1, "СЕТЕВАЯ ИГРА", 96.0F - 46.0F * (1.0F - var21), 78.0F, 58.0F, 1040.0F, fade(-990520, var21), true);
         this.who(var1);
         this.ours(var1, var19, var20, var12, come(var13, 1));
         this.list(var1, var19, var20, var12, var13);
         this.strip(var1, var19, var20, var12, come(var13, 3));
         this.formOpen = this.formOpen + ((this.form != 0 ? 1.0F : 0.0F) - this.formOpen) * (1.0F - (float)Math.exp(-var12 * 13.0F));
         if (this.form != 0) {
            this.spots.clear();
         }

         if (this.formOpen > 0.01F) {
            this.window(var1, var8, var9, var12, this.formOpen, var10);
         }

         int var22 = -1;

         for (SvoServersScreen.Spot var24 : this.spots) {
            if (var24.action != null && var24.over(var8, var9)) {
               var22 = var24.id;
            }
         }

         if (var22 >= 0 && var22 != this.hovered && !this.dragging) {
            this.click(2.0F, 0.08F);
         }

         this.hovered = var22;
         float var28 = this.fromHome ? 0.0F : 1.0F - Math.min(1.0F, var13 / 0.7F);
         if (var28 > 0.01F) {
            this.box(var1, 0.0F, 0.0F, this.dw, this.dh, (int)(var28 * 255.0F) << 24);
         }
      } finally {
         var14.popPose();
      }
   }

   private static float come(float var0, int var1) {
      float var2 = Mth.clamp((var0 - 0.05F - 0.06F * var1) / 0.45F, 0.0F, 1.0F);
      return 1.0F - (1.0F - var2) * (1.0F - var2) * (1.0F - var2);
   }

   private void who(GuiGraphics var1) {
      float var2 = this.dw - 64.0F;
      float var3 = 52.0F;
      String var4 = SvoMenuData.accountName();
      String var5 = SvoLastSeen.who();
      this.text(var1, var4, var2 - this.width(var4, 29.0F), var3, 29.0F, 900.0F, -990520, true);
      this.text(var1, var5, var2 - this.width(var5, 20.0F), var3 + this.high(29.0F) + 13.0F, 20.0F, 900.0F, -3556186, true);
   }

   private static String serverName() {
      String var0 = SvoMenuData.config().serverName;
      return var0 != null && !var0.isBlank() && !var0.equalsIgnoreCase(SvoMenuData.config().title) ? var0.toUpperCase(Locale.ROOT) : "БЕСПЛАТКА";
   }

   private void ours(GuiGraphics var1, float var2, float var3, float var4, float var5) {
      float var6 = 96.0F - 46.0F * (1.0F - var5);
      float var7 = 158.0F;
      float var8 = var7 + 150.0F;
      SvoServersScreen.Spot var9 = new SvoServersScreen.Spot(1, 96.0F, var7, 1136.0F, var8, () -> this.press(null));
      SvoServersScreen.Spot var10 = new SvoServersScreen.Spot(0, 810.0F, var7 + 26.0F, 1110.0F, var8 - 26.0F, this::play);
      this.spots.add(var9);
      this.spots.add(var10);
      if (!(var5 < 0.04F)) {
         boolean var11 = var10.over(var2, var3);
         float var12 = this.ease(1, var9.over(var2, var3) && !var11, var4);
         float var13 = this.ease(0, var11, var4);
         float var14 = var6 + 36.0F;
         float var15 = var6 + 1040.0F - 326.0F - 44.0F;
         this.plate(var1, var6, var7, var6 + 1040.0F, var8, var12, this.selected == null ? 1.0F : 0.0F, var5);
         this.sand(var1, "ИГРАТЬ", var6 + 1040.0F - 326.0F, var10.y0, var6 + 1040.0F - 26.0F, var10.y1, 58.0F, var13, true, var5);
         String var16 = serverName();
         int var17 = SvoMenuData.online >= 0 ? SvoMenuData.online : this.online;
         int var18 = Math.max(var17, SvoMenuData.online >= 0 ? SvoMenuData.max : this.max);
         boolean var19 = var17 < 0 && (this.pingFailed || this.pingData != null && cannot(this.pingData.motd) || Util.getMillis() - this.pingAt > 9000L);
         String var20 = var17 >= 0 ? var17 + " / " + var18 : (var19 ? "НЕТ СВЯЗИ" : "ПРОВЕРКА");
         String var21 = this.ping + " МС";
         float var22 = Math.max(this.width("НА СЕРВЕРЕ", 20.0F), this.width(var20, 29.0F));
         float var23 = Math.max(this.width("ПИНГ", 20.0F), this.width(var21, 29.0F));
         if (this.ping >= 0L && var17 >= 0 && var15 - var23 - 72.0F - var22 - 40.0F - var14 > this.width(var16, 39.0F)) {
            this.fact(var1, var15 - var23, var7, "ПИНГ", var21, -990520, var5);
            var15 -= var23 + 36.0F;
            this.box(var1, var15, var7 + 40.0F, var15 + 1.0F, var8 - 40.0F, fade(-12963544, var5));
            var15 -= 36.0F;
         }

         this.fact(var1, var15 - var22, var7, "НА СЕРВЕРЕ", var20, var17 >= 0 ? -990520 : (var19 ? -2068385 : -6056318), var5);
         float var24 = var15 - var22 - 40.0F - var14;
         float var25 = var7 + (150.0F - this.high(39.0F) - 18.0F - this.high(20.0F)) / 2.0F;
         this.text(var1, var16, var14 + 8.0F * var12, var25, 39.0F, var24, fade(mix(-990520, -1, var12), var5), true);
         this.text(var1, SvoMenuData.config().subtitle, var14 + 8.0F * var12, var25 + this.high(39.0F) + 18.0F, 20.0F, var24, fade(-6056318, var5), true);
      }
   }

   private void fact(GuiGraphics var1, float var2, float var3, String var4, String var5, int var6, float var7) {
      float var8 = var3 + (150.0F - this.high(20.0F) - 16.0F - this.high(29.0F)) / 2.0F;
      this.text(var1, var4, var2, var8, 20.0F, 600.0F, fade(-6056318, var7), true);
      this.text(var1, var5, var2, var8 + this.high(20.0F) + 16.0F, 29.0F, 600.0F, fade(var6, var7), true);
   }

   private void list(GuiGraphics var1, float var2, float var3, float var4, float var5) {
      float var6 = come(var5, 2);
      float var7 = 96.0F - 46.0F * (1.0F - var6);
      float var8 = 376.0F;
      float var9 = this.bottom();
      float var10 = var9 - var8;
      float var11 = this.far();
      float var12 = 1.0F - (float)Math.exp(-var4 * 16.0F);
      String var13 = "МОИ СЕРВЕРЫ";
      String var14 = "SHIFT + ↑ ↓ МЕНЯЕТ ПОРЯДОК";
      this.text(var1, var13, var7, 340.0F, 20.0F, 1040.0F, fade(-6056318, var6), true);
      float var15 = var7 + this.width(var13, 20.0F) + 22.0F;
      float var16 = var7 + 1040.0F;
      if (this.own > 1 && this.selected != null && this.selected.world == null && this.width(var14, 20.0F) < (var16 - var15) * 0.7F) {
         var16 -= this.width(var14, 20.0F);
         this.text(var1, var14, var16, 340.0F, 20.0F, 1040.0F, fade(-6056318, var6), true);
         var16 -= 22.0F;
      }

      this.box(var1, var15, 340.0F + this.high(20.0F) / 2.0F, var16, 340.0F + this.high(20.0F) / 2.0F + 1.0F, fade(-12963544, var6));
      this.scrollTo = Mth.clamp(this.scrollTo, 0.0F, var11);
      this.scroll = this.scroll + (this.scrollTo - this.scroll) * var12;
      if (Math.abs(this.scrollTo - this.scroll) < 0.4F) {
         this.scroll = this.scrollTo;
      }

      this.clip(var1, 0.0F, var8, 1137.0F, var9);

      try {
         for (int var17 = 0; var17 < this.rows.size(); var17++) {
            SvoServersScreen.Row var18 = this.rows.get(var17);
            float var19 = this.place(var17);
            var18.at = var18.at < 0.0F ? var19 : var18.at + (var19 - var18.at) * var12;
            if (Math.abs(var19 - var18.at) < 0.4F) {
               var18.at = var19;
            }

            float var20 = var8 + var18.at - this.scroll;
            if (!(var20 + 88.0F <= var8) && !(var20 >= var9)) {
               var18.ask();
               this.row(var1, var18, 16 + var17, var20, var2, var3, var12, come(var5, 2 + Math.min(var17, 5)), var8, var9);
            }
         }

         float var25 = var8 + this.lanLine() - this.scroll;
         if (this.own == 0) {
            this.text(var1, "СВОИХ СЕРВЕРОВ ПОКА НЕТ", var7, var8 + 26.0F - this.scroll, 29.0F, 1040.0F, fade(-1055018, var6), true);
            this.text(
               var1,
               "ДОБАВЬ СЕРВЕР ИЛИ ЗАЙДИ ПО АДРЕСУ",
               var7,
               var8 + 26.0F + this.high(29.0F) + 18.0F - this.scroll,
               20.0F,
               1040.0F,
               fade(-6056318, var6),
               true
            );
         }

         if (this.rows.size() > this.own) {
            this.text(var1, "ЛОКАЛЬНАЯ СЕТЬ", var7, var25 + (52.0F - this.high(20.0F)) / 2.0F, 20.0F, 1040.0F, fade(-6056318, var6), true);
         } else if (this.detector != null) {
            this.text(
               var1,
               "ИЩУ МИРЫ В ЛОКАЛЬНОЙ СЕТИ" + ".".repeat((int)(Util.getMillis() / 400L % 4L)),
               var7,
               var25 + (52.0F - this.high(20.0F)) / 2.0F,
               20.0F,
               1040.0F,
               fade(-6056318, var6),
               true
            );
         }
      } finally {
         clipEnd(var1);
      }

      if (!(var11 <= 0.0F)) {
         float var26 = this.thumb(var10);
         float var27 = var8 + (var10 - var26) * this.scroll / var11;
         float var28 = 1148.0F;
         SvoServersScreen.Spot var29 = new SvoServersScreen.Spot(9, var28 - 8.0F, var8, var28 + 14.0F, var9, () -> {
            float var5x = this.grab;
            this.grab = var5x >= var27 && var5x < var27 + var26 ? var5x - var27 : var26 / 2.0F;
            this.dragging = true;
            this.scrollTo = Mth.clamp((var5x - 376.0F - this.grab) / Math.max(1.0F, var10 - var26) * var11, 0.0F, var11);
         });
         this.spots.add(var29);
         float var21 = this.ease(9, this.dragging || var29.over(var2, var3), var4);
         this.box(var1, var28, var8, var28 + 6.0F, var9, fade(1714629410, var6));
         this.box(var1, var28, var27, var28 + 6.0F, var27 + var26, fade(mix(-9740982, -2307672, var21), var6));
      }
   }

   private void row(GuiGraphics var1, SvoServersScreen.Row var2, int var3, float var4, float var5, float var6, float var7, float var8, float var9, float var10) {
      SvoServersScreen.Spot var11 = new SvoServersScreen.Spot(var3, 96.0F, Math.max(var4, var9), 1136.0F, Math.min(var4 + 88.0F, var10), () -> this.press(var2));
      this.spots.add(var11);
      var2.hover = var2.hover + ((var11.over(var5, var6) ? 1.0F : 0.0F) - var2.hover) * var7;
      var2.pick = var2.pick + ((var2 == this.selected ? 1.0F : 0.0F) - var2.pick) * var7;
      if (!(var8 < 0.04F)) {
         float var12 = 96.0F - 46.0F * (1.0F - var8);
         float var13 = var2.hover;
         float var14 = var12 + 1040.0F - 26.0F;
         this.plate(var1, var12, var4, var12 + 1040.0F, var4 + 88.0F, var13, var2.pick, var8);
         this.picture(var1, var2, var12 + 14.0F, var4 + 12.0F, var8);
         float var15 = this.high(29.0F) + 14.0F + this.high(20.0F);
         float var16 = var4 + (88.0F - var15) / 2.0F;
         float var17 = var16 + this.high(29.0F) + 14.0F;
         float var18 = 0.0F;
         if (var2.world == null) {
            float var25 = var14 - 37.0F;
            this.signal(var1, var2, var25, var4 + 32.0F, var8);
            var14 = var25 - 20.0F;
            boolean var19 = !var2.second.isEmpty();
            String var20 = var2.secondCut.of(var2.second, 20.0F, 280.0F);
            float var21 = var2.state == 2 ? 29.0F : 20.0F;
            float var22 = this.width(var2.first, var21);
            float var23 = this.width(var20, 20.0F);
            int var24 = var2.state == 2 ? -990520 : (var2.state == 0 ? -9542829 : -2068385);
            this.text(
               var1,
               var2.first,
               var14 - var22,
               var19 ? var16 + (this.high(29.0F) - this.high(var21)) / 2.0F : var4 + (88.0F - this.high(var21)) / 2.0F,
               var21,
               600.0F,
               fade(var24, var8),
               true
            );
            this.text(
               var1, var20, var14 - var23, var2.first.isEmpty() ? var4 + (88.0F - this.high(20.0F)) / 2.0F : var17, 20.0F, 600.0F, fade(-6056318, var8), true
            );
            var18 = Math.max(var22, var23) + 34.0F;
         }

         float var26 = var12 + 14.0F + 64.0F + 22.0F;
         float var27 = var14 - var18 - var26 - 8.0F;
         this.text(
            var1,
            var2.nameCut.of(var2.name, 29.0F, var27),
            var26 + 8.0F * var13,
            var2.line.isEmpty() ? var4 + (88.0F - this.high(29.0F)) / 2.0F : var16,
            29.0F,
            1000000.0F,
            fade(var2.state == 1 ? mix(-6056318, -1055018, var13) : mix(-1055018, -1, var13), var8),
            true
         );
         this.text(
            var1,
            var2.lineCut.of(var2.line, 20.0F, var27),
            var26 + 8.0F * var13,
            var17,
            20.0F,
            1000000.0F,
            fade(var2.state != 2 && var2.state != 3 ? -9542829 : -6056318, var8),
            true
         );
      }
   }

   private void picture(GuiGraphics var1, SvoServersScreen.Row var2, float var3, float var4, float var5) {
      ResourceLocation var6 = var2.icon();
      if (var6 == null) {
         this.box(var1, var3, var4, var3 + 64.0F, var4 + 64.0F, fade(-12963544, var5));
         this.inner(var1, var3, var4, var3 + 64.0F, var4 + 64.0F, fade(-14410216, var5));
         String var9 = var2.name.substring(0, 1).toUpperCase(Locale.ROOT);
         this.text(
            var1,
            var9,
            var3 + (64.0F - this.width(var9, 39.0F)) / 2.0F,
            var4 + (64.0F - this.high(39.0F)) / 2.0F,
            39.0F,
            64.0F,
            fade(var2.state == 1 ? -9542829 : -2307672, var5),
            false
         );
      } else {
         int var7 = Math.round(64.0F * this.k);
         this.minecraft.getTextureManager().getTexture(var6).setFilter(var7 % 64 != 0, false);
         float var8 = var2.state == 1 ? 0.45F : 1.0F;
         RenderSystem.enableBlend();
         var1.setColor(var8, var8, var8, var5);
         var1.blit(var6, Math.round(var3 * this.k), Math.round(var4 * this.k), var7, var7, 0.0F, 0.0F, 64, 64, 64, 64);
         var1.setColor(1.0F, 1.0F, 1.0F, 1.0F);
      }
   }

   private void signal(GuiGraphics var1, SvoServersScreen.Row var2, float var3, float var4, float var5) {
      long var6 = var2.data.ping;
      int var8 = (var2.state == 2 || var2.state == 3) && var6 >= 0L ? (var6 < 150L ? 5 : (var6 < 300L ? 4 : (var6 < 600L ? 3 : (var6 < 1000L ? 2 : 1)))) : 0;
      int var9 = var2.state == 0 ? (int)(Util.getMillis() / 130L % 8L) : -1;

      for (int var10 = 0; var10 < 5; var10++) {
         this.box(
            var1,
            var3 + 8.0F * var10,
            var4 + 16.0F - 4.0F * var10,
            var3 + 8.0F * var10 + 5.0F,
            var4 + 24.0F,
            fade(var10 >= var8 && var10 != var9 ? -12963544 : -2307672, var5)
         );
      }
   }

   private void strip(GuiGraphics var1, float var2, float var3, float var4, float var5) {
      float var6 = this.dh - 96.0F * (this.fromHome ? 1.0F : var5);
      float var7 = var6 + (96.0F - this.high(29.0F)) / 2.0F;
      float var8 = this.width("НАЗАД", 29.0F);
      this.box(var1, 0.0F, var6, this.dw, this.dh + 1.0F, -871757560);
      this.box(var1, 0.0F, var6, this.dw, var6 + 1.0F, -12963544);

      for (String var12 : ACTIONS) {
         var8 += this.width(var12, 29.0F);
      }

      float var19 = Mth.clamp((this.dw - 96.0F - 40.0F - var8) / (ACTIONS.length * 2.0F + 1.0F), 8.0F, 34.0F);
      float var20 = 96.0F;

      for (int var22 = 0; var22 < ACTIONS.length; var22++) {
         float var24 = this.width(ACTIONS[var22], 29.0F);
         int var13 = var22;
         boolean var14 = this.can(var22);
         boolean var15 = 2 + var22 == 6 && this.sureAt != 0L;
         SvoServersScreen.Spot var16 = new SvoServersScreen.Spot(
            2 + var22, var20 - var19, var6, var20 + var24 + var19, this.dh, var14 ? () -> this.action(var13) : null
         );
         this.spots.add(var16);
         float var17 = this.ease(2 + var22, var14 && (var15 || var16.over(var2, var3)), var4);
         if (var17 > 0.01F) {
            this.box(var1, var16.x0, var6 + 1.0F, var16.x1, this.dh, fade(var15 ? 1021341791 : 618449320, var17));
            this.box(var1, var16.x0, var6, var16.x1, var6 + 2.0F, fade(var15 ? -2068385 : -2307672, var17));
         }

         String var18 = var15 ? "ТОЧНО?" : ACTIONS[var22];
         this.text(
            var1,
            var18,
            var20 + (var24 - this.width(var18, 29.0F)) / 2.0F,
            var7,
            29.0F,
            600.0F,
            fade(var15 ? -2068385 : (!var14 ? -10858429 : mix(var22 == 0 ? -990520 : -2502722, -1, var17)), var5),
            true
         );
         var20 += var24 + var19;
         this.box(var1, var20, var6 + 1.0F, var20 + 1.0F, this.dh, -13423838);
         var20 += var19;
      }

      float var23 = this.width("НАЗАД", 29.0F);
      float var25 = this.dw - 40.0F - var23;
      SvoServersScreen.Spot var26 = new SvoServersScreen.Spot(8, var25 - var19, var6, var25 + var23 + var19, this.dh, this::onClose);
      this.spots.add(var26);
      float var27 = this.ease(8, var26.over(var2, var3), var4);
      if (var27 > 0.01F) {
         this.box(var1, var26.x0, var6 + 1.0F, var26.x1, this.dh, fade(618449320, var27));
         this.box(var1, var26.x0, var6, var26.x1, var6 + 2.0F, fade(-2307672, var27));
      }

      this.text(var1, "НАЗАД", var25, var7, 29.0F, 600.0F, fade(mix(-2502722, -1, var27), var5), true);
   }

   private void window(GuiGraphics var1, float var2, float var3, float var4, float var5, long var6) {
      boolean var8 = this.form != 0;
      boolean var9 = this.shown == 1;
      this.box(var1, 0.0F, 0.0F, this.dw, this.dh, fade(-1207499259, var5));
      float var10 = 740.0F;
      float var11 = 38.0F;
      float var12 = 64.0F;
      float var13 = this.high(20.0F);
      float var14 = var13 + 14.0F + var12 + 28.0F;
      float var15 = var11 + this.high(39.0F) + 36.0F + this.fields.length * var14 + (var9 ? 0.0F : var13 + 34.0F) + 78.0F + var11;
      float var16 = 96.0F + (1040.0F - var10) / 2.0F;
      float var17 = (this.dh - var15) / 2.0F + 26.0F * (1.0F - var5);
      float var18 = var10 - var11 * 2.0F;
      this.box(var1, var16, var17, var16 + var10, var17 + var15, fade(-12963544, var5));
      this.inner(var1, var16, var17, var16 + var10, var17 + var15, fade(-133034228, var5));
      this.box(var1, var16, var17, var16 + var10, var17 + 2.0F, fade(-2307672, var5));
      float var19 = var17 + var11;
      this.text(
         var1, this.shown == 2 ? "НОВЫЙ СЕРВЕР" : (var9 ? "ПО АДРЕСУ" : "ИЗМЕНИТЬ СЕРВЕР"), var16 + var11, var19, 39.0F, var18, fade(-990520, var5), true
      );
      var19 += this.high(39.0F) + 36.0F;

      for (SvoServersScreen.Field var23 : this.fields) {
         this.text(var1, var23.caption, var16 + var11, var19, 20.0F, var18, fade(-6056318, var5), true);
         if (!this.wrong.isEmpty() && var23 == this.focus) {
            this.text(var1, this.wrong, var16 + var10 - var11 - this.width(this.wrong, 20.0F), var19, 20.0F, var18, fade(-2068385, var5), true);
         }

         var23.draw(var1, var16 + var11, var19 + var13 + 14.0F, var18, var12, var4, var5, var6);
         var19 += var14;
      }

      if (!var9) {
         SvoServersScreen.Spot var25 = new SvoServersScreen.Spot(
            12,
            var16 + var11 - 10.0F,
            var19 - 12.0F,
            var16 + var10 - var11 + 10.0F,
            var19 + var13 + 12.0F,
            () -> this.pack = ServerPackStatus.values()[(this.pack.ordinal() + 1) % 3]
         );
         if (var8) {
            this.spots.add(var25);
         }

         float var27 = this.ease(12, var8 && var25.over(var2, var3), var4);
         if (var27 > 0.01F) {
            this.box(var1, var25.x0, var25.y0, var25.x1, var25.y1, fade(517786024, var27 * var5));
         }

         String var29 = this.pack == ServerPackStatus.ENABLED ? "ДА" : (this.pack == ServerPackStatus.DISABLED ? "НЕТ" : "СПРАШИВАТЬ");
         this.text(var1, "РЕСУРСПАК", var16 + var11, var19, 20.0F, var18, fade(mix(-6056318, -1055018, var27), var5), true);
         this.text(var1, var29, var16 + var10 - var11 - this.width(var29, 20.0F), var19, 20.0F, var18, fade(mix(-2307672, -1, var27), var5), true);
         var19 += var13 + 34.0F;
      }

      float var26 = var16 + var11 + var18 * 0.62F;
      SvoServersScreen.Spot var28 = new SvoServersScreen.Spot(10, var16 + var11, var19, var26, var19 + 78.0F, this::submit);
      SvoServersScreen.Spot var30 = new SvoServersScreen.Spot(11, var26 + 16.0F, var19, var16 + var10 - var11, var19 + 78.0F, () -> this.form = 0);
      if (var8) {
         this.spots.add(var28);
         this.spots.add(var30);
      }

      this.sand(
         var1,
         var9 ? "ПОДКЛЮЧИТЬСЯ" : "СОХРАНИТЬ",
         var28.x0,
         var28.y0,
         var28.x1,
         var28.y1,
         39.0F,
         this.ease(10, var8 && var28.over(var2, var3), var4),
         ServerAddress.isValidAddress(this.fields[this.fields.length - 1].box.getValue().trim()),
         var5
      );
      float var31 = this.ease(11, var8 && var30.over(var2, var3), var4);
      this.box(var1, var30.x0, var30.y0, var30.x1, var30.y1, fade(mix(-12963544, -2307672, var31 * 0.6F), var5));
      this.inner(var1, var30.x0, var30.y0, var30.x1, var30.y1, fade(mix(-15001837, -14015717, var31), var5));
      this.text(
         var1,
         "ОТМЕНА",
         var30.x0 + (var30.x1 - var30.x0 - this.width("ОТМЕНА", 29.0F)) / 2.0F,
         var19 + (78.0F - this.high(29.0F)) / 2.0F,
         29.0F,
         400.0F,
         fade(mix(-2502722, -1, var31), var5),
         true
      );
   }

   private void plate(GuiGraphics var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8) {
      int var9 = Math.round(var2 * this.k);
      int var10 = Math.round(var3 * this.k);
      int var11 = Math.round(var4 * this.k);
      int var12 = Math.round(var5 * this.k);
      int var13 = fade(mix(-13423838, -2307672, Math.max(0.3F * var6, 0.62F * var7)), var8);
      var1.fill(var9, var10, var11, var12, fade(-535095533, var8));
      if (var6 + var7 > 0.01F) {
         var1.fill(var9, var10, var11, var12, fade(-2307672, var8 * (0.08F * var6 + 0.07F * var7)));
      }

      var1.fill(var9, var10, var11, var10 + 1, var13);
      var1.fill(var9, var12 - 1, var11, var12, var13);
      var1.fill(var9, var10 + 1, var9 + 1, var12 - 1, var13);
      var1.fill(var11 - 1, var10 + 1, var11, var12 - 1, var13);
      if (var7 > 0.01F) {
         this.box(var1, var2, var3, var2 + 4.0F, var5, fade(-2307672, var8 * var7));
      }
   }

   private void sand(GuiGraphics var1, String var2, float var3, float var4, float var5, float var6, float var7, float var8, boolean var9, float var10) {
      if (var9) {
         double var11 = SvoMenuTrack.now();
         this.halo(
            var1, var3, var4, var5, var6, 38.0F, fade(-995700, var10 * (0.32F * var8 + 0.08F * SvoMenuTrack.bass(var11) + 0.12F * SvoMenuTrack.ring(var11)))
         );
      }

      this.box(var1, var3, var4, var5, var6, fade(var9 ? -990520 : -12963544, var10));
      this.inner(var1, var3, var4, var5, var6, fade(var9 ? mix(-2307672, -990520, var8) : -14015717, var10));
      this.text(
         var1,
         var2,
         var3 + (var5 - var3 - this.width(var2, var7)) / 2.0F,
         var4 + (var6 - var4 - this.high(var7)) / 2.0F,
         var7,
         var5 - var3,
         fade(var9 ? -15068147 : -6056318, var10),
         false
      );
   }

   private String fit(String var1, float var2, float var3) {
      if (this.width(var1, var2) <= var3) {
         return var1;
      } else {
         int var4 = var1.length();

         while (var4 > 1 && this.width(var1.substring(0, var4).stripTrailing() + "..", var2) > var3) {
            var4--;
         }

         return var1.substring(0, var4).stripTrailing() + "..";
      }
   }

   private float ease(int var1, boolean var2, float var3) {
      this.hover[var1] = this.hover[var1] + ((var2 ? 1.0F : 0.0F) - this.hover[var1]) * (1.0F - (float)Math.exp(-var3 * 16.0F));
      return this.hover[var1];
   }

   private int cell(float var1) {
      return Math.max(this.k >= 0.42F ? 2 : 1, Math.round(var1 * this.k / 10.0F));
   }

   private float high(float var1) {
      return 7.0F * this.cell(var1) / this.k;
   }

   private static int piece(String var0, int var1) {
      int var2 = var0.indexOf(38, var1);
      return var2 < 0 ? var0.length() : var2 + 1;
   }

   private float advance(String var1, float var2) {
      int var3 = this.cell(var2);
      float var4 = 0.0F;
      int var5 = 0;

      while (var5 < var1.length()) {
         int var6 = piece(var1, var5);
         var4 += MineText.width(var1.substring(var5, var6), 10.0F * var3, 1.0F) + var3;
         var5 = var6;
      }

      return var4 / this.k;
   }

   private float width(String var1, float var2) {
      return var1.isEmpty() ? 0.0F : this.advance(var1, var2) - this.cell(var2) / this.k;
   }

   private void text(GuiGraphics var1, String var2, float var3, float var4, float var5, float var6, int var7, boolean var8) {
      if (var7 >>> 24 >= 8 && var2 != null && !var2.isEmpty()) {
         int var9 = this.cell(var5);
         float var10 = var3 * this.k;
         String var11 = this.fit(var2, var5, var6);
         int var12 = 0;

         while (var12 < var11.length()) {
            int var13 = piece(var11, var12);
            String var14 = var11.substring(var12, var13);
            MineText.draw(var1, var14, var10, var4 * this.k, 10.0F * var9, 1.0F, var7, var8);
            var10 += MineText.width(var14, 10.0F * var9, 1.0F) + var9;
            var12 = var13;
         }
      }
   }

   private void box(GuiGraphics var1, float var2, float var3, float var4, float var5, int var6) {
      if (var6 >>> 24 != 0) {
         int var7 = Math.round(var2 * this.k);
         int var8 = Math.round(var3 * this.k);
         var1.fill(var7, var8, Math.max(var7 + 1, Math.round(var4 * this.k)), Math.max(var8 + 1, Math.round(var5 * this.k)), var6);
      }
   }

   private void inner(GuiGraphics var1, float var2, float var3, float var4, float var5, int var6) {
      var1.fill(Math.round(var2 * this.k) + 1, Math.round(var3 * this.k) + 1, Math.round(var4 * this.k) - 1, Math.round(var5 * this.k) - 1, var6);
   }

   private void clip(GuiGraphics var1, float var2, float var3, float var4, float var5) {
      var1.flush();
      int var6 = Math.max(0, Math.round(var2 * this.k));
      int var7 = Math.round(var3 * this.k);
      int var8 = Math.round(var4 * this.k);
      int var9 = Math.round(var5 * this.k);
      RenderSystem.enableScissor(var6, this.minecraft.getWindow().getHeight() - var9, Math.max(0, var8 - var6), Math.max(0, var9 - var7));
   }

   private static void clipEnd(GuiGraphics var0) {
      var0.flush();
      RenderSystem.disableScissor();
   }

   private void quad(GuiGraphics var1, float var2, float var3, float var4, float var5, int var6, int var7, int var8, int var9) {
      Matrix4f var10 = var1.pose().last().pose();
      VertexConsumer var11 = var1.bufferSource().getBuffer(RenderType.gui());
      var11.vertex(var10, var2 * this.k, var3 * this.k, 0.0F).color(var6).endVertex();
      var11.vertex(var10, var2 * this.k, var5 * this.k, 0.0F).color(var8).endVertex();
      var11.vertex(var10, var4 * this.k, var5 * this.k, 0.0F).color(var9).endVertex();
      var11.vertex(var10, var4 * this.k, var3 * this.k, 0.0F).color(var7).endVertex();
      var1.flush();
   }

   private void side(GuiGraphics var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      this.quad(var1, var2, var3, var4, var5, var6, var7, var6, var7);
   }

   private void down(GuiGraphics var1, float var2, float var3, float var4, float var5, int var6, int var7) {
      this.quad(var1, var2, var3, var4, var5, var7, var6, var7, var7);
   }

   private void halo(GuiGraphics var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      if (var7 >>> 24 >= 3) {
         int var9 = var7 & 16777215;
         this.quad(var1, var2, var3 - var6, var4, var3, var9, var9, var7, var7);
         this.quad(var1, var2, var5, var4, var5 + var6, var7, var7, var9, var9);
         this.quad(var1, var2 - var6, var3, var2, var5, var9, var7, var9, var7);
         this.quad(var1, var4, var3, var4 + var6, var5, var7, var9, var7, var9);
         this.quad(var1, var2 - var6, var3 - var6, var2, var3, var9, var9, var9, var7);
         this.quad(var1, var4, var3 - var6, var4 + var6, var3, var9, var9, var7, var9);
         this.quad(var1, var2 - var6, var5, var2, var5 + var6, var9, var7, var9, var9);
         this.quad(var1, var4, var5, var4 + var6, var5 + var6, var7, var9, var9, var9);
      }
   }

   private static int fade(int var0, float var1) {
      return Math.round((var0 >>> 24) * Mth.clamp(var1, 0.0F, 1.0F)) << 24 | var0 & 16777215;
   }

   private static int mix(int var0, int var1, float var2) {
      int var3 = 0;

      for (byte var4 = 0; var4 < 32; var4 += 8) {
         int var5 = var0 >>> var4 & 0xFF;
         int var6 = var1 >>> var4 & 0xFF;
         var3 |= Math.round(var5 + (var6 - var5) * Mth.clamp(var2, 0.0F, 1.0F)) << var4;
      }

      return var3;
   }

   private final class Cut {
      private String from;
      private String to;
      private float room;
      private float scale;

      String of(String var1, float var2, float var3) {
         if (var1.equals(this.from) && Math.abs(var3 - this.room) < 0.5F && SvoServersScreen.this.k == this.scale) {
            return this.to;
         } else {
            this.from = var1;
            this.room = var3;
            this.scale = SvoServersScreen.this.k;
            return this.to = SvoServersScreen.this.fit(var1, var2, var3);
         }
      }
   }

   private final class Field {
      final String caption;
      final String hint;
      final EditBox box;
      float x0;
      float y0;
      float x1;
      float y1;
      float shift;
      float light;
      long typed;
      long clicked;

      Field(String var2, String var3, int var4, String var5) {
         this.caption = var2;
         this.hint = var3;
         this.box = new EditBox(SvoServersScreen.this.font, 0, 0, 10000, 20, Component.literal(var2));
         this.box.setMaxLength(var4);
         this.box.setValue(var5 == null ? "" : var5);
      }

      boolean over(float var1, float var2) {
         return var1 >= this.x0 && var1 < this.x1 && var2 >= this.y0 && var2 < this.y1;
      }

      void click(float var1) {
         String var2 = this.box.getValue();
         long var3 = Util.getMillis();
         if (var3 - this.clicked < 250L) {
            this.box.moveCursorToEnd();
            this.box.setHighlightPos(0);
         } else {
            this.clicked = var3;
            float var5 = var1 - this.x0 - 18.0F + this.shift;
            float var6 = Float.MAX_VALUE;
            int var7 = 0;

            for (int var8 = 0; var8 <= var2.length(); var8++) {
               float var9 = Math.abs(SvoServersScreen.this.advance(var2.substring(0, var8), 29.0F) - var5);
               if (var9 < var6) {
                  var6 = var9;
                  var7 = var8;
               }
            }

            this.box.setCursorPosition(var7);
            this.box.setHighlightPos(var7);
         }
      }

      void draw(GuiGraphics var1, float var2, float var3, float var4, float var5, float var6, float var7, long var8) {
         this.x0 = var2;
         this.y0 = var3;
         this.x1 = var2 + var4;
         this.y1 = var3 + var5;
         boolean var10 = this == SvoServersScreen.this.focus && SvoServersScreen.this.form != 0;
         this.light = this.light + ((var10 ? 1.0F : 0.0F) - this.light) * (1.0F - (float)Math.exp(-var6 * 16.0F));
         SvoServersScreen.this.box(var1, this.x0, this.y0, this.x1, this.y1, SvoServersScreen.fade(SvoServersScreen.mix(-12963544, -2307672, this.light), var7));
         SvoServersScreen.this.inner(var1, this.x0, this.y0, this.x1, this.y1, SvoServersScreen.fade(-15988216, var7));
         String var11 = this.box.getValue();
         String var12 = this.box.getHighlighted();
         int var13 = Mth.clamp(this.box.getCursorPosition(), 0, var11.length());
         int var14 = var13;
         int var15 = var13;
         if (!var12.isEmpty()) {
            if (var11.startsWith(var12, var13)) {
               var15 = var13 + var12.length();
            } else {
               var14 = Math.max(0, var13 - var12.length());
            }
         }

         float var16 = var4 - 36.0F;
         float var17 = SvoServersScreen.this.cell(29.0F) / SvoServersScreen.this.k;
         float var18 = SvoServersScreen.this.advance(var11.substring(0, var13), 29.0F);
         float var19 = this.y0 + (var5 - SvoServersScreen.this.high(29.0F)) / 2.0F;
         this.shift = Mth.clamp(this.shift, Math.max(0.0F, var18 - var16 + var17), var18);
         this.shift = Math.min(this.shift, Math.max(0.0F, SvoServersScreen.this.advance(var11, 29.0F) - var16 + var17));
         float var20 = this.x0 + 18.0F - this.shift;
         SvoServersScreen.this.clip(var1, this.x0 + 12.0F, this.y0, this.x1 - 12.0F, this.y1);

         try {
            if (var15 > var14) {
               SvoServersScreen.this.box(
                  var1,
                  var20 + SvoServersScreen.this.advance(var11.substring(0, var14), 29.0F) - var17,
                  var19 - 9.0F,
                  var20 + SvoServersScreen.this.advance(var11.substring(0, var15), 29.0F),
                  var19 + SvoServersScreen.this.high(29.0F) + 9.0F,
                  SvoServersScreen.fade(1725745576, var7)
               );
            }

            if (var11.isEmpty() && !this.hint.isEmpty()) {
               SvoServersScreen.this.text(
                  var1, this.hint, var20 + (var10 ? var17 * 2.0F : 0.0F), var19, 29.0F, var16, SvoServersScreen.fade(-10858429, var7), false
               );
            }

            SvoServersScreen.this.text(var1, var11, var20, var19, 29.0F, 1000000.0F, SvoServersScreen.fade(-1055018, var7), false);
            if (var10 && (var8 - this.typed) % 1060L < 530L) {
               SvoServersScreen.this.box(
                  var1,
                  var20 + var18 - var17,
                  var19 - 7.0F,
                  var20 + var18,
                  var19 + SvoServersScreen.this.high(29.0F) + 7.0F,
                  SvoServersScreen.fade(-990520, var7)
               );
            }
         } finally {
            SvoServersScreen.clipEnd(var1);
         }
      }
   }

   private final class Row {
      final ServerData data;
      final LanServer world;
      final SvoServersScreen.Cut nameCut = SvoServersScreen.this.new Cut();
      final SvoServersScreen.Cut lineCut = SvoServersScreen.this.new Cut();
      final SvoServersScreen.Cut secondCut = SvoServersScreen.this.new Cut();
      int index;
      float at = -1.0F;
      float hover;
      float pick;
      int state;
      String name;
      String line = "";
      String first = "";
      String second = "";
      private Component motd;
      private FaviconTexture icon;
      private byte[] iconBytes;
      private long askedAt;
      private volatile boolean failed;

      Row(ServerData var2, LanServer var3) {
         this.data = var2;
         this.world = var3;
         this.named();
         if (var3 != null) {
            this.state = 2;
            this.line = SvoServersScreen.this.minecraft.options.hideServerAddress ? "МИР В ЛОКАЛЬНОЙ СЕТИ" : var2.ip;
         } else {
            this.look(Util.getMillis());
         }
      }

      void named() {
         this.name = SvoServersScreen.plain(this.data.name);
         if (this.name.isEmpty()) {
            this.name = "БЕЗ НАЗВАНИЯ";
         }
      }

      void ask() {
         if (this.world == null && !this.data.pinged && SvoServersScreen.testServers == null) {
            this.data.pinged = true;
            this.data.ping = -2L;
            this.data.motd = CommonComponents.EMPTY;
            this.data.status = CommonComponents.EMPTY;
            this.askedAt = Util.getMillis();
            ServerStatusPinger var1 = SvoServersScreen.this.pinger;
            ServerList var2 = SvoServersScreen.this.servers;
            SvoServersScreen.async(() -> {
               try {
                  if (var1 == SvoServersScreen.this.pinger) {
                     var1.pingServer(this.data, () -> SvoServersScreen.this.minecraft.execute(() -> {
                        if (SvoServersScreen.this.running && var2 == SvoServersScreen.this.servers) {
                           SvoServersScreen.this.save();
                        }
                     }));
                  }
               } catch (Throwable var4) {
                  this.failed = true;
               }
            });
         }
      }

      void look(long var1) {
         if (this.world == null) {
            boolean var3 = this.data.players != null || this.data.ping >= 0L;
            this.state = var3
               ? (this.data.protocol == SharedConstants.getCurrentVersion().getProtocolVersion() ? 2 : 3)
               : (!this.failed && !SvoServersScreen.cannot(this.data.motd) && (this.askedAt == 0L || var1 - this.askedAt <= 15000L) ? 0 : 1);
            this.first = this.state == 1
               ? "НЕ ОТВЕЧАЕТ"
               : (
                  this.state == 0
                     ? "ПРОВЕРКА"
                     : (
                        this.state == 3
                           ? "ДРУГАЯ ВЕРСИЯ"
                           : (this.data.players == null ? "" : this.data.players.online() + " / " + this.data.players.max())
                     )
               );
            this.second = this.state == 2 && this.data.ping >= 0L
               ? this.data.ping + " МС"
               : (this.state == 3 && this.data.version != null ? SvoServersScreen.plain(this.data.version.getString()) : "");
            if (!var3) {
               this.motd = null;
               this.line = SvoServersScreen.this.minecraft.options.hideServerAddress ? "" : this.data.ip;
            } else if (this.motd != this.data.motd) {
               this.motd = this.data.motd;
               this.line = this.motd == null ? "" : SvoServersScreen.plain(this.motd.getString());
               if (this.line.isEmpty() && !SvoServersScreen.this.minecraft.options.hideServerAddress) {
                  this.line = this.data.ip;
               }
            }
         }
      }

      ResourceLocation icon() {
         byte[] var1 = this.data.getIconBytes();
         if (!Arrays.equals(var1, this.iconBytes)) {
            this.iconBytes = var1;

            try {
               if (this.icon == null) {
                  this.icon = FaviconTexture.forServer(SvoServersScreen.this.minecraft.getTextureManager(), this.data.ip);
               }

               if (var1 == null) {
                  this.icon.clear();
               } else {
                  this.icon.upload(NativeImage.read(var1));
               }
            } catch (Throwable var3) {
               this.iconBytes = null;
               this.data.setIconBytes(null);
               SvoServersScreen.this.save();
            }
         }

         return this.iconBytes != null && this.icon != null ? this.icon.textureLocation() : null;
      }

      void close() {
         if (this.icon != null) {
            this.icon.close();
         }

         this.icon = null;
         this.iconBytes = null;
      }
   }

   private record Spot(int id, float x0, float y0, float x1, float y1, Runnable action) {
      boolean over(float var1, float var2) {
         return var1 >= this.x0 && var1 < this.x1 && var2 >= this.y0 && var2 < this.y1;
      }
   }
}
