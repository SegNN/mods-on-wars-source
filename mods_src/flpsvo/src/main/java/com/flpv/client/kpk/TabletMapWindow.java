package com.flpv.client.kpk;

import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVKeyMappings;
import com.flpv.client.gui.economy.FLPVEconomyClient;
import com.flpv.client.hud.BattleHud;
import com.flpv.client.hud.ConvoyMarksClient;
import com.flpv.client.hud.FLPVUgonkaClient;
import com.flpv.client.hud.HousingPlotsClient;
import com.flpv.client.hud.PathMark;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.kpk.app.OrgState;
import com.flpv.client.kpk.app.SupplierState;
import com.flpv.client.kpk.app.VehiclesApp;
import com.flpv.client.org.OrgTags;
import com.flpv.client.ui.UiFont;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.data.MapLine;
import com.flpv.data.MapMarker;
import com.flpv.data.MapMarkerType;
import com.flpv.data.MarkerTtl;
import com.flpv.map.AllyPositionsS2CPacket;
import com.flpv.network.FLPVFactoryOrdersSyncS2CPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.MarkerCreateRequestPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.DoubleStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.joml.Matrix4f;
import org.joml.Vector2f;

public final class TabletMapWindow implements TabletWindow {
   private static final float REF_W = 990.0F;
   private static final float REF_H = 510.0F;
   private static final double ZOOM_SPEED = 18.0;
   private static final double MAX_SCALE = 10.0;
   private static final double[] LEVELS = new double[]{0.125, 0.25, 0.5, 1.0, 2.0, 3.0, 4.0, 6.0, 8.0, 12.0, 16.0, 24.0, 32.0, 48.0, 64.0};
   private static final float FADE_SECONDS = 0.25F;
   private static final int GRID = 869910437;
   private static final int CELL_LABEL = -926172259;
   private static final int ALLY = -9391366;
   private static final String[] ZONES = new String[]{
      "Тир", "Завод", "Шахта", "Нефтекачка", "Нейтральная зона", "Лесопилка", "ПВД", "Аренда", "Гараж", "Авиация", "Перебойщик"
   };
   static final List<TabletMapWindow.Ally> SMOKE_ALLIES = new ArrayList<>();
   private final Runnable closeRequest;
   private boolean focused;
   private boolean viewReady;
   private boolean dragging;
   private boolean pillPressed;
   private double centerX;
   private double centerZ;
   private double scale;
   private double targetScale;
   private double anchorWorldX;
   private double anchorWorldZ;
   private double anchorX;
   private double anchorY;
   private float module = 1.0F;
   private float densityX = 1.0F;
   private float densityY = 1.0F;
   private float width = 800.0F;
   private float height = 528.0F;
   private float unit = 1.0F;
   private double cursorX;
   private double cursorY;
   private float age;
   private double snapX;
   private double snapY;
   private double wheel;
   private float floor;
   private float[] boxes = new float[1024];
   private final List<MapCapturePanel.Rect> cards = new ArrayList<>();
   private Matrix4f matrix = new Matrix4f();
   private TabletMapWindow.Menu menu;
   private MapSettings settings;
   private boolean panelOpen = true;
   private boolean captureMode;
   private int pickCol = -1;
   private int pickRow = -1;
   private double pressX;
   private double pressY;
   private boolean moved;
   private MapCapturePanel.Rect tabMap;
   private MapCapturePanel.Rect tabCapture;
   private MapCapturePanel.Rect tabWay;
   private MapCapturePanel.Rect confirmButton;
   private MapCapturePanel.Rect panelHeader;
   private static final int SQUARE_GREY = -4932410;
   private static final String[] DIGITS = new String[]{"0", "1", "2", "3", "4", "5", "6", "7", "8", "9"};
   private boolean panelOver;
   private KpkPlan.Tool tool = KpkPlan.Tool.NONE;
   private final List<double[]> arrow = new ArrayList<>();
   private boolean typing;
   private String caption = "";
   private String planNote = "";
   private long planNoteUntil;
   private final List<TabletMapWindow.PlanButton> planButtons = new ArrayList<>();
   private static final int WAY = -5082896;
   private static final int WAY_EDGE = -803993056;
   private static final int WAY_LIGHT = -990977;
   private boolean wayMode;
   private MapCapturePanel.Rect listCard;
   private MapCapturePanel.Rect cancelButton;
   private int listFirst;
   private final List<TabletMapWindow.PlaceKey> placeKeys = new ArrayList<>();
   private List<NavPlaces.Row> measuredRows = List.of();
   private double[] measuredAt = new double[0];
   private float[] lines = new float[1024];
   private long showWayAt;
   private NavNet.Way ledFrom;
   private double[] fly;
   private float flown;

   public TabletMapWindow(Runnable var1) {
      this.closeRequest = var1;
   }

   private void icon(MapGfx var1, int var2, float var3, float var4, int var5) {
      var1.sheetIcon(var2, var3, var4, this.module, var5);
   }

   private float half() {
      return 7.5F * this.module;
   }

   @Override
   public boolean isOpaque() {
      return true;
   }

   @Override
   public void prepareSurface(TabletSurfaceView var1) {
      this.densityX = Math.max(0.01F, var1.scaleX());
      this.densityY = Math.max(0.01F, var1.scaleY());
      this.width = 800.0F * this.densityX;
      this.height = 528.0F * this.densityY;
      this.unit = Math.max(0.35F, Math.min(this.width / 990.0F, this.height / 510.0F));
      this.module = Math.max(1, Math.round(this.unit * 1.5F));
      this.matrix = new Matrix4f(var1.glass())
         .translate(-7.825F, 10.45F, 0.35599998F)
         .scale(0.0195625F, -0.017992424F, 1.0F)
         .scale(1.0F / this.densityX, 1.0F / this.densityY, 1.0F);
      Vector2f var2 = var1.rest() == null ? var1.project(0.0, 0.0) : null;
      if (var2 != null) {
         this.matrix.translate(Math.round(var2.x) - var2.x, Math.round(var2.y) - var2.y, 0.0F);
      }
   }

   @Override
   public void render(GuiGraphics var1, double var2, double var4, float var6) {
      this.cursorX = var2 * this.densityX;
      this.cursorY = var4 * this.densityY;
      this.age += var6;
      KpkPlan.tick();
      MapStore.tick();
      if (MapStore.state() == MapStore.State.READY) {
         this.settings = MapStore.settings();
         if (!this.viewReady) {
            this.initView();
         }

         this.glide(var6);
         this.updateZoom(var6);
         this.clampView();
         this.snapX = this.snapY = 0.0;
         if (this.scale == this.targetScale) {
            this.snapX = Math.round(this.screenX(this.settings.minX())) - this.screenX(this.settings.minX());
            this.snapY = Math.round(this.screenY(this.settings.minZ())) - this.screenY(this.settings.minZ());
         }
      }
   }

   private void initView() {
      double var1 = this.minScale();
      this.scale = this.targetScale = this.level(Mth.clamp(var1 * 2.0, var1, this.maxScale()), 0);
      LocalPlayer var3 = Minecraft.getInstance().player;
      this.centerX = var3 == null ? (this.settings.minX() + this.settings.maxX()) / 2.0 : var3.getX();
      this.centerZ = var3 == null ? (this.settings.minZ() + this.settings.maxZ()) / 2.0 : var3.getZ();
      this.planNote("ЛКМ: метка внимания на 15 секунд · ПКМ: меню, метка видна в мире минуту");
      this.viewReady = true;
   }

   private double minScale() {
      double var1 = this.width / this.settings.width();
      double var3 = this.height / this.settings.height();
      return this.wayMode ? Math.min(var1, var3) : Math.max(var1, var3);
   }

   private double maxScale() {
      return Math.max(10.0, this.minScale());
   }

   private double screenX(double var1) {
      return this.width / 2.0F + (var1 - this.centerX) * this.scale + this.snapX;
   }

   private double screenY(double var1) {
      return this.height / 2.0F + (var1 - this.centerZ) * this.scale + this.snapY;
   }

   private double worldX(double var1) {
      return this.centerX + (var1 - this.width / 2.0F - this.snapX) / this.scale;
   }

   private double worldZ(double var1) {
      return this.centerZ + (var1 - this.height / 2.0F - this.snapY) / this.scale;
   }

   private double level(double var1, int var3) {
      double var4 = this.minScale();
      double var6 = this.maxScale();
      double var8 = this.settings.width() / MapStore.imageWidth();
      double var10 = var4;

      for (double var15 : LEVELS) {
         double var17 = var15 / var8;
         if (!(var17 < var4 * 1.08) && !(var17 > var6)) {
            if (var3 > 0) {
               if (var17 > var1 * 1.01) {
                  return var17;
               }
            } else if (var3 < 0) {
               if (var17 < var1 * 0.99) {
                  var10 = var17;
               }
            } else if (Math.abs(Math.log(var17 / var1)) < Math.abs(Math.log(var10 / var1))) {
               var10 = var17;
            }
         }
      }

      return var3 > 0 ? var1 : var10;
   }

   private void updateZoom(float var1) {
      this.targetScale = Mth.clamp(this.targetScale, this.minScale(), this.maxScale());
      this.scale = Math.min(this.scale, this.maxScale());
      double var2 = this.targetScale - this.scale;
      if (Math.abs(var2) < 1.0E-5) {
         this.scale = this.targetScale;
      } else {
         double var4 = Math.abs(var2) < this.scale * 1.0E-4 ? this.targetScale : this.scale + var2 * (1.0 - Math.exp(-18.0 * Math.min((double)var1, 0.05)));
         this.scale = var4;
         this.centerX = this.anchorWorldX - (this.anchorX - this.width / 2.0F) / this.scale;
         this.centerZ = this.anchorWorldZ - (this.anchorY - this.height / 2.0F) / this.scale;
      }
   }

   private void clampView() {
      double var1 = this.width / (2.0 * this.scale);
      double var3 = this.height / (2.0 * this.scale);
      double var5 = this.wayMode ? 300.0F * this.unit / this.scale : 0.0;
      double var7 = this.wayMode ? 60.0F * this.unit / this.scale : 0.0;
      double var9 = this.wayMode ? 96.0F * this.unit / this.scale : 0.0;
      this.centerX = inside(this.centerX, this.settings.minX() + var1, this.settings.maxX() - var1 + var5);
      this.centerZ = inside(this.centerZ, this.settings.minZ() + var3 - var7, this.settings.maxZ() - var3 + var9);
   }

   private static double inside(double var0, double var2, double var4) {
      return var2 >= var4 ? (var2 + var4) / 2.0 : Mth.clamp(var0, var2, var4);
   }

   private void anchorAt(double var1, double var3) {
      this.anchorX = var1;
      this.anchorY = var3;
      this.anchorWorldX = this.worldX(var1);
      this.anchorWorldZ = this.worldZ(var3);
   }

   @Override
   public void renderSurfaceOverlay(TabletSurfaceView var1) {
      MapGfx var2 = new MapGfx(this.matrix);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      var2.rect(-1.0F, -1.0F, this.width + 1.0F, this.height + 1.0F, -15856630);
      this.panelHeader = null;
      UiFont.enterCaps();

      try {
         if (MapStore.state() == MapStore.State.READY && this.settings != null && this.viewReady) {
            this.drawMap(var2);
            this.drawFog(var2);
            this.drawZones(var2);
            this.drawGrid(var2);
            this.drawUnexplored(var2);
            this.drawRoute(var2);
            this.drawActiveSquare(var2);
            this.drawWeedDealer(var2);
            this.drawCodes(var2);
            this.drawBases(var2);
            this.drawZoneIcons(var2);
            this.drawPmcZones(var2);
            this.drawHousing(var2);
            this.drawMarkers(var2);
            this.drawPlan(var2);
            this.drawWeedRoute(var2);
            this.drawSupplies(var2);
            this.drawUgonki(var2);
            this.drawConvoys(var2);
            this.drawCapturePoints(var2);
            this.drawSelf(var2, true);
            this.drawPlayers(var2);
            this.drawSelf(var2, false);
            this.drawHud(var2);
            this.drawCapturePanel(var2);
            this.drawTabs(var2);
            this.drawChoice(var2);
            this.drawPlanUi(var2);
            this.drawPlaces(var2);
            this.drawMenu(var2);
         } else {
            boolean var3 = MapStore.state() == MapStore.State.FAILED;
            var2.word(
               var3 ? "Карта не найдена" : "Загрузка карты…",
               this.width / 2.0F,
               this.height / 2.0F,
               Math.round(14.0F * this.unit),
               var3 ? -2070182 : -6056318,
               1
            );
         }
      } finally {
         UiFont.exitCaps();
      }

      float var7 = TabletViewPose.smooth(this.age / 0.25F);
      if (var7 < 1.0F) {
         var2.rect(-1.0F, -1.0F, this.width + 1.0F, this.height + 1.0F, Math.round((1.0F - var7) * 255.0F) << 24);
      }
   }

   private int textPx() {
      return Math.max(8, Math.round(11.5F * this.unit));
   }

   private int smallPx() {
      return Math.max(8, Math.round(10.5F * this.unit));
   }

   private float hair() {
      return Math.max(1, Math.round(this.unit * 0.75F));
   }

   private float bold() {
      return Math.max(2, Math.round(this.unit * 1.3F));
   }

   private float frame() {
      return 2.0F * this.bold() + this.hair();
   }

   private int box(int var1, float var2, float var3, float var4, float var5) {
      var2 = Math.max(-1, Math.round(var2));
      var3 = Math.max(-1, Math.round(var3));
      var4 = Math.min(this.width + 1.0F, (float)Math.round(var4));
      var5 = Math.min(this.height + 1.0F, (float)Math.round(var5));
      if (!(var4 <= var2) && !(var5 <= var3)) {
         if (var1 + 4 > this.boxes.length) {
            this.boxes = Arrays.copyOf(this.boxes, this.boxes.length * 2);
         }

         this.boxes[var1] = var2;
         this.boxes[var1 + 1] = var3;
         this.boxes[var1 + 2] = var4;
         this.boxes[var1 + 3] = var5;
         return var1 + 4;
      } else {
         return var1;
      }
   }

   private void area(MapGfx var1, float var2, float var3, float var4, float var5, int var6) {
      var1.rects(this.boxes, this.box(0, var2, var3, var4, var5) / 4, var6);
   }

   private void border(MapGfx var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      var2 = Math.round(var2);
      var3 = Math.round(var3);
      var4 = Math.round(var4);
      var5 = Math.round(var5);
      int var8 = this.box(0, var2, var3, var4, var3 + var6);
      var8 = this.box(var8, var2, var5 - var6, var4, var5);
      var8 = this.box(var8, var2, var3 + var6, var2 + var6, var5 - var6);
      var1.rects(this.boxes, this.box(var8, var4 - var6, var3 + var6, var4, var5 - var6) / 4, var7);
   }

   private void bar(MapGfx var1, float var2, float var3, float var4, float var5, int var6) {
      float var7 = this.hair();
      float var8 = Math.max(3, Math.round(3.5F * this.unit));
      float var9 = Math.round(var2 - var4 / 2.0F);
      var3 = Math.round(var3);
      var1.rect(var9 - var7, var3 - var7, var9 + var4 + var7, var3 + var8 + var7, -15791094);
      var1.rect(var9, var3, var9 + Math.round(var4 * var5), var3 + var8, var6);
   }

   private void under(MapGfx var1, String var2, float var3, float var4, int var5, int var6) {
      var1.caption(var2, var3, var4 + this.half() + this.module, var5, var6, 1);
   }

   private void over(MapGfx var1, String var2, float var3, float var4, int var5, int var6) {
      var1.caption(var2, var3, var4 - this.half() - this.module - TabletText.cap(var5)[1], var5, var6, 1);
   }

   private void card(MapGfx var1, float var2, float var3, float var4, float var5) {
      var1.card(var2, var3, var4, var5, this.hair(), -12963544, -15265008);
      this.cards.add(new MapCapturePanel.Rect(var2, var3, var4, var5));
   }

   private boolean on(MapCapturePanel.Rect var1) {
      return this.menu == null && var1.contains(this.cursorX, this.cursorY);
   }

