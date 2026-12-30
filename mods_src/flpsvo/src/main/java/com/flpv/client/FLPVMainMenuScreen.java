package com.flpv.client;

import com.flpv.FLPVSoundEvents;
import com.flpv.client.gui.menu.FLPVMenusDesign;
import com.flpv.client.gui.menu.FLPVTitleBaseScreen;
import com.flpv.client.gui.menu.FLPVTopBar;
import com.flpv.client.kpk.ClientEvents;
import com.flpv.client.map.FLPVVehicleMapManager;
import com.flpv.client.org.OrgTags;
import com.flpv.client.ui.FLPVFont;
import com.flpv.client.ui.FLPVMapPlayerMarker;
import com.flpv.data.AirstrikeTrack;
import com.flpv.data.AirstrikeTrajectory;
import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVSettings;
import com.flpv.data.FLPVSquadMember;
import com.flpv.data.FLPVSquadSnapshot;
import com.flpv.data.FLPVSquadSummary;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.data.MapLine;
import com.flpv.data.MapLinePoint;
import com.flpv.data.MapMarker;
import com.flpv.data.MapMarkerType;
import com.flpv.data.MarkerTtl;
import com.flpv.data.SupplyPoint;
import com.flpv.knock.FLPVKnockState;
import com.flpv.network.ElementDeleteRequestPacket;
import com.flpv.network.FLPVAirstrikeRequestPacket;
import com.flpv.network.FLPVMapSyncStatusPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.KitCountsRequestPacket;
import com.flpv.network.LeaderInfo;
import com.flpv.network.LineCreateRequestPacket;
import com.flpv.network.MarkerCreateRequestPacket;
import com.flpv.network.SpawnRequestPacket;
import com.flpv.network.SquadActionRequestPacket;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class FLPVMainMenuScreen extends FLPVTitleBaseScreen {
   private static final ResourceLocation FLAG_RED = new ResourceLocation("flpv", "textures/gui/hud/flag_red.png");
   private static final ResourceLocation FLAG_BLUE = new ResourceLocation("flpv", "textures/gui/hud/flag_blue.png");
   public static final ResourceLocation ICON_HEARTBEAT = new ResourceLocation("flpv", "textures/gui/map/heartbeat.png");
   public static final ResourceLocation DEFAULT_CLASS_ICON = new ResourceLocation("flpv", "textures/gui/icons/ic5.png");
   private final List<FLPVMainMenuScreen.SpawnSelection> spawns = new ArrayList<>();
   private final List<FLPVMainMenuScreen.ClickTarget> clickTargets = new ArrayList<>();
   private FLPVMainMenuScreen.SpawnSelection selectedSpawn = FLPVMainMenuScreen.SpawnSelection.base("ГЛАВНАЯ БАЗА");
   private String squadNameInput = "";
   private boolean squadNameFocused = false;
   private boolean kickMode = false;
   private boolean transferMode = false;
   private boolean renameMode = false;
   private String renameInput = "";
   private boolean renameFocused = false;
   private String selectedSquadMember = null;
   private int spawnScrollIndex = 0;
   private int panel2X = 0;
   private int panel2Y = 0;
   private int panel2W = 0;
   private int panel2H = 0;
   private boolean showMapContextMenu = false;
   private boolean dangerSubmenuOpen = false;
   private boolean squadSubmenuOpen = false;
   private int mapContextX = 0;
   private int mapContextY = 0;
   private double mapContextWorldX = 0.0;
   private double mapContextWorldZ = 0.0;
   private boolean showDangerInput = false;
   private String dangerInputText = "";
   private boolean drawingArrowMode = false;
   private final List<MapLinePoint> pendingArrowPoints = new ArrayList<>();
   private boolean airstrikeMode = false;
   private boolean airstrikePlaced = false;
   private double airstrikeWorldX = 0.0;
   private double airstrikeWorldZ = 0.0;
   private float airstrikeRadius = 24.0F;
   private MapMarker hoveredMarkerRef = null;
   private FLPVVehicleMapManager.VehicleMapEntry hoveredVehicleRef = null;
   private MapLine hoveredLineRef = null;
   private MapMarker contextMenuMarkerRef = null;
   private MapLine contextMenuLineRef = null;
   private boolean showLeaderLeaveWarning = false;
   private long screenOpenTime = 0L;
   private float leaderLeaveWarningAlpha = 0.0F;
   private float dangerInputAlpha = 0.0F;
   private final Map<String, Float> buttonHovers = new HashMap<>();
   private static final int MAP_PAD = 28;
   private double mapZoom = 1.0;
   private double targetZoom = 1.0;
   private double mapPanX = 0.0;
   private double targetPanX = 0.0;
   private double mapPanY = 0.0;
   private double targetPanY = 0.0;
   private boolean mapDragging = false;
   private int lastDragMouseX = 0;
   private int lastDragMouseY = 0;
   private int mapBoxX = 968;
   private int mapBoxY = 118;
   private int mapBoxW = 912;
   private int mapBoxH = 926;
   private boolean mapPlayerCenterPending = true;
   private static final int CLIP_INSIDE = 0;
   private static final int CLIP_LEFT = 1;
   private static final int CLIP_RIGHT = 2;
   private static final int CLIP_BOTTOM = 4;
   private static final int CLIP_TOP = 8;

   private void playMapClickSound() {
      if (this.minecraft != null) {
         this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)FLPVSoundEvents.MAPCLICK.get(), 1.0F, 1.0F));
      }
   }

   private void playSelectSound() {
      if (this.minecraft != null) {
         this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI((SoundEvent)FLPVSoundEvents.SELECT.get(), 1.0F, 1.0F));
      }
   }

   private float getHover(String var1, boolean var2) {
      float var3 = this.buttonHovers.getOrDefault(var1, 0.0F);
      var3 = Mth.lerp(0.2F, var3, var2 ? 1.0F : 0.0F);
      this.buttonHovers.put(var1, var3);
      return var3;
   }

   public FLPVMainMenuScreen() {
      super(Component.literal("FrontPole Main"), FLPVTopBar.NavTab.PLAY);
   }

   public static void openPendingIfNeeded() {
      Minecraft var0 = Minecraft.getInstance();
      if (FLPVClientData.authenticated) {
         if (FLPVClientData.getGameState() != 3) {
            if (var0.player != null && var0.level != null) {
               if (!FLPVClientData.isKnocked(var0.player.getUUID()) && !FLPVKnockState.isKnocked(var0.player.getUUID())) {
                  boolean var1 = var0.player.hasPermissions(2) || var0.player.isCreative();
                  if (!var1) {
                     FLPVTeam var2 = FLPVClientData.team();
                     if (var2.isPlayable()) {
                        if (!FLPVClientData.consumeMainMenuOpenRequest()) {
                           if (FLPVClientData.awaitingDeployAfterDeath && var0.player.isSpectator() && var0.screen == null) {
                              var0.setScreen(new FLPVMainMenuScreen());
                           }
                        } else {
                           if (var0.screen == null || !(var0.screen instanceof FLPVMainMenuScreen)) {
                              var0.setScreen(new FLPVMainMenuScreen());
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @Override
   public void init() {
      super.init();
      this.screenOpenTime = System.currentTimeMillis();
      FLPVClientData.showAutobalanceNotice = false;
      FLPVNetwork.CHANNEL.sendToServer(new KitCountsRequestPacket());
      if (FLPVClientData.serverMapState() == 0 && FLPVClientData.mapSyncPercent() < 0) {
         FLPVNetwork.CHANNEL.sendToServer(new FLPVMapSyncStatusPacket(false));
      }

      this.refreshSpawnList();
      this.applyAutoMapFit();
   }

   private void refreshSpawnList() {
      this.spawns.clear();
      this.spawns.add(FLPVMainMenuScreen.SpawnSelection.base("ГЛАВНАЯ БАЗА"));

      for (CapturePoint var2 : FLPVClientData.points()) {
         if (OrgTags.ownPmc() == null && var2.owner() == (FLPVClientData.localTeam() == FLPVTeam.RED ? CapturePoint.Owner.RED : CapturePoint.Owner.BLUE)) {
            boolean var3 = false;
            double var4 = var2.x();
            double var6 = var2.z();
            double var8 = var2.radius();

            for (FLPVClientData.PlacedStructure var11 : FLPVClientData.placedStructures()) {
               if (var11.structureOrdinal() == FLPVStructures.RADIO.ordinal() && var11.complete()) {
                  double var12 = var4 - var11.x();
                  double var14 = var6 - var11.z();
                  if (var12 * var12 + var14 * var14 <= var8 * var8) {
                     var3 = true;
                     break;
                  }
               }
            }

            if (var3) {
               this.spawns.add(FLPVMainMenuScreen.SpawnSelection.point(var2.letter(), "ТОЧКА " + Character.toUpperCase(var2.letter()) + " (150 MS)"));
            }
         }
      }

      String var16 = FLPVClientData.getOwnSquadLeaderName();
      if (var16 != null && !var16.isBlank()) {
         Minecraft var17 = Minecraft.getInstance();
         boolean var18 = var17.player != null && var17.player.getGameProfile().getName().equalsIgnoreCase(var16);
         if (!var18) {
            boolean var19 = false;
            if (var17.level != null) {
               for (Player var22 : var17.level.players()) {
                  if (var22.getGameProfile().getName().equalsIgnoreCase(var16)) {
                     if (var22.isAlive()
                        && !var22.isDeadOrDying()
                        && var22.getHealth() > 0.0F
                        && !FLPVKnockState.isKnocked(var22.getUUID())
                        && !FLPVClientData.isKnocked(var22.getUUID())) {
                        var19 = true;
                     }
                     break;
                  }
               }
            }

            if (!var19) {
               for (LeaderInfo var23 : FLPVClientData.squadLeaders()) {
                  if (var23.name().equalsIgnoreCase(var16) && var23.alive() && !FLPVClientData.isKnocked(var23.uuid())) {
                     var19 = true;
                     break;
                  }
               }
            }

            if (!var19) {
               for (LeaderInfo var24 : FLPVClientData.teammates()) {
                  if (var24.name().equalsIgnoreCase(var16) && var24.alive() && !FLPVClientData.isKnocked(var24.uuid())) {
                     var19 = true;
                     break;
                  }
               }
            }

            if (var19) {
               this.spawns.add(FLPVMainMenuScreen.SpawnSelection.leader("ЛИДЕР ОТРЯДА (" + var16 + ")"));
            }
         }
      }
   }

   public void onClose() {
      FLPVNetwork.CHANNEL.sendToServer(new KitCountsRequestPacket(false));
      super.onClose();
   }

   private void applyAutoMapFit() {
      this.mapZoom = 1.0;
      this.targetZoom = 1.0;
      this.mapPanX = 0.0;
      this.targetPanX = 0.0;
      this.mapPanY = 0.0;
      this.targetPanY = 0.0;
   }

   private int innerMapX() {
      return this.mapBoxX + 28;
   }

   private int innerMapY() {
      return this.mapBoxY + 28;
   }

   private int innerMapW() {
      return Math.max(0, this.mapBoxW - 56);
   }

   private int innerMapH() {
      return Math.max(0, this.mapBoxH - 56);
   }

   @Override
   protected void renderMenuContent(GuiGraphics var1, int var2, int var3, int var4, int var5, float var6) {
      this.clickTargets.clear();
      PoseStack var7 = var1.pose();
      float var8 = Math.min(1.0F, (float)(System.currentTimeMillis() - this.screenOpenTime) / 200.0F);
      float var9 = 1.0F - (float)Math.pow(1.0F - var8, 3.0);
      float var10 = 0.97F + 0.03F * var9;
      int var11 = var2 / 2;
      int var12 = var3 / 2;
      var7.pushPose();
      var7.translate(var11, var12, 0.0F);
      var7.scale(var10, var10, 1.0F);
      var7.translate(-var11, -var12, 0.0F);
      this.mapZoom = Mth.lerp(0.22, this.mapZoom, this.targetZoom);
      this.mapPanX = Mth.lerp(0.22, this.mapPanX, this.targetPanX);
      this.mapPanY = Mth.lerp(0.22, this.mapPanY, this.targetPanY);
      RenderSystem.enableBlend();
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      short var13 = 1920;
      short var14 = 1080;
      float var15 = (float)var2 / var13;
      float var16 = (float)var3 / var14;
      float var17 = Math.max(var15, var16);
      int var18 = Math.round(var13 * var17);
      int var19 = Math.round(var14 * var17);
      int var20 = (var2 - var18) / 2;
      int var21 = (var3 - var19) / 2;
      var1.blit(FLPVMenusDesign.TEX_FON_12, var20, var21, var18, var19, 0.0F, 0.0F, var13, var14, var13, var14);
      var1.fill(0, 0, var2, var3, 1140850688);
      RenderSystem.disableBlend();
      byte var22 = 118;
      int var23 = var3 - var22 - 36;
      byte var24 = 40;
      short var25 = 440;
      int var26 = var24 + var25 + 24;
      short var27 = 440;
      int var28 = var26 + var27 + 24;
      int var29 = var2 - var28 - 40;
      this.mapBoxX = var28;
      this.mapBoxY = var22;
      this.mapBoxW = var29;
      this.mapBoxH = var23;
      FLPVSquadSnapshot var30 = FLPVClientData.squad();
      boolean var31 = var30 != null && var30.hasSquad();
      this.renderLeftColumn(var1, var24, var22, var25, var23, var4, var5, var31, var30);
      this.renderCenterColumn(var1, var26, var22, var27, var23, var4, var5, var31, var30);
      this.renderInteractiveMapColumn(var1, var28, var22, var29, var23, var4, var5, var6);
      this.leaderLeaveWarningAlpha = Mth.lerp(0.2F, this.leaderLeaveWarningAlpha, this.showLeaderLeaveWarning ? 1.0F : 0.0F);
      this.dangerInputAlpha = Mth.lerp(0.2F, this.dangerInputAlpha, this.showDangerInput ? 1.0F : 0.0F);
      if (this.leaderLeaveWarningAlpha > 0.01F) {
         float var32 = this.leaderLeaveWarningAlpha;
         short var33 = 500;
         short var34 = 160;
         int var35 = var2 / 2 - var33 / 2;
         int var36 = var3 / 2 - var34 / 2;
         int var37 = (int)(170.0F * var32) << 24 & 0xFF000000;
         var1.fill(0, 0, var2, var3, var37);
         var7.pushPose();
         var7.translate(var2 / 2.0F, var3 / 2.0F, 0.0F);
         var7.scale(0.9F + 0.1F * var32, 0.9F + 0.1F * var32, 1.0F);
         var7.translate(-var2 / 2.0F, -var3 / 2.0F, 0.0F);
         int var38 = (int)(255.0F * var32) << 24 | 920330;
         var1.fill(var35, var36, var35 + var33, var36 + var34, var38);
         int var39 = -2307672;
         int var40 = (int)(255.0F * var32) << 24 | var39 & 16777215;
         FLPVMenusDesign.drawOutline(var1, var35, var36, var33, var34, 2, var40);
         FLPVFont var41 = FLPVFont.get(18.0F);
         FLPVFont var42 = FLPVFont.get(16.0F);
         String var43 = "ЧТОБЫ ПОКИНУТЬ ОТРЯД,";
         String var44 = "СНАЧАЛА НЕОБХОДИМО УДАЛИТЬ ЕГО.";
         int var45 = (int)(255.0F * var32) << 24 | 16777215;
         var41.drawCentered(var7, var43, var2 / 2.0F, var36 + 30, var45);
         var41.drawCentered(var7, var44, var2 / 2.0F, var36 + 52, var45);
         byte var46 = 120;
         byte var47 = 34;
         int var48 = var2 / 2 - var46 / 2;
         int var49 = var36 + var34 - var47 - 18;
         boolean var50 = var4 >= var48 && var4 <= var48 + var46 && var5 >= var49 && var5 <= var49 + var47;
         float var51 = this.getHover("warn_ok", var50);
         int var52 = FLPVTopBar.interpolateColor(-2307672, -2307672, var51);
         int var53 = (int)(255.0F * var32) << 24 | var52 & 16777215;
         int var54 = (int)(255.0F * var32) << 24 | 14469544;
         var1.fill(var48, var49, var48 + var46, var49 + var47, var53);
         FLPVMenusDesign.drawOutline(var1, var48, var49, var46, var47, 1, var54);
         int var55 = (int)(255.0F * var32) << 24 | 16777215;
         var42.drawCentered(var7, "ПОНЯТНО", var2 / 2.0F, var49 + (var47 - var42.getLineHeight()) / 2.0F, var55);
         var7.popPose();
      }

      if (this.dangerInputAlpha > 0.01F) {
         float var66 = this.dangerInputAlpha;
         short var67 = 400;
         short var68 = 160;
         int var69 = var2 / 2 - var67 / 2;
         int var70 = var3 / 2 - var68 / 2;
         int var71 = (int)(170.0F * var66) << 24 & 0xFF000000;
         var1.fill(0, 0, var2, var3, var71);
         var7.pushPose();
         var7.translate(var2 / 2.0F, var3 / 2.0F, 0.0F);
         var7.scale(0.9F + 0.1F * var66, 0.9F + 0.1F * var66, 1.0F);
         var7.translate(-var2 / 2.0F, -var3 / 2.0F, 0.0F);
         int var72 = (int)(255.0F * var66) << 24 | 920330;
         var1.fill(var69, var70, var69 + var67, var70 + var68, var72);
         int var73 = -2307672;
         int var74 = (int)(255.0F * var66) << 24 | var73 & 16777215;
         FLPVMenusDesign.drawOutline(var1, var69, var70, var67, var68, 2, var74);
         FLPVFont var75 = FLPVFont.get(18.0F);
         FLPVFont var76 = FLPVFont.get(16.0F);
         FLPVFont var77 = FLPVFont.get(14.0F);
         int var78 = (int)(255.0F * var66) << 24 | 16777215;
         int var79 = (int)(136.0F * var66) << 24 | 9077374;
         var75.drawCentered(var7, "НОВЫЙ МАРКЕР «ОПАСНОСТЬ»", var2 / 2.0F, var70 + 20, var78);
         int var80 = var70 + 54;
         int var81 = var67 - 80;
         byte var82 = 34;
         int var83 = var69 + 40;
         int var84 = (int)(255.0F * var66) << 24 | 920330;
         int var85 = (int)(255.0F * var66) << 24 | 4011054;
         var1.fill(var83, var80, var83 + var81, var80 + var82, var84);
         FLPVMenusDesign.drawOutline(var1, var83, var80, var81, var82, 1, var85);
         if (this.dangerInputText.isEmpty()) {
            var77.draw(var7, "ВВЕДИТЕ ОПИСАНИЕ...", var83 + 12, var80 + (var82 - var77.getLineHeight()) / 2, var79);
         } else {
            var77.draw(var7, this.dangerInputText, var83 + 12, var80 + (var82 - var77.getLineHeight()) / 2, var78);
            if (System.currentTimeMillis() / 500L % 2L == 0L) {
               int var86 = var83 + 12 + var77.width(this.dangerInputText);
               int var88 = (int)(255.0F * var66) << 24 | 16777215;
               var1.fill(var86, var80 + 8, var86 + 2, var80 + var82 - 8, var88);
            }
         }

         byte var87 = 100;
         byte var89 = 28;
         int var90 = var70 + var68 - var89 - 16;
         int var91 = var69 + 40;
         boolean var56 = var4 >= var91 && var4 <= var91 + var87 && var5 >= var90 && var5 <= var90 + var89;
         float var57 = this.getHover("danger_confirm", var56);
         int var58 = FLPVTopBar.interpolateColor(-2307672, -2307672, var57);
         int var59 = (int)(255.0F * var66) << 24 | var58 & 16777215;
         int var60 = (int)(255.0F * var66) << 24 | 14469544;
         var1.fill(var91, var90, var91 + var87, var90 + var89, var59);
         FLPVMenusDesign.drawOutline(var1, var91, var90, var87, var89, 1, var60);
         var76.drawCentered(var7, "СОЗДАТЬ", var91 + var87 / 2.0F, var90 + (var89 - var76.getLineHeight()) / 2.0F, var78);
         int var61 = var69 + var67 - var87 - 40;
         boolean var62 = var4 >= var61 && var4 <= var61 + var87 && var5 >= var90 && var5 <= var90 + var89;
         float var63 = this.getHover("danger_cancel", var62);
         int var64 = FLPVTopBar.interpolateColor(-15855596, -14670806, var63);
         int var65 = (int)(255.0F * var66) << 24 | var64 & 16777215;
         var1.fill(var61, var90, var61 + var87, var90 + var89, var65);
         FLPVMenusDesign.drawOutline(var1, var61, var90, var87, var89, 1, var85);
         var76.drawCentered(var7, "ОТМЕНА", var61 + var87 / 2.0F, var90 + (var89 - var76.getLineHeight()) / 2.0F, var78);
         var7.popPose();
      }

      var7.popPose();
   }

   private void renderLeftColumn(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7, boolean var8, FLPVSquadSnapshot var9) {
      PoseStack var10 = var1.pose();
      FLPVFont var11 = FLPVFont.get(22.0F);
      FLPVFont var12 = FLPVFont.get(20.0F);
      var1.fill(var2, var3, var2 + var4, var3 + var5, -16382200);
      FLPVMenusDesign.drawOutline(var1, var2, var3, var4, var5, 2, -13620959);
      int var13 = var3 + 16 + var11.getLineHeight() + 5;
      if (!var8) {
         List var14 = var9 != null ? var9.availableSquads() : List.of();
         if (var14.isEmpty()) {
            var11.draw(var10, "ВЫБОР ОТРЯДА", var2 + 20, var3 + 16, -1);
            var1.fill(var2 + 20, var13, var2 + var4 - 20, var13 + 2, -2307672);
            int var15 = var3 + var5 - var13;
            short var16 = 340;
            short var17 = 340;
            int var18 = var2 + (var4 - var16) / 2;
            FLPVFont var19 = FLPVFont.get(22.0F);
            byte var20 = 8;
            int var21 = (var19.getLineHeight() + var20) * 3;
            int var22 = var17 + 32 + var21;
            int var23 = var13 + (var15 - var22) / 2;
            RenderSystem.enableBlend();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            var1.blit(FLPVMenusDesign.TEX_PEOPLE, var18, var23, 0.0F, 0.0F, var16, var17, var16, var17);
            RenderSystem.disableBlend();
            int var25 = var23 + var17 + 32;
            String var26 = "ОТРЯДОВ, К КОТОРЫМ ТЫ МОГ БЫ";
            String var27 = "ПРИСОЕДИНИТЬСЯ, НЕТ. СОЗДАЙ";
            String var28 = "СВОЙ ОТРЯД.";
            var19.drawCentered(var10, var26, var2 + var4 / 2.0F, var25, -1);
            var19.drawCentered(var10, var27, var2 + var4 / 2.0F, var25 + var19.getLineHeight() + var20, -1);
            var19.drawCentered(var10, var28, var2 + var4 / 2.0F, var25 + (var19.getLineHeight() + var20) * 2, -1);
         } else {
            var11.draw(var10, "ВЫБОР ОТРЯДА", var2 + 20, var3 + 16, -1);
            var1.fill(var2 + 20, var13, var2 + var4 - 20, var13 + 2, -2307672);
            int var62 = var13 + 16;
            FLPVFont var64 = FLPVFont.get(16.0F);
            FLPVFont var66 = FLPVFont.get(12.0F);
            FLPVFont var68 = FLPVFont.get(13.0F);

            for (int var70 = 0; var70 < var14.size(); var70++) {
               FLPVSquadSummary var72 = (FLPVSquadSummary)var14.get(var70);
               int var74 = var62 + var70 * 64;
               byte var77 = 58;
               if (var74 + var77 > var3 + var5 - 20) {
                  break;
               }

               boolean var79 = var6 >= var2 + 16 && var6 <= var2 + var4 - 16 && var7 >= var74 && var7 <= var74 + var77;
               var1.fill(var2 + 16, var74, var2 + var4 - 16, var74 + var77, -16118770);
               FLPVMenusDesign.drawOutline(var1, var2 + 16, var74, var4 - 32, var77, 1, var79 ? -2307672 : -13620959);
               int var24 = var2 + 26;
               int var82 = var74 + (var77 - 30) / 2;
               var1.fill(var24, var82, var24 + 30, var82 + 30, -15855596);
               FLPVMenusDesign.drawOutline(var1, var24, var82, 30, 30, 1, -13288636);
               var66.drawCentered(var10, "*", var24 + 15, var82 + 8, -1);
               int var84 = var64.getLineHeight() + var66.getLineHeight() + 2;
               int var86 = var74 + (var77 - var84) / 2;
               var64.draw(var10, FLPVSquadSnapshot.formatSquadName(var70 + 1, var72.customName()), var24 + 40, var86, -1);
               var66.draw(var10, var72.leaderName().toUpperCase(), var24 + 40, var86 + var64.getLineHeight() + 2, -7699842);
               String var88 = var72.closed() ? "ЗАКРЫТЫЙ" : (var72.members() >= var72.maxMembers() ? "ПОЛНЫЙ" : "ОТКРЫТЫЙ");
               int var29 = var72.closed() ? -1096636 : (var72.members() >= var72.maxMembers() ? -7699842 : -15681151);
               var68.drawRight(
                  var10, var88 + " " + var72.members() + "/" + var72.maxMembers(), var2 + var4 - 26, var74 + (var77 - var68.getLineHeight()) / 2.0F, var29
               );
               if (!var72.closed() && var72.members() < var72.maxMembers()) {
                  this.clickTargets
                     .add(
                        new FLPVMainMenuScreen.ClickTarget(
                           var2 + 16,
                           var74,
                           var4 - 32,
                           var77,
                           () -> FLPVNetwork.CHANNEL.sendToServer(new SquadActionRequestPacket(SquadActionRequestPacket.Action.JOIN, var72.leaderName()))
                        )
                     );
               }
            }
         }
      } else {
         var11.draw(var10, "ТВОЙ ОТРЯД", var2 + 20, var3 + 16, -1);
         var1.fill(var2 + 20, var13, var2 + var4 - 20, var13 + 2, -2307672);
         int var59 = var13 + 16;
         byte var63 = 76;
         var1.fill(var2 + 16, var59, var2 + var4 - 16, var59 + var63, -16118770);
         FLPVMenusDesign.drawOutline(var1, var2 + 16, var59, var4 - 32, var63, 1, -13749187);
         int var65 = var2 + 26;
         int var67 = var59 + (var63 - 60) / 2;
         var1.fill(var65, var67, var65 + 60, var67 + 60, -15855596);
         FLPVMenusDesign.drawOutline(var1, var65, var67, 60, 60, 1, -13288636);
         FLPVFont var69 = FLPVFont.get(28.0F);
         var69.drawCentered(var10, "*", var65 + 30, var67 + 14, -1);
         int var71 = 1;
         String var73 = FLPVClientData.getOwnSquadLeaderName();
         if (var73 == null) {
            var73 = "ЛИДЕР";
         }

         if (var9.availableSquads() != null) {
            for (int var75 = 0; var75 < var9.availableSquads().size(); var75++) {
               if (var9.availableSquads().get(var75).leaderName().equals(var73)) {
                  var71 = var75 + 1;
                  break;
               }
            }
         }

         FLPVFont var76 = FLPVFont.get(16.0F);
         FLPVFont var78 = FLPVFont.get(12.0F);
         FLPVFont var80 = FLPVFont.get(13.0F);
         int var81 = var76.getLineHeight() + var78.getLineHeight() + 2;
         int var83 = var59 + (var63 - var81) / 2;
         String var85 = FLPVSquadSnapshot.formatSquadName(var71, var9.customName());
         var76.draw(var10, var85, var65 + 70, var83, -1);
         var78.draw(var10, var9.leaderName().toUpperCase(), var65 + 70, var83 + var76.getLineHeight() + 2, -7699842);
         String var87 = var9.closed() ? "ЗАКРЫТЫЙ" : (var9.members().size() >= var9.maxMembers() ? "ПОЛНЫЙ" : "ОТКРЫТЫЙ");
         int var89 = var9.closed() ? -1096636 : (var9.members().size() >= var9.maxMembers() ? -7699842 : -15681151);
         var80.drawRight(
            var10, var87 + " " + var9.members().size() + "/" + var9.maxMembers(), var2 + var4 - 26, var59 + (var63 - var80.getLineHeight()) / 2.0F, var89
         );
         var59 += var63 + 20;
         var11.draw(var10, "ЛЮДИ В ОТРЯДЕ", var2 + 20, var59, -1);
         int var90 = var59 + var11.getLineHeight() + 5;
         var1.fill(var2 + 20, var90, var2 + var4 - 20, var90 + 2, -2307672);
         var59 = var90 + 16;
         FLPVFont var30 = FLPVFont.get(15.0F);
         FLPVFont var31 = FLPVFont.get(12.0F);
         FLPVFont var32 = FLPVFont.get(12.0F);

         for (int var33 = 0; var33 < var9.members().size(); var33++) {
            FLPVSquadMember var34 = var9.members().get(var33);
            int var35 = var59 + var33 * 72;
            byte var36 = 66;
            if (var35 + var36 > var3 + var5 - 80) {
               break;
            }

            var1.fill(var2 + 16, var35, var2 + var4 - 16, var35 + var36, -16118770);
            boolean var37 = var34.name().equals(this.selectedSquadMember);
            int var38 = !var37 && !var34.local() ? -13620959 : -2307672;
            FLPVMenusDesign.drawOutline(var1, var2 + 16, var35, var4 - 32, var36, 1, var38);
            byte var39 = 36;
            int var40 = var2 + 26;
            int var41 = var35 + (var36 - var39) / 2;
            String var42 = var34.name();
            String var43 = this.getMemberRoleLabel(var34);
            int var44 = this.isCategoryRole(var43) ? -2307672 : -1;
            int var45 = -1;
            if (var34.leader()) {
               boolean var46 = FLPVClientData.isTeamLeaderByName(var42);
               var44 = var46 ? -11520 : -14498466;
               var45 = var46 ? -11520 : -14498466;
            }

            PlayerInfo var97 = Minecraft.getInstance().getConnection() != null ? Minecraft.getInstance().getConnection().getPlayerInfo(var42) : null;
            ResourceLocation var47 = var97 != null ? var97.getSkinLocation() : DefaultPlayerSkin.getDefaultSkin();
            PlayerFaceRenderer.draw(var1, var47, var40, var41, var39);
            FLPVMenusDesign.drawOutline(var1, var40, var41, var39, var39, 1, var37 ? -2307672 : -13620959);
            int var48 = var40 + var39 + 12;
            int var49 = var30.getLineHeight() + var31.getLineHeight() + 2;
            int var50 = var35 + (var36 - var49) / 2;
            var31.draw(var10, var42, var48, var50, var45);
            ResourceLocation var51 = getRoleIcon(var43);
            byte var52 = 20;
            int var53 = var50 + var31.getLineHeight() + 3;
            if (var51 != null) {
               RenderSystem.enableBlend();
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
               var1.blit(var51, var48, var53 - 2, 0.0F, 0.0F, var52, var52, var52, var52);
               var30.draw(var10, var43, var48 + var52 + 6, var53, var44);
            } else {
               var30.draw(var10, var43, var48, var53, var44);
            }

            if (!this.kickMode && !this.transferMode) {
               String var54 = var34.leader() ? "СОЗДАТЕЛЬ" : "УЧАСТНИК";
               String var55 = "ОТРЯДА";
               int var56 = var2 + var4 - 24;
               int var57 = var32.getLineHeight() * 2 + 2;
               int var58 = var35 + (var36 - var57) / 2;
               var32.drawRight(var10, var54, var56, var58, -7699842);
               var32.drawRight(var10, var55, var56, var58 + var32.getLineHeight() + 2, -7699842);
            }

            if (var9.localLeader() && !var34.local()) {
               if (this.kickMode) {
                  int var98 = var2 + var4 - 106;
                  byte var100 = 86;
                  byte var102 = 28;
                  int var104 = var35 + (var36 - var102) / 2;
                  boolean var106 = var6 >= var98 && var6 <= var98 + var100 && var7 >= var104 && var7 <= var104 + var102;
                  var1.fill(var98, var104, var98 + var100, var104 + var102, var106 ? -1096636 : -2349530);
                  FLPVMenusDesign.drawOutline(var1, var98, var104, var100, var102, 1, -219739);
                  var31.drawCentered(var10, "ВЫГНАТЬ", var98 + var100 / 2.0F, var104 + (var102 - var31.getLineHeight()) / 2.0F, -1);
                  this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var98, var104, var100, var102, () -> {
                     this.selectedSquadMember = var34.name();
                     FLPVNetwork.CHANNEL.sendToServer(new SquadActionRequestPacket(SquadActionRequestPacket.Action.KICK, var34.name()));
                  }));
               } else if (this.transferMode) {
                  int var99 = var2 + var4 - 126;
                  byte var101 = 106;
                  byte var103 = 28;
                  int var105 = var35 + (var36 - var103) / 2;
                  boolean var107 = var6 >= var99 && var6 <= var99 + var101 && var7 >= var105 && var7 <= var105 + var103;
                  var1.fill(var99, var105, var99 + var101, var105 + var103, var107 ? -15681151 : -16411031);
                  FLPVMenusDesign.drawOutline(var1, var99, var105, var101, var103, 1, -5770288);
                  var31.drawCentered(var10, "ОТДАТЬ ОТРЯД", var99 + var101 / 2.0F, var105 + (var103 - var31.getLineHeight()) / 2.0F, -1);
                  this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var99, var105, var101, var103, () -> {
                     FLPVNetwork.CHANNEL.sendToServer(new SquadActionRequestPacket(SquadActionRequestPacket.Action.TRANSFER, var34.name()));
                     this.transferMode = false;
                  }));
               }
            }

            this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var2 + 16, var35, var4 - 32, var36, () -> this.selectedSquadMember = var34.name()));
         }

         int var91 = var3 + var5 - 68;
         byte var92 = 50;
         boolean var93 = var9.localLeader();
         boolean var94 = !var93 && var6 >= var2 + 16 && var6 <= var2 + var4 - 16 && var7 >= var91 && var7 <= var91 + var92;
         int var95 = var93 ? -7829368 : (var94 ? -52429 : -61167);
         int var96 = var93 ? -5592406 : -21846;
         var1.fill(var2 + 16, var91, var2 + var4 - 16, var91 + var92, var95);
         FLPVMenusDesign.drawOutline(var1, var2 + 16, var91, var4 - 32, var92, 2, var96);
         var12.drawCentered(var10, "ПОКИНУТЬ ОТРЯД", var2 + var4 / 2.0F, var91 + (var92 - var12.getLineHeight()) / 2.0F, -1);
         this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var2 + 16, var91, var4 - 32, var92, () -> {
            if (var93) {
               this.showLeaderLeaveWarning = true;
            } else {
               FLPVNetwork.CHANNEL.sendToServer(new SquadActionRequestPacket(SquadActionRequestPacket.Action.LEAVE, ""));
               this.kickMode = false;
               this.transferMode = false;
               this.renameMode = false;
            }
         }));
      }
   }

   private void renderCenterColumn(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7, boolean var8, FLPVSquadSnapshot var9) {
      PoseStack var10 = var1.pose();
      FLPVFont var11 = FLPVFont.get(22.0F);
      FLPVFont var12 = FLPVFont.get(18.0F);
      FLPVFont var13 = FLPVFont.get(21.0F);
      FLPVFont var14 = FLPVFont.get(11.0F);
      FLPVFont var15 = FLPVFont.get(20.0F);
      int var16 = var8 ? 360 : 210;
      int var17 = var8 ? 240 : 210;
      int var18 = var5 - var16 - var17 - 32;
      int var20 = var3 + var16 + 16;
      int var21 = var20 + var17 + 16;
      this.panel2X = var2;
      this.panel2Y = var20;
      this.panel2W = var4;
      this.panel2H = var17;
      var1.fill(var2, var3, var2 + var4, var3 + var16, -16382200);
      FLPVMenusDesign.drawOutline(var1, var2, var3, var4, var16, 2, -13620959);
      var11.draw(var10, "СНАРЯЖЕНИЕ", var2 + 20, var3 + 16, -1);
      int var22 = var3 + 16 + var11.getLineHeight() + 5;
      var1.fill(var2 + 20, var22, var2 + var4 - 20, var22 + 2, -2307672);
      this.drawMultilineWarning(
         var1,
         "СТАРТОВЫХ НАБОРОВ НЕТ: ВОЗРОЖДЕНИЕ БЕЗ СНАРЯЖЕНИЯ. ОРУЖИЕ И БРОНЮ ЗАКАЗЫВАЕТ КОМАНДИР У ПОСТАВЩИКА (КПК), ВЫДАЁТ СКЛАД СТОРОНЫ ИЛИ ПОДРАЗДЕЛЕНИЯ, ОСТАЛЬНОЕ — ТРОФЕИ.",
         var2 + 20,
         var22 + 20,
         var4 - 40,
         var13
      );
      var1.fill(var2, var20, var2 + var4, var20 + var17, -16382200);
      FLPVMenusDesign.drawOutline(var1, var2, var20, var4, var17, 2, -13620959);
      var11.draw(var10, "ВЫБОР СПАВНА", var2 + 20, var20 + 16, -1);
      int var23 = var20 + 16 + var11.getLineHeight() + 5;
      var1.fill(var2 + 20, var23, var2 + var4 - 20, var23 + 2, -2307672);
      if (!var8) {
         String var24 = "НУЖНО ПРИСОЕДИНИТЬСЯ К ОТРЯДУ, ЧТОБЫ ВЫБРАТЬ СПАВН. ЕСЛИ ОТРЯДОВ НЕТ, ТО СОЗДАЙ СВОЙ.";
         this.drawMultilineWarning(var1, var24, var2 + 20, var23 + 20, var4 - 40, var13);
      } else {
         this.refreshSpawnList();
         int var40 = var23 + 14;
         byte var25 = 34;
         byte var26 = 2;
         int var27 = this.spawns.size();
         if (var27 > var26) {
            this.spawnScrollIndex = Mth.clamp(this.spawnScrollIndex, 0, var27 - var26);
         } else {
            this.spawnScrollIndex = 0;
         }

         int var28 = this.spawnScrollIndex;
         int var29 = Math.min(var27, var28 + var26);

         for (int var30 = var28; var30 < var29; var30++) {
            FLPVMainMenuScreen.SpawnSelection var31 = this.spawns.get(var30);
            boolean var32 = var31.isBase() && this.selectedSpawn.isBase()
               || var31.isLeader() && this.selectedSpawn.isLeader()
               || var31.isPoint() && this.selectedSpawn.isPoint() && var31.pointLetter() == this.selectedSpawn.pointLetter();
            int var33 = var27 > var26 ? var4 - 42 : var4 - 32;
            var1.fill(var2 + 16, var40, var2 + 16 + var33, var40 + var25, -16118770);
            FLPVMenusDesign.drawOutline(var1, var2 + 16, var40, var33, var25, 1, var32 ? -2307672 : -13749187);
            int var34 = var2 + 26;
            int var35 = var40 + 7;
            var1.fill(var34, var35, var34 + 20, var35 + 20, -15855596);
            FLPVMenusDesign.drawOutline(var1, var34, var35, 20, 20, 1, -13288636);
            var14.drawCentered(var10, "*", var34 + 10, var35 + 4, -1);
            int var36 = var33 - 44;
            FLPVFont var37 = FLPVFont.get(16.0F);
            if (var37.getWidth(var31.label()) > var36) {
               var37 = FLPVFont.get(14.0F);
               if (var37.getWidth(var31.label()) > var36) {
                  var37 = FLPVFont.get(11.0F);
               }
            }

            var37.draw(var10, var31.label(), var34 + 26, var40 + (var25 - var37.getLineHeight()) / 2, var32 ? -2307672 : -1);
            this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var2 + 16, var40, var33, var25, () -> this.selectedSpawn = var31));
            var40 += var25 + 8;
         }

         if (var27 > var26) {
            int var61 = var2 + var4 - 22;
            int var66 = var23 + 14;
            int var70 = var26 * var25 + (var26 - 1) * 8;
            var1.fill(var61, var66, var61 + 4, var66 + var70, -15526373);
            float var76 = (float)var26 / var27;
            int var80 = Math.max(16, (int)(var70 * var76));
            float var82 = (float)this.spawnScrollIndex / (var27 - var26);
            int var85 = var66 + (int)((var70 - var80) * var82);
            var1.fill(var61, var85, var61 + 4, var85 + var80, -2307672);
         }

         int var62 = var20 + var17 - 48;
         byte var67 = 38;
         boolean var71 = true;
         long var77 = System.currentTimeMillis();
         long var83 = FLPVClientData.getCooldownEndMs();
         long var87 = (var83 - var77 + 999L) / 1000L;
         if (var87 > 0L) {
            String var39 = "РЕСПАУН ЧЕРЕЗ " + var87 + " СЕК.";
            var1.fill(var2 + 16, var62, var2 + var4 - 16, var62 + var67, -15591908);
            FLPVMenusDesign.drawOutline(var1, var2 + 16, var62, var4 - 32, var67, 2, -14133894);
            var15.drawCentered(var10, var39, var2 + var4 / 2.0F, var62 + (var67 - var15.getLineHeight()) / 2, -11886619);
         } else if (var71) {
            boolean var89 = var6 >= var2 + 16 && var6 <= var2 + var4 - 16 && var7 >= var62 && var7 <= var62 + var67;
            var1.fill(var2 + 16, var62, var2 + var4 - 16, var62 + var67, var89 ? -2307672 : -2307672);
            FLPVMenusDesign.drawOutline(var1, var2 + 16, var62, var4 - 32, var67, 2, -2307672);
            var15.drawCentered(var10, "СПАВН", var2 + var4 / 2.0F, var62 + (var67 - var15.getLineHeight()) / 2, -1);
            this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var2 + 16, var62, var4 - 32, var67, () -> {
               boolean var1x = this.selectedSpawn.isBase();
               int var2x = this.selectedSpawn.isPoint() ? this.selectedSpawn.pointLetter() : (this.selectedSpawn.isLeader() ? 1 : 32);
               FLPVNetwork.CHANNEL.sendToServer(new SpawnRequestPacket(var1x, (char)var2x));
               FLPVClientData.setSpawnPending(true);
               FLPVClientData.awaitingDeployAfterDeath = false;
               this.onClose();
            }));
         } else {
            var1.fill(var2 + 16, var62, var2 + var4 - 16, var62 + var67, -14544623);
            FLPVMenusDesign.drawOutline(var1, var2 + 16, var62, var4 - 32, var67, 2, -8446691);
            var15.drawCentered(var10, "НЕДОСТУПНЫЙ КИТ", var2 + var4 / 2.0F, var62 + (var67 - var15.getLineHeight()) / 2, -1096636);
         }
      }

      var1.fill(var2, var21, var2 + var4, var21 + var18, -16382200);
      FLPVMenusDesign.drawOutline(var1, var2, var21, var4, var18, 2, -13620959);
      if (var8 && var9.localLeader()) {
         var11.draw(var10, "НАСТРОЙКА ОТРЯДА", var2 + 20, var21 + 16, -1);
         int var42 = var21 + 16 + var11.getLineHeight() + 5;
         var1.fill(var2 + 20, var42, var2 + var4 - 20, var42 + 2, -2307672);
         if (this.renameMode) {
            int var44 = var42 + 24;
            byte var48 = 44;
            var1.fill(var2 + 16, var44, var2 + var4 - 16, var44 + var48, -16118770);
            FLPVMenusDesign.drawOutline(var1, var2 + 16, var44, var4 - 32, var48, 1, this.renameFocused ? -2307672 : -13749187);
            if (this.renameInput.isEmpty() && !this.renameFocused) {
               var12.draw(var10, "ВВЕДИТЕ НОВОЕ НАЗВАНИЕ...", var2 + 28, var44 + (var48 - var12.getLineHeight()) / 2, -7699842);
            } else {
               var12.draw(var10, this.renameInput, var2 + 28, var44 + (var48 - var12.getLineHeight()) / 2, -1);
               if (this.renameFocused && System.currentTimeMillis() / 500L % 2L == 0L) {
                  int var52 = var2 + 28 + var12.width(this.renameInput);
                  var1.fill(var52, var44 + 10, var52 + 2, var44 + var48 - 10, -1);
               }
            }

            this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var2 + 16, var44, var4 - 32, var48, () -> {
               this.renameFocused = true;
               this.squadNameFocused = false;
            }));
            int var53 = (var4 - 40) / 2;
            byte var56 = 42;
            int var59 = var44 + var48 + 20;
            int var64 = var2 + 16;
            boolean var68 = var6 >= var64 && var6 <= var64 + var53 && var7 >= var59 && var7 <= var59 + var56;
            var1.fill(var64, var59, var64 + var53, var59 + var56, var68 ? -2307672 : -2307672);
            FLPVMenusDesign.drawOutline(var1, var64, var59, var53, var56, 2, -2307672);
            var12.drawCentered(var10, "ПОДТВЕРДИТЬ", var64 + var53 / 2.0F, var59 + (var56 - var12.getLineHeight()) / 2, -1);
            this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var64, var59, var53, var56, () -> {
               if (!this.renameInput.trim().isEmpty()) {
                  FLPVNetwork.CHANNEL.sendToServer(new SquadActionRequestPacket(SquadActionRequestPacket.Action.RENAME, this.renameInput.trim()));
                  this.renameInput = "";
                  this.renameMode = false;
                  this.renameFocused = false;
               }
            }));
            int var72 = var2 + var4 - 16 - var53;
            boolean var78 = var6 >= var72 && var6 <= var72 + var53 && var7 >= var59 && var7 <= var59 + var56;
            var1.fill(var72, var59, var72 + var53, var59 + var56, var78 ? -14670806 : -15855596);
            FLPVMenusDesign.drawOutline(var1, var72, var59, var53, var56, 1, -13749187);
            var12.drawCentered(var10, "ОТМЕНА", var72 + var53 / 2.0F, var59 + (var56 - var12.getLineHeight()) / 2, -1);
            this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var72, var59, var53, var56, () -> {
               this.renameMode = false;
               this.renameFocused = false;
               this.renameInput = "";
            }));
         } else {
            int var45 = var21 + var18 - 56;
            int var49 = var42 + 24;
            int var54 = var45 - 16;
            int var57 = var54 - var49;
            byte var60 = 34;
            int var65 = 4 * var60;
            int var69 = Math.max(4, (var57 - var65) / 3);
            boolean var79 = var6 >= var2 + 16 && var6 <= var2 + var4 - 16 && var7 >= var49 && var7 <= var49 + var60;
            var1.fill(var2 + 16, var49, var2 + var4 - 16, var49 + var60, var79 ? -14670806 : -15855596);
            FLPVMenusDesign.drawOutline(var1, var2 + 16, var49, var4 - 32, var60, 1, -13749187);
            var12.draw(var10, var9.closed() ? "ОТКРЫТЬ ОТРЯД" : "ЗАКРЫТЬ ОТРЯД", var2 + 28, var49 + (var60 - var12.getLineHeight()) / 2, -1);
            this.clickTargets
               .add(
                  new FLPVMainMenuScreen.ClickTarget(
                     var2 + 16,
                     var49,
                     var4 - 32,
                     var60,
                     () -> FLPVNetwork.CHANNEL.sendToServer(new SquadActionRequestPacket(SquadActionRequestPacket.Action.CLOSE, ""))
                  )
               );
            int var73 = var49 + var60 + var69;
            boolean var81 = var6 >= var2 + 16 && var6 <= var2 + var4 - 16 && var7 >= var73 && var7 <= var73 + var60;
            var1.fill(var2 + 16, var73, var2 + var4 - 16, var73 + var60, this.transferMode ? -15681151 : (var81 ? -14670806 : -15855596));
            FLPVMenusDesign.drawOutline(var1, var2 + 16, var73, var4 - 32, var60, 1, this.transferMode ? -5770288 : -13749187);
            var12.draw(var10, this.transferMode ? "ОТМЕНИТЬ ПЕРЕДАЧУ" : "ПЕРЕДАТЬ ПРАВА НА ОТРЯД", var2 + 28, var73 + (var60 - var12.getLineHeight()) / 2, -1);
            this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var2 + 16, var73, var4 - 32, var60, () -> {
               this.transferMode = !this.transferMode;
               this.kickMode = false;
            }));
            var73 += var60 + var69;
            boolean var84 = var6 >= var2 + 16 && var6 <= var2 + var4 - 16 && var7 >= var73 && var7 <= var73 + var60;
            var1.fill(var2 + 16, var73, var2 + var4 - 16, var73 + var60, this.kickMode ? -1096636 : (var84 ? -14670806 : -15855596));
            FLPVMenusDesign.drawOutline(var1, var2 + 16, var73, var4 - 32, var60, 1, this.kickMode ? -219739 : -13749187);
            var12.draw(var10, this.kickMode ? "ОТМЕНИТЬ ВЫГОН" : "ВЫГНАТЬ ИЗ ОТРЯДА", var2 + 28, var73 + (var60 - var12.getLineHeight()) / 2, -1);
            this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var2 + 16, var73, var4 - 32, var60, () -> {
               this.kickMode = !this.kickMode;
               this.transferMode = false;
            }));
            var73 += var60 + var69;
            boolean var86 = var6 >= var2 + 16 && var6 <= var2 + var4 - 16 && var7 >= var73 && var7 <= var73 + var60;
            var1.fill(var2 + 16, var73, var2 + var4 - 16, var73 + var60, var86 ? -14670806 : -15855596);
            FLPVMenusDesign.drawOutline(var1, var2 + 16, var73, var4 - 32, var60, 1, -13749187);
            var12.draw(var10, "ПОМЕНЯТЬ НАЗВАНИЕ ОТРЯДА", var2 + 28, var73 + (var60 - var12.getLineHeight()) / 2, -1);
            this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var2 + 16, var73, var4 - 32, var60, () -> {
               this.renameMode = true;
               this.renameFocused = true;
               this.renameInput = "";
            }));
            var45 = var21 + var18 - 56;
            byte var88 = 46;
            boolean var38 = var6 >= var2 + 16 && var6 <= var2 + var4 - 16 && var7 >= var45 && var7 <= var45 + var88;
            var1.fill(var2 + 16, var45, var2 + var4 - 16, var45 + var88, var38 ? -52429 : -61167);
            FLPVMenusDesign.drawOutline(var1, var2 + 16, var45, var4 - 32, var88, 2, -21846);
            var15.drawCentered(var10, "УДАЛИТЬ ОТРЯД", var2 + var4 / 2.0F, var45 + (var88 - var15.getLineHeight()) / 2, -1);
            this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var2 + 16, var45, var4 - 32, var88, () -> {
               FLPVNetwork.CHANNEL.sendToServer(new SquadActionRequestPacket(SquadActionRequestPacket.Action.LEAVE, ""));
               this.kickMode = false;
               this.transferMode = false;
               this.renameMode = false;
            }));
         }
      } else {
         var11.draw(var10, "СОЗДАТЬ ОТРЯД", var2 + 20, var21 + 16, -1);
         int var41 = var21 + 16 + var11.getLineHeight() + 5;
         var1.fill(var2 + 20, var41, var2 + var4 - 20, var41 + 2, -2307672);
         int var43 = var41 + 16;
         byte var47 = 44;
         var1.fill(var2 + 16, var43, var2 + var4 - 16, var43 + var47, -16118770);
         FLPVMenusDesign.drawOutline(var1, var2 + 16, var43, var4 - 32, var47, 1, this.squadNameFocused ? -2307672 : -13749187);
         if (this.squadNameInput.isEmpty() && !this.squadNameFocused) {
            var12.draw(var10, "НАЗВАНИЕ ОТРЯДА...", var2 + 28, var43 + (var47 - var12.getLineHeight()) / 2, -7699842);
         } else {
            var12.draw(var10, this.squadNameInput, var2 + 28, var43 + (var47 - var12.getLineHeight()) / 2, -1);
            if (this.squadNameFocused && System.currentTimeMillis() / 500L % 2L == 0L) {
               int var50 = var2 + 28 + var12.width(this.squadNameInput);
               var1.fill(var50, var43 + 10, var50 + 2, var43 + var47 - 10, -1);
            }
         }

         this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var2 + 16, var43, var4 - 32, var47, () -> {
            this.squadNameFocused = true;
            this.renameFocused = false;
         }));
         String var51 = "ПОСЛЕ СОЗДАНИЯ СОБСТВЕННОГО ОТРЯДА\nВЫ СМОЖЕТЕ НАСТРАИВАТЬ ЕГО ПОД СЕБЯ.";
         this.drawMultilineWarning(var1, var51, var2 + 16, var43 + var47 + 10, var4 - 32, var13);
         int var55 = var21 + var18 - 58;
         byte var58 = 46;
         boolean var63 = var6 >= var2 + 16 && var6 <= var2 + var4 - 16 && var7 >= var55 && var7 <= var55 + var58;
         var1.fill(var2 + 16, var55, var2 + var4 - 16, var55 + var58, var63 ? -2307672 : -2307672);
         FLPVMenusDesign.drawOutline(var1, var2 + 16, var55, var4 - 32, var58, 2, -2307672);
         var15.drawCentered(var10, "СОЗДАТЬ", var2 + var4 / 2.0F, var55 + (var58 - var15.getLineHeight()) / 2, -1);
         this.clickTargets.add(new FLPVMainMenuScreen.ClickTarget(var2 + 16, var55, var4 - 32, var58, () -> {
            if (!this.squadNameInput.trim().isEmpty()) {
               FLPVNetwork.CHANNEL.sendToServer(new SquadActionRequestPacket(SquadActionRequestPacket.Action.CREATE, this.squadNameInput.trim()));
               this.squadNameInput = "";
               this.squadNameFocused = false;
            }
         }));
      }
   }

   private void renderInteractiveMapColumn(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6, int var7, float var8) {
      PoseStack var9 = var1.pose();
      FLPVFont var10 = FLPVFont.get(22.0F);
      FLPVFont var11 = FLPVFont.get(11.0F);
      var1.fill(var2, var3, var2 + var4, var3 + var5, -16382200);
      FLPVMenusDesign.drawOutline(var1, var2, var3, var4, var5, 2, -13620959);
      int var12 = this.innerMapX();
      int var13 = this.innerMapY();
      int var14 = this.innerMapW();
      int var15 = this.innerMapH();
      var1.fill(var12, var13, var12 + var14, var13 + var15, -16448508);
      FLPVMenusDesign.drawOutline(var1, var12, var13, var14, var15, 1, -14670806);
      FLPVMenusDesign.startScissor(this, var12, var13, var12 + var14, var13 + var15);
      ResourceLocation var16 = FLPVClientData.mapTexture();
      if (var16 == null) {
         var16 = FLPVMenusDesign.TEX_MAP_CARD1;
      }

      double var17 = var14 * this.mapZoom;
      double var19 = var15 * this.mapZoom;
      double var21 = Math.max(0.0, (var17 - var14) / 2.0);
      double var23 = Math.max(0.0, (var19 - var15) / 2.0);
      this.mapPanX = Mth.clamp(this.mapPanX, -var21, var21);
      this.mapPanY = Mth.clamp(this.mapPanY, -var23, var23);
      double var25 = var12 + (var14 - var17) / 2.0 + this.mapPanX;
      double var27 = var13 + (var15 - var19) / 2.0 + this.mapPanY;
      int var29 = (int)Math.max((double)var12, var25);
      int var30 = (int)Math.max((double)var13, var27);
      int var31 = (int)Math.min((double)(var12 + var14), var25 + var17);
      int var32 = (int)Math.min((double)(var13 + var15), var27 + var19);
      if (var31 > var29 && var32 > var30) {
         float var33 = (float)((var29 - var25) / var17);
         float var34 = (float)((var31 - var25) / var17);
         float var35 = (float)((var30 - var27) / var19);
         float var36 = (float)((var32 - var27) / var19);
         drawClippedMapTexture(var1, var16, var29, var30, var31, var32, var33, var34, var35, var36);
      }

      double var79 = var17 / 10.0;
      double var80 = var19 / 10.0;
      int var37 = (int)Math.max((double)var12, var25);
      int var38 = (int)Math.min((double)(var12 + var14), var25 + var17);
      int var39 = (int)Math.max((double)var13, var27);
      int var40 = (int)Math.min((double)(var13 + var15), var27 + var19);
      if (var38 > var37 && var40 > var39) {
         double var41 = var79 / 3.0;
         double var43 = var80 / 3.0;
         int var45 = 620756991;

         for (int var46 = 0; var46 <= 30; var46++) {
            if (var46 % 3 != 0) {
               int var47 = (int)Math.round(var25 + var46 * var41);
               if (var47 >= var37 && var47 <= var38) {
                  var1.fill(var47, var39, var47 + 1, var40, var45);
               }

               int var48 = (int)Math.round(var27 + var46 * var43);
               if (var48 >= var39 && var48 <= var40) {
                  var1.fill(var37, var48, var38, var48 + 1, var45);
               }
            }
         }

         int var85 = -2013265920;

         for (int var90 = 0; var90 <= 10; var90++) {
            int var97 = (int)Math.round(var25 + var90 * var79);
            if (var97 >= var37 && var97 <= var38) {
               var1.fill(var97, var39, var97 + 1, var40, var85);
            }

            int var49 = (int)Math.round(var27 + var90 * var80);
            if (var49 >= var39 && var49 <= var40) {
               var1.fill(var37, var49, var38, var49 + 1, var85);
            }
         }
      }

      int var81 = var12;
      int var42 = var12 + var14;
      int var82 = var13;
      int var44 = var13 + var15;

      for (MapBase var86 : FLPVClientData.bases()) {
         int var91 = this.worldToScreenX(var86.minX(), var25, var17);
         int var98 = this.worldToScreenY(var86.minZ(), var27, var19);
         int var104 = this.worldToScreenX(var86.maxX(), var25, var17);
         int var50 = this.worldToScreenY(var86.maxZ(), var27, var19);
         int var51 = Math.min(var91, var104);
         int var52 = Math.max(var91, var104);
         int var53 = Math.min(var98, var50);
         int var54 = Math.max(var98, var50);
         if (var52 >= var81 && var51 <= var42 && var54 >= var82 && var53 <= var44) {
            var51 = Math.max(var51, var81);
            var52 = Math.min(var52, var42);
            var53 = Math.max(var53, var82);
            var54 = Math.min(var54, var44);
            if (var51 < var52 && var53 < var54) {
               int var55 = var86.team() == MapBase.Team.RED ? 586105924 : 574325494;
               int var56 = var86.team() == MapBase.Team.RED ? -855681707 : -866805249;
               var1.fill(var51, var53, var52, var54, var55);
               var1.fill(var51, var53, var52, var53 + 1, var56);
               var1.fill(var51, var54 - 1, var52, var54, var56);
               var1.fill(var51, var53, var51 + 1, var54, var56);
               var1.fill(var52 - 1, var53, var52, var54, var56);
               String var57 = "БАЗА";
               byte var58 = 4;
               int var59 = var11.width(var57) + var58 * 2;
               int var60 = var11.getLineHeight() + var58 * 2;
               int var61 = (var51 + var52) / 2 - var59 / 2;
               int var62 = (var53 + var54) / 2 - var60 / 2;
               var1.fill(var61, var62, var61 + var59, var62 + var60, -536475896);
               FLPVMenusDesign.drawOutline(var1, var61, var62, var59, var60, 1, var56);
               var11.draw(var1.pose(), var57, var61 + var58, var62 + var58, -1);
            }
         }
      }

      ArrayList var84 = new ArrayList();

      for (char var92 : CapturePoint.BRANCH_1) {
         for (CapturePoint var105 : FLPVClientData.points()) {
            if (Character.toUpperCase(var105.letter()) == var92) {
               var84.add(var105);
               break;
            }
         }
      }

      for (int var88 = 0; var88 < var84.size() - 1; var88++) {
         CapturePoint var93 = (CapturePoint)var84.get(var88);
         CapturePoint var100 = (CapturePoint)var84.get(var88 + 1);
         this.drawMenuWorldLine(var1, var25, var27, var17, var19, var93.x(), var93.z(), var100.x(), var100.z(), -583302410);
      }

      ArrayList var89 = new ArrayList();

      for (char var101 : CapturePoint.BRANCH_2) {
         for (CapturePoint var110 : FLPVClientData.points()) {
            if (Character.toUpperCase(var110.letter()) == var101) {
               var89.add(var110);
               break;
            }
         }
      }

      for (int var95 = 0; var95 < var89.size() - 1; var95++) {
         CapturePoint var102 = (CapturePoint)var89.get(var95);
         CapturePoint var107 = (CapturePoint)var89.get(var95 + 1);
         this.drawMenuWorldLine(var1, var25, var27, var17, var19, var102.x(), var102.z(), var107.x(), var107.z(), -571521980);
      }

      List<SupplyPoint> var96 = FLPVClientData.supplyPoints();
      double[] var103 = this.getBaseCenter(MapBase.Team.BLUE);
      if (var103 != null && !var96.isEmpty()) {
         SupplyPoint var108 = var96.stream().min(Comparator.comparingDouble(var1x -> Math.hypot(var1x.x() - var103[0], var1x.z() - var103[1]))).orElse(null);
         if (var108 != null) {
            this.drawMenuWorldLine(var1, var25, var27, var17, var19, var103[0], var103[1], var108.x(), var108.z(), -2009365770);
            if (!var84.isEmpty()) {
               CapturePoint var111 = (CapturePoint)var84.get(var84.size() - 1);
               this.drawMenuWorldLine(var1, var25, var27, var17, var19, var108.x(), var108.z(), var111.x(), var111.z(), -2009365770);
            }

            if (!var89.isEmpty()) {
               CapturePoint var112 = (CapturePoint)var89.get(var89.size() - 1);
               this.drawMenuWorldLine(var1, var25, var27, var17, var19, var108.x(), var108.z(), var112.x(), var112.z(), -2009365770);
            }
         }
      }

      double[] var109 = this.getBaseCenter(MapBase.Team.RED);
      if (var109 != null && !var96.isEmpty()) {
         SupplyPoint var113 = var96.stream().min(Comparator.comparingDouble(var1x -> Math.hypot(var1x.x() - var109[0], var1x.z() - var109[1]))).orElse(null);
         if (var113 != null) {
            this.drawMenuWorldLine(var1, var25, var27, var17, var19, var109[0], var109[1], var113.x(), var113.z(), -1997585340);
            if (!var84.isEmpty()) {
               CapturePoint var117 = (CapturePoint)var84.get(0);
               this.drawMenuWorldLine(var1, var25, var27, var17, var19, var113.x(), var113.z(), var117.x(), var117.z(), -1997585340);
            }

            if (!var89.isEmpty()) {
               CapturePoint var118 = (CapturePoint)var89.get(0);
               this.drawMenuWorldLine(var1, var25, var27, var17, var19, var113.x(), var113.z(), var118.x(), var118.z(), -1997585340);
            }
         }
      }

      for (SupplyPoint var119 : var96) {
         int var124 = this.worldToScreenX(var119.x(), var25, var17);
         int var129 = this.worldToScreenY(var119.z(), var27, var19);
         if (var124 >= var12 - 35 && var124 <= var12 + var14 + 35 && var129 >= var13 - 35 && var129 <= var13 + var15 + 35) {
            boolean var133 = var119.capturing() && var119.capturingTeam() != CapturePoint.Owner.NEUTRAL;
            float var142 = var133 ? 0.5F + 0.5F * (float)Math.sin(System.currentTimeMillis() * 0.009) : 0.0F;
            int var153 = -15293622;
            int var163 = -16440560;
            int var174 = -14498466;
            if (var119.owner() == CapturePoint.Owner.RED) {
               var153 = -1096636;
               var163 = -14547707;
               var174 = -1096636;
            } else if (var119.owner() == CapturePoint.Owner.BLUE) {
               var153 = -12877066;
               var163 = -16444888;
               var174 = -12877066;
            }

            if (var133) {
               int var185 = var119.capturingTeam() == CapturePoint.Owner.RED ? -1096636 : -12877066;
               var153 = FLPVTopBar.interpolateColor(var153, var185, var142);
               int var206 = (int)(140.0F + 110.0F * var142);
               this.drawCircleOutline(var1, var124, var129, Math.round(14.0F + 3.0F * var142), var206 << 24 | var185 & 16777215, 2);
            }

            this.drawMenuDiamond(var1, var124, var129, 13, var163);
            this.drawMenuDiamond(var1, var124, var129, 11, var153);
            var1.fill(var124 - 5, var129 - 4, var124 + 5, var129 + 4, var163);
            var1.fill(var124 - 4, var129 - 3, var124 + 4, var129 + 3, -1);
            var1.fill(var124 - 1, var129 - 3, var124 + 1, var129 + 3, var153);
            var1.fill(var124 - 2, var129 - 5, var124 + 2, var129 - 3, var163);
            String var186 = var119.name();
            if (var186 != null && !var186.isBlank()) {
               FLPVFont var207 = FLPVFont.get(24.0F);
               byte var229 = 43;
               var207.drawCentered(var9, var186, var124 + 1, var129 - var229, Integer.MIN_VALUE);
               var207.drawCentered(var9, var186, var124, var129 - var229 - 1, var174);
            }
         }
      }

      FLPVClientData.TargetOrder var115 = FLPVClientData.getEffectiveOrder();

      for (CapturePoint var125 : FLPVClientData.points()) {
         int var130 = this.worldToScreenX(var125.x(), var25, var17);
         int var134 = this.worldToScreenY(var125.z(), var27, var19);
         if (var130 >= var12 - 35 && var130 <= var12 + var14 + 35 && var134 >= var13 - 35 && var134 <= var13 + var15 + 35) {
            boolean var143 = var125.capturing() && var125.capturingTeam() != CapturePoint.Owner.NEUTRAL;
            float var154 = var143 ? 0.5F + 0.5F * (float)Math.sin(System.currentTimeMillis() * 0.009) : 0.0F;
            if (var143) {
               int var164 = var125.capturingTeam() == CapturePoint.Owner.RED ? -1096636 : -12877066;
               int var175 = (int)(140.0F + 110.0F * var154);
               this.drawCircleOutline(var1, var130, var134, Math.round(14.0F + 3.0F * var154), var175 << 24 | var164 & 16777215, 2);
            }

            byte var165 = 16;
            byte var176 = 12;
            byte var187 = 10;
            if (var125.owner() == CapturePoint.Owner.RED) {
               RenderSystem.enableBlend();
               RenderSystem.defaultBlendFunc();
               int var208 = var143 && var125.capturingTeam() == CapturePoint.Owner.BLUE ? FLPVTopBar.interpolateColor(-14547707, -16444888, var154) : -14547707;
               int var230 = var143 && var125.capturingTeam() == CapturePoint.Owner.BLUE ? FLPVTopBar.interpolateColor(-1096636, -12877066, var154) : -1096636;
               this.drawMenuDiamond(var1, var130, var134, var176, var208);
               this.drawMenuDiamond(var1, var130, var134, var187, var230);
               var1.blit(FLAG_RED, var130 - var165 / 2, var134 - var165 / 2, var165, var165, 0.0F, 0.0F, 128, 128, 128, 128);
            } else if (var125.owner() == CapturePoint.Owner.BLUE) {
               RenderSystem.enableBlend();
               RenderSystem.defaultBlendFunc();
               int var209 = var143 && var125.capturingTeam() == CapturePoint.Owner.RED ? FLPVTopBar.interpolateColor(-16444888, -14547707, var154) : -16444888;
               int var231 = var143 && var125.capturingTeam() == CapturePoint.Owner.RED ? FLPVTopBar.interpolateColor(-12877066, -1096636, var154) : -12877066;
               this.drawMenuDiamond(var1, var130, var134, var176, var209);
               this.drawMenuDiamond(var1, var130, var134, var187, var231);
               var1.blit(FLAG_BLUE, var130 - var165 / 2, var134 - var165 / 2, var165, var165, 0.0F, 0.0F, 128, 128, 128, 128);
            } else {
               int var210 = -15656150;
               int var232 = -11699;
               int var253 = -1724384;
               if (var143) {
                  int var63 = var125.capturingTeam() == CapturePoint.Owner.RED ? -1096636 : -12877066;
                  var232 = FLPVTopBar.interpolateColor(-11699, var63, var154);
                  var253 = FLPVTopBar.interpolateColor(-1724384, var63, var154);
               }

               byte var268 = 11;
               byte var64 = 9;
               this.drawMenuDiamond(var1, var130, var134, var268, var210);
               var1.fill(var130 - 10, var134 - 5, var130 + 10, var134 + 5, var210);
               var1.fill(var130 - 5, var134 - 10, var130 + 5, var134 + 10, var210);
               this.drawMenuDiamond(var1, var130, var134, var64, var253);
               var1.fill(var130 - 9, var134 - 4, var130 + 9, var134 + 4, var232);
               var1.fill(var130 - 4, var134 - 9, var130 + 4, var134 + 9, var232);
               var1.fill(var130 - 2, var134 - 2, var130 + 2, var134 + 2, var143 ? -1 : -3160);
            }

            String var211 = var125.name() != null && !var125.name().isBlank() ? var125.name() : String.valueOf(Character.toUpperCase(var125.letter()));
            FLPVFont var233 = FLPVFont.get(24.0F);
            byte var254 = 47;
            var233.drawCentered(var9, var211, var130 + 1, var134 - var254, Integer.MIN_VALUE);
            var233.drawCentered(var9, var211, var130, var134 - var254 - 1, -1);
            if (System.currentTimeMillis() - FLPVClientData.orderSetTimeMs <= 30000L
               && Character.toUpperCase(var125.letter()) == Character.toUpperCase(var115.pointLetter())
               && !"none".equalsIgnoreCase(var115.action())) {
               boolean var269 = var115.action().equalsIgnoreCase("attack");
               int var285 = var269 ? -54742 : -14498466;
               int var65 = var269 ? 1727998506 : 1713554782;
               long var66 = System.currentTimeMillis();
               float var68 = (float)(var66 % 1600L / 1600.0);
               int var69 = Math.round(14.0F + var68 * 18.0F);
               int var70 = (int)((1.0F - var68 * var68) * 220.0F);
               this.drawCircleOutline(var1, var130, var134, var69, var70 << 24 | var285 & 16777215, 2);
               float var71 = (float)((var66 + 800L) % 1600L / 1600.0);
               int var72 = Math.round(14.0F + var71 * 18.0F);
               int var73 = (int)((1.0F - var71 * var71) * 220.0F);
               this.drawCircleOutline(var1, var130, var134, var72, var73 << 24 | var285 & 16777215, 2);
               float var74 = 1.0F + 0.08F * (float)Math.sin(var66 * 0.006);
               int var75 = Math.round(15.0F * var74);
               var1.fill(var130 - var75, var134 - var75, var130 - var75 + 4, var134 - var75 + 2, var285);
               var1.fill(var130 - var75, var134 - var75, var130 - var75 + 2, var134 - var75 + 4, var285);
               var1.fill(var130 + var75 - 4, var134 - var75, var130 + var75, var134 - var75 + 2, var285);
               var1.fill(var130 + var75 - 2, var134 - var75, var130 + var75, var134 - var75 + 4, var285);
               var1.fill(var130 - var75, var134 + var75 - 2, var130 - var75 + 4, var134 + var75, var285);
               var1.fill(var130 - var75, var134 + var75 - 4, var130 - var75 + 2, var134 + var75, var285);
               var1.fill(var130 + var75 - 4, var134 + var75 - 2, var130 + var75, var134 + var75, var285);
               var1.fill(var130 + var75 - 2, var134 + var75 - 4, var130 + var75, var134 + var75, var285);
               String var76 = var269 ? "▶ АТАКОВАТЬ" : "\ud83d\udee1 ЗАЩИЩАТЬ";
               var10.drawCentered(var9, var76, var130 + 1, var134 + 14, Integer.MIN_VALUE);
               var10.drawCentered(var9, var76, var130, var134 + 13, var285);
            }
         }
      }

      if (!this.showMapContextMenu) {
         this.hoveredLineRef = null;
      }

      for (MapLine var126 : FLPVClientData.lines()) {
         List var131 = var126.points();
         if (var131.size() >= 2) {
            short var135 = -10496;

            for (int var144 = 1; var144 < var131.size(); var144++) {
               int var155 = this.worldToScreenX(((MapLinePoint)var131.get(var144 - 1)).x(), var25, var17);
               int var166 = this.worldToScreenY(((MapLinePoint)var131.get(var144 - 1)).z(), var27, var19);
               int var177 = this.worldToScreenX(((MapLinePoint)var131.get(var144)).x(), var25, var17);
               int var188 = this.worldToScreenY(((MapLinePoint)var131.get(var144)).z(), var27, var19);
               this.drawLineThick(var1, var155, var166, var177, var188, var135);
               if (!this.showMapContextMenu && this.isPointNearSegment(var6, var7, var155, var166, var177, var188, 6.0)) {
                  this.hoveredLineRef = var126;
               }

               if (var144 == var131.size() - 1) {
                  this.drawArrowHead(var1, var155, var166, var177, var188, var135);
               }
            }
         }
      }

      if (!this.showMapContextMenu) {
         this.hoveredMarkerRef = null;
      }

      float var122 = this.getMapIconScale();
      long var127 = System.currentTimeMillis();

      for (MapMarker var145 : FLPVClientData.markers()) {
         if (!var145.isExpired(var127)) {
            int var156 = this.worldToScreenX(var145.x(), var25, var17);
            int var167 = this.worldToScreenY(var145.z(), var27, var19);
            float var178 = var145.getAlpha(var127);
            if (!(var178 <= 0.01F)) {
               if (var145.type() == MapMarkerType.PING_EYE) {
                  int var189 = this.worldToScreenX(var145.sourceX(), var25, var17);
                  int var212 = this.worldToScreenY(var145.sourceZ(), var27, var19);
                  int var234 = (int)(var178 * 220.0F);
                  this.drawLineThick(var1, var189, var212, var156, var167, var234 << 24 | 5635925);
               } else if (var145.type() == MapMarkerType.MOVE) {
                  int var190 = this.worldToScreenX(var145.sourceX(), var25, var17);
                  int var213 = this.worldToScreenY(var145.sourceZ(), var27, var19);
                  int var235 = (int)(var178 * 220.0F);
                  this.drawLineThick(var1, var190, var213, var156, var167, var235 << 24 | 5635925);
               } else if (var145.type() == MapMarkerType.OBJECTIVE_ATTACK) {
                  int var191 = this.worldToScreenX(var145.sourceX(), var25, var17);
                  int var214 = this.worldToScreenY(var145.sourceZ(), var27, var19);
                  int var236 = (int)(var178 * 220.0F);
                  this.drawLineThick(var1, var191, var214, var156, var167, var236 << 24 | 3056127);
               }

               if (var156 >= var12 - 35 && var156 <= var12 + var14 + 35 && var167 >= var13 - 35 && var167 <= var13 + var15 + 35) {
                  int var192 = Math.round(14.0F * var122);
                  if (var145.type() == MapMarkerType.SQUAD_RHOMBUS) {
                     int var215 = Math.round(20.0F * var122);
                     RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var178);
                     drawFullTexture(var1, var145.type().icon(), var156 - var215 / 2, var167 - var215 / 2, var215, var215);
                     String var237 = var145.squadId() > 0 ? String.valueOf(var145.squadId()) : "1";
                     FLPVFont var255 = FLPVFont.get(Math.round(10.0F * var122));
                     int var270 = (int)(var178 * 255.0F);
                     var255.drawCentered(var9, var237, var156, var167 - var255.getLineHeight() / 2, var270 << 24 | 16777215);
                  } else if (var145.type() == MapMarkerType.OBJECTIVE_ATTACK || var145.type() == MapMarkerType.OBJECTIVE_DEFEND) {
                     int var219 = Math.round(22.0F * var122);
                     int var240 = var145.type() == MapMarkerType.OBJECTIVE_ATTACK ? -13721089 : -14498466;
                     float var257 = (float)(var127 % 1400L / 1400.0);
                     int var271 = Math.round((12.0F + var257 * 16.0F) * var122);
                     int var287 = (int)((1.0F - var257) * 200.0F * var178);
                     this.drawCircleOutline(var1, var156, var167, var271, var287 << 24 | var240 & 16777215, 2);
                     RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var178);
                     drawFullTexture(var1, var145.type().icon(), var156 - var219 / 2, var167 - var219 / 2, var219, var219);
                  } else if (var145.type().isDanger()) {
                     float var216 = var145.type() != MapMarkerType.DANGER_INFANTRY && var145.type() != MapMarkerType.DANGER ? 21.0F : 17.5F;
                     int var238 = Math.round(var216 * var122);
                     long var256 = var127 - var145.createdAtMillis();
                     if (var256 >= 0L && var256 < 2500L) {
                        float var286 = (float)(0.35F + 0.65F * Math.abs(Math.sin(var256 * 0.015)));
                        float var303 = 1.0F + 0.2F * (float)Math.exp(-var256 / 350.0);
                        int var316 = Math.round(var216 * var122 * var303);
                        float var67 = (float)(var256 % 800L / 800.0);
                        int var346 = Math.round((6.0F + var67 * 24.0F) * var122);
                        int var360 = (int)((1.0F - var67) * 220.0F * var178);
                        this.drawCircleOutline(var1, var156, var167, var346, var360 << 24 | 15680580, 2);
                        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var178 * var286);
                        drawFullTexture(var1, var145.type().icon(), var156 - var316 / 2, var167 - var316 / 2, var316, var316);
                     } else {
                        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var178);
                        drawFullTexture(var1, var145.type().icon(), var156 - var238 / 2, var167 - var238 / 2, var238, var238);
                     }
                  } else if (var145.type().icon() != null) {
                     int var217 = Math.round(18.0F * var122);
                     RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, var178);
                     drawFullTexture(var1, var145.type().icon(), var156 - var217 / 2, var167 - var217 / 2, var217, var217);
                  } else {
                     int var218 = var145.type().color();
                     int var239 = Math.round(4.0F * var122);
                     var1.fill(var156 - var239, var167 - var239, var156 + var239, var167 + var239, (int)(var178 * 255.0F) << 24);
                     var1.fill(
                        var156 - var239 + 1, var167 - var239 + 1, var156 + var239 - 1, var167 + var239 - 1, (int)(var178 * 255.0F) << 24 | var218 & 16777215
                     );
                  }

                  RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                  if (!this.showMapContextMenu && Math.abs(var6 - var156) <= var192 && Math.abs(var7 - var167) <= var192) {
                     this.hoveredMarkerRef = var145;
                  }
               }
            }
         }
      }

      if (!this.showMapContextMenu) {
         this.hoveredVehicleRef = null;
      }

      for (FLPVVehicleMapManager.VehicleMapEntry var146 : FLPVVehicleMapManager.getVehicles(var8)) {
         if (var146.state() != FLPVVehicleMapManager.VehicleFactionState.ENEMY) {
            int var157 = this.worldToScreenX(var146.x(), var25, var17);
            int var168 = this.worldToScreenY(var146.z(), var27, var19);
            if (var157 >= var12 - 35 && var157 <= var12 + var14 + 35 && var168 >= var13 - 35 && var168 <= var13 + var15 + 35) {
               float var179 = Mth.clamp(((float)Math.max(1.0, this.mapZoom) - 1.0F) / 2.5F, 0.0F, 1.0F);
               float var193 = Mth.lerp(var179, 18.571428F, 33.37F);
               int var220 = Math.round(var193 * var122);
               int var241 = var146.state().color();
               var9.pushPose();
               var9.translate(var157, var168, 0.0F);
               float var258 = 180.0F - var146.yaw();
               var9.mulPose(Axis.ZP.rotationDegrees(var258));
               RenderSystem.setShaderColor((var241 >> 16 & 0xFF) / 255.0F, (var241 >> 8 & 0xFF) / 255.0F, (var241 & 0xFF) / 255.0F, 1.0F);
               drawFullTexture(var1, var146.category().icon(), -var220 / 2, -var220 / 2, var220, var220);
               RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
               if (var146.squadLeaderNumber() > 0) {
                  float var272 = var193 / 26.0F;
                  int var288 = Math.max(5, Math.round(6.0F * var122 * var272));
                  float var304 = 0.0F;
                  float var317 = var220 * 0.65F;
                  var9.pushPose();
                  var9.translate(var304, var317, 0.0F);
                  var9.mulPose(Axis.ZP.rotationDegrees(-var258));
                  int var331;
                  int var347;
                  if (var146.isSideLeader()) {
                     var331 = -6656;
                     var347 = -15724012;
                  } else if (var146.isMySquadLeader()) {
                     var331 = -13710223;
                     var347 = -15724012;
                  } else {
                     var331 = -13330213;
                     var347 = -1;
                  }

                  drawFilledCircle(var1, 0, 0, var288, var331);
                  this.drawCircleOutline(var1, 0, 0, var288, -15724012, 1);
                  FLPVFont var361 = FLPVFont.get(Math.max(7, Math.round(9.0F * var122 * var272)));
                  String var370 = String.valueOf(var146.squadLeaderNumber());
                  var361.drawCentered(var9, var370, 0.0F, -var361.getLineHeight() / 2.0F + 0.5F, var347);
                  var9.popPose();
               }

               var9.popPose();
            }
         }
      }

      if (this.drawingArrowMode && !this.pendingArrowPoints.isEmpty()) {
         int var138 = -13721089;

         for (int var147 = 1; var147 < this.pendingArrowPoints.size(); var147++) {
            int var158 = this.worldToScreenX(this.pendingArrowPoints.get(var147 - 1).x(), var25, var17);
            int var169 = this.worldToScreenY(this.pendingArrowPoints.get(var147 - 1).z(), var27, var19);
            int var180 = this.worldToScreenX(this.pendingArrowPoints.get(var147).x(), var25, var17);
            int var194 = this.worldToScreenY(this.pendingArrowPoints.get(var147).z(), var27, var19);
            this.drawLineThick(var1, var158, var169, var180, var194, var138);
         }

         if (var6 >= var12 && var6 <= var12 + var14 && var7 >= var13 && var7 <= var13 + var15) {
            int var148 = this.worldToScreenX(this.pendingArrowPoints.get(this.pendingArrowPoints.size() - 1).x(), var25, var17);
            int var159 = this.worldToScreenY(this.pendingArrowPoints.get(this.pendingArrowPoints.size() - 1).z(), var27, var19);
            this.drawLineThick(var1, var148, var159, var6, var7, var138);
         }

         for (MapLinePoint var160 : this.pendingArrowPoints) {
            int var170 = this.worldToScreenX(var160.x(), var25, var17);
            int var181 = this.worldToScreenY(var160.z(), var27, var19);
            var1.fill(var170 - 2, var181 - 2, var170 + 2, var181 + 2, -1);
         }
      }

      if (this.airstrikeMode) {
         boolean var139 = var6 >= var12 && var6 <= var12 + var14 && var7 >= var13 && var7 <= var13 + var15;
         if (!this.airstrikePlaced && var139) {
            this.airstrikeWorldX = this.screenToWorldX(var6, var25, var17);
            this.airstrikeWorldZ = this.screenToWorldY(var7, var27, var19);
         }

         int var150 = this.worldToScreenX(this.airstrikeWorldX, var25, var17);
         int var161 = this.worldToScreenY(this.airstrikeWorldZ, var27, var19);
         FLPVSettings var171 = FLPVClientData.settings();
         int var182 = 6;
         if (var171 != null && var171.isUsable() && var171.width() > 0.0) {
            var182 = (int)Math.round(this.airstrikeRadius * (var17 / var171.width()));
         }

         var182 = Math.max(4, var182);
         long var195 = System.currentTimeMillis();
         boolean var242 = isInsideAnyBaseZone(this.airstrikeWorldX, this.airstrikeWorldZ);
         int var259 = var242 ? -61167 : -50384;
         int var273 = var242 ? 1442779409 : 872364848;
         this.drawCircleFill(var1, var150, var161, var182, var273);
         double var289 = var195 % 1600L / 1600.0;
         int var318 = (int)Math.round(var182 * var289);
         int var332 = (int)((1.0 - var289) * 190.0);
         this.drawCircleOutline(var1, var150, var161, var318, var332 << 24 | var259 & 16777215, 2);
         double var348 = var195 % 2400L / 2400.0 * Math.PI * 2.0;

         for (int var371 = 0; var371 < 10; var371++) {
            double var384 = var348 - var371 * 0.075;
            int var399 = (int)(200.0 * (1.0 - var371 / 10.0));
            int var405 = var150 + (int)Math.round(Math.cos(var384) * var182);
            int var409 = var161 + (int)Math.round(Math.sin(var384) * var182);
            this.drawLineThick(var1, var150, var161, var405, var409, var399 << 24 | var259 & 16777215);
         }

         this.drawCircleOutline(var1, var150, var161, var182, var259, 2);
         var1.fill(var150 - 7, var161, var150 - 2, var161 + 1, -1);
         var1.fill(var150 + 3, var161, var150 + 8, var161 + 1, -1);
         var1.fill(var150, var161 - 7, var150 + 1, var161 - 2, -1);
         var1.fill(var150, var161 + 3, var150 + 1, var161 + 8, -1);
         FLPVFont var372 = FLPVFont.get(11.0F);
         String var385 = "R " + (int)this.airstrikeRadius + " М";
         if (var242) {
            var385 = var385 + " [ЗАПРЕТ: ЗОНА БАЗЫ]";
         }

         var372.draw(var9, var385, var150 + var182 + 6, var161 - var372.getLineHeight() / 2, var242 ? -52429 : -11882753);
      }

      FLPVSettings var140 = FLPVClientData.settings();
      double var151 = var140 != null && var140.isUsable() && var140.width() > 0.0 ? var17 / var140.width() : 0.0;
      long var172 = System.currentTimeMillis();

      for (AirstrikeTrack var221 : FLPVClientData.airstrikes()) {
         AirstrikeTrajectory var243 = var221.trajectory();
         int var260 = this.worldToScreenX(var221.startX(), var25, var17);
         int var274 = this.worldToScreenY(var221.startZ(), var27, var19);
         int var290 = this.worldToScreenX(var221.targetX(), var25, var17);
         int var305 = this.worldToScreenY(var221.targetZ(), var27, var19);
         int var319 = var151 > 0.0 ? Math.max(8, (int)Math.round(var221.radius() * var151)) : 14;
         if (var221.isImpacted()) {
            for (int var335 = 0; var335 < 3; var335++) {
               double var351 = (var172 % 1000L / 1000.0 + var335 / 3.0) % 1.0;
               int var375 = (int)Math.round(var319 * var351);
               int var387 = (int)((1.0 - var351) * 220.0);
               if (var375 > 1 && var387 > 6) {
                  this.drawCircleOutline(var1, var290, var305, var375, var387 << 24 | 3056127, 2);
               }
            }

            this.drawCircleFill(var1, var290, var305, var319, 1211015679);
            this.drawCircleOutline(var1, var290, var305, var319, -13721089, 3);
            this.drawCircleOutline(var1, var290, var305, (int)(var319 * 0.65F), 2013246208, 1);
            this.drawFlameIcon(var1, var290, var305, var172);
            FLPVFont var336 = FLPVFont.get(12.0F);
            int var352 = var221.impactSecondsRemaining();
            String var363 = "ЗОНА ПОРАЖЕНИЯ (" + var352 + "с)";
            var336.drawCentered(var9, var363, var290, var305 + 12, -12276737);
         } else {
            for (int var333 = 0; var333 < 3; var333++) {
               double var349 = (var172 % 1500L / 1500.0 + var333 / 3.0) % 1.0;
               int var373 = (int)Math.round(var319 * var349);
               int var386 = (int)((1.0 - var349) * 200.0);
               if (var373 > 1 && var386 > 6) {
                  this.drawCircleOutline(var1, var290, var305, var373, var386 << 24 | 16722464, 2);
               }
            }

            this.drawCircleFill(var1, var290, var305, var319, 687811104);
            this.drawCircleOutline(var1, var290, var305, var319, -855688400, 2);
            byte var334 = 26;
            int var350 = var260;
            int var362 = var274;
            double var374 = Mth.clamp((double)var221.elapsedTicks() / Math.max(1, var221.totalTicks()), 0.0, 1.0);

            for (int var394 = 1; var394 <= var334; var394++) {
               double var400 = (double)var394 / var334;
               Vec3 var410 = var243.positionAt(var243.progress(var400 * var221.totalTicks()));
               int var414 = this.worldToScreenX(var410.x, var25, var17);
               int var77 = this.worldToScreenY(var410.z, var27, var19);
               boolean var78 = var400 <= var374;
               if (var394 % 2 == 1) {
                  this.drawLineThick(var1, var350, var362, var414, var77, var78 ? -50384 : 1718665215);
               }

               if (var394 % 6 == 0) {
                  this.drawArrowHead(var1, var350, var362, var414, var77, var78 ? -4136705 : -2005876737);
               }

               var350 = var414;
               var362 = var77;
            }

            Vec3 var395 = var243.positionAtTick(var221.elapsedTicks());
            int var401 = this.worldToScreenX(var395.x, var25, var17);
            int var406 = this.worldToScreenY(var395.z, var27, var19);
            boolean var411 = var172 % 600L < 300L;
            if (var411) {
               this.drawCircleOutline(var1, var401, var406, 7, -1711326416, 2);
            }

            var1.fill(var401 - 3, var406 - 3, var401 + 4, var406 + 4, -1);
            var1.fill(var401 - 2, var406 - 2, var401 + 3, var406 + 3, -54752);
            FLPVFont var415 = FLPVFont.get(11.0F);
            String var417 = String.format("%.0f СЕК", var221.secondsLeft());
            var415.draw(var9, var417, var401 + 10, var406 - var415.getLineHeight() / 2, -1);
         }
      }

      for (AirstrikeTrack var222 : FLPVClientData.optimisticAirstrikes()) {
         int var244 = this.worldToScreenX(var222.targetX(), var25, var17);
         int var261 = this.worldToScreenY(var222.targetZ(), var27, var19);
         int var275 = var151 > 0.0 ? Math.max(5, (int)Math.round(var222.radius() * var151)) : 8;

         for (int var291 = 0; var291 < 3; var291++) {
            double var306 = (var172 % 1500L / 1500.0 + var291 / 3.0) % 1.0;
            int var337 = (int)Math.round(var275 * var306);
            int var353 = (int)((1.0 - var306) * 200.0);
            if (var337 > 1 && var353 > 6) {
               this.drawCircleOutline(var1, var244, var261, var337, var353 << 24 | 16765514, 2);
            }
         }

         this.drawCircleFill(var1, var244, var261, var275, 872403530);
         this.drawCircleOutline(var1, var244, var261, var275, -855652022, 2);
         FLPVFont var292 = FLPVFont.get(11.0F);
         String var307 = String.format("%.0f СЕК", var222.secondsLeft());
         var292.draw(var9, "ЗАПРОС ПРИНЯТ " + var307, var244 + var275 + 8, var261 - var292.getLineHeight() / 2, -11702);
      }

      String var141 = null;
      Minecraft var152 = Minecraft.getInstance();
      HashSet var162 = new HashSet();
      HashSet var173 = new HashSet();
      if (var152.player != null) {
         var162.add(var152.player.getUUID());
         if (var152.getUser() != null && var152.getUser().getName() != null) {
            var173.add(var152.getUser().getName().toLowerCase(Locale.ROOT));
         }
      }

      ArrayList<LeaderInfo> var184 = new ArrayList<>(FLPVClientData.squadLeaders());
      var184.addAll(FLPVClientData.teammates());

      for (LeaderInfo var223 : var184) {
         if ((var223.uuid() == null || !var162.contains(var223.uuid())) && (var223.name() == null || !var173.contains(var223.name().toLowerCase(Locale.ROOT)))) {
            if (var223.uuid() != null) {
               var162.add(var223.uuid());
            }

            if (var223.name() != null) {
               var173.add(var223.name().toLowerCase(Locale.ROOT));
            }

            int var245 = this.worldToScreenX(var223.x(), var25, var17);
            int var262 = this.worldToScreenY(var223.z(), var27, var19);
            if (var245 >= var12 - 35 && var245 <= var12 + var14 + 35 && var262 >= var13 - 35 && var262 <= var13 + var15 + 35) {
               boolean var276 = var223.uuid() != null && (FLPVClientData.isKnocked(var223.uuid()) || FLPVKnockState.isKnocked(var223.uuid()));
               boolean var293 = false;
               FLPVSquadSnapshot var308 = FLPVClientData.squad();
               if (var308 != null && var308.hasSquad()) {
                  for (FLPVSquadMember var338 : var308.members()) {
                     if (var338.name() != null && var338.name().equalsIgnoreCase(var223.name())) {
                        var293 = true;
                        break;
                     }
                  }
               }

               if (var276) {
                  int var322 = Math.round(18.0F * var122);
                  RenderSystem.enableBlend();
                  var1.blit(ICON_HEARTBEAT, var245 - var322 / 2, var262 - var322 / 2, 0.0F, 0.0F, var322, var322, var322, var322);
               } else {
                  boolean var321 = FLPVClientData.isTeamLeader(var223.uuid()) || FLPVClientData.isTeamLeaderByName(var223.name());
                  boolean var339 = false;
                  int var354 = 0;
                  if (var308 != null && var308.availableSquads() != null) {
                     for (int var364 = 0; var364 < var308.availableSquads().size(); var364++) {
                        FLPVSquadSummary var376 = var308.availableSquads().get(var364);
                        if (var376.leaderName() != null && var376.leaderName().equalsIgnoreCase(var223.name())) {
                           var339 = true;
                           var354 = var364 + 1;
                           break;
                        }
                     }
                  }

                  if (!var339) {
                     for (int var365 = 0; var365 < FLPVClientData.squadLeaders().size(); var365++) {
                        LeaderInfo var377 = FLPVClientData.squadLeaders().get(var365);
                        if (var223.uuid() != null && var223.uuid().equals(var377.uuid())
                           || var223.name() != null && var223.name().equalsIgnoreCase(var377.name())) {
                           var339 = true;
                           if (var354 == 0) {
                              var354 = var365 + 1;
                           }
                           break;
                        }
                     }
                  }

                  boolean var366 = var223.role() != null && var223.role().toLowerCase(Locale.ROOT).contains("medic");
                  float var378 = 0.0F;
                  if (var152.level != null && var223.uuid() != null) {
                     Player var388 = var152.level.getPlayerByUUID(var223.uuid());
                     if (var388 != null) {
                        var378 = Mth.rotLerp(var8, var388.yRotO, var388.getYRot());
                     }
                  }

                  FLPVMapPlayerMarker.drawTeammate(var1, var245, var262, var378, var293, var366, var339, var354, var321, var122);
               }

               if (var293 && Math.abs(var6 - var245) <= Math.round(12.0F * var122) && Math.abs(var7 - var262) <= Math.round(12.0F * var122)) {
                  var141 = var223.name().toUpperCase(Locale.ROOT);
               }
            }
         }
      }

      FLPVMenusDesign.endScissor();
      if (var152.player != null) {
         double var199 = Mth.lerp(var8, var152.player.xOld, var152.player.getX());
         double var246 = Mth.lerp(var8, var152.player.zOld, var152.player.getZ());
         int var277 = this.worldToScreenX(var199, var25, var17);
         int var294 = this.worldToScreenY(var246, var27, var19);
         if (var277 >= var12 - 35 && var277 <= var12 + var14 + 35 && var294 >= var13 - 35 && var294 <= var13 + var15 + 35) {
            boolean var309 = FLPVClientData.isKnocked(var152.player.getUUID()) || FLPVKnockState.isKnocked(var152.player.getUUID());
            RenderSystem.enableBlend();
            if (var309) {
               int var323 = Math.round(18.0F * var122);
               var1.blit(ICON_HEARTBEAT, var277 - var323 / 2, var294 - var323 / 2, 0.0F, 0.0F, var323, var323, var323, var323);
            } else {
               float var324 = Mth.rotLerp(var8, var152.player.yRotO, var152.player.getYRot());
               FLPVMapPlayerMarker.drawSelf(var1, var277, var294, var324, var122);
            }
         }
      }

      if (var6 >= var12
         && var6 <= var12 + var14
         && var7 >= var13
         && var7 <= var13 + var15
         && this.hoveredMarkerRef == null
         && this.hoveredVehicleRef == null
         && var141 == null
         && this.hoveredLineRef == null) {
         double var200 = this.screenToWorldX(var6, var25, var17);
         double var247 = this.screenToWorldY(var7, var27, var19);
         String var278 = "X: " + (int)Math.floor(var200) + "  Z: " + (int)Math.floor(var247);
         FLPVFont var295 = FLPVFont.get(13.0F);
         int var310 = var295.width(var278) + 14;
         byte var325 = 20;
         int var340 = Math.min(var6 + 14, var12 + var14 - var310 - 2);
         int var355 = Math.min(var7 + 18, var13 + var15 - var325 - 2);
         var340 = Math.max(var12 + 2, var340);
         var355 = Math.max(var13 + 2, var355);
         var1.fill(var340, var355, var340 + var310, var355 + var325, -871756786);
         FLPVMenusDesign.drawOutline(var1, var340, var355, var310, var325, 1, -14141878);
         var295.draw(var9, var278, var340 + 7, var355 + (var325 - var295.getLineHeight()) / 2, -1514792);
      }

      for (int var201 = 0; var201 < 10; var201++) {
         int var224 = (int)(var25 + (var201 + 0.5) * var79);
         if (var224 >= var12 && var224 <= var12 + var14) {
            String var248 = String.valueOf((char)(65 + var201));
            var10.drawCentered(var9, var248, var224, var13 - 22, -1);
         }

         int var249 = (int)(var27 + (var201 + 0.5) * var80) - var10.getLineHeight() / 2;
         if (var249 >= var13 - 10 && var249 <= var13 + var15) {
            String var263 = String.valueOf(var201 + 1);
            var10.drawRight(var9, var263, var12 - 8, var249, -1);
         }
      }

      if (this.drawingArrowMode) {
         FLPVFont var202 = FLPVFont.get(12.0F);
         String var225 = "РЕЖИМ РИСОВАНИЯ СТРЕЛКИ (ENTER - ОК, ESC - ОТМЕНА)";
         int var250 = var202.width(var225) + 20;
         byte var264 = 34;
         int var279 = var12 + 12;
         int var296 = var13 + var15 - var264 - 12;
         var1.fill(var279, var296, var279 + var250, var296 + var264, -301331442);
         FLPVMenusDesign.drawOutline(var1, var279, var296, var250, var264, 1, -13721089);
         var202.draw(var9, var225, var279 + 10, var296 + (var264 - var202.getLineHeight()) / 2, -13721089);
      }

      if (this.airstrikeMode) {
         boolean var203 = isInsideAnyBaseZone(this.airstrikeWorldX, this.airstrikeWorldZ);
         FLPVFont var226 = FLPVFont.get(12.0F);
         String var251;
         int var265;
         int var280;
         if (var203) {
            var251 = "⛔ ЦЕЛЬ В ЗОНЕ БАЗЫ! ВЫЗОВ АВИАУДАРА ПО БАЗЕ ЗАПРЕЩЁН! (ВЫБЕРИТЕ ДРУГУЮ ТОЧКУ)";
            var265 = -61167;
            var280 = -48060;
         } else {
            var251 = this.airstrikePlaced
               ? "АВИАУДАР: ENTER - ПОДТВЕРДИТЬ, КОЛЁСО - РАДИУС, ЛКМ - ПЕРЕНЕСТИ, ESC - ОТМЕНА"
               : "АВИАУДАР: ЛКМ - ПОСТАВИТЬ КРУГ, КОЛЁСО - РАДИУС, ESC - ОТМЕНА";
            var265 = -50384;
            var280 = -11882753;
         }

         int var297 = var226.width(var251) + 20;
         byte var311 = 34;
         int var326 = var12 + 12;
         int var342 = var13 + var15 - var311 - 12;
         var1.fill(var326, var342, var326 + var297, var342 + var311, -301331442);
         FLPVMenusDesign.drawOutline(var1, var326, var342, var297, var311, 1, var265);
         var226.draw(var9, var251, var326 + 10, var342 + (var311 - var226.getLineHeight()) / 2, var280);
      }

      if (this.showMapContextMenu) {
         int var204 = this.mapContextX;
         int var227 = this.mapContextY;
         int var252 = (int)(this.width / this.getScale());
         boolean var266 = this.contextMenuMarkerRef != null || this.contextMenuLineRef != null;
         if (var266) {
            short var281 = 160;
            byte var298 = 36;
            if (var204 + var281 > var252) {
               var204 -= var281;
            }

            if (var227 + var298 > 1080) {
               var227 -= var298;
            }

            boolean var312 = var6 >= var204 && var6 <= var204 + var281 && var7 >= var227 && var7 <= var227 + var298;
            var1.fill(var204, var227, var204 + var281, var227 + var298, -183495138);
            FLPVMenusDesign.drawOutline(var1, var204, var227, var281, var298, 2, var312 ? -52429 : -2307672);
            if (var312) {
               var1.fill(var204 + 2, var227 + 2, var204 + var281 - 2, var227 + var298 - 2, -855690445);
            }

            FLPVFont var327 = FLPVFont.get(14.0F);
            var327.drawCentered(var9, "УДАЛИТЬ МЕТКУ", var204 + var281 / 2.0F, var227 + (var298 - var327.getLineHeight()) / 2.0F + 1.0F, var312 ? -1 : -34953);
         } else if (this.dangerSubmenuOpen) {
            MapMarkerType[] var282 = new MapMarkerType[]{
               MapMarkerType.DANGER_APC,
               MapMarkerType.DANGER_SNIPER,
               MapMarkerType.DANGER_ZU,
               MapMarkerType.DANGER_MOTORBIKE,
               MapMarkerType.DANGER_TANK,
               MapMarkerType.DANGER_HELI,
               MapMarkerType.DANGER_INFANTRY
            };
            byte var299 = 26;
            byte var313 = 3;
            short var328 = 210;
            int var343 = var282.length + 1;
            int var357 = var343 * var299 + 12;
            if (var204 + var328 > var252) {
               var204 -= var328;
            }

            if (var227 + var357 > 1080) {
               var227 -= var357;
            }

            var1.fill(var204, var227, var204 + var328, var227 + var357, -234025198);
            FLPVMenusDesign.drawOutline(var1, var204, var227, var328, var357, 1, -1439679411);
            FLPVFont var367 = FLPVFont.get(12.0F);

            for (int var379 = 0; var379 < var282.length; var379++) {
               MapMarkerType var389 = var282[var379];
               int var396 = var227 + 6 + var379 * var299;
               boolean var402 = var6 >= var204 + var313 && var6 <= var204 + var328 - var313 && var7 >= var396 && var7 <= var396 + var299 - 2;
               int var407 = var402 ? -585685446 : -2011817698;
               int var412 = var402 ? -13721089 : 858799181;
               var1.fill(var204 + var313, var396, var204 + var328 - var313, var396 + var299 - 2, var407);
               FLPVMenusDesign.drawOutline(var1, var204 + var313, var396, var328 - var313 * 2, var299 - 2, 1, var412);
               if (var389.icon() != null) {
                  RenderSystem.setShaderColor(1.0F, 0.35F, 0.35F, 1.0F);
                  drawFullTexture(var1, var389.icon(), var204 + var313 + 6, var396 + (var299 - 2 - 16) / 2, 16, 16);
                  RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
               }

               var367.draw(var9, var389.label(), var204 + var313 + 28, var396 + (var299 - 2 - var367.getLineHeight()) / 2 + 1, var402 ? -1 : -2041648);
            }

            int var380 = var227 + 6 + var282.length * var299;
            boolean var390 = var6 >= var204 + var313 && var6 <= var204 + var328 - var313 && var7 >= var380 && var7 <= var380 + var299 - 2;
            var1.fill(var204 + var313, var380, var204 + var328 - var313, var380 + var299 - 2, var390 ? -1441259478 : 1712460824);
            FLPVMenusDesign.drawOutline(var1, var204 + var313, var380, var328 - var313 * 2, var299 - 2, 1, var390 ? -13721089 : 858799181);
            var367.drawCentered(var9, "◀ НАЗАД", var204 + var328 / 2.0F, var380 + (var299 - 2 - var367.getLineHeight()) / 2 + 1, var390 ? -13721089 : -7829368);
         } else if (this.squadSubmenuOpen) {
            boolean var283 = this.isLocalPlayerCommander();
            ArrayList var300 = new ArrayList();
            var300.add(MapMarkerType.MOVE);
            var300.add(MapMarkerType.PING_EYE);
            if (var283) {
               var300.add(MapMarkerType.OBJECTIVE_ATTACK);
            }

            byte var314 = 28;
            short var329 = 180;
            int var344 = var300.size() + 1;
            int var358 = var344 * var314 + 12;
            if (var204 + var329 > var252) {
               var204 -= var329;
            }

            if (var227 + var358 > 1080) {
               var227 -= var358;
            }

            var1.fill(var204, var227, var204 + var329, var227 + var358, -183495138);
            var1.fillGradient(var204 + 2, var227 + 2, var204 + var329 - 2, var227 + var358 - 2, -183099604, -183626982);
            FLPVMenusDesign.drawOutline(var1, var204, var227, var329, var358, 1, -855638017);
            FLPVFont var368 = FLPVFont.get(13.0F);

            for (int var381 = 0; var381 < var300.size(); var381++) {
               MapMarkerType var391 = (MapMarkerType)var300.get(var381);
               int var397 = var227 + 6 + var381 * var314;
               boolean var403 = var6 >= var204 && var6 <= var204 + var329 && var7 >= var397 && var7 <= var397 + var314;
               if (var403) {
                  var1.fill(var204 + 3, var397, var204 + var329 - 3, var397 + var314, -14498466);
               }

               if (var391.icon() != null) {
                  drawFullTexture(var1, var391.icon(), var204 + 8, var397 + (var314 - 16) / 2, 16, 16);
               }

               var368.draw(var9, var391.label(), var204 + 30, var397 + (var314 - var368.getLineHeight()) / 2, var403 ? -1 : -3610);
            }

            int var382 = var227 + 6 + var300.size() * var314;
            boolean var392 = var6 >= var204 && var6 <= var204 + var329 && var7 >= var382 && var7 <= var382 + var314;
            if (var392) {
               var1.fill(var204 + 3, var382, var204 + var329 - 3, var382 + var314, -2010987170);
            }

            var368.draw(var9, "◀ НАЗАД", var204 + 16, var382 + (var314 - var368.getLineHeight()) / 2, var392 ? -1 : -5592406);
         } else {
            byte var284 = 41;
            byte var301 = 41;
            boolean var315 = var6 >= var204 - 20 && var6 <= var204 + 20 && var7 >= var227 - 20 && var7 <= var227 + 20;
            if (var315) {
               var1.fill(var204 - 20, var227 - 20, var204 + 20, var227 + 20, 1157627903);
            }

            int var330 = var315 ? -13721089 : -855638017;
            var1.fill(var204 - 20, var227 - 20, var204 - 12, var227 - 18, var330);
            var1.fill(var204 - 20, var227 - 20, var204 - 18, var227 - 12, var330);
            var1.fill(var204 + 12, var227 - 20, var204 + 20, var227 - 18, var330);
            var1.fill(var204 + 18, var227 - 20, var204 + 20, var227 - 12, var330);
            var1.fill(var204 - 20, var227 + 18, var204 - 12, var227 + 20, var330);
            var1.fill(var204 - 20, var227 + 12, var204 - 18, var227 + 20, var330);
            var1.fill(var204 + 12, var227 + 18, var204 + 20, var227 + 20, var330);
            var1.fill(var204 + 18, var227 + 12, var204 + 20, var227 + 20, var330);
            var9.pushPose();
            var9.translate(var204, var227, 0.0F);
            var9.mulPose(Axis.ZP.rotationDegrees(45.0F));
            int var345 = var315 ? 14 : 12;
            var1.fill(-var345 / 2, -var345 / 2, var345 / 2 + 1, var345 / 2 + 1, -1);
            var9.popPose();
            int var359 = var204 - 20;
            int var369 = var227 - 64;
            boolean var383 = var6 >= var359 && var6 <= var359 + var284 && var7 >= var369 && var7 <= var369 + var301;
            var1.fill(var359, var369, var359 + var284, var369 + var301, var383 ? -182443226 : -183496172);
            FLPVMenusDesign.drawOutline(var1, var359, var369, var284, var301, 1, var383 ? -11699 : -13721089);
            if (var383) {
               var1.fill(var359 + 1, var369 + 1, var359 + var284 - 1, var369 + var301 - 1, 858694143);
            }

            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            drawFullTexture(var1, new ResourceLocation("flpv", "textures/gui/map/strike.png"), var359 + (var284 - 28) / 2, var369 + (var301 - 28) / 2, 28, 28);
            int var393 = var204 - 64;
            int var398 = var227 - 20;
            boolean var404 = var6 >= var393 && var6 <= var393 + var284 && var7 >= var398 && var7 <= var398 + var301;
            var1.fill(var393, var398, var393 + var284, var398 + var301, var404 ? -182443226 : -183496172);
            FLPVMenusDesign.drawOutline(var1, var393, var398, var284, var301, 1, var404 ? -14498466 : -1711276033);
            if (var404) {
               var1.fill(var393 + 1, var398 + 1, var393 + var284 - 1, var398 + var301 - 1, 857916766);
            }

            int var408 = this.getLocalPlayerSquadNumber();
            FLPVFont var413 = FLPVFont.get(21.0F);
            var413.drawCentered(
               var9, String.valueOf(var408), var393 + var284 / 2.0F, var398 + (var301 - var413.getLineHeight()) / 2.0F, var404 ? -7934036 : -14498466
            );
            int var416 = var204 + 23;
            int var418 = var227 - 20;
            boolean var419 = var6 >= var416 && var6 <= var416 + var284 && var7 >= var418 && var7 <= var418 + var301;
            var1.fill(var416, var418, var416 + var284, var418 + var301, var419 ? -182443226 : -183496172);
            FLPVMenusDesign.drawOutline(var1, var416, var418, var284, var301, 1, var419 ? -1096636 : -1711276033);
            if (var419) {
               var1.fill(var416 + 1, var418 + 1, var416 + var284 - 1, var418 + var301 - 1, 871318596);
            }

            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            drawFullTexture(var1, new ResourceLocation("flpv", "textures/gui/map/pehota.png"), var416 + (var284 - 24) / 2, var418 + (var301 - 24) / 2, 24, 24);
         }
      }

      if (var141 != null) {
         this.drawTacticalTooltip(var1, var6, var7, List.of(var141));
      } else if (this.hoveredMarkerRef != null) {
         ArrayList var205 = new ArrayList();
         long var228 = System.currentTimeMillis();
         long var267 = Math.max(0L, (var228 - this.hoveredMarkerRef.createdAtMillis()) / 1000L);
         String var302 = var267 + " СЕК. НАЗАД";
         if (this.hoveredMarkerRef.type() == MapMarkerType.OBJECTIVE_ATTACK) {
            var205.add("ПРИКАЗ: АТАКА");
            var205.add(var302);
         } else if (this.hoveredMarkerRef.type() == MapMarkerType.OBJECTIVE_DEFEND) {
            var205.add("ПРИКАЗ: ОБОРОНА");
            var205.add(var302);
         } else if (this.hoveredMarkerRef.type() == MapMarkerType.PING_EYE) {
            var205.add("ОСМОТР");
            var205.add("АВТОР: " + this.hoveredMarkerRef.owner().toUpperCase(Locale.ROOT));
            var205.add(var302);
         } else if (this.hoveredMarkerRef.type() == MapMarkerType.SQUAD_RHOMBUS) {
            var205.add("МЕТКА ОТРЯДА" + (this.hoveredMarkerRef.squadId() > 0 ? " #" + this.hoveredMarkerRef.squadId() : ""));
            var205.add("АВТОР: " + this.hoveredMarkerRef.owner().toUpperCase(Locale.ROOT));
            var205.add(var302);
         } else if (this.hoveredMarkerRef.type() == MapMarkerType.MOVE) {
            var205.add("ДВИЖЕНИЕ (ОТРЯД)");
            var205.add("АВТОР: " + this.hoveredMarkerRef.owner().toUpperCase(Locale.ROOT));
            var205.add(var302);
         } else if (this.hoveredMarkerRef.type() == MapMarkerType.SKULL) {
            var205.add("МЕСТО СМЕРТИ");
            var205.add(this.hoveredMarkerRef.owner().toUpperCase(Locale.ROOT));
            var205.add(var302);
         } else {
            var205.add("ОПАСНОСТЬ: " + this.hoveredMarkerRef.type().label());
            if (!this.hoveredMarkerRef.name().isBlank()) {
               var205.add(this.hoveredMarkerRef.name().toUpperCase(Locale.ROOT));
            }

            var205.add("АВТОР: " + this.hoveredMarkerRef.owner().toUpperCase(Locale.ROOT));
            var205.add(var302);
         }

         this.drawTacticalTooltip(var1, var6, var7, var205);
      } else if (this.hoveredLineRef != null) {
         this.drawTacticalTooltip(var1, var6, var7, List.of("СТРЕЛКА", "АВТОР: " + this.hoveredLineRef.owner().toUpperCase(Locale.ROOT)));
      }
   }

   private void drawMultilineWarning(GuiGraphics var1, String var2, int var3, int var4, int var5, FLPVFont var6) {
      String[] var7 = var2.split(" ");
      StringBuilder var8 = new StringBuilder();
      int var9 = var4;

      for (String var13 : var7) {
         if (var13.contains("\n")) {
            String[] var14 = var13.split("\n");

            for (int var15 = 0; var15 < var14.length; var15++) {
               if (var15 > 0 && var8.length() > 0) {
                  var6.draw(var1.pose(), var8.toString(), var3, var9, -7699842);
                  var9 += var6.getLineHeight() + 4;
                  var8 = new StringBuilder();
               }

               if (var6.width(var8 + " " + var14[var15]) > var5) {
                  var6.draw(var1.pose(), var8.toString(), var3, var9, -7699842);
                  var9 += var6.getLineHeight() + 4;
                  var8 = new StringBuilder(var14[var15]);
               } else {
                  if (var8.length() > 0) {
                     var8.append(" ");
                  }

                  var8.append(var14[var15]);
               }
            }
         } else if (var6.width(var8 + " " + var13) > var5) {
            var6.draw(var1.pose(), var8.toString(), var3, var9, -7699842);
            var9 += var6.getLineHeight() + 4;
            var8 = new StringBuilder(var13);
         } else {
            if (var8.length() > 0) {
               var8.append(" ");
            }

            var8.append(var13);
         }
      }

      if (var8.length() > 0) {
         var6.draw(var1.pose(), var8.toString(), var3, var9, -7699842);
      }
   }

   @Override
   protected boolean onMenuMouseClicked(int var1, int var2, int var3) {
      int var4 = (int)(this.width / this.getScale());
      if (this.showLeaderLeaveWarning) {
         short var24 = 500;
         short var28 = 160;
         int var31 = var4 / 2 - var24 / 2;
         int var37 = 540 - var28 / 2;
         byte var43 = 120;
         byte var47 = 34;
         int var52 = var4 / 2 - var43 / 2;
         int var56 = var37 + var28 - var47 - 18;
         if (var3 == 0 && var1 >= var52 && var1 <= var52 + var43 && var2 >= var56 && var2 <= var56 + var47) {
            this.showLeaderLeaveWarning = false;
         }

         return true;
      } else if (this.showDangerInput) {
         short var23 = 400;
         short var27 = 160;
         int var30 = var4 / 2 - var23 / 2;
         int var36 = 540 - var27 / 2;
         byte var42 = 100;
         byte var46 = 28;
         int var51 = var36 + var27 - var46 - 16;
         if (var3 == 0) {
            int var55 = var30 + 40;
            if (var1 >= var55 && var1 <= var55 + var42 && var2 >= var51 && var2 <= var51 + var46) {
               this.playMapClickSound();
               String var61 = this.dangerInputText.trim().toUpperCase();
               FLPVNetwork.CHANNEL
                  .sendToServer(
                     new MarkerCreateRequestPacket(MapMarkerType.DANGER, this.mapContextWorldX, this.mapContextWorldZ, var61, MarkerTtl.TWO_MINUTES.ordinal())
                  );
               this.showDangerInput = false;
               this.dangerInputText = "";
            }

            int var62 = var30 + var23 - var42 - 40;
            if (var1 >= var62 && var1 <= var62 + var42 && var2 >= var51 && var2 <= var51 + var46) {
               this.playMapClickSound();
               this.showDangerInput = false;
               this.dangerInputText = "";
            }
         }

         return true;
      } else if (this.showMapContextMenu) {
         if (var3 == 0) {
            int var22 = this.mapContextX;
            int var26 = this.mapContextY;
            boolean var29 = this.contextMenuMarkerRef != null || this.contextMenuLineRef != null;
            if (var29) {
               short var32 = 160;
               byte var38 = 36;
               if (var22 + var32 > var4) {
                  var22 -= var32;
               }

               if (var26 + var38 > 1080) {
                  var26 -= var38;
               }

               if (var1 >= var22 && var1 <= var22 + var32 && var2 >= var26 && var2 <= var26 + var38) {
                  this.playMapClickSound();
                  if (this.contextMenuMarkerRef != null) {
                     FLPVNetwork.CHANNEL.sendToServer(new ElementDeleteRequestPacket(this.contextMenuMarkerRef.id(), false));
                  } else if (this.contextMenuLineRef != null) {
                     FLPVNetwork.CHANNEL.sendToServer(new ElementDeleteRequestPacket(this.contextMenuLineRef.id(), true));
                  }
               }
            } else if (this.dangerSubmenuOpen) {
               MapMarkerType[] var33 = new MapMarkerType[]{
                  MapMarkerType.DANGER_APC,
                  MapMarkerType.DANGER_SNIPER,
                  MapMarkerType.DANGER_ZU,
                  MapMarkerType.DANGER_MOTORBIKE,
                  MapMarkerType.DANGER_TANK,
                  MapMarkerType.DANGER_HELI,
                  MapMarkerType.DANGER_INFANTRY
               };
               byte var39 = 26;
               short var10 = 210;
               int var48 = var33.length + 1;
               int var12 = var48 * var39 + 12;
               if (var22 + var10 > var4) {
                  var22 -= var10;
               }

               if (var26 + var12 > 1080) {
                  var26 -= var12;
               }

               for (int var57 = 0; var57 < var33.length; var57++) {
                  int var14 = var26 + 6 + var57 * var39;
                  if (var1 >= var22 && var1 <= var22 + var10 && var2 >= var14 && var2 <= var14 + var39) {
                     this.playMapClickSound();
                     MapMarkerType var66 = var33[var57];
                     FLPVNetwork.CHANNEL
                        .sendToServer(new MarkerCreateRequestPacket(var66, this.mapContextWorldX, this.mapContextWorldZ, "", MarkerTtl.TWO_MINUTES.ordinal()));
                     this.showMapContextMenu = false;
                     this.dangerSubmenuOpen = false;
                     return true;
                  }
               }

               int var58 = var26 + 6 + var33.length * var39;
               if (var1 >= var22 && var1 <= var22 + var10 && var2 >= var58 && var2 <= var58 + var39) {
                  this.playMapClickSound();
                  this.dangerSubmenuOpen = false;
                  return true;
               }
            } else if (this.squadSubmenuOpen) {
               boolean var34 = this.isLocalPlayerCommander();
               ArrayList var40 = new ArrayList();
               var40.add(MapMarkerType.MOVE);
               var40.add(MapMarkerType.PING_EYE);
               if (var34) {
                  var40.add(MapMarkerType.OBJECTIVE_ATTACK);
               }

               byte var44 = 28;
               short var49 = 180;
               int var53 = var40.size() + 1;
               int var59 = var53 * var44 + 12;
               if (var22 + var49 > var4) {
                  var22 -= var49;
               }

               if (var26 + var59 > 1080) {
                  var26 -= var59;
               }

               for (int var63 = 0; var63 < var40.size(); var63++) {
                  int var67 = var26 + 6 + var63 * var44;
                  if (var1 >= var22 && var1 <= var22 + var49 && var2 >= var67 && var2 <= var67 + var44) {
                     this.playMapClickSound();
                     MapMarkerType var16 = (MapMarkerType)var40.get(var63);
                     FLPVNetwork.CHANNEL
                        .sendToServer(new MarkerCreateRequestPacket(var16, this.mapContextWorldX, this.mapContextWorldZ, "", MarkerTtl.TWO_MINUTES.ordinal()));
                     this.showMapContextMenu = false;
                     this.squadSubmenuOpen = false;
                     return true;
                  }
               }

               int var64 = var26 + 6 + var40.size() * var44;
               if (var1 >= var22 && var1 <= var22 + var49 && var2 >= var64 && var2 <= var64 + var44) {
                  this.playMapClickSound();
                  this.squadSubmenuOpen = false;
                  return true;
               }
            } else {
               Minecraft var35 = Minecraft.getInstance();
               int var41 = var22 - 20;
               int var45 = var26 - 64;
               if (var1 >= var41 && var1 <= var41 + 41 && var2 >= var45 && var2 <= var45 + 41) {
                  this.playMapClickSound();
                  if (!this.isLocalPlayerCommander()) {
                     if (var35.player != null) {
                        var35.player.displayClientMessage(Component.literal("§cВы не командир!"), false);
                     }

                     this.showMapContextMenu = false;
                     return true;
                  }

                  if (isInsideAnyBaseZone(this.mapContextWorldX, this.mapContextWorldZ)) {
                     if (var35.player != null) {
                        var35.player.displayClientMessage(Component.literal("§cНельзя нанести авиаудар по базе!"), true);
                     }

                     this.showMapContextMenu = false;
                     return true;
                  }

                  this.airstrikeMode = true;
                  this.airstrikePlaced = true;
                  this.airstrikeWorldX = this.mapContextWorldX;
                  this.airstrikeWorldZ = this.mapContextWorldZ;
                  this.showMapContextMenu = false;
                  return true;
               }

               if (var1 >= var22 - 20 && var1 <= var22 + 20 && var2 >= var26 - 20 && var2 <= var26 + 20) {
                  this.playMapClickSound();
                  if (!this.isLocalPlayerSquadLeaderOrCommander()) {
                     if (var35.player != null) {
                        var35.player.displayClientMessage(Component.literal("§cВы не командир отряда!"), false);
                     }

                     this.showMapContextMenu = false;
                     return true;
                  }

                  FLPVNetwork.CHANNEL
                     .sendToServer(
                        new MarkerCreateRequestPacket(
                           MapMarkerType.SQUAD_RHOMBUS, this.mapContextWorldX, this.mapContextWorldZ, "", MarkerTtl.TWO_MINUTES.ordinal()
                        )
                     );
                  this.showMapContextMenu = false;
                  return true;
               }

               int var50 = var22 - 64;
               int var54 = var26 - 20;
               if (var1 >= var50 && var1 <= var50 + 41 && var2 >= var54 && var2 <= var54 + 41) {
                  this.playMapClickSound();
                  if (!this.isLocalPlayerSquadLeaderOrCommander()) {
                     if (var35.player != null) {
                        var35.player.displayClientMessage(Component.literal("§cВы не командир отряда!"), false);
                     }

                     this.showMapContextMenu = false;
                     return true;
                  }

                  this.squadSubmenuOpen = true;
                  return true;
               }

               int var60 = var22 + 23;
               int var65 = var26 - 20;
               if (var1 >= var60 && var1 <= var60 + 41 && var2 >= var65 && var2 <= var65 + 41) {
                  this.playMapClickSound();
                  this.dangerSubmenuOpen = true;
                  return true;
               }
            }
         }

         this.showMapContextMenu = false;
         this.dangerSubmenuOpen = false;
         this.squadSubmenuOpen = false;
         return true;
      } else {
         if (var3 == 0) {
            this.squadNameFocused = false;
            this.renameFocused = false;

            for (FLPVMainMenuScreen.ClickTarget var6 : this.clickTargets) {
               if (var6.contains(var1, var2)) {
                  this.playSelectSound();
                  var6.action.run();
                  return true;
               }
            }
         }

         if (var1 >= this.innerMapX() && var1 <= this.innerMapX() + this.innerMapW() && var2 >= this.innerMapY() && var2 <= this.innerMapY() + this.innerMapH()
            )
          {
            int var21 = this.innerMapX();
            int var25 = this.innerMapY();
            int var7 = this.innerMapW();
            int var8 = this.innerMapH();
            double var9 = var21 + (var7 - var7 * this.mapZoom) / 2.0 + this.mapPanX;
            double var11 = var25 + (var8 - var8 * this.mapZoom) / 2.0 + this.mapPanY;
            double var13 = var7 * this.mapZoom;
            double var15 = var8 * this.mapZoom;
            if (var3 == 1) {
               this.playMapClickSound();
               if (this.airstrikeMode) {
                  double var69 = this.screenToWorldX(var1, var9, var13);
                  double var71 = this.screenToWorldY(var2, var11, var15);
                  if (isInsideAnyBaseZone(var69, var71)) {
                     if (Minecraft.getInstance().player != null) {
                        Minecraft.getInstance().player.displayClientMessage(Component.literal("§cНельзя нанести авиаудар по базе!"), true);
                     }

                     return true;
                  }

                  this.airstrikeWorldX = var69;
                  this.airstrikeWorldZ = var71;
                  this.airstrikePlaced = true;
                  return true;
               }

               this.showMapContextMenu = true;
               this.dangerSubmenuOpen = false;
               this.squadSubmenuOpen = false;
               this.mapContextX = var1;
               this.mapContextY = var2;
               this.mapContextWorldX = this.screenToWorldX(var1, var9, var13);
               this.mapContextWorldZ = this.screenToWorldY(var2, var11, var15);
               this.contextMenuMarkerRef = this.hoveredMarkerRef;
               this.contextMenuLineRef = this.hoveredLineRef;
               return true;
            }

            if (var3 == 0) {
               if (this.airstrikeMode) {
                  double var68 = this.screenToWorldX(var1, var9, var13);
                  double var70 = this.screenToWorldY(var2, var11, var15);
                  if (isInsideAnyBaseZone(var68, var70)) {
                     if (Minecraft.getInstance().player != null) {
                        Minecraft.getInstance().player.displayClientMessage(Component.literal("§cНельзя нанести авиаудар по базе!"), true);
                     }

                     return true;
                  }

                  this.airstrikeWorldX = var68;
                  this.airstrikeWorldZ = var70;
                  this.airstrikePlaced = true;
                  return true;
               }

               if (this.drawingArrowMode) {
                  double var17 = this.screenToWorldX(var1, var9, var13);
                  double var19 = this.screenToWorldY(var2, var11, var15);
                  this.pendingArrowPoints.add(new MapLinePoint(var17, var19));
                  return true;
               }

               this.mapDragging = true;
               this.lastDragMouseX = var1;
               this.lastDragMouseY = var2;
               return true;
            }
         }

         return false;
      }
   }

   @Override
   protected boolean onMenuMouseDragged(int var1, int var2, int var3, double var4, double var6) {
      if (this.mapDragging && var3 == 0) {
         this.showMapContextMenu = false;
         this.targetPanX += var4;
         this.targetPanY += var6;
         this.mapPanX += var4;
         this.mapPanY += var6;
         double var8 = this.innerMapW() * this.mapZoom;
         double var10 = this.innerMapH() * this.mapZoom;
         double var12 = Math.max(0.0, (var8 - this.innerMapW()) / 2.0);
         double var14 = Math.max(0.0, (var10 - this.innerMapH()) / 2.0);
         this.mapPanX = Mth.clamp(this.mapPanX, -var12, var12);
         this.mapPanY = Mth.clamp(this.mapPanY, -var14, var14);
         this.targetPanX = Mth.clamp(this.targetPanX, -var12, var12);
         this.targetPanY = Mth.clamp(this.targetPanY, -var14, var14);
         return true;
      } else {
         return super.onMenuMouseDragged(var1, var2, var3, var4, var6);
      }
   }

   @Override
   protected boolean onMenuMouseReleased(int var1, int var2, int var3) {
      if (var3 == 0 && this.mapDragging) {
         this.mapDragging = false;
         return true;
      } else {
         return super.onMenuMouseReleased(var1, var2, var3);
      }
   }

   @Override
   protected boolean onMenuMouseScrolled(int var1, int var2, double var3) {
      if (var1 >= this.panel2X && var1 <= this.panel2X + this.panel2W && var2 >= this.panel2Y && var2 <= this.panel2Y + this.panel2H && this.spawns.size() > 2) {
         if (var3 < 0.0) {
            this.spawnScrollIndex = Math.min(this.spawnScrollIndex + 1, this.spawns.size() - 2);
         } else if (var3 > 0.0) {
            this.spawnScrollIndex = Math.max(0, this.spawnScrollIndex - 1);
         }

         return true;
      } else if (var1 < this.mapBoxX || var1 > this.mapBoxX + this.mapBoxW || var2 < this.mapBoxY || var2 > this.mapBoxY + this.mapBoxH) {
         return super.onMenuMouseScrolled(var1, var2, var3);
      } else if (this.airstrikeMode) {
         this.airstrikeRadius = (float)Mth.clamp(this.airstrikeRadius + (var3 > 0.0 ? 2.0 : -2.0), 8.0, 60.0);
         return true;
      } else {
         this.showMapContextMenu = false;
         double var5 = this.targetZoom;
         double var7 = var3 > 0.0 ? 1.25 : 0.8;
         this.targetZoom = Mth.clamp(this.targetZoom * var7, 1.0, 50.0);
         if (this.targetZoom != var5) {
            int var9 = this.innerMapX();
            int var10 = this.innerMapY();
            int var11 = this.innerMapW();
            int var12 = this.innerMapH();
            double var13 = var9 + var11 / 2.0;
            double var15 = var10 + var12 / 2.0;
            double var17 = this.targetZoom / var5;
            this.targetPanX = (this.targetPanX - (var1 - var13)) * var17 + (var1 - var13);
            this.targetPanY = (this.targetPanY - (var2 - var15)) * var17 + (var2 - var15);
            double var19 = var11 * this.targetZoom;
            double var21 = var12 * this.targetZoom;
            double var23 = Math.max(0.0, (var19 - var11) / 2.0);
            double var25 = Math.max(0.0, (var21 - var12) / 2.0);
            this.targetPanX = Mth.clamp(this.targetPanX, -var23, var23);
            this.targetPanY = Mth.clamp(this.targetPanY, -var25, var25);
         }

         return true;
      }
   }

   @Override
   public boolean keyPressed(int var1, int var2, int var3) {
      if (!this.squadNameFocused && ClientEvents.TOGGLE.matches(var1, var2)) {
         Minecraft var5 = Minecraft.getInstance();
         var5.setScreen(null);
         ClientEvents.toggleTablet();
         return true;
      } else if (this.squadNameFocused) {
         if (var1 == 259) {
            if (!this.squadNameInput.isEmpty()) {
               this.squadNameInput = this.squadNameInput.substring(0, this.squadNameInput.length() - 1);
            }

            return true;
         } else if (var1 != 257 && var1 != 335) {
            if (var1 == 256) {
               this.squadNameFocused = false;
               return true;
            } else {
               return true;
            }
         } else {
            if (!this.squadNameInput.trim().isEmpty()) {
               FLPVNetwork.CHANNEL.sendToServer(new SquadActionRequestPacket(SquadActionRequestPacket.Action.CREATE, this.squadNameInput.trim()));
               this.squadNameInput = "";
               this.squadNameFocused = false;
            }

            return true;
         }
      } else if (this.renameFocused) {
         if (var1 == 259) {
            if (!this.renameInput.isEmpty()) {
               this.renameInput = this.renameInput.substring(0, this.renameInput.length() - 1);
            }

            return true;
         } else if (var1 != 257 && var1 != 335) {
            if (var1 == 256) {
               this.renameFocused = false;
               this.renameMode = false;
               return true;
            } else {
               return true;
            }
         } else {
            if (!this.renameInput.trim().isEmpty()) {
               FLPVNetwork.CHANNEL.sendToServer(new SquadActionRequestPacket(SquadActionRequestPacket.Action.RENAME, this.renameInput.trim()));
               this.renameInput = "";
               this.renameMode = false;
               this.renameFocused = false;
            }

            return true;
         }
      } else if (this.showDangerInput) {
         if (var1 == 259) {
            if (!this.dangerInputText.isEmpty()) {
               this.dangerInputText = this.dangerInputText.substring(0, this.dangerInputText.length() - 1);
            }

            return true;
         } else if (var1 == 257 || var1 == 335) {
            String var4 = this.dangerInputText.trim().toUpperCase();
            FLPVNetwork.CHANNEL
               .sendToServer(
                  new MarkerCreateRequestPacket(MapMarkerType.DANGER, this.mapContextWorldX, this.mapContextWorldZ, var4, MarkerTtl.TWO_MINUTES.ordinal())
               );
            this.showDangerInput = false;
            this.dangerInputText = "";
            return true;
         } else if (var1 == 256) {
            this.showDangerInput = false;
            this.dangerInputText = "";
            return true;
         } else {
            return true;
         }
      } else {
         if (this.drawingArrowMode) {
            if (var1 == 257 || var1 == 335) {
               if (this.pendingArrowPoints.size() >= 2) {
                  FLPVNetwork.CHANNEL
                     .sendToServer(new LineCreateRequestPacket(new ArrayList<>(this.pendingArrowPoints), "СТРЕЛКА", MarkerTtl.TWO_MINUTES.ordinal()));
               }

               this.drawingArrowMode = false;
               this.pendingArrowPoints.clear();
               return true;
            }

            if (var1 == 256) {
               this.drawingArrowMode = false;
               this.pendingArrowPoints.clear();
               return true;
            }
         }

         if (this.airstrikeMode) {
            if (var1 == 257 || var1 == 335) {
               if (this.airstrikePlaced) {
                  if (isInsideAnyBaseZone(this.airstrikeWorldX, this.airstrikeWorldZ)) {
                     if (Minecraft.getInstance().player != null) {
                        Minecraft.getInstance().player.displayClientMessage(Component.literal("§cЗАПРЕЩЕНО НАНОСИТЬ АВИАУДАР ПО БАЗЕ!"), true);
                     }

                     return true;
                  }

                  FLPVNetwork.CHANNEL.sendToServer(new FLPVAirstrikeRequestPacket(this.airstrikeWorldX, this.airstrikeWorldZ, this.airstrikeRadius));
                  FLPVClientData.addOptimisticAirstrike(this.airstrikeWorldX, this.airstrikeWorldZ, this.airstrikeRadius);
                  this.airstrikeMode = false;
                  this.airstrikePlaced = false;
               } else if (Minecraft.getInstance().player != null) {
                  Minecraft.getInstance().player.displayClientMessage(Component.literal("§cСНАЧАЛА ПОСТАВЬТЕ КРУГ ЛКМ ПО КАРТЕ."), true);
               }

               return true;
            }

            if (var1 == 256) {
               this.airstrikeMode = false;
               this.airstrikePlaced = false;
               return true;
            }
         }

         if (var1 == 256) {
            this.onClose();
            return true;
         } else {
            return super.keyPressed(var1, var2, var3);
         }
      }
   }

   public boolean charTyped(char var1, int var2) {
      if (this.squadNameFocused) {
         if (this.squadNameInput.length() < 24 && var1 >= ' ') {
            this.squadNameInput = this.squadNameInput + var1;
         }

         return true;
      } else if (this.showDangerInput) {
         if (this.dangerInputText.length() < 24 && var1 >= ' ') {
            this.dangerInputText = this.dangerInputText + var1;
         }

         return true;
      } else if (this.renameFocused) {
         if (this.renameInput.length() < 24 && var1 >= ' ') {
            this.renameInput = this.renameInput + var1;
         }

         return true;
      } else {
         return super.charTyped(var1, var2);
      }
   }

   private boolean isCategoryRole(String var1) {
      return var1.equals("ПОДДЕРЖКА")
         || var1.equals("ШТУРМ")
         || var1.equals("РАЗВЕДКА")
         || var1.equals("ИНЖЕНЕРИЯ")
         || var1.equals("КОМАНДОВАНИЕ")
         || var1.equals("ЭЛИТА")
         || var1.equals("КОМАНДИР");
   }

   private String getMemberRoleLabel(FLPVSquadMember var1) {
      return var1.leader() ? "КОМАНДИР" : "БОЕЦ";
   }

   private boolean isSquadOrTeamLeader() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player == null) {
         return false;
      } else if (FLPVClientData.isTeamLeader(var1.player.getUUID())) {
         return true;
      } else {
         String var2 = FLPVClientData.getOwnSquadLeaderName();
         return var2 != null && var2.equalsIgnoreCase(var1.getUser().getName());
      }
   }

   private boolean canCallAirstrike() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player == null) {
         return false;
      } else {
         return var1.player.hasPermissions(2)
            ? true
            : FLPVClientData.isTeamLeader(var1.player.getUUID())
               || FLPVClientData.isTeamLeaderByName(var1.player.getGameProfile().getName())
               || FLPVClientData.localPlayerIsTeamLeader;
      }
   }

   private void drawCircleFill(GuiGraphics var1, int var2, int var3, int var4, int var5) {
      if (var4 > 0) {
         for (int var6 = -var4; var6 <= var4; var6++) {
            int var7 = (int)Math.sqrt((double)var4 * var4 - (double)var6 * var6);
            if (var7 > 0) {
               var1.fill(var2 - var7, var3 + var6, var2 + var7, var3 + var6 + 1, var5);
            }
         }
      }
   }

   private void drawCircleOutline(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
      if (var4 > 0) {
         int var7 = Math.max(32, var4 * 4);

         for (int var8 = 0; var8 < var7; var8++) {
            double var9 = (Math.PI * 2) * var8 / var7;
            int var11 = var2 + (int)Math.round(Math.cos(var9) * var4);
            int var12 = var3 + (int)Math.round(Math.sin(var9) * var4);
            var1.fill(var11, var12, var11 + var6, var12 + var6, var5);
         }
      }
   }

   private void drawFlameIcon(GuiGraphics var1, int var2, int var3, long var4) {
      float var6 = (float)Math.sin(var4 % 800L / 800.0 * Math.PI * 2.0) * 0.5F + 0.5F;
      float var7 = (float)Math.cos(var4 % 350L / 350.0 * Math.PI * 2.0) * 0.5F + 0.5F;
      this.drawCircleFill(var1, var2, var3, (int)(14.0F + var6 * 4.0F), 1143906815);
      this.drawCircleFill(var1, var2, var3, (int)(9.0F + var7 * 2.0F), 1999544831);
      this.drawCircleFill(var1, var2, var3, 6, -1426076672);
      int var8 = (int)(var3 - 11 - var6 * 3.0F);
      int var9 = var3 + 6;
      var1.fill(var2 - 5, var3 - 1, var2 + 6, var9, -13721089);
      var1.fill(var2 - 4, var3 - 5, var2 + 5, var3 - 1, -13721089);
      var1.fill(var2 - 3, var3 - 8, var2 + 4, var3 - 5, -13721089);
      var1.fill(var2 - 2, var8 + 2, var2 + 3, var3 - 8, -13721089);
      var1.fill(var2 - 1, var8, var2 + 2, var8 + 2, -13721089);
      var1.fill(var2 - 3, var3 + 1, var2 + 4, var9 - 1, -13312);
      var1.fill(var2 - 2, var3 - 3, var2 + 3, var3 + 1, -6656);
      var1.fill(var2 - 1, var3 - 6, var2 + 2, var3 - 3, -2144);
      var1.fill(var2, var3 - 8, var2 + 1, var3 - 6, -1);
   }

   private int worldToScreenX(double var1, double var3, double var5) {
      FLPVSettings var7 = FLPVClientData.settings();
      double var8 = var7 != null && var7.isUsable() && var7.width() > 0.0 ? (var1 - var7.minX()) / var7.width() : (var1 + 1000.0) / 2000.0;
      return (int)Math.round(var3 + var8 * var5);
   }

   private int worldToScreenY(double var1, double var3, double var5) {
      FLPVSettings var7 = FLPVClientData.settings();
      double var8 = var7 != null && var7.isUsable() && var7.height() > 0.0 ? (var1 - var7.minZ()) / var7.height() : (var1 + 1000.0) / 2000.0;
      return (int)Math.round(var3 + var8 * var5);
   }

   private double screenToWorldX(double var1, double var3, double var5) {
      FLPVSettings var7 = FLPVClientData.settings();
      double var8 = (var1 - var3) / var5;
      return var7 != null && var7.isUsable() && var7.width() > 0.0 ? var7.minX() + var8 * var7.width() : var8 * 2000.0 - 1000.0;
   }

   private double screenToWorldY(double var1, double var3, double var5) {
      FLPVSettings var7 = FLPVClientData.settings();
      double var8 = (var1 - var3) / var5;
      return var7 != null && var7.isUsable() && var7.height() > 0.0 ? var7.minZ() + var8 * var7.height() : var8 * 2000.0 - 1000.0;
   }

   private boolean isPointNearSegment(double var1, double var3, double var5, double var7, double var9, double var11, double var13) {
      double var15 = (var9 - var5) * (var9 - var5) + (var11 - var7) * (var11 - var7);
      if (var15 == 0.0) {
         return Math.sqrt((var1 - var5) * (var1 - var5) + (var3 - var7) * (var3 - var7)) <= var13;
      } else {
         double var17 = ((var1 - var5) * (var9 - var5) + (var3 - var7) * (var11 - var7)) / var15;
         var17 = Math.max(0.0, Math.min(1.0, var17));
         double var19 = var5 + var17 * (var9 - var5);
         double var21 = var7 + var17 * (var11 - var7);
         double var23 = Math.sqrt((var1 - var19) * (var1 - var19) + (var3 - var21) * (var3 - var21));
         return var23 <= var13;
      }
   }

   private static int computeOutCode(double var0, double var2, double var4, double var6, double var8, double var10) {
      byte var12 = 0;
      if (var0 < var4) {
         var12 |= 1;
      } else if (var0 > var8) {
         var12 |= 2;
      }

      if (var2 < var6) {
         var12 |= 8;
      } else if (var2 > var10) {
         var12 |= 4;
      }

      return var12;
   }

   private static boolean clipLine(double[] var0, double var1, double var3, double var5, double var7) {
      double var9 = var0[0];
      double var11 = var0[1];
      double var13 = var0[2];
      double var15 = var0[3];
      int var17 = computeOutCode(var9, var11, var1, var3, var5, var7);
      int var18 = computeOutCode(var13, var15, var1, var3, var5, var7);
      boolean var19 = false;

      for (int var20 = 0; var20 < 10; var20++) {
         if ((var17 | var18) == 0) {
            var19 = true;
            break;
         }

         if ((var17 & var18) != 0) {
            break;
         }

         double var21 = 0.0;
         double var23 = 0.0;
         int var25 = var17 != 0 ? var17 : var18;
         double var26 = var13 - var9;
         double var28 = var15 - var11;
         if ((var25 & 4) != 0) {
            if (Math.abs(var28) < 1.0E-6) {
               break;
            }

            var21 = var9 + var26 * (var7 - var11) / var28;
            var23 = var7;
         } else if ((var25 & 8) != 0) {
            if (Math.abs(var28) < 1.0E-6) {
               break;
            }

            var21 = var9 + var26 * (var3 - var11) / var28;
            var23 = var3;
         } else if ((var25 & 2) != 0) {
            if (Math.abs(var26) < 1.0E-6) {
               break;
            }

            var23 = var11 + var28 * (var5 - var9) / var26;
            var21 = var5;
         } else if ((var25 & 1) != 0) {
            if (Math.abs(var26) < 1.0E-6) {
               break;
            }

            var23 = var11 + var28 * (var1 - var9) / var26;
            var21 = var1;
         }

         if (var25 == var17) {
            var9 = var21;
            var11 = var23;
            var17 = computeOutCode(var21, var23, var1, var3, var5, var7);
         } else {
            var13 = var21;
            var15 = var23;
            var18 = computeOutCode(var21, var23, var1, var3, var5, var7);
         }
      }

      if (var19) {
         var0[0] = var9;
         var0[1] = var11;
         var0[2] = var13;
         var0[3] = var15;
         return true;
      } else {
         return false;
      }
   }

   private void drawLineThick(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
      int var7 = this.innerMapX();
      int var8 = this.innerMapY();
      int var9 = this.innerMapW();
      int var10 = this.innerMapH();
      double[] var11 = new double[]{var2, var3, var4, var5};
      if (clipLine(var11, var7 - 10, var8 - 10, var7 + var9 + 10, var8 + var10 + 10)) {
         double var12 = var11[0];
         double var14 = var11[1];
         double var16 = var11[2];
         double var18 = var11[3];
         double var20 = var16 - var12;
         double var22 = var18 - var14;
         double var24 = Math.hypot(var20, var22);
         if (!(var24 < 0.001)) {
            double var26 = -var22 / var24 * 1.5;
            double var28 = var20 / var24 * 1.5;
            float var30 = (var6 >> 24 & 0xFF) / 255.0F;
            float var31 = (var6 >> 16 & 0xFF) / 255.0F;
            float var32 = (var6 >> 8 & 0xFF) / 255.0F;
            float var33 = (var6 & 0xFF) / 255.0F;
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            Matrix4f var34 = var1.pose().last().pose();
            Tesselator var35 = Tesselator.getInstance();
            BufferBuilder var36 = var35.getBuilder();
            var36.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
            var36.vertex(var34, (float)(var12 + var26), (float)(var14 + var28), 0.0F).color(var31, var32, var33, var30).endVertex();
            var36.vertex(var34, (float)(var16 + var26), (float)(var18 + var28), 0.0F).color(var31, var32, var33, var30).endVertex();
            var36.vertex(var34, (float)(var16 - var26), (float)(var18 - var28), 0.0F).color(var31, var32, var33, var30).endVertex();
            var36.vertex(var34, (float)(var12 - var26), (float)(var14 - var28), 0.0F).color(var31, var32, var33, var30).endVertex();
            var35.end();
            RenderSystem.disableBlend();
         }
      }
   }

   private void drawArrowHead(GuiGraphics var1, int var2, int var3, int var4, int var5, int var6) {
      int var7 = this.innerMapX();
      int var8 = this.innerMapY();
      int var9 = this.innerMapW();
      int var10 = this.innerMapH();
      if (var4 >= var7 - 20 && var4 <= var7 + var9 + 20 && var5 >= var8 - 20 && var5 <= var8 + var10 + 20) {
         double var11 = Math.atan2(var5 - var3, var4 - var2);
         byte var13 = 16;
         double var14 = Math.PI / 6;
         int var16 = (int)(var4 - var13 * Math.cos(var11 - var14));
         int var17 = (int)(var5 - var13 * Math.sin(var11 - var14));
         int var18 = (int)(var4 - var13 * Math.cos(var11 + var14));
         int var19 = (int)(var5 - var13 * Math.sin(var11 + var14));
         this.drawLineThick(var1, var4, var5, var16, var17, var6);
         this.drawLineThick(var1, var4, var5, var18, var19, var6);
      }
   }

   private void drawTacticalTooltip(GuiGraphics var1, int var2, int var3, List<String> var4) {
      FLPVFont var5 = FLPVFont.get(11.0F);
      byte var6 = 6;
      byte var7 = 3;
      int var8 = 0;

      for (String var10 : var4) {
         var8 = Math.max(var8, var5.width(var10));
      }

      int var17 = var8 + var6 * 2;
      int var18 = var6 * 2 + var4.size() * var5.getLineHeight() + (var4.size() - 1) * var7;
      int var11 = (int)(this.width / this.getScale());
      int var12 = Math.min(var2 + 12, var11 - var17 - 4);
      int var13 = Math.min(var3 + 12, 1080 - var18 - 4);
      var1.fill(var12, var13, var12 + var17, var13 + var18, -301463285);
      FLPVMenusDesign.drawOutline(var1, var12, var13, var17, var18, 1, -13222326);
      int var14 = var13 + var6;

      for (int var15 = 0; var15 < var4.size(); var15++) {
         int var16 = var15 != 0 || !((String)var4.get(0)).startsWith("ОПАСНОСТЬ") && !((String)var4.get(0)).startsWith("ВНИМАНИЕ") ? -1 : -1096636;
         var5.draw(var1.pose(), (String)var4.get(var15), var12 + var6, var14, var16);
         var14 += var5.getLineHeight() + var7;
      }
   }

   public static ResourceLocation getRoleIcon(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT).replace('ё', 'е');

         return switch (var1) {
            case "командование" -> new ResourceLocation("flpv", "textures/gui/icons/ic16.png");
            case "инженерия" -> new ResourceLocation("flpv", "textures/gui/icons/ic8.png");
            case "поддержка" -> new ResourceLocation("flpv", "textures/gui/icons/ic1.png");
            case "разведка" -> new ResourceLocation("flpv", "textures/gui/icons/ic18.png");
            case "штурм" -> new ResourceLocation("flpv", "textures/gui/icons/ic17.png");
            case "командир" -> new ResourceLocation("flpv", "textures/gui/icons/ic4.png");
            case "инженер" -> new ResourceLocation("flpv", "textures/gui/icons/ic6.png");
            case "артилерист", "артиллерист" -> new ResourceLocation("flpv", "textures/gui/icons/ic9.png");
            case "анти-танк", "антитанк" -> new ResourceLocation("flpv", "textures/gui/icons/ic12.png");
            case "медик" -> new ResourceLocation("flpv", "textures/gui/icons/ic2.png");
            case "гранатометчик", "гранатомётчик" -> new ResourceLocation("flpv", "textures/gui/icons/ic11.png");
            case "разведчик" -> new ResourceLocation("flpv", "textures/gui/icons/ic14.png");
            case "снайпер" -> new ResourceLocation("flpv", "textures/gui/icons/ic13.png");
            case "штурмовик" -> new ResourceLocation("flpv", "textures/gui/icons/ic5.png");
            case "пулеметчик", "пулемётчик" -> new ResourceLocation("flpv", "textures/gui/icons/ic15.png");
            case "elite", "элитный", "элита" -> new ResourceLocation("flpv", "textures/gui/icons/ic10.png");
            default -> null;
         };
      }
   }

   private double[] getBaseCenter(MapBase.Team var1) {
      for (MapBase var3 : FLPVClientData.bases()) {
         if (var3.team() == var1) {
            return new double[]{var3.centerX(), var3.centerZ()};
         }
      }

      return null;
   }

   private void drawMenuDiamond(GuiGraphics var1, int var2, int var3, int var4, int var5) {
      PoseStack var6 = var1.pose();
      var6.pushPose();
      var6.translate(var2, var3, 0.0F);
      var6.mulPose(Axis.ZP.rotationDegrees(45.0F));
      var1.fill(-var4, -var4, var4, var4, var5);
      var6.popPose();
   }

   private void drawMenuWorldLine(
      GuiGraphics var1, double var2, double var4, double var6, double var8, double var10, double var12, double var14, double var16, int var18
   ) {
      int var19 = this.worldToScreenX(var10, var2, var6);
      int var20 = this.worldToScreenY(var12, var4, var8);
      int var21 = this.worldToScreenX(var14, var2, var6);
      int var22 = this.worldToScreenY(var16, var4, var8);
      this.drawLineThick(var1, var19, var20, var21, var22, var18);
   }

   private static int interpolateColor(int var0, int var1, float var2) {
      int var3 = var0 >> 24 & 0xFF;
      int var4 = var0 >> 16 & 0xFF;
      int var5 = var0 >> 8 & 0xFF;
      int var6 = var0 & 0xFF;
      int var7 = var1 >> 24 & 0xFF;
      int var8 = var1 >> 16 & 0xFF;
      int var9 = var1 >> 8 & 0xFF;
      int var10 = var1 & 0xFF;
      int var11 = (int)(var3 + (var7 - var3) * var2);
      int var12 = (int)(var4 + (var8 - var4) * var2);
      int var13 = (int)(var5 + (var9 - var5) * var2);
      int var14 = (int)(var6 + (var10 - var6) * var2);
      return var11 << 24 | var12 << 16 | var13 << 8 | var14;
   }

   private static void drawClippedMapTexture(
      GuiGraphics var0, ResourceLocation var1, int var2, int var3, int var4, int var5, float var6, float var7, float var8, float var9
   ) {
      RenderSystem.setShader(GameRenderer::getPositionTexShader);
      RenderSystem.setShaderTexture(0, var1);
      RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      Matrix4f var10 = var0.pose().last().pose();
      Tesselator var11 = Tesselator.getInstance();
      BufferBuilder var12 = var11.getBuilder();
      var12.begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
      var12.vertex(var10, var2, var5, 0.0F).uv(var6, var9).endVertex();
      var12.vertex(var10, var4, var5, 0.0F).uv(var7, var9).endVertex();
      var12.vertex(var10, var4, var3, 0.0F).uv(var7, var8).endVertex();
      var12.vertex(var10, var2, var3, 0.0F).uv(var6, var8).endVertex();
      var11.end();
      RenderSystem.disableBlend();
   }

   public static boolean isInsideAnyBaseZone(double var0, double var2) {
      List<MapBase> var4 = FLPVClientData.bases();
      if (var4 != null) {
         for (MapBase var6 : var4) {
            if (var0 >= var6.minX() - 5.0 && var0 <= var6.maxX() + 5.0 && var2 >= var6.minZ() - 5.0 && var2 <= var6.maxZ() + 5.0) {
               return true;
            }
         }
      }

      return false;
   }

   private static void drawFilledCircle(GuiGraphics var0, int var1, int var2, int var3, int var4) {
      for (int var5 = -var3; var5 <= var3; var5++) {
         int var6 = (int)Math.round(Math.sqrt(var3 * var3 - var5 * var5));
         var0.fill(var1 - var6, var2 + var5, var1 + var6 + 1, var2 + var5 + 1, var4);
      }
   }

   private boolean isLocalPlayerSquadLeaderOrCommander() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player == null) {
         return false;
      } else if (var1.player.hasPermissions(2)) {
         return true;
      } else if (!FLPVClientData.isTeamLeader(var1.player.getUUID()) && !FLPVClientData.localPlayerIsTeamLeader) {
         FLPVSquadSnapshot var2 = FLPVClientData.squad();
         return var2 != null && var2.hasSquad() && var2.localLeader();
      } else {
         return true;
      }
   }

   private boolean isLocalPlayerCommander() {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player == null) {
         return false;
      } else {
         return var1.player.hasPermissions(2) ? true : FLPVClientData.isTeamLeader(var1.player.getUUID()) || FLPVClientData.localPlayerIsTeamLeader;
      }
   }

   private int getLocalPlayerSquadNumber() {
      FLPVSquadSnapshot var1 = FLPVClientData.squad();
      if (var1 != null && var1.hasSquad()) {
         String var2 = var1.leaderName();
         if (var2 != null && var1.availableSquads() != null) {
            for (int var3 = 0; var3 < var1.availableSquads().size(); var3++) {
               if (var1.availableSquads().get(var3).leaderName().equalsIgnoreCase(var2)) {
                  return var3 + 1;
               }
            }
         }

         return 1;
      } else {
         return 1;
      }
   }

   private float getMapIconScale() {
      float var1 = (float)this.mapZoom;
      float var2 = Mth.clamp((var1 - 1.0F) / 2.5F, 0.0F, 1.0F);
      return Mth.lerp(var2, 1.05F, 1.45F);
   }

   public static void drawFullTexture(GuiGraphics var0, ResourceLocation var1, int var2, int var3, int var4, int var5) {
      if (var1 != null) {
         RenderSystem.enableBlend();
         RenderSystem.defaultBlendFunc();
         RenderSystem.setShaderTexture(0, var1);
         RenderSystem.texParameter(3553, 10240, 9728);
         RenderSystem.texParameter(3553, 10241, 9728);
         var0.blit(var1, var2, var3, var4, var5, 0.0F, 0.0F, 1, 1, 1, 1);
      }
   }

   private static class ClickTarget {
      final int x;
      final int y;
      final int w;
      final int h;
      final Runnable action;

      ClickTarget(int var1, int var2, int var3, int var4, Runnable var5) {
         this.x = var1;
         this.y = var2;
         this.w = var3;
         this.h = var4;
         this.action = var5;
      }

      boolean contains(double var1, double var3) {
         return var1 >= this.x && var1 <= this.x + this.w && var3 >= this.y && var3 <= this.y + this.h;
      }
   }

   private record RadialOption(String label, ResourceLocation icon, Runnable action) {
   }

   public static class SpawnSelection {
      private final boolean base;
      private final char pointLetter;
      private final boolean leader;
      private final String label;

      public static FLPVMainMenuScreen.SpawnSelection base(String var0) {
         return new FLPVMainMenuScreen.SpawnSelection(true, '\u0000', false, var0);
      }

      public static FLPVMainMenuScreen.SpawnSelection point(char var0, String var1) {
         return new FLPVMainMenuScreen.SpawnSelection(false, var0, false, var1);
      }

      public static FLPVMainMenuScreen.SpawnSelection leader(String var0) {
         return new FLPVMainMenuScreen.SpawnSelection(false, '\u0000', true, var0);
      }

      private SpawnSelection(boolean var1, char var2, boolean var3, String var4) {
         this.base = var1;
         this.pointLetter = var2;
         this.leader = var3;
         this.label = var4;
      }

      public boolean isBase() {
         return this.base;
      }

      public boolean isPoint() {
         return !this.base && !this.leader && this.pointLetter != 0;
      }

      public char pointLetter() {
         return this.pointLetter;
      }

      public boolean isLeader() {
         return this.leader;
      }

      public String label() {
         return this.label;
      }
   }
}
