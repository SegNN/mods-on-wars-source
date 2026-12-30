package com.flpv.client;

import com.flpv.compat.MtsVehicleSpawnCompat;
import com.flpv.data.CapturePoint;
import com.flpv.data.FLPVStructures;
import com.flpv.data.MapBase;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVVehicleSpawnRequestPacket;
import com.flpv.network.FLPVVehicleTerminalExitPacket;
import com.flpv.network.FLPVVehicleTerminalSyncPacket;
import com.flpv.server.FLPVLevels;
import com.flpv.server.FLPVVehicleTerminalManager;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import mcinterface1201.InterfaceRender;
import mcinterface1201.WrapperPlayer;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.baseclasses.RotationMatrix;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.items.instances.ItemVehicle;
import minecrafttransportsimulator.jsondefs.JSONVehicle;
import minecrafttransportsimulator.mcinterface.IWrapperNBT;
import minecrafttransportsimulator.packloading.PackParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import org.apache.logging.log4j.LogManager;

public final class FLPVVehicleSpawnMode {
   public static boolean active;
   public static double camX;
   public static double camY;
   public static double camZ;
   public static float camYaw;
   public static float camPitch;
   public static boolean waitingForTerminalSync = false;
   public static final List<FLPVVehicleCatalog.VehicleEntry> currentVehicles = new ArrayList<>();
   public static final Map<String, FLPVVehicleTerminalManager.VehicleConfig> vehicleConfigs = new HashMap<>();
   public static final Map<String, FLPVVehicleTerminalManager.StockState> stockStates = new HashMap<>();
   public static String activeTerminalCategory = "LAND";
   private static final Map<String, FLPVVehicleSpawnMode.GUIPreview> guiPreviewCache = new HashMap<>();
   private static final float CARD_PREVIEW_PITCH = 12.0F;
   private static final float CARD_PREVIEW_YAW = -135.0F;
   private static final Point3D ZERO_OFFSET = new Point3D();
   private static final Set<String> LOGGED_FAILED_PREVIEW_KEYS = ConcurrentHashMap.newKeySet();
   private static double previousCamX;
   private static double previousCamY;
   private static double previousCamZ;
   private static double lockX;
   private static double lockY;
   private static double lockZ;
   private static long terminalId;
   static double terminalX;
   static double terminalY;
   static double terminalZ;
   private static int terminalRotationQuarter;
   static int selected;
   static boolean hasTarget;
   static boolean targetValid;
   static double targetX;
   static double targetY;
   static double targetZ;
   static float targetYaw;
   static boolean field;
   private static boolean rWasDown;
   private static final boolean[] NUMBER_WAS_DOWN = new boolean[4];
   private static String notice = "";
   private static long noticeUntil;
   private static boolean noticeError;
   private static final int BOUNDARY_SEGMENTS = 96;
   private static final double MOVE_SPEED = 0.48;
   private static final double MAX_CAMERA_HEIGHT_ABOVE_GROUND = 12.0;
   private static final double MIN_CAMERA_HEIGHT_ABOVE_GROUND = 2.0;
   private static final double MAX_CAMERA_HEIGHT_ABOVE_ENTRY = 10.0;
   private static double serverSpawnX;
   private static double serverSpawnY;
   private static double serverSpawnZ;
   private static float serverSpawnYaw;
   private static boolean hasServerSpawn;

   public static void clearGuiPreviews() {
      LOGGED_FAILED_PREVIEW_KEYS.clear();

      for (FLPVVehicleSpawnMode.GUIPreview var1 : guiPreviewCache.values()) {
         if (var1.vehicle != null) {
            MtsVehiclePreview.silence(var1.vehicle);
            if (var1.vehicle.isValid) {
               try {
                  var1.vehicle.remove();
               } catch (Throwable var5) {
               }
            }
         }

         for (MtsVehiclePreview.PreviewPart var3 : var1.parts) {
            if (var3.entity() != null) {
               MtsVehiclePreview.silence(var3.entity());
               if (var3.entity().isValid) {
                  try {
                     var3.entity().remove();
                  } catch (Throwable var6) {
                  }
               }
            }
         }
      }

      guiPreviewCache.clear();
   }

   public static boolean hasItemIcon(String var0, String var1) {
      String[] var2 = var0.split(":");
      if (var2.length != 2) {
         return false;
      } else {
         String var3 = var2[0];
         String var4 = var2[1];
         ResourceLocation var5 = new ResourceLocation(var3, "textures/items/" + var4 + var1 + ".png");
         ResourceLocation var6 = new ResourceLocation(var3, "textures/items/" + var4 + "_" + var1 + ".png");
         ResourceLocation var7 = new ResourceLocation(var3, "textures/items/" + var4 + ".png");
         ResourceManager var8 = Minecraft.getInstance().getResourceManager();
         return var8.getResource(var5).isPresent() || var8.getResource(var6).isPresent() || var8.getResource(var7).isPresent();
      }
   }

