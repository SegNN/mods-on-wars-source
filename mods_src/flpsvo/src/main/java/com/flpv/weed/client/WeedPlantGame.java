package com.flpv.weed.client;

import com.flpv.client.kpk.app.AppsClient;
import com.flpv.item.FLPVItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;

public class WeedPlantGame extends WeedPotGame {
   private static final float FIST_OVER = 0.2F;
   private static final float FIST_REACH = 0.2125F;
   private static final float HOLE_CATCH = 1.3F;
   private static final float TAKE = 2.2F;
   private static final float ARM_THICK = 0.6F;
   private static final float ARM_LONG = 2.2F;
   private static final float GRAVITY = 6.0F;
   private static final float SOIL_TOP = 0.46875F;
   private static final int SEED = -6518182;
   private static final int SEED_TOBACCO = -9745869;
   private static final int HOLE = -14806002;
   private static final int HEAPS = 3;
   private static final float[][] MOUND = new float[][]{
      {-1.5F, 0.0F, -1.0F, 1.5F, 0.25F, 1.0F, 38.0F, 61.0F},
      {-1.0F, 0.0F, -1.5F, 1.0F, 0.25F, -1.0F, 44.0F, 60.0F},
      {-1.0F, 0.0F, 1.0F, 1.0F, 0.25F, 1.5F, 40.0F, 71.0F},
      {-1.0F, 0.25F, -0.5F, 0.5F, 0.5F, 1.0F, 46.0F, 66.0F}
   };
   private static final float[][] HEAP_LUMP = new float[][]{
      {-1.0F, 0.0F, -0.75F, 1.0F, 0.35F, 0.75F, 38.0F, 61.0F},
      {-0.75F, 0.0F, -1.0F, 0.75F, 0.35F, -0.75F, 44.0F, 60.0F},
      {-0.75F, 0.0F, 0.75F, 0.75F, 0.35F, 1.0F, 40.0F, 71.0F},
      {-0.5F, 0.35F, -0.25F, 0.5F, 0.6F, 0.5F, 46.0F, 66.0F}
   };
   private final float holeX;
   private final float holeZ;
   private final WeedPlantGame.Piece seed;
   private final List<WeedPlantGame.Piece> heaps = new ArrayList<>();
   private boolean seedIn;
   private int covered;
   private float fx;
   private float fz;
   private float fy = 0.66875F;
   private float gx;
   private float gz;
   private WeedPlantGame.Piece hovered;
   private Vec3 fist;
   private final boolean tobacco;

   private WeedPlantGame(BlockPos var1, boolean var2) {
      super("Посадка", var1);
      this.tobacco = var2;
      this.holeX = RANDOM.nextInt(4) - 1.5F;
      this.holeZ = RANDOM.nextInt(4) - 1.5F;
      this.seed = new WeedPlantGame.Piece(true, 0.0F, 0.0F);
      this.seed.held = true;
      float var3 = RANDOM.nextFloat() * (float) (Math.PI * 2);

      for (int var4 = 0; var4 < 3; var4++) {
         float var5 = var3 + var4 * (float) (Math.PI * 2) / 3.0F;
         this.heaps
            .add(
               new WeedPlantGame.Piece(
                  false, Mth.clamp(this.holeX + Mth.cos(var5) * 2.6F, -3.0F, 3.0F), Mth.clamp(this.holeZ + Mth.sin(var5) * 2.6F, -3.0F, 3.0F)
               )
            );
      }
   }

   public static void receive(FriendlyByteBuf var0) {
      start(new WeedPlantGame(var0.readBlockPos(), var0.isReadable() && var0.readBoolean()));
   }

   @Override
   protected boolean ready(LocalPlayer var1) {
      Item var2 = this.tobacco ? (Item)FLPVItems.TOBACCO_SEED.get() : (Item)FLPVItems.WEED_SEED.get();
      return var1.getMainHandItem().is(var2) || var1.getOffhandItem().is(var2) || var1.getAbilities().instabuild;
   }

   @Override
   protected void sendCancel() {
      AppsClient.send("weed", 11, var0 -> {});
   }

   @Override
   protected void sendDone() {
      AppsClient.send("weed", 10, var1 -> var1.writeBlockPos(this.pos));
   }

