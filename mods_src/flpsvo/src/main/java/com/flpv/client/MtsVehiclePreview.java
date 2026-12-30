package com.flpv.client;

import com.flpv.compat.MtsVehicleSpawnCompat;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import mcinterface1201.InterfaceRender;
import mcinterface1201.WrapperPlayer;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.BoundingBox;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.baseclasses.RotationMatrix;
import minecrafttransportsimulator.entities.components.AEntityB_Existing;
import minecrafttransportsimulator.entities.components.AEntityD_Definable;
import minecrafttransportsimulator.entities.components.AEntityE_Interactable;
import minecrafttransportsimulator.entities.instances.APart;
import minecrafttransportsimulator.entities.instances.EntityVehicleF_Physics;
import minecrafttransportsimulator.items.instances.ItemVehicle;
import minecrafttransportsimulator.mcinterface.IWrapperNBT;
import minecrafttransportsimulator.packloading.PackParser;
import minecrafttransportsimulator.sound.SoundInstance;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.apache.logging.log4j.LogManager;

public final class MtsVehiclePreview {
   private static MtsVehiclePreview.PreviewVehicle vehicle;
   private static WrapperWorld previewWorld;
   private static final List<MtsVehiclePreview.PreviewPart> parts = new ArrayList<>();
   private static String vehicleKey = "";
   private static String lastFailedKey = "";
   private static double localMinX;
   private static double localMinY;
   private static double localMinZ;
   private static double localMaxX;
   private static double localMaxY;
   private static double localMaxZ;
   private static boolean hasLocalBounds;
   private static final double VISUAL_WHEEL_PADDING = 0.28;
   private static final double PART_LOW_POINT_REACH = 0.45;
   private static Field renderingGuiField;
   private static Field queuedRendersField;
   private static Field allSoundDefsField;
   private static final Point3D CAMERA_OFFSET_HOLDER;

   private MtsVehiclePreview() {
   }

   public static void show(FLPVVehicleCatalog.VehicleEntry var0, double var1, double var3, double var5, float var7, boolean var8) {
      Minecraft var9 = Minecraft.getInstance();
      if (var0 != null && var9.level != null && var9.player != null) {
         WrapperWorld var10 = WrapperWorld.getWrapperFor(var9.level);
         String var11 = var0.registryName() + "\u0000" + var0.subName() + "\u0000" + (var0.savedNbt() != null ? var0.savedNbt() : "");
         if (vehicle == null || previewWorld != var10 || !var11.equals(vehicleKey)) {
            clear();

            try {
               create(var10, WrapperPlayer.getWrapperFor(var9.player), var0, var11);
               lastFailedKey = "";
            } catch (Throwable var13) {
               clear();
               if (!var11.equals(lastFailedKey)) {
                  lastFailedKey = var11;
                  LogManager.getLogger("flpv").error("Unable to create MTS vehicle preview for {} / {}", var0.registryName(), var0.subName(), var13);
               }

               return;
            }
         }

         updatePose(var1, var3, var5, var7);
      } else {
         clear();
      }
   }

   public static void silence(AEntityB_Existing var0) {
      if (var0 != null) {
         try {
            if (var0.sounds != null) {
               for (SoundInstance var2 : var0.sounds) {
                  var2.stopSound = true;
               }

               var0.sounds.clear();
            }

            for (Class var7 = var0.getClass(); var7 != null && var7 != Object.class; var7 = var7.getSuperclass()) {
               try {
                  Field var8 = var7.getDeclaredField("allSoundDefs");
                  var8.setAccessible(true);
                  if (var8.get(var0) instanceof List var4) {
                     var4.clear();
                  }
               } catch (Throwable var5) {
               }
            }
         } catch (Throwable var6) {
         }
      }
   }

   public static void clear() {
      if (vehicle != null) {
         silence(vehicle);
         if (vehicle.isValid) {
            try {
               vehicle.remove();
            } catch (Throwable var5) {
            }
         }
      }

      for (MtsVehiclePreview.PreviewPart var1 : parts) {
         try {
            if (var1.entity() != null) {
               silence(var1.entity());
               if (var1.entity().isValid) {
                  var1.entity().remove();
               }
            }
         } catch (Throwable var4) {
         }
      }

      parts.clear();
      vehicle = null;
      previewWorld = null;
      vehicleKey = "";
      hasLocalBounds = false;
      if (queuedRendersField != null) {
         try {
            if (queuedRendersField.get(null) instanceof Map var7) {
               var7.clear();
            }
         } catch (Throwable var3) {
         }
      }
   }

   public static double groundClearance() {
      return hasLocalBounds ? Math.max(0.0, -localMinY) : 0.5;
   }

