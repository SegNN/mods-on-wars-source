package com.flpv.client.face;

import com.flpv.couple.CarryPose;
import com.flpv.item.MedicalItem;
import com.flpv.kpz.ExecutionScript;
import com.flpv.medical.MedScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import com.tacz.guns.api.item.IGun;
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
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

final class MedAct {
   private static final double SNEAK = 2.1333333333333333;
   private static final float KNEEL = 0.36F;
   final int id;
   int kind;
   int target = -1;
   private final RandomSource random = RandomSource.create();
   private float t = -1.0F;
   private float was = -1.0F;
   private final float[] shown = new float[]{1.0F, 0.0F};
   private final float[] up = new float[2];
   private final float[] knee = new float[2];
   private double away = Double.NaN;
   private double yaw;
   private double drop;
   private boolean ended;
   private int frame;
   private int posed = -1;
   private int held = -1;
   private double[] numbers;
   private MedPose.On on;

   MedAct(int var1) {
      this.id = var1;
   }

   void start(int var1, int var2) {
      if (this.kind != var1 || this.ended) {
         this.t = this.was = -1.0F;
         this.shown[0] = 1.0F;
         this.shown[1] = 0.0F;
      }

      this.kind = var1;
      this.target = var2;
      this.ended = false;
      this.away = Double.NaN;
   }

   private boolean at(float var1) {
      return this.was < var1 && this.t >= var1;
   }

   void frame(float var1, float var2) {
      Minecraft var3 = Minecraft.getInstance();
      if (var3.level != null && var3.level.getEntity(this.id) instanceof Player var4) {
         this.frame++;
         float var7 = MedClient.seconds(this.id, var2);
         boolean var6 = this.kind != 0 && var7 >= 0.0F;
         if (var6) {
            this.was = this.t;
            this.t = var7;
            if (this.t < this.was) {
               this.was = -1.0F;
            }

            this.sounds(var4);
            if (MedScript.lift(this.kind)) {
               this.where(var3, var4, var2, var1);
            }
         } else if (this.kind != 0 && !this.ended) {
            this.ended = true;
            if (MedScript.self(this.kind) && this.t > MedScript.length(this.kind) - 0.12F) {
               this.shown[0] = 0.0F;
            }
         }

         if (this.ended) {
            Smoking.spring(this.shown, 0.0F, var1, 11.0F);
            if (this.shown[0] < 0.02F && this.knee[0] < 0.01F) {
               this.kind = 0;
               this.target = -1;
               this.ended = false;
               this.t = this.was = -1.0F;
               this.up[0] = this.up[1] = 0.0F;
               this.shown[0] = 1.0F;
               this.shown[1] = 0.0F;
            }
         }

         Smoking.spring(this.knee, var6 && MedScript.lift(this.kind) ? 1.0F : 0.0F, var1, 8.5F);
         Smoking.spring(this.up, this.kind == 0 && var4.getMainHandItem().getItem() instanceof MedicalItem ? 1.0F : 0.0F, var1, 9.0F);
         if (this.kind != 0) {
            this.up[0] = 1.0F;
         }
      }
   }

   private void where(Minecraft var1, Player var2, float var3, float var4) {
      Vec3 var5 = RagdollifiedApi.getState(this.target).map(var0 -> var0.torsoPosition()).orElse(null);
      if (var5 == null && var1.level.getEntity(this.target) instanceof Player var6 && this.target != this.id) {
         var5 = var6.getPosition(var3).add(0.0, 0.2, 0.0);
      }

      if (var5 != null) {
         Vec3 var15 = var5.subtract(var2.getPosition(var3));
         double var16 = Math.max(7.0, var15.horizontalDistance() / 0.05859375);
         double var9 = Math.toDegrees(Math.atan2(-var15.x, var15.z));
         double var11 = (0.2 - var15.y) / 0.05859375;
         if (Double.isNaN(this.away)) {
            this.away = var16;
            this.yaw = var9;
            this.drop = var11;
         } else {
            double var13 = 1.0 - Math.exp(-var4 * 8.0);
            this.away = this.away + (var16 - this.away) * var13;
            this.yaw = this.yaw + Mth.wrapDegrees(var9 - this.yaw) * var13;
            this.drop = this.drop + (var11 - this.drop) * var13;
         }
      }
   }