   private static void render3DVehicleCard(GuiGraphics var0, FLPVVehicleSpawnMode.GUIPreview var1, int var2, int var3, float var4, float var5, float var6) {
      Minecraft var7 = Minecraft.getInstance();
      BufferSource var8 = var7.renderBuffers().bufferSource();
      var0.flush();
      var8.endBatch();
      var0.pose().pushPose();
      var0.pose().translate(var2 + var4 / 2.0F, var3 + 28.0F, 150.0F);
      double var9 = 34.0;
      float var11 = (float)(var9 / Math.max(0.5, var1.maxDimension));
      var0.pose().mulPose(Axis.ZP.rotationDegrees(180.0F));
      var0.pose().scale(var11, var11, var11);
      var0.pose().mulPose(Axis.XP.rotationDegrees(12.0F));
      var0.pose().mulPose(Axis.YP.rotationDegrees(-135.0F));
      var0.pose().translate(0.0F, (float)(-var1.centerY), 0.0F);
      RenderSystem.enableDepthTest();
      RenderSystem.depthFunc(515);
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
      Lighting.setupForEntityInInventory();
      PoseStack var12 = InterfaceRender.matrixStack;
      MultiBufferSource var13 = InterfaceRender.renderBuffer;
      Point3D var14 = InterfaceRender.renderCameraOffset;
      boolean var16 = false;
      boolean var17 = false;

      try {
         Field var18 = InterfaceRender.class.getDeclaredField("renderingGUI");
         var18.setAccessible(true);
         var16 = var18.getBoolean(null);
         var18.setBoolean(null, true);
         var17 = true;
      } catch (Throwable var27) {
      }

      InterfaceRender.matrixStack = var0.pose();
      InterfaceRender.renderBuffer = var8;
      InterfaceRender.renderCameraOffset = ZERO_OFFSET;

      try {
         var0.pose().pushPose();
         var0.pose().translate(var1.vehicle.position.x, var1.vehicle.position.y, var1.vehicle.position.z);
         var1.vehicle.render(false, var6);
         var0.pose().popPose();

         for (MtsVehiclePreview.PreviewPart var19 : var1.parts) {
            var0.pose().pushPose();
            var0.pose().translate(var19.entity().position.x, var19.entity().position.y, var19.entity().position.z);
            var19.entity().render(false, var6);
            var0.pose().popPose();
         }

         var0.pose().pushPose();
         var0.pose().translate(var1.vehicle.position.x, var1.vehicle.position.y, var1.vehicle.position.z);
         var1.vehicle.render(true, var6);
         var0.pose().popPose();

         for (MtsVehiclePreview.PreviewPart var31 : var1.parts) {
            var0.pose().pushPose();
            var0.pose().translate(var31.entity().position.x, var31.entity().position.y, var31.entity().position.z);
            var31.entity().render(true, var6);
            var0.pose().popPose();
         }

         var8.endBatch();
      } finally {
         if (var17) {
            try {
               Field var21 = InterfaceRender.class.getDeclaredField("renderingGUI");
               var21.setAccessible(true);
               var21.setBoolean(null, var16);
            } catch (Throwable var26) {
            }
         }

         InterfaceRender.matrixStack = var12;
         InterfaceRender.renderBuffer = var13;
         InterfaceRender.renderCameraOffset = var14;
      }

      Lighting.setupFor3DItems();
      RenderSystem.disableDepthTest();
      var0.pose().popPose();
   }

   private FLPVVehicleSpawnMode() {
   }

   public static void handleTerminalSync(FLPVVehicleTerminalSyncPacket var0) {
      FLPVClientData.PlacedStructure var1 = null;

      for (FLPVClientData.PlacedStructure var3 : FLPVClientData.placedStructures()) {
         if (var3.id() == var0.terminalId()) {
            var1 = var3;
            break;
         }
      }

      if (var1 != null) {
         currentVehicles.clear();
         vehicleConfigs.clear();
         stockStates.clear();

         for (FLPVVehicleTerminalManager.VehicleConfig var13 : var0.configs()) {
            String var4 = (var13.registryName + "/" + var13.subName).toUpperCase(Locale.ROOT);
            vehicleConfigs.put(var4, var13);
            String[] var5 = var13.registryName.split(":");
            if (var5.length == 2) {
               String var6 = var5[0];
               String var7 = var5[1];
               ItemVehicle var8 = (ItemVehicle)(Object)PackParser.getItem(var6, var7, var13.subName);
               String var9 = var13.registryName;
               ItemStack var10 = ItemStack.EMPTY;
               if (var8 != null) {
                  var9 = var8.getItemName();
                  if (var9 == null || var9.isBlank()) {
                     var9 = var8.subDefinition.name;
                  }

                  if (var9 == null || var9.isBlank()) {
                     var9 = ((JSONVehicle)var8.definition).systemName;
                  }

                  var10 = FLPVVehicleCatalog.iconFor(var8);
               }

               currentVehicles.add(new FLPVVehicleCatalog.VehicleEntry(var13.registryName, var13.subName, var9, var10, var13.savedNbt));
            }
         }

         for (FLPVVehicleTerminalManager.StockState var14 : var0.stocks()) {
            String var15 = (var14.registryName + "/" + var14.subName).toUpperCase(Locale.ROOT);
            stockStates.put(var15, var14);
         }

         if (active && terminalId == var0.terminalId()) {
            selected = Math.min(selected, Math.max(0, currentVehicles.size() - 1));
         } else {
            tryEnterAfterSync(var1, var0.category(), var0.spawnX(), var0.spawnY(), var0.spawnZ(), var0.spawnYaw());
         }
      }
   }

   public static void tryEnterAfterSync(FLPVClientData.PlacedStructure var0, String var1, double var2, double var4, double var6, float var8) {
      Minecraft var9 = Minecraft.getInstance();
      if (var0 != null && var9.player != null && var9.level != null && var9.screen == null) {
         terminalId = var0.id();
         terminalX = var0.x();
         terminalY = var0.y();
         terminalZ = var0.z();
         terminalRotationQuarter = var0.rotationQuarter();
         activeTerminalCategory = var1;
         serverSpawnX = var2;
         serverSpawnY = var4;
         serverSpawnZ = var6;
         serverSpawnYaw = var8;
         hasServerSpawn = false;
         lockX = var9.player.getX();
         lockY = var9.player.getY();
         lockZ = var9.player.getZ();
         camX = var9.player.getX();
         camY = var9.player.getEyeY();
         camZ = var9.player.getZ();
         previousCamX = camX;
         previousCamY = camY;
         previousCamZ = camZ;
         camYaw = var9.player.getYRot();
         camPitch = var9.player.getXRot();
         selected = Math.min(selected, Math.max(0, currentVehicles.size() - 1));
         targetYaw = var8;
         hasTarget = false;
         targetValid = false;
         notice = "";
         MtsVehiclePreview.clear();
         clearGuiPreviews();
         active = true;
      }
   }

