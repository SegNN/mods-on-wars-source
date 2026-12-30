package com.flpv.inbound.client.screen;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.client.hud.ClientFlights;
import com.flpv.inbound.client.hud.HudDraw;
import com.flpv.inbound.client.map.MapPlayers;
import com.flpv.inbound.client.map.MapProjection;
import com.flpv.inbound.client.map.MapTarget;
import com.flpv.inbound.client.map.TerrainTiles;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.net.C2S;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.strike.Loadout;
import com.flpv.inbound.strike.TargetMode;
import com.flpv.inbound.strike.Waypoints;
import com.flpv.inbound.target.Sightings;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class MapScreen extends Screen {
   private static final double MIN_SCALE = 0.03125;
   private static final double MAX_SCALE = 8.0;
   private static final double ZOOM_STEP = 1.25;
   private static final double DRAG_THRESHOLD = 3.0;
   private static final int EDGE_MARGIN = 12;
   private static final int PICK_RADIUS = 9;
   private static final int PLAYERS_PERIOD = 10;
   private static final int TOP = 22;
   private static final int BOTTOM = 56;
   private static final int LAUNCH_LINE = 12;
   private static final int BUTTON_W = 100;
   private static final int BUTTON_GAP = 4;
   private static final int BG = -16116720;
   private static final int GRID = 811663248;
   private static final int GRID_TEXT = -1067384944;
   private static final int INK = -2559776;
   private static final int DIM = -7296872;
   private static final int TERRAIN_DIM = 1208620048;
   private static final int PANEL = -805306368;
   private static final int TARGET = -53200;
   private static final int SPREAD = -251703232;
   private static final int SPREAD_FILL = 956248096;
   private static final int CRAFT = -12224;
   private static final int ROUTE = -32704;
   private static final int AIM_LINE = -788529153;
   private static final int PLAYER = -11477761;
   private static final int OPERATOR = -1;
   private static final int WAYPOINTS = -8585332;
   private static final int FRIEND = -10420352;
   private static final int HOSTILE = -40896;
   private static final int LAUNCH = -4161281;
   private static double viewX;
   private static double viewZ;
   private static double scale = 1.0;
   @Nullable
   private static ResourceKey<Level> placedIn;
   private final RemoteScreen remote;
   private Button fireButton;
   private Button clearRouteButton;
   private Button launchButton;
   private boolean launchAllowed;
   private boolean pickingLaunch;
   private double pressX;
   private double pressY;
   private boolean pressing;
   private boolean dragging;
   private int grabbed = -1;
   private boolean grabbedLaunch;
   private int ticks;
   private long openedNs;
   private TerrainTiles.Progress atOpen = new TerrainTiles.Progress(0, 0, "");
   private boolean readyLogged;
   private List<MapPlayers.Mark> marks = List.of();

   public MapScreen(RemoteScreen var1) {
      super(Component.translatable("inbound.map.title"));
      this.remote = var1;
   }

   public static void reset() {
      placedIn = null;
      scale = 1.0;
   }

   public void init() {
      Minecraft var1 = Minecraft.getInstance();
      TerrainTiles.opened();
      LocalPlayer var2 = var1.player;
      if (var2 != null && var1.level != null && !var1.level.dimension().equals(placedIn)) {
         MapTarget.Place var3 = MapTarget.get(var1.level).orElse(new MapTarget.Place(var2.getX(), var2.getZ()));
         viewX = var3.x();
         viewZ = var3.z();
         placedIn = var1.level.dimension();
      }

      this.launchAllowed = mayPickLaunchSite();
      if (!this.launchAllowed) {
         this.pickingLaunch = false;
      }

      this.fireButton = Button.builder(
            Component.translatable("inbound.remote.fire").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD}), var1x -> this.fire()
         )
         .build();
      this.clearRouteButton = Button.builder(Component.translatable("inbound.map.route.clear"), var0 -> MapTarget.clearRoute()).build();
      this.launchButton = Button.builder(Component.translatable("inbound.map.launch.pick"), var1x -> this.launchButton())
         .tooltip(Tooltip.create(Component.translatable("inbound.map.launch.tooltip")))
         .build();
      Button var11 = Button.builder(Component.translatable("inbound.map.center"), var1x -> this.centerOnPlayer()).build();
      Button var4 = Button.builder(Component.translatable("inbound.map.back"), var1x -> this.onClose()).build();
      List<Button> var5 = this.launchAllowed
         ? List.of(this.fireButton, this.clearRouteButton, this.launchButton, var11, var4)
         : List.of(this.fireButton, this.clearRouteButton, var11, var4);
      int var6 = var5.size();
      int var7 = Math.min(100, (this.width - 8 - 4 * (var6 - 1)) / var6);
      int var8 = (this.width - var6 * var7 - 4 * (var6 - 1)) / 2;

      for (Button var10 : var5) {
         var10.setWidth(var7);
         var10.setHeight(20);
         var10.setX(var8);
         var10.setY(this.height - 24);
         this.addRenderableWidget(var10);
         var8 += var7 + 4;
      }

      this.updateButtons();
      if (!ceiling() && this.selectedPlayer().isEmpty()) {
         this.selected().ifPresent(MapScreen::preload);
      }
   }

   public void tick() {
      if (this.ticks++ % 10 == 0) {
         MapPlayers.request();
      }
   }

   private static void preload(MapTarget.Place var0) {
      InboundNetwork.sendToServer(new C2S.Pick(var0.x(), var0.z()));
   }

   private Optional<MapTarget.Place> selected() {
      return MapTarget.get(Minecraft.getInstance().level);
   }

   private Optional<String> selectedPlayer() {
      Loadout var1 = this.remote.loadout();
      return var1.mode() == TargetMode.PLAYER && !var1.player().isEmpty() ? Optional.of(var1.player()) : Optional.empty();
   }

   private boolean canFire() {
      return (this.selectedPlayer().isPresent() || this.selected().isPresent() && !ceiling())
         && this.routeLength().map(var1 -> var1 <= this.reach()).orElse(true);
   }

   private void updateButtons() {
      this.fireButton.active = this.canFire();
      this.clearRouteButton.active = !route().isEmpty();
      this.launchButton.active = !ceiling();
      this.launchButton
         .setMessage(
            this.pickingLaunch
               ? Component.translatable("inbound.map.launch.picking").withStyle(ChatFormatting.YELLOW)
               : (this.launchSite().isPresent() ? Component.translatable("inbound.map.launch.reset") : Component.translatable("inbound.map.launch.pick"))
         );
   }

   static boolean mayPickLaunchSite() {
      Minecraft var0 = Minecraft.getInstance();
      return var0.player != null && (var0.player.hasPermissions(2) || var0.hasSingleplayerServer());
   }

   private Optional<MapTarget.Place> launchSite() {
      return this.launchAllowed ? MapTarget.launch(Minecraft.getInstance().level) : Optional.empty();
   }

   private Optional<Vec3> launchFrom() {
      return this.launchSite().isPresent() ? this.remote.launchFrom() : Optional.empty();
   }

   private Vec3 start(Vec3 var1) {
      return this.launchFrom().orElse(var1);
   }

   private void launchButton() {
      if (this.pickingLaunch) {
         this.pickingLaunch = false;
      } else if (this.launchSite().isPresent()) {
         MapTarget.clearLaunch();
      } else {
         this.pickingLaunch = true;
      }

      this.updateButtons();
   }

   private static List<MapTarget.Place> route() {
      return MapTarget.route(Minecraft.getInstance().level);
   }

   private boolean routed() {
      return this.remote.loadout().weapon().spec().route().waypoints();
   }

   private double reach() {
      return this.remote.loadout().weapon().spec().route().reach();
   }

   private Optional<Vec3> aimPoint() {
      Optional var1 = this.selectedPlayer();
      if (var1.isPresent()) {
         for (MapPlayers.Mark var3 : this.marks) {
            if (var3.target() && var3.name().equalsIgnoreCase((String)var1.get())) {
               return Optional.of(new Vec3(var3.x(), 0.0, var3.z()));
            }
         }

         return Optional.empty();
      } else {
         return this.selected().map(var0 -> new Vec3(var0.x(), 0.0, var0.z()));
      }
   }

   private Optional<Double> routeLength() {
      Minecraft var1 = Minecraft.getInstance();
      Waypoints var2 = MapTarget.waypoints(var1.level);
      if (!var2.isEmpty() && this.routed() && var1.player != null) {
         Vec3 var3 = this.start(var1.player.position());
         return this.aimPoint().map(var2x -> var2.length(var3, var2x));
      } else {
         return Optional.empty();
      }
   }

   private int panel() {
      return 56 + (this.launchAllowed && !ceiling() ? 12 : 0);
   }

   private MapProjection projection() {
      return new MapProjection(this.width / 2.0, 22.0 + (this.height - 22 - this.panel()) / 2.0, viewX, viewZ, scale);
   }

   private boolean onMap(double var1, double var3) {
      return var3 >= 22.0 && var3 < this.height - this.panel();
   }

   private void fire() {
      if (this.canFire()) {
         if (this.selectedPlayer().isEmpty()) {
            this.remote.aimAtPlace();
         }

         this.remote.fire(MapTarget.waypoints(Minecraft.getInstance().level), this.launchFrom());
      }
   }

   private void centerOnPlayer() {
      LocalPlayer var1 = Minecraft.getInstance().player;
      if (var1 != null) {
         viewX = var1.getX();
         viewZ = var1.getZ();
      }
   }

   private static boolean ceiling() {
      Minecraft var0 = Minecraft.getInstance();
      return var0.level != null && var0.level.dimensionType().hasCeiling();
   }

   private void select(double var1, double var3) {
      Minecraft var5 = Minecraft.getInstance();
      if (var5.level != null) {
         MapPlayers.Mark var6 = this.playerAt(var1, var3);
         if (var6 != null) {
            this.remote.aimAtPlayer(var6.name());
         } else {
            if (ceiling()) {
               return;
            }

            MapProjection var7 = this.projection();
            MapTarget.Place var8 = new MapTarget.Place(var7.worldX(var1), var7.worldZ(var3));
            MapTarget.set(var5.level, var8);
            this.remote.aimAtPlace();
            preload(var8);
         }

         this.updateButtons();
      }
   }

   private void addWaypoint(double var1, double var3) {
      Minecraft var5 = Minecraft.getInstance();
      if (var5.level != null && !ceiling() && this.routed()) {
         MapProjection var6 = this.projection();
         MapTarget.add(var5.level, new MapTarget.Place(var6.worldX(var1), var6.worldZ(var3)));
         this.updateButtons();
      }
   }

   private void placeLaunch(double var1, double var3) {
      Minecraft var5 = Minecraft.getInstance();
      this.pickingLaunch = false;
      if (var5.level != null && !ceiling() && this.launchAllowed) {
         MapProjection var6 = this.projection();
         MapTarget.setLaunch(var5.level, new MapTarget.Place(var6.worldX(var1), var6.worldZ(var3)));
         this.updateButtons();
      }
   }

   private boolean launchAt(double var1, double var3) {
      Optional var5 = this.launchSite();
      if (var5.isEmpty()) {
         return false;
      } else {
         int[] var6 = this.projection().at(((MapTarget.Place)var5.get()).x(), ((MapTarget.Place)var5.get()).z());
         return Mth.square(var6[0] - var1) + Mth.square(var6[1] - var3) <= 81.0;
      }
   }

   private int waypointAt(double var1, double var3) {
      MapProjection var5 = this.projection();
      List var6 = route();
      int var7 = -1;
      double var8 = 81.0;

      for (int var10 = 0; var10 < var6.size(); var10++) {
         int[] var11 = var5.at(((MapTarget.Place)var6.get(var10)).x(), ((MapTarget.Place)var6.get(var10)).z());
         double var12 = Mth.square(var11[0] - var1) + Mth.square(var11[1] - var3);
         if (var12 <= var8) {
            var8 = var12;
            var7 = var10;
         }
      }

      return var7;
   }

   @Nullable
   private MapPlayers.Mark playerAt(double var1, double var3) {
      MapProjection var5 = this.projection();
      MapPlayers.Mark var6 = null;
      double var7 = 81.0;

      for (MapPlayers.Mark var10 : this.marks) {
         if (var10.target()) {
            int[] var11 = var5.at(var10.x(), var10.z());
            int[] var12 = this.edge(var11[0], var11[1], this.height - this.panel());
            if (var12 != null) {
               var11 = var12;
            }

            double var13 = Mth.square(var11[0] - var1) + Mth.square(var11[1] - var3);
            if (var13 <= var7) {
               var7 = var13;
               var6 = var10;
            }
         }
      }

      return var6;
   }

   public boolean mouseClicked(double var1, double var3, int var5) {
      if (super.mouseClicked(var1, var3, var5)) {
         return true;
      } else if (!this.onMap(var1, var3)) {
         return false;
      } else if (var5 == 1) {
         int var6 = this.waypointAt(var1, var3);
         if (var6 >= 0) {
            MapTarget.remove(Minecraft.getInstance().level, var6);
         } else {
            if (!this.launchAt(var1, var3)) {
               return false;
            }

            MapTarget.clearLaunch();
         }

         this.updateButtons();
         return true;
      } else if (var5 != 0) {
         return false;
      } else {
         this.pressX = var1;
         this.pressY = var3;
         this.pressing = true;
         this.dragging = false;
         this.grabbed = this.waypointAt(var1, var3);
         this.grabbedLaunch = this.grabbed < 0 && !this.pickingLaunch && this.launchAt(var1, var3);
         return true;
      }
   }

   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      if (super.mouseDragged(var1, var3, var5, var6, var8)) {
         return true;
      } else if (!this.pressing) {
         return false;
      } else if (!this.dragging && Math.hypot(var1 - this.pressX, var3 - this.pressY) < 3.0) {
         return true;
      } else {
         this.dragging = true;
         if (this.grabbed < 0 && !this.grabbedLaunch) {
            viewX = viewX - var6 / scale;
            viewZ = viewZ - var8 / scale;
            return true;
         } else {
            MapProjection var10 = this.projection();
            MapTarget.Place var11 = new MapTarget.Place(var10.worldX(var1), var10.worldZ(Mth.clamp(var3, 22.0, this.height - this.panel() - 1)));
            if (this.grabbedLaunch) {
               MapTarget.setLaunch(Minecraft.getInstance().level, var11);
            } else {
               MapTarget.move(Minecraft.getInstance().level, this.grabbed, var11);
            }

            return true;
         }
      }
   }

   public boolean mouseReleased(double var1, double var3, int var5) {
      boolean var6 = super.mouseReleased(var1, var3, var5);
      boolean var7 = this.pressing && !this.dragging && var5 == 0 && this.onMap(var1, var3);
      boolean var8 = this.grabbed >= 0 || this.grabbedLaunch;
      this.pressing = this.dragging = this.grabbedLaunch = false;
      this.grabbed = -1;
      if (var7 && !var8) {
         if (!this.pickingLaunch && (!this.launchAllowed || !hasControlDown())) {
            if (hasShiftDown()) {
               this.addWaypoint(var1, var3);
            } else {
               this.select(var1, var3);
            }
         } else {
            this.placeLaunch(var1, var3);
         }
      }

      return var7 || var6;
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      if (var5 != 0.0 && this.onMap(var1, var3)) {
         MapProjection var7 = this.projection();
         double var8 = var7.worldX(var1);
         double var10 = var7.worldZ(var3);
         scale = Mth.clamp(scale * Math.pow(1.25, var5), 0.03125, 8.0);
         MapProjection var12 = this.projection();
         viewX = viewX + (var8 - var12.worldX(var1));
         viewZ = viewZ + (var10 - var12.worldZ(var3));
         return true;
      } else {
         return false;
      }
   }

   public boolean keyPressed(int var1, int var2, int var3) {
      if (var1 == 257 || var1 == 335) {
         this.fire();
         return true;
      } else if (var1 == 32) {
         this.centerOnPlayer();
         return true;
      } else if (var1 == 256 && this.pickingLaunch) {
         this.pickingLaunch = false;
         this.updateButtons();
         return true;
      } else {
         return super.keyPressed(var1, var2, var3);
      }
   }

   public void onClose() {
      Minecraft.getInstance().setScreen(this.remote);
   }

   public void removed() {
      if (this.openedNs != 0L && !this.readyLogged) {
         TerrainTiles.Progress var1 = TerrainTiles.progress();
         Inbound.LOG
            .info(
               "Targeting map closed after {} ms with view terrain incomplete: {} of {} tiles ({}), from memory at once {} ({}); {}",
               new Object[]{
                  (System.nanoTime() - this.openedNs) / 1000000L,
                  var1.ready(),
                  var1.visible(),
                  var1.layers(),
                  this.atOpen.ready(),
                  this.atOpen.layers(),
                  TerrainTiles.stats()
               }
            );
      }
   }

   public boolean isPauseScreen() {
      return false;
   }

   private void drawBackground(GuiGraphics var1, int var2, int var3, float var4) {
      Minecraft var5 = Minecraft.getInstance();
      LocalPlayer var6 = var5.player;
      var1.fill(0, 0, this.width, this.height, -16116720);
      if (var6 != null) {
         this.marks = MapPlayers.marks(var5.level, var4);
         MapProjection var7 = this.projection();
         int var8 = this.height - this.panel();
         TerrainTiles.render(var1, var7, 0, 22, this.width, var8);
         this.logReady();
         var1.enableScissor(0, 22, this.width, var8);
         var1.fill(0, 22, this.width, var8, 1208620048);
         var7.drawGrid(var1, this.font, 0, 22, this.width, var8, 811663248, -1067384944);
         Vec3 var9 = var6.getPosition(var4);
         int[] var10 = var7.at(var9);
         Optional<MapTarget.Place> var11 = this.launchSite();
         int[] var12 = var11.<int[]>map(var1x -> var7.at(var1x.x(), var1x.z())).orElse(var10);
         int[] var13 = this.launchFrom().isPresent() ? var12 : var10;
         Loadout var14 = this.remote.loadout();
         Optional var15 = this.selectedPlayer();
         int[] var16 = null;
         if (var15.isPresent()) {
            for (MapPlayers.Mark var18 : this.marks) {
               if (var18.target() && var18.name().equalsIgnoreCase((String)var15.get())) {
                  var16 = var7.at(var18.x(), var18.z());
               }
            }
         } else {
            var16 = this.selected().map(var1x -> var7.at(var1x.x(), var1x.z())).orElse((int[])null);
         }

         List var30 = route();
         boolean var31 = this.routed() && !var30.isEmpty();
         if (var16 != null && !var31) {
            HudDraw.dashed(var1, var13[0], var13[1], var16[0], var16[1], 1, -788529153);
         }

         if (!var30.isEmpty()) {
            this.drawRoute(var1, var7, var13, var16, var30, var2, var3);
         }

         if (var16 != null && var14.spread() > 0) {
            float var19 = (float)(var14.spread() * scale);
            HudDraw.disc(var1, var16[0], var16[1], var19, 956248096);
            HudDraw.ring(var1, var16[0], var16[1], var19, 2, -251703232);
            MutableComponent var20 = Component.translatable("inbound.map.spread", new Object[]{var14.spread()});
            if (var19 > 14.0F) {
               this.label(var1, var20, var16[0], Math.round(var16[1] - var19) - 11, -251703232);
            }
         }

         for (ClientFlights.Tracked var34 : ClientFlights.all()) {
            if (var34.phase() != FlightPhase.READY) {
               int[] var21 = var7.at(var34.position(var4));
               MutableComponent var22 = Component.translatable("inbound.hud.number", new Object[]{var34.number});
               int[] var23 = this.edge(var21[0], var21[1], var8);
               if (var23 == null) {
                  Vec3 var24 = var34.velocity();
                  HudDraw.heading(var1, var21[0], var21[1], (float)Math.toDegrees(Math.atan2(-var24.x, var24.z)), -12224);
                  this.label(var1, var22, var21[0], var21[1] - 17, -12224);
               } else {
                  this.edgeMark(var1, var23, var21, var8, var22, -12224);
               }
            }
         }

         MapPlayers.Mark var33 = this.onMap(var2, var3) ? this.playerAt(var2, var3) : null;

         for (MapPlayers.Mark var37 : this.marks) {
            int[] var39 = var7.at(var37.x(), var37.z());
            MutableComponent var41 = var37.kind() == Sightings.Kind.AIRCRAFT && var37.name().isBlank()
               ? Component.translatable("inbound.target.aircraft")
               : Component.literal(var37.name());
            MutableComponent var42 = var37.age() > 0 ? Component.translatable("inbound.map.last_seen", new Object[]{var41, var37.age()}) : var41;
            boolean var25 = var37.target() && var15.isPresent() && var37.name().equalsIgnoreCase((String)var15.get());
            int var26 = var25 ? -53200 : markColor(var37);
            int[] var27 = this.edge(var39[0], var39[1], var8);
            int[] var28 = var27 == null ? var39 : var27;
            if (var27 == null) {
               int var29 = var37.kind() == Sightings.Kind.PROJECTILE ? 2 : 3;
               var1.fill(var39[0] - var29 - 1, var39[1] - var29 - 1, var39[0] + var29 + 2, var39[1] + var29 + 2, -1342177280);
               var1.fill(var39[0] - var29, var39[1] - var29, var39[0] + var29 + 1, var39[1] + var29 + 1, var26);
               this.label(var1, var42, var39[0], var39[1] + 7, var26);
            } else {
               this.edgeMark(var1, var27, var39, var8, var42, var26);
            }

            if (var25) {
               reticle(var1, var28[0], var28[1], 9, -53200);
            } else if (var37 == var33) {
               HudDraw.ring(var1, var28[0], var28[1], 8.0F, 1, -1);
            }
         }

         if (var15.isEmpty() && var16 != null) {
            crosshair(var1, var16[0], var16[1]);
         }

         if (var11.isPresent()) {
            MutableComponent var36 = Component.translatable("inbound.map.launch.label");
            int var38 = this.launchFrom().isPresent() ? -4161281 : -2134867713;
            int[] var40 = this.edge(var12[0], var12[1], var8);
            if (var40 == null) {
               launchMark(var1, var12[0], var12[1], var38);
               this.label(var1, var36, var12[0], var12[1] + 10, var38);
               if (this.grabbedLaunch || this.onMap(var2, var3) && this.grabbed < 0 && this.launchAt(var2, var3)) {
                  HudDraw.ring(var1, var12[0] + 0.5F, var12[1] + 0.5F, 10.0F, 1, -1);
               }
            } else {
               this.edgeMark(var1, var40, var12, var8, var36, var38);
            }
         }

         if (this.pickingLaunch && this.onMap(var2, var3)) {
            launchMark(var1, var2, var3, -1866432257);
         }

         HudDraw.heading(var1, var10[0], var10[1], var6.getViewYRot(var4), -1);
         this.label(var1, Component.translatable("inbound.map.you"), var10[0], var10[1] + 10, -1);
         var1.disableScissor();
      }
   }

   private void logReady() {
      TerrainTiles.Progress var1 = TerrainTiles.progress();
      if (var1.visible() != 0) {
         if (this.openedNs == 0L) {
            this.openedNs = System.nanoTime();
            this.atOpen = var1;
         }

         if (!this.readyLogged && var1.done()) {
            this.readyLogged = true;
            Inbound.LOG
               .info(
                  "Targeting map: view terrain ready in {} ms — tiles {}, from memory at once {} ({}); {}",
                  new Object[]{(System.nanoTime() - this.openedNs) / 1000000L, var1.visible(), this.atOpen.ready(), this.atOpen.layers(), TerrainTiles.stats()}
               );
         }
      }
   }

   private void drawRoute(GuiGraphics var1, MapProjection var2, int[] var3, @Nullable int[] var4, List<MapTarget.Place> var5, int var6, int var7) {
      int var8 = !this.routed() ? -7296872 : (this.routeLength().map(var1x -> var1x <= this.reach()).orElse(true) ? -8585332 : -53200);
      int[] var9 = var3;
      int[][] var10 = new int[var5.size()][];

      for (int var11 = 0; var11 < var5.size(); var11++) {
         var10[var11] = var2.at(((MapTarget.Place)var5.get(var11)).x(), ((MapTarget.Place)var5.get(var11)).z());
         HudDraw.haloLine(var1, var9[0], var9[1], var10[var11][0], var10[var11][1], 2, var8);
         var9 = var10[var11];
      }

      if (var4 != null) {
         HudDraw.haloLine(var1, var9[0], var9[1], var4[0], var4[1], 2, var8);
      }

      int var14 = this.grabbed >= 0 ? this.grabbed : (this.onMap(var6, var7) ? this.waypointAt(var6, var7) : -1);

      for (int var12 = 0; var12 < var5.size(); var12++) {
         HudDraw.disc(var1, var10[var12][0] + 0.5F, var10[var12][1] + 0.5F, 7.0F, -1342177280);
         HudDraw.disc(var1, var10[var12][0] + 0.5F, var10[var12][1] + 0.5F, 6.0F, var8);
         MutableComponent var13 = Component.literal(Integer.toString(var12 + 1));
         var1.drawString(this.font, var13, var10[var12][0] - this.font.width(var13) / 2 + 1, var10[var12][1] - 3, -16777216, false);
         if (var12 == var14) {
            HudDraw.ring(var1, var10[var12][0] + 0.5F, var10[var12][1] + 0.5F, 9.0F, 1, -1);
         }
      }
   }

   private static void launchMark(GuiGraphics var0, int var1, int var2, int var3) {
      diamond(var0, var1, var2, 7, -1342177280);
      diamond(var0, var1, var2, 5, var3);
   }

   private static void diamond(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      for (int var5 = -var3; var5 <= var3; var5++) {
         int var6 = var3 - Math.abs(var5);
         var0.fill(var1 - var6, var2 + var5, var1 + var6 + 1, var2 + var5 + 1, var4);
      }
   }

   private static void reticle(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      HudDraw.ring(var0, var1, var2, var3, 2, var4);
      var0.fill(var1 - 1, var2 - 1, var1 + 2, var2 + 2, -1342177280);
      var0.fill(var1, var2, var1 + 1, var2 + 1, var4);
   }

   private static void crosshair(GuiGraphics var0, int var1, int var2) {
      HudDraw.haloLine(var0, var1 - 11, var2 + 0.5F, var1 - 3, var2 + 0.5F, 2, -53200);
      HudDraw.haloLine(var0, var1 + 4, var2 + 0.5F, var1 + 12, var2 + 0.5F, 2, -53200);
      HudDraw.haloLine(var0, var1 + 0.5F, var2 - 11, var1 + 0.5F, var2 - 3, 2, -53200);
      HudDraw.haloLine(var0, var1 + 0.5F, var2 + 4, var1 + 0.5F, var2 + 12, 2, -53200);
      HudDraw.box(var0, var1, var2, 5, -1342177280);
      HudDraw.box(var0, var1, var2, 4, -53200);
   }

   private void edgeMark(GuiGraphics var1, int[] var2, int[] var3, int var4, Component var5, int var6) {
      int var7 = this.width / 2;
      int var8 = (22 + var4) / 2;
      HudDraw.heading(var1, var2[0], var2[1], (float)Math.toDegrees(Math.atan2(-(var3[0] - var7), var3[1] - var8)), var6);
      this.label(var1, var5, var2[0], var2[1] + (var2[1] < var8 ? 10 : -18), var6);
   }

   @Nullable
   private int[] edge(int var1, int var2, int var3) {
      byte var4 = 12;
      if (var1 >= var4 && var1 <= this.width - var4 && var2 >= 22 + var4 && var2 <= var3 - var4) {
         return null;
      } else {
         double var5 = this.width / 2.0;
         double var7 = (22 + var3) / 2.0;
         double var9 = var1 - var5;
         double var11 = var2 - var7;
         double var13 = Math.min(
            var9 == 0.0 ? Double.MAX_VALUE : (var5 - var4) / Math.abs(var9), var11 == 0.0 ? Double.MAX_VALUE : (var7 - 22.0 - var4) / Math.abs(var11)
         );
         return new int[]{(int)Math.round(var5 + var9 * var13), (int)Math.round(var7 + var11 * var13)};
      }
   }

   public void render(GuiGraphics var1, int var2, int var3, float var4) {
      this.updateButtons();
      this.drawBackground(var1, var2, var3, var4);
      super.render(var1, var2, var3, var4);
      Minecraft var5 = Minecraft.getInstance();
      LocalPlayer var6 = var5.player;
      if (var6 != null) {
         var1.fill(0, 0, this.width, 22, -805306368);
         var1.fill(0, this.height - this.panel(), this.width, this.height, -805306368);
         Loadout var7 = this.remote.loadout();
         MutableComponent var8 = var7.count() <= 1 && var7.spread() <= 0
            ? Component.translatable("inbound.hud.loadout", new Object[]{var7.weapon().displayName()})
            : Component.translatable("inbound.hud.loadout.salvo", new Object[]{var7.weapon().displayName(), var7.count(), var7.spread()});
         MutableComponent var9 = this.title.copy().withStyle(ChatFormatting.BOLD);
         var1.drawString(this.font, var9, 8, 7, -16320);
         var1.drawString(this.font, var8.copy().withStyle(ChatFormatting.GOLD), 8 + this.font.width(var9) + 12, 7, -1);
         if (this.onMap(var2, var3)) {
            MapProjection var10 = this.projection();
            Component var11 = place(var10.worldX(var2), var10.worldZ(var3), var6.position());
            var1.drawString(this.font, var11, this.width - this.font.width(var11) - 8, 7, -2559776);
         }

         var1.drawCenteredString(
            this.font, this.targetLine(var6.position()), this.width / 2, this.height - this.panel() + 5, this.canFire() ? -40880 : -7296872
         );
         this.routeLine(var1);
         if (this.launchAllowed && !ceiling()) {
            this.launchLine(var1);
         }

         String var12 = ceiling() ? "inbound.map.no_ceiling" : (!TerrainTiles.farTerrain() ? "inbound.map.near_only" : TerrainTiles.farPendingNote());
         if (var12 != null) {
            var1.drawString(this.font, Component.translatable(var12).withStyle(ChatFormatting.ITALIC), 8, 28, -7296872);
         }
      }
   }

   private static int markColor(MapPlayers.Mark var0) {
      int var1;
      if (var0.friendly()) {
         var1 = -10420352;
      } else {
         switch (var0.kind()) {
            case PLAYER:
               var1 = -11477761;
               break;
            case AIRCRAFT:
               var1 = -12224;
               break;
            case PROJECTILE:
            case OTHER:
               var1 = -40896;
               break;
            default:
               throw new IncompatibleClassChangeError();
         }
      }

      return var0.age() > 0 ? var1 & 16777215 | -1610612736 : var1;
   }

   private Component targetLine(Vec3 var1) {
      Optional var2 = this.selectedPlayer();
      if (var2.isPresent()) {
         for (MapPlayers.Mark var4 : this.marks) {
            if (var4.target() && var4.name().equalsIgnoreCase((String)var2.get())) {
               return Component.translatable("inbound.map.selected_player", new Object[]{var4.name(), place(var4.x(), var4.z(), var1)});
            }
         }

         return Component.translatable("inbound.map.selected_player_away", new Object[]{var2.get()});
      } else {
         Optional var3 = this.selected();
         return var3.isPresent()
            ? Component.translatable("inbound.map.selected", new Object[]{place(((MapTarget.Place)var3.get()).x(), ((MapTarget.Place)var3.get()).z(), var1)})
            : Component.translatable("inbound.map.hint");
      }
   }

   private void routeLine(GuiGraphics var1) {
      int var2 = route().size();
      MutableComponent var3;
      int var4;
      if (!this.routed()) {
         var3 = var2 == 0
            ? Component.translatable("inbound.map.route.weapon", new Object[]{this.remote.loadout().weapon().displayName()})
            : Component.translatable("inbound.map.route.unused", new Object[]{this.remote.loadout().weapon().displayName()});
         var4 = -7296872;
      } else if (var2 == 0) {
         var3 = Component.translatable("inbound.map.route.hint", new Object[]{5});
         var4 = -7296872;
      } else {
         Optional var5 = this.routeLength();
         if (var5.isEmpty()) {
            var3 = Component.translatable("inbound.map.route.no_target", new Object[]{var2, 5});
            var4 = -8585332;
         } else if ((Double)var5.get() > this.reach()) {
            var3 = Component.translatable("inbound.map.route.too_long", new Object[]{distance((Double)var5.get()), distance(this.reach())});
            var4 = -53200;
         } else {
            int var6 = (int)Math.round((Double)var5.get() / this.remote.loadout().weapon().spec().airframe().cruiseSpeed() / 20.0);
            var3 = Component.translatable(
               "inbound.map.route", new Object[]{var2, 5, distance((Double)var5.get()), String.format(Locale.ROOT, "%d:%02d", var6 / 60, var6 % 60)}
            );
            var4 = -8585332;
         }
      }

      var1.drawCenteredString(this.font, var3, this.width / 2, this.height - this.panel() + 17, var4);
   }

   private void launchLine(GuiGraphics var1) {
      Optional var2 = this.launchSite();
      Object var3;
      if (this.remote.linked() > 0) {
         var3 = Component.translatable("inbound.map.launch.linked", new Object[]{this.remote.linked()});
      } else if (this.pickingLaunch) {
         var3 = Component.translatable("inbound.map.launch.picking_hint");
      } else if (var2.isEmpty()) {
         var3 = Component.translatable("inbound.map.launch.hint");
      } else {
         MutableComponent var4 = Component.translatable(
            "inbound.map.launch.at", new Object[]{Mth.floor(((MapTarget.Place)var2.get()).x()), Mth.floor(((MapTarget.Place)var2.get()).z())}
         );
         Component var5 = this.launchEffect(var4);
         Optional var6 = this.aimPoint();
         if (var6.isPresent()) {
            double var7 = ((Vec3)var6.get()).x - ((MapTarget.Place)var2.get()).x();
            double var9 = ((Vec3)var6.get()).z - ((MapTarget.Place)var2.get()).z();
            var5 = this.launchEffect(Component.translatable("inbound.map.launch.at_target", new Object[]{var4, distance(Math.sqrt(var7 * var7 + var9 * var9))}));
         }

         var3 = this.fit(var5, this.launchEffect(var4), var4);
      }

      int var11 = !this.launchFrom().isPresent() && !this.pickingLaunch ? -7296872 : -4161281;
      var1.drawCenteredString(this.font, (Component)var3, this.width / 2, this.height - this.panel() + 29, var11);
   }

   private Component launchEffect(Component var1) {
      Component var2 = this.remote.loadout().weapon().displayName();

      return switch (this.remote.loadout().weapon().spec().launch()) {
         case ICBM -> Component.translatable("inbound.map.launch.unused", new Object[]{var1, var2});
         case BOMBER -> Component.translatable("inbound.map.launch.approach", new Object[]{var1, var2});
         case GUIDED, ROCKET, LOITER -> Component.translatable("inbound.map.launch.set", new Object[]{var1});
      };
   }

   private Component fit(Component... var1) {
      for (Component var5 : var1) {
         if (this.font.width(var5) <= this.width - 16) {
            return var5;
         }
      }

      return var1[var1.length - 1];
   }

   private static Component place(double var0, double var2, Vec3 var4) {
      double var5 = var0 - var4.x;
      double var7 = var2 - var4.z;
      int var9 = Math.floorMod(Math.round((float)Math.toDegrees(Math.atan2(var5, -var7))), 360);
      return Component.translatable(
         "inbound.map.place", new Object[]{Mth.floor(var0), Mth.floor(var2), distance(Math.sqrt(var5 * var5 + var7 * var7)), var9}
      );
   }

   private static Component distance(double var0) {
      return var0 >= 1000.0
         ? Component.translatable("inbound.map.km", new Object[]{String.format(Locale.ROOT, "%.2f", var0 / 1000.0)})
         : Component.translatable("inbound.map.m", new Object[]{String.format(Locale.ROOT, "%.0f", var0)});
   }

   private void label(GuiGraphics var1, Component var2, int var3, int var4, int var5) {
      var1.drawString(this.font, var2, var3 - this.font.width(var2) / 2, var4, var5);
   }
}
