package com.flpv.weed.client;

import com.flpv.client.kpk.app.AppsClient;
import com.flpv.weed.WeedPotBlock;
import com.flpv.weed.WeedWateringCanItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class WeedWaterGame extends WeedPotGame {
   private static final float SCALE = 0.8F;
   private static final float PIVOT_Y = 3.5F;
   private static final Vector3f ROSE = new Vector3f(0.0F, 0.4F, 0.4625F);
   private static final Vector3f SPOUT = new Vector3f(0.0F, 0.7071F, 0.7071F);
   private static final float GRAVITY = 6.0F;
   private static final float MAX_TILT = 60.0F;
   private static final float FLOWS_FROM = 28.0F;
   private static final float HOVER = 0.85F;
   private static final float AIM_REACH = 0.32F;
   private static final float USE_PER_S = 0.13F;
   private static final float DROPS_PER_SPOT = 40.0F;
   private static final int SPOTS = 3;
   private static final int MARK = -854537;
   private static final int FILL = -263216144;
   private static final int WET = -12899552;
   private static final int WET_EDGE = -11913430;
   private static final int DROP = -933584666;
   private static final float MARK_Y = 7.85F;
   private static final float RING_R = 1.15F;
   private static final float RING_W = 0.22F;
   private static final List<WeedWaterGame.Drop> DROPS = new ArrayList<>();
   private final float[][] spots = new float[3][4];
   private final List<long[]> marks = new ArrayList<>();
   private float tilt;
   private float left = 1.0F;
   private float emitDebt;
   private Vec3 can;
   private Matrix4f place;
   private long lastDrip;

   private WeedWaterGame(BlockPos var1, boolean var2) {
      super("Полив", var1);
      int var3 = 0;

      for (int var4 = 0; var3 < 3 && var4 < 200; var4++) {
         float var5 = RANDOM.nextInt(6) - 2.5F;
         float var6 = RANDOM.nextInt(6) - 2.5F;
         if (!var2 || !(Math.abs(var5) < 1.5F) || !(Math.abs(var6) < 1.5F)) {
            boolean var7 = false;

            for (int var8 = 0; var8 < var3; var8++) {
               var7 |= Mth.length(this.spots[var8][0] - var5, this.spots[var8][1] - var6) < 2.5;
            }

            if (!var7) {
               this.spots[var3][0] = var5;
               this.spots[var3][1] = var6;
               var3++;
            }
         }
      }
   }

   public static void receive(FriendlyByteBuf var0) {
      BlockPos var1 = var0.readBlockPos();
      Minecraft var2 = Minecraft.getInstance();
      BlockState var3 = var2.level == null ? null : var2.level.getBlockState(var1);
      boolean var4 = var3 != null
         && var3.getBlock() instanceof WeedPotBlock
         && ((Boolean)var3.getValue(WeedPotBlock.PLANTED) || (Integer)var3.getValue(WeedPotBlock.STAGE) > 0);
      start(new WeedWaterGame(var1, var4));
   }

   @Override
   protected boolean ready(LocalPlayer var1) {
      return WeedWateringCanItem.full(var1.getMainHandItem());
   }

   @Override
   protected void sendCancel() {
      this.send(false, false);
   }

   @Override
   protected void sendDone() {
      this.send(this.watered() == 3, true);
   }

   private void send(boolean var1, boolean var2) {
      AppsClient.send("weed", 19, var3 -> {
         var3.writeBoolean(var1);
         var3.writeBlockPos(this.pos);
         var3.writeBoolean(var2);
      });
   }

   @Override
   protected void cleanup() {
      WeedItemRenderer.waterDrop = 0.0F;
   }

   static void clear() {
      DROPS.clear();
   }

   static boolean idle() {
      return DROPS.isEmpty();
   }

   private int watered() {
      int var1 = 0;

      for (float[] var5 : this.spots) {
         if (var5[2] >= 1.0F) {
            var1++;
         }
      }

      return var1;
   }

   @Override
   protected void step(LocalPlayer var1, float var2) {
      Vec3 var3 = this.hover(var1, 0.46875, 0.32F);
      Vec3 var4 = var3.subtract(this.landing(var1));
      this.can = this.can != null && !(this.intro() < 1.0F) ? this.can.lerp(var4, Math.min(1.0F, var2 * 10.0F)) : var4;
      boolean var5 = this.holding && this.intro() >= 1.0F && this.doneAt == 0L && this.left > 0.0F;
      this.tilt = Mth.clamp(this.tilt + (var5 ? 70.0F : -120.0F) * var2, 0.0F, 60.0F);
      this.place = this.place(var1, this.can, this.tilt);
      float var6 = this.left > 0.0F ? Mth.clamp((this.tilt - 28.0F) / 22.0F, 0.0F, 1.0F) : 0.0F;
      if (var6 > 0.0F) {
         this.left = Math.max(0.0F, this.left - var6 * 0.13F * var2);
         Vector3f var7 = this.place.transformPosition(new Vector3f(ROSE));
         Vector3f var8 = this.place.transformDirection(new Vector3f(SPOUT)).normalize();

         for (this.emitDebt += 70.0F * var6 * var2; this.emitDebt >= 1.0F; this.emitDebt--) {
            Vec3 var9 = new Vec3(var8.x, var8.y, var8.z)
               .scale(0.45 + 0.45 * var6)
               .add((RANDOM.nextFloat() - 0.5F) * 0.05F, (RANDOM.nextFloat() - 0.5F) * 0.03F, (RANDOM.nextFloat() - 0.5F) * 0.05F);
            DROPS.add(new WeedWaterGame.Drop(new Vec3(var7.x, var7.y, var7.z), var9));
         }
      }

      if (this.doneAt == 0L && (this.watered() == 3 || this.left == 0.0F && DROPS.isEmpty())) {
         this.doneAt = System.currentTimeMillis();
      }
   }

   private Vec3 landing(LocalPlayer var1) {
      Matrix4f var2 = this.place(var1, Vec3.ZERO, 60.0F);
      Vector3f var3 = var2.transformPosition(new Vector3f(ROSE));
      Vector3f var4 = var2.transformDirection(new Vector3f(SPOUT)).normalize();
      float var5 = 0.9F;
      float var6 = -var4.y * var5;
      float var7 = var3.y + 0.38125002F;
      float var8 = (-var6 + (float)Math.sqrt(var6 * var6 + 12.0F * var7)) / 6.0F;
      return new Vec3(var3.x + var4.x * var5 * var8, -0.38125002F, var3.z + var4.z * var5 * var8);
   }

   private Matrix4f place(LocalPlayer var1, Vec3 var2, float var3) {
      Vec3[] var4 = basis(var1);
      Vector3f var5 = var4[1].toVector3f();
      Vector3f var6 = var4[0].scale(-1.0).toVector3f();
      Vector3f var7 = new Vector3f(0.0F, 1.0F, 0.0F);
      return new Matrix4f()
         .translate((float)var2.x, (float)var2.y + 0.175F, (float)var2.z)
         .rotate(new Quaternionf().setFromNormalized(new Matrix3f(var5.negate(new Vector3f()), var7, var6)))
         .rotateX((float)Math.toRadians(var3))
         .translate(0.0F, -0.175F, 0.0F)
         .scale(0.8F);
   }

   static void stepDrops(float var0) {
      if (!DROPS.isEmpty()) {
         Minecraft var1 = Minecraft.getInstance();
         WeedWaterGame var2 = active instanceof WeedWaterGame var3 ? var3 : null;
         DROPS.removeIf(var3x -> {
            var3x.v = var3x.v.add(0.0, -6.0F * var0, 0.0);
            var3x.p = var3x.p.add(var3x.v.scale(var0));
            if (var2 == null) {
               if (var1.level.getBlockState(BlockPos.containing(var3x.p)).isAir()) {
                  return false;
               } else {
                  splash(var3x.p);
                  return true;
               }
            } else {
               double var4 = (var3x.p.x - var2.pos.getX() - 0.5) * 16.0;
               double var6 = (var3x.p.z - var2.pos.getZ() - 0.5) * 16.0;
               double var8 = (var3x.p.y - var2.pos.getY()) * 16.0;
               double var10 = Math.max(Math.abs(var4), Math.abs(var6));
               if (var10 < 4.0 && var8 <= 7.5) {
                  var2.soak((float)var4, (float)var6);
                  if (RANDOM.nextFloat() < 0.15F) {
                     splash(var3x.p);
                  }

                  return true;
               } else if ((!(var10 >= 4.0) || !(var10 < 5.5) || !(var8 <= 9.0)) && !(var8 <= 0.0)) {
                  return var8 < -8.0;
               } else {
                  splash(var3x.p);
                  return true;
               }
            }
         });
      }
   }

   private static void splash(Vec3 var0) {
      double var10003 = var0.y + 0.02;
      Minecraft.getInstance().level.addParticle(ParticleTypes.SPLASH, var0.x, var10003, var0.z, 0.0, 0.0, 0.0);
   }

   private void soak(float var1, float var2) {
      long var3 = System.currentTimeMillis();
      long var5 = Mth.floor(var1);
      long var7 = Mth.floor(var2);
      this.marks.removeIf(var6 -> var3 - var6[2] > 3000L || var6[0] == var5 && var6[1] == var7);
      this.marks.add(new long[]{var5, var7, var3});

      for (float[] var12 : this.spots) {
         if (!(var12[2] >= 1.0F) && !(Mth.length(var12[0] - var1, var12[1] - var2) > 1.7F)) {
            var12[2] = Math.min(1.0F, var12[2] + 0.025F);
            if (var12[2] >= 1.0F) {
               var12[3] = (float)(var3 - this.openedAt) / 1000.0F;
            }

            if (var12[2] >= 1.0F) {
               Minecraft.getInstance()
                  .level
                  .playLocalSound(
                     this.pos.getX() + 0.5,
                     this.pos.getY() + 0.5,
                     this.pos.getZ() + 0.5,
                     SoundEvents.GENERIC_SPLASH,
                     SoundSource.BLOCKS,
                     0.25F,
                     1.6F,
                     false
                  );
            }
         }
      }

      if (var3 - this.lastDrip > 110L) {
         this.lastDrip = var3;
         Minecraft.getInstance()
            .level
            .playLocalSound(
               this.pos.getX() + 0.5,
               this.pos.getY() + 0.5,
               this.pos.getZ() + 0.5,
               SoundEvents.POINTED_DRIPSTONE_DRIP_WATER,
               SoundSource.BLOCKS,
               0.5F,
               0.8F + RANDOM.nextFloat() * 0.5F,
               false
            );
      }
   }

   @Override
   protected void draw(PoseStack var1, MultiBufferSource var2, LocalPlayer var3) {
      this.drawSpots(var1, var2);
      this.drawCan(var1, var2, var3);
   }

   private void drawSpots(PoseStack var1, MultiBufferSource var2) {
      int var3 = LevelRenderer.getLightColor(Minecraft.getInstance().level, this.pos.above());
      float var4 = this.pos.getX() + 0.5F;
      float var5 = this.pos.getZ() + 0.5F;
      float var6 = this.pos.getY() + 0.47F;
      float var7 = this.pos.getY() + 0.490625F;
      float var8 = (float)(System.currentTimeMillis() - this.openedAt) / 1000.0F;
      VertexConsumer var9 = var2.getBuffer(RenderType.entitySolid(WHITE));

      for (float[] var13 : this.spots) {
         if (!(var13[2] < 1.0F)) {
            rect(var9, var1, var4, var5, var6, var13[0], var13[1], 1.5F, 0.5F, -12899552, var3);
            rect(var9, var1, var4, var5, var6, var13[0], var13[1], 0.5F, 1.5F, -12899552, var3);
            rect(var9, var1, var4, var5, var6 - 4.0E-4F, var13[0], var13[1], 1.0F, 1.0F, -11913430, var3);
         }
      }

      VertexConsumer var17 = var2.getBuffer(RenderType.entityTranslucent(WHITE));
      long var18 = System.currentTimeMillis();

      for (long[] var14 : this.marks) {
         int var15 = Mth.clamp(Math.round(170.0F * (1.0F - (float)(var18 - var14[2]) / 3000.0F)), 0, 255);
         rect(var17, var1, var4, var5, var6 + 4.0E-4F, (float)var14[0] + 0.5F, (float)var14[1] + 0.5F, 0.5F, 0.5F, var15 << 24 | 3877664, var3);
      }

      for (int var20 = 0; var20 < 3; var20++) {
         float[] var21 = this.spots[var20];
         if (var21[2] >= 1.0F) {
            float var22 = var8 - var21[3];
            if (!(var22 > 0.5F)) {
               int var16 = Math.round(220.0F * (1.0F - var22 / 0.5F));
               ring(var17, var1, var4 + var21[0] / 16.0F, var5 + var21[1] / 16.0F, var7, 1.15F + var22 * 1.6F, 0.22F, 1.0F, var16 << 24 | 5219312, 0);
            }
         } else {
            float var23 = 0.5F + 0.5F * Mth.sin(var8 * 3.2F + var20 * 2.1F);
            int var24 = Math.round(90.0F + 80.0F * var23) << 24 | 15922679;
            ring(var17, var1, var4 + var21[0] / 16.0F, var5 + var21[1] / 16.0F, var7, 1.15F, 0.22F, var21[2], -263216144, var24);
            ring(var17, var1, var4 + var21[0] / 16.0F, var5 + var21[1] / 16.0F, var7, 0.12F, 0.24F, 1.0F, var24, var24);
         }
      }
   }

   private static void ring(VertexConsumer var0, PoseStack var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8, int var9) {
      Matrix4f var10 = var1.last().pose();
      Matrix3f var11 = var1.last().normal();
      byte var12 = 24;
      int var13 = Math.round(var7 * var12);
      float var14 = (var5 - var6 / 2.0F) / 16.0F;
      float var15 = (var5 + var6 / 2.0F) / 16.0F;

      for (int var16 = 0; var16 < var12; var16++) {
         int var17 = var16 < var13 ? var8 : var9;
         if (var17 >>> 24 != 0) {
            float var18 = (float) (-Math.PI / 2) + var16 * (float) (Math.PI * 2) / var12;
            float var19 = var18 + (float) (Math.PI * 2) / var12;
            float var20 = Mth.cos(var18);
            float var21 = Mth.sin(var18);
            float var22 = Mth.cos(var19);
            float var23 = Mth.sin(var19);
            vertex(var0, var10, var11, var2 + var20 * var14, var4, var3 + var21 * var14, 0.0F, 0.0F, var17, 15728880, 0.0F, 1.0F, 0.0F);
            vertex(var0, var10, var11, var2 + var22 * var14, var4, var3 + var23 * var14, 0.0F, 1.0F, var17, 15728880, 0.0F, 1.0F, 0.0F);
            vertex(var0, var10, var11, var2 + var22 * var15, var4, var3 + var23 * var15, 1.0F, 1.0F, var17, 15728880, 0.0F, 1.0F, 0.0F);
            vertex(var0, var10, var11, var2 + var20 * var15, var4, var3 + var21 * var15, 1.0F, 0.0F, var17, 15728880, 0.0F, 1.0F, 0.0F);
         }
      }
   }

   private static void rect(
      VertexConsumer var0, PoseStack var1, float var2, float var3, float var4, float var5, float var6, float var7, float var8, int var9, int var10
   ) {
      flat(
         var0,
         var1,
         var2 + (var5 - var7) / 16.0F,
         var3 + (var6 - var8) / 16.0F,
         var2 + (var5 + var7) / 16.0F,
         var3 + (var6 + var8) / 16.0F,
         var4,
         0.0F,
         0.0F,
         1.0F,
         1.0F,
         var9,
         var10
      );
   }

   private void drawCan(PoseStack var1, MultiBufferSource var2, LocalPlayer var3) {
      if (this.place != null) {
         ItemStack var4 = var3.getMainHandItem();
         if (var4.getItem() instanceof WeedWateringCanItem) {
            var1.pushPose();
            var1.mulPoseMatrix(this.place);
            WeedItemRenderer.waterDrop = (1.0F - this.left) * 4.5F;
            int var5 = LevelRenderer.getLightColor(var3.level(), BlockPos.containing(this.can));
            Minecraft.getInstance()
               .getItemRenderer()
               .renderStatic(var3, var4, ItemDisplayContext.NONE, false, var1, var2, var3.level(), var5, OverlayTexture.NO_OVERLAY, var3.getId());
            if (var2 instanceof BufferSource var6) {
               var6.endBatch();
            }

            this.cleanup();
            var1.popPose();
         }
      }
   }

   static void drawDrops(PoseStack var0, MultiBufferSource var1) {
      if (!DROPS.isEmpty()) {
         Minecraft var2 = Minecraft.getInstance();
         VertexConsumer var3 = var1.getBuffer(RenderType.entityTranslucent(WHITE));

         for (WeedWaterGame.Drop var5 : DROPS) {
            int var6 = LevelRenderer.getLightColor(var2.level, BlockPos.containing(var5.p));
            cube(var3, var0, (float)var5.p.x, (float)var5.p.y, (float)var5.p.z, 0.011F, 0.0F, 0.0F, 1.0F, 1.0F, -933584666, var6);
         }
      }
   }

   private static final class Drop {
      Vec3 p;
      Vec3 v;

      Drop(Vec3 var1, Vec3 var2) {
         this.p = var1;
         this.v = var2;
      }
   }
}
