package com.flpv.client.face;

import com.flpv.client.SafeLayer;
import com.flpv.client.couple.CarryClient;
import com.flpv.client.guitar.GuitarHands;
import com.flpv.client.gunpose.BodyScenes;
import com.flpv.client.kpk.TabletWorldLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import java.lang.reflect.Method;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public final class FaceLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   private static Method ivfArmorPose;
   private static Method ivfFirst;
   private static Method ivfTx;
   private static Method ivfTy;
   private static Method ivfTz;
   private static boolean ivfLooked;

   public FaceLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1) {
      super(var1);
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      if (!var4.isInvisible() && !var4.isSpectator()) {
         LighterClient.third(var1, var2, var3, var4, var7);
         DrinkClient.third(var1, var2, var3, var4, var7);
         MedClient.third(var1, var2, var3, var4);
         TabletWorldLayer.third(var1, var2, var3, var4, (PlayerModel<?>)this.getParentModel());
         SmokeHands.vape(var1, var2, var3, var4, var7);
         if (!DrinkClient.leads(var4.getId()) && !TabletWorldLayer.leads(var4) && !CarryClient.leads(var4.getId())) {
            GuitarHands.third(var1, var2, var3, var4);
         }
      }

      if (!(DrinkClient.raise(var4.getId()) > 0.3F)) {
         int var11 = FLPVFaceClient.flags(var4.getId());
         if (var11 != 0 && !var4.isInvisible() && !var4.isSpectator()) {
            float var12 = FLPVFaceClient.burn(var4.getId(), var7);
            if (!(var12 <= 0.0F) || (var11 & 1) != 0) {
               float[] var13 = ivfNeck(var4);
               if (var13 == null || !(var13[3] > 0.0F)) {
                  var1.pushPose();
                  if (var13 != null) {
                     var1.translate(var13[0] / 16.0F, var13[1] / 16.0F, var13[2] / 16.0F);
                  }

                  SmokeHands.third(var1, var2, var3, var4, (PlayerModel<AbstractClientPlayer>)this.getParentModel(), var12, var7);
                  var1.popPose();
               }
            }
         }
      }
   }

   public static float[] ivfNeck(Entity var0) {
      if (var0.getVehicle() == null && !BodyScenes.on(var0)) {
         return null;
      } else {
         try {
            if (!ivfLooked) {
               ivfLooked = true;
               Class var1 = Class.forName("ivf.forge.client.DriverPoseClient");
               Class var2 = Class.forName("ivf.forge.client.DriverPoseClient$ArmorPose");
               ivfArmorPose = var1.getMethod("armorPose", Entity.class);
               ivfFirst = var2.getMethod("first");
               ivfTx = var2.getMethod("tx");
               ivfTy = var2.getMethod("ty");
               ivfTz = var2.getMethod("tz");
            }

            if (ivfArmorPose == null) {
               return null;
            } else {
               Object var4 = ivfArmorPose.invoke(null, var0);
               return var4 == null
                  ? null
                  : new float[]{(Float)ivfTx.invoke(var4), (Float)ivfTy.invoke(var4), (Float)ivfTz.invoke(var4), (Boolean)ivfFirst.invoke(var4) ? 1.0F : 0.0F};
            }
         } catch (Throwable var3) {
            ivfArmorPose = null;
            return null;
         }
      }
   }

   @EventBusSubscriber(
      modid = "flpv",
      value = {Dist.CLIENT},
      bus = Bus.MOD
   )
   public static final class Registration {
      @SubscribeEvent
      public static void layers(AddLayers var0) {
         for (String var4 : new String[]{"default", "slim"}) {
            if (var0.getSkin(var4) instanceof PlayerRenderer var5) {
               SafeLayer.add(var5, new FaceLayer(var5));
            }
         }
      }
   }
}
