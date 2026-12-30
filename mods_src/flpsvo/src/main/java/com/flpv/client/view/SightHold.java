package com.flpv.client.view;

import com.flpv.FLPV;
import com.flpv.ivf.IvfFleet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IGun;
import java.lang.reflect.Field;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.ModList;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;

public final class SightHold {
   private static final Matrix4f BEFORE = new Matrix4f();
   private static final Matrix4f ADDED = new Matrix4f();
   private static final Matrix3f BEFORE_N = new Matrix3f();
   private static final Quaternionf TURN = new Quaternionf();
   private static final Quaternionf STILL = new Quaternionf();
   private static boolean has;
   public static float asked;
   public static float left;
   private static KeyMapping lean;
   private static boolean leanSought;
   private static Field position;
   private static Field euler;
   private static final Vector3d POS = new Vector3d();
   private static final Vector3d ROT = new Vector3d();
   private static float still;
   private static Field speed;

   private SightHold() {
   }

   public static float atSight() {
      Minecraft var0 = Minecraft.getInstance();
      LocalPlayer var1 = var0.player;
      if (var1 != null && var0.options.getCameraType().isFirstPerson() && IGun.mainhandHoldGun(var1)) {
         float var2 = Math.max(0.0F, Math.min(1.0F, IClientPlayerGunOperator.fromLocalPlayer(var1).getClientAimingProgress(var0.getFrameTime())));
         return var2 * var2 * (3.0F - 2.0F * var2);
      } else {
         return 0.0F;
      }
   }

   public static boolean straight() {
      Minecraft var0 = Minecraft.getInstance();
      LocalPlayer var1 = var0.player;
      if (var1 == null) {
         return false;
      } else {
         IClientPlayerGunOperator var2 = IClientPlayerGunOperator.fromLocalPlayer(var1);
         if (!var2.isAim() && var2.getClientAimingProgress(1.0F) < 0.6F) {
            return false;
         } else {
            if (!leanSought) {
               leanSought = true;

               for (KeyMapping var6 : var0.options.keyMappings) {
                  if (var6.getName().contains("tacztweaks") && var6.getName().toLowerCase(Locale.ROOT).contains("tilt")) {
                     lean = var6;
                  }
               }
            }

            return lean == null || !lean.isDown();
         }
      }
   }

   public static void cameraBefore(Object var0) throws ReflectiveOperationException {
      still = atSight();
      if (!(still < 0.002F)) {
         if (position == null) {
            position = var0.getClass().getField("position");
            euler = var0.getClass().getField("eulerRot");
         }

         POS.set((Vector3d)position.get(var0));
         ROT.set((Vector3d)euler.get(var0));
      }
   }

   public static void vehicleStands(Object var0) throws ReflectiveOperationException {
      LocalPlayer var1 = Minecraft.getInstance().player;
      if (var1 != null && var1.getVehicle() != null && IvfFleet.isIvfVehicle(var1.getVehicle())) {
         if (speed == null) {
            speed = var0.getClass().getField("velocity");
         }

         ((Vector3d)speed.get(var0)).zero();
      }
   }

   public static void cameraAfter(Object var0) throws ReflectiveOperationException {
      if (!(still < 0.002F) && position != null) {
         ((Vector3d)position.get(var0)).lerp(POS, still);
         ((Vector3d)euler.get(var0)).lerp(ROT, still);
      }
   }

   public static void dropScopeSway() {
      if (ModList.get().isLoaded("taczadditions")) {
         try {
            MinecraftForge.EVENT_BUS.unregister(Class.forName("com.raiiiden.taczadditions.client.ScopeSwayHandler"));
            FLPV.LOGGER.info("[FLPV] TaCZ Additions: its scope sway is off, ours stays");
         } catch (Throwable var1) {
            FLPV.LOGGER.warn("[FLPV] TaCZ Additions: scope sway not found: {}", var1.toString());
         }
      }
   }

   public static void before(PoseStack var0) {
      BEFORE.set(var0.last().pose());
      BEFORE_N.set(var0.last().normal());
      has = true;
   }

   public static void after(LocalPlayer var0, PoseStack var1, float var2) {
      if (has) {
         has = false;
         float var3 = Math.max(0.0F, Math.min(1.0F, IClientPlayerGunOperator.fromLocalPlayer(var0).getClientAimingProgress(var2)));
         float var4 = var3 * var3 * (3.0F - 2.0F * var3);
         ADDED.set(BEFORE).invert().mul(var1.last().pose());
         ADDED.getNormalizedRotation(TURN);
         asked = (float)Math.toDegrees(2.0 * Math.acos(Math.min(1.0, (double)Math.abs(TURN.w))));
         left = asked;
         if (!(var4 < 0.002F)) {
            TURN.slerp(STILL, var4);
            left = (float)Math.toDegrees(2.0 * Math.acos(Math.min(1.0, (double)Math.abs(TURN.w))));
            var1.last().pose().set(BEFORE).translate(ADDED.m30() * (1.0F - var4), ADDED.m31() * (1.0F - var4), ADDED.m32()).rotate(TURN);
            var1.last().normal().set(BEFORE_N).rotate(TURN);
         }
      }
   }
}
