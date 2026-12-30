package com.flpv.client;

import com.flpv.data.FLPVStructures;
import com.flpv.data.MaintenanceTerminalGeometry;
import com.flpv.network.FLPVNetwork;
import com.flpv.network.FLPVVehicleTerminalRequestPacket;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class FLPVMaintenanceTerminalClient {
   private static final int HOLD_TICKS = 18;
   private static FLPVClientData.PlacedStructure target;
   private static int holdTicks;
   private static boolean suppressMenuUntilRelease;

   private FLPVMaintenanceTerminalClient() {
   }

   public static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player != null
         && var0.level != null
         && !FLPVBuildMode.active
         && !FLPVVehicleSpawnMode.active
         && var0.screen == null
         && var0.player.isAlive()
         && !var0.player.isSpectator()
         && !FLPVClientData.isKnocked(var0.player.getUUID())) {
         boolean var1 = InputConstants.isKeyDown(var0.getWindow().getWindow(), 82);
         if (suppressMenuUntilRelease) {
            if (!var1) {
               suppressMenuUntilRelease = false;
            }

            target = null;
            holdTicks = 0;
         } else {
            FLPVClientData.PlacedStructure var2 = findLookedAt(var0);
            if (var2 == null || target == null || var2.id() != target.id()) {
               target = var2;
               holdTicks = 0;
            }

            if (target != null) {
               if (var1) {
                  holdTicks = Math.min(18, holdTicks + 1);
                  if (holdTicks >= 18) {
                     FLPVClientData.PlacedStructure var3 = target;
                     holdTicks = 0;
                     target = null;
                     suppressMenuUntilRelease = true;
                     open(var3);
                  }
               } else {
                  holdTicks = 0;
               }
            }
         }
      } else {
         clearTarget();
      }
   }

   private static void open(FLPVClientData.PlacedStructure var0) {
      FLPVVehicleSpawnMode.waitingForTerminalSync = true;
      FLPVNetwork.CHANNEL.sendToServer(new FLPVVehicleTerminalRequestPacket(var0.id()));
   }

   public static boolean tryUse() {
      Minecraft var0 = Minecraft.getInstance();
      if (target != null && var0.player != null && var0.screen == null && !FLPVBuildMode.active && !FLPVVehicleSpawnMode.active) {
         FLPVClientData.PlacedStructure var1 = target;
         holdTicks = 0;
         target = null;
         open(var1);
         return true;
      } else {
         return false;
      }
   }

   public static boolean capturesMenuKey() {
      return target != null || suppressMenuUntilRelease || FLPVVehicleSpawnMode.active;
   }

   public static void renderWorld(PoseStack var0, BufferSource var1, Vec3 var2) {
      if (target != null && !FLPVVehicleSpawnMode.active && !FLPVBuildMode.active) {
         Minecraft var3 = Minecraft.getInstance();
         if (var3.player != null && var3.level != null) {
            Vec3 var4 = MaintenanceTerminalGeometry.interactionCenter(target.x(), target.y(), target.z(), target.rotationQuarter());
            Font var5 = var3.font;
            var0.pushPose();
            var0.translate(var4.x - var2.x, var4.y - var2.y, var4.z - var2.z);
            var0.mulPose(var3.getEntityRenderDispatcher().cameraOrientation());
            var0.scale(-0.012F, -0.012F, 0.012F);
            Matrix4f var6 = var0.last().pose();
            VertexConsumer var7 = var1.getBuffer(RenderType.textBackgroundSeeThrough());
            String var8 = "ВЗАИМОДЕЙСТВОВАТЬ";
            int var9 = var5.width(var8);
            float var10 = (var9 + 36.0F) / 2.0F;
            float var11 = -var10 - 6.0F;
            float var12 = var10 + 6.0F;
            float var13 = -10.0F;
            float var14 = 10.0F;
            float var15 = var12 - var11;
            quad(var7, var6, var11, var13, var12, var14, 0.06F, 0.06F, 0.08F, 0.92F);
            float var16 = progress();
            if (var16 > 0.0F) {
               float var17 = var11 + var15 * var16;
               quad(var7, var6, var11, var13, var17, var14, 0.996F, 0.427F, 0.078F, 0.75F);
               float var18 = Math.max(var11, var17 - 2.0F);
               quad(var7, var6, var18, var13, var17, var14, 1.0F, 0.85F, 0.5F, 0.95F);
            }

            float var19 = -var10;
            float var20 = -var10 + 26.0F;
            quad(var7, var6, var19, -7.0F, var20, 7.0F, 0.996F, 0.427F, 0.078F, 1.0F);
            var5.drawInBatch(Component.literal("ПКМ"), var19 + 1.5F, -3.5F, -15658735, false, var6, var1, DisplayMode.SEE_THROUGH, 0, 15728880);
            var5.drawInBatch(Component.literal(var8), var20 + 8.0F, -3.5F, -1, false, var6, var1, DisplayMode.SEE_THROUGH, 0, 15728880);
            var0.popPose();
         }
      }
   }

   public static void reset() {
      target = null;
      holdTicks = 0;
      suppressMenuUntilRelease = false;
   }

   private static float progress() {
      return Math.min(1.0F, holdTicks / 18.0F);
   }

   private static FLPVClientData.PlacedStructure findLookedAt(Minecraft var0) {
      if (var0.player == null) {
         return null;
      } else {
         try {
            Vec3 var1 = var0.player.getEyePosition(1.0F);
            Vec3 var2 = var0.player.getViewVector(1.0F).normalize();
            Vec3 var3 = var0.player.position().add(0.0, var0.player.getBbHeight() * 0.5, 0.0);
            FLPVClientData.PlacedStructure var4 = null;
            double var5 = Double.POSITIVE_INFINITY;

            for (FLPVClientData.PlacedStructure var8 : FLPVClientData.placedStructures()) {
               boolean var9 = var8.structureOrdinal() == FLPVStructures.MAINTENANCE.ordinal();
               boolean var10 = var8.structureOrdinal() == FLPVStructures.HELIPAD.ordinal();
               if ((var9 || var10) && var8.complete()) {
                  Vec3 var11 = MaintenanceTerminalGeometry.interactionCenter(var8.x(), var8.y(), var8.z(), var8.rotationQuarter());
                  if (!(var3.distanceToSqr(var11) > 64.0)) {
                     Vec3 var12 = var11.subtract(var1);
                     double var13 = var12.dot(var2);
                     if (!(var13 < 0.0) && !(var13 > 5.0)) {
                        double var15 = var12.lengthSqr() - var13 * var13;
                        if (var15 <= 0.9025 && var15 < var5) {
                           var4 = var8;
                           var5 = var15;
                        }
                     }
                  }
               }
            }

            return var4;
         } catch (Throwable var17) {
            return null;
         }
      }
   }

   private static void clearTarget() {
      target = null;
      holdTicks = 0;
   }

   private static void quad(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9) {
      var0.vertex(var1, var2, var5, 0.01F).color(var6, var7, var8, var9).uv2(15728880).endVertex();
      var0.vertex(var1, var4, var5, 0.01F).color(var6, var7, var8, var9).uv2(15728880).endVertex();
      var0.vertex(var1, var4, var3, 0.01F).color(var6, var7, var8, var9).uv2(15728880).endVertex();
      var0.vertex(var1, var2, var3, 0.01F).color(var6, var7, var8, var9).uv2(15728880).endVertex();
   }
}
