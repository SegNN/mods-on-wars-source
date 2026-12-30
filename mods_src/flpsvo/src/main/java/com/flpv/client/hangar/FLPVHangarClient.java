package com.flpv.client.hangar;

import com.flpv.FLPV;
import com.flpv.client.graffiti.GraffitiSync;
import com.flpv.client.kpk.app.AppsClient;
import com.flpv.client.ui.FLPVPixelCanvas;
import com.mojang.blaze3d.platform.Window;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import mcinterface1201.BuilderEntityExisting;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class FLPVHangarClient {
   public static final String APP = "hangar";
   public static final int C_REFRESH = 1;
   public static final int C_SELECT = 2;
   public static final int C_MODE = 3;
   public static final int C_BUY = 4;
   public static final int C_RESEARCH = 5;
   public static final int C_SPAWN = 6;
   public static final int C_EXIT = 7;
   public static final int C_STORE = 8;
   public static final int C_SKIN = 9;
   public static final int C_KIT = 10;
   public static final int C_G_UNLOCK = 11;
   public static final int C_G_BEGIN = 12;
   public static final int C_G_CHUNK = 13;
   public static final int C_G_END = 14;
   public static final int C_G_CLEAR = 15;
   public static final int C_G_REQUEST = 16;
   public static final int C_PAY = 17;
   public static final int C_MARKINGS = 18;
   public static final int C_CAGES = 19;
   public static final int S_STATE = 1;
   public static final int S_CLOSED = 2;
   public static final int S_RESULT = 3;
   public static final int S_CAN_STORE = 4;
   public static final int S_GRAFFITI_INDEX = 5;
   public static final int S_GRAFFITI_DATA = 6;
   public static final int K_OWNED_IN = 0;
   public static final int K_OWNED_OUT = 1;
   public static final int K_OWNED_DESTROYED = 2;
   public static final int K_SHOP = 3;
   public static final int K_MODEL = 4;
   public static final int K_STORED = 5;
   public static final int K_RESEARCH = 6;
   private static volatile FLPVHangarClient.State state;
   private static String lastResult = "";
   private static boolean lastOk;
   private static long lastResultAt;
   private static volatile boolean canStore;
   private static long canStoreAt;
   private static Marker camera;
   private static CameraType previousCamera;
   public static float orbitYaw;
   public static float orbitPitch = 14.0F;
   public static double orbitRadius = 9.0;
   private static double baseRadius = 9.0;
   private static double targetRadius = 9.0;
   private static float spinYaw;
   private static float spinPitch;
   private static boolean dragging;
   private static float targetYaw;
   private static float targetPitch = 14.0F;
   private static float pendingYaw;
   private static float pendingPitch;
   private static String framedRef = "";
   private static long lastFrameNs;
   private static double targetHeight = 1.4;
   private static String measuredRef = "";
   private static int measureTries;
   private static int cameraLost;

   private FLPVHangarClient() {
   }

   public static FLPVHangarClient.State state() {
      return state;
   }

   public static boolean active() {
      return state != null;
   }

   public static String lastResult() {
      return System.currentTimeMillis() - lastResultAt < 5000L ? lastResult : "";
   }

   public static boolean lastResultOk() {
      return lastOk;
   }

   public static long lastResultAt() {
      return lastResultAt;
   }

   public static boolean canStore() {
      return canStore && System.currentTimeMillis() - canStoreAt < 60000L;
   }

   public static void setCanStoreForTests(boolean var0) {
      canStore = var0;
      canStoreAt = System.currentTimeMillis();
   }

   public static void send(int var0, Consumer<FriendlyByteBuf> var1) {
      AppsClient.send("hangar", var0, var1);
   }

   public static void send(int var0) {
      AppsClient.send("hangar", var0);
   }

   public static void askCanStore() {
      if (!active()) {
         send(1);
      }
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      switch (var0) {
         case 1:
            boolean var2 = var1.readBoolean();
            FLPVHangarClient.State var3 = new FLPVHangarClient.State();
            var3.mode = var1.readUtf(12);
            var3.selected = var1.readUtf(80);
            var3.sideLabel = var1.readUtf(40);
            var3.treasuryAccess = var1.readBoolean();
            var3.dollars = var1.readLong();
            var3.factionDollars = var1.readLong();
            var3.factionMaterials = var1.readInt();
            var3.materials = var1.readInt();
            var3.battleCoins = var1.readInt();
            var3.payFaction = var1.readBoolean();
            var3.stageX = var1.readDouble();
            var3.stageY = var1.readDouble();
            var3.stageZ = var1.readDouble();
            var3.stageYaw = var1.readFloat();
            var3.viewX = var1.readDouble();
            var3.viewY = var1.readDouble();
            var3.viewZ = var1.readDouble();
            int var4 = Math.min(var1.readVarInt(), 600);

            for (int var5 = 0; var5 < var4; var5++) {
               var3.entries
                  .add(
                     new FLPVHangarClient.Entry(
                        var1.readUtf(80),
                        var1.readUtf(80),
                        var1.readUtf(64),
                        var1.readUtf(60),
                        var1.readByte(),
                        var1.readLong(),
                        var1.readLong(),
                        var1.readInt(),
                        var1.readUtf(40),
                        var1.readBoolean(),
                        var1.readUtf(8),
                        var1.readBoolean(),
                        var1.readByte(),
                        var1.readVarInt(),
                        var1.readFloat(),
                        var1.readFloat(),
                        var1.readFloat(),
                        var1.readUtf(120)
                     )
                  );
            }

            if (var1.readBoolean()) {
               FLPVHangarClient.Custom var9 = new FLPVHangarClient.Custom();
               var9.currentSub = var1.readUtf(40);
               var9.previewSub = var1.readUtf(40);
               int var6 = Math.min(var1.readVarInt(), 200);

               for (int var7 = 0; var7 < var6; var7++) {
                  var9.skins.add(new FLPVHangarClient.Skin(var1.readUtf(40), var1.readUtf(60), var1.readLong(), var1.readBoolean()));
               }

               int var12 = Math.min(var1.readVarInt(), 200);

               for (int var8 = 0; var8 < var12; var8++) {
                  var9.kits
                     .add(
                        new FLPVHangarClient.Kit(
                           var1.readUtf(80),
                           var1.readUtf(60),
                           var1.readUtf(40),
                           var1.readLong(),
                           var1.readBoolean(),
                           var1.readBoolean(),
                           var1.readBoolean()
                        )
                     );
               }

               var9.graffitiCoins = var1.readInt();
               var9.hasGraffiti = var1.readBoolean();
               var9.graffitiUnlocked = var1.readBoolean();
               var9.coins = var1.readInt();
               var9.vehicleId = var1.readUtf(16);
               var9.graffitiSupported = var1.readBoolean();
               var3.custom = var9;
            }

            boolean var10 = state != null;
            state = var3;
            Minecraft var11 = Minecraft.getInstance();
            if (!var2 && var10) {
               FLPVHangarClient.Entry var13 = var3.selectedEntry();
               if (var13 != null && !var13.ref().equals(framedRef)) {
                  framedRef = var13.ref();
                  aimAt(var13);
               }
            } else {
               startCamera(var3);
               if (!(var11.screen instanceof FLPVHangarScreen)) {
                  var11.setScreen(new FLPVHangarScreen());
               }
            }
            break;
         case 2:
            close();
            break;
         case 3:
            lastOk = var1.readBoolean();
            lastResult = var1.readUtf(200);
            lastResultAt = System.currentTimeMillis();
            break;
         case 4:
            canStore = var1.readBoolean();
            canStoreAt = System.currentTimeMillis();
            break;
         case 5:
            GraffitiSync.receiveIndex(var1);
            break;
         case 6:
            GraffitiSync.receiveData(var1);
      }
   }

   private static void startCamera(FLPVHangarClient.State var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.level != null && var1.player != null) {
         if (camera == null || camera.isRemoved()) {
            camera = new Marker(EntityType.MARKER, var1.level);
            camera.setPos(var0.viewX, var0.viewY + 1.6, var0.viewZ);
            previousCamera = var1.options.getCameraType();
            var1.options.setCameraType(CameraType.FIRST_PERSON);
            var1.setCameraEntity(camera);
         }

         orbitPitch = 14.0F;
         orbitYaw = var0.stageYaw + 180.0F - 35.0F;
         targetYaw = orbitYaw;
         targetPitch = orbitPitch;
         pendingYaw = 0.0F;
         pendingPitch = 0.0F;
         spinYaw = 0.0F;
         spinPitch = 0.0F;
         CabinCamera.reset();
         FLPVHangarClient.Entry var2 = var0.selectedEntry();
         framedRef = var2 == null ? "" : var2.ref();
         if (var2 != null) {
            aimAt(var2);
         } else {
            baseRadius = 9.0;
            orbitRadius = 9.0;
            targetRadius = orbitRadius;
         }
      }
   }

   private static void measure(FLPVHangarClient.State var0) {
      FLPVHangarClient.Entry var1 = var0.selectedEntry();
      if (var1 != null && (!measuredRef.equals(var1.ref()) || measureTries <= 90)) {
         if (!measuredRef.equals(var1.ref())) {
            measuredRef = var1.ref();
            measureTries = 0;
         }

         measureTries++;
         Minecraft var2 = Minecraft.getInstance();
         if (var2.level != null && measureTries % 3 == 0) {
            AABB var3 = null;
            double var4 = 1.0E9;

            for (BuilderEntityExisting var7 : var2.level
               .getEntitiesOfClass(
                  BuilderEntityExisting.class,
                  new AABB(var0.stageX - 5.0, var0.stageY - 3.0, var0.stageZ - 5.0, var0.stageX + 5.0, var0.stageY + 6.0, var0.stageZ + 5.0)
               )) {
               double var8 = var7.position().distanceToSqr(var0.stageX, var0.stageY, var0.stageZ);
               if (var8 < var4) {
                  var4 = var8;
                  var3 = var7.getBoundingBox();
               }
            }

            if (var3 != null) {
               double var14 = Math.max(Math.max(var3.getXsize(), var3.getZsize()), var3.getYsize() * 1.3);
               double var15 = Mth.clamp(var14 * 1.05 + 1.5, 5.0, 60.0);
               double var10 = (var3.minY + var3.maxY) / 2.0 - var0.stageY;
               if (Math.abs(var15 - baseRadius) > 0.2) {
                  double var12 = orbitRadius / Math.max(0.1, baseRadius);
                  baseRadius = var15;
                  orbitRadius = var15 * Mth.clamp(var12, 0.45, 2.4);
                  targetRadius = orbitRadius;
               }

               targetHeight = Mth.clamp(var10, 0.6, 8.0);
            }
         }
      }
   }

   public static void aimAt(FLPVHangarClient.Entry var0) {
      double var1 = Math.max((double)Math.max(var0.width(), var0.depth()), var0.height() * 1.4);
      double var3 = Mth.clamp(var1 * 1.05 + 2.0, 6.0, 40.0);
      baseRadius = var3;
      orbitRadius = var3;
      targetRadius = orbitRadius;
      targetHeight = Math.max(1.0, var0.height() * 0.5);
      measuredRef = "";
      measureTries = 0;
   }

   public static void orbit(double var0, double var2) {
      pendingYaw += (float)var0 * 0.45F;
      pendingPitch += (float)var2 * 0.35F;
      dragging = true;
   }

   public static void turn(float var0, float var1) {
      pendingYaw += var0;
      pendingPitch += var1;
      spinYaw = 0.0F;
      spinPitch = 0.0F;
   }

   public static float targetYaw() {
      return targetYaw + pendingYaw;
   }

   public static void releaseOrbit() {
      dragging = false;
   }

   public static void zoom(double var0) {
      if (CabinCamera.holds()) {
         CabinCamera.zoom(var0);
      } else {
         targetRadius = Mth.clamp(targetRadius * Math.pow(0.88, var0), baseRadius * 0.4, baseRadius * 2.6);
      }
   }

   public static void closeUp(double var0) {
      if (orbitRadius > baseRadius * var0) {
         orbitRadius = Mth.clamp(baseRadius * var0, baseRadius * 0.4, baseRadius * 2.6);
         targetRadius = orbitRadius;
      }
   }

   public static void keepCamera() {
      Minecraft var0 = Minecraft.getInstance();
      if (state != null && camera != null && var0.level != null && var0.player != null) {
         if (var0.getCameraEntity() != camera) {
            cameraLost++;
            if (cameraLost == 1 || cameraLost % 2400 == 0) {
               FLPV.LOGGER.warn("Hangar camera: the camera entity was replaced by {} ({} times), taking it back", var0.getCameraEntity(), cameraLost);
            }

            var0.setCameraEntity(camera);
         }

         if (var0.options.getCameraType() != CameraType.FIRST_PERSON) {
            var0.options.setCameraType(CameraType.FIRST_PERSON);
         }
      }
   }

   public static int cameraTakenBack() {
      return cameraLost;
   }

   public static void updateCamera() {
      FLPVHangarClient.State var0 = state;
      if (var0 != null && camera != null) {
         keepCamera();
         measure(var0);
         long var1 = System.nanoTime();
         double var3 = lastFrameNs == 0L ? 0.016 : Math.min(0.1, (var1 - lastFrameNs) / 1.0E9);
         lastFrameNs = var1;
         orbitRadius = orbitRadius + (targetRadius - orbitRadius) * (1.0 - Math.pow(5.0E-4, var3));
         float var5 = pendingYaw;
         float var6 = pendingPitch;
         pendingYaw = 0.0F;
         pendingPitch = 0.0F;
         if (CabinCamera.holds()) {
            CabinCamera.turn(var5, var6);
            var5 = 0.0F;
            var6 = 0.0F;
         }

         targetYaw += var5;
         targetPitch = Mth.clamp(targetPitch + var6, 2.0F, 80.0F);
         if (dragging) {
            float var7 = 0.35F;
            spinYaw = spinYaw + (var5 / (float)var3 - spinYaw) * var7;
            spinPitch = spinPitch + (var6 / (float)var3 - spinPitch) * var7;
         } else {
            targetYaw = targetYaw + spinYaw * (float)var3;
            targetPitch = Mth.clamp(targetPitch + spinPitch * (float)var3, 2.0F, 80.0F);
            float var19 = (float)Math.pow(0.02, var3);
            spinYaw *= var19;
            spinPitch *= var19;
            if (Math.abs(spinYaw) < 0.5F) {
               spinYaw = 0.0F;
            }

            if (Math.abs(spinPitch) < 0.5F) {
               spinPitch = 0.0F;
            }
         }

         float var20 = 1.0F - (float)Math.exp(-var3 / 0.05);
         orbitYaw = orbitYaw + (targetYaw - orbitYaw) * var20;
         orbitPitch = orbitPitch + (targetPitch - orbitPitch) * var20;
         if (Math.abs(targetYaw - orbitYaw) < 0.01F) {
            orbitYaw = targetYaw;
         }

         Vec3 var8 = new Vec3(var0.stageX, var0.stageY + targetHeight, var0.stageZ);
         double var9 = Math.toRadians(orbitYaw);
         double var11 = Math.toRadians(orbitPitch);
         double var13 = Math.cos(var11);
         Vec3 var15 = var8.add(Math.sin(var9) * var13 * orbitRadius, Math.sin(var11) * orbitRadius, -Math.cos(var9) * var13 * orbitRadius);
         float var16 = orbitYaw;
         float var17 = orbitPitch;
         CabinCamera.Pose var18 = CabinCamera.frame(var0, var15, var8, orbitRadius, var3);
         if (var18 != null) {
            var15 = var18.at();
            var16 = var18.yaw();
            var17 = var18.pitch();
         }

         camera.setPos(var15.x, var15.y, var15.z);
         camera.xo = var15.x;
         camera.yo = var15.y;
         camera.zo = var15.z;
         camera.xOld = var15.x;
         camera.yOld = var15.y;
         camera.zOld = var15.z;
         camera.setYRot(var16);
         camera.setXRot(var17);
         camera.yRotO = var16;
         camera.xRotO = var17;
      }
   }

   public static void close() {
      state = null;
      Minecraft var0 = Minecraft.getInstance();
      if (var0.screen instanceof FLPVHangarScreen || editor(var0.screen) != 0) {
         var0.setScreen(null);
      }

      stopCamera();
   }

   static int editor(Object var0) {
      String var1 = var0 == null ? "" : var0.getClass().getName();
      return var1.equals("ivf.forge.client.marking.MarkingScreen") ? 1 : (var1.equals("ivf.forge.client.cage.CageScreen") ? 2 : 0);
   }

   static void hostEditor(Object var0, int var1) {
      try {
         java.util.function.Function<Object[], Object> var2 = var1x -> "price".equals(var1x[0]) && var1 == 2 ? 100 : signsHost(var1x);
         var0.getClass().getField("host").set(null, var2);
      } catch (RuntimeException | ReflectiveOperationException var3) {
      }
   }

   private static Object signsHost(Object[] var0) {
      String var1 = (String)var0[0];
      switch (var1) {
         case "text":
            float var15 = (Float)var0[10];
            Window var4 = Minecraft.getInstance().getWindow();
            FLPVPixelCanvas var5 = FLPVPixelCanvas.anchored((GuiGraphics)var0[1], 0, 0, (int)(var4.getWidth() / var15), (int)(var4.getHeight() / var15), var15);
            var5.textScale = 1.12F;
            String var6 = (String)var0[2];
            float var7 = ((Integer)var0[5]).intValue();
            float var8 = (Float)var0[8];
            float var9 = var5.textWidth(var6, var8);
            if (var9 > var7 - 2.0F) {
               var8 = Math.max(3.5F, var8 * (var7 - 2.0F) / var9);
            }

            int var10 = (Integer)var0[7];
            FLPVPixelCanvas.Align var11 = var10 < 0 ? FLPVPixelCanvas.Align.LEFT : (var10 == 0 ? FLPVPixelCanvas.Align.CENTER : FLPVPixelCanvas.Align.RIGHT);
            var5.begin();

            try {
               var5.text(var6, ((Integer)var0[3]).intValue(), ((Integer)var0[4]).intValue(), var7, ((Integer)var0[6]).intValue(), var11, var8, (Integer)var0[9]);
            } finally {
               var5.end();
            }

            return Boolean.TRUE;
         case "price":
            return 500;
         case "money":
            FLPVHangarClient.State var3 = state;
            return var3 == null ? null : var3.dollars;
         case "orbit":
            if (active()) {
               orbit((Double)var0[1], (Double)var0[2]);
            }
            break;
         case "zoom":
            if (active()) {
               zoom((Double)var0[1]);
            }
            break;
         case "release":
            releaseOrbit();
      }

      return null;
   }

   public static void stopCamera() {
      Minecraft var0 = Minecraft.getInstance();
      camera = null;
      if (var0.player != null && var0.getCameraEntity() != var0.player) {
         var0.setCameraEntity(var0.player);
      }

      if (previousCamera != null) {
         var0.options.setCameraType(previousCamera);
         previousCamera = null;
      }
   }

   public static void onDisconnect() {
      GraffitiSync.clear();
      state = null;
      camera = null;
      previousCamera = null;
      canStore = false;
   }

   public static final class Custom {
      public String currentSub = "";
      public String previewSub = "";
      public final List<FLPVHangarClient.Skin> skins = new ArrayList<>();
      public final List<FLPVHangarClient.Kit> kits = new ArrayList<>();
      public int graffitiCoins;
      public boolean hasGraffiti;
      public boolean graffitiUnlocked;
      public int coins;
      public String vehicleId = "";
      public boolean graffitiSupported = true;
   }

   public record Entry(
      String ref,
      String registry,
      String sub,
      String name,
      int kind,
      long respawnLeftMs,
      long priceDollars,
      int priceMaterials,
      String minRank,
      boolean rankOk,
      String unit,
      boolean unitOk,
      int cls,
      int battle,
      float width,
      float height,
      float depth,
      String icon
   ) {
   }

   public record Kit(String key, String name, String type, long price, boolean owned, boolean active, boolean preview) {
   }

   public record Skin(String sub, String name, long price, boolean owned) {
   }

   public static final class State {
      public FLPVHangarClient.Custom custom;
      public String mode = "personal";
      public String selected = "";
      public String sideLabel = "";
      public boolean treasuryAccess;
      public long dollars;
      public long factionDollars;
      public int factionMaterials;
      public int materials;
      public int battleCoins;
      public boolean payFaction;
      public double stageX;
      public double stageY;
      public double stageZ;
      public float stageYaw;
      public double viewX;
      public double viewY;
      public double viewZ;
      public final List<FLPVHangarClient.Entry> entries = new ArrayList<>();
      public long receivedAt = System.currentTimeMillis();

      public boolean faction() {
         return "faction".equals(this.mode);
      }

      public boolean unit() {
         return "unit".equals(this.mode);
      }

      public FLPVHangarClient.Entry selectedEntry() {
         for (FLPVHangarClient.Entry var2 : this.entries) {
            if (var2.ref().equals(this.selected)) {
               return var2;
            }
         }

         return null;
      }

      public int selectedIndex() {
         for (int var1 = 0; var1 < this.entries.size(); var1++) {
            if (this.entries.get(var1).ref().equals(this.selected)) {
               return var1;
            }
         }

         return -1;
      }
   }
}
