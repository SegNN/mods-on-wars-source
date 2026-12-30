package com.flpv.client;

import com.flpv.block.StructureCollisionBlock;
import com.flpv.client.render.BuildStructureRenderer;
import com.flpv.client.render.BuildStructureWireframeRenderer;
import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVStructures;
import com.flpv.data.FLPVTeam;
import com.flpv.data.MapBase;
import com.flpv.data.StructureCollisionGeometry;
import com.flpv.network.FLPVBuildRequestPacket;
import com.flpv.network.FLPVNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import org.joml.Matrix4f;
import org.joml.Vector4f;

public final class FLPVBuildMode {
   public static boolean active = false;
   public static double camX;
   public static double camY;
   public static double camZ;
   public static float camYaw;
   public static float camPitch;
   private static boolean rectZone;
   private static double zCenterX;
   private static double zCenterZ;
   private static double zRadius;
   private static double zMinX;
   private static double zMaxX;
   private static double zMinZ;
   private static double zMaxZ;
   private static double groundY;
   private static String locationKey = "";
   private static BlockPos activeTentPos = BlockPos.ZERO;
   public static int selected = 0;
   public static boolean hasGhost = false;
   public static boolean ghostValid = false;
   public static double ghostX;
   public static double ghostY;
   public static double ghostZ;
   public static float ghostRot = 0.0F;
   private static float ghostRotDisplay = 0.0F;
   private static FLPVStructures.Category activeCategory = FLPVStructures.Category.SUPPORT;
   private static double prevCamX;
   private static double prevCamY;
   private static double prevCamZ;
   private static boolean rWasDown = false;
   private static boolean cWasDown = false;
   private static float lastHealth = 20.0F;
   private static long structureCooldownEnd = 0L;
   private static long barricadeCooldownEnd = 0L;
   private static String placementNotice = "";
   private static long placementNoticeUntil = 0L;
   private static boolean placementNoticeError;
   private static final long STRUCTURE_COOLDOWN_MS = 60000L;
   private static final long BARRICADE_COOLDOWN_MS = 15000L;
   private static final double BUILD_RADIUS = 200.0;
   private static final int BOUNDARY_SEGMENTS = 192;
   private static final double MOVE_SPEED = 0.55;
   private static final double MAX_HEIGHT = 20.0;
   private static final Style FONT_STYLE = Style.EMPTY.withFont(new ResourceLocation("flpv", "blockblueprint"));
   private static final int ORANGE = -13721346;
   private static final boolean[] numWasDown = new boolean[4];
   private static final float PREVIEW_PITCH_DEGREES = -18.0F;
   private static final float PREVIEW_YAW_DEGREES = 145.0F;

   private FLPVBuildMode() {
   }