   @Override
   protected void step(LocalPlayer var1, float var2) {
      Vec3 var3 = this.hover(var1, 0.66875F, 0.2125F);
      this.fist = this.fist != null && !(this.intro() < 1.0F) ? this.fist.lerp(var3, Math.min(1.0F, var2 * 14.0F)) : var3;
      this.fx = (float)(this.fist.x - this.pos.getX() - 0.5) * 16.0F;
      this.fz = (float)(this.fist.z - this.pos.getZ() - 0.5) * 16.0F;
      this.fy = (float)(this.fist.y - this.pos.getY());
      Vec3 var4 = var1.getEyePosition();
      double var5 = (this.pos.getY() + 0.46875F - var4.y) / (this.fist.y - var4.y);
      Vec3 var7 = var5 > 0.0 ? var4.add(this.fist.subtract(var4).scale(var5)) : this.fist;
      this.gx = (float)(var7.x - this.pos.getX() - 0.5) * 16.0F;
      this.gz = (float)(var7.z - this.pos.getZ() - 0.5) * 16.0F;
      this.fall(this.seed, var2);

      for (WeedPlantGame.Piece var9 : this.heaps) {
         this.fall(var9, var2);
      }

      this.hovered = !this.seed.held && !this.heaps.stream().anyMatch(var0 -> var0.held) && this.doneAt <= 0L ? this.candidate() : null;
   }

   private static void lump(VertexConsumer var0, PoseStack var1, float var2, float var3, float var4, float[][] var5, int var6) {
      for (float[] var10 : var5) {
         float var11 = var10[6] / 256.0F;
         float var12 = var10[7] / 256.0F;
         float var13 = (var10[3] - var10[0]) * 2.0F / 256.0F;
         float var14 = (var10[5] - var10[2]) * 2.0F / 256.0F;
         box(
            var0,
            var1,
            var2 + var10[0] / 16.0F,
            var3 + var10[1] / 16.0F,
            var4 + var10[2] / 16.0F,
            var2 + var10[3] / 16.0F,
            var3 + var10[4] / 16.0F,
            var4 + var10[5] / 16.0F,
            var11,
            var12,
            var11 + var13,
            var12 + var14,
            -1,
            var6
         );
      }
   }

   private void fall(WeedPlantGame.Piece var1, float var2) {
      if (!var1.used) {
         if (var1.held) {
            var1.x = this.fx;
            var1.z = this.fz;
            var1.y = this.fy - 0.07F;
         } else if (var1.falling) {
            var1.vy -= 6.0F * var2;
            var1.y = var1.y + var1.vy * var2;
            if (!(var1.y > 0.46875F)) {
               var1.y = 0.46875F;
               var1.vy = 0.0F;
               var1.falling = false;
               boolean var3 = Mth.length(var1.x - this.holeX, var1.z - this.holeZ) <= 1.3F;
               if (var1.seed) {
                  if (var3) {
                     this.seedIn = true;
                     var1.x = this.holeX;
                     var1.z = this.holeZ;
                     var1.y = 0.44375F;
                     this.sound(SoundEvents.CROP_PLANTED, 0.7F, 1.3F);
                  } else {
                     this.sound(SoundEvents.ROOTED_DIRT_STEP, 0.3F, 1.6F);
                  }
               } else if (var3 && this.seedIn) {
                  var1.used = true;
                  this.covered++;
                  this.sound(SoundEvents.ROOTED_DIRT_PLACE, 0.6F, 1.1F);
                  if (this.covered >= 3) {
                     this.doneAt = System.currentTimeMillis();
                  }
               } else {
                  this.sound(SoundEvents.ROOTED_DIRT_STEP, 0.4F, 1.0F);
               }
            }
         }
      }
   }