   public static double visualWheelPadding() {
      return 0.28;
   }

   public static double placementYForSurface(double var0) {
      return var0 + groundClearance();
   }

   public static void ensureLoaded(FLPVVehicleCatalog.VehicleEntry var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var0 != null && var1.level != null && var1.player != null) {
         WrapperWorld var2 = WrapperWorld.getWrapperFor(var1.level);
         String var3 = var0.registryName() + "\u0000" + var0.subName();
         if (vehicle == null || previewWorld != var2 || !var3.equals(vehicleKey)) {
            clear();

            try {
               create(var2, WrapperPlayer.getWrapperFor(var1.player), var0, var3);
               lastFailedKey = "";
            } catch (Throwable var5) {
               clear();
               if (!var3.equals(lastFailedKey)) {
                  lastFailedKey = var3;
                  LogManager.getLogger("flpv").error("Unable to preload MTS vehicle preview for {} / {}", var0.registryName(), var0.subName(), var5);
               }
            }
         }
      }
   }

   public static AABB previewBounds() {
      if (vehicle != null && vehicle.isValid && hasLocalBounds) {
         double var0 = Double.POSITIVE_INFINITY;
         double var2 = Double.POSITIVE_INFINITY;
         double var4 = Double.POSITIVE_INFINITY;
         double var6 = Double.NEGATIVE_INFINITY;
         double var8 = Double.NEGATIVE_INFINITY;
         double var10 = Double.NEGATIVE_INFINITY;

         for (int var12 = 0; var12 < 8; var12++) {
            Point3D var13 = new Point3D(
                  (var12 & 1) == 0 ? localMinX : localMaxX, (var12 & 2) == 0 ? localMinY : localMaxY, (var12 & 4) == 0 ? localMinZ : localMaxZ
               )
               .rotate(vehicle.orientation);
            var0 = Math.min(var0, var13.x);
            var2 = Math.min(var2, var13.y);
            var4 = Math.min(var4, var13.z);
            var6 = Math.max(var6, var13.x);
            var8 = Math.max(var8, var13.y);
            var10 = Math.max(var10, var13.z);
         }

         double var14 = 0.08;
         return new AABB(
            vehicle.position.x + var0 - var14,
            vehicle.position.y + var2 - var14,
            vehicle.position.z + var4 - var14,
            vehicle.position.x + var6 + var14,
            vehicle.position.y + var8 + var14,
            vehicle.position.z + var10 + var14
         );
      } else {
         return null;
      }
   }

   private static void create(WrapperWorld var0, WrapperPlayer var1, FLPVVehicleCatalog.VehicleEntry var2, String var3) {
      ItemVehicle var4 = resolveItem(var2.registryName(), var2.subName());
      if (var4 == null) {
         throw new IllegalArgumentException("MTS vehicle is no longer registered: " + var2.registryName());
      } else {
         IWrapperNBT var5 = null;
         if (var2.savedNbt() != null && !var2.savedNbt().isBlank()) {
            try {
               CompoundTag var6 = TagParser.parseTag(var2.savedNbt());
               var6.remove("uniqueUUID");
               var6.remove("UUID");
               var5 = MtsVehicleSpawnCompat.createNBTFromCompoundTag(var6);
            } catch (Throwable var12) {
               LogManager.getLogger("flpv").warn("Failed to parse preview vehicle NBT", var12);
            }
         }

         MtsVehiclePreview.PreviewVehicle var13 = new MtsVehiclePreview.PreviewVehicle(var0, var1, var4, var5);
         var13.position.set(0.0, 0.0, 0.0);
         var13.prevPosition.set(var13.position);
         var13.orientation.setToAngles(new Point3D(0.0, 0.0, 0.0));
         var13.prevOrientation.set(var13.orientation);
         var13.motion.set(0.0, 0.0, 0.0);
         var13.prevMotion.set(var13.motion);
         silence(var13);
         MtsVehicleSpawnCompat.populateAllParts(var13, var1, var5);
         silence(var13);
         var13.update();
         silence(var13);
         if (var13.ticksExisted == 0L) {
            var13.ticksExisted = 1L;
         }

         for (APart var8 : new ArrayList<>(var13.allParts)) {
            silence(var8);

            try {
               var8.update();
            } catch (Throwable var11) {
            }

            silence(var8);
            if (var8.ticksExisted == 0L) {
               var8.ticksExisted = 1L;
            }

            Point3D var9 = var8.position.copy().subtract(var13.position);
            RotationMatrix var10 = new RotationMatrix().set(var8.orientation);
            parts.add(new MtsVehiclePreview.PreviewPart(var8, var9, var10));
         }

         silence(var13);
         calculateLocalBounds(var13);
         vehicle = var13;
         previewWorld = var0;
         vehicleKey = var3;
         LogManager.getLogger("flpv").debug("Created initialized MTS preview {} / {} with {} default parts", var2.registryName(), var2.subName(), parts.size());
      }
   }

   public static void render(PoseStack var0, BufferSource var1, Vec3 var2, float var3) {
      if (vehicle != null && vehicle.isValid) {
         PoseStack var4 = InterfaceRender.matrixStack;
         MultiBufferSource var5 = InterfaceRender.renderBuffer;
         Point3D var6 = InterfaceRender.renderCameraOffset;
         boolean var8 = false;
         boolean var9 = false;
         if (renderingGuiField != null) {
            try {
               var8 = renderingGuiField.getBoolean(null);
               renderingGuiField.setBoolean(null, true);
               var9 = true;
            } catch (Throwable var19) {
            }
         }

         InterfaceRender.matrixStack = var0;
         InterfaceRender.renderBuffer = var1;
         CAMERA_OFFSET_HOLDER.set(var2.x, var2.y, var2.z);
         InterfaceRender.renderCameraOffset = CAMERA_OFFSET_HOLDER;

         try {
            vehicle.ticksExisted = Math.max(1L, vehicle.ticksExisted);
            var0.pushPose();
            var0.translate(vehicle.position.x - var2.x, vehicle.position.y - var2.y, vehicle.position.z - var2.z);
            vehicle.render(false, var3);
            var0.popPose();

            for (MtsVehiclePreview.PreviewPart var11 : parts) {
               var11.entity().ticksExisted = Math.max(1L, var11.entity().ticksExisted);
               var0.pushPose();
               var0.translate(var11.entity().position.x - var2.x, var11.entity().position.y - var2.y, var11.entity().position.z - var2.z);
               var11.entity().render(false, var3);
               var0.popPose();
            }

            var0.pushPose();
            var0.translate(vehicle.position.x - var2.x, vehicle.position.y - var2.y, vehicle.position.z - var2.z);
            vehicle.render(true, var3);
            var0.popPose();

            for (MtsVehiclePreview.PreviewPart var22 : parts) {
               var0.pushPose();
               var0.translate(var22.entity().position.x - var2.x, var22.entity().position.y - var2.y, var22.entity().position.z - var2.z);
               var22.entity().render(true, var3);
               var0.popPose();
            }

            var1.endBatch();
         } finally {
            if (var9) {
               try {
                  renderingGuiField.setBoolean(null, var8);
               } catch (Throwable var18) {
               }
            }

            InterfaceRender.matrixStack = var4;
            InterfaceRender.renderBuffer = var5;
            InterfaceRender.renderCameraOffset = var6;
         }
      }
   }

   private static void calculateLocalBounds(EntityVehicleF_Physics var0) {
      localMinX = Double.POSITIVE_INFINITY;
      localMinY = Double.POSITIVE_INFINITY;
      localMinZ = Double.POSITIVE_INFINITY;
      localMaxX = Double.NEGATIVE_INFINITY;
      localMaxY = Double.NEGATIVE_INFINITY;
      localMaxZ = Double.NEGATIVE_INFINITY;
      includeEntityBounds(var0, new Point3D(), new RotationMatrix());

      for (MtsVehiclePreview.PreviewPart var2 : parts) {
         includeEntityBounds(var2.entity(), var2.rootRelativePosition(), var2.rootRelativeOrientation());
         Point3D var3 = var2.rootRelativePosition();
         localMinY = Math.min(localMinY, var3.y - 0.45);
         localMaxY = Math.max(localMaxY, var3.y + 0.45);
      }

      hasLocalBounds = Double.isFinite(localMinX) && Double.isFinite(localMaxX);
      if (!hasLocalBounds) {
         localMinX = -1.25;
         localMinY = -0.5;
         localMinZ = -2.5;
         localMaxX = 1.25;
         localMaxY = 2.0;
         localMaxZ = 2.5;
         hasLocalBounds = true;
      }
   }

   private static void includeEntityBounds(AEntityE_Interactable<?> var0, Point3D var1, RotationMatrix var2) {
      for (List<BoundingBox> var4 : var0.definitionCollisionBoxes) {
         for (BoundingBox var6 : var4) {
            for (int var7 = 0; var7 < 8; var7++) {
               Point3D var8 = new Point3D(
                     var6.localCenter.x + ((var7 & 1) == 0 ? -var6.widthRadius : var6.widthRadius),
                     var6.localCenter.y + ((var7 & 2) == 0 ? -var6.heightRadius : var6.heightRadius),
                     var6.localCenter.z + ((var7 & 4) == 0 ? -var6.depthRadius : var6.depthRadius)
                  )
                  .rotate(var2)
                  .add(var1);
               localMinX = Math.min(localMinX, var8.x);
               localMinY = Math.min(localMinY, var8.y);
               localMinZ = Math.min(localMinZ, var8.z);
               localMaxX = Math.max(localMaxX, var8.x);
               localMaxY = Math.max(localMaxY, var8.y);
               localMaxZ = Math.max(localMaxZ, var8.z);
            }
         }
      }
   }

   private static void updatePose(double var0, double var2, double var4, float var6) {
      if (vehicle != null) {
         RotationMatrix var7 = new RotationMatrix().setToAngles(new Point3D(0.0, var6, 0.0));
         vehicle.position.set(var0, var2, var4);
         vehicle.prevPosition.set(vehicle.position);
         vehicle.orientation.set(var7);
         vehicle.prevOrientation.set(vehicle.orientation);
         vehicle.motion.set(0.0, 0.0, 0.0);
         vehicle.prevMotion.set(vehicle.motion);
         vehicle.worldLightValue = 15728880;
         vehicle.prevScale.set(vehicle.scale);
         vehicle.updateEncompassingBox();

         for (MtsVehiclePreview.PreviewPart var9 : parts) {
            Point3D var10 = var9.rootRelativePosition().copy().rotate(var7);
            APart var11 = var9.entity();
            var11.position.set(var0 + var10.x, var2 + var10.y, var4 + var10.z);
            var11.prevPosition.set(var11.position);
            var11.orientation.set(var7).multiply(var9.rootRelativeOrientation());
            var11.prevOrientation.set(var11.orientation);
            var11.motion.set(0.0, 0.0, 0.0);
            var11.prevMotion.set(var11.motion);
            var11.worldLightValue = vehicle.worldLightValue;
            var11.prevScale.set(var11.scale);
         }
      }
   }

   static ItemVehicle resolveItem(String var0, String var1) {
      String[] var2 = var0.split(":", 2);
      if (var2.length != 2) {
         return null;
      } else {
         ItemVehicle var3 = (ItemVehicle)(Object)PackParser.getItem(var2[0], var2[1], var1);
         if (var3 == null && var1.equalsIgnoreCase("default")) {
            var3 = (ItemVehicle)(Object)PackParser.getItem(var2[0], var2[1], "");
         } else if (var3 == null && var1.isEmpty()) {
            var3 = (ItemVehicle)(Object)PackParser.getItem(var2[0], var2[1], "default");
         }

         return var3;
      }
   }

   static {
      try {
         renderingGuiField = InterfaceRender.class.getDeclaredField("renderingGUI");
         renderingGuiField.setAccessible(true);
      } catch (Throwable var3) {
      }

      try {
         queuedRendersField = InterfaceRender.class.getDeclaredField("queuedRenders");
         queuedRendersField.setAccessible(true);
      } catch (Throwable var2) {
      }

      try {
         allSoundDefsField = AEntityD_Definable.class.getDeclaredField("allSoundDefs");
         allSoundDefsField.setAccessible(true);
      } catch (Throwable var1) {
      }

      CAMERA_OFFSET_HOLDER = new Point3D();
   }

   record PreviewPart(APart entity, Point3D rootRelativePosition, RotationMatrix rootRelativeOrientation) {
   }

   static final class PreviewVehicle extends EntityVehicleF_Physics {
      PreviewVehicle(WrapperWorld var1, WrapperPlayer var2, ItemVehicle var3, IWrapperNBT var4) {
         super(var1, var2, var3, var4);
      }

      protected boolean canUseIdlePhysicsSleep() {
         return false;
      }

      public void update() {
         if (this.ticksExisted == 0L) {
            super.update();
            this.motion.set(0.0, 0.0, 0.0);
            this.prevMotion.set(this.motion);
         } else {
            this.ticksExisted++;
            this.prevPosition.set(this.position);
            this.prevOrientation.set(this.orientation);
            this.motion.set(0.0, 0.0, 0.0);
            this.prevMotion.set(this.motion);
            this.prevScale.set(this.scale);
            this.updateCollisionBoxes(true);
            this.updateEncompassingBox();
         }

         this.worldLightValue = 15728880;
      }

      public void updateEncompassingBox() {
         super.updateEncompassingBox();
      }

      public void updateSounds(float var1) {
         MtsVehiclePreview.silence(this);
      }

      public int getWorldLightValue() {
         return 15728880;
      }

      public boolean shouldSync() {
         return false;
      }

      public boolean canCollideWith(AEntityB_Existing var1) {
         return false;
      }
   }
}
