package com.flpv.client.guitar;

import com.flpv.client.face.Smoking;
import com.flpv.client.gunpose.BodyScenes;
import com.flpv.item.FLPVItems;
import com.flpv.item.GuitarItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.client.event.RenderHandEvent;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class GuitarHands {
   private static final float BODY = 0.88F;
   private static final float NEAR = 0.044F;
   private static final float ARM = 0.05F;
   private static ItemStack guitar;
   private static float raised;
   private static long raisedAt;

   private GuitarHands() {
   }

   private static Matrix3f turn(Vector3f var0, Vector3f var1) {
      Vector3f var2 = var0.normalize();
      Vector3f var3 = var1.negate();
      var3.sub(new Vector3f(var2).mul(var3.dot(var2))).normalize();
      return new Matrix3f(new Vector3f(var2).cross(var3), var2, var3);
   }

   private static boolean left(Player var0) {
      return var0.getMainArm() == HumanoidArm.LEFT;
   }

   private static float along(float var0) {
      return Math.max(4.6F, 12.1F - 15.66F * (1.0F - (float)Math.pow(2.0, -(var0 + 0.4F) / 12.0F)));
   }

   public static boolean leads(int var0) {
      GuitarClient.Guitarist var1 = GuitarClient.find(var0);
      return var1 != null
         && var1.hold > 0.02F
         && Minecraft.getInstance().level != null
         && Minecraft.getInstance().level.getEntity(var0) instanceof Player var2
         && may(var2);
   }

   public static boolean near(Player var0) {
      return GuitarClient.holds(var0);
   }

   private static boolean may(Player var0) {
      return Smoking.handsAreLed()
         && var0.getVehicle() == null
         && (var0.getPose() == Pose.STANDING || var0.getPose() == Pose.CROUCHING)
         && !BodyScenes.on(var0);
   }

   private static GuitarHands.Place on(Player var0, GuitarClient.Guitarist var1) {
      float var2 = left(var0) ? -1.0F : 1.0F;
      float var3 = var0.isCrouching() ? 3.2F : 0.0F;
      float var4 = 1.0F - var1.hold * var1.hold * (3.0F - 2.0F * var1.hold);
      boolean var5 = var0.getItemBySlot(EquipmentSlot.CHEST).isEmpty();
      return new GuitarHands.Place(
         new Vector3f(-1.6F * var2, 8.4F + var3 + 6.0F * var4, (var5 ? -4.2F : -4.9F) + var4),
         turn(new Vector3f(0.9F * var2, -0.4F + 0.5F * var4, -0.16F), new Vector3f(0.06F * var2, -0.1F, -1.0F)),
         0.88F
      );
   }

   public static double[] lead(Player var0) {
      GuitarClient.Guitarist var1 = GuitarClient.find(var0.getId());
      if (var1 != null && !(var1.hold <= 0.02F) && may(var0)) {
         GuitarHands.Place var2 = on(var0, var1);
         Vector3f var3 = var2.point(0.6F + 1.9F * var1.strum, -1.2F, -3.4F + 0.4F * var1.dip);
         Vector3f var4 = var2.point(-0.2F, along(var1.fret), 1.1F);
         int var5 = left(var0) ? 1 : 0;
         double var6 = var5 == 1 ? -1.0 : 1.0;
         double var8 = var0.isCrouching() ? 1.6 : 0.0;
         return new double[]{
            var5, var3.x, var3.y, var3.z, var1.hold, -5.0 * var6, 6.0 + var8, 3.2, 1 - var5, var4.x, var4.y, var4.z, var1.hold, 4.2 * var6, 8.0 + var8, 1.5
         };
      } else {
         return null;
      }
   }

   public static void third(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3) {
      GuitarClient.Guitarist var4 = GuitarClient.find(var3.getId());
      if (var4 != null && !(var4.hold <= 0.02F) && !var3.isInvisible() && may(var3)) {
         GuitarHands.Place var5 = on(var3, var4);
         var0.pushPose();
         var0.translate(var5.at.x / 16.0F, var5.at.y / 16.0F, var5.at.z / 16.0F);
         draw(var0, var1, var2, var3, var5, 0.88F);
         var0.popPose();
      }
   }

   private static void draw(PoseStack var0, MultiBufferSource var1, int var2, Player var3, GuitarHands.Place var4, float var5) {
      if (guitar == null) {
         guitar = new ItemStack((ItemLike)FLPVItems.GUITAR.get());
      }

      var0.mulPose(new Quaternionf().setFromNormalized(var4.turn));
      var0.scale(var5, var5, var5);
      Minecraft.getInstance()
         .getItemRenderer()
         .renderStatic(var3, guitar, ItemDisplayContext.NONE, false, var0, var1, var3.level(), var2, OverlayTexture.NO_OVERLAY, var3.getId());
   }

   public static boolean first(RenderHandEvent var0, LocalPlayer var1) {
      GuitarClient.Guitarist var2 = GuitarClient.find(var1.getId());
      if (var0.getItemStack().getItem() instanceof GuitarItem && var2 != null) {
         long var3 = System.nanoTime();
         float var5 = raisedAt == 0L ? 0.0F : Math.min(0.1F, (float)(var3 - raisedAt) / 1.0E9F);
         float var6 = Minecraft.getInstance().screen instanceof GuitarScreen ? 1.0F : 0.0F;
         raisedAt = var3;
         raised = raised + (var6 - raised) * (1.0F - (float)Math.exp(-var5 * 10.0F));
         float var7 = left(var1) ? -1.0F : 1.0F;
         float var8 = 0.36F * raised;
         float var9 = 0.004F * (float)Math.sin(var3 / 1.0E9 * 1.7);
         GuitarHands.Place var10 = new GuitarHands.Place(
            new Vector3f(0.2F * var7, -0.42F + var8 + var9, -0.8F),
            turn(new Vector3f(-0.95F * var7, 0.25F, -0.2F), new Vector3f(0.05F * var7, 0.9F - 0.9F * var8, 0.44F + 1.1F * var8)),
            0.044F
         );
         PoseStack var11 = var0.getPoseStack();
         MultiBufferSource var12 = var0.getMultiBufferSource();
         int var13 = var0.getPackedLight();
         var11.pushPose();
         var11.last().pose().identity();
         var11.last().normal().identity();
         var11.translate(0.0F, -0.6F * var0.getEquipProgress(), 0.0F);
         var11.pushPose();
         var11.translate(var10.at.x, var10.at.y, var10.at.z);
         draw(var11, var12, var13, var1, var10, 0.704F);
         var11.popPose();
         if (!var1.isInvisible()) {
            arm(
               var11,
               var12,
               var13,
               var1,
               var10.point(-0.8F + 1.9F * var2.strum, -0.6F, -3.7F + 0.4F * var2.dip),
               new Vector3f(0.6F * var7, -0.52F + 0.3F * var8, -0.2F),
               0.4F,
               var10.way(0.0F, 0.0F, 1.0F),
               var7 < 0.0F
            );
            arm(
               var11,
               var12,
               var13,
               var1,
               var10.point(-0.6F, along(var2.fret), 2.3F),
               new Vector3f(-0.44F * var7, -0.98F + 0.7F * var8, -0.4F),
               2.0F,
               var10.way(0.0F, 0.0F, -1.0F),
               var7 > 0.0F
            );
         }

         var11.popPose();
         var0.setCanceled(true);
         return true;
      } else {
         return false;
      }
   }

   private static void arm(
      PoseStack var0, MultiBufferSource var1, int var2, LocalPlayer var3, Vector3f var4, Vector3f var5, float var6, Vector3f var7, boolean var8
   ) {
      Vector3f var9 = new Vector3f(var4).sub(var5).normalize();
      var7.sub(new Vector3f(var9).mul(var7.dot(var9))).normalize();
      Smoking.ownArm(var0, var1, var2, var3, var4.add(new Vector3f(var9).mul(var6 * 0.05F)), var9, var7, var8, 0.05F);
   }

   private record Place(Vector3f at, Matrix3f turn, float unit) {
      Vector3f point(float var1, float var2, float var3) {
         return this.turn.transform(new Vector3f(var1, var2, var3)).mul(this.unit).add(this.at);
      }

      Vector3f way(float var1, float var2, float var3) {
         return this.turn.transform(new Vector3f(var1, var2, var3));
      }
   }
}