   static void enterField(double var0, double var2, double var4, float var6) {
      Minecraft var7 = Minecraft.getInstance();
      if (var7.player != null && var7.level != null) {
         terminalId = 0L;
         terminalX = var0;
         terminalY = var2;
         terminalZ = var4;
         lockX = var7.player.getX();
         lockY = var7.player.getY();
         lockZ = var7.player.getZ();
         previousCamX = camX = var7.player.getX();
         previousCamY = camY = var7.player.getEyeY() + 2.0;
         previousCamZ = camZ = var7.player.getZ();
         camYaw = var7.player.getYRot();
         camPitch = var7.player.getXRot();
         selected = 0;
         targetYaw = var6;
         targetValid = false;
         hasTarget = false;
         notice = "";
         field = true;
         active = true;
      }
   }

   static String notice() {
      return System.currentTimeMillis() < noticeUntil ? notice : "";
   }

   static boolean noticeIsError() {
      return noticeError;
   }

   private static int vehicleCount() {
      return field ? FLPVFieldSpawn.CARDS.size() : currentVehicles.size();
   }

   public static void exit() {
      if (field) {
         field = false;
         active = false;
         hasTarget = false;
      } else {
         active = false;
         hasTarget = false;
         hasServerSpawn = false;
         MtsVehiclePreview.clear();
         clearGuiPreviews();
         if (Minecraft.getInstance().getConnection() != null) {
            FLPVNetwork.CHANNEL.sendToServer(new FLPVVehicleTerminalExitPacket());
         }
      }
   }

   public static void clientTick() {
      if (active) {
         Minecraft var0 = Minecraft.getInstance();
         if (var0.player != null
            && var0.level != null
            && var0.screen == null
            && var0.player.isAlive()
            && !var0.player.isSpectator()
            && !FLPVClientData.isKnocked(var0.player.getUUID())
            && (field ? FLPVFieldSpawn.nearTerminal() : findTerminal() != null)) {
            var0.player.setDeltaMovement(Vec3.ZERO);
            camYaw = var0.player.getYRot();
            camPitch = var0.player.getXRot();
            Vec3 var1 = lookVector(camYaw, camPitch);
            double var2 = -Math.sin(Math.toRadians(camYaw));
            double var4 = Math.cos(Math.toRadians(camYaw));
            double var6 = -var4;
            double var10 = 0.0;
            double var12 = 0.0;
            double var14 = 0.0;
            if (var0.options.keyUp.isDown()) {
               var10++;
            }

            if (var0.options.keyDown.isDown()) {
               var10--;
            }

            if (var0.options.keyRight.isDown()) {
               var12++;
            }

            if (var0.options.keyLeft.isDown()) {
               var12--;
            }

            if (var0.options.keyJump.isDown()) {
               var14++;
            }

            if (var0.options.keyShift.isDown()) {
               var14--;
            }

            previousCamX = camX;
            previousCamY = camY;
            previousCamZ = camZ;
            camX = camX + (var1.x * var10 + var6 * var12) * 0.48;
            camY = camY + (var1.y * var10 + var14) * 0.48;
            camZ = camZ + (var1.z * var10 + var2 * var12) * 0.48;
            clampCamera();
            long var16 = var0.getWindow().getWindow();

            for (int var18 = 0; var18 < NUMBER_WAS_DOWN.length && var18 < vehicleCount(); var18++) {
               boolean var19 = InputConstants.isKeyDown(var16, 49 + var18);
               if (var19 && !NUMBER_WAS_DOWN[var18]) {
                  selected = var18;
               }

               NUMBER_WAS_DOWN[var18] = var19;
            }

            boolean var20 = InputConstants.isKeyDown(var16, 82);
            if (var20 && !rWasDown) {
               targetYaw += 90.0F;
            }

            rWasDown = var20;
            updateTarget();
            if (!field) {
               updatePreview();
            }
         } else {
            exit();
         }
      }
   }

   public static void scroll(double var0) {
      int var2 = vehicleCount();
      if (var2 != 0) {
         selected = Math.floorMod(selected + (var0 < 0.0 ? 1 : -1), var2);
      }
   }

   private static String getClientZoneKey() {
      Minecraft var0 = Minecraft.getInstance();
      double var1 = terminalX;
      double var3 = terminalZ;

      for (MapBase var6 : FLPVClientData.bases()) {
         if (var1 >= var6.minX() && var1 <= var6.maxX() && var3 >= var6.minZ() && var3 <= var6.maxZ()) {
            return "BASE_" + (var6.team() == MapBase.Team.RED ? "RED" : "BLUE");
         }
      }

      for (CapturePoint var18 : FLPVClientData.points()) {
         double var7 = var1 - var18.x();
         double var9 = var3 - var18.z();
         if (var7 * var7 + var9 * var9 <= var18.radius() * var18.radius()) {
            return "P_" + Character.toUpperCase(var18.letter());
         }
      }

      double var17 = Double.POSITIVE_INFINITY;
      String var19 = "BASE_RED";

      for (MapBase var21 : FLPVClientData.bases()) {
         double var10 = var1 - var21.centerX();
         double var12 = var3 - var21.centerZ();
         double var14 = var10 * var10 + var12 * var12;
         if (var14 < var17) {
            var17 = var14;
            var19 = "BASE_" + (var21.team() == MapBase.Team.RED ? "RED" : "BLUE");
         }
      }

      for (CapturePoint var22 : FLPVClientData.points()) {
         double var23 = var1 - var22.x();
         double var24 = var3 - var22.z();
         double var25 = var23 * var23 + var24 * var24;
         if (var25 < var17) {
            var17 = var25;
            var19 = "P_" + Character.toUpperCase(var22.letter());
         }
      }

      return var19;
   }

