package com.flpv.blood.client;

import com.flpv.blood.BloodWoundS2CPacket;
import com.flpv.breach.BallisticBlockConfig;
import com.flpv.breach.ClientBloodHitFxHandler;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class BloodWoundsClient {
   private static final ResourceLocation ATLAS = new ResourceLocation("flpv", "textures/breach/blood_cruor_atlas.png");
   static final int BLEED_TICKS = 200;
   static final int LIFE_TICKS = 600;
   static final int FADE_TICKS = 200;
   private static final int RING = 48;
   private static final int PER_BODY = 6;
   private static final int DROPS_PER_TICK = 32;
   private static final int PULSE_TICKS = 14;
   private static final double EMIT_RANGE_SQR = 2304.0;
   private static final double DRAW_RANGE_SQR = 1600.0;
   private static final int CELL_STREAK = 5;
   private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.5F, 0.02F, 0.015F), 1.0F);
   private static final BloodWoundsClient.Wound[] WOUNDS = new BloodWoundsClient.Wound[48];
   private static int next;
   private static int live;
   private static double wx;
   private static double wy;
   private static double wz;

   private BloodWoundsClient() {
   }

   public static void add(BloodWoundS2CPacket var0) {
      if ((Boolean)BallisticBlockConfig.BLOOD_EFFECTS_ENABLED.get()) {
         Minecraft var1 = Minecraft.getInstance();
         ClientLevel var2 = var1.level;
         if (var2 != null && var2.getEntity(var0.entityId()) instanceof LivingEntity var3) {
            if (!(var3.distanceToSqr(var1.gameRenderer.getMainCamera().getPosition()) > 2304.0)) {
               int var11 = var0.face() & 7;
               if (var11 <= 5) {
                  BloodWoundsClient.Wound var5 = null;
                  int var6 = 0;

                  for (BloodWoundsClient.Wound var10 : WOUNDS) {
                     if (var10.age >= 0 && var10.entityId == var0.entityId()) {
                        var6++;
                        if (var5 == null || var10.age > var5.age) {
                           var5 = var10;
                        }
                     }
                  }

                  if (var6 < 6) {
                     var5 = WOUNDS[next];
                     next = (next + 1) % 48;
                  }

                  if (var5.age < 0) {
                     live++;
                  }

                  RandomSource var12 = var2.random;
                  var5.entityId = var0.entityId();
                  var5.lx = var0.x();
                  var5.ly = var0.y();
                  var5.lz = var0.z();
                  var5.face = var11;
                  var5.strength = Mth.clamp((var0.strength() & 255) / 255.0F, 0.2F, 1.0F);
                  var5.head = var0.head();
                  var5.age = 0;
                  var5.cell = var12.nextInt(3);
                  var5.phase = var12.nextInt(14);
                  var5.light = var1.getEntityRenderDispatcher().getPackedLightCoords(var3, 1.0F);
                  ClientBloodHitFxHandler.forgetWound(var0.entityId());
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && live != 0) {
         Minecraft var1 = Minecraft.getInstance();
         ClientLevel var2 = var1.level;
         if (var2 == null) {
            clear();
         } else if (!var1.isPaused()) {
            Vec3 var3 = var1.gameRenderer.getMainCamera().getPosition();
            RandomSource var4 = var2.random;
            int var5 = 32;

            for (BloodWoundsClient.Wound var9 : WOUNDS) {
               if (var9.age >= 0) {
                  Entity var10 = var2.getEntity(var9.entityId);
                  if (++var9.age < 600 && var10 instanceof LivingEntity var11 && !var10.isRemoved()) {
                     if ((var9.age & 3) == 0) {
                        var9.light = var1.getEntityRenderDispatcher().getPackedLightCoords(var11, 1.0F);
                     }

                     if (var9.age < 200 && var5 > 0 && !var11.isInvisible()) {
                        toWorld(var11.yBodyRot, var9.lx, var9.ly, var9.lz);
                        double var12 = var11.getX() + wx;
                        double var14 = var11.getY() + wy;
                        double var16 = var11.getZ() + wz;
                        if (!(var3.distanceToSqr(var12, var14, var16) > 2304.0)) {
                           int var18 = var9.face >> 1;
                           double var19 = (var9.face & 1) == 1 ? 1.0 : -1.0;
                           toWorld(var11.yBodyRot, var18 == 0 ? var19 : 0.0, var18 == 1 ? var19 : 0.0, var18 == 2 ? var19 : 0.0);
                           double var21 = wx;
                           double var23 = wy;
                           double var25 = wz;
                           double var27 = (var11.getX() - var11.xo) * 0.8;
                           double var29 = Math.min(0.0, var11.getY() - var11.yo) * 0.5;
                           double var31 = (var11.getZ() - var11.zo) * 0.8;
                           float var33 = var9.age / 200.0F;
                           float var34 = var9.strength * (1.0F - 0.65F * var33);
                           double var35 = var12 + var21 * 0.03;
                           double var37 = var14 + var23 * 0.03;
                           double var39 = var16 + var25 * 0.03;
                           if (var4.nextFloat() < 0.15F + 0.55F * var34) {
                              var5--;
                              drop(
                                 var2,
                                 var35,
                                 var37,
                                 var39,
                                 var21 * 0.012 + var27 + (var4.nextDouble() - 0.5) * 0.01,
                                 -0.01 - var4.nextDouble() * 0.02 + var29,
                                 var25 * 0.012 + var31 + (var4.nextDouble() - 0.5) * 0.01,
                                 0.016 + var4.nextDouble() * 0.014 * (0.6 + var34)
                              );
                           }

                           if ((var9.age + var9.phase) % 14 == 0 && var34 > 0.22F) {
                              int var41 = Math.min(var5, 2 + Math.round(4.0F * var34));
                              double var42 = 0.05 + 0.1 * var34;

                              for (int var44 = 0; var44 < var41; var44++) {
                                 double var45 = var42 * (0.6 + var4.nextDouble() * 0.6);
                                 drop(
                                    var2,
                                    var35,
                                    var37,
                                    var39,
                                    var21 * var45 + var27 + (var4.nextDouble() - 0.5) * 0.03,
                                    var23 * var45 + 0.02 + var4.nextDouble() * 0.025 + var29,
                                    var25 * var45 + var31 + (var4.nextDouble() - 0.5) * 0.03,
                                    0.018 + var4.nextDouble() * 0.016
                                 );
                              }

                              var5 -= var41;
                           }
                        }
                     }
                  } else {
                     var9.age = -1;
                     live--;
                  }
               }
            }
         }
      }
   }

   private static void drop(ClientLevel var0, double var1, double var3, double var5, double var7, double var9, double var11, double var13) {
      if (!ClientBloodHitFxHandler.bleed(var1, var3, var5, var7, var9, var11, var13)) {
         var0.addParticle(DUST, var1, var3, var5, var7, var9, var11);
      }
   }

   @SubscribeEvent
   public static void onRender(RenderLevelStageEvent var0) {
      if (var0.getStage() == Stage.AFTER_ENTITIES && live != 0) {
         Minecraft var1 = Minecraft.getInstance();
         ClientLevel var2 = var1.level;
         if (var2 != null && (Boolean)BallisticBlockConfig.BLOOD_EFFECTS_ENABLED.get()) {
            Vec3 var3 = var0.getCamera().getPosition();
            float var4 = var0.getPartialTick();
            Matrix4f var5 = var0.getPoseStack().last().pose();
            Matrix3f var6 = var0.getPoseStack().last().normal();
            Entity var7 = var1.getCameraEntity();
            boolean var8 = var1.options.getCameraType().isFirstPerson();
            BufferSource var9 = var1.renderBuffers().bufferSource();
            RenderType var10 = RenderType.entityCutoutNoCullZOffset(ATLAS);
            VertexConsumer var11 = null;

            for (BloodWoundsClient.Wound var15 : WOUNDS) {
               if (var15.age >= 0 && var2.getEntity(var15.entityId) instanceof LivingEntity var16 && !var16.isInvisible() && (var16 != var7 || !var8)) {
                  double var69 = Mth.lerp(var4, var16.xo, var16.getX());
                  double var19 = Mth.lerp(var4, var16.yo, var16.getY());
                  double var21 = Mth.lerp(var4, var16.zo, var16.getZ());
                  if (!(var3.distanceToSqr(var69, var19, var21) > 1600.0)) {
                     float var23 = Mth.rotLerp(var4, var16.yBodyRotO, var16.yBodyRot);
                     float var24 = var15.age + var4;
                     float var25 = var24 < 400.0F ? 1.0F : Math.max(0.0F, (600.0F - var24) / 200.0F);
                     if (!(var25 <= 0.02F)) {
                        double var26 = Math.sqrt(var25);
                        int var28 = var15.face >> 1;
                        double var29 = (var15.face & 1) == 1 ? 1.0 : -1.0;
                        double var31 = var28 == 0 ? var29 : 0.0;
                        double var33 = var28 == 1 ? var29 : 0.0;
                        double var35 = var28 == 2 ? var29 : 0.0;
                        toWorld(var23, var15.lx + var31 * 0.012, var15.ly + var33 * 0.012, var15.lz + var35 * 0.012);
                        double var37 = var69 + wx - var3.x;
                        double var39 = var19 + wy - var3.y;
                        double var41 = var21 + wz - var3.z;
                        toWorld(var23, var31, var33, var35);
                        float var43 = (float)wx;
                        float var44 = (float)wy;
                        float var45 = (float)wz;
                        toWorld(var23, var28 == 0 ? 0.0 : 1.0, 0.0, var28 == 0 ? 1.0 : 0.0);
                        double var46 = wx;
                        double var48 = wz;
                        double var50;
                        double var52;
                        double var54;
                        if (var28 == 1) {
                           toWorld(var23, 0.0, 0.0, 1.0);
                           var50 = wx;
                           var52 = 0.0;
                           var54 = wz;
                        } else {
                           var50 = 0.0;
                           var52 = 1.0;
                           var54 = 0.0;
                        }

                        float var56 = Math.min(1.0F, var24 / 40.0F);
                        double var57 = (0.035 + 0.035 * var15.strength) * (0.75 + 0.35 * var56) * (var15.head ? 0.85 : 1.0) * var26;
                        float var59 = Math.min(1.0F, var24 / 600.0F);
                        float var60 = Mth.lerp(var59, 0.66F, 0.34F);
                        float var61 = 0.018F;
                        float var62 = 0.014F;
                        if (var11 == null) {
                           var11 = var9.getBuffer(var10);
                        }

                        quad(
                           var11,
                           var5,
                           var6,
                           var37,
                           var39,
                           var41,
                           var46 * var57,
                           0.0,
                           var48 * var57,
                           var50 * var57,
                           var52 * var57,
                           var54 * var57,
                           var60,
                           var61,
                           var62,
                           var15.light,
                           var43,
                           var44,
                           var45,
                           var15.cell
                        );
                        if (var28 != 1) {
                           double var63 = Math.min(1.0F, var24 / 200.0F) * (0.08 + 0.16 * var15.strength) * (var15.head ? 0.5 : 1.0) * var26;
                           if (var63 > 0.02) {
                              double var65 = var63 * 0.5;
                              double var67 = var57 * 0.45;
                              quad(
                                 var11,
                                 var5,
                                 var6,
                                 var37,
                                 var39 - var65 - var57 * 0.3,
                                 var41,
                                 var46 * var67,
                                 0.0,
                                 var48 * var67,
                                 0.0,
                                 var65,
                                 0.0,
                                 var60,
                                 var61,
                                 var62,
                                 var15.light,
                                 var43,
                                 var44,
                                 var45,
                                 5
                              );
                           }
                        }
                     }
                  }
               }
            }

            if (var11 != null) {
               var9.endBatch(var10);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      clear();
   }

   public static int testCount() {
      return live;
   }

   public static void clear() {
      for (BloodWoundsClient.Wound var3 : WOUNDS) {
         var3.age = -1;
      }

      live = 0;
      next = 0;
   }

   private static void toWorld(float var0, double var1, double var3, double var5) {
      double var7 = var0 * (float) (Math.PI / 180.0);
      double var9 = Math.cos(var7);
      double var11 = Math.sin(var7);
      wx = var1 * var9 - var5 * var11;
      wy = var3;
      wz = var1 * var11 + var5 * var9;
   }

   private static void quad(
      VertexConsumer var0,
      Matrix4f var1,
      Matrix3f var2,
      double var3,
      double var5,
      double var7,
      double var9,
      double var11,
      double var13,
      double var15,
      double var17,
      double var19,
      float var21,
      float var22,
      float var23,
      int var24,
      float var25,
      float var26,
      float var27,
      int var28
   ) {
      float var29 = var28 % 4 * 0.25F + 0.004F;
      float var30 = var29 + 0.242F;
      float var31 = var28 / 4 * 0.5F + 0.008F;
      float var32 = var31 + 0.484F;
      vertex(var0, var1, var2, var3 - var9 - var15, var5 - var11 - var17, var7 - var13 - var19, var21, var22, var23, var24, var29, var32, var25, var26, var27);
      vertex(var0, var1, var2, var3 + var9 - var15, var5 + var11 - var17, var7 + var13 - var19, var21, var22, var23, var24, var30, var32, var25, var26, var27);
      vertex(var0, var1, var2, var3 + var9 + var15, var5 + var11 + var17, var7 + var13 + var19, var21, var22, var23, var24, var30, var31, var25, var26, var27);
      vertex(var0, var1, var2, var3 - var9 + var15, var5 - var11 + var17, var7 - var13 + var19, var21, var22, var23, var24, var29, var31, var25, var26, var27);
   }

   private static void vertex(
      VertexConsumer var0,
      Matrix4f var1,
      Matrix3f var2,
      double var3,
      double var5,
      double var7,
      float var9,
      float var10,
      float var11,
      int var12,
      float var13,
      float var14,
      float var15,
      float var16,
      float var17
   ) {
      var0.vertex(var1, (float)var3, (float)var5, (float)var7)
         .color(var9, var10, var11, 1.0F)
         .uv(var13, var14)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var12)
         .normal(var2, var15, var16, var17)
         .endVertex();
   }

   static {
      for (int var0 = 0; var0 < 48; var0++) {
         WOUNDS[var0] = new BloodWoundsClient.Wound();
      }
   }

   private static final class Wound {
      int entityId;
      float lx;
      float ly;
      float lz;
      int face;
      float strength;
      boolean head;
      int age = -1;
      int cell;
      int phase;
      int light;
   }
}