   private void sound(SoundEvent var1, float var2, float var3) {
      Minecraft.getInstance()
         .level
         .playLocalSound(
            this.pos.getX() + 0.5,
            this.pos.getY() + 0.5,
            this.pos.getZ() + 0.5,
            var1,
            SoundSource.BLOCKS,
            var2,
            var3 + (RANDOM.nextFloat() - 0.5F) * 0.15F,
            false
         );
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 == 0 && !(this.intro() < 1.0F) && this.doneAt <= 0L) {
         WeedPlantGame.Piece var6 = this.seed.held ? this.seed : this.heaps.stream().filter(var0 -> var0.held).findFirst().orElse(null);
         if (var6 != null) {
            var6.held = false;
            var6.falling = true;
            var6.vy = 0.0F;
            return true;
         } else {
            WeedPlantGame.Piece var7 = this.candidate();
            if (var7 != null) {
               var7.held = true;
               this.sound(var7.seed ? SoundEvents.ROOTED_DIRT_HIT : SoundEvents.ROOTED_DIRT_BREAK, 0.4F, 1.3F);
            }

            return true;
         }
      } else {
         return true;
      }
   }

   private WeedPlantGame.Piece candidate() {
      WeedPlantGame.Piece var1 = null;
      float var2 = 2.2F;
      ArrayList<WeedPlantGame.Piece> var3 = new ArrayList<>(this.heaps);
      var3.add(this.seed);

      for (WeedPlantGame.Piece var5 : var3) {
         if (!var5.used && !var5.falling && !var5.held && (var5.seed ? !this.seedIn : this.seedIn)) {
            float var6 = (float)Math.min(Mth.length(var5.x - this.fx, var5.z - this.fz), Mth.length(var5.x - this.gx, var5.z - this.gz));
            if (var6 <= var2) {
               var1 = var5;
               var2 = var6;
            }
         }
      }

      return var1;
   }

   private float lift(WeedPlantGame.Piece var1) {
      return var1 == this.hovered ? (0.35F + 0.15F * Mth.sin((float)(System.currentTimeMillis() - this.openedAt) / 140.0F)) / 16.0F : 0.0F;
   }

   @Override
   protected void draw(PoseStack var1, MultiBufferSource var2, LocalPlayer var3) {
      int var4 = LevelRenderer.getLightColor(Minecraft.getInstance().level, this.pos.above());
      float var5 = this.pos.getX() + 0.5F;
      float var6 = this.pos.getZ() + 0.5F;
      float var7 = this.pos.getY();
      VertexConsumer var8 = var2.getBuffer(RenderType.entitySolid(WHITE));
      if (this.covered == 0) {
         flat(
            var8,
            var1,
            var5 + (this.holeX - 1.0F) / 16.0F,
            var6 + (this.holeZ - 1.0F) / 16.0F,
            var5 + (this.holeX + 1.0F) / 16.0F,
            var6 + (this.holeZ + 1.0F) / 16.0F,
            var7 + 0.46875F + 0.00125F,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            -14806002,
            var4
         );
      }

      if (!this.seed.used && (!this.seedIn || this.covered <= 0)) {
         cube(
            var8,
            var1,
            var5 + this.seed.x / 16.0F,
            var7 + this.seed.y + this.lift(this.seed) + 0.01875F,
            var6 + this.seed.z / 16.0F,
            (this.tobacco ? 0.26F : 0.35F) / 16.0F,
            0.0F,
            0.0F,
            1.0F,
            1.0F,
            this.tobacco ? -9745869 : -6518182,
            var4
         );
      }

      VertexConsumer var9 = var2.getBuffer(RenderType.entitySolid(POT_TEXTURE));

      for (WeedPlantGame.Piece var11 : this.heaps) {
         if (!var11.used) {
            lump(var9, var1, var5 + var11.x / 16.0F, var7 + var11.y + this.lift(var11), var6 + var11.z / 16.0F, HEAP_LUMP, var4);
         }
      }

      if (this.covered > 0) {
         lump(
            var9,
            var1,
            var5 + this.holeX / 16.0F,
            var7 + 0.46875F,
            var6 + this.holeZ / 16.0F,
            Arrays.copyOf(MOUND, Math.min(this.covered + 1, MOUND.length)),
            var4
         );
      }

      this.drawArm(var1, var2, var3);
   }

   private void drawArm(PoseStack var1, MultiBufferSource var2, LocalPlayer var3) {
      if (this.fist != null) {
         Vec3[] var4 = basis(var3);
         Vec3 var5 = var4[0].scale(var3.getMainArm() == HumanoidArm.RIGHT ? 1.0 : -1.0);
         arm(var1, var2, var3, this.fist.add(0.0, 0.06, 0.0), var5.scale(0.55).add(0.0, 0.5, 0.0).subtract(var4[1].scale(0.7)), 0.6F, 2.2F);
      }
   }

   private static final class Piece {
      final boolean seed;
      float x;
      float z;
      float y;
      float vy;
      boolean held;
      boolean falling;
      boolean used;

      Piece(boolean var1, float var2, float var3) {
         this.seed = var1;
         this.x = var2;
         this.z = var3;
         this.y = 0.46875F;
      }
   }
}