   private void sounds(Player var1) {
      switch (this.kind) {
         case 1:
            if (this.at(0.1F)) {
               this.sound(var1, "medic_bandage_open", 0.8F);
            }

            this.wraps(var1, 0.42F, 2.42F, MedScript.turns(this.kind));
            if (this.at(2.5F)) {
               this.sound(var1, "medic_bandage_tear", 0.8F);
            }
            break;
         case 2:
            if (this.at(0.36F)) {
               this.sound(var1, "medic_kit_open", 0.8F);
            }

            if (this.at(0.78F)) {
               this.sound(var1, "medic_kit_grab", 0.6F);
            }

            if (this.at(1.42F)) {
               this.sound(var1, "medic_kit_away", 0.7F);
            }

            if (this.at(1.5799999F)) {
               this.sound(var1, "medic_syrette_cap", 0.7F);
            }

            if (this.at(1.92F)) {
               this.sound(var1, "medic_syrette", 0.8F);
            }

            this.wraps(var1, 3.02F, 4.02F, MedScript.turns(this.kind));
            if (this.at(4.0400004F)) {
               this.sound(var1, "medic_bandage_tear", 0.8F);
            }
            break;
         case 3:
            this.beats(var1, 0.4F, 1.24F, 0.45F);
            break;
         case 4:
            if (this.at(0.15F)) {
               this.sound(var1, "medic_bandage_open", 0.8F);
            }

            this.beats(var1, 0.45F, 0.92F, 0.7F);
            break;
         case 5:
            if (this.at(0.05F)) {
               this.sound(var1, "medic_kit_open", 0.8F);
            }

            if (this.at(0.42F)) {
               this.sound(var1, "medic_syrette_cap", 0.7F);
            }

            if (this.at(0.64F)) {
               this.sound(var1, "medic_syrette", 0.8F);
            }

            this.beats(var1, 1.4F, 0.63448274F, 0.7F);
      }
   }

   private void wraps(Player var1, float var2, float var3, float var4) {
      for (int var5 = 0; var5 < var4; var5++) {
         if (this.at(var2 + (var3 - var2) * var5 / var4)) {
            this.sound(var1, "medic_bandage_wrap", 0.7F);
         }
      }
   }

   private void beats(Player var1, float var2, float var3, float var4) {
      if (!(this.t < var2) && (!(this.was >= var2) || (int)((this.was - var2) / var3) != (int)((this.t - var2) / var3))) {
         this.sound(var1, "medic_bandage_wrap", var4);
      }
   }

   void sound(Player var1, String var2, float var3) {
      var1.level()
         .playLocalSound(
            var1.getX(),
            var1.getEyeY() - 0.4,
            var1.getZ(),
            Smoking.sound(var2),
            SoundSource.PLAYERS,
            var3 * (Smoking.isMine(this.id) ? 0.6F : 0.8F),
            0.96F + 0.08F * this.random.nextFloat(),
            false
         );
   }

   boolean over() {
      return this.kind == 0 && this.up[0] < 0.003F && this.knee[0] < 0.003F;
   }

   boolean busy() {
      return this.kind != 0;
   }

   float share() {
      return this.kind != 0 && !(this.t < 0.0F) && MedScript.self(this.kind) && (!this.ended || !(this.shown[0] < 0.3F))
         ? MedScript.wrapped(this.kind, this.t)
         : 0.0F;
   }

   float knee() {
      return Mth.clamp(this.knee[0], 0.0F, 1.0F);
   }

   float down() {
      return 0.36F * MedPose.ease(this.knee());
   }

   private static boolean gun(Player var0) {
      return var0.getMainHandItem().getItem() instanceof IGun;
   }