   public static void tryEnter(BlockPos var0, String var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var2.player != null && var2.level != null) {
         if (var2.screen == null && var2.player.isAlive() && !var2.player.isSpectator() && !FLPVClientData.isKnocked(var2.player.getUUID())) {
            boolean var3 = FLPVClientData.squad() != null && FLPVClientData.squad().localLeader();
            boolean var4 = FLPVClientData.isTeamLeader(var2.player.getUUID())
               || var2.getUser() != null && FLPVClientData.isTeamLeaderByName(var2.getUser().getName());
            boolean var5 = var2.player.hasPermissions(2);
            if (!var3 && !var4 && !var5) {
               var2.player.displayClientMessage(Component.literal("§cТолько командир отряда или главнокомандующий может использовать стол."), true);
            } else if (!resolveZone(var1, var0)) {
               var2.player.displayClientMessage(Component.literal("§cЗона строительства не найдена."), true);
            } else {
               locationKey = var1;
               activeTentPos = var0.immutable();
               camX = var0.getX() + 0.5;
               camY = groundY + 13.0;
               camZ = var0.getZ() + 0.5;
               camYaw = var2.player.getYRot();
               camPitch = 45.0F;
               prevCamX = camX;
               prevCamY = camY;
               prevCamZ = camZ;
               ghostRot = 0.0F;
               ghostRotDisplay = 0.0F;
               activeCategory = FLPVStructures.Category.SUPPORT;
               lastHealth = var2.player.getHealth();
               selected = 0;
               hasGhost = false;
               active = true;
            }
         }
      }
   }

   public static void exit() {
      active = false;
      hasGhost = false;
   }

   private static boolean resolveZone(String var0, BlockPos var1) {
      groundY = var1.getY();
      if (var0 != null && var0.startsWith("P_") && var0.length() >= 3) {
         char var5 = var0.charAt(2);

         for (CapturePoint var7 : FLPVClientData.points()) {
            if (Character.toUpperCase(var7.letter()) == Character.toUpperCase(var5)) {
               setTentBuildZone(var1);
               return true;
            }
         }
      } else if (var0 != null && var0.startsWith("BASE_")) {
         MapBase.Team var2 = var0.endsWith("RED") ? MapBase.Team.RED : MapBase.Team.BLUE;

         for (MapBase var4 : FLPVClientData.bases()) {
            if (var4.team() == var2) {
               setTentBuildZone(var1);
               return true;
            }
         }
      }

      return false;
   }

   private static void setTentBuildZone(BlockPos var0) {
      rectZone = false;
      zCenterX = var0.getX() + 0.5;
      zCenterZ = var0.getZ() + 0.5;
      zRadius = 200.0;
   }

   public static void clientTick() {
      if (active) {
         Minecraft var0 = Minecraft.getInstance();
         if (var0.player == null || var0.level == null) {
            exit();
         } else if (var0.screen != null || !var0.player.isAlive() || var0.player.isSpectator() || FLPVClientData.isKnocked(var0.player.getUUID())) {
            exit();
         } else if (enemiesInZone()) {
            var0.player.displayClientMessage(Component.literal("§cВраг вошёл в зону — выход из режима строительства."), true);
            exit();
         } else {
            float var1 = var0.player.getHealth();
            if (var1 < lastHealth - 0.01F) {
               lastHealth = var1;
               var0.player.displayClientMessage(Component.literal("§cПолучен урон — возврат в тело."), true);
               exit();
            } else {
               lastHealth = var1;
               camYaw = var0.player.getYRot();
               camPitch = var0.player.getXRot();
               Vec3 var2 = lookVec(camYaw, camPitch);
               double var3 = -Math.sin(Math.toRadians(camYaw));
               double var5 = Math.cos(Math.toRadians(camYaw));
               double var7 = -var5;
               double var11 = 0.0;
               double var13 = 0.0;
               double var15 = 0.0;
               if (var0.options.keyUp.isDown()) {
                  var11++;
               }

               if (var0.options.keyDown.isDown()) {
                  var11--;
               }

               if (var0.options.keyRight.isDown()) {
                  var13++;
               }

               if (var0.options.keyLeft.isDown()) {
                  var13--;
               }

               if (var0.options.keyJump.isDown()) {
                  var15++;
               }

               if (var0.options.keyShift.isDown()) {
                  var15--;
               }

               prevCamX = camX;
               prevCamY = camY;
               prevCamZ = camZ;
               camX = camX + (var2.x * var11 + var7 * var13) * 0.55;
               camY = camY + (var2.y * var11 * 0.55 + var15 * 0.55);
               camZ = camZ + (var2.z * var11 + var3 * var13) * 0.55;
               clampToZone();
               long var17 = var0.getWindow().getWindow();
               FLPVStructures[] var19 = structuresFor(activeCategory);
               if (var19.length > 0 && !belongsToActiveCategory(selected)) {
                  selected = var19[0].ordinal();
               }

               for (int var20 = 0; var20 < 4 && var20 < var19.length; var20++) {
                  boolean var21 = InputConstants.isKeyDown(var17, 49 + var20);
                  if (var21 && !numWasDown[var20]) {
                     selected = var19[var20].ordinal();
                  }

                  numWasDown[var20] = var21;
               }

               boolean var22 = InputConstants.isKeyDown(var17, 67);
               if (var22 && !cWasDown) {
                  switchCategory();
               }

               cWasDown = var22;
               boolean var23 = InputConstants.isKeyDown(var17, 82);
               if (var23 && !rWasDown) {
                  ghostRot += 90.0F;
               }

               rWasDown = var23;
               updateGhost();
            }
         }
      }
   }

   public static double lerpCamX(float var0) {
      return prevCamX + (camX - prevCamX) * var0;
   }

   public static double lerpCamY(float var0) {
      return prevCamY + (camY - prevCamY) * var0;
   }

   public static double lerpCamZ(float var0) {
      return prevCamZ + (camZ - prevCamZ) * var0;
   }

   private static void clampToZone() {
      if (rectZone) {
         camX = Math.max(zMinX, Math.min(zMaxX, camX));
         camZ = Math.max(zMinZ, Math.min(zMaxZ, camZ));
      } else {
         double var0 = camX - zCenterX;
         double var2 = camZ - zCenterZ;
         double var4 = Math.sqrt(var0 * var0 + var2 * var2);
         if (var4 > zRadius && var4 > 1.0E-4) {
            camX = zCenterX + var0 / var4 * zRadius;
            camZ = zCenterZ + var2 / var4 * zRadius;
         }
      }

      Minecraft var6 = Minecraft.getInstance();
      double var1 = groundY;
      if (var6.level != null && var6.player != null) {
         BlockHitResult var3 = var6.level
            .clip(new ClipContext(new Vec3(camX, camY, camZ), new Vec3(camX, camY - 120.0, camZ), Block.COLLIDER, Fluid.NONE, var6.player));
         if (var3.getType() == Type.BLOCK) {
            var1 = var3.getLocation().y;
         }
      }

      camY = Math.min(groundY + 20.0, Math.max(var1 + 5.0, camY));
   }

   private static void updateGhost() {
      Minecraft var0 = Minecraft.getInstance();
      Vec3 var1 = new Vec3(camX, camY, camZ);
      Vec3 var2 = lookVec(camYaw, camPitch);
      Vec3 var3 = var1.add(var2.scale(140.0));
      BlockHitResult var4 = var0.level.clip(new ClipContext(var1, var3, Block.COLLIDER, Fluid.NONE, var0.player));
      if (var4.getType() != Type.BLOCK) {
         hasGhost = false;
      } else {
         Vec3 var5 = var4.getLocation();
         ghostX = Math.floor(var5.x) + 0.5;
         ghostY = var5.y;
         ghostZ = Math.floor(var5.z) + 0.5;
         hasGhost = true;
         boolean var6 = var4.getDirection() == Direction.UP;
         FLPVStructures var7 = selectedStructure();
         ghostValid = var6 && inZoneXZ(ghostX, ghostZ) && footprintInsideZone(var7, ghostX, ghostY, ghostZ, ghostRot) && footprintClear();
      }
   }

   private static boolean footprintInsideZone(FLPVStructures var0, double var1, double var3, double var5, float var7) {
      for (BlockPos var9 : collisionPositions(var0, var1, var3, var5, var7)) {
         if (!inZoneXZ(var9.getX() + 0.5, var9.getZ() + 0.5)) {
            return false;
         }
      }

      return true;
   }

   private static boolean footprintClear() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level == null) {
         return false;
      } else {
         FLPVStructures var1 = selectedStructure();
         if (footprintOverlapsPlaced(var1, ghostX, ghostY, ghostZ, ghostRot)) {
            return false;
         } else {
            for (BlockPos var3 : collisionPositions(var1, ghostX, ghostY, ghostZ, ghostRot)) {
               BlockState var4 = var0.level.getBlockState(var3);
               if (!var4.isAir() && !(var4.getBlock() instanceof BushBlock)) {
                  return false;
               }
            }

            return true;
         }
      }
   }

   private static boolean footprintOverlapsPlaced(FLPVStructures var0, double var1, double var3, double var5, float var7) {
      FLPVStructures[] var8 = FLPVStructures.values();
      AABB var9 = boundsFor(var0, var1, var3, var5, var7);

      for (FLPVClientData.PlacedStructure var11 : FLPVClientData.placedStructures()) {
         int var12 = var11.structureOrdinal();
         if (var12 >= 0 && var12 < var8.length) {
            FLPVStructures var13 = var8[var12];
            if (boundsFor(var13, var11.x(), var11.y(), var11.z(), var11.rotation()).intersects(var9)) {
               return true;
            }

            if (xzIntersects(boundsFor(var13, var11.x(), var3, var11.z(), var11.rotation()), var9)) {
               return true;
            }
         }
      }

      return false;
   }

   private static AABB boundsFor(FLPVStructures var0, double var1, double var3, double var5, float var7) {
      if (var0.hasGeoModel()) {
         return StructureCollisionGeometry.worldBoundsFor(var0, var1, var3, var5, var7);
      } else {
         double var8 = Math.toRadians(var7);
         double var10 = Math.cos(var8);
         double var12 = Math.sin(var8);
         double var14 = Math.abs(Math.cos(var8));
         double var16 = Math.abs(Math.sin(var8));
         double var18 = var1 + var0.renderXOffset() * var10 + var0.renderZOffset() * var12;
         double var20 = var5 - var0.renderXOffset() * var12 + var0.renderZOffset() * var10;
         double var22 = var0.footprintHalfLength() * var14 + var0.footprintHalfDepth() * var16;
         double var24 = var0.footprintHalfLength() * var16 + var0.footprintHalfDepth() * var14;
         return new AABB(var18 - var22, var3, var20 - var24, var18 + var22, var3 + markerHeight(var0), var20 + var24);
      }
   }

   private static boolean xzIntersects(AABB var0, AABB var1) {
      return var0.maxX > var1.minX && var0.minX < var1.maxX && var0.maxZ > var1.minZ && var0.minZ < var1.maxZ;
   }

   private static int collisionBaseY(double var0) {
      return (int)Math.ceil(var0 - 0.001);
   }

   private static boolean collisionAxisZ(float var0) {
      float var1 = (var0 % 180.0F + 180.0F) % 180.0F;
      return var1 >= 45.0F && var1 < 135.0F;
   }

   private static AABB lineBoxFor(
      FLPVStructures var0, BlockPos var1, double var2, boolean var4, StructureCollisionBlock.Segment var5, StructureCollisionBlock.Segment var6
   ) {
      StructureCollisionBlock.Size var7 = collisionSize(var0);
      if (var7 == StructureCollisionBlock.Size.MODEL) {
         return new AABB(var1.getX(), var1.getY(), var1.getZ(), var1.getX() + 1.0, var1.getY() + 1.0, var1.getZ() + 1.0);
      } else {
         double var8 = lengthMin(var7, var5) / 16.0;
         double var10 = lengthMax(var7, var5) / 16.0;
         double var12 = depthMin(var7, var6) / 16.0;
         double var14 = depthMax(var7, var6) / 16.0;
         return var4
            ? new AABB(
               var1.getX() + var12, var1.getY(), var1.getZ() + var8, var1.getX() + var14, var1.getY() + var2, var1.getZ() + var10
            )
            : new AABB(
               var1.getX() + var8, var1.getY(), var1.getZ() + var12, var1.getX() + var10, var1.getY() + var2, var1.getZ() + var14
            );
      }
   }

   private static List<BlockPos> collisionPositions(FLPVStructures var0, double var1, double var3, double var5, float var7) {
      List var8 = StructureCollisionGeometry.collisionPositionsFor(var0, var1, var3, var5, var7);
      if (!var8.isEmpty()) {
         return var8;
      } else {
         List<FLPVBuildMode.CollisionCell> var9 = collisionCells(var0, var1, var3, var5, var7);
         ArrayList var10 = new ArrayList(var9.size());

         for (FLPVBuildMode.CollisionCell var12 : var9) {
            var10.add(var12.pos());
         }

         return var10;
      }
   }

   private static List<FLPVBuildMode.CollisionCell> collisionCells(FLPVStructures var0, double var1, double var3, double var5, float var7) {
      List var8 = StructureCollisionGeometry.boxesFor(var0);
      if (!var8.isEmpty()) {
         return modelCollisionCells(var8, var0, var1, var3, var5, var7);
      } else {
         double var9 = var0.footprintHalfLength();
         double var11 = var0.footprintHalfDepth();
         int var13 = (int)Math.ceil(Math.max(var9, var11)) + 1;
         int var14 = (int)Math.floor(var1) - var13;
         int var15 = (int)Math.floor(var1) + var13;
         int var16 = (int)Math.floor(var5) - var13;
         int var17 = (int)Math.floor(var5) + var13;
         int var18 = collisionBaseY(var3);
         int var19 = var0.hasGeoModel() && var0 != FLPVStructures.SAND_BLOCKS ? var18 : var18 + Math.max(1, (int)Math.ceil(var0.height())) - 1;
         double var20 = Math.toRadians(var7);
         double var22 = Math.cos(var20);
         double var24 = Math.sin(var20);
         double var26 = var0.hasGeoModel() ? var0.geoWorldXOffset() : var0.renderXOffset();
         double var28 = var0.hasGeoModel() ? var0.geoWorldZOffset() : var0.renderZOffset();
         ArrayList var30 = new ArrayList();

         for (int var31 = var14; var31 <= var15; var31++) {
            for (int var32 = var16; var32 <= var17; var32++) {
               double var33 = var31 + 0.5 - var1;
               double var35 = var32 + 0.5 - var5;
               double var37 = var33 * var22 - var35 * var24;
               double var39 = var33 * var24 + var35 * var22;
               if (!(Math.abs(var37 - var26) > var9) && !(Math.abs(var39 - var28) > var11)) {
                  for (int var41 = var18; var41 <= var19; var41++) {
                     var30.add(new BlockPos(var31, var41, var32));
                  }
               }
            }
         }

         return segmentCells(var30, collisionAxisZ(var7));
      }
   }

   private static List<FLPVBuildMode.CollisionCell> modelCollisionCells(
      List<StructureCollisionGeometry.ModelBox> var0, FLPVStructures var1, double var2, double var4, double var6, float var8
   ) {
      double var9 = Math.toRadians(var8);
      double var11 = Math.cos(var9);
      double var13 = Math.sin(var9);
      LinkedHashMap var15 = new LinkedHashMap();

      for (StructureCollisionGeometry.ModelBox var17 : var0) {
         addModelBoxCells(var15, var1, var17, var2, var4, var6, var11, var13);
      }

      return segmentCells(new ArrayList<>(var15.keySet()), collisionAxisZ(var8));
   }

   private static void addModelBoxCells(
      Map<BlockPos, BlockPos> var0,
      FLPVStructures var1,
      StructureCollisionGeometry.ModelBox var2,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11
   ) {
      double var13 = var1.geoWorldXOffset() + var2.minX();
      double var15 = var1.geoWorldXOffset() + var2.maxX();
      double var17 = var1.geoWorldZOffset() + var2.minZ();
      double var19 = var1.geoWorldZOffset() + var2.maxZ();
      double[] var21 = new double[4];
      double[] var22 = new double[4];
      worldCorner(var13, var17, var3, var7, var9, var11, var21, var22, 0);
      worldCorner(var15, var17, var3, var7, var9, var11, var21, var22, 1);
      worldCorner(var13, var19, var3, var7, var9, var11, var21, var22, 2);
      worldCorner(var15, var19, var3, var7, var9, var11, var21, var22, 3);
      int var23 = (int)Math.floor(min(var21)) - 1;
      int var24 = (int)Math.ceil(max(var21)) + 1;
      int var25 = (int)Math.floor(min(var22)) - 1;
      int var26 = (int)Math.ceil(max(var22)) + 1;
      double var27 = Math.max(var5, var5 + var1.renderYOffset() + var1.geoWorldYOffset() + var2.minY());
      double var29 = var5 + var1.renderYOffset() + var1.geoWorldYOffset() + var2.maxY();
      if (!(var29 <= var27 + 1.0E-5)) {
         int var31 = (int)Math.floor(var27);
         int var32 = (int)Math.floor(var29 - 0.02);

         for (int var33 = var23; var33 <= var24; var33++) {
            for (int var34 = var25; var34 <= var26; var34++) {
               double var35 = var33 + 0.5 - var3;
               double var37 = var34 + 0.5 - var7;
               double var39 = var35 * var9 - var37 * var11;
               double var41 = var35 * var11 + var37 * var9;
               double var43 = Math.min(var39 + 0.5, var15) - Math.max(var39 - 0.5, var13);
               double var45 = Math.min(var41 + 0.5, var19) - Math.max(var41 - 0.5, var17);
               if (var43 > 0.02 && var45 > 0.02) {
                  for (int var47 = var31; var47 <= var32; var47++) {
                     BlockPos var48 = new BlockPos(var33, var47, var34).immutable();
                     var0.putIfAbsent(var48, var48);
                  }
               }
            }
         }
      }
   }

   private static void worldCorner(double var0, double var2, double var4, double var6, double var8, double var10, double[] var12, double[] var13, int var14) {
      var12[var14] = var4 + var0 * var8 + var2 * var10;
      var13[var14] = var6 - var0 * var10 + var2 * var8;
   }

   private static double min(double[] var0) {
      double var1 = var0[0];

      for (int var3 = 1; var3 < var0.length; var3++) {
         var1 = Math.min(var1, var0[var3]);
      }

      return var1;
   }

   private static double max(double[] var0) {
      double var1 = var0[0];

      for (int var3 = 1; var3 < var0.length; var3++) {
         var1 = Math.max(var1, var0[var3]);
      }

      return var1;
   }

   private static List<FLPVBuildMode.CollisionCell> segmentCells(List<BlockPos> var0, boolean var1) {
      ArrayList var2 = new ArrayList(var0.size());
      if (var0.isEmpty()) {
         return var2;
      } else {
         int var3 = Integer.MAX_VALUE;
         int var4 = Integer.MIN_VALUE;
         int var5 = Integer.MAX_VALUE;
         int var6 = Integer.MIN_VALUE;

         for (BlockPos var8 : var0) {
            int var9 = var1 ? var8.getZ() : var8.getX();
            int var10 = var1 ? var8.getX() : var8.getZ();
            var3 = Math.min(var3, var9);
            var4 = Math.max(var4, var9);
            var5 = Math.min(var5, var10);
            var6 = Math.max(var6, var10);
         }

         for (BlockPos var14 : var0) {
            int var15 = var1 ? var14.getZ() : var14.getX();
            int var16 = var1 ? var14.getX() : var14.getZ();
            StructureCollisionBlock.Segment var11 = StructureCollisionBlock.Segment.MIDDLE;
            if (var3 != var4 && var15 == var3) {
               var11 = StructureCollisionBlock.Segment.START;
            } else if (var3 != var4 && var15 == var4) {
               var11 = StructureCollisionBlock.Segment.END;
            }

            StructureCollisionBlock.Segment var12 = StructureCollisionBlock.Segment.MIDDLE;
            if (var5 != var6 && var16 == var5) {
               var12 = StructureCollisionBlock.Segment.START;
            } else if (var5 != var6 && var16 == var6) {
               var12 = StructureCollisionBlock.Segment.END;
            }

            var2.add(new FLPVBuildMode.CollisionCell(var14, var11, var12));
         }

         return var2;
      }
   }

   private static StructureCollisionBlock.Size collisionSize(FLPVStructures var0) {
      if (!StructureCollisionGeometry.boxesFor(var0).isEmpty()) {
         return StructureCollisionBlock.Size.MODEL;
      } else if (var0 == FLPVStructures.SANDBAGS_LOW) {
         return StructureCollisionBlock.Size.LOW;
      } else if (var0 == FLPVStructures.SAND_BLOCKS) {
         return StructureCollisionBlock.Size.MODEL;
      } else {
         return var0 == FLPVStructures.AMMO ? StructureCollisionBlock.Size.AMMO : StructureCollisionBlock.Size.WALL;
      }
   }

   private static double lengthMin(StructureCollisionBlock.Size var0, StructureCollisionBlock.Segment var1) {
      return switch (var1) {
         case START -> lengthStartMin(var0);
         default -> 0.0;
      };
   }

   private static double lengthMax(StructureCollisionBlock.Size var0, StructureCollisionBlock.Segment var1) {
      return switch (var1) {
         case END -> lengthEndMax(var0);
         default -> 16.0;
      };
   }

   private static double lengthStartMin(StructureCollisionBlock.Size var0) {
      return switch (var0) {
         case LOW -> 10.0;
         case TALL -> 15.0;
         case AMMO -> 6.0;
         default -> 12.0;
      };
   }

   private static double lengthEndMax(StructureCollisionBlock.Size var0) {
      return switch (var0) {
         case LOW -> 6.0;
         case TALL -> 1.0;
         case AMMO -> 10.0;
         default -> 4.0;
      };
   }

   private static double depthMin(StructureCollisionBlock.Size var0, StructureCollisionBlock.Segment var1) {
      if (var0 == StructureCollisionBlock.Size.AMMO) {
         return var1 == StructureCollisionBlock.Segment.START ? 5.5 : 0.0;
      } else {
         return var0 == StructureCollisionBlock.Size.TALL ? 0.0 : 4.5;
      }
   }

   private static double depthMax(StructureCollisionBlock.Size var0, StructureCollisionBlock.Segment var1) {
      if (var0 == StructureCollisionBlock.Size.AMMO) {
         return var1 == StructureCollisionBlock.Segment.END ? 10.5 : 16.0;
      } else {
         return var0 == StructureCollisionBlock.Size.TALL ? 16.0 : 11.5;
      }
   }

   private static boolean inZoneXZ(double var0, double var2) {
      if (!rectZone) {
         double var4 = var0 - zCenterX;
         double var6 = var2 - zCenterZ;
         return var4 * var4 + var6 * var6 <= zRadius * zRadius;
      } else {
         return var0 >= zMinX && var0 <= zMaxX && var2 >= zMinZ && var2 <= zMaxZ;
      }
   }

   public static void placeSelected() {
      if (active && hasGhost) {
         if (!ghostValid) {
            setPlacementNotice("Место занято — постройку нельзя поставить здесь.", true);
         } else {
            Minecraft var0 = Minecraft.getInstance();
            long var1 = System.currentTimeMillis();
            FLPVStructures[] var3 = FLPVStructures.values();
            if (selected >= 0 && selected < var3.length) {
               FLPVStructures var4 = var3[selected];
               long var5 = cooldownEndFor(var4);
               if (var1 < var5) {
                  long var9 = (var5 - var1 + 999L) / 1000L;
                  setPlacementNotice("Перезарядка стройки: " + var9 + "с", false);
               } else {
                  int var7 = FLPVClientData.supply(locationKey);
                  if (var7 < var4.cost()) {
                     setPlacementNotice("Недостаточно MS: нужно " + var4.cost() + ", есть " + var7, true);
                  } else {
                     FLPVNetwork.CHANNEL
                        .sendToServer(
                           new FLPVBuildRequestPacket(
                              locationKey,
                              selected,
                              ghostX,
                              ghostY,
                              ghostZ,
                              ghostRot,
                              activeTentPos.getX(),
                              activeTentPos.getY(),
                              activeTentPos.getZ()
                           )
                        );
                  }
               }
            }
         }
      }
   }

   public static void handlePlacementResult(boolean var0, int var1, String var2) {
      if (var0) {
         FLPVStructures[] var3 = FLPVStructures.values();
         if (var1 >= 0 && var1 < var3.length) {
            FLPVStructures var4 = var3[var1];
            setCooldownEndFor(var4, System.currentTimeMillis() + cooldownMillisFor(var4));
         }
      }

      setPlacementNotice(var2, !var0);
   }

   private static void setPlacementNotice(String var0, boolean var1) {
      placementNotice = var0 == null ? "" : var0;
      placementNoticeError = var1;
      placementNoticeUntil = System.currentTimeMillis() + 4000L;
   }

   private static long cooldownEndFor(FLPVStructures var0) {
      return var0.category() == FLPVStructures.Category.BARRICADES ? barricadeCooldownEnd : structureCooldownEnd;
   }

   private static void setCooldownEndFor(FLPVStructures var0, long var1) {
      if (var0.category() == FLPVStructures.Category.BARRICADES) {
         barricadeCooldownEnd = var1;
      } else {
         structureCooldownEnd = var1;
      }
   }

   private static long cooldownMillisFor(FLPVStructures var0) {
      return var0.category() == FLPVStructures.Category.BARRICADES ? 15000L : 60000L;
   }

   public static void scroll(double var0) {
      FLPVStructures[] var2 = structuresFor(activeCategory);
      int var3 = var2.length;
      if (var3 > 0) {
         if (var0 > 0.0) {
            selected = var2[(activeIndex(var2) - 1 + var3) % var3].ordinal();
         } else if (var0 < 0.0) {
            selected = var2[(activeIndex(var2) + 1) % var3].ordinal();
         }
      }
   }

   private static boolean enemiesInZone() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level == null) {
         return false;
      } else {
         FLPVTeam var1 = FLPVClientData.localTeam();

         for (Player var3 : var0.level.players()) {
            if (var0.player == null || var3 != var0.player) {
               FLPVTeam var4 = playerSide(var3);
               if (var4.isPlayable() && var4 != var1 && inZoneXZ(var3.getX(), var3.getZ())) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   private static FLPVTeam playerSide(Player var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level == null) {
         return FLPVTeam.NONE;
      } else {
         Scoreboard var2 = var1.level.getScoreboard();
         if (var2 == null) {
            return FLPVTeam.NONE;
         } else {
            PlayerTeam var3 = var2.getPlayersTeam(var0.getScoreboardName());
            if (var3 == null) {
               return FLPVTeam.NONE;
            } else {
               String var4 = var3.getName();
               if (var4.equals("02_flpv_r") || var4.equals("00_flpva_r")) {
                  return FLPVTeam.RED;
               } else {
                  return !var4.equals("01_flpv_b") && !var4.equals("00_flpva_b") ? FLPVTeam.NONE : FLPVTeam.BLUE;
               }
            }
         }
      }
   }

   private static Vec3 lookVec(float var0, float var1) {
      double var2 = Math.toRadians(var0);
      double var4 = Math.toRadians(var1);
      double var6 = Math.cos(var4);
      return new Vec3(-Math.sin(var2) * var6, -Math.sin(var4), Math.cos(var2) * var6);
   }

   public static float fogFar() {
      return !active ? -1.0F : (float)Math.max(32.0, zRadius * 0.98);
   }

   public static float fogNear() {
      return (float)Math.max(24.0, zRadius * 0.72);
   }

   public static void renderWorld(PoseStack var0, BufferSource var1, Vec3 var2, float var3, Frustum var4) {
      renderPlacedStructures(var0, var1, var2, var4);
      if (active) {
         Minecraft var5 = Minecraft.getInstance();
         if (var5.player != null) {
            EntityRenderDispatcher var6 = var5.getEntityRenderDispatcher();
            int var7 = var6.getPackedLightCoords(var5.player, var3);
            var6.setRenderShadow(false);
            var6.render(
               var5.player,
               var5.player.getX() - var2.x,
               var5.player.getY() - var2.y,
               var5.player.getZ() - var2.z,
               var5.player.getYRot(),
               var3,
               var0,
               var1,
               var7
            );
            var6.setRenderShadow(true);
            var1.endBatch();
         }

         renderBuildBoundary(var0, var1, var2);
         if (hasGhost) {
            FLPVStructures var18 = selectedStructure();
            ghostRotDisplay = ghostRot;
            var0.pushPose();
            var0.translate(ghostX - var2.x, ghostY - var2.y, ghostZ - var2.z);
            var0.mulPose(Axis.YP.rotationDegrees(ghostRotDisplay));
            float var19 = ghostValid ? 0.25F : 0.95F;
            float var8 = ghostValid ? 0.95F : 0.2F;
            float var9 = 0.25F;
            boolean var10 = false;
            if (var18.hasGeoModel()) {
               var0.pushPose();
               var0.translate(0.0, var18.renderYOffset(), 0.0);
               BuildStructureRenderer.renderWorld(var18, var0, var1, var5.level, ghostX, ghostY + var18.renderYOffset(), ghostZ, ghostRotDisplay);
               var10 = BuildStructureWireframeRenderer.render(var18, var0, var1, var19, var8, var9, 0.95F);
               var0.popPose();
            }

            var0.popPose();
            if (!var10) {
               VertexConsumer var11 = var1.getBuffer(RenderType.lines());
               double var12 = markerHeight(var18);
               boolean var14 = collisionAxisZ(ghostRot);

               for (FLPVBuildMode.CollisionCell var16 : collisionCells(var18, ghostX, ghostY, ghostZ, ghostRot)) {
                  AABB var17 = lineBoxFor(var18, var16.pos(), var12, var14, var16.segment(), var16.crossSegment())
                     .move(-var2.x, -var2.y, -var2.z);
                  LevelRenderer.renderLineBox(var0, var11, var17, var19, var8, var9, 0.9F);
               }

               var1.endBatch(RenderType.lines());
            }

            if (var18.hasGeoModel()) {
               var1.endBatch();
            }
         }
      }
   }

   private static void renderBuildBoundary(PoseStack var0, BufferSource var1, Vec3 var2) {
      VertexConsumer var3 = var1.getBuffer(RenderType.lines());
      double var4 = groundY + 0.05;
      double var6 = groundY + 20.0 + 8.0;

      for (int var8 = 0; var8 < 192; var8++) {
         double var9 = (Math.PI * 2) * var8 / 192.0;
         double var11 = zCenterX + Math.cos(var9) * 200.0;
         double var13 = zCenterZ + Math.sin(var9) * 200.0;
         AABB var15 = new AABB(var11 - 0.28, var4, var13 - 0.28, var11 + 0.28, var6, var13 + 0.28).move(-var2.x, -var2.y, -var2.z);
         LevelRenderer.renderLineBox(var0, var3, var15, 0.08F, 0.09F, 0.1F, 0.92F);
      }

      var1.endBatch(RenderType.lines());
   }

   private static void renderPlacedStructures(PoseStack var0, BufferSource var1, Vec3 var2, Frustum var3) {
      FLPVStructures[] var4 = FLPVStructures.values();

      for (FLPVClientData.PlacedStructure var6 : FLPVClientData.placedStructures()) {
         int var7 = var6.structureOrdinal();
         if (var7 >= 0 && var7 < var4.length) {
            FLPVStructures var8 = var4[var7];
            if (var8.hasGeoModel() && var8.mesh() == null) {
               AABB var9 = StructureCollisionGeometry.worldBoundsFor(var8, var6.x(), var6.y(), var6.z(), var6.rotation());
               if (var3 == null || var3.isVisible(var9)) {
                  var0.pushPose();
                  var0.translate(var6.x() - var2.x, var6.y() + var8.renderYOffset() - var2.y, var6.z() - var2.z);
                  var0.mulPose(Axis.YP.rotationDegrees(var6.rotation()));
                  float var10 = Math.max(0.0F, Math.min(1.0F, var6.constructionProgress()));
                  Minecraft var11 = Minecraft.getInstance();
                  BuildStructureRenderer.renderWorld(
                     var8, var0, var1, var11.level, var6.x(), var6.y() + var8.renderYOffset(), var6.z(), var6.rotation(), 0.2F + 0.8F * var10
                  );
                  var0.popPose();
               }
            }
         }
      }

      var1.endBatch();
   }

   private static double markerHeight(FLPVStructures var0) {
      if (!StructureCollisionGeometry.boxesFor(var0).isEmpty()) {
         return 1.0;
      } else if (var0 == FLPVStructures.AMMO) {
         return 3.0625;
      } else if (var0 == FLPVStructures.SAND_BLOCKS) {
         return 2.0;
      } else {
         return var0.category() == FLPVStructures.Category.BARRICADES ? 1.3125 : var0.height();
      }
   }

   public static void renderHud(GuiGraphics var0, int var1, int var2) {
      if (active) {
         Minecraft var3 = Minecraft.getInstance();
         Font var4 = var3.font;
         int var5 = FLPVClientData.supply(locationKey);
         int var6 = FLPVClientData.supplyMax(locationKey);
         long var7 = System.currentTimeMillis();
         FLPVStructures var9 = selectedStructure();
         long var10 = cooldownEndFor(var9);
         boolean var12 = var7 < var10;
         FLPVStructures[] var13 = structuresFor(activeCategory);
         int var14 = var13.length;
         float var15 = 0.7692308F;
         var0.pose().pushPose();
         var0.pose().scale(var15, var15, 1.0F);
         int var16 = (int)(var1 / var15);
         int var17 = (int)(var2 / var15);
         byte var18 = 96;
         byte var19 = 50;
         byte var20 = 14;
         int var21 = var19 + var20;
         byte var22 = 6;
         int var23 = var14 * var18 + (var14 - 1) * var22;
         short var24 = 200;
         byte var25 = 52;
         byte var26 = 8;
         int var27 = var17 - var25 - 8;
         int var28 = (var16 - var23) / 2;
         int var29 = var26 + var24 + 8;
         if (var28 < var29) {
            var28 = var29;
         }

         int var30 = var17 - var21 - 8;
         var0.fill(var28 - 5, var30 - 22, var28 + var23 + 5, var30 + var21 + 3, -1073214964);
         FLPVStructures.Category[] var31 = FLPVStructures.Category.values();
         byte var32 = 68;
         byte var33 = 16;
         byte var34 = 3;

         for (int var35 = 0; var35 < var31.length; var35++) {
            int var36 = var28 + var35 * (var32 + var34);
            int var37 = var30 - 20;
            boolean var38 = var31[var35] == activeCategory;
            var0.fill(var36, var37, var36 + var32, var37 + var33, var38 ? -9545186 : -871033061);
            if (var38) {
               var0.fill(var36, var37 + var33 - 2, var36 + var32, var37 + var33, -13721346);
            }

            text(var0, var4, ellipsizeString(var4, var31[var35].title(), var32 - 10), var36 + 5, var37 + 4, var38 ? -1 : -1711276033);
         }

         for (int var50 = 0; var50 < var14; var50++) {
            int var54 = var28 + var50 * (var18 + var22);
            FLPVStructures var56 = var13[var50];
            boolean var58 = var56.ordinal() == selected;
            boolean var39 = var5 >= var56.cost() && var7 >= cooldownEndFor(var56);
            var0.fill(var54, var30, var54 + var18, var30 + var21, -267513836);
            int var40 = var54 + 2;
            int var41 = var30 + 2;
            int var42 = var18 - 4;
            int var43 = var19 - 4;
            var0.fill(var40, var41, var40 + var42, var41 + var43, -4406082);

            for (int var44 = var40 + 12; var44 < var40 + var42; var44 += 13) {
               var0.fill(var44, var41, var44 + 1, var41 + var43, 402653184);
            }

            for (int var61 = var41 + 12; var61 < var41 + var43; var61 += 13) {
               var0.fill(var40, var61, var40 + var42, var61 + 1, 402653184);
            }

            drawStructurePreview3d(var0, var56, var40, var41, var42, var43);
            var0.pose().pushPose();
            var0.pose().translate(0.0F, 0.0F, 300.0F);
            String var62 = String.valueOf(var56.cost());
            int var45 = var4.width(var62) + 20;
            int var46 = var40 + var42 - 4 - var45;
            int var47 = var41 + var43 - 14;
            int var48 = var39 ? -13188960 : -3647400;
            int var49 = var30 + var19;
            var0.fill(var54, var49, var54 + var18, var49 + var20, -15394788);
            var0.fill(var54 + 4, var49 + 4, var54 + 10, var49 + 10, var39 ? -10837761 : -7829368);
            var0.drawString(var4, ellipsize(var4, var56.title(), var18 - 16), var54 + 13, var49 + 3, -1513240, false);
            if (var58) {
               border(var0, var54, var30, var18, var21, -13721346);
            }

            var0.pose().popPose();
         }

         if (var12) {
            long var51 = (var10 - var7 + 999L) / 1000L;
            text(var0, var4, "Перезарядка: " + var51 + "с", var28, var30 - 32, -12543776);
         } else {
            text(var0, var4, "колесо/1-4 · C вкладка · ЛКМ поставить · ESC", var28, var30 - 32, -5197648);
         }

         if (var7 < placementNoticeUntil && !placementNotice.isBlank()) {
            String var52 = ellipsizeString(var4, placementNotice, Math.min(var16 - 24, 420));
            int var55 = var4.width(var52) + 16;
            int var57 = Math.max(8, (var16 - var55) / 2);
            int var59 = var30 - 52;
            int var60 = placementNoticeError ? -40350 : -9445216;
            var0.fill(var57, var59, var57 + var55, var59 + 16, -535686121);
            border(var0, var57, var59, var55, 16, var60);
            text(var0, var4, var52, var57 + 8, var59 + 4, var60);
         }

         var0.fill(var26, var27, var26 + var24, var27 + var25, -535949036);
         border(var0, var26, var27, var24, var25, 1157627903);
         var0.fill(var26 + 8, var27 + 7, var26 + 18, var27 + 14, 1442840575);
         var0.fill(var26 + 11, var27 + 9, var26 + 15, var27 + 12, -16777216);
         text(var0, var4, "СТРОИТЕЛЬСТВО", var26 + 24, var27 + 6, -1);
         var0.fill(var26 + 6, var27 + 18, var26 + var24 - 6, var27 + 19, 587202559);
         int var53 = "BASE_RED".equals(locationKey) ? -2076592 : -11887361;
         var0.fill(var26 + 10, var27 + 25, var26 + 21, var27 + 37, var53);
         text(var0, var4, locationName(), var26 + 26, var27 + 27, -1);
         var0.pose().popPose();
      }
   }

   private static FormattedCharSequence ellipsize(Font var0, String var1, int var2) {
      if (var0.width(var1) <= var2) {
         return Component.literal(var1).getVisualOrderText();
      } else {
         String var3 = var1;

         while (var3.length() > 1 && var0.width(var3 + "…") > var2) {
            var3 = var3.substring(0, var3.length() - 1);
         }

         return Component.literal(var3 + "…").getVisualOrderText();
      }
   }

   private static String ellipsizeString(Font var0, String var1, int var2) {
      if (var0.width(var1) <= var2) {
         return var1;
      } else {
         String var3 = var1;

         while (var3.length() > 1 && var0.width(var3 + "...") > var2) {
            var3 = var3.substring(0, var3.length() - 1);
         }

         return var3 + "...";
      }
   }

   private static void msIcon(GuiGraphics var0, int var1, int var2, int var3) {
      int var4 = var1 + 4;
      int var5 = var2 + 4;

      for (int var6 = -4; var6 <= 4; var6++) {
         int var7 = 4 - Math.abs(var6);
         var0.fill(var4 - var7, var5 + var6, var4 + var7 + 1, var5 + var6 + 1, var3);
      }
   }

   private static void drawStructureIcon(GuiGraphics var0, FLPVStructures var1, int var2, int var3, int var4, int var5) {
      int var6 = var3 + var5 - 10;
      if (var1 == FLPVStructures.SANDBAGS_LOW) {
         drawSandbagRow(var0, var2 + 18, var6 - 12, 8, 6, 6, -10323826, -12760483);
         drawSandbagRow(var0, var2 + 24, var6 - 6, 7, 6, 5, -9401693, -12101778);
      } else if (var1 == FLPVStructures.SANDBAGS_WALL) {
         drawSandbagRow(var0, var2 + 12, var6 - 24, 9, 6, 7, -10323826, -12760483);
         drawSandbagRow(var0, var2 + 18, var6 - 18, 8, 6, 6, -9401693, -12101778);
         drawSandbagRow(var0, var2 + 12, var6 - 12, 9, 6, 7, -10915189, -12760483);
         drawSandbagRow(var0, var2 + 18, var6 - 6, 8, 6, 6, -9993056, -12101778);
      } else if (var1 != FLPVStructures.SAND_BLOCKS) {
         int var13 = var2 + var4 / 2;
         int var14 = var3 + var5 / 2 + 3;
         var0.fill(var13 - 20, var14 + 8, var13 + 20, var14 + 12, -10525093);
         var0.fill(var13 - 13, var14 - 10, var13 + 13, var14 + 8, -8353160);
         var0.fill(var13 - 9, var14 - 6, var13 + 9, var14 + 4, -4208712);
         var0.fill(var13 - 24, var14 + 12, var13 + 24, var14 + 14, 1711276032);
      } else {
         byte var7 = 18;
         byte var8 = 12;

         for (int var9 = 0; var9 < 2; var9++) {
            for (int var10 = 0; var10 < 3; var10++) {
               int var11 = var2 + 18 + var10 * (var7 - 1) + (var9 == 0 ? 8 : 0);
               int var12 = var6 - 18 + var9 * (var8 - 1);
               var0.fill(var11, var12, var11 + var7, var12 + var8, -10256742);
               var0.fill(var11, var12, var11 + var7, var12 + 2, -8742731);
               var0.fill(var11, var12 + var8 - 2, var11 + var7, var12 + var8, -12298900);
               var0.fill(var11 + var7 - 2, var12, var11 + var7, var12 + var8, -11838091);
            }
         }
      }
   }

   private static void drawStructurePreview3d(GuiGraphics var0, FLPVStructures var1, int var2, int var3, int var4, int var5) {
      if (!var1.hasGeoModel()) {
         drawStructureIcon(var0, var1, var2, var3, var4, var5);
      } else {
         Minecraft var6 = Minecraft.getInstance();
         BufferSource var7 = var6.renderBuffers().bufferSource();
         var0.flush();
         var7.endBatch();
         var0.pose().pushPose();
         FLPVBuildMode.PreviewFrame var8 = previewFrame(var1, var4, var5);
         var0.pose().translate(var2 + var4 * 0.5F, var3 + var5 * 0.5F, 100.0F);
         var0.pose().mulPose(Axis.XP.rotationDegrees(-18.0F));
         var0.pose().mulPose(Axis.YP.rotationDegrees(145.0F));
         var0.pose().scale(var8.scale(), -var8.scale(), var8.scale());
         var0.pose().translate(-var8.centerX(), -var8.centerY(), -var8.centerZ());
         RenderSystem.enableDepthTest();
         Lighting.setupForEntityInInventory();
         float var9 = var1.mesh() != null ? 1.35F : 2.65F;
         RenderSystem.setShaderColor(var9, var9, var9, 1.0F);

         try {
            BuildStructureRenderer.render(var1, var0.pose(), var7, 15728880);
            var7.endBatch();
         } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            Lighting.setupFor3DItems();
            RenderSystem.disableDepthTest();
            var0.pose().popPose();
         }
      }
   }

   private static FLPVBuildMode.PreviewFrame previewFrame(FLPVStructures var0, int var1, int var2) {
      StructureCollisionGeometry.ModelBox var3 = StructureCollisionGeometry.boundsFor(var0);
      double var4 = var3.minX() + var0.geoWorldXOffset();
      double var6 = var3.minY() + var0.geoWorldYOffset();
      double var8 = var3.minZ() + var0.geoWorldZOffset();
      double var10 = var3.maxX() + var0.geoWorldXOffset();
      double var12 = var3.maxY() + var0.geoWorldYOffset();
      double var14 = var3.maxZ() + var0.geoWorldZOffset();
      double var16 = (var4 + var10) * 0.5;
      double var18 = (var6 + var12) * 0.5;
      double var20 = (var8 + var14) * 0.5;
      Matrix4f var22 = new Matrix4f().rotationX((float)Math.toRadians(-18.0)).rotateY((float)Math.toRadians(145.0)).scale(1.0F, -1.0F, 1.0F);
      double var23 = Double.POSITIVE_INFINITY;
      double var25 = Double.POSITIVE_INFINITY;
      double var27 = Double.NEGATIVE_INFINITY;
      double var29 = Double.NEGATIVE_INFINITY;

      for (int var31 = 0; var31 < 2; var31++) {
         for (int var32 = 0; var32 < 2; var32++) {
            for (int var33 = 0; var33 < 2; var33++) {
               Vector4f var34 = new Vector4f(
                  (float)((var31 == 0 ? var4 : var10) - var16),
                  (float)((var32 == 0 ? var6 : var12) - var18),
                  (float)((var33 == 0 ? var8 : var14) - var20),
                  1.0F
               );
               var22.transform(var34);
               var23 = Math.min(var23, (double)var34.x);
               var25 = Math.min(var25, (double)var34.y);
               var27 = Math.max(var27, (double)var34.x);
               var29 = Math.max(var29, (double)var34.y);
            }
         }
      }

      double var40 = Math.max(0.01, var27 - var23);
      double var41 = Math.max(0.01, var29 - var25);
      double var35 = Math.max(8.0, var1 - 10.0) / var40;
      double var37 = Math.max(8.0, var2 - 8.0) / var41;
      float var39 = (float)Math.max(0.05, Math.min(128.0, Math.min(var35, var37) * 0.92));
      return new FLPVBuildMode.PreviewFrame(var39, var16, var18, var20);
   }

   private static void drawSandbagRow(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5, int var6, int var7) {
      for (int var8 = 0; var8 < var5; var8++) {
         int var9 = var1 + var8 * (var3 - 1);
         var0.fill(var9, var2 + 1, var9 + var3, var2 + var4 - 1, var6);
         var0.fill(var9 + 1, var2, var9 + var3 - 1, var2 + var4, var6);
         var0.fill(var9, var2 + var4 - 2, var9 + var3, var2 + var4, var7);
         var0.fill(var9 + var3 / 2, var2 + 1, var9 + var3 / 2 + 1, var2 + var4 - 1, 1427973165);
      }
   }

   private static String locationName() {
      if ("BASE_RED".equals(locationKey)) {
         return "База Красных";
      } else if ("BASE_BLUE".equals(locationKey)) {
         return "База Синих";
      } else {
         return locationKey != null && locationKey.startsWith("P_") ? "Точка " + locationKey.substring(2) : "Локация";
      }
   }

   private static void text(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5) {
      var0.drawString(var1, var2, var3, var4, var5, false);
   }

   private static void border(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var1 + var3, var2 + 1, var5);
      var0.fill(var1, var2 + var4 - 1, var1 + var3, var2 + var4, var5);
      var0.fill(var1, var2, var1 + 1, var2 + var4, var5);
      var0.fill(var1 + var3 - 1, var2, var1 + var3, var2 + var4, var5);
   }

   private static FLPVStructures selectedStructure() {
      FLPVStructures[] var0 = FLPVStructures.values();
      if (selected < 0 || selected >= var0.length) {
         selected = 0;
      }

      return var0[selected];
   }

   private static boolean belongsToActiveCategory(int var0) {
      FLPVStructures[] var1 = FLPVStructures.values();
      return var0 >= 0 && var0 < var1.length && var1[var0].appearsInBuildMenu() && var1[var0].category() == activeCategory;
   }

   private static FLPVStructures[] structuresFor(FLPVStructures.Category var0) {
      FLPVStructures[] var1 = FLPVStructures.values();
      int var2 = 0;

      for (FLPVStructures var6 : var1) {
         if (var6.appearsInBuildMenu() && var6.category() == var0) {
            var2++;
         }
      }

      FLPVStructures[] var9 = new FLPVStructures[var2];
      int var10 = 0;

      for (FLPVStructures var8 : var1) {
         if (var8.appearsInBuildMenu() && var8.category() == var0) {
            var9[var10++] = var8;
         }
      }

      return var9;
   }

   private static int activeIndex(FLPVStructures[] var0) {
      for (int var1 = 0; var1 < var0.length; var1++) {
         if (var0[var1].ordinal() == selected) {
            return var1;
         }
      }

      return 0;
   }

   private static void switchCategory() {
      FLPVStructures.Category[] var0 = FLPVStructures.Category.values();
      int var1 = 0;

      for (int var2 = 0; var2 < var0.length; var2++) {
         if (var0[var2] == activeCategory) {
            var1 = var2;
            break;
         }
      }

      activeCategory = var0[(var1 + 1) % var0.length];
      FLPVStructures[] var3 = structuresFor(activeCategory);
      if (var3.length > 0) {
         selected = var3[0].ordinal();
      }
   }

   private record CollisionCell(BlockPos pos, StructureCollisionBlock.Segment segment, StructureCollisionBlock.Segment crossSegment) {
   }

   private record PreviewFrame(float scale, double centerX, double centerY, double centerZ) {
   }
}
