package com.flpv.weed.client;

import com.flpv.client.kpk.app.AppsClient;
import com.flpv.item.FLPVItems;
import com.flpv.weed.WeedGeoBlockEntity;
import com.flpv.weed.WeedPrunerItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class WeedCutGame extends WeedPotGame {
   private static final float[][] BUDS = new float[][]{
      {2.95F, 11.85F, 0.0F},
      {0.0F, 14.85F, -2.95F},
      {-2.95F, 17.85F, 0.0F},
      {0.0F, 20.85F, 2.95F},
      {2.65F, 23.85F, 0.0F},
      {0.0F, 26.85F, -2.55F},
      {-2.35F, 29.85F, 0.0F},
      {0.0F, 31.85F, 2.35F},
      {0.0F, 35.0F, 0.0F}
   };
   private static final float[][] LEAVES = new float[][]{
      {-0.72F, 11.63F, -1.98F},
      {-0.74F, 13.69F, 1.78F},
      {1.59F, 15.73F, -0.74F},
      {-1.51F, 17.76F, -0.48F},
      {0.71F, 19.78F, 1.23F},
      {0.27F, 21.79F, -1.23F},
      {-0.91F, 23.79F, 0.64F},
      {0.96F, 25.78F, 0.13F},
      {-0.53F, 27.76F, -0.63F}
   };
   private static final float LEAF_REACH = 2.3F;
   private static final float[] REACH = new float[]{1.8F, 1.8F, 1.8F, 1.8F, 1.8F, 1.8F, 1.8F, 1.8F, 2.6F};
   private static final float SCALE = 0.6F;
   private static final float JAWS_Y = 12.5F;
   private static final float GRIP_Y = 3.0F;
   private static final long CLOSE_MS = 80L;
   private static final long HOLD_MS = 60L;
   private static final long OPEN_MS = 200L;
   private static final float GRAVITY = 5.0F;
   private static final float BUD_SCALE = 0.5F;
   private static final float LIFT_DOWN = -0.75F;
   private static final float LIFT_UP = 0.85F;
   private int mask;
   private float spin;
   private boolean turning;
   private double turnX;
   private double turnY;
   private float lift;
   private Vec3 jaws;
   private Vec3 rayFrom;
   private Vec3 rayDir;
   private int hovered = -1;
   private long snipAt;
   private final List<WeedCutGame.Fall> falls = new ArrayList<>();

   private WeedCutGame(BlockPos var1, int var2) {
      super("Срезка", var1);
      this.mask = var2;
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      BlockPos var2 = var1.readBlockPos();
      int var3 = var1.readVarInt();
      if (var0 == 12) {
         start(new WeedCutGame(var2, var3));
      } else if (active instanceof WeedCutGame var4 && var4.pos.equals(var2)) {
         var4.mask = var3;
         if (Integer.bitCount(var3) >= 9 && var4.doneAt == 0L) {
            var4.doneAt = System.currentTimeMillis();
         }
      }
   }

   public static float spin(BlockPos var0) {
      return active instanceof WeedCutGame var1 && var1.pos.equals(var0) ? var1.spin : 0.0F;
   }

   @Override
   protected boolean ready(LocalPlayer var1) {
      return var1.getMainHandItem().getItem() instanceof WeedPrunerItem;
   }

   @Override
   protected void sendCancel() {
      AppsClient.send("weed", 16, var0 -> {});
   }

   @Override
   protected void sendDone() {
      this.sendCancel();
   }

   @Override
   protected void cleanup() {
      WeedItemRenderer.jawClose = 0.0F;
   }

   @Override
   protected Vec3 target() {
      return new Vec3(this.pos.getX() + 0.5, this.pos.getY() + 1.35 + this.lift, this.pos.getZ() + 0.5);
   }

   @Override
   protected double viewHalf() {
      return 0.95;
   }

   private boolean tobacco() {
      return Minecraft.getInstance().level != null && Minecraft.getInstance().level.getBlockEntity(this.pos) instanceof WeedGeoBlockEntity var1 && var1.tobacco();
   }

   private Vec3 bud(int var1) {
      float[] var2 = (this.tobacco() ? LEAVES : BUDS)[var1];
      Vector3f var3 = new Vector3f(-var2[0] / 16.0F, var2[1] / 16.0F, var2[2] / 16.0F).rotateY((float)Math.toRadians(this.spin));
      return new Vec3(this.pos.getX() + 0.5 + var3.x, this.pos.getY() + var3.y, this.pos.getZ() + 0.5 + var3.z);
   }

   @Override
   protected void step(LocalPlayer var1, float var2) {
      Camera var3 = Minecraft.getInstance().gameRenderer.getMainCamera();
      Vector3f var4 = var3.getLookVector();
      Vector3f var5 = var3.getUpVector();
      Vector3f var6 = var3.getLeftVector();
      double var7 = this.mouseX / Math.max(1, this.width) * 2.0 - 1.0;
      double var9 = 1.0 - this.mouseY / Math.max(1, this.height) * 2.0;
      double var11 = Math.tan(Math.toRadians(fov) / 2.0);
      double var13 = (double)Math.max(1, this.width) / Math.max(1, this.height);
      Vec3 var15 = new Vec3(var4.x(), var4.y(), var4.z())
         .add(new Vec3(var6.x(), var6.y(), var6.z()).scale(-var7 * var11 * var13))
         .add(new Vec3(var5.x(), var5.y(), var5.z()).scale(var9 * var11))
         .normalize();
      this.rayFrom = var3.getPosition();
      this.rayDir = var15;
      this.hovered = -1;
      boolean var16 = this.tobacco();
      double var17 = Double.MAX_VALUE;

      for (int var19 = 0; var19 < BUDS.length && this.doneAt == 0L; var19++) {
         if ((this.mask & 1 << var19) == 0) {
            Vec3 var20 = this.bud(var19).subtract(this.rayFrom);
            double var21 = var20.dot(var15);
            double var23 = var20.subtract(var15.scale(var21)).length();
            if (var21 > 0.0 && var23 <= (var16 ? 2.3F : REACH[var19]) / 16.0 && var21 < var17) {
               this.hovered = var19;
               var17 = var21;
            }
         }
      }

      Vec3 var30 = new Vec3(var4.x(), var4.y(), var4.z());
      double var31 = this.target().subtract(this.rayFrom).dot(var30) / Math.max(0.05, var15.dot(var30)) - 0.15;
      Vec3 var22 = this.hovered >= 0 ? this.rayFrom.add(var15.scale(var17 - 0.03)) : this.rayFrom.add(var15.scale(var31));
      if (this.intro() < 1.0F) {
         var22 = var1.getEyePosition().add(var30.scale(0.6)).add(0.0, -0.5, 0.0).lerp(var22, this.intro());
      }

      this.jaws = this.jaws == null ? var22 : this.jaws.lerp(var22, Math.min(1.0F, var2 * 18.0F));
      long var32 = System.currentTimeMillis() - this.snipAt;
      float var25 = var32 < 80L ? (float)var32 / 80.0F : (var32 < 140L ? 1.0F : Math.max(0.0F, 1.0F - (float)(var32 - 80L - 60L) / 200.0F));
      WeedItemRenderer.jawClose = var25;
      long var26 = System.currentTimeMillis();
      this.falls.removeIf(var2x -> var26 - var2x.born > 900L);

      for (WeedCutGame.Fall var29 : this.falls) {
         if (!(var29.p.y <= this.pos.getY() + 0.46875F)) {
            var29.v = var29.v.add(0.0, -5.0F * var2, 0.0);
            var29.p = var29.p.add(var29.v.scale(var2));
         }
      }
   }

   @Override
   public boolean mouseClicked(double var1, double var3, int var5) {
      if (var5 == 1) {
         this.turning = true;
         this.turnX = var1;
         this.turnY = var3;
         return true;
      } else if (var5 == 0 && !(this.intro() < 1.0F) && this.doneAt <= 0L && System.currentTimeMillis() - this.snipAt >= 240L) {
         this.snipAt = System.currentTimeMillis();
         int var6 = this.hovered;
         if (var6 < 0) {
            Minecraft.getInstance()
               .level
               .playLocalSound(this.jaws.x, this.jaws.y, this.jaws.z, SoundEvents.SHEEP_SHEAR, SoundSource.PLAYERS, 0.25F, 1.8F, false);
            return true;
         } else {
            AppsClient.send("weed", 15, var2 -> {
               var2.writeBlockPos(this.pos);
               var2.writeVarInt(var6);
            });
            Vec3 var7 = this.bud(var6);
            this.falls.add(new WeedCutGame.Fall(var7, new Vec3((RANDOM.nextFloat() - 0.5F) * 0.3F, 0.25, (RANDOM.nextFloat() - 0.5F) * 0.3F)));

            for (int var8 = 0; var8 < 4; var8++) {
               Minecraft.getInstance()
                  .level
                  .addParticle(
                     new BlockParticleOption(ParticleTypes.BLOCK, Blocks.AZALEA_LEAVES.defaultBlockState()),
                     var7.x,
                     var7.y,
                     var7.z,
                     (RANDOM.nextFloat() - 0.5F) * 0.1F,
                     0.05,
                     (RANDOM.nextFloat() - 0.5F) * 0.1F
                  );
            }

            return true;
         }
      } else {
         return true;
      }
   }

   @Override
   public boolean mouseReleased(double var1, double var3, int var5) {
      if (var5 == 1) {
         this.turning = false;
      }

      return super.mouseReleased(var1, var3, var5);
   }

   @Override
   public void mouseMoved(double var1, double var3) {
      if (this.turning) {
         this.spin = this.spin + (float)(var1 - this.turnX) * 0.8F;
         this.lift = Mth.clamp(this.lift + (float)(this.turnY - var3) * 0.006F, -0.75F, 0.85F);
         this.turnX = var1;
         this.turnY = var3;
      } else {
         super.mouseMoved(var1, var3);
      }
   }

   public boolean mouseScrolled(double var1, double var3, double var5) {
      this.lift = Mth.clamp(this.lift + (float)var5 * 0.12F, -0.75F, 0.85F);
      return true;
   }

   @Override
   public boolean mouseDragged(double var1, double var3, int var5, double var6, double var8) {
      this.mouseMoved(var1, var3);
      return true;
   }

   @Override
   protected void draw(PoseStack var1, MultiBufferSource var2, LocalPlayer var3) {
      this.drawFalls(var1, var2, var3);
      this.drawPruner(var1, var2, var3);
   }

   private void drawFalls(PoseStack var1, MultiBufferSource var2, LocalPlayer var3) {
      if (!this.falls.isEmpty()) {
         boolean var4 = this.tobacco();
         ItemStack var5 = new ItemStack(var4 ? (ItemLike)FLPVItems.TOBACCO_LEAF.get() : (ItemLike)FLPVItems.WEED_BUD.get());
         int var6 = LevelRenderer.getLightColor(var3.level(), this.pos.above());

         for (WeedCutGame.Fall var8 : this.falls) {
            float var9 = (float)(System.currentTimeMillis() - var8.born) / 1000.0F;
            var1.pushPose();
            var1.translate(var8.p.x, var8.p.y, var8.p.z);
            var1.mulPose(Axis.XP.rotationDegrees(var8.turnX * var9));
            var1.mulPose(Axis.ZP.rotationDegrees(var8.turnZ * var9));
            var1.scale(0.5F, 0.5F, 0.5F);
            if (!var4) {
               var1.translate(0.0F, -0.1125F, 0.0F);
            }

            Minecraft.getInstance()
               .getItemRenderer()
               .renderStatic(var3, var5, ItemDisplayContext.NONE, false, var1, var2, var3.level(), var6, OverlayTexture.NO_OVERLAY, 0);
            var1.popPose();
         }
      }
   }

   private void drawPruner(PoseStack var1, MultiBufferSource var2, LocalPlayer var3) {
      ItemStack var4 = var3.getMainHandItem();
      if (this.jaws != null && this.rayDir != null && var4.getItem() instanceof WeedPrunerItem) {
         Camera var5 = Minecraft.getInstance().gameRenderer.getMainCamera();
         Vector3f var6 = var5.getLookVector();
         Vector3f var7 = var5.getUpVector();
         Vector3f var8 = var5.getLeftVector();
         float var9 = var3.getMainArm() == HumanoidArm.RIGHT ? 1.0F : -1.0F;
         Vector3f var10 = new Vector3f(var6).mul(0.8F).add(new Vector3f(var7).mul(0.35F)).add(new Vector3f(var8).mul(0.35F * var9)).normalize();
         Vector3f var11 = new Vector3f(var8).negate();
         var11.sub(new Vector3f(var10).mul(var11.dot(var10))).normalize();
         Vector3f var12 = new Vector3f(var11).cross(var10);
         var1.pushPose();
         var1.translate(this.jaws.x, this.jaws.y, this.jaws.z);
         var1.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(var11, var10, var12)));
         var1.translate(0.0F, -0.46875003F, 0.0F);
         var1.scale(0.6F, 0.6F, 0.6F);
         int var13 = LevelRenderer.getLightColor(var3.level(), BlockPos.containing(this.jaws));
         Minecraft.getInstance()
            .getItemRenderer()
            .renderStatic(var3, var4, ItemDisplayContext.NONE, false, var1, var2, var3.level(), var13, OverlayTexture.NO_OVERLAY, var3.getId());
         if (var2 instanceof BufferSource var14) {
            var14.endBatch();
         }

         var1.popPose();
         Vec3 var17 = new Vec3(var10.x, var10.y, var10.z);
         Vec3 var15 = this.jaws.subtract(var17.scale(0.35625002F));
         Vec3 var16 = new Vec3(-var8.x() * var9, -var8.y() * var9, -var8.z() * var9)
            .scale(0.5)
            .add(new Vec3(var7.x(), var7.y(), var7.z()).scale(-0.55))
            .add(new Vec3(var6.x(), var6.y(), var6.z()).scale(-0.65));
         arm(var1, var2, var3, var15, var16, 0.6F, 2.2F);
      }
   }

   private static final class Fall {
      Vec3 p;
      Vec3 v;
      final float turnX = (WeedPotGame.RANDOM.nextFloat() - 0.5F) * 720.0F;
      final float turnZ = (WeedPotGame.RANDOM.nextFloat() - 0.5F) * 720.0F;
      final long born = System.currentTimeMillis();

      Fall(Vec3 var1, Vec3 var2) {
         this.p = var1;
         this.v = var2;
      }
   }
}
