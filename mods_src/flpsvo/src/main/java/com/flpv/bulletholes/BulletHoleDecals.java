package com.flpv.bulletholes;

import com.flpv.data.StructureCollisionWorld;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import com.tacz.guns.resource.pojo.data.gun.ExplosionData;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.common.Tags.Blocks;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public class BulletHoleDecals {
   private static final Random RNG = new Random();
   private static final List<BulletHoleDecals.DecalEntry> decals = new ArrayList<>();
   private static final ResourceLocation[] TEXTURES = new ResourceLocation[8];
   private static final double SHRAPNEL_MIN_SPACING_DEFAULT = 0.3;
   private static final float EXPLOSION_SCALE_BASE = 2.0F;
   private static boolean enabled;
   private static int sweepTick;
   private static final Map<String, Float> DAMAGE_CACHE;
   private static final ArrayList<BulletHoleDecals.DecalEntry> VISIBLE;

   public static boolean isEnabled() {
      return enabled && BulletHoleConfig.get().enabled;
   }

   public static boolean takeOver(double var0, double var2, double var4, Direction var6, String var7, BlockPos var8) {
      if (!isEnabled()) {
         return false;
      } else {
         ClientLevel var9 = Minecraft.getInstance().level;
         if (var9 != null && var8 != null && !surfaceHolds(var9, var8, new Vec3(var0, var2, var4))) {
            return true;
         } else {
            addDecal(var0, var2, var4, var6, var7, var8);
            return true;
         }
      }
   }

   private static boolean surfaceHolds(Level var0, BlockPos var1, Vec3 var2) {
      BlockState var3 = var0.getBlockState(var1);
      if (var3.isAir()) {
         return StructureCollisionWorld.isMovementCollisionNear(var0, var2);
      } else if (!var3.is(Blocks.GLASS) && !var3.is(Blocks.GLASS_PANES)) {
         ResourceLocation var4 = ForgeRegistries.BLOCKS.getKey(var3.getBlock());
         return var4 == null || !var4.getPath().contains("glass");
      } else {
         return false;
      }
   }

   public static void setEnabled(boolean var0) {
      enabled = var0;
   }

   public static void addDecal(double var0, double var2, double var4, Direction var6, String var7, BlockPos var8) {
      BulletHoleConfig var9 = BulletHoleConfig.get();
      if (enabled && var9.enabled) {
         float var10 = getGunDamage(var7);
         float var11 = computeScale(var10, var9);
         int var12 = var9.normalTintR + RNG.nextInt(var9.tintRandomRange);
         int var13 = var9.normalTintG + RNG.nextInt(var9.tintRandomRange);
         int var14 = var9.normalTintB + RNG.nextInt(var9.tintRandomRange);
         List var15 = decals;
         synchronized (var15) {
            if (decals.size() >= var9.maxDecals) {
               decals.remove(0);
            }

            decals.add(new BulletHoleDecals.DecalEntry(var0, var2, var4, var6, var11, var12, var13, var14, var9, var8));
         }
      }
   }

   public static void addExplosionDecal(double var0, double var2, double var4, Direction var6, float var7) {
      BulletHoleConfig var8 = BulletHoleConfig.get();
      if (var8.explosionDecals) {
         float var9 = var8.normalTintR + RNG.nextInt(var8.tintRandomRange);
         float var10 = var8.normalTintG + RNG.nextInt(var8.tintRandomRange);
         float var11 = var8.normalTintB + RNG.nextInt(var8.tintRandomRange);
         List var12 = decals;
         synchronized (var12) {
            if (decals.size() >= var8.maxDecals) {
               decals.remove(0);
            }

            decals.add(new BulletHoleDecals.DecalEntry(var0, var2, var4, var6, var7 * var8.explosionScale, (int)var9, (int)var10, (int)var11, var8, null));
         }
      }
   }

   public static void addShrapnelDecal(double var0, double var2, double var4, Direction var6, float var7) {
      BulletHoleConfig var8 = BulletHoleConfig.get();
      if (var8.shrapnelDecals) {
         addExplosionDecal(var0, var2, var4, var6, var7);
      }
   }

   @SubscribeEvent
   public static void onGunShoot(GunShootEvent var0) {
      if (enabled) {
         if (var0.getLogicalSide() == LogicalSide.CLIENT) {
            LivingEntity var3 = var0.getShooter();
            if (var3 instanceof LocalPlayer var4) {
               if (var3 == Minecraft.getInstance().player) {
                  ItemStack var5 = var0.getGunItemStack();
                  IGun var6 = IGun.getIGunOrNull(var5);
                  if (var6 != null) {
                     ResourceLocation var7 = var6.getGunId(var5);
                     Optional var8 = TimelessAPI.getCommonGunIndex(var7);
                     if (!var8.isEmpty()) {
                        BulletData var9 = ((CommonGunIndex)var8.get()).getGunData().getBulletData();
                        ExplosionData var10 = var9.getExplosionData();
                        if (var10 != null && var10.isExplode()) {
                           float var11 = var9.getSpeed();
                           float var12 = var9.getGravity();
                           float var13 = var10.getRadius();
                           Level var14 = var4.level();
                           BulletHoleDecals.ProjectileHit var15 = simulateProjectile(
                              var14, var4.position().add(0.0, var4.getEyeHeight(), 0.0), var4.getViewVector(1.0F).normalize(), var11, var12, 80
                           );
                           if (var15 != null) {
                              spawnExplosionDecals(var14, var15.pos.x, var15.pos.y, var15.pos.z, var13, var15.face, var15.blockPos);
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static BulletHoleDecals.ProjectileHit simulateProjectile(Level var0, Vec3 var1, Vec3 var2, float var3, float var4, int var5) {
      Vec3 var6 = var1;
      Vec3 var7 = var2.scale(var3);

      for (int var8 = 0; var8 < var5; var8++) {
         Vec3 var9 = var6.add(var7);
         BlockHitResult var10 = var0.clip(new ClipContext(var6, var9, Block.COLLIDER, Fluid.NONE, null));
         if (var10.getType() == Type.BLOCK) {
            return new BulletHoleDecals.ProjectileHit(var10.getLocation(), var10.getDirection(), var10.getBlockPos());
         }

         var7 = var7.add(0.0, var4, 0.0);
         var6 = var9;
      }

      return null;
   }

   private static void spawnExplosionDecals(Level var0, double var1, double var3, double var5, float var7, Direction var8, BlockPos var9) {
      BulletHoleConfig var12 = BulletHoleConfig.get();
      Vec3 var14 = new Vec3(var8.getStepX(), var8.getStepY(), var8.getStepZ());
      Vec3 var15 = Vec3.atCenterOf(var9);
      Vec3 var16 = var15.add(var14.scale(0.5));
      double var17 = var16.x + var14.x * 0.01;
      double var19 = var16.y + var14.y * 0.01;
      double var21 = var16.z + var14.z * 0.01;
      Direction var23 = var8;
      Vec3 var24 = new Vec3(var8.getStepX(), var8.getStepY(), var8.getStepZ());
      Vec3 var25 = new Vec3(var17, var19, var21);
      float var26 = Math.max(2.0F, var7 * 1.2F);
      addExplosionDecal(var17, var19, var21, var8, var26);
      ArrayList var27 = new ArrayList();
      var27.add(var25);
      Vec3 var10;
      Vec3 var11;
      if (var8.getAxis() == Axis.Y) {
         var11 = new Vec3(1.0, 0.0, 0.0);
         var10 = new Vec3(0.0, 0.0, 1.0);
      } else {
         var11 = new Vec3(-var8.getStepZ(), 0.0, var8.getStepX());
         var10 = new Vec3(0.0, 1.0, 0.0);
      }

      int var28 = 5 + RNG.nextInt(var12.maxExplosionRays);

      for (int var29 = 0; var29 < var28; var29++) {
         double var30 = RNG.nextDouble() * Math.PI * 2.0;
         double var32 = 0.2 + RNG.nextDouble() * 0.3;
         Vec3 var34 = var11.scale(Math.cos(var30) * var32)
            .add(var10.scale(Math.sin(var30) * var32))
            .add(var24.scale(0.7 + RNG.nextDouble() * 0.3))
            .normalize();
         castRayForShrapnel(var0, var25, var34, var12.shrapnelRayLength, var23, var27);
      }
   }

   private static void castRayForShrapnel(Level var0, Vec3 var1, Vec3 var2, double var3, Direction var5, List<Vec3> var6) {
      double var7 = 0.25;
      Vec3 var9 = new Vec3(var5.getStepX(), var5.getStepY(), var5.getStepZ());

      for (double var10 = 1.0; var10 <= var3; var10 += var7) {
         double var12 = var1.x + var2.x * var10;
         double var14 = var1.y + var2.y * var10;
         double var16 = var1.z + var2.z * var10;
         BlockPos var18 = BlockPos.containing(var12, var14, var16);
         if (!var0.getBlockState(var18).isAir()) {
            Vec3 var19 = Vec3.atCenterOf(var18);
            Vec3 var20 = var19.subtract(var1);
            double var21 = var20.dot(var9);
            if (var21 < -0.5) {
               return;
            }

            Direction var23 = findBestFace(var0, var12, var14, var16, var2);
            if (var23 != null) {
               Vec3 var24 = new Vec3(var23.getStepX(), var23.getStepY(), var23.getStepZ());
               Vec3 var25 = var19.add(var24.scale(0.5));
               Vec3 var26 = var25.subtract(var1).normalize();
               if (var26.dot(var9) < -0.3) {
                  return;
               }

               BulletHoleConfig var27 = BulletHoleConfig.get();
               float var28 = 0.1F + RNG.nextFloat() * 0.15F;
               Vec3 var29 = new Vec3(var25.x + var24.x * 0.01, var25.y + var24.y * 0.01, var25.z + var24.z * 0.01);
               boolean var30 = false;

               for (Vec3 var32 : var6) {
                  if (var29.distanceTo(var32) < var27.shrapnelMinSpacing) {
                     var30 = true;
                     break;
                  }
               }

               if (!var30) {
                  var6.add(var29);
                  addShrapnelDecal(var29.x, var29.y, var29.z, var23, var28);
               }
            }

            return;
         }
      }
   }

   private static Direction findBestFace(Level var0, double var1, double var3, double var5, Vec3 var7) {
      double var9 = -1.0;
      Direction var11 = null;

      for (Direction var15 : Direction.values()) {
         BlockPos var8 = BlockPos.containing(var1 + var15.getStepX() * 0.5, var3 + var15.getStepY() * 0.5, var5 + var15.getStepZ() * 0.5);
         double var16;
         if (!var0.getBlockState(var8).isAir() && (var16 = -var7.dot(new Vec3(var15.getStepX(), var15.getStepY(), var15.getStepZ()))) > var9) {
            var9 = var16;
            var11 = var15;
         }
      }

      if (var11 == null) {
         for (Direction var22 : Direction.values()) {
            BlockPos var18 = BlockPos.containing(var1 + var22.getStepX() * 0.5, var3 + var22.getStepY() * 0.5, var5 + var22.getStepZ() * 0.5);
            if (!var0.getBlockState(var18).isAir()) {
               return var22;
            }
         }
      }

      return var11;
   }

   private static float getGunDamage(String var0) {
      if (var0 != null && !var0.isEmpty()) {
         Float var1 = DAMAGE_CACHE.get(var0);
         if (var1 != null) {
            return var1;
         } else {
            try {
               ResourceLocation var2 = ResourceLocation.tryParse(var0);
               if (var2 != null) {
                  Optional var3 = TimelessAPI.getCommonGunIndex(var2);
                  if (var3.isPresent()) {
                     float var4 = ((CommonGunIndex)var3.get()).getBulletData().getDamageAmount();
                     DAMAGE_CACHE.put(var0, var4);
                     return var4;
                  }
               }
            } catch (Throwable var5) {
            }

            return 20.0F;
         }
      } else {
         return 20.0F;
      }
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         BulletHoleConfig var1 = BulletHoleConfig.get();
         List var2 = decals;
         synchronized (var2) {
            Iterator var4 = decals.iterator();
            ClientLevel var5 = Minecraft.getInstance().level;
            boolean var6 = var5 != null && var0.phase == Phase.END && ++sweepTick % 10 == 0;

            while (var4.hasNext()) {
               BulletHoleDecals.DecalEntry var7 = (BulletHoleDecals.DecalEntry)var4.next();
               var7.age++;
               if (var6 && var7.block != null && var5.isLoaded(var7.block) && !surfaceHolds(var5, var7.block, new Vec3(var7.x, var7.y, var7.z))) {
                  var4.remove();
               } else if (var7.age > var1.lifetimeTicks) {
                  var4.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderWorld(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft var2 = Minecraft.getInstance();
         if (var2.level != null) {
            BulletHoleConfig var3 = BulletHoleConfig.get();
            Vec3 var4 = var2.gameRenderer.getMainCamera().getPosition();
            double var5 = (double)var3.renderDistance * var3.renderDistance;
            ArrayList var1 = VISIBLE;
            var1.clear();
            List var7 = decals;
            synchronized (var7) {
               if (decals.isEmpty()) {
                  return;
               }

               for (BulletHoleDecals.DecalEntry var10 : decals) {
                  if (var4.distanceToSqr(var10.x, var10.y, var10.z) <= var5) {
                     var1.add(var10);
                  }
               }
            }

            if (!var1.isEmpty()) {
               ((List<BulletHoleDecals.DecalEntry>)var1).sort(Comparator.comparingDouble(var1x -> {
                  double var2x = var1x.x - var4.x;
                  double var4x = var1x.y - var4.y;
                  double var6 = var1x.z - var4.z;
                  return -(var2x * var2x + var4x * var4x + var6 * var6);
               }));
               PoseStack var8 = var0.getPoseStack();
               BufferSource var14 = var2.renderBuffers().bufferSource();

               for (BulletHoleDecals.DecalEntry var11 : (List<BulletHoleDecals.DecalEntry>)var1) {
                  if (!(var4.distanceToSqr(var11.x, var11.y, var11.z) > (double)var3.renderDistance * var3.renderDistance)) {
                     float var12 = 1.0F;
                     if (var11.age > var3.lifetimeTicks - var3.fadeoutTicks) {
                        var12 = 1.0F - (float)(var11.age - (var3.lifetimeTicks - var3.fadeoutTicks)) / var3.fadeoutTicks;
                     }

                     if (!(var12 <= 0.0F)) {
                        renderDecal(var8, var14, var4, var2.level, var11, var12);
                     }
                  }
               }

               var14.endBatch();
            }
         }
      }
   }

   private static void renderDecal(PoseStack var0, BufferSource var1, Vec3 var2, Level var3, BulletHoleDecals.DecalEntry var4, float var5) {
      var0.pushPose();
      var0.translate(var4.x - var2.x, var4.y - var2.y, var4.z - var2.z);
      BulletHoleConfig var6 = BulletHoleConfig.get();
      float var7 = Math.max(var6.depthBump, Math.min(var6.depthBump * 3.0F, var6.depthBump * (float)Math.sqrt(var4.scale)));
      var0.translate(var4.face.getStepX() * var7, var4.face.getStepY() * var7, var4.face.getStepZ() * var7);
      switch (var4.face) {
         case DOWN:
            var0.mulPose(com.mojang.math.Axis.XP.rotationDegrees(90.0F));
            break;
         case UP:
            var0.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90.0F));
            break;
         case SOUTH:
            var0.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F));
            break;
         case WEST:
            var0.mulPose(com.mojang.math.Axis.YP.rotationDegrees(-90.0F));
            break;
         case EAST:
            var0.mulPose(com.mojang.math.Axis.YP.rotationDegrees(90.0F));
      }

      var0.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(var4.rotation));
      var0.scale(var4.scale, var4.scale, var4.scale);
      BlockPos var8 = BlockPos.containing(var4.x + var4.face.getStepX() * 0.1, var4.y + var4.face.getStepY() * 0.1, var4.z + var4.face.getStepZ() * 0.1);
      int var9 = LevelRenderer.getLightColor(var3, var8);
      int var10 = (int)(var5 * 255.0F);
      VertexConsumer var11 = var1.getBuffer(RenderType.entityTranslucent(var4.texture));
      Matrix4f var12 = var0.last().pose();
      Matrix3f var13 = var0.last().normal();
      var11.vertex(var12, -0.5F, 0.5F, 0.0F)
         .color(var4.tintR, var4.tintG, var4.tintB, var10)
         .uv(0.0F, 0.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var9)
         .normal(var13, 0.0F, 0.0F, 1.0F)
         .endVertex();
      var11.vertex(var12, -0.5F, -0.5F, 0.0F)
         .color(var4.tintR, var4.tintG, var4.tintB, var10)
         .uv(0.0F, 1.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var9)
         .normal(var13, 0.0F, 0.0F, 1.0F)
         .endVertex();
      var11.vertex(var12, 0.5F, -0.5F, 0.0F)
         .color(var4.tintR, var4.tintG, var4.tintB, var10)
         .uv(1.0F, 1.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var9)
         .normal(var13, 0.0F, 0.0F, 1.0F)
         .endVertex();
      var11.vertex(var12, 0.5F, 0.5F, 0.0F)
         .color(var4.tintR, var4.tintG, var4.tintB, var10)
         .uv(1.0F, 0.0F)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var9)
         .normal(var13, 0.0F, 0.0F, 1.0F)
         .endVertex();
      var0.popPose();
   }

   private static float computeScale(float var0, BulletHoleConfig var1) {
      float var2 = var1.baseScale + var0 * var1.scaleDamageMultiplier;
      float var3 = (RNG.nextFloat() - 0.5F) * 0.08F;
      return Math.max(0.15F, Math.min(var2 + var3, 2.0F));
   }

   static {
      for (int var0 = 0; var0 < TEXTURES.length; var0++) {
         TEXTURES[var0] = new ResourceLocation("flpv", "textures/bullet_hole/bullet_hole_" + (var0 + 1) + ".png");
      }

      enabled = true;
      DAMAGE_CACHE = new HashMap<>();
      VISIBLE = new ArrayList<>();
   }

   private static class DecalEntry {
      final BlockPos block;
      final double x;
      final double y;
      final double z;
      final Direction face;
      final ResourceLocation texture;
      final float scale;
      final float rotation;
      final int tintR;
      final int tintG;
      final int tintB;
      int age;

      DecalEntry(double var1, double var3, double var5, Direction var7, float var8, int var9, int var10, int var11, BulletHoleConfig var12, BlockPos var13) {
         this.block = var13;
         this.x = var1 + (BulletHoleDecals.RNG.nextFloat() - 0.5F) * var12.positionJitter;
         this.y = var3 + (BulletHoleDecals.RNG.nextFloat() - 0.5F) * var12.positionJitter;
         this.z = var5 + (BulletHoleDecals.RNG.nextFloat() - 0.5F) * var12.positionJitter;
         this.face = var7;
         this.texture = BulletHoleDecals.TEXTURES[BulletHoleDecals.RNG.nextInt(BulletHoleDecals.TEXTURES.length)];
         this.scale = var8;
         this.rotation = BulletHoleDecals.RNG.nextFloat() * 360.0F;
         this.tintR = var9;
         this.tintG = var10;
         this.tintB = var11;
         this.age = 0;
      }
   }

   private record ProjectileHit(Vec3 pos, Direction face, BlockPos blockPos) {
   }
}