   boolean first(RenderHandEvent var1, LocalPlayer var2) {
      if (this.kind == 3 && gun(var2)) {
         return false;
      } else {
         boolean var3 = Smoking.left(var2);
         float var4 = var1.getPartialTick();
         float var5 = (var2.tickCount + var4) / 20.0F;
         boolean var6 = this.kind != 0 && this.t >= 0.0F;
         if (!var6 && !(var2.getMainHandItem().getItem() instanceof MedicalItem)) {
            return this.kind != 0;
         } else {
            MedPose.Near var7 = var6
               ? MedPose.near(this.kind, this.t, Mth.clamp(this.shown[0], 0.0F, 1.0F), var5)
               : MedPose.rest(MedicalItem.isKit(var2.getMainHandItem()), Mth.clamp(this.up[0], 0.0F, 1.0F), var5);
            if (var3) {
               var7.mirror();
            }

            PoseStack var8 = var1.getPoseStack();
            MultiBufferSource var9 = var1.getMultiBufferSource();
            int var10 = var1.getPackedLight();
            int var11 = OverlayTexture.NO_OVERLAY;
            var8.pushPose();
            float var12 = var6 ? 0.6F : 0.0F;
            Matrix4f var13 = var8.last().pose();
            Vector3f var14 = var13.getTranslation(new Vector3f()).mul(1.0F - var12);
            Quaternionf var15 = var13.getNormalizedRotation(new Quaternionf()).slerp(new Quaternionf(), var12);
            var8.last().pose().identity();
            var8.last().normal().identity();
            var8.translate(var14.x, var14.y - (var6 ? 0.0F : 0.6F * var1.getEquipProgress()), var14.z);
            var8.mulPose(var15);
            float var16 = 0.56F;
            if (var7.roll != null) {
               var8.pushPose();
               put(var8, var7.roll, 1.0F, var16);
               MedModel.roll(var8, var9, var10, var11);
               var8.popPose();
            }

            if (var7.box != null) {
               var8.pushPose();
               put(var8, var7.box, 1.0F, var16);
               MedModel.box(var8, var9, var10, var11, var7.lid, var7.lying);
               var8.popPose();
            }

            if (var7.tube != null) {
               var8.pushPose();
               put(var8, var7.tube, 1.0F, var16);
               MedModel.tube(var8, var9, var10, var11, var7.squeeze);
               var8.popPose();
            }

            if (var7.from != null) {
               MedModel.strip(var8, MedModel.buffer(var9), var10, var11, var7.from, var7.to, var7.wide, 0.035F);
            }

            if (!var2.isInvisible()) {
               if (var7.left != null) {
                  SmokeHands.arm(var8, var9, var10, var2, var7.left.end(), var7.left.along(), var7.left.palm(), true, 0.035F);
               }

               if (var7.right != null) {
                  SmokeHands.arm(var8, var9, var10, var2, var7.right.end(), var7.right.along(), var7.right.palm(), false, 0.035F);
               }

               MedPose.Arm var17 = var3 ? var7.right : var7.left;
               float var18 = this.share();
               if (var18 > 0.0F && var17 != null) {
                  var8.pushPose();
                  var8.translate(var17.end().x, var17.end().y, var17.end().z);
                  Vector3f var19 = var17.palm();
                  Vector3f var20 = var17.along();
                  Vector3f var21 = var3 ? new Vector3f(var20).cross(var19) : new Vector3f(var19).cross(var20);
                  var8.mulPose(
                     new Quaternionf()
                        .setFromNormalized(new Matrix3f(var3 ? new Vector3f(var19) : new Vector3f(var19).negate(), new Vector3f(var20), var21.negate()))
                  );
                  var8.scale(var16, var16, var16);
                  MedWraps.forearm(
                     var8, MedModel.buffer(var9), var10, var11, 0.0F, "slim".equals(var2.getModelName()) ? 1.5F : 2.0F, 0.0F, var18, MedScript.turns(this.kind)
                  );
                  var8.popPose();
               }
            }

            var8.popPose();
            return true;
         }
      }
   }

   private static void put(PoseStack var0, MedPose.Thing var1, float var2, float var3) {
      var0.translate(var1.at().x * var2, var1.at().y * var2, var1.at().z * var2);
      var0.mulPose(var1.turn());
      var0.scale(var3, var3, var3);
   }

   private boolean stands(Player var1) {
      return var1.getVehicle() == null && (var1.getPose() == Pose.STANDING || var1.getPose() == Pose.CROUCHING);
   }

   boolean leads(Player var1) {
      return MedScript.self(this.kind) && this.t >= 0.0F && Smoking.ledHands && this.stands(var1) && this.shown[0] > 0.004F;
   }

   private MedPose.On standing(Player var1) {
      if (this.held != this.frame) {
         this.held = this.frame;
         this.on = MedPose.self(
            this.kind,
            this.t,
            Mth.clamp(this.shown[0], 0.0F, 1.0F),
            var1.isCrouching() ? 3.2F : 0.0F,
            var1 instanceof AbstractClientPlayer var2 && "slim".equals(var2.getModelName()) ? 5.5F : 6.0F
         );
      }

      return this.on;
   }

   double[] lead(Player var1) {
      MedPose.On var2 = this.standing(var1);
      float var3 = Smoking.left(var1) ? -1.0F : 1.0F;
      float var4 = var1.isCrouching() ? 1.6F : 0.0F;
      int var5 = var3 < 0.0F ? 1 : 0;
      return new double[]{
         var5,
         var3 * var2.right.x,
         var2.right.y,
         var2.right.z,
         var2.rightOn,
         -var3 * 3.4F,
         7.0F + var4,
         2.0,
         1 - var5,
         var3 * var2.left.x,
         var2.left.y,
         var2.left.z,
         var2.leftOn,
         var3 * 3.4F,
         7.0F + var4,
         2.0
      };
   }

   boolean kneels(Player var1) {
      return this.knee[0] > 0.004F && MedScript.lift(this.kind) && !Double.isNaN(this.away) && this.stands(var1) && !gun(var1);
   }

