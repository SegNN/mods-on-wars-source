package com.flpv.client;

import com.flpv.FLPVSoundEvents;
import com.flpv.compat.MtsProjectileCompat;
import com.flpv.data.FLPVStructures;
import com.flpv.data.StructureCollisionGeometry;
import com.flpv.data.StructureCollisionWorld;
import com.flpv.item.FLPVItems;
import com.flpv.network.FLPVBuildDismantleRequestPacket;
import com.flpv.network.FLPVNetwork;
import com.flpv.pvd.PvdBase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Font.DisplayMode;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public final class FLPVConstructionClient {
   private static final double REACH = 6.0;
   private static FLPVClientData.PlacedStructure target;
   public static FLPVClientData.PlacedStructure dismantleTarget = null;
   public static float dismantleProgress = 0.0F;
   private static long lastDigSoundTimeMs = 0L;
   private static long lastDigTargetId = -1L;
   private static boolean wasDigging = false;

   private FLPVConstructionClient() {
   }

   public static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      if (var0.player != null
         && var0.level != null
         && var0.screen == null
         && var0.player.isAlive()
         && !var0.player.isSpectator()
         && !FLPVBuildMode.active
         && !FLPVVehicleSpawnMode.active
         && !FLPVClientData.isKnocked(var0.player.getUUID())
         && hasShovel(var0)) {
         target = findLookedAt(var0);
         tickDismantling(var0);
         tickDigSound(var0);
      } else {
         reset();
      }
   }

   private static void tickDigSound(Minecraft var0) {
      if (var0.level != null && var0.player != null) {
         boolean var1 = target != null && !target.complete() && var0.player.isUsingItem() && var0.player.getUseItem().is((Item)FLPVItems.SHOVEL.get());
         boolean var2 = dismantleTarget != null && dismantleProgress > 0.0F && var0.options.keyAttack.isDown() && hasShovel(var0) && var0.screen == null;
         if (var1) {
            long var3 = target.id();
            long var5 = System.currentTimeMillis();
            if (!wasDigging || var3 != lastDigTargetId || var5 - lastDigSoundTimeMs >= 2000L) {
               lastDigSoundTimeMs = var5;
               lastDigTargetId = var3;
               wasDigging = true;
               var0.level
                  .playLocalSound(
                     var0.player.getX(),
                     var0.player.getY(),
                     var0.player.getZ(),
                     (SoundEvent)FLPVSoundEvents.DIG.get(),
                     SoundSource.PLAYERS,
                     1.0F,
                     1.0F,
                     false
                  );
            }
         } else if (var2) {
            long var7 = dismantleTarget.id();
            long var8 = System.currentTimeMillis();
            if (!wasDigging || var7 != lastDigTargetId || var8 - lastDigSoundTimeMs >= 2000L) {
               lastDigSoundTimeMs = var8;
               lastDigTargetId = var7;
               wasDigging = true;
               var0.level
                  .playLocalSound(
                     var0.player.getX(),
                     var0.player.getY(),
                     var0.player.getZ(),
                     (SoundEvent)FLPVSoundEvents.DIG.get(),
                     SoundSource.PLAYERS,
                     1.0F,
                     1.0F,
                     false
                  );
            }
         } else {
            wasDigging = false;
            lastDigTargetId = -1L;
         }
      } else {
         wasDigging = false;
         lastDigTargetId = -1L;
      }
   }

   public static void tickDismantling(Minecraft var0) {
      FLPVClientData.PlacedStructure var1 = findDismantleLookedAt(var0);
      if (var1 != null) {
         if (MtsProjectileCompat.isPosInBase(var1.x(), var1.z())
            || var0.player != null && MtsProjectileCompat.isPosInBase(var0.player.getX(), var0.player.getZ())) {
            dismantleTarget = null;
            dismantleProgress = 0.0F;
            return;
         }

         if (dismantleTarget == null || dismantleTarget.id() != var1.id()) {
            dismantleTarget = var1;
            dismantleProgress = 0.0F;
         }

         boolean var2 = var0.options.keyAttack.isDown() && var0.screen == null;
         if (var2) {
            dismantleProgress = Math.min(1.0F, dismantleProgress + 0.015F);
            if (var0.player != null && var0.player.tickCount % 5 == 0) {
               var0.player.swing(InteractionHand.MAIN_HAND);
            }

            if (dismantleProgress >= 1.0F) {
               long var3 = dismantleTarget.id();
               dismantleTarget = null;
               dismantleProgress = 0.0F;
               if (var0.gameMode != null) {
                  var0.gameMode.stopDestroyBlock();
               }

               FLPVNetwork.CHANNEL.sendToServer(new FLPVBuildDismantleRequestPacket(var3));
            }
         } else {
            dismantleProgress = 0.0F;
         }
      } else {
         dismantleTarget = null;
         dismantleProgress = 0.0F;
      }
   }

   public static void renderWorld(PoseStack var0, BufferSource var1, Vec3 var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (var3.player != null) {
         FLPVStructures[] var4 = FLPVStructures.values();
         boolean var5 = dismantleTarget != null && (dismantleProgress > 0.0F || dismantleTarget.complete() || target == null);
         FLPVClientData.PlacedStructure var6 = var5 ? dismantleTarget : target;
         if (var6 != null) {
            if (var6.structureOrdinal() >= 0 && var6.structureOrdinal() < var4.length) {
               AABB var7 = StructureCollisionGeometry.worldBoundsFor(var4[var6.structureOrdinal()], var6.x(), var6.y(), var6.z(), var6.rotation());
               Vec3 var8 = billboardCenter(var7, var3.player.position(), var6.y() + 1.65);
               var0.pushPose();
               var0.translate(var8.x - var2.x, var8.y - var2.y, var8.z - var2.z);
               var0.mulPose(var3.getEntityRenderDispatcher().cameraOrientation());
               var0.scale(-0.008F, -0.008F, 0.008F);
               Matrix4f var9 = var0.last().pose();
               VertexConsumer var10 = var1.getBuffer(RenderType.textBackgroundSeeThrough());
               if (var5) {
                  quad(var10, var9, -116.0F, -17.0F, 116.0F, 17.0F, 0.06F, 0.02F, 0.02F, 0.72F);
                  quad(var10, var9, 84.0F, -12.0F, 110.0F, 12.0F, 0.04F, 0.015F, 0.015F, 0.8F);
                  float var11 = dismantleProgress;
                  if (var11 > 0.0F) {
                     float var12 = 12.0F - 24.0F * var11;
                     quad(var10, var9, 84.0F, var12, 110.0F, 12.0F, 0.93F, 0.26F, 0.26F, 0.9F);
                  }

                  Font var16 = var3.font;
                  var16.drawInBatch(Component.literal("ДЕМОНТАЖ"), -105.0F, -10.0F, -1096636, false, var9, var1, DisplayMode.SEE_THROUGH, 0, 15728880);
                  var16.drawInBatch(
                     Component.literal("зажмите ЛКМ с лопатой"), -105.0F, 2.0F, -5657166, false, var9, var1, DisplayMode.SEE_THROUGH, 0, 15728880
                  );
                  String var13 = Math.min(100, Math.round(var11 * 100.0F)) + "%";
                  var16.drawInBatch(
                     Component.literal(var13), 51.0F - var16.width(var13) * 0.5F, -4.0F, -986896, false, var9, var1, DisplayMode.SEE_THROUGH, 0, 15728880
                  );
                  var16.drawInBatch(Component.literal("ЛКМ"), 89.0F, -4.0F, -723724, false, var9, var1, DisplayMode.SEE_THROUGH, 0, 15728880);
               } else {
                  quad(var10, var9, -116.0F, -17.0F, 116.0F, 17.0F, 0.045F, 0.049F, 0.055F, 0.72F);
                  quad(var10, var9, 84.0F, -12.0F, 110.0F, 12.0F, 0.025F, 0.028F, 0.032F, 0.8F);
                  float var15 = Math.max(0.0F, Math.min(1.0F, var6.constructionProgress()));
                  if (var3.player != null && var3.player.isUsingItem() && var3.player.getUseItem().is((Item)FLPVItems.SHOVEL.get())) {
                     float var17 = 12.0F - 24.0F * var15;
                     quad(var10, var9, 84.0F, var17, 110.0F, 12.0F, 0.76F, 0.76F, 0.76F, 0.9F);
                  }

                  Font var18 = var3.font;
                  var18.drawInBatch(Component.literal("СТРОИТЕЛЬСТВО"), -105.0F, -10.0F, -1579033, false, var9, var1, DisplayMode.SEE_THROUGH, 0, 15728880);
                  int var19 = Math.round((1.0F - var15) * 300.0F);
                  var18.drawInBatch(
                     Component.literal(
                        PvdBase.Kind.of(var4[var6.structureOrdinal()]) == null
                           ? "зажмите ПКМ с лопатой"
                           : "держите ПКМ, ещё " + var19 / 60 + (var19 % 60 < 10 ? ":0" : ":") + var19 % 60
                     ),
                     -105.0F,
                     2.0F,
                     -5657166,
                     false,
                     var9,
                     var1,
                     DisplayMode.SEE_THROUGH,
                     0,
                     15728880
                  );
                  String var14 = Math.min(100, Math.round(var15 * 100.0F)) + "%";
                  var18.drawInBatch(
                     Component.literal(var14), 51.0F - var18.width(var14) * 0.5F, -4.0F, -986896, false, var9, var1, DisplayMode.SEE_THROUGH, 0, 15728880
                  );
                  var18.drawInBatch(Component.literal("ПКМ"), 89.0F, -4.0F, -723724, false, var9, var1, DisplayMode.SEE_THROUGH, 0, 15728880);
               }

               var0.popPose();
            }
         }
      }
   }

   public static void reset() {
      target = null;
      dismantleTarget = null;
      dismantleProgress = 0.0F;
      wasDigging = false;
      lastDigTargetId = -1L;
      lastDigSoundTimeMs = 0L;
   }

   private static boolean hasShovel(Minecraft var0) {
      return var0.player.getMainHandItem().is((Item)FLPVItems.SHOVEL.get()) || var0.player.getOffhandItem().is((Item)FLPVItems.SHOVEL.get());
   }

   private static FLPVClientData.PlacedStructure findLookedAt(Minecraft var0) {
      Vec3 var1 = var0.player.position();
      FLPVClientData.PlacedStructure var2 = null;
      double var3 = Double.POSITIVE_INFINITY;
      FLPVStructures[] var5 = FLPVStructures.values();

      for (FLPVClientData.PlacedStructure var7 : FLPVClientData.placedStructures()) {
         if (!var7.complete() && var7.structureOrdinal() >= 0 && var7.structureOrdinal() < var5.length) {
            AABB var8 = StructureCollisionGeometry.worldBoundsFor(var5[var7.structureOrdinal()], var7.x(), var7.y(), var7.z(), var7.rotation()).inflate(0.25);
            double var9 = distanceToBoundsSqr(var1, var8);
            if (var9 <= 36.0 && var9 < var3) {
               var2 = var7;
               var3 = var9;
            }
         }
      }

      return var2;
   }

   private static FLPVClientData.PlacedStructure findDismantleLookedAt(Minecraft var0) {
      if (var0.player != null && var0.level != null) {
         Vec3 var1 = var0.player.getEyePosition(1.0F);
         Vec3 var2 = var1.add(var0.player.getViewVector(1.0F).scale(6.0));
         StructureCollisionWorld.StructureHit var3 = StructureCollisionWorld.raycastMovement(var0.level, var1, var2);
         if (var3 != null) {
            for (FLPVClientData.PlacedStructure var5 : FLPVClientData.placedStructures()) {
               if (var5.id() == var3.structureId()) {
                  return var5;
               }
            }
         }

         double var14 = Double.POSITIVE_INFINITY;
         FLPVClientData.PlacedStructure var6 = null;
         FLPVStructures[] var7 = FLPVStructures.values();

         for (FLPVClientData.PlacedStructure var9 : FLPVClientData.placedStructures()) {
            if (!var9.complete() && var9.structureOrdinal() >= 0 && var9.structureOrdinal() < var7.length) {
               AABB var10 = StructureCollisionGeometry.worldBoundsFor(var7[var9.structureOrdinal()], var9.x(), var9.y(), var9.z(), var9.rotation())
                  .inflate(0.25);
               Optional var11 = var10.clip(var1, var2);
               if (var11.isPresent()) {
                  double var12 = var1.distanceToSqr((Vec3)var11.get());
                  if (var12 <= 36.0 && var12 < var14) {
                     var6 = var9;
                     var14 = var12;
                  }
               }
            }
         }

         return var6;
      } else {
         return null;
      }
   }

   private static double distanceToBoundsSqr(Vec3 var0, AABB var1) {
      double var2 = var0.x < var1.minX ? var1.minX - var0.x : (var0.x > var1.maxX ? var0.x - var1.maxX : 0.0);
      double var4 = var0.y < var1.minY ? var1.minY - var0.y : (var0.y > var1.maxY ? var0.y - var1.maxY : 0.0);
      double var6 = var0.z < var1.minZ ? var1.minZ - var0.z : (var0.z > var1.maxZ ? var0.z - var1.maxZ : 0.0);
      return var2 * var2 + var4 * var4 + var6 * var6;
   }

   private static Vec3 billboardCenter(AABB var0, Vec3 var1, double var2) {
      double var4 = Math.max(var0.minX, Math.min(var0.maxX, var1.x));
      double var6 = Math.max(var0.minZ, Math.min(var0.maxZ, var1.z));
      boolean var8 = var1.x >= var0.minX && var1.x <= var0.maxX;
      boolean var9 = var1.z >= var0.minZ && var1.z <= var0.maxZ;
      if (var8 && var9) {
         double var10 = var1.x - var0.minX;
         double var12 = var0.maxX - var1.x;
         double var14 = var1.z - var0.minZ;
         double var16 = var0.maxZ - var1.z;
         double var18 = Math.min(Math.min(var10, var12), Math.min(var14, var16));
         if (var18 == var10) {
            var4 = var0.minX;
         } else if (var18 == var12) {
            var4 = var0.maxX;
         } else if (var18 == var14) {
            var6 = var0.minZ;
         } else {
            var6 = var0.maxZ;
         }
      }

      return new Vec3(var4, var2, var6);
   }

   private static void quad(VertexConsumer var0, Matrix4f var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, float var9) {
      var0.vertex(var1, var2, var5, 0.01F).color(var6, var7, var8, var9).uv2(15728880).endVertex();
      var0.vertex(var1, var4, var5, 0.01F).color(var6, var7, var8, var9).uv2(15728880).endVertex();
      var0.vertex(var1, var4, var3, 0.01F).color(var6, var7, var8, var9).uv2(15728880).endVertex();
      var0.vertex(var1, var2, var3, 0.01F).color(var6, var7, var8, var9).uv2(15728880).endVertex();
   }
}
