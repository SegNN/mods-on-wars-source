package com.flpv.client.view;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.animation.AnimationController;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.model.BedrockGunModel;
import com.tacz.guns.client.model.bedrock.BedrockPart;
import com.tacz.guns.client.resource.GunDisplayInstance;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.loading.FMLPaths;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class ArmaGunHands {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static float hipX = -0.035F;
   private static float hipY = 0.012F;
   private static float hipZ = 0.03F;
   private static float hipYaw = 1.5F;
   private static float lag = 0.012F;
   private static float lagMax = 6.0F;
   private static float spring = 9.0F;
   private static float lagRoll = 0.6F;
   private static float bobX = 0.01F;
   private static float bobY = 0.007F;
   private static float bobRoll = 1.2F;
   private static float strafeRoll = 1.6F;
   private static float breath = 0.0025F;
   private static float aimed = 0.25F;
   private static final float SIGHT = 0.3F;
   private static long stamp = -1L;
   private static long lastCheck;
   private static float lastYaw;
   private static float lastPitch;
   private static float lagYaw;
   private static float lagPitch;
   private static float lagVYaw;
   private static float lagVPitch;
   private static float strafe;
   private static float walk;
   private static long lastNanos;
   private static final float INSPECT_SECONDS = 2.8F;
   private static long inspectStart = -1L;
   private static float reloadHold;
   static long frame;
   private static long steppedFrame = -1L;
   private static long steadyNanos;
   private static long reloadEnd;
   private static long lastShot;
   private static long shotNanos;
   private static float steady;
   private static boolean wasReloading;
   private static final float TAIL = 1.4F;
   public static float clipTurn;
   public static float poseTurn;
   private static float held;

   public static boolean inspect() {
      Minecraft var0 = Minecraft.getInstance();
      LocalPlayer var1 = var0.player;
      if (var1 != null && IGun.mainhandHoldGun(var1)) {
         IClientPlayerGunOperator var2 = IClientPlayerGunOperator.fromLocalPlayer(var1);
         if (var2 != null && var2.isAim()) {
            return true;
         } else if (IGunOperator.fromLivingEntity(var1).getSynReloadState().getStateType().isReloading()) {
            return true;
         } else {
            GunDisplayInstance var3 = (GunDisplayInstance)TimelessAPI.getGunDisplay(var1.getMainHandItem()).orElse(null);
            AnimationController var4 = var3 != null && var3.getAnimationStateMachine() != null
               ? var3.getAnimationStateMachine().getAnimationController()
               : null;
            if (var4 != null && var4.containPrototype("inspect")) {
               return false;
            } else {
               long var5 = System.nanoTime();
               if (inspectStart > 0L && (float)(var5 - inspectStart) / 1.0E9F < 2.8F) {
                  return true;
               } else {
                  inspectStart = var5;
                  var1.playSound(SoundEvents.ARMOR_EQUIP_GENERIC, 0.35F, 0.8F);
                  return true;
               }
            }
         }
      } else {
         return false;
      }
   }

   private static float smooth(float var0) {
      var0 = Mth.clamp(var0, 0.0F, 1.0F);
      return var0 * var0 * (3.0F - 2.0F * var0);
   }

   private ArmaGunHands() {
   }

   public static void steadyAfterReload(LocalPlayer var0, BedrockGunModel var1, float var2) {
      long var3 = System.nanoTime();
      float var5 = Math.min(0.1F, (float)(var3 - steadyNanos) / 1.0E9F);
      steadyNanos = var3;
      boolean var6 = IGunOperator.fromLivingEntity(var0).getSynReloadState().getStateType().isReloading();
      if (wasReloading && !var6) {
         reloadEnd = var3;
      }

      wasReloading = var6;
      IClientPlayerGunOperator var7 = IClientPlayerGunOperator.fromLocalPlayer(var0);
      long var8 = var7.getDataHolder().clientShootTimestamp;
      if (var8 != lastShot && var8 > 0L) {
         shotNanos = var3;
      }

      lastShot = var8;
      boolean var10 = shotNanos > reloadEnd;
      boolean var11 = var6 || !var10 && reloadEnd != 0L && (float)(var3 - reloadEnd) / 1.0E9F < 1.4F;
      steady = steady + ((var11 ? 1.0F : 0.0F) - steady) * (1.0F - (float)Math.exp(-var5 * (!var11 && var10 ? 40.0F : 14.0F)));
      float var12 = steady * smooth(var7.getClientAimingProgress(var2));
      held = var12;
      if (var1.getRootNode() != null) {
         clipTurn = turn(var1.getRootNode().additionalQuaternion);
      }

      if (!(var12 < 0.002F)) {
         Quaternionf var13 = new Quaternionf();
         BedrockPart var14 = var1.getRootNode();
         if (var14 != null) {
            var14.offsetX *= 1.0F - var12;
            var14.offsetY *= 1.0F - var12;
            var14.offsetZ *= 1.0F - var12;
            var14.additionalQuaternion.slerp(var13, var12);
         }
      }
   }

   static float turn(Quaternionf var0) {
      return (float)Math.toDegrees(2.0 * Math.acos(Math.min(1.0, (double)Math.abs(var0.w))));
   }

   public static float cameraLeft() {
      return 1.0F - Mth.clamp(held, 0.0F, 1.0F);
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("arma_hands.json");
   }

   private static void config() {
      long var0 = System.currentTimeMillis();
      if (var0 - lastCheck >= 2000L) {
         lastCheck = var0;

         try {
            Path var2 = file();
            if (!Files.exists(var2)) {
               JsonObject var3 = new JsonObject();
               var3.addProperty("hipX", hipX);
               var3.addProperty("hipY", hipY);
               var3.addProperty("hipZ", hipZ);
               var3.addProperty("hipYaw", hipYaw);
               var3.addProperty("lag", lag);
               var3.addProperty("lagMax", lagMax);
               var3.addProperty("spring", spring);
               var3.addProperty("lagRoll", lagRoll);
               var3.addProperty("bobX", bobX);
               var3.addProperty("bobY", bobY);
               var3.addProperty("bobRoll", bobRoll);
               var3.addProperty("strafeRoll", strafeRoll);
               var3.addProperty("breath", breath);
               var3.addProperty("aimed", aimed);
               Files.createDirectories(var2.getParent());
               Files.writeString(var2, GSON.toJson(var3), StandardCharsets.UTF_8);
            }

            long var7 = Files.getLastModifiedTime(var2).toMillis();
            if (var7 == stamp) {
               return;
            }

            stamp = var7;
            JsonObject var5 = (JsonObject)GSON.fromJson(Files.readString(var2, StandardCharsets.UTF_8), JsonObject.class);
            hipX = f(var5, "hipX", hipX);
            hipY = f(var5, "hipY", hipY);
            hipZ = f(var5, "hipZ", hipZ);
            hipYaw = f(var5, "hipYaw", hipYaw);
            lag = f(var5, "lag", lag);
            lagMax = f(var5, "lagMax", lagMax);
            spring = f(var5, "spring", spring);
            lagRoll = f(var5, "lagRoll", lagRoll);
            bobX = f(var5, "bobX", bobX);
            bobY = f(var5, "bobY", bobY);
            bobRoll = f(var5, "bobRoll", bobRoll);
            strafeRoll = f(var5, "strafeRoll", strafeRoll);
            breath = f(var5, "breath", breath);
            aimed = f(var5, "aimed", aimed);
         } catch (Exception var6) {
         }
      }
   }

   private static float f(JsonObject var0, String var1, float var2) {
      return var0 != null && var0.has(var1) ? var0.get(var1).getAsFloat() : var2;
   }

   public static void apply(LocalPlayer var0, PoseStack var1, float var2, float var3) {
      config();
      long var4 = System.nanoTime();
      float var6 = lastNanos == 0L ? 0.0F : Math.min(0.1F, (float)(var4 - lastNanos) / 1.0E9F);
      float var7 = var0.getViewYRot(var2);
      float var8 = var0.getViewXRot(var2);
      boolean var9 = lastNanos == 0L || frame != steppedFrame;
      steppedFrame = frame;
      if (var9) {
         lastNanos = var4;
      }

      if (var9 && var6 > 0.0F) {
         float var10 = Mth.clamp(-Mth.wrapDegrees(var7 - lastYaw) / var6 * lag, -lagMax, lagMax);
         float var11 = Mth.clamp(-(var8 - lastPitch) / var6 * lag, -lagMax, lagMax);
         float var12 = spring;
         float var13 = (float)Math.exp(-var12 * var6);
         float var14 = lagYaw - var10;
         float var15 = lagVYaw + var12 * var14;
         lagYaw = var10 + (var14 + var15 * var6) * var13;
         lagVYaw = (lagVYaw - var15 * var12 * var6) * var13;
         float var16 = lagPitch - var11;
         float var17 = lagVPitch + var12 * var16;
         lagPitch = var11 + (var16 + var17 * var6) * var13;
         lagVPitch = (lagVPitch - var17 * var12 * var6) * var13;
         Vec3 var18 = var0.getDeltaMovement();
         float var19 = (float)(
               var18.x * Mth.cos(var7 * (float) (Math.PI / 180.0)) + var18.z * Mth.sin(var7 * (float) (Math.PI / 180.0))
            )
            * 20.0F;
         strafe = strafe + (var19 - strafe) * (1.0F - (float)Math.exp(-var6 * 6.0F));
         boolean var20 = var0.onGround() && !var0.isSprinting() && var18.horizontalDistanceSqr() > 1.0E-4;
         walk = walk + ((var20 ? 1.0F : 0.0F) - walk) * (1.0F - (float)Math.exp(-var6 * 5.0F));
      }

      if (var9) {
         lastYaw = var7;
         lastPitch = var8;
      }

      float var24 = Mth.lerp(var3, 1.0F, aimed * 0.3F);
      float var25 = 1.0F - var3 * var3 * (3.0F - 2.0F * var3);
      float var26 = (var0.walkDist + (var0.walkDist - var0.walkDistO) * var2) * (float) Math.PI;
      double var27 = var4 / 1.0E9;
      var1.translate(hipX * var25, hipY * var25, hipZ * var25);
      float var28 = Mth.sin(var26) * bobX * walk;
      float var29 = Math.abs(Mth.cos(var26)) * bobY * walk + (float)Math.sin(var27 * 1.6) * breath;
      var1.translate(var28 * var24, var29 * var24, 0.0F);
      boolean var30 = false;

      try {
         var30 = IGunOperator.fromLivingEntity(var0).getSynReloadState().getStateType().isReloading();
      } catch (Throwable var23) {
      }

      if (var9 && var6 > 0.0F) {
         reloadHold = reloadHold + ((var30 ? 1.0F : 0.0F) - reloadHold) * (1.0F - (float)Math.exp(-var6 * (var30 ? 5.0F : 5.0F + 7.0F * var3)));
      }

      float var31 = smooth(reloadHold) * var25;
      var1.translate(0.0F, -0.035F * var31, 0.02F * var31);
      var1.mulPose(Axis.ZP.rotationDegrees(22.0F * var31));
      var1.mulPose(Axis.XP.rotationDegrees(6.0F * var31));
      if (inspectStart > 0L) {
         float var32 = (float)(var4 - inspectStart) / 1.0E9F / 2.8F;
         if (!(var32 >= 1.0F) && !(var3 > 0.05F)) {
            float var33 = smooth(var32 / 0.18F) * (1.0F - smooth((var32 - 0.82F) / 0.18F));
            float var21 = Mth.lerp(smooth((var32 - 0.35F) / 0.3F), 1.0F, -1.0F);
            Vector3f var22 = var1.last().pose().invert(new Matrix4f()).transformPosition(new Vector3f(0.12F, -0.2F, -0.55F));
            var1.translate(var22.x, var22.y, var22.z);
            var1.mulPose(Axis.YP.rotationDegrees(28.0F * var21 * var33));
            var1.mulPose(Axis.ZP.rotationDegrees(38.0F * var21 * var33));
            var1.mulPose(Axis.XP.rotationDegrees(-8.0F * var33));
            var1.translate(-var22.x, -var22.y, -var22.z);
         } else {
            inspectStart = -1L;
         }
      }

      var1.mulPose(Axis.YP.rotationDegrees((lagYaw + hipYaw * var25) * var24));
      var1.mulPose(Axis.XP.rotationDegrees(lagPitch * var24));
      var1.mulPose(Axis.ZP.rotationDegrees((lagYaw * lagRoll + Mth.sin(var26) * bobRoll * walk - strafe * strafeRoll) * var24));
      poseTurn = turn(var1.last().pose().getNormalizedRotation(new Quaternionf()));
   }
}