   double[] numbers(Player var1, float var2, double var3) {
      if (this.posed == this.frame) {
         return this.numbers;
      } else {
         this.posed = this.frame;
         ExecutionScript.Body var5 = new ExecutionScript.Body();
         double var6 = this.knee();
         this.on = MedPose.over(var5, this.kind, Math.max(0.0F, this.t), var6, this.away, this.drop);
         this.held = this.frame;
         if (Smoking.left(var1)) {
            mirror(var5);
         }

         float var8 = Mth.rotLerp(var2, var1.yBodyRotO, var1.yBodyRot);
         double var9 = var8 + Mth.wrapDegrees(this.yaw - var8) * MedPose.ease((float)var6);
         this.numbers = CarryPose.numbers(
            var5,
            var9,
            new double[]{0.0, var1.isCrouching() ? 2.1333333333333333 : 0.0, 0.0},
            var1 instanceof AbstractClientPlayer var11 && "slim".equals(var11.getModelName()) ? 5.5 : 6.0,
            var3
         );
         double var13 = 1.0 - MedPose.ease((float)(var6 / 0.5));
         if (var13 > 0.0) {
            this.numbers[7] = this.numbers[7] + (Math.toRadians(var1.getViewXRot(var2)) - this.numbers[7]) * var13;
            this.numbers[8] = this.numbers[8]
               + (Math.toRadians(Mth.clamp(Mth.wrapDegrees(Mth.rotLerp(var2, var1.yHeadRotO, var1.yHeadRot) - this.numbers[0]), -75.0, 75.0)) - this.numbers[8])
                  * var13;
         }

         return this.numbers;
      }
   }

   private static void mirror(ExecutionScript.Body var0) {
      swap(var0.leftHand, var0.rightHand);
      swap(var0.leftFoot, var0.rightFoot);
      swap(var0.leftElbow, var0.rightElbow);
      swap(var0.leftKnee, var0.rightKnee);
   }

   private static void swap(double[] var0, double[] var1) {
      for (int var2 = 0; var2 < 3; var2++) {
         double var3 = var0[var2];
         var0[var2] = var2 == 0 ? -var1[var2] : var1[var2];
         var1[var2] = var2 == 0 ? -var3 : var3;
      }
   }

   boolean draws(Player var1) {
      return this.kneels(var1) ? this.knee() > 0.5F : this.leads(var1) && this.standing(var1).rightOn > 0.55F;
   }

   void third(PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, double var5) {
      if (this.draws(var4) && (!this.kneels(var4) || this.posed == this.frame || this.numbers(var4, 1.0F, var5) != null)) {
         MedPose.On var7 = this.on;
         int var8 = OverlayTexture.NO_OVERLAY;
         boolean var9 = Smoking.left(var4);
         var1.pushPose();
         if (var9) {
            var1.scale(-1.0F, 1.0F, 1.0F);
         }

         if (var7.roll != null) {
            var1.pushPose();
            put(var1, var7.roll, 0.0625F, 1.0F);
            MedModel.roll(var1, var2, var3, var8);
            var1.popPose();
         }

         if (var7.box != null) {
            var1.pushPose();
            put(var1, var7.box, 0.0625F, 1.0F);
            MedModel.box(var1, var2, var3, var8, var7.lid, var7.lying);
            var1.popPose();
         }

         if (var7.tube != null) {
            var1.pushPose();
            put(var1, var7.tube, 0.0625F, 1.0F);
            MedModel.tube(var1, var2, var3, var8, var7.squeeze);
            var1.popPose();
         }

         if (var7.from != null) {
            MedModel.strip(
               var1,
               MedModel.buffer(var2),
               var3,
               var8,
               new Vector3f(var7.from).div(16.0F),
               new Vector3f(var7.to).div(16.0F),
               new Vector3f(var7.wide).div(16.0F),
               0.0625F
            );
         }

         var1.popPose();
      }
   }

   String state() {
      return String.format(
         Locale.ROOT,
         "kind %d t %.2f shown %.2f up %.2f knee %.2f away %.1f target %d",
         this.kind,
         this.t,
         this.shown[0],
         this.up[0],
         this.knee[0],
         this.away,
         this.target
      );
   }

   static void inHand(PoseStack var0, MultiBufferSource var1, int var2, int var3, boolean var4, boolean var5) {
      var0.pushPose();
      if (var4 && var5) {
         var0.mulPose(Axis.XP.rotationDegrees(-90.0F));
         var0.translate(0.0F, -0.1F, -0.2F);
      } else if (var4) {
         var0.translate(0.0F, -0.0625F, 0.0F);
      }

      if (var4) {
         MedModel.box(var0, var1, var2, var3, 0.0F, false);
      } else {
         MedModel.roll(var0, var1, var2, var3);
      }

      var0.popPose();
   }
}