   private void key(MapGfx var1, MapCapturePanel.Rect var2, String var3, int var4, boolean var5, int var6) {
      boolean var7 = this.on(var2);
      var1.card(
         var2.x0(),
         var2.y0(),
         var2.x1(),
         var2.y1(),
         this.hair(),
         var5 ? (var7 ? -990520 : -2307672) : (var7 ? -4217476 : -12963544),
         var5 ? (var7 ? -990520 : -2307672) : (var7 ? -13686752 : -14870251)
      );
      var1.word(var3, (var2.x0() + var2.x1()) / 2.0F, (var2.y0() + var2.y1()) / 2.0F, var4, var5 ? -15068147 : (var7 && var6 == -6056318 ? -1055018 : var6), 1);
   }

   private void drawMap(MapGfx var1) {
      double var2 = Math.max(this.worldX(-1.0), this.settings.minX());
      double var4 = Math.min(this.worldX(this.width + 1.0F), this.settings.maxX());
      double var6 = Math.max(this.worldZ(-1.0), this.settings.minZ());
      double var8 = Math.min(this.worldZ(this.height + 1.0F), this.settings.maxZ());
      if (!(var4 <= var2) && !(var8 <= var6)) {
         double var10 = this.scale * this.settings.width() / MapStore.imageWidth();
         double var12 = Math.log(var10) / Math.log(2.0);
         MapStore.still(var10 > 0.99, this.scale == this.targetScale && var10 < 0.99 && Math.abs(var12 - Math.rint(var12)) < 0.08);
         var1.texture(
            MapStore.texture(),
            (float)this.screenX(var2),
            (float)this.screenY(var6),
            (float)this.screenX(var4),
            (float)this.screenY(var8),
            (float)((var2 - this.settings.minX()) / this.settings.width()),
            (float)((var6 - this.settings.minZ()) / this.settings.height()),
            (float)((var4 - this.settings.minX()) / this.settings.width()),
            (float)((var8 - this.settings.minZ()) / this.settings.height()),
            -1
         );
      }
   }

   private void drawFog(MapGfx var1) {
      if (MapFog.hides()) {
         double var2 = Math.max(this.worldX(-1.0), this.settings.minX());
         double var4 = Math.min(this.worldX(this.width + 1.0F), this.settings.maxX());
         double var6 = Math.max(this.worldZ(-1.0), this.settings.minZ());
         double var8 = Math.min(this.worldZ(this.height + 1.0F), this.settings.maxZ());
         if (!(var4 <= var2) && !(var8 <= var6)) {
            MapFog.draw(
               var1,
               this.settings,
               var2,
               var6,
               var4,
               var8,
               (float)this.screenX(var2),
               (float)this.screenY(var6),
               (float)this.screenX(var4),
               (float)this.screenY(var8)
            );
         }
      }
   }

   private boolean covered(float var1, float var2, float var3, float var4) {
      float var5 = 3.0F * this.unit;

      for (MapCapturePanel.Rect var7 : this.cards) {
         if (var1 < var7.x1() + var5 && var3 > var7.x0() - var5 && var2 < var7.y1() + var5 && var4 > var7.y0() - var5) {
            return true;
         }
      }

      return false;
   }

   private boolean meets(float var1, float var2, float var3, float var4, double var5, double var7, double var9, double var11) {
      return var1 < this.screenX(var9) && var3 > this.screenX(var5) && var2 < this.screenY(var11) && var4 > this.screenY(var7);
   }

