package com.flpv.client.face;

import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.face.LighterTimeline;
import com.flpv.face.SmokeKind;
import com.flpv.item.FLPVItems;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class LighterAct {
   private static final float NEAR = 0.035F;
   final int id;
   private final RandomSource random = RandomSource.create();
   private final float[] ready = new float[2];
   private final float[] light = new float[2];
   private final float[] cup = new float[2];
   private final float[] hand = new float[2];
   private final float[] draw = new float[2];
   private final float[] lid = new float[2];
   private final float[] flame = new float[2];
   private final float[] roll = new float[2];
   private final float[] pitch = new float[2];
   private final Vector3f lag = new Vector3f();
   private final Vector3f lagSpeed = new Vector3f();
   private Vector3f fireWas;
   private SmokeFx.Glow glow;
   private float t = -1.0F;
   private float was = -1.0F;
   private float wheel;
   private float spin;
   private float struck = 9.0F;
   private float clock;
   private float idle;
   private float trick = -1.0F;
   private int seed;

   LighterAct(int var1) {
      this.id = var1;
      this.idle = 9.0F + 10.0F * this.random.nextFloat();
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
         float var12 = LighterClient.progress(this.id, var2);
         this.was = this.t;
         this.t = var12 < 0.0F ? -1.0F : LighterTimeline.seconds(var12);
         if (this.t < this.was) {
            this.was = -1.0F;
         }

         this.clock += var1;
         this.struck += var1;
         boolean var6 = Smoking.isMine(this.id);
         boolean var7 = FLPVFaceClient.burn(this.id, 0.0F) > 0.0F;
         if (this.at(0.0F)) {
            this.seed = this.random.nextInt();
            this.trick = -1.0F;
         }

         if (this.at(0.13F)) {
            this.roll[1] = this.roll[1] + 2.4F;
         }

         if (this.at(0.21F)) {
            this.roll[1] = this.roll[1] - 8.5F;
         }

         if (this.at(0.26F)) {
            sound(var4, "smoke_lighter_open", 0.75F, 0.97F + 0.06F * this.random.nextFloat());
         }

         if (this.at(0.57F)) {
            this.pitch[1] = this.pitch[1] - 5.5F;
         }

         if (this.at(0.62F)) {
            this.struck = 0.0F;
            this.spin = -2300.0F;
            sound(var4, "smoke_lighter_on", 0.85F, 0.97F + 0.06F * this.random.nextFloat());
         }

         if (this.at(1.18F) && (FLPVFaceClient.flags(this.id) & 1) != 0) {
            Smoking.breathe(var4, "smoke_inhale", var6 ? 0.12F : 0.15F, 1.02F, () -> this.t > 0.0F && this.t < 1.86F, 0.16F);
         }

         if (this.at(2.1F)) {
            this.roll[1] = this.roll[1] - 2.0F;
         }

         if (this.at(2.21F)) {
            this.roll[1] = this.roll[1] + 8.0F;
         }

         if (this.at(2.3F)) {
            sound(var4, "smoke_lighter_off", 0.75F, 0.97F + 0.06F * this.random.nextFloat());
            this.snuffed(var3.level, var4);
         }

         if (this.at(2.46F) && var7) {
            Smoking.firstSmoke(this.id, this.seed);
         }

         if (var6 && this.t < 0.0F && this.ready[0] < 0.02F && Smoking.ownView(this.id) && var4.getMainHandItem().is((Item)FLPVItems.LIGHTER.get())) {
            this.idle -= var1;
            if (this.idle < 0.0F) {
               this.idle = 16.0F + 16.0F * this.random.nextFloat();
               this.trick = 0.0F;
            }
         }

         boolean var8 = false;
         if (this.trick >= 0.0F) {
            float var9 = this.trick;
            this.trick += var1;
            if (var9 == 0.0F) {
               this.roll[1] = this.roll[1] - 6.5F;
            }

            if (var9 < 0.05F && this.trick >= 0.05F) {
               sound(var4, "smoke_lighter_open", 0.22F, 1.03F);
            }

            if (var9 < 0.44F && this.trick >= 0.44F) {
               this.roll[1] = this.roll[1] + 6.5F;
            }

            if (var9 < 0.53F && this.trick >= 0.53F) {
               sound(var4, "smoke_lighter_off", 0.24F, 1.03F);
            }

            var8 = this.trick > 0.05F && this.trick < 0.51F;
            if (this.trick > 1.0F) {
               this.trick = -1.0F;
            }
         }

         Smoking.spring(this.ready, this.in(0.0F, 2.5F) ? 1.0F : 0.0F, var1, 8.5F);
         Smoking.spring(this.light, this.in(0.86F, 1.98F) ? 1.0F : 0.0F, var1, this.t < 1.98F ? 8.2F : 7.0F);
         Smoking.spring(this.cup, this.in(0.78000003F, 1.94F) ? 1.0F : 0.0F, var1, 7.5F);
         Smoking.spring(this.hand, this.in(0.0F, 2.42F) ? 1.0F : 0.0F, var1, 8.5F);
         Smoking.spring(this.draw, !this.in(1.18F, 1.56F) && !this.in(1.66F, 1.92F) ? 0.0F : 1.0F, var1, 11.0F);
         boolean var13 = this.in(0.71F, 2.28F);
         if (var13) {
            swing(this.flame, 1.0F, var1, 20.0F, 0.45F);
         } else {
            Smoking.spring(this.flame, 0.0F, var1, 40.0F);
         }

         this.flame[0] = Mth.clamp(this.flame[0], 0.0F, 1.35F);
         boolean var10 = this.in(0.26F, 2.28F) || var8;
         swing(this.lid, var10 ? 1.0F : 0.0F, var1, var10 ? 30.0F : 48.0F, var10 ? 0.38F : 0.7F);
         if (this.lid[0] < 0.0F) {
            this.lid[0] = 0.0F;
            this.lid[1] = this.lid[1] * -0.2F;
         } else if (this.lid[0] > 1.1F) {
            this.lid[0] = 1.1F;
            this.lid[1] = this.lid[1] * -0.35F;
         }

         swing(this.roll, 0.0F, var1, 17.0F, 0.45F);
         swing(this.pitch, 0.0F, var1, 19.0F, 0.5F);
         this.wheel = this.wheel + this.spin * var1;
         this.spin = this.spin * (float)Math.exp(-14.0F * var1);
         this.lagSpeed.add(new Vector3f(this.lag).mul(-190.0F * var1)).mul((float)Math.exp(-13.0F * var1));
         this.lag.add(new Vector3f(this.lagSpeed).mul(var1));
         if (this.lag.length() > 0.05F) {
            this.lag.normalize(0.05F);
         }

         Smoking.kindle(this.id, var7 && this.t > 0.0F ? this.draw[0] : 0.0F);
         if (this.flame[0] > 0.05F && (this.glow == null || !this.glow.isAlive()) && FLPVShaderPack.running()) {
            Vec3 var11 = this.glowAt(var2);
            if (var11 != null) {
               var3.particleEngine.add(this.glow = new SmokeFx.Glow(var3.level, var11, this));
            }
         }
      }
   }

   Vec3 glowAt(float var1) {
      if (!(!(this.flame[0] < 0.03F) && Minecraft.getInstance().level != null && Minecraft.getInstance().level.getEntity(this.id) instanceof Player var2)) {
         return null;
      } else if (Smoking.ownView(this.id)) {
         return this.fireWas == null ? null : SmokeHands.inWorld(new Vector3f(this.fireWas), var1);
      } else {
         return this.leads(var2) ? SmokeHands.out(var2, var1, this.place(var2, var1).fire()) : null;
      }
   }

   float glowSize() {
      return 6.5F
         * (Smoking.ownView(this.id) ? 0.035F : 0.05859375F)
         * (0.9F + 0.07F * Mth.sin(this.clock * 23.0F) + 0.05F * Mth.sin(this.clock * 57.0F))
         * Math.min(1.0F, this.flame[0]);
   }

   static void swing(float[] var0, float var1, float var2, float var3, float var4) {
      for (float var5 = Math.min(var2, 0.1F); var5 > 0.0F; var5 -= 0.004F) {
         float var6 = Math.min(var5, 0.004F);
         var0[1] += (var3 * var3 * (var1 - var0[0]) - 2.0F * var4 * var3 * var0[1]) * var6;
         var0[0] += var0[1] * var6;
      }
   }

   private static void sound(Player var0, String var1, float var2, float var3) {
      var0.level().playLocalSound(var0.getX(), var0.getEyeY() - 0.2, var0.getZ(), Smoking.sound(var1), SoundSource.PLAYERS, var2, var3, false);
   }

   private void snuffed(ClientLevel var1, Player var2) {
      Vec3 var3 = Smoking.ownView(this.id)
         ? (this.fireWas == null ? null : SmokeHands.inWorld(new Vector3f(this.fireWas), 1.0F))
         : (this.leads(var2) ? SmokeHands.out(var2, 1.0F, this.place(var2, 1.0F).fire()) : null);
      if (var3 != null) {
         for (int var4 = 0; var4 < 3; var4++) {
            SmokeFx.puff(
               var1,
               var3.add(0.0, 0.01 * var4, 0.0),
               new Vec3((this.random.nextFloat() - 0.5) * 0.004, 0.006 + 0.004 * var4, (this.random.nextFloat() - 0.5) * 0.004),
               0.01F,
               0.07F,
               24,
               0.16F,
               0.94F,
               0.001F,
               null
            );
         }
      }
   }

   boolean over() {
      return this.t < 0.0F
         && this.trick < 0.0F
         && this.ready[0] < 0.003F
         && this.hand[0] < 0.003F
         && this.cup[0] < 0.003F
         && this.lid[0] < 0.003F
         && this.flame[0] < 0.003F;
   }

   float shine() {
      return Math.min(1.0F, this.flame[0]) * (0.92F + 0.05F * Mth.sin(this.clock * 23.0F) + 0.03F * Mth.sin(this.clock * 57.0F));
   }

   float raise() {
      return Mth.clamp(this.light[0], 0.0F, 1.0F);
   }

   private static Quaternionf turn(float var0, float var1, float var2) {
      return new Quaternionf().rotationY(var2 * (float) (Math.PI / 180.0)).rotateX(var1 * (float) (Math.PI / 180.0)).rotateZ(var0 * (float) (Math.PI / 180.0));
   }

   void first(RenderHandEvent var1, LocalPlayer var2) {
      PoseStack var3 = var1.getPoseStack();
      MultiBufferSource var4 = var1.getMultiBufferSource();
      float var5 = var1.getPartialTick();
      float var6 = Smoking.left(var2) ? -1.0F : 1.0F;
      float var7 = this.raise();
      float var8 = Mth.clamp(this.ready[0], 0.0F, 1.0F);
      int var9 = var1.getPackedLight();
      SmokeKind var10 = FLPVFaceClient.kind(this.id);
      var3.pushPose();
      Matrix4f var11 = var3.last().pose();
      Vector3f var12 = var11.getTranslation(new Vector3f()).mul(1.0F - var7);
      Quaternionf var13 = var11.getNormalizedRotation(new Quaternionf()).slerp(new Quaternionf(), var7);
      var3.last().pose().identity();
      var3.last().normal().identity();
      var3.translate(var12.x, var12.y - 0.6F * var1.getEquipProgress(), var12.z);
      var3.mulPose(var13);
      Quaternionf var14 = turn(6.0F * var6, -14.0F, -24.0F * var6)
         .slerp(turn(-2.0F * var6, -10.0F, -12.0F * var6), var8)
         .slerp(var10.pipe ? turn(50.0F * var6, -8.0F, -8.0F * var6) : turn(30.0F * var6, -6.0F, -14.0F * var6), var7);
      var14.rotateZ(this.roll[0] * var6).rotateX(this.pitch[0]);
      Vector3f var15 = SmokeHands.emberInView(var10, var6 < 0.0F, var7);
      Vector3f var16 = LighterModel.up();
      Vector3f var17 = var10.pipe
         ? new Vector3f(var15).add(1.05F * var6 * 0.035F, 0.03325F, 0.0052500004F)
         : new Vector3f(var15).add(new Vector3f(var16).mul(-0.050750002F)).add(0.12F * var6 * 0.035F, 0.0F, 0.0F);
      Vector3f var18 = var17.sub(var14.transform(new Vector3f(LighterModel.FIRE).mul(0.035F)));
      float var19 = (var2.tickCount + var5) / 20.0F;
      float var20 = 1.0F - var7;
      Vector3f var21 = new Vector3f(0.275F * var6, -0.275F, -0.5F).lerp(new Vector3f(0.125F * var6, -0.245F, -0.46F), var8);
      var21.add(var20 * (0.003F * Mth.sin(var19 * 1.1F)), var20 * (0.005F * Mth.sin(var19 * 1.6F + 1.0F)), 0.0F);
      var21.lerp(var18, var7).add(0.045F * var6 * var7 * var20 * 4.0F * 0.4F, -0.05F * var7 * var20, 0.02F * var7 * var20);
      var3.pushPose();
      var3.translate(var21.x, var21.y, var21.z);
      var3.mulPose(var14);
      var3.scale(0.56F, 0.56F, 0.56F);
      LighterModel.draw(var3, var4, var9, OverlayTexture.NO_OVERLAY, this.lid[0], this.wheel);
      Vector3f var22 = LighterModel.fire(var3);
      if (this.fireWas != null) {
         this.lag.sub(new Vector3f(var22).sub(this.fireWas).mul(0.55F));
      }

      this.fireWas = var22;
      if (!var2.isInvisible()) {
         var3.popPose();
         this.arms(var3, var4, var9, var2, var21, var14, var16, var6);
         var3.pushPose();
         var3.translate(var21.x, var21.y, var21.z);
         var3.mulPose(var14);
         var3.scale(0.56F, 0.56F, 0.56F);
      }

      LighterModel.sparks(var3, var4, this.struck, this.seed);
      LighterModel.flame(var3, var4, this.flame[0], this.lag, var15, this.draw[0] * var7, this.clock);
      var3.popPose();
      var3.popPose();
   }

   private void arms(PoseStack var1, MultiBufferSource var2, int var3, LocalPlayer var4, Vector3f var5, Quaternionf var6, Vector3f var7, float var8) {
      Vector3f var9 = var6.transform(new Vector3f(0.0F, 0.03325F, 0.0F)).add(var5);
      Vector3f var10 = new Vector3f(0.4F * var8, -0.7F, -0.02F);
      Vector3f var11 = new Vector3f(var9)
         .sub(var10)
         .normalize()
         .mul(0.62F)
         .add(var6.transform(new Vector3f(-0.42F * var8, 0.3F, -0.86F)).mul(0.38F))
         .normalize();
      Vector3f var12 = var6.transform(new Vector3f(0.0F, 1.0F, 0.0F));
      var12.sub(new Vector3f(var11).mul(var12.dot(var11))).normalize();
      Vector3f var13 = new Vector3f(var11).mul(0.050750002F).add(new Vector3f(var12).mul(-0.07F)).add(var9);
      Vector3f var14 = var8 > 0.0F ? new Vector3f(var12).cross(var11) : new Vector3f(var11).cross(var12);
      SmokeHands.arm(var1, var2, var3, var4, var13, var11, var14, var8 < 0.0F, 0.035F);
      float var15 = this.cup[0];
      if (!(var15 < 0.004F) && var4.getOffhandItem().isEmpty()) {
         Vector3f var16 = var6.transform(new Vector3f(LighterModel.FIRE).mul(0.035F)).add(var5).add(new Vector3f(var7).mul(0.028F));
         var13 = var16.add(-4.1F * var8 * 0.035F - 0.1F * var8 * (1.0F - var15), 0.0175F - 0.42F * (1.0F - var15), -0.0245F + 0.08F * (1.0F - var15));
         var11 = new Vector3f(var13).sub(-0.4F * var8, -0.66F, -0.06F).normalize();
         var14 = new Vector3f(var8, 0.12F, 0.3F);
         var14.sub(new Vector3f(var11).mul(var14.dot(var11))).normalize();
         SmokeHands.arm(var1, var2, var3, var4, var13, var11, var14, var8 > 0.0F, 0.035F);
      }
   }

   boolean leads(Player var1) {
      return Smoking.ledHands && this.hand[0] > 0.004F && var1.getVehicle() == null && (var1.getPose() == Pose.STANDING || var1.getPose() == Pose.CROUCHING);
   }

   private LighterAct.Place place(Player var1, float var2) {
      float var3 = Smoking.left(var1) ? -1.0F : 1.0F;
      float var4 = var1.isCrouching() ? 3.2F : 0.0F;
      float var5 = this.raise();
      float var6 = Mth.clamp(this.ready[0], 0.0F, 1.0F);
      float var7 = (var1.tickCount + var2) / 20.0F;
      SmokeKind var8 = FLPVFaceClient.kind(this.id);
      Vector3f var9 = SmokeHands.emberOn(var8, var1, var2);
      float var10 = Mth.lerp(var5, 0.0F, var8.pipe ? 46.0F : 26.0F) * (float) (Math.PI / 180.0);
      Quaternionf var11 = new Quaternionf()
         .rotationY(-12.0F * var3 * (float) (Math.PI / 180.0))
         .rotateX(-this.pitch[0])
         .rotateZ((float) Math.PI + (var10 + this.roll[0]) * var3);
      Vector3f var12 = new Vector3f(var9).add(var8.pipe ? new Vector3f(-1.05F * var3, -0.95F, 0.0F) : new Vector3f(-0.1F * var3, 1.45F, 0.0F));
      Vector3f var13 = var12.sub(var11.transform(new Vector3f(LighterModel.FIRE)));
      Vector3f var14 = new Vector3f(-6.1F * var3, 9.4F + var4, -3.2F)
         .lerp(new Vector3f(-3.2F * var3, 6.0F + var4 + 0.15F * Mth.sin(var7 * 1.6F), -6.6F), var6)
         .lerp(var13, var5);
      var14.add(-0.9F * var3 * var5 * (1.0F - var5), 0.0F, -3.2F * var5 * (1.0F - var5));
      return new LighterAct.Place(var14, var11, var11.transform(new Vector3f(LighterModel.FIRE)).add(var14), var9);
   }

   double[] lead(Player var1, float var2) {
      LighterAct.Place var3 = this.place(var1, var2);
      float var4 = Smoking.left(var1) ? -1.0F : 1.0F;
      float var5 = var1.isCrouching() ? 1.6F : 0.0F;
      Vector3f var6 = var3.turn.transform(new Vector3f(0.0F, 0.55F, 0.0F)).add(var3.at);
      boolean var7 = this.cup[0] > 0.004F && var1.getOffhandItem().isEmpty();
      double[] var8 = new double[var7 ? 16 : 8];
      System.arraycopy(new double[]{var4 < 0.0F ? 1.0 : 0.0, var6.x, var6.y, var6.z, this.hand[0], -var4 * 3.4F, 7.0F + var5, 2.0}, 0, var8, 0, 8);
      if (var7) {
         System.arraycopy(
            new double[]{
               var4 < 0.0F ? 0.0 : 1.0, var3.fire.x + 2.9F * var4, var3.fire.y - 0.2F, var3.fire.z - 1.3F, this.cup[0], var4 * 3.4F, 7.0F + var5, 2.0
            },
            0,
            var8,
            8,
            8
         );
      }

      return var8;
   }

   void third(PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5) {
      LighterAct.Place var6 = this.place(var4, var5);
      var1.pushPose();
      Vector3f var7 = var1.last().pose().transformPosition(new Vector3f(var6.ember).div(16.0F));
      var1.translate(var6.at.x / 16.0F, var6.at.y / 16.0F, var6.at.z / 16.0F);
      var1.mulPose(var6.turn);
      LighterModel.draw(var1, var2, var3, OverlayTexture.NO_OVERLAY, this.lid[0], this.wheel);
      LighterModel.sparks(var1, var2, this.struck, this.seed);
      LighterModel.flame(var1, var2, this.flame[0], null, var7, this.draw[0] * this.raise(), this.clock);
      var1.popPose();
   }

   void item(PoseStack var1, MultiBufferSource var2, int var3, int var4) {
      LighterModel.draw(var1, var2, var3, var4, this.lid[0], this.wheel);
      LighterModel.sparks(var1, var2, this.struck, this.seed);
      LighterModel.flame(var1, var2, this.flame[0], null, null, 0.0F, this.clock);
   }

   String state() {
      return String.format(
         Locale.ROOT,
         "t %.2f ready %.2f light %.2f lid %.2f flame %.2f hand %.2f cup %.2f",
         this.t,
         this.ready[0],
         this.light[0],
         this.lid[0],
         this.flame[0],
         this.hand[0],
         this.cup[0]
      );
   }

   private record Place(Vector3f at, Quaternionf turn, Vector3f fire, Vector3f ember) {
   }
}
