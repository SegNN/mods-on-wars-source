package com.flpv.client.kpz;

import com.flpv.client.SafeLayer;
import com.flpv.item.FLPVItems;
import com.flpv.item.FLPVKnifeItem;
import com.flpv.kpz.ExecutionScript;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class FLPVExecutionKnifeLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   static final float SCALE_MACHETE = 0.55F;
   static final float SCALE_KNIFE = 0.8F;
   static final float GRIP_MACHETE = 3.5F;
   static final float GRIP_KNIFE = 2.5F;
   private static final float LONG_MACHETE = 21.0F;
   private static final float LONG_KNIFE = 13.0F;
   private static ItemStack knife;

   public FLPVExecutionKnifeLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1) {
      super(var1);
   }

   private static ItemStack knifeStack() {
      if (knife == null) {
         try {
            knife = new ItemStack((ItemLike)FLPVItems.KNIFE.get());
         } catch (Throwable var1) {
            knife = ItemStack.EMPTY;
         }
      }

      return knife;
   }

   private static ItemStack stack(Entity var0) {
      ItemStack var1 = var0 instanceof Player var2 ? var2.getMainHandItem() : ItemStack.EMPTY;
      return var1.getItem() instanceof FLPVKnifeItem ? var1 : knifeStack();
   }

   private static boolean machete(ItemStack var0) {
      return var0.getItem() instanceof FLPVKnifeItem var1 && "machete".equals(var1.variant);
   }

   static double reach(FLPVExecutionClient.Exec var0) {
      ClientLevel var1 = Minecraft.getInstance().level;
      Entity var2 = var1 == null ? null : var1.getEntity(var0.executionerId);
      return var2 != null && machete(stack(var2)) ? 9.625 : 8.400001F;
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      if (!var4.isInvisible() && FLPVExecutionClient.drawsKnife(var4.getId())) {
         FLPVExecutionClient.Exec var11 = FLPVExecutionClient.of(var4.getId());
         ItemStack var12 = stack(var4);
         if (!var12.isEmpty() && var11 != null) {
            boolean var13 = machete(var12);
            float var14 = var13 ? 0.55F : 0.8F;
            float var15 = var13 ? 3.5F : 2.5F;
            if (!(var11.weight(var4.getId()) < 1.0F)) {
               ExecutionScript.Frame var16 = FLPVExecutionClient.frame(var11, var7, reach(var11));
               double[] var17 = var16.killer.in(var16.grip);
               double[] var18 = FLPVExecutionClient.shift(var11, var4, var16.killer, var7);
               double[] var19 = ExecutionScript.turnY((double[])var16.blade.clone(), -var16.killer.turn);
               double[] var20 = ExecutionScript.turnY((double[])var16.width.clone(), -var16.killer.turn);
               Vector3f var21 = new Vector3f((float)var19[0], (float)var19[1], (float)var19[2]).normalize();
               Vector3f var22 = new Vector3f((float)(-var20[0]), (float)(-var20[1]), (float)(-var20[2]));
               var22.fma(-var22.dot(var21), var21).normalize();
               var1.pushPose();
               var1.translate((var17[0] + var18[0]) / 16.0, (var17[1] + var18[1]) / 16.0, (var17[2] + var18[2]) / 16.0);
               var1.mulPose(new Quaternionf().setFromNormalized(new Matrix3f(var22, var21, new Vector3f(var22).cross(var21))));
               var1.scale(var14, var14, var14);
               var1.translate(0.0F, 0.5F - var15 / 16.0F, 0.0F);

               try {
                  Minecraft.getInstance()
                     .getItemRenderer()
                     .renderStatic(var12, ItemDisplayContext.NONE, var3, OverlayTexture.NO_OVERLAY, var1, var2, var4.level(), var4.getId());
               } catch (Throwable var24) {
               }

               var1.popPose();
            }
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
               SafeLayer.add(var5, new FLPVExecutionKnifeLayer(var5));
            }
         }
      }
   }
}