   public static void requestSpawn() {
      if (field) {
         if (active) {
            FLPVFieldSpawn.request();
         }
      } else if (active && hasTarget && targetValid) {
         List var0 = currentVehicles;
         if (selected >= 0 && selected < var0.size()) {
            FLPVVehicleCatalog.VehicleEntry var1 = (FLPVVehicleCatalog.VehicleEntry)var0.get(selected);
            String var2 = (var1.registryName() + "/" + var1.subName()).toUpperCase(Locale.ROOT);
            FLPVVehicleTerminalManager.VehicleConfig var3 = vehicleConfigs.get(var2);
            if (var3 != null) {
               if (!var3.available) {
                  setNotice("Эта техника заблокирована.", true);
                  return;
               }

               int var4 = FLPVLevels.getRankIndex(FLPVClientData.clientRankXp);
               int var5 = FLPVVehicleTerminalManager.parseRank(var3.minRank);
               Minecraft var6 = Minecraft.getInstance();
               boolean var7 = var6.player != null && var6.player.hasPermissions(2);
               if (var4 < var5 && !var7) {
                  String var10 = FLPVLevels.getRankNameForIndex(var5);
                  setNotice("Ваше звание слишком низкое! Требуется: " + var10, true);
                  return;
               }

               int var8 = FLPVClientData.supply(getClientZoneKey());
               if (var8 < var3.spawnCostMS) {
                  setNotice("Недостаточно Supplies! Требуется: " + var3.spawnCostMS + " MS (доступно " + var8 + " MS).", true);
                  return;
               }

               FLPVVehicleTerminalManager.StockState var9 = stockStates.get(var2);
               if (var9 != null && var9.currentStock <= 0) {
                  setNotice("Техника на перезарядке! Осталось: " + var9.cooldownTicks / 20 + "с", true);
                  return;
               }
            }

            FLPVNetwork.CHANNEL
               .sendToServer(new FLPVVehicleSpawnRequestPacket(terminalId, var1.registryName(), var1.subName(), targetX, targetY, targetZ, targetYaw));
            setNotice("Запрос отправлен…", false);
         } else {
            setNotice("Техника не найдена.", true);
         }
      } else {
         setNotice("Техника должна быть размещена не дальше 20 блоков от пункта технического обслуживания.", true);
      }
   }

   public static void handleSpawnResult(boolean var0, String var1) {
      if (var0) {
         exit();
         Minecraft var2 = Minecraft.getInstance();
         if (var2.player != null && var1 != null && !var1.isBlank()) {
            var2.player.displayClientMessage(Component.literal(var1), true);
         }
      } else {
         setNotice(var1 != null && !var1.isBlank() ? var1 : "Не удалось вызвать технику.", true);
      }
   }

   public static double lerpCamX(float var0) {
      return previousCamX + (camX - previousCamX) * var0;
   }

   public static double lerpCamY(float var0) {
      return previousCamY + (camY - previousCamY) * var0;
   }

   public static double lerpCamZ(float var0) {
      return previousCamZ + (camZ - previousCamZ) * var0;
   }

   public static float fogNear() {
      return 35.0F;
   }

   public static float fogFar() {
      return 50.0F;
   }

   public static void renderWorld(PoseStack var0, BufferSource var1, Vec3 var2, Frustum var3) {
      if (active) {
         if (field) {
            FLPVFieldSpawn.renderGhost(var0, var1, var2);
            renderBoundary(var0, var1, var2);
         } else {
            MtsVehiclePreview.render(var0, var1, var2, Minecraft.getInstance().getFrameTime());
            AABB var4 = MtsVehiclePreview.previewBounds();
            if (var4 != null) {
               AABB var5 = var4.move(-var2.x, -var2.y, -var2.z);
               float var6 = targetValid ? 0.08F : 0.88F;
               float var7 = targetValid ? 0.82F : 0.08F;
               float var8 = targetValid ? 0.12F : 0.06F;
               VertexConsumer var9 = var1.getBuffer(RenderType.debugFilledBox());
               LevelRenderer.addChainedFilledBoxVertices(
                  var0, var9, var5.minX, var5.minY, var5.minZ, var5.maxX, var5.maxY, var5.maxZ, var6, var7, var8, 0.16F
               );
               var1.endBatch(RenderType.debugFilledBox());
               VertexConsumer var10 = var1.getBuffer(RenderType.lines());
               LevelRenderer.renderLineBox(var0, var10, var5, var6, var7, var8, 0.72F);
               var1.endBatch(RenderType.lines());
            }

            renderBoundary(var0, var1, var2);
         }
      }
   }

   private static void renderBoundary(PoseStack var0, BufferSource var1, Vec3 var2) {
      VertexConsumer var3 = var1.getBuffer(RenderType.lines());

      for (int var4 = 0; var4 < 96; var4++) {
         double var5 = (Math.PI * 2) * var4 / 96.0;
         double var7 = terminalX + Math.cos(var5) * 20.0;
         double var9 = terminalZ + Math.sin(var5) * 20.0;
         AABB var11 = new AABB(var7 - 0.12, terminalY + 0.05, var9 - 0.12, var7 + 0.12, terminalY + 8.0, var9 + 0.12)
            .move(-var2.x, -var2.y, -var2.z);
         LevelRenderer.renderLineBox(var0, var3, var11, 0.72F, 0.74F, 0.76F, 0.55F);
      }

      var1.endBatch(RenderType.lines());
   }

