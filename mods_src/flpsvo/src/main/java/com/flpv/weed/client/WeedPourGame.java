package com.flpv.weed.client;

import com.flpv.client.kpk.app.AppsClient;
import com.flpv.weed.WeedBucketItem;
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
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class WeedPourGame extends WeedPotGame {
   private static final float SCALE = 0.85F;
   private static final float PIVOT_Y = 3.5F;
   private static final float GRAVITY = 7.0F;
   private static final float[] SOIL_FROM = new float[]{2.0F, 4.5F};
   private static final float[] SOIL_TO = new float[]{4.5F, 7.5F};
   private static final List<WeedPourGame.Clump> CLUMPS = new ArrayList<>();
   private final int soil;
   private float tilt;
   private float left = 1.0F;
   private float inPot;
   private float spilt;
   private float fold;
   private Vec3 bucket;
   private long lastThud;

   private WeedPourGame(BlockPos var1, int var2) {
      super("Земля", var1);
      this.soil = Mth.clamp(var2, 0, 1);
   }

   public static void receive(FriendlyByteBuf var0) {
      BlockPos var1 = var0.readBlockPos();
      int var2 = var0.readVarInt();
      start(new WeedPourGame(var1, var2));
      LocalPlayer var3 = Minecraft.getInstance().player;
      if (var3 != null) {
         var3.playSound(SoundEvents.ARMOR_EQUIP_CHAIN, 0.5F, 1.4F);
      }
   }

   @Override
   protected boolean ready(LocalPlayer var1) {
      return WeedBucketItem.full(var1.getMainHandItem());
   }

   @Override
   protected void sendCancel() {
      AppsClient.send("weed", 18, var0 -> {});
   }

   @Override
   protected void sendDone() {
      int var1 = Math.round(this.inPot * 100.0F);
      AppsClient.send("weed", 17, var2 -> {
         var2.writeBlockPos(this.pos);
         var2.writeVarInt(var1);
      });
   }

   @Override
   protected void cleanup() {
      WeedItemRenderer.handleFold = 0.0F;
      WeedItemRenderer.soilLeft = 1.0F;
   }

   static void clear() {
      CLUMPS.clear();
   }

   static boolean idle() {
      return CLUMPS.isEmpty();
   }

   @Override
   protected void step(LocalPlayer var1, float var2) {
      Vec3[] var3 = basis(var1);
      Vec3 var4 = var3[0];
      Vec3 var5 = var3[1];
      float var6 = (float)(System.currentTimeMillis() - this.openedAt) / 1000.0F;
      Vec3 var7 = this.hover(var1, 0.66);
      this.bucket = this.bucket != null && !(this.intro() < 1.0F) ? this.bucket.lerp(var7, Math.min(1.0F, var2 * 10.0F)) : var7;
      this.fold = (float) (-Math.PI / 2) * Mth.clamp((var6 - 0.15F) / 0.45F, 0.0F, 1.0F);
      boolean var8 = this.holding && this.intro() >= 1.0F && this.doneAt == 0L;
      this.tilt = Mth.clamp(this.tilt + (var8 ? 85.0F : -130.0F) * var2, 0.0F, 140.0F);
      if (this.left > 0.0F) {
         float var9 = 62.0F + 48.0F * (1.0F - this.left);
         float var10 = Mth.clamp((this.tilt - var9) / 40.0F, 0.0F, 1.0F);
         float var11 = Math.min(this.left, var10 * 0.5F * var2);
         if (var11 > 0.0F) {
            this.emit(var4, var5, var11, var10);
         }

         this.left -= var11;
         if (this.left < 0.004F) {
            this.left = 0.0F;
         }
      }
   }

   private Vec3[] lip(Vec3 var1) {
      double var2 = Math.toRadians(this.tilt);
      Vec3 var4 = var1.scale(-1.0);
      Vec3 var5 = new Vec3(0.0, 1.0, 0.0);
      Vec3 var6 = var4.scale(Math.sin(var2)).add(var5.scale(Math.cos(var2)));
      Vec3 var7 = var4.scale(Math.cos(var2)).subtract(var5.scale(Math.sin(var2)));
      Vec3 var8 = this.bucket.add(0.0, 0.18593750521540642, 0.0);
      return new Vec3[]{var8.add(var7.scale(0.2125F)).add(var6.scale(0.18593750521540642)), var6};
   }

   private void emit(Vec3 var1, Vec3 var2, float var3, float var4) {
      Vec3[] var5 = this.lip(var1);
      int var6 = Math.max(1, Math.round(var3 * 160.0F));
      float var7 = 0.05F + 0.55F * var4 * var4;

      for (int var8 = 0; var8 < var6; var8++) {
         Vec3 var9 = var5[0].add(var2.scale((RANDOM.nextFloat() - 0.5F) * 0.3F * 0.85F)).add(0.0, -0.02, 0.0);
         Vec3 var10 = var5[1]
            .scale(0.25 + 0.6 * var4)
            .add(var1.scale((RANDOM.nextFloat() - 0.5F) * var7))
            .add(var2.scale((RANDOM.nextFloat() - 0.5F) * var7));
         CLUMPS.add(new WeedPourGame.Clump(var9, var10, 0.025F + RANDOM.nextFloat() * 0.035F, var3 / var6));
      }
   }

   static void stepClumps(float var0) {
      Minecraft var1 = Minecraft.getInstance();
      WeedPourGame var2 = active instanceof WeedPourGame var3 ? var3 : null;
      long var29 = System.currentTimeMillis();
      CLUMPS.removeIf(var2x -> var2x.landed && var29 - var2x.landedAt > 4000L);

      for (WeedPourGame.Clump var6 : CLUMPS) {
         if (!var6.landed) {
            double var7 = var6.p.y;
            var6.v = var6.v.add(0.0, -7.0F * var0, 0.0);
            var6.p = var6.p.add(var6.v.scale(var0));
            if (var2 == null) {
               BlockPos var30 = BlockPos.containing(var6.p.x, var6.p.y - var6.size / 2.0, var6.p.z);
               if (!var1.level.getBlockState(var30).isAir()) {
                  var6.p = new Vec3(var6.p.x, var30.getY() + 1.0 + var6.size / 2.0, var6.p.z);
                  land(var6, var29);
               }
            } else {
               double var9 = (var6.p.x - var2.pos.getX() - 0.5) * 16.0;
               double var11 = (var6.p.z - var2.pos.getZ() - 0.5) * 16.0;
               double var13 = (var6.p.y - var2.pos.getY()) * 16.0;
               double var15 = (var7 - var2.pos.getY()) * 16.0;
               double var17 = var6.size * 8.0;
               double var19 = Math.max(Math.abs(var9), Math.abs(var11));
               boolean var21 = var19 < 4.0 + var17;
               if (!var6.out && var21 && var13 <= var2.soilY() * 16.0) {
                  var2.inPot = var2.inPot + var6.mass;
                  var6.landed = true;
                  var6.landedAt = var29 - 4000L;
                  if (RANDOM.nextFloat() < 0.25F) {
                     var1.level
                        .addParticle(
                           new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DIRT.defaultBlockState()),
                           var6.p.x,
                           var6.p.y + 0.02,
                           var6.p.z,
                           0.0,
                           0.0,
                           0.0
                        );
                  }

                  var2.thud(var6.p, false);
               } else if (!var6.out && !var21 && var19 < 5.5 + var17 && var15 > 9.0 && var13 <= 9.0) {
                  boolean var22 = var19 < 4.75;
                  double var23 = Math.abs(var9) >= Math.abs(var11) ? Math.signum(var9) : 0.0;
                  double var25 = Math.abs(var11) > Math.abs(var9) ? Math.signum(var11) : 0.0;
                  double var27 = var22 ? -0.45 : 0.6;
                  var6.p = new Vec3(var6.p.x, var2.pos.getY() + 0.5625 + 0.001, var6.p.z);
                  var6.v = new Vec3(var23 * var27, 0.15, var25 * var27);
                  if (!var22) {
                     var6.out = true;
                     var2.spilt = var2.spilt + var6.mass;
                  }
               } else if (var13 <= 0.0 && !var21) {
                  if (!var6.out) {
                     var6.out = true;
                     var2.spilt = var2.spilt + var6.mass;
                  }

                  var6.p = new Vec3(var6.p.x, var2.pos.getY() + var6.size / 2.0, var6.p.z);
                  land(var6, var29);
                  var2.thud(var6.p, true);
               }
            }
         }
      }

      if (var2 != null && var2.left == 0.0F && var2.doneAt == 0L && CLUMPS.stream().noneMatch(var0x -> !var0x.landed)) {
         var2.doneAt = var29;
      }
   }

   private static void land(WeedPourGame.Clump var0, long var1) {
      var0.landed = true;
      var0.landedAt = var1;
      var0.v = Vec3.ZERO;
   }

   private void thud(Vec3 var1, boolean var2) {
      long var3 = System.currentTimeMillis();
      if (var3 - this.lastThud >= 90L) {
         this.lastThud = var3;
         SoundEvent var10004 = var2 ? SoundEvents.GRAVEL_STEP : SoundEvents.ROOTED_DIRT_STEP;
         Minecraft.getInstance()
            .level
            .playLocalSound(var1.x, var1.y, var1.z, var10004, SoundSource.BLOCKS, 0.35F, 0.8F + RANDOM.nextFloat() * 0.3F, false);
      }
   }

   private double soilY() {
      return Mth.lerp(Math.min(1.0F, this.inPot), SOIL_FROM[this.soil], SOIL_TO[this.soil]) / 16.0;
   }

   @Override
   protected void draw(PoseStack var1, MultiBufferSource var2, LocalPlayer var3) {
      this.drawSoil(var1, var2);
      this.drawBucket(var1, var2, var3);
   }

   private void drawSoil(PoseStack var1, MultiBufferSource var2) {
      if (!(this.inPot <= 0.01F)) {
         int var3 = LevelRenderer.getLightColor(Minecraft.getInstance().level, this.pos);
         VertexConsumer var4 = var2.getBuffer(RenderType.entitySolid(POT_TEXTURE));
         float var5 = (float)(this.pos.getY() + this.soilY() + 0.004);
         float var6 = 0.24875F;
         float var7 = this.pos.getX() + 0.5F;
         float var8 = this.pos.getZ() + 0.5F;
         flat(var4, var1, var7 - var6, var8 - var6, var7 + var6, var8 + var6, var5, 0.140625F, 0.23046875F, 0.203125F, 0.29296875F, -1, var3);
      }
   }

   private void drawBucket(PoseStack var1, MultiBufferSource var2, LocalPlayer var3) {
      if (this.bucket != null) {
         ItemStack var4 = var3.getMainHandItem();
         if (var4.getItem() instanceof WeedBucketItem) {
            Vec3[] var5 = basis(var3);
            Vector3f var6 = var5[0].scale(-1.0).toVector3f();
            Vector3f var7 = new Vector3f(0.0F, 1.0F, 0.0F);
            Vector3f var8 = var5[1].toVector3f();
            var1.pushPose();
            var1.translate(this.bucket.x, this.bucket.y + 0.18593750521540642, this.bucket.z);
            var1.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(var6, var7, var8)));
            var1.mulPose(new Quaternionf().rotationZ((float)(-Math.toRadians(this.tilt))));
            var1.translate(0.0F, -0.18593751F, 0.0F);
            var1.scale(0.85F, 0.85F, 0.85F);
            WeedItemRenderer.handleFold = this.fold;
            WeedItemRenderer.soilLeft = this.left;
            int var9 = LevelRenderer.getLightColor(var3.level(), BlockPos.containing(this.bucket));
            Minecraft.getInstance()
               .getItemRenderer()
               .renderStatic(var3, var4, ItemDisplayContext.NONE, false, var1, var2, var3.level(), var9, OverlayTexture.NO_OVERLAY, var3.getId());
            if (var2 instanceof BufferSource var10) {
               var10.endBatch();
            }

            this.cleanup();
            var1.popPose();
         }
      }
   }

   static void drawClumps(PoseStack var0, MultiBufferSource var1) {
      if (!CLUMPS.isEmpty()) {
         Minecraft var2 = Minecraft.getInstance();
         VertexConsumer var3 = var1.getBuffer(RenderType.entitySolid(POT_TEXTURE));

         for (WeedPourGame.Clump var5 : CLUMPS) {
            if (!var5.landed || var5.out) {
               int var6 = LevelRenderer.getLightColor(var2.level, BlockPos.containing(var5.p));
               cube(
                  var3,
                  var0,
                  (float)var5.p.x,
                  (float)var5.p.y,
                  (float)var5.p.z,
                  var5.size / 2.0F,
                  0.16015625F,
                  0.25F,
                  0.171875F,
                  0.26171875F,
                  -1,
                  var6
               );
            }
         }
      }
   }

   private static final class Clump {
      Vec3 p;
      Vec3 v;
      final float size;
      final float mass;
      boolean out;
      boolean landed;
      long landedAt;

      Clump(Vec3 var1, Vec3 var2, float var3, float var4) {
         this.p = var1;
         this.v = var2;
         this.size = var3;
         this.mass = var4;
      }
   }
}