   private boolean busy(float var1, float var2, float var3, float var4) {
      KpkCapture.State var5 = KpkCapture.state();
      if (var5.active() && this.meets(var1, var2, var3, var4, var5.minX(), var5.minZ(), var5.maxX(), var5.maxZ())) {
         return true;
      } else {
         for (MapBase var7 : FLPVClientData.visibleBases()) {
            if (this.meets(var1, var2, var3, var4, var7.minX(), var7.minZ(), var7.maxX(), var7.maxZ())) {
               return true;
            }
         }

         int var15 = this.textPx();
         float var16 = this.half() + this.module;
         float var8 = TabletText.cap(var15)[1] + 3.0F * this.unit;

         for (KpkMapZones.Entry var10 : KpkMapZones.entries()) {
            float var11 = (float)this.screenX((var10.minX() + var10.maxX()) / 2.0);
            float var12 = (float)this.screenY((var10.minZ() + var10.maxZ()) / 2.0);
            if (!(var4 < var12 - var16)) {
               String var13 = zoneTitle(var10);
               float var14 = Math.max(var16, TabletText.measure(var13, var15) / 2.0F + 3.0F * this.unit);
               if (var3 > var11 - var14 && var1 < var11 + var14 && var2 < this.titleY(var10, var13, var15) + var8) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private void drawUnexplored(MapGfx var1) {
      if (MapFog.hides() && !(this.settings.cellW() * this.scale < 120.0F * this.unit) && !(this.settings.cellH() * this.scale < 70.0F * this.unit)) {
         int var2 = this.smallPx();
         float var3 = TabletText.measure("Не изведано", var2) / 2.0F;
         int var4 = this.settings.columnAt(this.worldX(0.0));
         int var5 = this.settings.columnAt(this.worldX(this.width));
         int var6 = this.settings.rowAt(this.worldZ(0.0));
         int var7 = this.settings.rowAt(this.worldZ(this.height));

         for (int var8 = var6; var8 <= var7; var8++) {
            for (int var9 = var4; var9 <= var5; var9++) {
               if (!(
                  MapFog.coverage(this.settings.cellMinX(var9), this.settings.cellMinZ(var8), this.settings.cellMaxX(var9), this.settings.cellMaxZ(var8))
                     > 0.03F
               )) {
                  float var10 = (float)this.screenX((this.settings.cellMinX(var9) + this.settings.cellMaxX(var9)) / 2.0);
                  float var11 = (float)this.screenY((this.settings.cellMinZ(var8) + this.settings.cellMaxZ(var8)) / 2.0);
                  if (!(var10 < var3)
                     && !(var10 > this.width - var3)
                     && !(var11 < var2)
                     && !(var11 > this.height - var2)
                     && (!this.captureMode || var9 != this.pickCol || var8 != this.pickRow)
                     && !this.covered(var10 - var3, var11 - var2 / 2.0F, var10 + var3, var11 + var2 / 2.0F)
                     && !this.busy(var10 - var3, var11 - var2 / 2.0F, var10 + var3, var11 + var2 / 2.0F)) {
                     var1.word("Не изведано", var10, var11, var2, -10529206, 1);
                  }
               }
            }
         }
      }
   }

   private void drawGrid(MapGfx var1) {
      float var2 = this.hair();
      int var3 = this.settings.columnAt(this.worldX(0.0));
      int var4 = this.settings.columnAt(this.worldX(this.width));
      int var5 = this.settings.rowAt(this.worldZ(0.0));
      int var6 = this.settings.rowAt(this.worldZ(this.height));
      int var7 = 0;

      for (int var8 = var5; var8 <= var6; var8++) {
         for (int var9 = var3; var9 <= var4; var9++) {
            float var10 = (float)Math.round(this.screenX(this.settings.cellMinX(var9)));
            float var11 = (float)Math.round(this.screenY(this.settings.cellMinZ(var8)));
            var7 = this.box(var7, var10, var11, var10 + var2, (float)this.screenY(this.settings.cellMaxZ(var8)));
            var7 = this.box(var7, var10 + var2, var11, (float)this.screenX(this.settings.cellMaxX(var9)), var11 + var2);
         }
      }

      var1.rects(this.boxes, var7 / 4, 869910437);
   }

   private void drawCodes(MapGfx var1) {
      double var2 = this.settings.cellW() * this.scale;
      double var4 = this.settings.cellH() * this.scale;
      if (!(var2 < 34.0F * this.unit) && !(var4 < 20.0F * this.unit)) {
         KpkCapture.State var6 = KpkCapture.state();
         boolean var7 = var2 < 64.0F * this.unit;
         int var8 = Math.round((var7 ? 10.5F : 13.0F) * this.unit);
         float var9 = (var7 ? 4 : 7) * this.unit;
         float var10 = TabletText.cap(var8)[1];
         int var11 = this.settings.columnAt(this.worldX(0.0));
         int var12 = this.settings.columnAt(this.worldX(this.width));
         int var13 = this.settings.rowAt(this.worldZ(0.0));
         int var14 = this.settings.rowAt(this.worldZ(this.height));

         for (int var15 = var13; var15 <= var14; var15++) {
            for (int var16 = var11; var16 <= var12; var16++) {
               String var17 = this.settings.cell(var16, var15);
               boolean var18 = var6.active()
                  && var6.contains(
                     (this.settings.cellMinX(var16) + this.settings.cellMaxX(var16)) / 2.0,
                     (this.settings.cellMinZ(var15) + this.settings.cellMaxZ(var15)) / 2.0
                  );
               float var19 = var9 + (var18 && !var7 ? this.frame() : 0.0F);
               float var20 = TabletText.measure(var17, var8);
               float var21 = (float)Math.max(0.0, this.screenX(this.settings.cellMinX(var16))) + var19;
               float var22 = (float)Math.max(0.0, this.screenY(this.settings.cellMinZ(var15))) + var19;
               if (!(var21 + var20 > Math.min((double)this.width, this.screenX(this.settings.cellMaxX(var16))) - 2.0)
                  && !(var22 + var10 > Math.min((double)this.height, this.screenY(this.settings.cellMaxZ(var15))) - 2.0)
                  && !this.covered(var21, var22, var21 + var20, var22 + var10)) {
                  var1.caption(var17, var21, var22, var8, var18 ? -670639 : -926172259, 0);
               }
            }
         }
      }
   }

   private static boolean mineOrNone(int var0) {
      return var0 == 0;
   }

   private static int mySide() {
      if (OrgTags.ownPmc() != null) {
         return 0;
      } else {
         FLPVTeam var0 = FLPVClientData.team();
         return var0 == FLPVTeam.BLUE ? 1 : (var0 == FLPVTeam.RED ? 2 : 0);
      }
   }

   private boolean selectable(int var1, int var2) {
      KpkCapture.Grid var3 = KpkCapture.grid();
      int var4 = mySide();
      if (var4 != 0 && var1 >= 0 && var2 >= 0 && var1 < var3.columns() && var2 < var3.rows() && var3.owner(var1, var2) != var4) {
         if (KpkCapture.isBase(this.settings.cell(var1, var2))) {
            return false;
         } else {
            boolean var5 = false;

            for (int var6 = 0; var6 < var3.rows() && !var5; var6++) {
               for (int var7 = 0; var7 < var3.columns(); var7++) {
                  if (var3.owner(var7, var6) == var4) {
                     var5 = true;
                     break;
                  }
               }
            }

            if (!var5) {
               return mineOrNone(var3.owner(var1, var2));
            } else {
               int[][] var11 = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

               for (int[] var10 : var11) {
                  if (var3.owner(var1 + var10[0], var2 + var10[1]) == var4) {
                     return true;
                  }
               }

               return false;
            }
         }
      } else {
         return false;
      }
   }

   private void drawZones(MapGfx var1) {
      KpkCapture.Grid var2 = KpkCapture.grid();
      if (var2.columns() != 0 && var2.columns() == this.settings.columns() && var2.rows() == this.settings.rows()) {
         for (int var3 = 1; var3 <= 2; var3++) {
            int var4 = 0;

            for (int var5 = 0; var5 < var2.rows(); var5++) {
               for (int var6 = 0; var6 < var2.columns(); var6++) {
                  if (var2.owner(var6, var5) == var3) {
                     var4 = this.box(
                        var4,
                        (float)this.screenX(this.settings.cellMinX(var6)),
                        (float)this.screenY(this.settings.cellMinZ(var5)),
                        (float)this.screenX(this.settings.cellMaxX(var6)),
                        (float)this.screenY(this.settings.cellMaxZ(var5))
                     );
                  }
               }
            }

            var1.rects(this.boxes, var4 / 4, MapGfx.alpha(sideColor(var3), this.captureMode ? 0.28F : 0.17F));
         }

         if (this.captureMode) {
            float var11 = 0.6F + 0.35F * (float)Math.sin(this.age * 4.0F);

            for (int var12 = 0; var12 < var2.rows(); var12++) {
               for (int var13 = 0; var13 < var2.columns(); var13++) {
                  if (this.selectable(var13, var12)) {
                     float var14 = (float)this.screenX(this.settings.cellMinX(var13));
                     float var7 = (float)this.screenX(this.settings.cellMaxX(var13));
                     float var8 = (float)this.screenY(this.settings.cellMinZ(var12));
                     float var9 = (float)this.screenY(this.settings.cellMaxZ(var12));
                     if (!(var7 < 0.0F) && !(var14 > this.width) && !(var9 < 0.0F) && !(var8 > this.height)) {
                        boolean var10 = var13 == this.pickCol && var12 == this.pickRow;
                        this.area(var1, var14, var8, var7, var9, MapGfx.alpha(var10 ? -2307672 : -998837, var10 ? 0.34F : 0.1F));
                        this.border(
                           var1, var14, var8, var7, var9, var10 ? this.bold() + this.hair() : this.bold(), var10 ? -2307672 : MapGfx.alpha(-998837, var11)
                        );
                        if (var10) {
                           this.icon(var1, 27, (var14 + var7) / 2.0F, (var8 + var9) / 2.0F, -670639);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private void drawTabs(MapGfx var1) {
      boolean var2 = KpkCapture.grid().columns() != 0;
      int var3 = this.textPx();
      int var4 = var2 ? 3 : 2;
      float var5 = 28.0F * this.unit;
      float var6 = 92.0F * this.unit;
      float var7 = this.width / 2.0F - var6 * var4 / 2.0F;
      float var8 = 14.0F * this.unit;
      float var9 = this.hair();
      this.tabMap = new MapCapturePanel.Rect(var7, var8, var7 + var6, var8 + var5);
      this.tabCapture = var2 ? new MapCapturePanel.Rect(var7 + var6, var8, var7 + 2.0F * var6, var8 + var5) : null;
      this.tabWay = new MapCapturePanel.Rect(var7 + (var4 - 1) * var6, var8, var7 + var4 * var6, var8 + var5);
      this.card(var1, var7, var8, var7 + var4 * var6, var8 + var5);

      for (int var10 = 0; var10 < 3; var10++) {
         MapCapturePanel.Rect var11 = var10 == 0 ? this.tabMap : (var10 == 1 ? this.tabCapture : this.tabWay);
         if (var11 != null) {
            boolean var12 = var10 == (this.captureMode ? 1 : (this.wayMode ? 2 : 0));
            boolean var13 = this.on(var11);
            if (var12) {
               var1.rect(Math.round(var11.x0()), Math.round(var8), Math.round(var11.x1()), Math.round(var8 + var5), -2307672);
            } else if (var13) {
               var1.rect(Math.round(var11.x0() + var9), Math.round(var8) + var9, Math.round(var11.x1() - var9), Math.round(var8 + var5) - var9, -13686752);
            }

            var1.word(
               var10 == 0 ? "Карта" : (var10 == 1 ? "Захват" : "Куда ехать"),
               (var11.x0() + var11.x1()) / 2.0F,
               var8 + var5 / 2.0F,
               var3,
               var12 ? -15068147 : (var13 ? -1055018 : -6056318),
               1
            );
         }
      }
   }

   private void drawChoice(MapGfx var1) {
      this.confirmButton = null;
      this.floor = this.height - 46.0F * this.unit;
      this.cancelButton = null;
      if (!this.captureMode) {
         this.drawGoal(var1);
      } else {
         int var2 = this.textPx();
         int var3 = Math.round(14.0F * this.unit);
         KpkCapture.State var4 = KpkCapture.state();
         boolean var7 = KpkCapture.canChoose();
         boolean var8 = var4.active() && var4.phase() != 0;
         long var9 = System.currentTimeMillis() + var4.offsetMs();
         boolean var11 = !var8 && KpkCapture.declareClosed(var9);
         String var5;
         String var6;
         if (var11) {
            var8 = true;
            var5 = "Объявление захвата откроется " + KpkCapture.declareOpensText();
            var6 = "Захваты объявляются со следующего дня после старта вайпа, с 14:00 МСК";
         } else if (var8) {
            var5 = "Идёт захват квадрата " + var4.cell();
            var6 = "Следующий квадрат выбирается, когда этот закончится";
         } else if (this.pickCol >= 0 && this.selectable(this.pickCol, this.pickRow)) {
            var5 = "Квадрат " + this.settings.cell(this.pickCol, this.pickRow) + " граничит с вашей зоной";
            var6 = var7 ? "Нажмите «Начать захват», чтобы бои пошли за него" : "Выбирает лидер стороны: вы можете только смотреть";
         } else {
            var5 = var7 ? "Выберите квадрат следующего захвата" : "Зоны сторон на карте";
            var6 = var7 ? "Золотой рамкой отмечены квадраты, которые граничат с вашей зоной" : "Следующий квадрат выбирает лидер стороны";
         }

         String var12 = KpkCapture.choiceMessage();
         boolean var13 = var7 && !var8 && this.pickCol >= 0 && this.selectable(this.pickCol, this.pickRow);
         float var14 = 16.0F * this.unit;
         float var15 = 20.0F * this.unit;
         float var16 = var15 * (var12.isEmpty() ? 2 : 3) + 18.0F * this.unit;
         float var17 = var13 ? 140.0F * this.unit : 0.0F;
         float var18 = Math.max(
            320.0F * this.unit,
            Math.max(TabletText.measure(var5, var3), Math.max(TabletText.measure(var6, var2), TabletText.measure(var12, var2)))
               + var14 * 2.0F
               + (var13 ? var17 + var14 * 1.5F : 0.0F)
         );
         float var19 = this.width / 2.0F - var18 / 2.0F;
         float var20 = this.height - 18.0F * this.unit;
         float var21 = var20 - var16;
         float var22 = var21 + 9.0F * this.unit + var15 / 2.0F;
         this.card(var1, var19, var21, var19 + var18, var20);
         var1.word(var5, var19 + var14, var22, var3, -1055018, 0);
         var1.word(var6, var19 + var14, var22 + var15, var2, -6056318, 0);
         if (!var12.isEmpty()) {
            var1.word(var12, var19 + var14, var22 + 2.0F * var15, var2, KpkCapture.choiceOk() ? -7552913 : -2070182, 0);
         }

         if (var13) {
            float var23 = 34.0F * this.unit;
            float var24 = var19 + var18 - var14 - var17;
            float var25 = var21 + (var16 - var23) / 2.0F;
            this.confirmButton = new MapCapturePanel.Rect(var24, var25, var24 + var17, var25 + var23);
            this.key(var1, this.confirmButton, "Начать захват", var2, true, -15068147);
         }

         this.floor = var21;
      }
   }

   private boolean visible(double var1, double var3, double var5) {
      return var1 >= -var5 && var1 <= this.width + var5 && var3 >= -var5 && var3 <= this.height + var5;
   }

   private static int advantageColor(KpkCapture.State var0) {
      return var0.scoreBlue() > var0.scoreRed() ? -11233568 : (var0.scoreRed() > var0.scoreBlue() ? -1947074 : -4932410);
   }

   private static int sideColor(int var0) {
      return var0 == 1 ? -11233568 : (var0 == 2 ? -1947074 : -4274998);
   }

   private void drawActiveSquare(MapGfx var1) {
      KpkCapture.State var2 = KpkCapture.state();
      if (var2.active()) {
         float var3 = (float)this.screenX(var2.minX());
         float var4 = (float)this.screenX(var2.maxX());
         float var5 = (float)this.screenY(var2.minZ());
         float var6 = (float)this.screenY(var2.maxZ());
         if (!(var4 < 0.0F)
            && !(var3 > this.width)
            && !(var6 < 0.0F)
            && !(var5 > this.height)
            && !(var4 - var3 < 6.0F * this.module)
            && !(var6 - var5 < 6.0F * this.module)) {
            boolean var7 = var2.fighting();
            if (KpkCapture.sectors() != null) {
               this.drawSectors(var1, var7);
            } else {
               this.area(var1, var3, var5, var4, var6, MapGfx.alpha(var2.finals() ? -998837 : advantageColor(var2), var7 ? 0.16F : 0.08F));
            }

            float var8 = this.bold();
            this.border(var1, var3, var5, var4, var6, var8, -670639);
            LocalPlayer var9 = Minecraft.getInstance().player;
            if (var9 != null && var2.contains(var9.getX(), var9.getZ())) {
               this.border(var1, var3 + 2.0F * var8, var5 + 2.0F * var8, var4 - 2.0F * var8, var6 - 2.0F * var8, this.hair(), MapGfx.alpha(-1, 0.45F));
            }

            if (var4 - var3 > 70.0F * this.module) {
               int var10 = this.textPx();
               int var11 = Math.round(13.0F * this.unit);
               String var12 = var2.finals() ? "Финальные бои" : (var7 ? "Активный захват" : "Захват");
               float var13 = 17.0F * this.module;
               float var14 = Math.max(0.0F, var3) + 12.0F * this.unit + this.frame() + TabletText.measure(var2.cell(), var11);
               float var15 = var4 - this.frame() - var14;
               if (var13 + TabletText.measure(var12, var10) > var15) {
                  var12 = "Захват";
               }

               float var16 = var13 + TabletText.measure(var12, var10);
               float var17 = Math.max(var14, (var3 + var4 - var16) / 2.0F);
               float var18 = var5 + 7.0F * this.unit + this.frame() + TabletText.cap(var11)[1] / 2.0F;
               if (var16 <= var15) {
                  this.icon(var1, 27, var17 + 7.0F * this.module, var18, var7 ? -1947074 : -670639);
                  var1.caption(var12, var17 + var13, var18 - TabletText.cap(var10)[1] / 2.0F, var10, -1, 0);
               }
            }

            if (var4 - var3 > 40.0F * this.module) {
               float var19 = this.hair();
               float var20 = Math.max(3, Math.round(4.0F * this.unit));
               float var21 = Math.round(var6 - 4.0F * this.module) - var20;
               float var22 = var3 + 5.0F * this.module;
               float var23 = var4 - 5.0F * this.module;
               float var24 = Math.round(var22 + (var23 - var22) * var2.blueShare());
               this.area(var1, var22 - var19, var21 - var19, var23 + var19, var21 + var20 + var19, -15791094);
               if (var2.scoreBlue() + var2.scoreRed() <= 0) {
                  this.area(var1, var22, var21, var23, var21 + var20, -10529206);
               } else {
                  this.area(var1, var22, var21, var24, var21 + var20, -11563048);
                  this.area(var1, var24, var21, var23, var21 + var20, -2602948);
                  this.area(var1, var24 - var19 / 2.0F, var21 - var19, var24 - var19 / 2.0F + var19, var21 + var20 + var19, -1055018);
               }
            }
         }
      }
   }

   private void drawWeedDealer(MapGfx var1) {
      KpkWeedDealer.State var2 = KpkWeedDealer.state();
      if (var2 != null) {
         float var3 = (float)this.screenX(var2.minX());
         float var4 = (float)this.screenX(var2.maxX());
         float var5 = (float)this.screenY(var2.minZ());
         float var6 = (float)this.screenY(var2.maxZ());
         if (!(var4 < 0.0F)
            && !(var3 > this.width)
            && !(var6 < 0.0F)
            && !(var5 > this.height)
            && !(var4 - var3 < 6.0F * this.module)
            && !(var6 - var5 < 6.0F * this.module)) {
            int var7 = -6561443;
            this.area(var1, var3, var5, var4, var6, MapGfx.alpha(var7, 0.1F));
            this.border(var1, var3, var5, var4, var6, this.bold(), MapGfx.alpha(var7, 0.85F));
            if (var4 - var3 > 70.0F * this.module) {
               int var8 = this.textPx();
               var1.caption(
                  "Торговец " + var2.code() + " · " + KpkWeedDealer.left(var2),
                  (var3 + var4) / 2.0F,
                  var6 - 8.0F * this.unit - TabletText.cap(var8)[1],
                  var8,
                  var7,
                  1
               );
            }
         }
      }
   }

   private void drawBases(MapGfx var1) {
      for (MapBase var3 : FLPVClientData.visibleBases()) {
         float var4 = (float)this.screenX(var3.minX());
         float var5 = (float)this.screenX(var3.maxX());
         float var6 = (float)this.screenY(var3.minZ());
         float var7 = (float)this.screenY(var3.maxZ());
         if (!(var5 < 0.0F)
            && !(var4 > this.width)
            && !(var7 < 0.0F)
            && !(var6 > this.height)
            && !(var5 - var4 < 6.0F * this.module)
            && !(var7 - var6 < 6.0F * this.module)) {
            boolean var8 = var3.team() == MapBase.Team.RED;
            int var9 = var8 ? -1947074 : -11233568;
            this.area(var1, var4, var6, var5, var7, MapGfx.alpha(var9, 0.16F));
            this.border(var1, var4, var6, var5, var7, this.bold(), MapGfx.alpha(var9, 0.9F));
            if (var5 - var4 > 70.0F * this.module && var7 - var6 > 20.0F * this.module) {
               var1.caption(var8 ? "База: Россия" : "База: НАТО", (var4 + var5) / 2.0F, var6 + 7.0F * this.unit, this.textPx(), var9, 1);
            }

            this.icon(var1, 24, (var4 + var5) / 2.0F, (var6 + var7) / 2.0F, var9);
         }
      }
   }

   private void drawPmcZones(MapGfx var1) {
      ClientLevel var2 = Minecraft.getInstance().level;
      String var3 = var2 == null ? "" : var2.dimension().location().toString();

      for (OrgState.PmcZone var5 : OrgState.zones()) {
         if (var5.dim().isEmpty() || var5.dim().equals(var3)) {
            float var6 = (float)this.screenX(var5.minX());
            float var7 = (float)this.screenX(var5.maxX());
            float var8 = (float)this.screenY(var5.minZ());
            float var9 = (float)this.screenY(var5.maxZ());
            if (!(var7 < 0.0F)
               && !(var6 > this.width)
               && !(var9 < 0.0F)
               && !(var8 > this.height)
               && !(var7 - var6 < 6.0F * this.module)
               && !(var9 - var8 < 6.0F * this.module)) {
               int var10 = var5.kind() == 0
                  ? -6511697
                  : (var5.kind() == 1 ? -3025445 : (var5.kind() == 6 ? -868018 : (var5.kind() == 7 ? -14452030 : (var5.kind() == 9 ? -12752757 : -11040592))));
               this.area(var1, var6, var8, var7, var9, MapGfx.alpha(var10, var5.kind() == 6 ? 0.2F : 0.16F));
               this.border(var1, var6, var8, var7, var9, this.bold(), MapGfx.alpha(var10, var5.kind() == 0 ? 1.0F : 0.9F));
               if (var7 - var6 > 70.0F * this.module && var9 - var8 > 20.0F * this.module) {
                  String var11 = var5.kind() == 0
                     ? "База ЧВК"
                     : (
                        var5.kind() == 1
                           ? "Неприкосновенная зона ЧВК"
                           : (var5.kind() == 6 ? "Квадрат ЧВК" : (var5.kind() == 7 ? "Нефтекачка ЧВК" : (var5.kind() == 9 ? "Шахта ЧВК" : "Промзона ЧВК")))
                     );
                  var1.caption(
                     var11 + (var5.org().isEmpty() ? "" : ": " + var5.org()),
                     (var6 + var7) / 2.0F,
                     var8 + 7.0F * this.unit,
                     this.textPx(),
                     var5.kind() == 0 ? -1710101 : var10,
                     1
                  );
               }
            }
         }
      }
   }

   private void drawHousing(MapGfx var1) {
      List var2 = HousingPlotsClient.plots();
      if (!var2.isEmpty()) {
         ClientLevel var3 = Minecraft.getInstance().level;
         String var4 = var3 == null ? "" : var3.dimension().location().toString();

         for (HousingPlotsClient.Area var6 : HousingPlotsClient.areas()) {
            if (var6.dim().equals(var4)) {
               float var7 = (float)this.screenX(var6.minCx() * 16);
               float var8 = (float)this.screenX(var6.maxCx() * 16 + 16);
               float var9 = (float)this.screenY(var6.minCz() * 16);
               float var10 = (float)this.screenY(var6.maxCz() * 16 + 16);
               if (!(var8 < 0.0F) && !(var7 > this.width) && !(var10 < 0.0F) && !(var9 > this.height)) {
                  int var11 = var6.side() == 1 ? -1947074 : (var6.side() == 2 ? -11233568 : -4274998);
                  if (var8 - var7 >= 3.0F * this.module && var10 - var9 >= 3.0F * this.module) {
                     this.border(var1, var7, var9, var8, var10, this.bold(), MapGfx.alpha(var11, 0.85F));
                  }

                  if (var8 - var7 > 70.0F * this.module && var10 - var9 > 12.0F * this.module) {
                     int var12 = this.smallPx();
                     var1.caption(
                        var6.name().isBlank() ? "Жилая зона" : "Жилая зона: " + var6.name(),
                        (var7 + var8) / 2.0F,
                        var9 - 5.0F * this.unit - TabletText.cap(var12)[1],
                        var12,
                        var11,
                        1
                     );
                  }
               }
            }
         }

         int var19 = this.textPx();
         int var20 = Math.max(8, Math.round(9.5F * this.unit));
         float var21 = TabletText.cap(var19)[1];

         for (HousingPlotsClient.Plot var23 : (List<HousingPlotsClient.Plot>)var2) {
            if (var23.dim.equals(var4)) {
               float var24 = (float)this.screenX(var23.cx * 16);
               float var25 = (float)this.screenX(var23.cx * 16 + 16);
               float var26 = (float)this.screenY(var23.cz * 16);
               float var13 = (float)this.screenY(var23.cz * 16 + 16);
               if (!(var25 < 0.0F) && !(var24 > this.width) && !(var13 < 0.0F) && !(var26 > this.height)) {
                  boolean var14 = var23.mine();
                  boolean var15 = var25 - var24 >= 70.0F * this.unit;
                  int var16 = var14 ? -670639 : (var23.rented() ? -6056318 : -7552913);
                  float var17 = var25 - var24 >= 8.0F * this.module ? this.hair() : 0.0F;
                  float var18 = (var26 + var13) / 2.0F;
                  this.area(var1, var24 + var17, var26 + var17, var25 - var17, var13 - var17, MapGfx.alpha(var16, var14 ? 0.5F : 0.3F));
                  if (var25 - var24 >= 6.0F * this.module) {
                     this.border(var1, var24 + var17, var26 + var17, var25 - var17, var13 - var17, this.hair(), MapGfx.alpha(var16, 0.9F));
                  }

                  if (var25 - var24 >= 26.0F * this.unit && !var23.numText.isEmpty()) {
                     var1.caption(var23.numText, (var24 + var25) / 2.0F, var15 ? var18 - var21 - 2.0F * this.unit : var18 - var21 / 2.0F, var19, -1, 1);
                  }

                  if (var15) {
                     var1.caption(
                        var14 ? "Ваш" : (var23.rented() ? var23.owner : "Свободен"),
                        (var24 + var25) / 2.0F,
                        var18 + 4.0F * this.unit,
                        var20,
                        var14 ? -670639 : (var23.rented() ? -1055018 : -7552913),
                        1
                     );
                  }
               }
            }
         }
      }
   }

   private void drawCapturePoints(MapGfx var1) {
      KpkCapture.State var2 = KpkCapture.state();
      if (var2.active()) {
         boolean var3 = var2.fighting();
         int var4 = Math.round(12.0F * this.unit);
         int var5 = this.smallPx();

         for (KpkCapture.Spot var7 : var2.spots()) {
            float var8 = (float)this.screenX(var7.minX());
            float var9 = (float)this.screenX(var7.maxX());
            float var10 = (float)this.screenY(var7.minZ());
            float var11 = (float)this.screenY(var7.maxZ());
            float var12 = (var8 + var9) / 2.0F;
            float var13 = (var10 + var11) / 2.0F;
            if (this.visible(var12, var13, Math.max(var9 - var8, var11 - var10) + 40.0F * this.unit)) {
               int var14 = sideColor(var7.owner());
               if (var9 - var8 >= 18.0F * this.unit) {
                  if (var7.circle()) {
                     float var15 = (var9 - var8) / 2.0F;
                     var1.circle(var12, var13, var15, MapGfx.alpha(var14, var3 ? 0.24F : 0.14F));
                     var1.ring(var12, var13, var15, this.bold(), MapGfx.alpha(var14, 0.9F));
                  } else {
                     this.area(var1, var8, var10, var9, var11, MapGfx.alpha(var14, var3 ? 0.24F : 0.14F));
                     this.border(var1, var8, var10, var9, var11, this.bold(), MapGfx.alpha(var14, 0.9F));
                  }
               }

               this.icon(var1, 28, var12, var13, var14);
               var1.word(var7.badge(), var12, var13, var4, var7.owner() == 0 ? -15068147 : -1, 1);
               float var19 = Math.abs(var7.ctl()) / 100.0F;
               float var16 = var13 + this.half() + this.module;
               int var17 = var7.ctl() > 0 ? 2 : (var7.ctl() < 0 ? 1 : 0);
               if (var17 != 0 && var19 > 0.0F && var19 < 1.0F) {
                  this.bar(var1, var12, var16, Math.round(20.0F * this.unit), var19, sideColor(var17));
                  var16 += 7.0F * this.unit;
               }

               boolean var18 = var7.title() != null && !var7.title().isBlank();
               if (var18 || var9 - var8 > 30.0F * this.unit) {
                  var1.caption(var7.label(), var12, var16, var5, -1, 1);
               }
            }
         }
      }
   }

   private void drawSectors(MapGfx var1, boolean var2) {
      KpkCapture.Sectors var3 = KpkCapture.sectors();
      if (var3 != null) {
         int var4 = var3.w();
         int var5 = var3.h();

         for (int var6 = 1; var6 <= 2; var6++) {
            int var7 = 0;

            for (int var8 = 0; var8 < var5; var8++) {
               int var9 = 0;

               while (var9 < var4) {
                  int var10 = var3.owner(var8 * var4 + var9);
                  int var11 = var9 + 1;

                  while (var11 < var4 && var3.owner(var8 * var4 + var11) == var10) {
                     var11++;
                  }

                  if (var10 == var6) {
                     var7 = this.box(
                        var7,
                        (float)this.screenX(var3.edgeX(var9)),
                        (float)this.screenY(var3.edgeZ(var8)),
                        (float)this.screenX(var3.edgeX(var11)),
                        (float)this.screenY(var3.edgeZ(var8 + 1))
                     );
                  }

                  var9 = var11;
               }
            }

            var1.rects(this.boxes, var7 / 4, MapGfx.alpha(sideColor(var6), var2 ? 0.27F : 0.17F));
         }

         int var14 = Math.max(1, Math.round(1.3F * this.unit));

         for (int var15 = 1; var15 <= 2; var15++) {
            int var17 = 0;

            for (int var19 = 1; var19 < var4; var19++) {
               int var22 = 0;

               while (var22 < var5) {
                  int var25 = front(var3.owner(var22 * var4 + var19 - 1), var3.owner(var22 * var4 + var19));
                  int var12 = var22 + 1;

                  while (var12 < var5 && front(var3.owner(var12 * var4 + var19 - 1), var3.owner(var12 * var4 + var19)) == var25) {
                     var12++;
                  }

                  if (var25 == var15) {
                     float var13 = (float)(Math.round(this.screenX(var3.edgeX(var19))) - var14 / 2);
                     var17 = this.box(
                        var17,
                        var13,
                        (float)(Math.round(this.screenY(var3.edgeZ(var22))) - var14 / 2),
                        var13 + var14,
                        (float)(Math.round(this.screenY(var3.edgeZ(var12))) + (var15 == 2 ? var14 - var14 / 2 : -(var14 / 2)))
                     );
                  }

                  var22 = var12;
               }
            }

            for (int var20 = 1; var20 < var5; var20++) {
               int var23 = 0;

               while (var23 < var4) {
                  int var26 = front(var3.owner((var20 - 1) * var4 + var23), var3.owner(var20 * var4 + var23));
                  int var28 = var23 + 1;

                  while (var28 < var4 && front(var3.owner((var20 - 1) * var4 + var28), var3.owner(var20 * var4 + var28)) == var26) {
                     var28++;
                  }

                  if (var26 == var15) {
                     float var30 = (float)(Math.round(this.screenY(var3.edgeZ(var20))) - var14 / 2);
                     var17 = this.box(
                        var17,
                        (float)(Math.round(this.screenX(var3.edgeX(var23))) - var14 / 2),
                        var30,
                        (float)(Math.round(this.screenX(var3.edgeX(var28))) + (var15 == 2 ? var14 - var14 / 2 : -(var14 / 2))),
                        var30 + var14
                     );
                  }

                  var23 = var28;
               }
            }

            var1.rects(this.boxes, var17 / 4, var15 == 2 ? -2898516 : 1509156556);
         }

         int var16 = var3.mine();
         if (var16 >= 0 && var16 < var4 * var5) {
            int var18 = var16 % var4;
            int var21 = var16 / var4;
            float var24 = (float)this.screenX(var3.edgeX(var18));
            float var27 = (float)this.screenX(var3.edgeX(var18 + 1));
            float var29 = (float)this.screenY(var3.edgeZ(var21));
            float var31 = (float)this.screenY(var3.edgeZ(var21 + 1));
            this.border(var1, var24, var29, var27, var31, this.hair(), -251658241);
            if (var3.progress() > 0 && var3.need(var16) > 0) {
               this.bar(
                  var1,
                  (var24 + var27) / 2.0F,
                  var31 + 3.0F * this.unit,
                  Math.round(Math.max(var27 - var24, 24.0F * this.unit)),
                  Math.min(1.0F, (float)var3.progress() / var3.need(var16)),
                  -1
               );
            }
         }
      }
   }

   private static int front(int var0, int var1) {
      return var0 == var1 ? 0 : (var0 != 0 && var1 != 0 ? 2 : 1);
   }

   private void drawWeedRoute(MapGfx var1) {
      for (KpkWeedRoute.Point var3 : KpkWeedRoute.points()) {
         float var4 = (float)this.screenX(var3.x());
         float var5 = (float)this.screenY(var3.z());
         if (this.visible(var4, var5, 24.0F * this.unit)) {
            int var6 = var3.done() ? -4274998 : -8468384;
            this.pin(var1, var4, var5, var6);
            var1.caption(String.valueOf(var3.index() + 1), var4, var5 + 4.0F * this.module, this.textPx(), var6, 1);
         }
      }
   }

   private void pin(MapGfx var1, float var2, float var3, int var4) {
      this.icon(var1, 10, var2, var3 - 5.0F * this.module, var4);
   }

   private void drawMarkers(MapGfx var1) {
      long var2 = System.currentTimeMillis();

      for (MapMarker var5 : FLPVClientData.markers()) {
         if (var5.type() == MapMarkerType.SKULL) {
            float var6 = (float)this.screenX(var5.x());
            float var7 = (float)this.screenY(var5.z());
            if (this.visible(var6, var7, 24.0F * this.unit)) {
               float var8 = var5.getAlpha(var2);
               this.icon(var1, 12, var6, var7, MapGfx.alpha(-1, var8));
               if (!var5.name().isEmpty()) {
                  this.under(var1, var5.name(), var6, var7, this.smallPx(), MapGfx.alpha(-1, var8));
               }
            }
         } else if (var5.type().isDanger()) {
            float var21 = (float)this.screenX(var5.x());
            float var26 = (float)this.screenY(var5.z());
            if (this.visible(var21, var26, 24.0F * this.unit)) {
               float var30 = var5.getAlpha(var2);
               this.icon(var1, MapIcons.of(var5.type()), var21, var26, MapGfx.alpha(MapIcons.colorOf(var5.type()), var30));
               if (!var5.owner().isEmpty()) {
                  this.under(var1, var5.owner(), var21, var26, this.smallPx(), MapGfx.alpha(UnitColors.ofName(var5.owner(), -1055018), var30));
               }
            }
         }
      }

      for (FLPVClientData.Ping var17 : FLPVClientData.getActivePings()) {
         float var22 = (float)this.screenX(var17.x);
         float var27 = (float)this.screenY(var17.z);
         if (this.visible(var22, var27, 24.0F * this.unit)) {
            this.icon(
               var1, 31, var22, var27, MapGfx.alpha(MapIcons.blink(-670639, var2, 500), Mth.clamp((float)(var17.expiresAt - var2) / 2000.0F, 0.0F, 1.0F))
            );
         }
      }

      for (FLPVFactoryOrdersSyncS2CPacket.View var18 : FLPVEconomyClient.own()) {
         float var23 = (float)this.screenX(var18.x());
         float var28 = (float)this.screenY(var18.z());
         String var31 = FLPVEconomyClient.ownLine(var18);
         if (var31 != null && this.visible(var23, var28, 24.0F * this.unit)) {
            this.icon(var1, WorldMarks.own(var18), var23, var28, -670639);
            this.under(var1, var31, var23, var28, this.textPx(), -670639);
         }
      }

      PathMark.Place var16 = PathMark.place();
      if (var16 != null) {
         float var19 = (float)this.screenX(var16.x());
         float var24 = (float)this.screenY(var16.z());
         if (this.visible(var19, var24, 24.0F * this.unit)) {
            this.pin(var1, var19, var24, MapIcons.blink(-670639, var2, 1200));
            var1.caption("Задание: " + var16.label(), var19, var24 + 4.0F * this.module, this.textPx(), -670639, 1);
         }
      }

      MapMarkers.Marker var20 = this.menu == null && this.viewReady ? this.markerAt(this.cursorX, this.cursorY) : null;

      for (MapMarkers.Marker var29 : MapMarkers.all()) {
         float var32 = (float)this.screenX(var29.x());
         float var9 = (float)this.screenY(var29.z());
         if (this.visible(var32, var9, 24.0F * this.unit)) {
            boolean var10 = var29.type() == MapMarkers.Type.DANGER;
            boolean var11 = var29.type() == MapMarkers.Type.VEHICLE;
            float var12 = var29.alpha(System.currentTimeMillis());
            int var13 = MapGfx.alpha(var29 == var20 ? -1 : (var10 ? -1007568 : -670639), var12);
            if (var10) {
               this.icon(var1, 9, var32, var9, var13);
            } else if (var11) {
               this.icon(var1, MapIcons.vehicle(var29.label()), var32, var9, var13);
            } else {
               this.pin(var1, var32, var9, var13);
            }

            if (!var11 && !var10 && !var29.label().isEmpty() && !named(var29)) {
               var1.caption(
                  BattleHud.sentence(var29.label()),
                  var32,
                  var9 - 14.0F * this.module - TabletText.cap(this.textPx())[1],
                  this.textPx(),
                  MapGfx.alpha(-670639, var12),
                  1
               );
            }

            if (var11 && !var29.label().isEmpty()) {
               this.under(var1, var29.label(), var32, var9, this.textPx(), MapGfx.alpha(-670639, var12));
            }
         }
      }
   }

   private void drawSupplies(MapGfx var1) {
      for (SupplierState.Mark var3 : SupplierState.marks()) {
         float var4 = (float)this.screenX(var3.x());
         float var5 = (float)this.screenY(var3.z());
         if (this.visible(var4, var5, 40.0F * this.unit)) {
            boolean var6 = var3.kind() == 1;
            boolean var7 = var3.kind() == 2;
            this.icon(var1, 7, var4, var5, var6 ? MapIcons.blink(-1947074, System.currentTimeMillis(), 800) : (var7 ? -4274998 : -11233568));
            int var8 = this.textPx();
            this.under(
               var1,
               var6 ? "Вражеская поставка" : (var7 ? "Нейтральная поставка" : "Поставка #" + var3.id()),
               var4,
               var5,
               var8,
               var6 ? -25969 : (var7 ? -1511950 : -670639)
            );
            if (!var3.cell().isEmpty()) {
               this.under(var1, var3.cell(), var4, var5 + 14.0F * this.unit, this.smallPx(), -1055018);
            }
         }
      }
   }

   private void drawZoneIcons(MapGfx var1) {
      ClientLevel var2 = Minecraft.getInstance().level;
      String var3 = var2 == null ? "" : var2.dimension().location().toString();
      int var4 = this.textPx();

      for (KpkMapZones.Entry var6 : KpkMapZones.entries()) {
         if (var6.dim().isEmpty() || var6.dim().equals(var3)) {
            float var7 = (float)this.screenX(var6.minX());
            float var8 = (float)this.screenX(var6.maxX());
            float var9 = (float)this.screenY(var6.minZ());
            float var10 = (float)this.screenY(var6.maxZ());
            float var11 = (var7 + var8) / 2.0F;
            float var12 = (var9 + var10) / 2.0F;
            if (this.visible(var11, var12, Math.max(var8 - var7, var10 - var9) + 40.0F * this.unit)) {
               if (this.framed(var8 - var7, var10 - var9)) {
                  if (var6.kind() == 4) {
                     this.area(var1, var7, var9, var8, var10, MapGfx.alpha(-1, 0.1F));
                  }

                  this.border(var1, var7, var9, var8, var10, this.hair(), MapGfx.alpha(-1, 0.6F));
               }

               int var13 = NavPlaces.mine(var6);
               int var14 = var13 > 0 ? -9391366 : (var13 < 0 ? MapGfx.alpha(-4274998, 0.6F) : -1);
               this.icon(var1, MapIcons.zone(var6.kind()), var11, var12, var14);
               String var15 = zoneTitle(var6);
               var1.caption(var15, var11, this.titleY(var6, var15, var4), var4, var14, 1);
            }
         }
      }
   }

   private boolean framed(float var1, float var2) {
      return Math.min(var1, var2) >= 2.0F * this.half() - this.module;
   }

   private float titleY(KpkMapZones.Entry var1, String var2, int var3) {
      float var4 = (float)((var1.maxX() - var1.minX()) * this.scale);
      float var5 = (float)((var1.maxZ() - var1.minZ()) * this.scale);
      float var6 = (float)this.screenY((var1.minZ() + var1.maxZ()) / 2.0) + this.half() + this.module;
      if (!this.framed(var4, var5)) {
         return var6;
      } else {
         float var7 = (float)this.screenY(var1.maxZ());
         return TabletText.measure(var2, var3) + 6.0F * this.unit <= var4 && var6 + TabletText.cap(var3)[1] + 4.0F * this.unit <= var7
            ? var6
            : Math.max(var6, var7 + 3.0F * this.unit);
      }
   }

   private static String zoneTitle(KpkMapZones.Entry var0) {
      boolean var1 = var0.name() != null && !var0.name().isBlank();
      if (var0.kind() == 6) {
         return var1 ? "ПВД " + var0.name() : ZONES[6];
      } else if (NavPlaces.mine(var0) > 0) {
         return var0.kind() == 1 ? "Ваш завод" : (var0.kind() == 2 ? "Ваша шахта" : "Ваша лесопилка");
      } else {
         return var0.kind() == 4 && var1 ? var0.name() : (var0.kind() < ZONES.length ? ZONES[var0.kind()] : KpkMapZones.title(var0));
      }
   }

   private void drawUgonki(MapGfx var1) {
      for (FLPVUgonkaClient.Mark var3 : FLPVUgonkaClient.marks()) {
         float var4 = (float)this.screenX(var3.x());
         float var5 = (float)this.screenY(var3.z());
         if (this.visible(var4, var5, 40.0F * this.unit)) {
            int var6 = var3.kind() == 1 ? -1947074 : -1007568;
            this.icon(var1, 2, var4, var5, MapIcons.blink(var6, System.currentTimeMillis(), 500));
            this.under(var1, "Угонка", var4, var5, this.textPx(), var6);
         }
      }
   }

   private void drawConvoys(MapGfx var1) {
      for (ConvoyMarksClient.Mark var3 : ConvoyMarksClient.marks()) {
         float var4 = (float)this.screenX(var3.x());
         float var5 = (float)this.screenY(var3.z());
         if (this.visible(var4, var5, 40.0F * this.unit)) {
            int var6 = var3.side() == 0 ? -11233568 : -1947074;
            this.icon(var1, 3, var4, var5, MapIcons.blink(var6, System.currentTimeMillis(), 1000));
            this.under(var1, var3.side() == 0 ? "Конвой НАТО" : "Конвой РФ", var4, var5, this.textPx(), var6);
         }
      }
   }

   private void drawPlayers(MapGfx var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.level != null) {
         float var3 = var2.getFrameTime();
         int var4 = this.smallPx();
         HashSet var5 = new HashSet();
         LinkedHashMap<Integer, TabletMapWindow.Crew> var6 = new LinkedHashMap<>();
         HashMap<UUID, String> var7 = new HashMap<>();

         for (AllyPositionsS2CPacket.Entry var9 : AllyMap.entries()) {
            if (!var9.vehicle().isEmpty()) {
               var7.put(var9.id(), var9.vehicle());
            }
         }

         for (AbstractClientPlayer var15 : var2.level.players()) {
            if (var15 != var2.player && !var15.isSpectator() && var15.isAlive() && !var15.isInvisibleTo(var2.player) && FLPVClientData.relationOf(var15) == 1) {
               var5.add(var15.getUUID());
               Entity var10 = var15.getRootVehicle();
               Entity var11 = var10 instanceof Player ? var15 : var10;
               if (var11 != var15) {
                  TabletMapWindow.Crew var12 = ((java.util.Map<Integer, TabletMapWindow.Crew>)var6).computeIfAbsent(
                     var11.getId(),
                     var4x -> new TabletMapWindow.Crew(
                        Mth.lerp(var3, var11.xOld, var11.getX()),
                        Mth.lerp(var3, var11.zOld, var11.getZ()),
                        Mth.rotLerp(var3, var11.yRotO, var11.getYRot()),
                        ((java.util.Map<UUID, String>)var7).getOrDefault(var15.getUUID(), vehicleName(var11))
                     )
                  );
                  var12.add(var15.getGameProfile().getName(), var11.getControllingPassenger() == var15, var15.getUUID());
               } else {
                  this.drawAlly(
                     var1,
                     var15.getGameProfile().getName(),
                     Mth.lerp(var3, var15.xOld, var15.getX()),
                     Mth.lerp(var3, var15.zOld, var15.getZ()),
                     Mth.rotLerp(var3, var15.yRotO, var15.getYRot()),
                     var4,
                     UnitColors.ofPlayer(var15.getUUID(), -9391366)
                  );
               }
            }
         }

         int var14 = var2.level.dimension().location().hashCode();

         for (AllyPositionsS2CPacket.Entry var19 : AllyMap.entries()) {
            if (var19.dim() == var14 && !var5.contains(var19.id()) && !var19.id().equals(var2.player.getUUID())) {
               String var22 = nameOf(var2, var19.id());
               if (var19.vehicleId() != 0) {
                  TabletMapWindow.Crew var23 = ((java.util.Map<Integer, TabletMapWindow.Crew>)var6).computeIfAbsent(
                     var19.vehicleId(), var1x -> new TabletMapWindow.Crew(var19.x() + 0.5, var19.z() + 0.5, var19.yaw(), var19.vehicle())
                  );
                  var23.add(var22, var19.driver(), var19.id());
               } else {
                  this.drawAlly(var1, var22, var19.x() + 0.5, var19.z() + 0.5, var19.yaw(), var4, UnitColors.ofPlayer(var19.id(), -9391366));
               }
            }
         }

         for (TabletMapWindow.Crew var20 : ((java.util.Map<Integer, TabletMapWindow.Crew>)var6).values()) {
            this.drawCrew(var1, var20, var4);
         }

         for (TabletMapWindow.Ally var21 : (List<TabletMapWindow.Ally>)SMOKE_ALLIES) {
            this.drawAlly(var1, var21.name(), var21.x(), var21.z(), var21.yaw(), var4, -9391366);
         }
      }
   }

   private void drawCrew(MapGfx var1, TabletMapWindow.Crew var2, int var3) {
      float var4 = (float)this.screenX(var2.x);
      float var5 = (float)this.screenY(var2.z);
      if (this.visible(var4, var5, 80.0F * this.unit)) {
         this.icon(var1, MapIcons.vehicle(var2.vehicle), var4, var5, var2.close != 0 ? var2.close : -11233568);
         this.under(var1, (var2.vehicle.isEmpty() ? "Техника" : var2.vehicle) + (var2.count > 1 ? " · " + var2.count : ""), var4, var5, this.textPx(), -670639);
         this.over(var1, var2.driver, var4, var5, var3, var2.close != 0 ? var2.close : -1);
      }
   }

   private static String nameOf(Minecraft var0, UUID var1) {
      PlayerInfo var2 = var0.getConnection() == null ? null : var0.getConnection().getPlayerInfo(var1);
      return var2 == null ? "" : var2.getProfile().getName();
   }

   private static String vehicleName(Entity var0) {
      String var1 = var0.getDisplayName().getString();
      return var1.length() > 24 ? var1.substring(0, 24) : var1;
   }

   private void drawAlly(MapGfx var1, String var2, double var3, double var5, float var7, int var8, int var9) {
      float var10 = (float)this.screenX(var3);
      float var11 = (float)this.screenY(var5);
      if (this.visible(var10, var11, 80.0F * this.unit)) {
         this.icon(var1, MapIcons.arrow(var7 + 180.0F, false), var10, var11, var9);
         this.over(var1, var2, var10, var11, var8, var9 != -34106 && var9 != -13638029 ? -1 : var9);
      }
   }

   private void drawSelf(MapGfx var1, boolean var2) {
      LocalPlayer var3 = Minecraft.getInstance().player;
      if (var3 != null) {
         float var4 = Minecraft.getInstance().getFrameTime();
         float var5 = (float)this.screenX(Mth.lerp(var4, var3.xOld, var3.getX()));
         float var6 = (float)this.screenY(Mth.lerp(var4, var3.zOld, var3.getZ()));
         if (this.visible(var5, var6, 90.0F * this.unit)) {
            float var7 = Mth.rotLerp(var4, var3.yRotO, var3.getYRot()) + 180.0F;
            if (var2) {
               var1.sector(var5, var6, 74.0F * this.unit, var7, 30.0F, 1893133567, 14085375);
            } else {
               this.icon(var1, MapIcons.arrow(var7, true), var5, var6, -1);
            }
         }
      }
   }

   private MapCapturePanel.Rect pill() {
      return new MapCapturePanel.Rect(
         this.width / 2.0F - 90.0F * this.unit, this.height - 46.0F * this.unit, this.width / 2.0F + 90.0F * this.unit, this.height
      );
   }

   private void drawHud(MapGfx var1) {
      this.cards.clear();
      int var2 = this.textPx();
      double var3 = Mth.clamp(this.worldX(this.cursorX), this.settings.minX(), this.settings.maxX() - 1.0E-6);
      double var5 = Mth.clamp(this.worldZ(this.cursorY), this.settings.minZ(), this.settings.maxZ() - 1.0E-6);
      String var7 = this.settings.cell(this.settings.columnAt(var3), this.settings.rowAt(var5));
      float var8 = this.hair();
      float var9 = 12.0F * this.unit;
      float var10 = 16.0F * this.unit;
      float var11 = this.height - 18.0F * this.unit;
      float var12 = var11 - 28.0F * this.unit;
      float var13 = (var12 + var11) / 2.0F;
      float var14 = TabletText.measure("0", var2);
      float var15 = Math.max((float)TabletText.measure(var7, var2), 3.2F * var14);
      float var16 = TabletText.measure("x", var2) + 4.0F * this.unit + 5.4F * var14;
      float var17 = var10 + var9;
      this.card(var1, var10, var12, var10 + var9 * 2.0F + var15 + 20.0F * this.unit + 2.0F * var16, var11);
      var1.word(var7, var17 + var15 / 2.0F, var13, var2, -2307672, 1);
      var17 += var15 + 10.0F * this.unit;
      var1.rect(Math.round(var17), Math.round(var12 + 7.0F * this.unit), Math.round(var17) + var8, Math.round(var11 - 7.0F * this.unit), -12963544);
      var17 += 12.0F * this.unit;
      this.number(var1, "x", (int)Math.round(var3), var17, var13, var2);
      this.number(var1, "z", (int)Math.round(var5), var17 + var16 + 4.0F * this.unit, var13, var2);
      int var18 = KpkBridge.mapDownloadPercent();
      String var19 = var18 >= 0
         ? "Карта сервера загружается: " + var18 + "%"
         : (KpkBridge.showsSampleMap() ? "Примерная карта: карта сервера ещё не получена" : "");
      if (!var19.isEmpty()) {
         float var20 = Math.round(this.width - 16.0F * this.unit);
         float var21 = Math.round(var20 - TabletText.measure(var19, var2) - var9 * 2.0F);
         this.card(var1, var21, var12, var20, var11);
         var1.word(var19, var21 + var9, var13, var2, -1055018, 0);
         if (var18 >= 0) {
            float var22 = Math.max(2, Math.round(1.5F * this.unit));
            float var23 = Math.round(var11) - var8 - var22;
            var1.rect(var21 + var8, var23, var20 - var8, var23 + var22, -14015716);
            var1.rect(var21 + var8, var23, var21 + var8 + Math.round((var20 - var21 - 2.0F * var8) * Math.min(100, var18) / 100.0F), var23 + var22, -2307672);
         }
      }

      boolean var26 = this.pill().contains(this.cursorX, this.cursorY) || this.pillPressed;
      if (var26) {
         float var27 = Math.max(3, Math.round(3.0F * this.unit));
         float var28 = Math.round(this.height - 9.0F * this.unit) - var27;
         var1.rect(
            Math.round(this.width / 2.0F - 44.0F * this.unit),
            var28,
            Math.round(this.width / 2.0F + 44.0F * this.unit),
            var28 + var27,
            this.pillPressed ? -1 : -856693034
         );
      }
   }

   private void number(MapGfx var1, String var2, int var3, float var4, float var5, int var6) {
      var1.word(var2, var4, var5, var6, -8227222, 0);
      var4 += TabletText.measure(var2, var6) + 4.0F * this.unit;
      float var7 = TabletText.measure("0", var6);
      if (var3 < 0) {
         var1.word("–", var4 + var7 / 2.0F, var5, var6, -1055018, 1);
         var4 += var7;
      }

      int var8 = Math.abs(var3);
      byte var9 = 1;

      while (var8 / var9 >= 10) {
         var9 *= 10;
      }

      while (var9 > 0) {
         var1.word(DIGITS[var8 / var9 % 10], var4 + var7 / 2.0F, var5, var6, -1055018, 1);
         var9 /= 10;
         var4 += var7;
      }
   }

   private void drawCapturePanel(MapGfx var1) {
      KpkCapture.State var2 = KpkCapture.state();
      if (var2.active()) {
         MapCapturePanel.Rect var3 = MapCapturePanel.draw(var1, this.unit, this.hair(), var2, this.panelOpen, this.panelOver, this.cards);
         this.panelOver = this.on(var3);
         this.panelHeader = var3;
      }
   }

   private static String ownName() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      return var0 == null ? "" : var0.getGameProfile().getName();
   }

   private void planNote(String var1) {
      this.planNote = var1;
      this.planNoteUntil = System.currentTimeMillis() + 4000L;
   }

   private void cancelPlanTool() {
      this.tool = KpkPlan.Tool.NONE;
      this.arrow.clear();
      this.typing = false;
   }

   private void pickTool(KpkPlan.Tool var1) {
      boolean var2 = this.tool == var1;
      this.cancelPlanTool();
      if (!var2) {
         this.tool = var1;
         this.captureMode = false;
      }
   }

   private boolean planClick(double var1, double var3) {
      for (TabletMapWindow.PlanButton var6 : this.planButtons) {
         if (var6.rect().contains(var1, var3)) {
            var6.action().run();
            return true;
         }
      }

      return false;
   }

   private void planRightClick() {
      if (this.tool == KpkPlan.Tool.ARROW && this.arrow.size() >= 2) {
         this.sendArrow();
      } else {
         this.cancelPlanTool();
      }
   }

   private void sendArrow() {
      if (this.arrow.size() < 2) {
         this.planNote("Стрелке нужно хотя бы две точки");
      } else {
         KpkPlan.sendArrow(new ArrayList<>(this.arrow), this.caption);
         this.arrow.clear();
         this.planNote("Стрелка отправлена");
      }
   }

   private void planMapClick(double var1, double var3) {
      double var5 = Mth.clamp(this.worldX(var1), this.settings.minX(), this.settings.maxX() - 1.0E-6);
      double var7 = Mth.clamp(this.worldZ(var3), this.settings.minZ(), this.settings.maxZ() - 1.0E-6);
      switch (this.tool) {
         case ARROW:
            if (this.arrow.size() < 16) {
               this.arrow.add(new double[]{var5, var7});
            } else {
               this.planNote("Не больше 16 точек: отправьте стрелку (Enter)");
            }
            break;
         case LABEL:
            if (this.caption.isEmpty()) {
               this.typing = true;
               this.planNote("Введите текст подписи и нажмите Enter");
            } else {
               KpkPlan.sendMark(this.tool, var5, var7, this.caption);
            }
         case NONE:
            break;
         default:
            KpkPlan.sendMark(this.tool, var5, var7, this.caption);
      }
   }

   private void planKey(MapGfx var1, float var2, float var3, float var4, float var5, String var6, boolean var7, int var8, Runnable var9) {
      TabletMapWindow.PlanButton var10 = new TabletMapWindow.PlanButton(new MapCapturePanel.Rect(var2, var3, var2 + var4, var3 + var5), var9);
      this.key(var1, var10.rect(), var6, this.smallPx(), var7, var8);
      this.planButtons.add(var10);
   }

   private void drawPlanUi(MapGfx var1) {
      this.planButtons.clear();
      if (this.wayMode) {
         this.drawPlanHint(var1, false);
      } else {
         boolean var2 = KpkPlan.visible();
         int var3 = var2 ? KpkPlan.level() : 0;
         int var4 = this.textPx();
         int var5 = var3 < 3 ? 2 : 3;
         float var6 = 176.0F * this.unit;
         float var7 = this.width - 16.0F * this.unit;
         float var8 = var7 - var6;
         float var9 = 14.0F * this.unit;
         float var10 = 28.0F * this.unit;
         float var11 = this.hair();
         float var12 = 9.0F * this.unit;
         float var13 = 5.0F * this.unit;
         float var14 = 25.0F * this.unit;
         float var15 = 22.0F * this.unit;
         if (var2) {
            this.drawArrowInProgress(var1);
         }

         float var16 = var9
            + var10
            + (var3 == 0 ? 0.0F : var12 + var5 * (var14 + var13) + 4.0F * this.unit + var14 + var13 + 3.0F * (var15 + var13) + 4.0F * this.unit + var14 + var12);
         this.card(var1, var8, var9, var7, var16);
         MapCapturePanel.Rect var17 = new MapCapturePanel.Rect(var8, var9, var7, var9 + var10);
         boolean var18 = this.on(var17);
         if (var18) {
            var1.rect(Math.round(var8) + var11, Math.round(var9) + var11, Math.round(var7) - var11, Math.round(var9 + var10) - var11, -13686752);
         }

         float var19 = Math.max(4, Math.round(7.0F * this.unit));
         float var20 = Math.round(var8 + 12.0F * this.unit);
         float var21 = Math.round(var9 + var10 / 2.0F - var19 / 2.0F);
         var1.rect(var20, var21, var20 + var19, var21 + var19, var2 ? -7552913 : -10793409);
         var1.word(
            var2 ? "План: включён" : "План: выключен", var20 + var19 + 8.0F * this.unit, var9 + var10 / 2.0F, var4, !var2 && !var18 ? -6056318 : -1055018, 0
         );
         this.planButtons.add(new TabletMapWindow.PlanButton(var17, () -> {
            KpkPlan.toggle();
            if (!KpkPlan.visible()) {
               this.cancelPlanTool();
            }
         }));
         if (var3 > 0) {
            var1.rect(Math.round(var8) + var11, Math.round(var9 + var10) - var11, Math.round(var7) - var11, Math.round(var9 + var10), -12963544);
            float var22 = var8 + var12;
            float var23 = var6 - 2.0F * var12;
            float var24 = (var23 - var13) / 2.0F;
            var9 += var10 + var12;
            int var25 = 0;

            for (KpkPlan.Tool var29 : KpkPlan.Tool.values()) {
               if (var29 != KpkPlan.Tool.NONE && (!var29.factionOnly() || var3 >= 3)) {
                  this.planKey(var1, var22 + var25 * (var24 + var13), var9, var24, var14, var29.label, this.tool == var29, -1055018, () -> this.pickTool(var29));
                  if (++var25 == 2) {
                     var25 = 0;
                     var9 += var14 + var13;
                  }
               }
            }

            if (var25 != 0) {
               var9 += var14 + var13;
            }

            var9 += 4.0F * this.unit;
            this.captionField(var1, new MapCapturePanel.Rect(var22, var9, var22 + var23, var9 + var14));
            var9 += var14 + var13;

            for (int var35 = 0; var35 < KpkPlan.PRESETS.length; var35++) {
               String var36 = KpkPlan.PRESETS[var35];
               MapCapturePanel.Rect var37 = new MapCapturePanel.Rect(
                  var22 + var35 % 2 * (var24 + var13), var9, var22 + var35 % 2 * (var24 + var13) + var24, var9 + var15
               );
               boolean var38 = var36.equals(this.caption);
               boolean var30 = this.on(var37);
               var1.card(
                  var37.x0(),
                  var37.y0(),
                  var37.x1(),
                  var37.y1(),
                  var11,
                  var38 ? -2307672 : (var30 ? -4217476 : -12963544),
                  var38 ? -14015977 : (var30 ? -13686752 : -15265008)
               );
               var1.word(
                  KpkPlan.shown(var36),
                  (var37.x0() + var37.x1()) / 2.0F,
                  (var37.y0() + var37.y1()) / 2.0F,
                  this.smallPx(),
                  !var38 && !var30 ? -6056318 : -1055018,
                  1
               );
               this.planButtons.add(new TabletMapWindow.PlanButton(var37, () -> {
                  this.caption = var36;
                  this.typing = false;
               }));
               if (var35 % 2 == 1) {
                  var9 += var15 + var13;
               }
            }

            var9 += 4.0F * this.unit;
            this.planKey(var1, var22, var9, var23, var14, "Убрать мои", false, -3113102, KpkPlan::clearMine);
         }

         this.drawPlanHint(var1, var2);
      }
   }

   private void captionField(MapGfx var1, MapCapturePanel.Rect var2) {
      float var3 = this.hair();
      float var4 = 9.0F * this.unit;
      float var5 = (var2.y0() + var2.y1()) / 2.0F;
      float var6 = var2.x1() - var2.x0() - 2.0F * var4;
      int var7 = this.smallPx();
      var1.card(var2.x0(), var2.y0(), var2.x1(), var2.y1(), var3, this.typing ? -2307672 : (this.on(var2) ? -4217476 : -12963544), -15791094);
      String var8 = KpkPlan.shown(this.caption);
      if (var8.isEmpty() && !this.typing) {
         var1.word("Текст подписи", var2.x0() + var4, var5, var7, -8227222, 0);
      }

      while (TabletText.measure(var8, var7) > var6) {
         var8 = var8.substring(1);
      }

      var1.word(var8, var2.x0() + var4, var5, var7, -1055018, 0);
      if (this.typing && System.currentTimeMillis() / 400L % 2L == 0L) {
         float var9 = Math.round(var2.x0() + var4 + TabletText.measure(var8, var7) + this.unit);
         var1.rect(var9, Math.round(var5 - 7.0F * this.unit), var9 + var3, Math.round(var5 + 7.0F * this.unit), -2307672);
      }

      this.planButtons.add(new TabletMapWindow.PlanButton(var2, () -> this.typing = !this.typing));
   }

   private void drawPlanHint(MapGfx var1, boolean var2) {
      String var3 = null;
      String var4 = KpkPlan.shown(this.caption);
      if (!var2) {
         var3 = null;
      } else if (this.tool == KpkPlan.Tool.ARROW) {
         var3 = "Стрелка: точек " + this.arrow.size() + " · нажимайте на карту · ПКМ или Enter — отправить · Esc — отмена";
      } else if (this.tool == KpkPlan.Tool.LABEL) {
         var3 = this.caption.isEmpty() ? "Подпись: введите текст или выберите готовый" : "Подпись «" + var4 + "»: нажмите на карту · Esc — отмена";
      } else if (this.tool != KpkPlan.Tool.NONE) {
         var3 = this.tool.label + (this.caption.isEmpty() ? "" : " «" + var4 + "»") + ": нажмите на карту · Esc — отмена";
      }

      if (var3 == null && System.currentTimeMillis() < this.planNoteUntil) {
         var3 = this.planNote;
      }

      if (var3 != null) {
         int var5 = this.textPx();
         float var6 = TabletText.measure(var3, var5) / 2.0F + 14.0F * this.unit;
         float var7 = this.floor - 10.0F * this.unit;
         float var8 = var7 - 28.0F * this.unit;
         this.card(var1, this.width / 2.0F - var6, var8, this.width / 2.0F + var6, var7);
         var1.word(var3, this.width / 2.0F, (var8 + var7) / 2.0F, var5, -1055018, 1);
      }
   }

   private void drawArrowInProgress(MapGfx var1) {
      if (this.tool == KpkPlan.Tool.ARROW && !this.arrow.isEmpty()) {
         int var2 = this.arrow.size();
         float[] var3 = new float[var2 + 1];
         float[] var4 = new float[var2 + 1];

         for (int var5 = 0; var5 < var2; var5++) {
            var3[var5] = (float)this.screenX(this.arrow.get(var5)[0]);
            var4[var5] = (float)this.screenY(this.arrow.get(var5)[1]);
         }

         var3[var2] = (float)this.cursorX;
         var4[var2] = (float)this.cursorY;
         this.drawArrow(var1, var3, var4, KpkPlan.color(this.caption), 0.8F);
      }
   }

   private void drawPlan(MapGfx var1) {
      if (KpkPlan.visible()) {
         long var2 = System.currentTimeMillis();

         for (MapLine var5 : FLPVClientData.lines()) {
            int var6 = var5.points().size();
            if (var6 >= 2) {
               float[] var7 = new float[var6];
               float[] var8 = new float[var6];
               float var9 = Float.MAX_VALUE;
               float var10 = -Float.MAX_VALUE;
               float var11 = Float.MAX_VALUE;
               float var12 = -Float.MAX_VALUE;

               for (int var13 = 0; var13 < var6; var13++) {
                  var7[var13] = (float)this.screenX(var5.points().get(var13).x());
                  var8[var13] = (float)this.screenY(var5.points().get(var13).z());
                  var9 = Math.min(var9, var7[var13]);
                  var10 = Math.max(var10, var7[var13]);
                  var11 = Math.min(var11, var8[var13]);
                  var12 = Math.max(var12, var8[var13]);
               }

               if (!(var10 < -60.0F * this.unit)
                  && !(var9 > this.width + 60.0F * this.unit)
                  && !(var12 < -60.0F * this.unit)
                  && !(var11 > this.height + 60.0F * this.unit)) {
                  float var22 = var5.expiresAtMillis() <= 0L ? 1.0F : Mth.clamp((float)(var5.expiresAtMillis() - var2) / 3000.0F, 0.0F, 1.0F);
                  this.drawArrow(var1, var7, var8, KpkPlan.color(var5.name()), var22);
                  if (!var5.name().isEmpty()) {
                     float[] var14 = midpoint(var7, var8);
                     this.drawPill(var1, var5.name(), var14[0], var14[1]);
                  }
               }
            }
         }

         for (MapMarker var16 : FLPVClientData.markers()) {
            if (KpkPlan.isPlanMarker(var16.type())) {
               float var17 = (float)this.screenX(var16.x());
               float var18 = (float)this.screenY(var16.z());
               if (this.visible(var17, var18, 60.0F * this.unit)) {
                  if (var16.type() == MapMarkerType.LABEL) {
                     this.drawPill(var1, var16.name(), var17, var18);
                  } else {
                     float var19 = 24.0F * this.unit;
                     float var20 = var16.getAlpha(var2);
                     int var21 = UnitColors.ofName(var16.owner(), 0);
                     if (var21 != 0) {
                        var1.ring(var17, var18, var19 * 0.62F, Math.max(1.0F, 2.0F * this.unit), MapGfx.alpha(var21, var20));
                     }

                     this.icon(var1, MapIcons.of(var16.type()), var17, var18, MapGfx.alpha(MapIcons.colorOf(var16.type()), var20));
                     if (!var16.name().isEmpty()) {
                        this.drawPill(var1, var16.name(), var17, var18 + var19 * 0.95F);
                     }
                  }
               }
            }
         }
      }
   }

   private void drawArrow(MapGfx var1, float[] var2, float[] var3, int var4, float var5) {
      int var6 = var2.length;
      float var7 = Math.max(3.0F, 5.0F * this.unit);
      float var8 = 3.0F * this.unit;
      int var9 = MapGfx.alpha(-872415232, var5);
      int var10 = MapGfx.alpha(var4, var5);

      for (int var11 = 0; var11 + 1 < var6; var11++) {
         var1.line(var2[var11], var3[var11], var2[var11 + 1], var3[var11 + 1], var7 + var8, var9);
      }

      for (int var15 = 0; var15 + 1 < var6; var15++) {
         var1.line(var2[var15], var3[var15], var2[var15 + 1], var3[var15 + 1], var7, var10);
      }

      for (int var16 = 1; var16 + 1 < var6; var16++) {
         var1.circle(var2[var16], var3[var16], (var7 + var8) / 2.0F, var9);
         var1.circle(var2[var16], var3[var16], var7 / 2.0F, var10);
      }

      int var17 = var6 - 1;

      while (var17 > 0 && Math.hypot(var2[var17] - var2[var17 - 1], var3[var17] - var3[var17 - 1]) < 1.0) {
         var17--;
      }

      if (var17 != 0) {
         float var12 = var2[var17] - var2[var17 - 1];
         float var13 = var3[var17] - var3[var17 - 1];
         float var14 = (float)Math.hypot(var12, var13);
         var12 /= var14;
         var13 /= var14;
         head(var1, var2[var17], var3[var17], var12, var13, 18.0F * this.unit + var8, 10.0F * this.unit + var8, var9);
         head(var1, var2[var17], var3[var17], var12, var13, 18.0F * this.unit, 10.0F * this.unit, var10);
      }
   }

   private static void head(MapGfx var0, float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      float var8 = var1 - var3 * var5;
      float var9 = var2 - var4 * var5;
      var0.triangle(var1, var2, var8 - var4 * var6, var9 + var3 * var6, var8 + var4 * var6, var9 - var3 * var6, var7);
   }

   private static float[] midpoint(float[] var0, float[] var1) {
      double var2 = 0.0;

      for (int var4 = 0; var4 + 1 < var0.length; var4++) {
         var2 += Math.hypot(var0[var4 + 1] - var0[var4], var1[var4 + 1] - var1[var4]);
      }

      double var12 = var2 / 2.0;
      double var6 = 0.0;

      for (int var8 = 0; var8 + 1 < var0.length; var8++) {
         double var9 = Math.hypot(var0[var8 + 1] - var0[var8], var1[var8 + 1] - var1[var8]);
         if (var9 > 0.0 && var6 + var9 >= var12) {
            float var11 = (float)((var12 - var6) / var9);
            return new float[]{var0[var8] + (var0[var8 + 1] - var0[var8]) * var11, var1[var8] + (var1[var8 + 1] - var1[var8]) * var11};
         }

         var6 += var9;
      }

      return new float[]{var0[0], var1[0]};
   }

   private void drawPill(MapGfx var1, String var2, float var3, float var4) {
      int var5 = this.smallPx();
      String var6 = KpkPlan.shown(var2);
      float var7 = TabletText.measure(var6, var5) / 2.0F + 8.0F * this.unit;
      float var8 = 10.0F * this.unit;
      var1.card(var3 - var7, var4 - var8, var3 + var7, var4 + var8, this.hair(), -10793409, -266923248);
      var1.word(var6, var3, var4, var5, -1055018, 1);
   }

   private TabletMapWindow.PlanHit planHit(double var1, double var3) {
      if (!KpkPlan.visible()) {
         return null;
      } else {
         double var5 = 12.0F * this.unit;

         for (MapMarker var8 : FLPVClientData.markers()) {
            if (KpkPlan.isPlanMarker(var8.type())) {
               double var9 = var1 - this.screenX(var8.x());
               double var11 = var3 - this.screenY(var8.z());
               if (var9 * var9 + var11 * var11 <= var5 * var5 * 1.6) {
                  return new TabletMapWindow.PlanHit(var8.id(), var8.owner());
               }
            }
         }

         for (MapLine var31 : FLPVClientData.lines()) {
            for (int var32 = 0; var32 + 1 < var31.points().size(); var32++) {
               double var10 = this.screenX(var31.points().get(var32).x());
               double var12 = this.screenY(var31.points().get(var32).z());
               double var14 = this.screenX(var31.points().get(var32 + 1).x());
               double var16 = this.screenY(var31.points().get(var32 + 1).z());
               double var18 = var14 - var10;
               double var20 = var16 - var12;
               double var22 = var18 * var18 + var20 * var20;
               double var24 = var22 <= 1.0E-9 ? 0.0 : Mth.clamp(((var1 - var10) * var18 + (var3 - var12) * var20) / var22, 0.0, 1.0);
               double var26 = var10 + var18 * var24 - var1;
               double var28 = var12 + var20 * var24 - var3;
               if (var26 * var26 + var28 * var28 <= var5 * var5) {
                  return new TabletMapWindow.PlanHit(var31.id(), var31.owner());
               }
            }
         }

         return null;
      }
   }

   private int segment(int var1, float var2, float var3, float var4, float var5) {
      if (!(Math.max(var2, var4) < -8.0F)
         && !(Math.min(var2, var4) > this.width + 8.0F)
         && !(Math.max(var3, var5) < -8.0F)
         && !(Math.min(var3, var5) > this.height + 8.0F)) {
         if (var1 + 4 > this.lines.length) {
            this.lines = Arrays.copyOf(this.lines, this.lines.length * 2);
         }

         this.lines[var1] = var2;
         this.lines[var1 + 1] = var3;
         this.lines[var1 + 2] = var4;
         this.lines[var1 + 3] = var5;
         return var1 + 4;
      } else {
         return var1;
      }
   }

   private int dashed(int var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8) {
      float var9 = (float)Math.hypot(var4 - var2, var5 - var3);
      if (!(var9 < 0.001F)
         && !(Math.max(var2, var4) < -8.0F)
         && !(Math.min(var2, var4) > this.width + 8.0F)
         && !(Math.max(var3, var5) < -8.0F)
         && !(Math.min(var3, var5) > this.height + 8.0F)) {
         float var10 = (var4 - var2) / var9;
         float var11 = (var5 - var3) / var9;

         for (float var12 = -(var6 % (var7 + var8)); var12 < var9; var12 += var7 + var8) {
            float var13 = Math.max(0.0F, var12);
            float var14 = Math.min(var9, var12 + var7);
            if (var14 > var13) {
               var1 = this.segment(var1, var2 + var10 * var13, var3 + var11 * var13, var2 + var10 * var14, var3 + var11 * var14);
            }
         }

         return var1;
      } else {
         return var1;
      }
   }

   private void drawRoute(MapGfx var1) {
      NavGuide.Goal var2 = NavGuide.goal();
      LocalPlayer var3 = Minecraft.getInstance().player;
      if (var2 != null && !this.captureMode && var3 != null) {
         float var4 = Math.max(3, Math.round(3.2F * this.unit));
         float var5 = var4 + 2 * Math.max(1, Math.round(this.unit));
         float var6 = 7.0F * this.unit;
         float var7 = 5.0F * this.unit;
         float var8 = (float)this.screenX(var3.getX());
         float var9 = (float)this.screenY(var3.getZ());
         float var10 = (float)this.screenX(var2.x());
         float var11 = (float)this.screenY(var2.z());
         NavNet.Way var12 = NavGuide.way();
         if (var12 == null) {
            int var30 = this.dashed(0, var8, var9, var10, var11, 0.0F, var6, var7);
            var1.lines(this.lines, var30 / 4, var5, -803993056);
            var1.lines(this.lines, var30 / 4, var4, -5082896);
         } else {
            double var13 = NavGuide.along();
            int var15 = 1;

            while (var15 < var12.corners() - 1 && var12.along[var15] <= var13) {
               var15++;
            }

            for (int var16 = 0; var16 < 2; var16++) {
               int var17 = 0;
               double var18 = var13;
               double[] var20 = NavNet.point(var12, var13);
               float var21 = (float)this.screenX(var20[0]);
               float var22 = (float)this.screenY(var20[1]);
               float var23 = var16 == 0 ? var5 : var4;
               var17 = this.dashed(var17, var8, var9, var21, var22, 0.0F, var6, var7);

               for (int var24 = var15; var24 < var12.corners(); var24++) {
                  float var25 = (float)this.screenX(var12.at[var24 * 2]);
                  float var26 = (float)this.screenY(var12.at[var24 * 2 + 1]);
                  byte var27 = var12.ground[var24 - 1];
                  if (var27 != 1 && var27 != 2 && var27 != 3) {
                     var17 = this.dashed(var17, var21, var22, var25, var26, (float)(var18 * this.scale), var6, var7);
                  } else {
                     float var28 = Math.max(0.001F, (float)Math.hypot(var25 - var21, var26 - var22));
                     float var29 = var23 * 0.3F / var28;
                     var17 = this.segment(
                        var17,
                        var21 - (var25 - var21) * var29,
                        var22 - (var26 - var22) * var29,
                        var25 + (var25 - var21) * var29,
                        var26 + (var26 - var22) * var29
                     );
                  }

                  var21 = var25;
                  var22 = var26;
                  var18 = var12.along[var24];
               }

               var17 = this.dashed(var17, var21, var22, var10, var11, 0.0F, var6, var7);
               var1.lines(this.lines, var17 / 4, var23, var16 == 0 ? -803993056 : -5082896);
            }

            double var31 = 58.0F * this.unit / this.scale;
            double var34 = this.age * 34.0F * this.unit / this.scale % var31;
            float var35 = Math.max(1.0F, var4 / 2.0F - 1.0F);
            int var36 = 0;

            for (double var37 = Math.ceil((var13 - var34) / var31) * var31 + var34; var37 < var12.length && var36 < 1600; var37 += var31) {
               if (!(var37 < var13)) {
                  double[] var38 = NavNet.point(var12, var37);
                  float var39 = (float)this.screenX(var38[0]);
                  float var40 = (float)this.screenY(var38[1]);
                  var36 = this.box(var36, var39 - var35, var40 - var35, var39 + var35, var40 + var35);
               }
            }

            var1.rects(this.boxes, var36 / 4, -990977);
         }
      }
   }

   private void drawGoal(MapGfx var1) {
      NavGuide.Goal var2 = NavGuide.goal();
      Minecraft var3 = Minecraft.getInstance();
      if (var3.player != null && (var2 != null || this.wayMode)) {
         int var4 = this.textPx();
         int var5 = Math.round(14.0F * this.unit);
         boolean var6 = var2 != null && Navigation.target() != null;
         boolean var7 = var2 != null && NavPlaces.closedAt(var2.x(), var2.z());
         String var8 = var2 == null ? "Куда ехать?" : (var2.label().isEmpty() ? "Метка" : BattleHud.sentence(var2.label()));
         String var9;
         if (var2 == null) {
            var9 = "Выберите место в списке или нажмите на карту";
         } else {
            String var10 = NavGuide.metres(NavGuide.left(var3.player.getX(), var3.player.getZ()));
            var9 = var7
               ? var10 + " · закрытая для вас территория"
               : (
                  NavGuide.way() != null
                     ? var10 + " · " + NavGuide.minutes(NavGuide.seconds()) + (var3.player.getVehicle() != null ? " на технике" : " пешком")
                     : (NavGuide.searching(var3) ? "Ищу дорогу…" : var10 + " по прямой")
               );
         }

         float var23 = 16.0F * this.unit;
         float var11 = 20.0F * this.unit;
         float var12 = var11 * 2.0F + 18.0F * this.unit;
         float var13 = var6 ? 96.0F * this.unit : 0.0F;
         float var14 = var2 == null ? 0.0F : 22.0F * this.unit;
         float var15 = Math.max(
            var2 == null ? 0.0F : 250.0F * this.unit,
            var14 + Math.max(TabletText.measure(var8, var5), TabletText.measure(var9, var4)) + var23 * 2.0F + (var6 ? var13 + var23 : 0.0F)
         );
         float var16 = Math.round(this.width / 2.0F - var15 / 2.0F);
         float var17 = this.height - 18.0F * this.unit;
         float var18 = var17 - var12;
         float var19 = var18 + 9.0F * this.unit + var11 / 2.0F;
         this.card(var1, var16, var18, var16 + var15, var17);
         if (var2 != null) {
            this.icon(var1, var2.vehicle() ? MapIcons.vehicle(var2.label()) : 10, var16 + var23 + 5.0F * this.unit, (var18 + var17) / 2.0F, -670639);
         }

         var1.word(var8, var16 + var23 + var14, var19, var5, -1055018, 0);
         var1.word(var9, var16 + var23 + var14, var19 + var11, var4, var7 ? -2070182 : -6056318, 0);
         if (var6) {
            float var20 = 28.0F * this.unit;
            float var21 = var16 + var15 - var23 - var13;
            float var22 = var18 + (var12 - var20) / 2.0F;
            this.cancelButton = new MapCapturePanel.Rect(var21, var22, var21 + var13, var22 + var20);
            this.key(var1, this.cancelButton, "Отменить", var4, false, -1055018);
         }

         this.floor = var18;
      }
   }

   private void drawPlaces(MapGfx var1) {
      this.placeKeys.clear();
      this.listCard = null;
      if (this.wayMode) {
         Minecraft var2 = Minecraft.getInstance();
         List<NavPlaces.Row> var3 = NavPlaces.rows(var2);
         if (var3 != this.measuredRows) {
            this.measuredRows = var3;
            this.measuredAt = var3.stream().filter(var0 -> var0.icon() >= 0).flatMapToDouble(var0 -> DoubleStream.of(var0.x(), var0.z())).toArray();
         }

         NavGuide.Reach var4 = this.measuredAt.length == 0 ? null : NavGuide.reach(var2, this.measuredAt);
         int var5 = this.textPx();
         int var6 = this.smallPx();
         float var7 = 268.0F * this.unit;
         float var8 = this.width - 16.0F * this.unit;
         float var9 = var8 - var7;
         float var10 = 14.0F * this.unit;
         float var11 = 23.0F * this.unit;
         float var12 = 6.0F * this.unit;
         float var13 = this.hair();
         int var14 = (int)((this.height - 18.0F * this.unit - var10 - 2.0F * var12) / var11);
         int var15 = Math.min(var14, Math.max(1, var3.size()));
         this.listFirst = Mth.clamp(this.listFirst, 0, Math.max(0, var3.size() - var14));
         float var16 = var10 + 2.0F * var12 + var15 * var11;
         this.listCard = new MapCapturePanel.Rect(var9, var10, var8, var16);
         this.card(var1, var9, var10, var8, var16);
         if (var3.isEmpty()) {
            var1.word("Сервер ещё не прислал места", (var9 + var8) / 2.0F, (var10 + var16) / 2.0F, var5, -6056318, 1);
         }

         NavGuide.Goal var17 = NavGuide.goal();

         for (int var18 = 0; var18 < var15 && this.listFirst + var18 < var3.size(); var18++) {
            NavPlaces.Row var19 = (NavPlaces.Row)var3.get(this.listFirst + var18);
            float var20 = var10 + var12 + var18 * var11;
            float var21 = var20 + var11 / 2.0F;
            if (var19.icon() < 0) {
               var1.word(var19.name(), var9 + 12.0F * this.unit, var21 + 2.0F * this.unit, var6, -2307672, 0);
               float var22 = var9 + 20.0F * this.unit + TabletText.measure(var19.name(), var6);
               var1.rect(
                  Math.round(var22),
                  Math.round(var21 + 2.0F * this.unit),
                  Math.round(var8 - 12.0F * this.unit),
                  Math.round(var21 + 2.0F * this.unit) + var13,
                  -12963544
               );
            } else {
               MapCapturePanel.Rect var36 = new MapCapturePanel.Rect(var9 + var13, var20, var8 - var13, var20 + var11);
               boolean var23 = this.on(var36);
               boolean var24 = var17 != null && var17.label().equals(var19.name()) && Math.abs(var17.x() - var19.x()) + Math.abs(var17.z() - var19.z()) < 2.0;
               if (var23 || var24) {
                  var1.rect(Math.round(var36.x0()), Math.round(var36.y0()), Math.round(var36.x1()), Math.round(var36.y1()), var23 ? -13686752 : -14015977);
               }

               if (var24) {
                  var1.rect(Math.round(var36.x0()), Math.round(var36.y0()), Math.round(var36.x0()) + this.bold(), Math.round(var36.y1()), -5082896);
               }

               this.icon(var1, var19.icon(), var9 + 20.0F * this.unit, var21, var19.vehicle() ? -670639 : -9391366);
               int var25 = var4 == null ? -1 : var4.of(var19.x(), var19.z());
               boolean var26 = var25 >= 0 && var4.length()[var25] < 0.0;
               String var27 = NavGuide.metres(
                  var25 >= 0 && !var26 ? var4.length()[var25] : Math.hypot(var19.x() - var2.player.getX(), var19.z() - var2.player.getZ())
               );
               String var28 = var26 ? "нет дороги" : (var25 < 0 ? "" : NavGuide.minutes(var4.seconds()[var25]).replace("меньше минуты", "1 мин"));
               var1.word(var28, var8 - 14.0F * this.unit, var21, var6, var26 ? -2070182 : -6056318, 2);
               float var29 = var8 - 14.0F * this.unit - (var26 ? TabletText.measure(var28, var6) + 8.0F * this.unit : 48.0F * this.unit);
               if (!var26) {
                  var1.word(var27, var29, var21, var6, -2307672, 2);
               }

               String var30 = var19.name();
               float var31 = var29 - (var26 ? 0 : TabletText.measure(var27, var6)) - 8.0F * this.unit - (var9 + 34.0F * this.unit);
               if (TabletText.measure(var30, var5) > var31) {
                  while (var30.length() > 1 && TabletText.measure(var30 + "…", var5) > var31) {
                     var30 = var30.substring(0, var30.length() - 1);
                  }

                  var30 = var30.stripTrailing() + "…";
               }

               var1.word(var30, var9 + 34.0F * this.unit, var21, var5, !var23 && !var24 ? -1055018 : -1, 0);
               this.placeKeys.add(new TabletMapWindow.PlaceKey(var36, var19));
            }
         }

         if (var3.size() > var14) {
            float var32 = var16 - var10 - 2.0F * var12;
            float var33 = var32 * var14 / var3.size();
            float var34 = var10 + var12 + (var32 - var33) * this.listFirst / (var3.size() - var14);
            float var35 = Math.round(var8 - 5.0F * this.unit);
            float var37 = Math.max(2, Math.round(2.0F * this.unit));
            var1.rect(var35, Math.round(var10 + var12), var35 + var37, Math.round(var16 - var12), -14015716);
            var1.rect(var35, Math.round(var34), var35 + var37, Math.round(var34 + var33), -4217476);
         }
      }
   }

   private boolean wayClick(double var1, double var3) {
      if (this.tabWay != null && this.tabWay.contains(var1, var3)) {
         this.captureMode = false;
         this.wayMode = true;
         this.typing = false;
         if (this.tool != KpkPlan.Tool.NONE) {
            this.cancelPlanTool();
         }

         VehiclesApp.poll();
         return true;
      } else if (this.cancelButton != null && this.cancelButton.contains(var1, var3)) {
         Navigation.cancel();
         return true;
      } else {
         for (TabletMapWindow.PlaceKey var6 : this.placeKeys) {
            if (var6.rect.contains(var1, var3)) {
               this.lead(var6.row);
               return true;
            }
         }

         return this.listCard != null && this.listCard.contains(var1, var3);
      }
   }

   private NavPlaces.Row placeAt(double var1, double var3) {
      double var5 = 13.0F * this.unit;
      NavPlaces.Row var7 = null;
      double var8 = var5 * var5;

      for (NavPlaces.Row var11 : NavPlaces.rows(Minecraft.getInstance())) {
         double var12 = var1 - this.screenX(var11.x());
         double var14 = var3 - this.screenY(var11.z());
         if (var11.icon() >= 0 && !(var12 * var12 + var14 * var14 > var8)) {
            var8 = var12 * var12 + var14 * var14;
            var7 = var11;
         }
      }

      if (var7 != null) {
         return var7;
      } else {
         for (KpkMapZones.Entry var22 : KpkMapZones.entries()) {
            double var24 = (var22.minX() + var22.maxX()) / 2.0;
            double var26 = (var22.minZ() + var22.maxZ()) / 2.0;
            double var16 = var1 - this.screenX(var24);
            double var18 = var3 - this.screenY(var26);
            if (var16 * var16 + var18 * var18 <= var5 * var5) {
               return new NavPlaces.Row(MapIcons.zone(var22.kind()), zoneTitle(var22), var24, Double.NaN, var26, false, var22.maxX() - var22.minX() > 16.0);
            }
         }

         for (MapMarkers.Marker var23 : MapMarkers.all()) {
            double var25 = var1 - this.screenX(var23.x());
            double var27 = var3 - this.screenY(var23.z());
            if (var25 * var25 + var27 * var27 <= var5 * var5 && !var23.label().isEmpty()) {
               return new NavPlaces.Row(10, BattleHud.sentence(var23.label()), var23.x(), Double.NaN, var23.z(), var23.type() == MapMarkers.Type.VEHICLE, false);
            }
         }

         return null;
      }
   }

   private static boolean named(MapMarkers.Marker var0) {
      for (KpkMapZones.Entry var2 : KpkMapZones.entries()) {
         if (var0.x() >= var2.minX() - 48.0
            && var0.x() <= var2.maxX() + 48.0
            && var0.z() >= var2.minZ() - 48.0
            && var0.z() <= var2.maxZ() + 48.0
            && NavPlaces.mine(var2) > 0) {
            return true;
         }
      }

      return false;
   }

   private NavPlaces.Row pointAt(double var1, double var3) {
      var1 = Mth.clamp(var1, this.settings.minX(), this.settings.maxX() - 1.0E-6);
      var3 = Mth.clamp(var3, this.settings.minZ(), this.settings.maxZ() - 1.0E-6);
      return new NavPlaces.Row(10, "Точка " + this.settings.cell(this.settings.columnAt(var1), this.settings.rowAt(var3)), var1, Double.NaN, var3, false, false);
   }

   private void lead(NavPlaces.Row var1) {
      Navigation.go(var1.name(), var1.x(), var1.y(), var1.z(), var1.vehicle(), var1.zone());
      this.showWayAt = System.currentTimeMillis() + 1500L;
      this.ledFrom = NavGuide.way();
   }

   private void glide(float var1) {
      LocalPlayer var2 = Minecraft.getInstance().player;
      NavGuide.Goal var3 = NavGuide.goal();
      NavNet.Way var4 = NavGuide.way();
      if (this.showWayAt != 0L && var2 != null && (var4 != null && var4 != this.ledFrom || System.currentTimeMillis() > this.showWayAt)) {
         this.showWayAt = 0L;
         if (var3 != null) {
            double var5 = Math.min(var2.getX(), var3.x());
            double var7 = Math.max(var2.getX(), var3.x());
            double var9 = Math.min(var2.getZ(), var3.z());
            double var11 = Math.max(var2.getZ(), var3.z());
            if (var4 != null) {
               for (int var13 = 0; var13 < var4.corners(); var13++) {
                  var5 = Math.min(var5, var4.at[var13 * 2]);
                  var7 = Math.max(var7, var4.at[var13 * 2]);
                  var9 = Math.min(var9, var4.at[var13 * 2 + 1]);
                  var11 = Math.max(var11, var4.at[var13 * 2 + 1]);
               }
            }

            double var27 = 24.0F * this.unit;
            double var15 = this.width - (this.wayMode ? 300 : 24) * this.unit;
            double var17 = 60.0F * this.unit;
            double var19 = this.height - 96.0F * this.unit;
            double var21 = Math.min((var15 - var27) / Math.max(40.0, var7 - var5), (var19 - var17) / Math.max(40.0, var11 - var9));
            double var23 = this.below(Math.min(var21, 1.5 * this.height / 510.0));
            this.fly = new double[]{
               this.centerX,
               this.centerZ,
               this.scale,
               (var5 + var7) / 2.0 - ((var27 + var15) / 2.0 - this.width / 2.0F) / var23,
               (var9 + var11) / 2.0 - ((var17 + var19) / 2.0 - this.height / 2.0F) / var23,
               var23
            };
            this.flown = 0.0F;
         }
      }

      if (this.fly != null) {
         this.flown = Math.min(1.0F, this.flown + Math.min(var1, 0.05F) / 0.6F);
         double var25 = this.flown * this.flown * (3.0F - 2.0F * this.flown);
         this.scale = this.fly[2] * Math.pow(this.fly[5] / this.fly[2], var25);
         this.targetScale = this.scale;
         double var26 = Math.abs(this.fly[5] - this.fly[2]) < 1.0E-6 ? var25 : (1.0 / this.fly[2] - 1.0 / this.scale) / (1.0 / this.fly[2] - 1.0 / this.fly[5]);
         this.centerX = this.fly[0] + (this.fly[3] - this.fly[0]) * var26;
         this.centerZ = this.fly[1] + (this.fly[4] - this.fly[1]) * var26;
         if (this.flown >= 1.0F) {
            this.scale = this.targetScale = this.fly[5];
            this.fly = null;
         }
      }
   }

   private double below(double var1) {
      double var3 = this.settings.width() / MapStore.imageWidth();
      double var5 = this.minScale();

      for (double var10 : LEVELS) {
         if (var10 / var3 <= Math.min(var1, this.maxScale()) && var10 / var3 > var5) {
            var5 = var10 / var3;
         }
      }

      return var5 > this.minScale() ? var5 : Math.max(var5, Math.min(var1, this.maxScale()));
   }

   private void openMenu(double var1, double var3) {
      this.menu = new TabletMapWindow.Menu();
      double var5 = this.worldX(var1);
      double var7 = this.worldZ(var3);
      NavPlaces.Row var9 = this.placeAt(var1, var3);
      this.menu
         .items
         .add(
            new TabletMapWindow.Item(var9 == null ? "Маршрут сюда" : "Маршрут: " + var9.name(), () -> this.lead(var9 == null ? this.pointAt(var5, var7) : var9))
         );
      if (Navigation.target() != null) {
         this.menu.items.add(new TabletMapWindow.Item("Убрать маршрут", Navigation::cancel));
      }

      MapMarkers.Marker var10 = this.markerAt(var1, var3);
      if (var10 != null) {
         this.menu.items.add(new TabletMapWindow.Item("Удалить метку", () -> MapMarkers.remove(var10)));
      }

      TabletMapWindow.PlanHit var11 = this.planHit(var1, var3);
      if (var11 != null && KpkPlan.mayRemove(var11.owner(), ownName())) {
         this.menu.items.add(new TabletMapWindow.Item("Убрать объект плана", () -> {
            KpkPlan.remove(var11.id());
            FLPVClientData.removeLine(var11.id());
            FLPVClientData.removeMarker(var11.id());
         }));
      }

      this.menu.items.add(new TabletMapWindow.Item("Поставить точку", () -> MapMarkers.add(MapMarkers.Type.POINT, var5, var7)));
      this.menu
         .items
         .add(
            new TabletMapWindow.Item(
               "Отметить опасность",
               () -> FLPVNetwork.sendToServerSafe(new MarkerCreateRequestPacket(MapMarkerType.DANGER, var5, var7, "", MarkerTtl.TWO_MINUTES.ordinal()))
            )
         );
      this.menu.items.add(new TabletMapWindow.Item("Центр на мне", this::centerOnSelf));
      float var12 = 0.0F;
      UiFont.enterCaps();

      try {
         for (TabletMapWindow.Item var14 : this.menu.items) {
            var12 = Math.max(var12, (float)TabletText.measure(var14.label(), this.textPx()));
         }
      } finally {
         UiFont.exitCaps();
      }

      this.menu.rowHeight = 26.0F * this.unit;
      this.menu.width = Math.max(150.0F * this.unit, var12 + 32.0F * this.unit);
      this.menu.height = this.menu.rowHeight * this.menu.items.size() + 12.0F * this.unit;
      this.menu.x = (float)Math.min(var1, (double)(this.width - this.menu.width - 4.0F * this.unit));
      this.menu.y = (float)Math.min(var3, (double)(this.height - this.menu.height - 4.0F * this.unit));
   }

   private int menuItemAt(double var1, double var3) {
      if (this.menu != null && !(var1 < this.menu.x) && !(var1 >= this.menu.x + this.menu.width)) {
         int var5 = (int)Math.floor((var3 - this.menu.y - 6.0F * this.unit) / this.menu.rowHeight);
         return var5 >= 0 && var5 < this.menu.items.size() && var3 >= this.menu.y + 6.0F * this.unit ? var5 : -1;
      } else {
         return -1;
      }
   }

   private void drawMenu(MapGfx var1) {
      if (this.menu != null) {
         float var2 = this.hair();
         var1.card(this.menu.x, this.menu.y, this.menu.x + this.menu.width, this.menu.y + this.menu.height, var2, -10793409, -15265008);
         int var3 = this.menuItemAt(this.cursorX, this.cursorY);
         int var4 = this.textPx();

         for (int var5 = 0; var5 < this.menu.items.size(); var5++) {
            float var6 = this.menu.y + 6.0F * this.unit + var5 * this.menu.rowHeight;
            float var7 = Math.round(this.menu.x) + var2;
            if (var5 == var3) {
               var1.rect(var7, Math.round(var6), Math.round(this.menu.x + this.menu.width) - var2, Math.round(var6 + this.menu.rowHeight), -13686752);
               var1.rect(var7, Math.round(var6), var7 + this.bold(), Math.round(var6 + this.menu.rowHeight), -2307672);
            }

            var1.word(
               this.menu.items.get(var5).label(), this.menu.x + 16.0F * this.unit, var6 + this.menu.rowHeight / 2.0F, var4, var5 == var3 ? -1 : -1055018, 0
            );
         }
      }
   }

   private MapMarkers.Marker markerAt(double var1, double var3) {
      MapMarkers.Marker var5 = null;
      double var6 = 13.0F * this.unit;

      for (MapMarkers.Marker var9 : MapMarkers.all()) {
         double var10 = var1 - this.screenX(var9.x());
         double var12 = var3 - this.screenY(var9.z());
         if (var10 * var10 + var12 * var12 <= var6 * var6) {
            var5 = var9;
         }
      }

      return var5;
   }

   private void centerOnSelf() {
      LocalPlayer var1 = Minecraft.getInstance().player;
      if (var1 != null && this.settings != null) {
         this.centerX = var1.getX();
         this.centerZ = var1.getZ();
         this.anchorAt(this.width / 2.0F, this.height / 2.0F);
         this.clampView();
      }
   }

   public boolean isMouseOver(double var1, double var3) {
      return var1 >= 0.0 && var1 < 800.0 && var3 >= 0.0 && var3 < 528.0;
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      double var6 = var1 * this.densityX;
      double var8 = var3 * this.densityY;
      if (this.menu != null) {
         int var12 = this.menuItemAt(var6, var8);
         TabletMapWindow.Menu var11 = this.menu;
         this.menu = null;
         if (var5 == 0 && var12 >= 0) {
            var11.items.get(var12).action().run();
         }

         return true;
      } else if (var5 == 0 && this.planClick(var6, var8)) {
         return true;
      } else if (var5 == 1 && this.tool != KpkPlan.Tool.NONE && this.viewReady) {
         this.planRightClick();
         return true;
      } else if (var5 == 0 && this.tabMap != null && this.tabMap.contains(var6, var8)) {
         this.captureMode = this.wayMode = false;
         return true;
      } else if (var5 == 0 && this.tabCapture != null && this.tabCapture.contains(var6, var8)) {
         this.captureMode = true;
         this.wayMode = false;
         return true;
      } else if (var5 == 0 && this.wayClick(var6, var8)) {
         return true;
      } else if (var5 == 0 && this.confirmButton != null && this.confirmButton.contains(var6, var8)) {
         String var10 = this.settings.cell(this.pickCol, this.pickRow);
         AppsClient.send("cap", 1, var1x -> var1x.writeUtf(var10, 8));
         return true;
      } else {
         if (var5 == 0) {
            this.pressX = var6;
            this.pressY = var8;
            this.moved = false;
         }

         if (var5 == 0 && this.panelHeader != null && this.panelHeader.contains(var6, var8)) {
            this.panelOpen = !this.panelOpen;
            return true;
         } else if (var5 == 0 && this.pill().contains(var6, var8)) {
            this.pillPressed = true;
            return true;
         } else if (!this.viewReady) {
            return var5 == 0;
         } else if (var5 == 0) {
            this.dragging = true;
            this.anchorAt(var6, var8);
            return true;
         } else if (var5 == 1) {
            this.openMenu(var6, var8);
            return true;
         } else {
            return false;
         }
      }
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      if (var5 != 0) {
         return false;
      } else if (this.pillPressed) {
         this.pillPressed = false;
         if (this.pill().contains(var1 * this.densityX, var3 * this.densityY)) {
            this.closeRequest.run();
         }

         return true;
      } else {
         boolean var6 = this.dragging;
         this.dragging = false;
         double var7 = var1 * this.densityX;
         double var9 = var3 * this.densityY;
         if (var6 && !this.moved && this.viewReady && this.settings != null && !this.captureMode && this.tool != KpkPlan.Tool.NONE) {
            this.planMapClick(var7, var9);
         }

         if (var6
            && this.viewReady
            && this.settings != null
            && this.wayMode
            && Math.abs(var7 - this.pressX) + Math.abs(var9 - this.pressY) < 5.0F * this.module) {
            NavPlaces.Row var13 = this.placeAt(var7, var9);
            this.lead(var13 == null ? this.pointAt(this.worldX(var7), this.worldZ(var9)) : var13);
            return true;
         } else {
            if (var6
               && this.viewReady
               && this.settings != null
               && !this.captureMode
               && this.tool == KpkPlan.Tool.NONE
               && Math.abs(var7 - this.pressX) + Math.abs(var9 - this.pressY) < 5.0F * this.module) {
               this.planNote(
                  FLPVKeyMappings.callOnMap(this.worldX(var7), this.worldZ(var9))
                     ? "Метка внимания: свои видят её 15 секунд"
                     : "Метки внимания: три подряд, потом 20 секунд паузы"
               );
            }

            if (var6 && this.captureMode && !this.moved && this.viewReady && this.settings != null) {
               int var11 = this.settings.columnAt(this.worldX(var7));
               int var12 = this.settings.rowAt(this.worldZ(var9));
               if (this.selectable(var11, var12)) {
                  this.pickCol = var11;
                  this.pickRow = var12;
               } else {
                  this.pickCol = -1;
                  this.pickRow = -1;
               }
            }

            return var6;
         }
      }
   }

   @Override
   public void mouseCaptureCancelled(double var1, double var3, int var5) {
      if (var5 == 0) {
         this.dragging = false;
         this.pillPressed = false;
      }
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (this.dragging && var5 == 0 && this.viewReady) {
         if (Math.abs(var6 * this.densityX) + Math.abs(var8 * this.densityY) > 0.5) {
            this.moved = true;
         }

         this.fly = null;
         this.showWayAt = 0L;
         this.centerX = this.centerX - var6 * this.densityX / this.scale;
         this.centerZ = this.centerZ - var8 * this.densityY / this.scale;
         this.clampView();
         this.anchorX = this.anchorX + var6 * this.densityX;
         this.anchorY = this.anchorY + var8 * this.densityY;
         return true;
      } else {
         return false;
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (this.viewReady && this.menu == null) {
         if (this.listCard != null && this.listCard.contains(var1 * this.densityX, var3 * this.densityY)) {
            this.listFirst = this.listFirst - (int)Math.signum(var5) * 2;
            return true;
         } else {
            this.fly = null;
            this.showWayAt = 0L;
            this.anchorAt(var1 * this.densityX, var3 * this.densityY);
            if (var5 * this.wheel < 0.0) {
               this.wheel = 0.0;
            }

            this.wheel += var5;
            if (Math.abs(this.wheel) < 0.5) {
               return true;
            } else {
               this.targetScale = this.level(this.targetScale, this.wheel > 0.0 ? 1 : -1);
               this.wheel = 0.0;
               return true;
            }
         }
      } else {
         return true;
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (!this.viewReady) {
         return false;
      } else if (this.typing) {
         if (var1 == 257 || var1 == 335 || var1 == 256) {
            this.typing = false;
         } else if (var1 == 259 && !this.caption.isEmpty()) {
            this.caption = this.caption.substring(0, this.caption.length() - 1);
         }

         return true;
      } else if (this.tool != KpkPlan.Tool.ARROW || var1 != 257 && var1 != 335) {
         if (TabletKeys.matches(TabletKeys.BACK, var1, var2)) {
            this.handleBack();
         } else if (TabletKeys.matches(TabletKeys.CENTER, var1, var2) || var1 == 268) {
            this.centerOnSelf();
         } else if (TabletKeys.matches(TabletKeys.INFO, var1, var2)) {
            this.panelOpen = !this.panelOpen;
         } else if (!TabletKeys.matches(TabletKeys.ZOOM_IN, var1, var2) && var1 != 334) {
            if (!TabletKeys.matches(TabletKeys.ZOOM_OUT, var1, var2) && var1 != 333) {
               return false;
            }

            this.zoomFromCenter(-1);
         } else {
            this.zoomFromCenter(1);
         }

         return true;
      } else {
         this.sendArrow();
         return true;
      }
   }

   private void zoomFromCenter(int var1) {
      this.anchorAt(this.width / 2.0F, this.height / 2.0F);
      this.targetScale = this.level(this.targetScale, var1);
   }

   public boolean charTyped(char var1, int var2) {
      if (!this.typing) {
         return false;
      } else {
         if (var1 >= ' ' && var1 != 127 && var1 != 167 && this.caption.length() < 32) {
            this.caption = this.caption + var1;
         }

         return true;
      }
   }

   @Override
   public boolean capturesKeyboard() {
      return this.typing;
   }

   @Override
   public boolean handleBack() {
      if (this.menu != null) {
         this.menu = null;
      } else if (this.typing) {
         this.typing = false;
      } else if (this.tool != KpkPlan.Tool.NONE) {
         this.cancelPlanTool();
      } else {
         this.closeRequest.run();
      }

      return true;
   }

   public void setFocused(boolean var1) {
      this.focused = var1;
   }

   public boolean isFocused() {
      return this.focused;
   }

   boolean loaded() {
      return this.viewReady;
   }

   double scale() {
      return this.scale;
   }

   double centerX() {
      return this.centerX;
   }

   boolean menuOpen() {
      return this.menu != null;
   }

   void wayMode(boolean var1) {
      this.wayMode = var1;
   }

   void leadTo(NavPlaces.Row var1) {
      this.lead(var1);
   }

   String viewInfo() {
      return String.format(
         Locale.ROOT,
         "center %.0f / %.0f, %.3f px per block, glass %.0f x %.0f, min scale %.3f",
         this.centerX,
         this.centerZ,
         this.scale,
         this.width,
         this.height,
         this.minScale()
      );
   }

   boolean panelOpen() {
      return this.panelOpen;
   }

   boolean hasPanel() {
      return this.panelHeader != null;
   }

   void lookAt(double var1, double var3, double var5) {
      this.centerX = var1;
      this.centerZ = var3;
      this.scale = this.targetScale = Mth.clamp(this.height / var5, this.minScale(), this.maxScale());
      this.clampView();
   }

   record Ally(String name, double x, double z, float yaw) {
   }

   private static final class Crew {
      final double x;
      final double z;
      final float yaw;
      final String vehicle;
      String driver = "";
      int count;
      int close;

      Crew(double var1, double var3, float var5, String var6) {
         this.x = var1;
         this.z = var3;
         this.yaw = var5;
         this.vehicle = var6 == null ? "" : var6;
      }

      void add(String var1, boolean var2, UUID var3) {
         this.count++;
         int var4 = UnitColors.close(var3);
         if (var4 != 0 && this.close != -34106) {
            this.close = var4;
            this.driver = var1;
         } else if (this.close == 0 && (var2 || this.driver.isEmpty())) {
            this.driver = var1;
         }
      }
   }

   private record Item(String label, Runnable action) {
   }

   private static final class Menu {
      float x;
      float y;
      float width;
      float height;
      float rowHeight;
      final List<TabletMapWindow.Item> items = new ArrayList<>();
   }

   private record PlaceKey(MapCapturePanel.Rect rect, NavPlaces.Row row) {
   }

   private record PlanButton(MapCapturePanel.Rect rect, Runnable action) {
   }

   private record PlanHit(UUID id, String owner) {
   }
}