   public static void renderHud(GuiGraphics var0, int var1, int var2) {
      if (active) {
         if (field) {
            FLPVFieldSpawn.renderHud(var0);
         } else {
            Minecraft var3 = Minecraft.getInstance();
            Font var4 = var3.font;
            List var5 = currentVehicles;
            float var6 = 0.7692308F;
            var0.pose().pushPose();
            var0.pose().scale(var6, var6, 1.0F);
            int var7 = (int)(var1 / var6);
            int var8 = (int)(var2 / var6);
            byte var9 = 8;
            int var10 = var5.size() <= 2 ? 168 : 132;
            byte var11 = 78;
            int var12 = Math.max(1, Math.min(7, (var7 - 230) / (var10 + var9)));
            int var13 = Math.min(var12, var5.size());
            int var14 = Math.max(0, Math.min(selected - var13 / 2, var5.size() - var13));
            int var15 = var13 * var10 + Math.max(0, var13 - 1) * var9;
            short var16 = 216;
            int var17 = var13 <= 2 ? var16 + Math.max(0, (var7 - var16 - var15) / 2) : Math.max(var16, (var7 - var15) / 2);
            int var18 = var8 - var11 - 14;
            if (var13 > 0) {
               var0.fill(var17 - 8, var18 - 28, var17 + var15 + 8, var18 + var11 + 6, -1073214964);
            }

            for (int var19 = 0; var19 < var13; var19++) {
               int var20 = var14 + var19;
               FLPVVehicleCatalog.VehicleEntry var21 = (FLPVVehicleCatalog.VehicleEntry)var5.get(var20);
               int var22 = var17 + var19 * (var10 + var9);
               boolean var23 = var20 == selected;
               var0.pose().pushPose();
               if (var23) {
                  float var24 = var22 + var10 / 2.0F;
                  float var25 = var18 + var11 / 2.0F;
                  var0.pose().translate(var24, var25, 0.0F);
                  var0.pose().scale(1.05F, 1.05F, 1.0F);
                  var0.pose().translate(-var24, -var25, 0.0F);
               }

               var0.fill(var22, var18, var22 + var10, var18 + var11, -317845484);
               var0.fill(var22 + 2, var18 + 2, var22 + var10 - 2, var18 + 58, -15460840);
               boolean var52 = hasItemIcon(var21.registryName(), var21.subName());
               if (var52 && var21.icon() != null && !var21.icon().isEmpty()) {
                  var0.pose().pushPose();
                  var0.pose().translate(var22 + var10 / 2.0F, var18 + 28.0F, 50.0F);
                  var0.pose().scale(2.2F, 2.2F, 1.0F);
                  var0.pose().translate(-8.0F, -8.0F, 0.0F);
                  var0.renderItem(var21.icon(), 0, 0);
                  var0.pose().popPose();
               } else {
                  String var55 = (var21.registryName() + "/" + var21.subName()).toUpperCase(Locale.ROOT);

                  try {
                     FLPVVehicleSpawnMode.GUIPreview var26 = guiPreviewCache.computeIfAbsent(
                        var55,
                        var2x -> new FLPVVehicleSpawnMode.GUIPreview(
                           WrapperWorld.getWrapperFor(var3.level), WrapperPlayer.getWrapperFor(var3.player), var21
                        )
                     );
                     render3DVehicleCard(var0, var26, var22, var18, var10, var11, var3.getFrameTime());
                  } catch (Throwable var34) {
                     if (LOGGED_FAILED_PREVIEW_KEYS.add(var55)) {
                        LogManager.getLogger("flpv").warn("Failed to render 3D vehicle card for {}: {}", var55, var34.getMessage(), var34);
                     }

                     drawVehicleSilhouette(var0, var22 + var10 / 2, var18 + 28);
                  }
               }

               var0.fill(var22, var18 + 60, var22 + var10, var18 + var11, -15394788);
               String var56 = var21.title();
               if (var23) {
                  drawWrappedTitle(var0, var4, var56, var22 + 6, var18 + 62, var10 - 12, 2);
               } else {
                  var0.drawString(var4, ellipsize(var4, var56, var10 - 12), var22 + 6, var18 + 66, -1513240, false);
               }

               if (var23) {
                  border(var0, var22, var18, var10, var11, -13721346);
                  border(var0, var22 + 1, var18 + 1, var10 - 2, var11 - 2, -2010210050);
               } else {
                  border(var0, var22, var18, var10, var11, 858693886);
               }

               var0.pose().popPose();
            }

            if (var5.isEmpty()) {
               String var35 = "Техника в терминале не найдена";
               int var39 = var4.width(var35) + 20;
               int var43 = (var7 - var39) / 2;
               var0.fill(var43, var8 - 72, var43 + var39, var8 - 50, -803989991);
               border(var0, var43, var8 - 72, var39, 22, 1157627903);
               var0.drawString(var4, var35, var43 + 10, var8 - 65, -2763307, false);
            }

            if (!var5.isEmpty() && selected >= 0 && selected < var5.size()) {
               FLPVVehicleCatalog.VehicleEntry var37 = (FLPVVehicleCatalog.VehicleEntry)var5.get(selected);
               String var41 = (var37.registryName() + "/" + var37.subName()).toUpperCase(Locale.ROOT);
               FLPVVehicleTerminalManager.VehicleConfig var45 = vehicleConfigs.get(var41);
               FLPVVehicleTerminalManager.StockState var48 = stockStates.get(var41);
               byte var50 = 8;
               int var53 = var8 - 132;
               short var57 = 200;
               byte var59 = 124;
               var0.fill(var50, var53, var50 + var57, var53 + var59, -535949036);
               border(var0, var50, var53, var57, var59, 1157627903);
               var0.drawString(var4, ellipsizeString(var4, var37.title(), var57 - 24), var50 + 12, var53 + 8, -1, false);
               var0.drawString(var4, "ХАРАКТЕРИСТИКИ", var50 + 12, var53 + 22, -5592406, false);
               var0.fill(var50 + 10, var53 + 34, var50 + var57 - 10, var53 + 35, 587202559);
               int var27 = FLPVVehicleTerminalManager.parseRank(var45 != null ? var45.minRank : "0");
               String var28 = FLPVLevels.getRankNameForIndex(var27);
               var0.drawString(var4, "Звание: " + var28, var50 + 12, var53 + 54, -3355444, false);
               int var29 = var48 != null ? var48.currentStock : 0;
               int var30 = var45 != null ? var45.maxStock : 0;
               var0.drawString(var4, "Доступно: " + var29 + " / " + var30, var50 + 12, var53 + 68, -3355444, false);
               int var31 = var48 != null ? var48.cooldownTicks : 0;
               String var32 = var31 > 0 ? var31 / 20 + "с" : "Готов";
               var0.drawString(var4, "Перезарядка: " + var32, var50 + 12, var53 + 82, -3355444, false);
               var0.drawString(var4, "Техника выдаётся бесплатно (MS удалены)", var50 + 12, var53 + 96, -11141291, false);
               String var33 = var45 != null ? var45.category : "LAND";
               var0.drawString(var4, "Категория: " + var33, var50 + 12, var53 + 110, -5592321, false);
            } else {
               byte var36 = 8;
               int var40 = var8 - 60;
               short var44 = 200;
               byte var47 = 52;
               var0.fill(var36, var40, var36 + var44, var40 + var47, -535949036);
               border(var0, var36, var40, var44, var47, 1157627903);
               var0.drawString(var4, "ТРАНСПОРТ", var36 + 12, var40 + 8, -986896, false);
               var0.fill(var36 + 10, var40 + 21, var36 + var44 - 10, var40 + 22, 587202559);
               var0.drawString(var4, "зона вызова 50 блоков", var36 + 12, var40 + 28, -4867908, false);
            }

            String var38 = "колесо · R повернуть · ЛКМ вызвать · ESC";
            int var42 = var4.width(var38);
            int var46 = var13 > 0 ? var17 + Math.max(0, (var15 - var42) / 2) : (var7 - var42) / 2;
            var0.drawString(var4, var38, var46, var18 - 18, -4671304, false);
            if (System.currentTimeMillis() < noticeUntil && !notice.isBlank()) {
               String var49 = ellipsizeString(var4, notice, Math.min(var7 - 24, 420));
               int var51 = var4.width(var49) + 16;
               int var54 = (var7 - var51) / 2;
               int var58 = var18 - 38;
               var0.fill(var54, var58, var54 + var51, var58 + 16, -535686121);
               border(var0, var54, var58, var51, 16, noticeError ? -4887958 : -1996488705);
               var0.drawString(var4, var49, var54 + 8, var58 + 4, noticeError ? -2056032 : -1776412, false);
            }

            var0.pose().popPose();
         }
      }
   }

