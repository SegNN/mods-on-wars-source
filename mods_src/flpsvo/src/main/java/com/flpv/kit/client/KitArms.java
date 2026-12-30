package com.flpv.kit.client;

import com.flpv.client.couple.RingLayer;
import com.flpv.client.look.SideBand;
import com.flpv.client.view.DrawFaults;
import com.flpv.kit.KitSlot;
import com.flpv.kit.KitWearItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import software.bernie.geckolib.renderer.GeoArmorRenderer;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public final class KitArms {
   private static final KitSlot[] WORN = new KitSlot[]{KitSlot.JACKET, KitSlot.GLOVES, KitSlot.WATCH};
   private static final String[] WARBORN = new String[]{"uniform", "shoulderpads"};
   private static final float[] HERE = new float[]{0.0F, 0.0F, 0.0F};
   private static int only;
   private static PlayerModel<AbstractClientPlayer> wide;
   private static PlayerModel<AbstractClientPlayer> slim;

   private KitArms() {
   }

   public static int only() {
      return only;
   }

   public static void draw(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, HumanoidModel<?> var4, boolean var5) {
      if (only == 0 && !var3.isInvisible()) {
         only = var5 ? 1 : -1;

         try {
            if (var5) {
               RingLayer.arm(var0, var1, var2, var3, var4);
            }

            Optional var6 = CuriosApi.getCuriosInventory(var3).resolve();
            if (var6.isPresent()) {
               uniform(var0, var1, var2, var3, var4, (ICuriosItemHandler)var6.get());

               for (KitSlot var10 : WORN) {
                  Optional var11 = ((ICuriosItemHandler)var6.get()).getStacksHandler(var10.curio);
                  if (!var11.isEmpty() && ((ICurioStacksHandler)var11.get()).getSlots() >= 1) {
                     ItemStack var12 = ((ICurioStacksHandler)var11.get()).getStacks().getStackInSlot(0);
                     if (var12.getItem() instanceof KitWearItem) {
                        KitArmorRenderer var13 = KitClientItems.bodyRenderer(var12.getItem());
                        if (var13 != null && !DrawFaults.rests(var10.curio)) {
                           try {
                              var13.renderAttached(copy(var0), var1, var2, var3, var4, EquipmentSlot.CHEST, var12, HERE, false, false);
                           } catch (Throwable var19) {
                              DrawFaults.failed(var10.curio, var19);
                           }
                        }
                     }
                  }
               }
            }

            armor("chest", var0, var1, var2, var3, var4, var3.getItemBySlot(EquipmentSlot.CHEST));
            SideBand.arm(var0, var1, var2, var3, var4, var5);
            Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
         } catch (Throwable var20) {
            DrawFaults.failed("arms", var20);
         } finally {
            only = 0;
         }
      }
   }

   static void uniform(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, HumanoidModel<?> var4, ICuriosItemHandler var5) {
      for (String var9 : WARBORN) {
         Optional var10 = var5.getStacksHandler(var9);
         if (var10.isPresent() && ((ICurioStacksHandler)var10.get()).getSlots() > 0) {
            armor(var9, var0, var1, var2, var3, var4, ((ICurioStacksHandler)var10.get()).getStacks().getStackInSlot(0));
         }
      }
   }

   public static void atShoulder(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, boolean var4) {
      PlayerModel var5 = plain("slim".equals(var3.getModelName()));
      var0.pushPose();
      ModelPart var6 = var4 ? var5.rightArm : var5.leftArm;
      var0.translate(-var6.x / 16.0F, -var6.y / 16.0F, -var6.z / 16.0F);
      draw(var0, var1, var2, var3, var5, var4);
      var0.popPose();
   }

   public static void arm(PoseStack var0, MultiBufferSource var1, int var2, AbstractClientPlayer var3, boolean var4) {
      PlayerModel var5 = plain("slim".equals(var3.getModelName()));
      ResourceLocation var6 = var3.getSkinTextureLocation();
      part(var4 ? var5.rightArm : var5.leftArm, var0, var1.getBuffer(RenderType.entitySolid(var6)), var2);
      if (!sleeved(var3) && var3.isModelPartShown(var4 ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE)) {
         part(var4 ? var5.rightSleeve : var5.leftSleeve, var0, var1.getBuffer(RenderType.entityTranslucent(var6)), var2);
      }

      atShoulder(var0, var1, var2, var3, var4);
   }

   public static boolean sleeved(AbstractClientPlayer var0) {
      return KitBodyRender.wearsJacket(var0);
   }

   private static void part(ModelPart var0, PoseStack var1, VertexConsumer var2, int var3) {
      var0.setPos(0.0F, 0.0F, 0.0F);
      var0.render(var1, var2, var3, OverlayTexture.NO_OVERLAY);
      var0.resetPose();
   }

   private static PoseStack copy(PoseStack var0) {
      PoseStack var1 = new PoseStack();
      var1.last().pose().set(var0.last().pose());
      var1.last().normal().set(var0.last().normal());
      return var1;
   }

   private static void armor(String var0, PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, HumanoidModel<?> var5, ItemStack var6) {
      if (!var6.isEmpty() && !DrawFaults.rests(var0)) {
         try {
            if (IClientItemExtensions.of(var6).getHumanoidArmorModel(var4, var6, EquipmentSlot.CHEST, var5) instanceof GeoArmorRenderer var8) {
               var8.renderToBuffer(copy(var1), var2.getBuffer(RenderType.armorCutoutNoCull(var4.getSkinTextureLocation())), var3, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            }
         } catch (Throwable var9) {
            DrawFaults.failed(var0, var9);
         }
      }
   }

   public static PlayerModel<AbstractClientPlayer> plain(boolean var0) {
      PlayerModel var1 = var0 ? slim : wide;
      if (var1 == null) {
         var1 = new PlayerModel(LayerDefinition.create(PlayerModel.createMesh(CubeDeformation.NONE, var0), 64, 64).bakeRoot(), var0);
         var1.young = false;
         if (var0) {
            slim = var1;
         } else {
            wide = var1;
         }
      }

      return var1;
   }
}
