package com.flpv.kit.client;

import com.flpv.kit.KitCamo;
import com.flpv.kit.KitData;
import com.flpv.kit.KitModelItem;
import com.flpv.kit.KitPiece;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Arrays;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoItem;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoArmorRenderer;

public class KitArmorRenderer<T extends Item & GeoItem & KitModelItem> extends GeoArmorRenderer<T> {
   private final ResourceLocation[] textures = new ResourceLocation[KitCamo.values().length + 1];
   private KitPiece texturesOf;
   private static int lying;
   private float[] moved;
   private boolean seeThrough;

   public KitArmorRenderer() {
      super(new KitGeoModel());
   }

   public ResourceLocation getTextureLocation(T var1) {
      ItemStack var2 = this.getCurrentStack();
      KitCamo var3 = var2 == null ? null : KitData.camo(var2);
      KitPiece var4 = ((KitModelItem)var1).piece();
      if (var4 != this.texturesOf) {
         Arrays.fill(this.textures, null);
         this.texturesOf = var4;
      }

      int var5 = var3 == null ? this.textures.length - 1 : var3.ordinal();
      ResourceLocation var6 = this.textures[var5];
      return var6 != null ? var6 : (this.textures[var5] = var4.texture(var3));
   }

   public static void lying(int var0) {
      lying = var0;
   }

   public static boolean onBody() {
      return lying != 0;
   }

   protected void applyBoneVisibilityBySlot(EquipmentSlot var1) {
      super.applyBoneVisibilityBySlot(var1);
      boolean var3 = !((HumanoidModel<?>)this).body.visible && ((HumanoidModel<?>)this).leftLeg.visible != ((HumanoidModel<?>)this).rightLeg.visible;
      if (var1 == EquipmentSlot.LEGS && this.body != null) {
         this.setBoneVisible(this.body, !var3);
      }
   }

   protected void applyBaseTransformations(HumanoidModel<?> var1) {
      super.applyBaseTransformations(var1);
      boolean var2 = lying != 0 ? lying == 2 : this.currentEntity instanceof AbstractClientPlayer var3 && "slim".equals(var3.getModelName());
      float var5 = var2 ? 0.75F : 1.0F;
      if (this.leftArm != null) {
         this.leftArm.setScaleX(var5);
      }

      if (this.rightArm != null) {
         this.rightArm.setScaleX(var5);
      }

      if (this.moved != null && this.head != null) {
         shift(this.head, this.moved[0], this.moved[1], this.moved[2]);
      }

      if (var2) {
         inward(this.rightArm, 0.25F);
         inward(this.leftArm, -0.25F);
      }
   }

   private static void inward(GeoBone var0, float var1) {
      if (var0 != null) {
         shift(var0, var1, 0.0F, 0.0F);
      }
   }

   private static void shift(GeoBone var0, float var1, float var2, float var3) {
      Vector3f var4 = new Quaternionf().rotateZ(var0.getRotZ()).rotateY(var0.getRotY()).rotateX(var0.getRotX()).transform(new Vector3f(-var1, var2, var3));
      var0.setPosX(var0.getPosX() - var4.x);
      var0.setPosY(var0.getPosY() + var4.y);
      var0.setPosZ(var0.getPosZ() + var4.z);
   }

   public RenderType getRenderType(T var1, ResourceLocation var2, @Nullable MultiBufferSource var3, float var4) {
      return this.seeThrough ? RenderType.entityTranslucent(var2) : super.getRenderType(var1, var2, var3, var4);
   }

   public void renderAttached(
      PoseStack var1,
      MultiBufferSource var2,
      int var3,
      LivingEntity var4,
      HumanoidModel<?> var5,
      EquipmentSlot var6,
      ItemStack var7,
      float[] var8,
      boolean var9,
      boolean var10
   ) {
      this.renderAttached(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, false);
   }

   public void renderAttached(
      PoseStack var1,
      MultiBufferSource var2,
      int var3,
      LivingEntity var4,
      HumanoidModel<?> var5,
      EquipmentSlot var6,
      ItemStack var7,
      float[] var8,
      boolean var9,
      boolean var10,
      boolean var11
   ) {
      this.renderAttached(var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, null);
   }

   public void renderAttached(
      PoseStack var1,
      MultiBufferSource var2,
      int var3,
      LivingEntity var4,
      HumanoidModel<?> var5,
      EquipmentSlot var6,
      ItemStack var7,
      float[] var8,
      boolean var9,
      boolean var10,
      boolean var11,
      @Nullable float[] var12
   ) {
      this.prepForRender(var4, var7, var6, var5);
      Item var13 = var7.getItem();
      BakedGeoModel var14 = this.getGeoModel().getBakedModel(this.getGeoModel().getModelResource((T)var13));
      KitGeoModel.place(var14, var8, var9, var10);
      if (var12 != null) {
         KitPackFit.apply(var14, var12);
      }

      this.seeThrough = var11;
      this.moved = (var8[0] != 0.0F || var8[1] != 0.0F || var8[2] != 0.0F) && var14.getBone("kit_piece").isEmpty() ? var8 : null;

      try {
         this.renderToBuffer(var1, var2.getBuffer(RenderType.armorCutoutNoCull(this.getTextureLocation((T)var13))), var3, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
      } finally {
         this.seeThrough = false;
         this.moved = null;
         if (var12 != null) {
            KitPackFit.apply(var14, KitPackFit.JACKET);
         }
      }
   }

   public void renderRecursively(
      PoseStack var1,
      T var2,
      GeoBone var3,
      RenderType var4,
      MultiBufferSource var5,
      VertexConsumer var6,
      boolean var7,
      float var8,
      int var9,
      int var10,
      float var11,
      float var12,
      float var13,
      float var14
   ) {
      super.renderRecursively(
         var1, var2, var3, var4, var5, var6, var7, var8, var3.getName().startsWith("kit_glow") ? 15728880 : var9, var10, var11, var12, var13, var14
      );
   }

   @Nullable
   BakedGeoModel baked(Item var1) {
      return this.getGeoModel().getBakedModel(this.getGeoModel().getModelResource((T)var1));
   }
}