   private static void updateTarget() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.level == null) {
         hasTarget = false;
      } else {
         Vec3 var1 = new Vec3(camX, camY, camZ);
         Vec3 var2 = var1.add(lookVector(camYaw, camPitch).scale(120.0));
         BlockHitResult var3 = var0.level.clip(new ClipContext(var1, var2, Block.COLLIDER, Fluid.NONE, var0.player));
         BlockPos var4 = resolvePlacementSurface(var0, var3, var2);
         if (var4 == null) {
            hasTarget = false;
         } else {
            Double var5 = resolveSurfaceTopY(var0, var3, var2, var4);
            if (var5 == null) {
               hasTarget = false;
            } else {
               targetX = var4.getX() + 0.5;
               targetZ = var4.getZ() + 0.5;
               if (field) {
                  targetY = var5;
                  hasTarget = true;
                  double var11 = targetX - terminalX;
                  double var8 = targetZ - terminalZ;
                  targetValid = var11 * var11 + var8 * var8 <= 400.0
                     && Math.abs(targetY - terminalY) <= 10.0
                     && FLPVFieldSpawn.clear(var0, targetX, targetY, targetZ, targetYaw);
               } else {
                  List var6 = currentVehicles;
                  if (selected >= 0 && selected < var6.size()) {
                     MtsVehiclePreview.ensureLoaded((FLPVVehicleCatalog.VehicleEntry)var6.get(selected));
                     targetY = MtsVehiclePreview.placementYForSurface(var5);
                  } else {
                     targetY = var5;
                  }

                  hasTarget = true;
                  double var7 = targetX - terminalX;
                  double var9 = targetZ - terminalZ;
                  targetValid = var7 * var7 + var9 * var9 <= 400.0 && clientSpawnAreaClear(var0, targetX, targetY, targetZ);
               }
            }
         }
      }
   }

   private static BlockPos resolvePlacementSurface(Minecraft var0, BlockHitResult var1, Vec3 var2) {
      if (var1.getType() == Type.BLOCK) {
         Direction var5 = var1.getDirection();
         BlockPos var4 = var1.getBlockPos();
         if (var5 == Direction.UP) {
            return var4;
         } else {
            return var5 == Direction.DOWN ? var4.below() : var4;
         }
      } else {
         BlockHitResult var3 = var0.level.clip(new ClipContext(var2, var2.add(0.0, -120.0, 0.0), Block.COLLIDER, Fluid.NONE, var0.player));
         return var3.getType() == Type.BLOCK && var3.getDirection() == Direction.UP ? var3.getBlockPos() : null;
      }
   }

   private static Double resolveSurfaceTopY(Minecraft var0, BlockHitResult var1, Vec3 var2, BlockPos var3) {
      if (var1.getType() == Type.BLOCK) {
         if (var1.getDirection() == Direction.UP) {
            return var1.getLocation().y;
         } else {
            return var1.getDirection() == Direction.DOWN ? var3.getY() + 1.0 : var3.getY() + 1.0;
         }
      } else {
         BlockHitResult var4 = var0.level.clip(new ClipContext(var2, var2.add(0.0, -120.0, 0.0), Block.COLLIDER, Fluid.NONE, var0.player));
         return var4.getType() == Type.BLOCK && var4.getDirection() == Direction.UP ? var4.getLocation().y : var3.getY() + 1.0;
      }
   }

   private static void updatePreview() {
      List var0 = currentVehicles;
      if (hasTarget && selected >= 0 && selected < var0.size()) {
         MtsVehiclePreview.show((FLPVVehicleCatalog.VehicleEntry)var0.get(selected), targetX, targetY, targetZ, targetYaw, targetValid);
      } else {
         MtsVehiclePreview.clear();
      }
   }

   private static boolean clientSpawnAreaClear(Minecraft var0, double var1, double var3, double var5) {
      int var7 = (int)Math.floor(var3 - MtsVehiclePreview.groundClearance() - MtsVehiclePreview.visualWheelPadding() - 0.01);

      for (int var8 = (int)Math.floor(var1) - 2; var8 <= (int)Math.floor(var1) + 2; var8++) {
         for (int var9 = var7 + 1; var9 <= var7 + 4; var9++) {
            for (int var10 = (int)Math.floor(var5) - 2; var10 <= (int)Math.floor(var5) + 2; var10++) {
               BlockPos var11 = new BlockPos(var8, var9, var10);
               BlockState var12 = var0.level.getBlockState(var11);
               if (!var12.isAir() && !(var12.getBlock() instanceof BushBlock) && !var12.getCollisionShape(var0.level, var11).isEmpty()) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static void clampCamera() {
      Minecraft var0 = Minecraft.getInstance();
      double var1 = camX - terminalX;
      double var3 = camZ - terminalZ;
      double var5 = Math.sqrt(var1 * var1 + var3 * var3);
      double var7 = 20.0;
      if (var5 > var7 && var5 > 1.0E-5) {
         camX = terminalX + var1 / var5 * var7;
         camZ = terminalZ + var3 / var5 * var7;
      }

      double var9 = terminalY;
      if (var0.level != null && var0.player != null) {
         BlockHitResult var11 = var0.level
            .clip(new ClipContext(new Vec3(camX, camY, camZ), new Vec3(camX, camY - 120.0, camZ), Block.COLLIDER, Fluid.NONE, var0.player));
         if (var11.getType() == Type.BLOCK) {
            var9 = var11.getLocation().y;
         }
      }

      double var15 = var9 + 2.0;
      double var13 = Math.min(var9 + 12.0, lockY + 10.0);
      if (var13 < var15) {
         var13 = var15;
      }

      camY = Math.min(var13, Math.max(var15, camY));
   }

   private static FLPVClientData.PlacedStructure findTerminal() {
      for (FLPVClientData.PlacedStructure var1 : FLPVClientData.placedStructures()) {
         if (var1.id() == terminalId
            && var1.complete()
            && (var1.structureOrdinal() == FLPVStructures.MAINTENANCE.ordinal() || var1.structureOrdinal() == FLPVStructures.HELIPAD.ordinal())) {
            return var1;
         }
      }

      return null;
   }

   private static Vec3 lookVector(float var0, float var1) {
      double var2 = Math.toRadians(var0);
      double var4 = Math.toRadians(var1);
      double var6 = Math.cos(var4);
      return new Vec3(-Math.sin(var2) * var6, -Math.sin(var4), Math.cos(var2) * var6);
   }

   static void setNotice(String var0, boolean var1) {
      notice = var0 == null ? "" : var0;
      noticeError = var1;
      noticeUntil = System.currentTimeMillis() + 2600L;
   }

   private static void drawWrappedTitle(GuiGraphics var0, Font var1, String var2, int var3, int var4, int var5, int var6) {
      String var7 = var2 == null ? "" : var2.trim();
      if (!var7.isEmpty()) {
         ArrayList var8 = new ArrayList();
         String var9 = var7;

         while (!var9.isEmpty() && var8.size() < var6) {
            if (var1.width(var9) <= var5) {
               var8.add(var9);
               break;
            }

            int var10 = var9.lastIndexOf(32);
            if (var10 <= 0) {
               var8.add(ellipsizeString(var1, var9, var5));
               break;
            }

            String var11 = var9.substring(0, var10);

            while (true) {
               if (!var11.isEmpty() && var1.width(var11) > var5) {
                  var10 = var11.lastIndexOf(32);
                  if (var10 > 0) {
                     var11 = var11.substring(0, var10);
                     continue;
                  }

                  var11 = ellipsizeString(var1, var11, var5);
                  var10 = var11.length();
               }

               var8.add(var11);
               var9 = var9.substring(Math.min(var9.length(), var10 + 1)).trim();
               break;
            }
         }

         if (var8.isEmpty()) {
            var8.add(ellipsizeString(var1, var7, var5));
         }

         if (var8.size() == var6 && !var9.isEmpty()) {
            var8.set(var6 - 1, ellipsizeString(var1, (String)var8.get(var6 - 1), var5));
         }

         int var13 = var4;

         for (String var12 : (List<String>)var8) {
            var0.drawString(var1, var12, var3, var13, -1513240, false);
            var13 += 10;
         }
      }
   }

   private static FormattedCharSequence ellipsize(Font var0, String var1, int var2) {
      return Component.literal(ellipsizeString(var0, var1, var2)).getVisualOrderText();
   }

   private static String ellipsizeString(Font var0, String var1, int var2) {
      String var3 = var1 == null ? "" : var1;
      if (var0.width(var3) <= var2) {
         return var3;
      } else {
         while (var3.length() > 1 && var0.width(var3 + "…") > var2) {
            var3 = var3.substring(0, var3.length() - 1);
         }

         return var3 + "…";
      }
   }

   private static void drawVehicleSilhouette(GuiGraphics var0, int var1, int var2) {
      var0.fill(var1 - 22, var2 - 5, var1 + 20, var2 + 7, -11643822);
      var0.fill(var1 - 12, var2 - 12, var1 + 10, var2 - 4, -9998999);
      var0.fill(var1 - 16, var2 + 5, var1 - 8, var2 + 12, -14342105);
      var0.fill(var1 + 8, var2 + 5, var1 + 16, var2 + 12, -14342105);
   }

   private static void border(GuiGraphics var0, int var1, int var2, int var3, int var4, int var5) {
      var0.fill(var1, var2, var1 + var3, var2 + 1, var5);
      var0.fill(var1, var2 + var4 - 1, var1 + var3, var2 + var4, var5);
      var0.fill(var1, var2, var1 + 1, var2 + var4, var5);
      var0.fill(var1 + var3 - 1, var2, var1 + var3, var2 + var4, var5);
   }

   static final class GUIPreview {
      public final MtsVehiclePreview.PreviewVehicle vehicle;
      public final List<MtsVehiclePreview.PreviewPart> parts = new ArrayList<>();
      public final double maxDimension;
      public final double centerY;

      public GUIPreview(WrapperWorld var1, WrapperPlayer var2, FLPVVehicleCatalog.VehicleEntry var3) {
         ItemVehicle var4 = MtsVehiclePreview.resolveItem(var3.registryName(), var3.subName());
         if (var4 == null) {
            throw new IllegalArgumentException("MTS vehicle is no longer registered: " + var3.registryName());
         } else {
            IWrapperNBT var5 = null;
            if (var3.savedNbt() != null && !var3.savedNbt().isBlank()) {
               try {
                  CompoundTag var6 = TagParser.parseTag(var3.savedNbt());
                  var6.remove("uniqueUUID");
                  var6.remove("UUID");
                  var5 = MtsVehicleSpawnCompat.createNBTFromCompoundTag(var6);
               } catch (Throwable var28) {
               }
            }

            this.vehicle = new MtsVehiclePreview.PreviewVehicle(var1, var2, var4, var5);
            this.vehicle.position.set(0.0, 0.0, 0.0);
            this.vehicle.prevPosition.set(this.vehicle.position);
            this.vehicle.orientation.setToAngles(new Point3D(0.0, 0.0, 0.0));
            this.vehicle.prevOrientation.set(this.vehicle.orientation);
            this.vehicle.motion.set(0.0, 0.0, 0.0);
            this.vehicle.prevMotion.set(this.vehicle.motion);
            MtsVehiclePreview.silence(this.vehicle);
            MtsVehicleSpawnCompat.populateAllParts(this.vehicle, var2, var5);
            MtsVehiclePreview.silence(this.vehicle);
            this.vehicle.update();
            MtsVehiclePreview.silence(this.vehicle);
            this.vehicle.ticksExisted = Math.max(1L, this.vehicle.ticksExisted);

            for (APart var7 : new ArrayList<>(this.vehicle.allParts)) {
               MtsVehiclePreview.silence(var7);

               try {
                  var7.update();
               } catch (Throwable var27) {
               }

               MtsVehiclePreview.silence(var7);
               var7.ticksExisted = Math.max(1L, var7.ticksExisted);
               Point3D var8 = var7.position.copy().subtract(this.vehicle.position);
               RotationMatrix var9 = new RotationMatrix().set(var7.orientation);
               this.parts.add(new MtsVehiclePreview.PreviewPart(var7, var8, var9));
            }

            MtsVehiclePreview.silence(this.vehicle);
            double var30 = Double.POSITIVE_INFINITY;
            double var31 = Double.NEGATIVE_INFINITY;
            double var10 = Double.POSITIVE_INFINITY;
            double var12 = Double.NEGATIVE_INFINITY;
            double var14 = Double.POSITIVE_INFINITY;
            double var16 = Double.NEGATIVE_INFINITY;
            if (this.vehicle.definitionCollisionBoxes != null) {
               for (List<BoundingBox> var19 : this.vehicle.definitionCollisionBoxes) {
                  if (var19 != null) {
                     for (BoundingBox var21 : var19) {
                        if (var21 != null) {
                           for (int var22 = 0; var22 < 8; var22++) {
                              Point3D var23 = new Point3D(
                                 var21.localCenter.x + ((var22 & 1) == 0 ? -var21.widthRadius : var21.widthRadius),
                                 var21.localCenter.y + ((var22 & 2) == 0 ? -var21.heightRadius : var21.heightRadius),
                                 var21.localCenter.z + ((var22 & 4) == 0 ? -var21.depthRadius : var21.depthRadius)
                              );
                              var30 = Math.min(var30, var23.x);
                              var10 = Math.min(var10, var23.y);
                              var14 = Math.min(var14, var23.z);
                              var31 = Math.max(var31, var23.x);
                              var12 = Math.max(var12, var23.y);
                              var16 = Math.max(var16, var23.z);
                           }
                        }
                     }
                  }
               }
            }

            for (MtsVehiclePreview.PreviewPart var33 : this.parts) {
               APart var34 = var33.entity();
               if (var34.definitionCollisionBoxes != null) {
                  for (List<BoundingBox> var36 : var34.definitionCollisionBoxes) {
                     if (var36 != null) {
                        for (BoundingBox var24 : var36) {
                           if (var24 != null) {
                              for (int var25 = 0; var25 < 8; var25++) {
                                 Point3D var26 = new Point3D(
                                       var24.localCenter.x + ((var25 & 1) == 0 ? -var24.widthRadius : var24.widthRadius),
                                       var24.localCenter.y + ((var25 & 2) == 0 ? -var24.heightRadius : var24.heightRadius),
                                       var24.localCenter.z + ((var25 & 4) == 0 ? -var24.depthRadius : var24.depthRadius)
                                    )
                                    .rotate(var33.rootRelativeOrientation())
                                    .add(var33.rootRelativePosition());
                                 var30 = Math.min(var30, var26.x);
                                 var10 = Math.min(var10, var26.y);
                                 var14 = Math.min(var14, var26.z);
                                 var31 = Math.max(var31, var26.x);
                                 var12 = Math.max(var12, var26.y);
                                 var16 = Math.max(var16, var26.z);
                              }
                           }
                        }
                     }
                  }
               }
            }

            if (Double.isFinite(var30) && Double.isFinite(var31)) {
               this.maxDimension = Math.max(var31 - var30, Math.max(var12 - var10, var16 - var14));
               this.centerY = Double.isFinite(var10) && Double.isFinite(var12) ? (var10 + var12) / 2.0 : 0.5;
            } else {
               this.maxDimension = 5.0;
               this.centerY = 0.5;
            }

            this.updatePose(0.0, 0.0, 0.0, 0.0F);
         }
      }

      public void updatePose(double var1, double var3, double var5, float var7) {
         RotationMatrix var8 = new RotationMatrix().setToAngles(new Point3D(0.0, var7, 0.0));
         this.vehicle.position.set(var1, var3, var5);
         this.vehicle.prevPosition.set(this.vehicle.position);
         this.vehicle.orientation.set(var8);
         this.vehicle.prevOrientation.set(this.vehicle.orientation);
         this.vehicle.worldLightValue = 15728880;
         this.vehicle.prevScale.set(this.vehicle.scale);
         this.vehicle.ticksExisted = Math.max(1L, this.vehicle.ticksExisted);

         for (MtsVehiclePreview.PreviewPart var10 : this.parts) {
            Point3D var11 = var10.rootRelativePosition().copy().rotate(var8);
            APart var12 = var10.entity();
            var12.position.set(var1 + var11.x, var3 + var11.y, var5 + var11.z);
            var12.prevPosition.set(var12.position);
            var12.orientation.set(var8).multiply(var10.rootRelativeOrientation());
            var12.prevOrientation.set(var12.orientation);
            var12.worldLightValue = this.vehicle.worldLightValue;
            var12.prevScale.set(var12.scale);
            var12.ticksExisted = Math.max(1L, var12.ticksExisted);
         }
      }
   }
}
