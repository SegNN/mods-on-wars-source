package com.flpv.client.face;

import com.flpv.face.DrinkTimeline;
import com.flpv.item.EnergyDrinkItem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class DrinkAct {
   private static final float NEAR = 0.035F;
   final int id;
   EnergyDrinkItem.Kind kind;
   private final RandomSource random = RandomSource.create();
   private final float[] ready = new float[2];
   private final float[] mouth = new float[2];
   private final float[] other = new float[2];
   private final float[] hand = new float[2];
   private final float[] gone = new float[2];
   private final float[] press = new float[2];
   private final float[] tab = new float[2];
   private final float[] lean = new float[]{66.0F, 0.0F};
   private final float[] roll = new float[2];
   private final float[] pitch = new float[2];
   private float t = -1.0F;
   private float was = -1.0F;
   private Vector3f holeWas;

   DrinkAct(int var1, EnergyDrinkItem.Kind var2) {
      this.id = var1;
      this.kind = var2;
   }

   private boolean at(float var1) {
      return this.was < var1 && this.t >= var1;
   }

   private boolean in(float var1, float var2) {
      return this.t >= var1 && this.t < var2;
   }

   void frame(float var1, float var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (var3.level != null && var3.level.getEntity(this.id) instanceof Player var4) {
         this.was = this.t;
         this.t = DrinkClient.seconds(this.id, var2);
         if (this.t < this.was) {
            this.was = -1.0F;
         }

         boolean var10 = Smoking.isMine(this.id);
         if (this.at(0.82F)) {
            sound(var4, "drink_can_open", var10 ? 0.55F : 0.7F, 0.96F + 0.08F * this.random.nextFloat());
         }

         if (this.at(1.0F)) {
            this.pitch[1] = this.pitch[1] + 2.6F;
            this.roll[1]--;
            this.mist(var3, var4);
         }

         for (float var9 : DrinkTimeline.GULPS) {
            if (this.at(var9)) {
               sound(var4, "drink_gulp", var10 ? 0.16F : 0.2F, 0.94F + 0.12F * this.random.nextFloat());
               sound(var4, "drink_swallow", var10 ? 0.24F : 0.16F, 0.94F + 0.12F * this.random.nextFloat());
               this.lean[1] = this.lean[1] + 65.0F;
            }
         }

         if (this.at(4.78F)) {
            sound(var4, "drink_can_crush", var10 ? 0.2F : 0.26F, 0.95F + 0.1F * this.random.nextFloat());
            this.roll[1] = this.roll[1] + 2.2F;
         }

         Smoking.spring(this.ready, this.in(0.0F, 5.6F) ? 1.0F : 0.0F, var1, 8.5F);
         Smoking.spring(this.mouth, this.in(1.62F, 4.3F) ? 1.0F : 0.0F, var1, this.t < 4.3F ? 7.4F : 7.8F);
         Smoking.spring(this.other, this.in(0.18F, 1.32F) ? 1.0F : 0.0F, var1, 9.5F);
         Smoking.spring(this.hand, this.in(0.0F, 5.2200003F) ? 1.0F : 0.0F, var1, 8.5F);
         Smoking.spring(this.press, this.in(4.78F, 5.6F) ? 1.0F : 0.0F, var1, 26.0F);
         Smoking.spring(this.gone, this.in(5.2200003F, 5.6F) ? 1.0F : 0.0F, var1, this.t < 0.0F ? 9.0F : 15.0F);
         if (this.t < 0.0F) {
            this.press[0] = this.press[1] = 0.0F;
         }

         float var11 = !this.in(0.68F, 5.6F) ? 0.0F : (this.t < 1.0F ? 13.0F : (this.t < 1.22F ? 80.0F : 3.0F));
         LighterAct.swing(this.tab, var11, var1, this.t < 1.0F ? 14.0F : 26.0F, 0.62F);
         Smoking.spring(this.lean, this.in(1.62F, 4.3F) ? 74.0F + 42.0F * (1.0F - DrinkTimeline.left(this.t)) : 66.0F, var1, 9.0F);
         LighterAct.swing(this.roll, 0.0F, var1, 17.0F, 0.45F);
         LighterAct.swing(this.pitch, 0.0F, var1, 19.0F, 0.5F);
      }
   }

   private static void sound(Player var0, String var1, float var2, float var3) {
      var0.level().playLocalSound(var0.getX(), var0.getEyeY() - 0.2, var0.getZ(), Smoking.sound(var1), SoundSource.PLAYERS, var2, var3, false);
   }

   private void mist(Minecraft var1, Player var2) {
      float var3 = var1.getFrameTime();
      Vec3 var4 = Smoking.ownView(this.id)
         ? (this.holeWas == null ? null : SmokeHands.inWorld(new Vector3f(this.holeWas), var3))
         : (this.leads(var2) ? SmokeHands.out(var2, var3, this.place(var2, var3).point(CanModel.HOLE, 1.0F)) : null);
      if (var4 != null) {
         for (int var5 = 0; var5 < 4; var5++) {
            SmokeFx.puff(
               var1.level,
               var4,
               new Vec3((this.random.nextFloat() - 0.5) * 0.01, 0.01 + 0.006 * var5, (this.random.nextFloat() - 0.5) * 0.01),
               0.008F,
               0.05F,
               10 + 2 * var5,
               0.13F,
               0.86F,
               4.0E-4F,
               null
            );
         }
      }
   }

   boolean over() {
      return this.t < 0.0F && this.ready[0] < 0.003F && this.mouth[0] < 0.003F && this.hand[0] < 0.003F && this.other[0] < 0.003F && this.gone[0] < 0.003F;
   }

   boolean busy() {
      return this.t >= 0.0F;
   }

   float raise() {
      return Mth.clamp(this.mouth[0], 0.0F, 1.0F);
   }

   float nod() {
      return 1.5F * Mth.clamp(this.ready[0], 0.0F, 1.0F) * (1.0F - this.raise()) - 4.5F * this.raise() - 0.04F * (this.lean[0] - 74.0F) * this.raise();
   }

   private boolean open() {
      return this.t >= 1.0F;
   }

   void first(RenderHandEvent var1, LocalPlayer var2) {
      PoseStack var3 = var1.getPoseStack();
      MultiBufferSource var4 = var1.getMultiBufferSource();
      float var5 = var1.getPartialTick();
      float var6 = Smoking.left(var2) ? -1.0F : 1.0F;
      float var7 = this.raise();
      float var8 = Mth.clamp(this.ready[0], 0.0F, 1.0F);
      int var9 = var1.getPackedLight();
      var3.pushPose();
      Matrix4f var10 = var3.last().pose();
      Vector3f var11 = var10.getTranslation(new Vector3f()).mul(1.0F - var7);
      Quaternionf var12 = var10.getNormalizedRotation(new Quaternionf()).slerp(new Quaternionf(), var7);
      var3.last().pose().identity();
      var3.last().normal().identity();
      var3.translate(
         var11.x + 0.1F * var6 * this.gone[0],
         var11.y - 0.62F * this.gone[0] - (this.t < 0.0F ? 0.6F * var1.getEquipProgress() : 0.0F),
         var11.z + 0.06F * this.gone[0]
      );
      var3.mulPose(var12);
      float var13 = (var2.tickCount + var5) / 20.0F;
      float var14 = 1.0F - var7;
      DrinkPose.Can var15 = DrinkPose.near(var6, var8, var7, this.lean[0], this.roll[0], this.pitch[0], 0.035F);
      var15.at().add(var14 * 0.003F * Mth.sin(var13 * 1.1F), var14 * 0.005F * Mth.sin(var13 * 1.6F + 1.0F), 0.0F);
      var3.pushPose();
      var3.translate(var15.at().x, var15.at().y, var15.at().z);
      var3.mulPose(var15.turn());
      var3.scale(0.56F, 0.56F, 0.56F);
      CanModel.draw(var3, var4, var9, OverlayTexture.NO_OVERLAY, this.kind, this.tab[0], this.open(), this.press[0]);
      this.holeWas = var3.last().pose().transformPosition(new Vector3f(CanModel.HOLE).div(16.0F));
      var3.popPose();
      if (!var2.isInvisible()) {
         DrinkPose.Arm var16 = DrinkPose.hold(var15, var6, var7, 0.035F, "slim".equals(var2.getModelName()) ? 1.5F : 2.0F);
         SmokeHands.arm(var3, var4, var9, var2, var16.end(), var16.along(), var16.palm(), var6 < 0.0F, 0.035F);
         if (this.other[0] > 0.004F && var2.getOffhandItem().isEmpty()) {
            var16 = DrinkPose.other(var15, var6, this.other[0], this.tab[0], 0.035F);
            SmokeHands.arm(var3, var4, var9, var2, var16.end(), var16.along(), var16.palm(), var6 > 0.0F, 0.035F);
         }
      }

      var3.popPose();
   }

   boolean leads(Player var1) {
      return Smoking.ledHands && this.hand[0] > 0.004F && var1.getVehicle() == null && (var1.getPose() == Pose.STANDING || var1.getPose() == Pose.CROUCHING);
   }

   private DrinkPose.Can place(Player var1, float var2) {
      Vector3f var3 = new Vector3f();
      Quaternionf var4 = SmokeHands.headOn(var1, var2, var3);
      return DrinkPose.on(
         Smoking.left(var1) ? -1.0F : 1.0F,
         Mth.clamp(this.ready[0], 0.0F, 1.0F),
         this.raise(),
         Math.min(this.lean[0], 104.0F),
         this.roll[0],
         this.pitch[0],
         var4,
         var3,
         var1.isCrouching() ? 3.2F : 0.0F
      );
   }

   double[] lead(Player var1, float var2) {
      DrinkPose.Can var3 = this.place(var1, var2);
      float var4 = Smoking.left(var1) ? -1.0F : 1.0F;
      float var5 = var1.isCrouching() ? 1.6F : 0.0F;
      boolean var6 = this.other[0] > 0.004F && var1.getOffhandItem().isEmpty();
      double[] var7 = new double[var6 ? 16 : 8];
      Vector3f var8 = DrinkPose.palmOn(var3, var4);
      System.arraycopy(new double[]{var4 < 0.0F ? 1.0 : 0.0, var8.x, var8.y, var8.z, this.hand[0], -var4 * 3.4F, 7.0F + var5, 2.0}, 0, var7, 0, 8);
      if (var6) {
         var8 = DrinkPose.otherOn(var3, var4, this.tab[0]);
         System.arraycopy(new double[]{var4 < 0.0F ? 0.0 : 1.0, var8.x, var8.y, var8.z, this.other[0], var4 * 3.4F, 7.0F + var5, 2.0}, 0, var7, 8, 8);
      }

      return var7;
   }

   void third(PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5) {
      if (!(this.gone[0] > 0.6F) && (this.busy() || var4.getMainHandItem().getItem() instanceof EnergyDrinkItem)) {
         DrinkPose.Can var6 = this.place(var4, var5);
         var1.pushPose();
         var1.translate(var6.at().x / 16.0F, var6.at().y / 16.0F, var6.at().z / 16.0F);
         var1.mulPose(var6.turn());
         CanModel.draw(var1, var2, var3, OverlayTexture.NO_OVERLAY, this.kind, this.tab[0], this.open(), this.press[0]);
         var1.popPose();
      }
   }

   void item(PoseStack var1, MultiBufferSource var2, int var3, int var4) {
      CanModel.draw(var1, var2, var3, var4, this.kind, this.tab[0], this.open(), this.press[0]);
   }

   String state() {
      return String.format(
         Locale.ROOT,
         "t %.2f ready %.2f mouth %.2f other %.2f tab %.0f lean %.0f hand %.2f press %.2f gone %.2f",
         this.t,
         this.ready[0],
         this.mouth[0],
         this.other[0],
         this.tab[0],
         this.lean[0],
         this.hand[0],
         this.press[0],
         this.gone[0]
      );
   }
}
