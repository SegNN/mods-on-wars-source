package com.flpv.client.face;

import com.flpv.medical.MedScript;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public final class MedWraps extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   static final long STAYS = 180000L;
   private static final double RANGE = 1600.0;
   private static final Map<Integer, long[]> WORN = new HashMap<>();

   public MedWraps(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1) {
      super(var1);
   }

   static void put(int var0, boolean var1) {
      WORN.computeIfAbsent(var0, var0x -> new long[2])[var1 ? 0 : 1] = System.currentTimeMillis() + 180000L;
   }

   static void clear() {
      WORN.clear();
   }

   static void sweep() {
      if (!WORN.isEmpty()) {
         long var0 = System.currentTimeMillis();
         ClientLevel var2 = Minecraft.getInstance().level;
         WORN.entrySet()
            .removeIf(
               var3 -> !(
                     (var3.getValue()[0] >= var0 || var3.getValue()[1] >= var0) && (var2 == null ? null : var2.getEntity(var3.getKey())) instanceof Player var5
                  )
                  || !var5.isAlive()
            );
      }
   }

   static void forearm(PoseStack var0, VertexConsumer var1, int var2, int var3, float var4, float var5, float var6, float var7, float var8) {
      if (!(var7 <= 0.0F)) {
         int var9 = Math.max(1, (int)Math.ceil(var8 * var7));

         for (int var10 = 0; var10 < var9; var10++) {
            float var11 = 3.3F + 5.0999994F * Math.min(1.0F, var10 / var8);
            float var12 = 0.62F + 0.05F * (var10 & 1);
            float var13 = var5 + var12;
            float var14 = var6 - var11;
            MedModel.ring(var0, var1, var2, var3, var4 - var13, var4 + var13, var14 - 1.1F, var14 + 1.1F, -2.0F - var12, 2.0F + var12);
         }
      }
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      float var11 = MedClient.wrapping(var4.getId());
      long[] var12 = WORN.isEmpty() ? null : WORN.get(var4.getId());
      if ((!(var11 <= 0.0F) || var12 != null)
         && !var4.isInvisible()
         && !var4.isSpectator()
         && !(var4.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) > 1600.0)) {
         long var13 = System.currentTimeMillis();
         boolean var15 = var12 != null && var12[0] > var13;
         boolean var16 = var12 != null && var12[1] > var13;
         boolean var17 = Smoking.left(var4);
         boolean var18 = "slim".equals(var4.getModelName());
         int var19 = LivingEntityRenderer.getOverlayCoords(var4, 0.0F);
         PlayerModel var20 = (PlayerModel)this.getParentModel();
         if (var11 > 0.0F || var15) {
            var1.pushPose();
            if (SeatFollow.to(var4, var1, var17 ? var20.rightArm : var20.leftArm, var17 ? 6 : 7)) {
               forearm(
                  var1,
                  MedModel.buffer(var2),
                  var3,
                  var19,
                  (var17 ? -1.0F : 1.0F) * (var18 ? 0.5F : 1.0F),
                  var18 ? 1.5F : 2.0F,
                  10.0F,
                  var11 > 0.0F ? var11 : 1.0F,
                  var11 > 0.0F ? MedClient.turns(var4.getId()) : MedScript.turns(1)
               );
            }

            var1.popPose();
         }

         if (var16) {
            VertexConsumer var21 = MedModel.buffer(var2);
            var1.pushPose();
            if (SeatFollow.to(var4, var1, var20.body, 4)) {
               chest(var1, var21, var3, var19);
            }

            var1.popPose();
            var1.pushPose();
            if (SeatFollow.to(var4, var1, var20.leftLeg, 3)) {
               thigh(var1, var21, var3, var19);
            }

            var1.popPose();
         }
      }
   }

   private static void chest(PoseStack var0, VertexConsumer var1, int var2, int var3) {
      for (int var4 = 0; var4 < 3; var4++) {
         float var5 = 0.42F + 0.05F * (var4 & 1);
         float var6 = 5.2F + 1.55F * var4;
         MedModel.ring(var0, var1, var2, var3, -4.0F - var5, 4.0F + var5, var6 - 1.0F, var6 + 1.0F, -2.0F - var5, 2.0F + var5);
      }
   }

   private static void thigh(PoseStack var0, VertexConsumer var1, int var2, int var3) {
      for (int var4 = 0; var4 < 2; var4++) {
         float var5 = 0.62F + 0.05F * (var4 & 1);
         float var6 = 3.0F + 1.5F * var4;
         MedModel.ring(var0, var1, var2, var3, -2.0F - var5, 2.0F + var5, var6 - 1.0F, var6 + 1.0F, -2.0F - var5, 2.0F + var5);
      }
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class WrapLayers {
      @SubscribeEvent
      public static void wrapLayers(AddLayers var0) {
         for (String var4 : new String[]{"default", "slim"}) {
            if (var0.getSkin(var4) instanceof PlayerRenderer var5) {
               var5.addLayer(new MedWraps(var5));
            }
         }
      }
   }
}
