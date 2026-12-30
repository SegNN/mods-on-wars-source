package com.flpv.ragdoll.client;

import com.flpv.client.render.FLPVPlainModels;
import com.flpv.convoy.bot.client.BotDress;
import com.flpv.ragdoll.api.BonePart;
import com.flpv.ragdoll.entity.RagdollEntity;
import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlot.Type;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DyeableLeatherItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ForgeHooksClient;
import org.joml.Quaternionf;

public class RagdollRenderer extends EntityRenderer<RagdollEntity> {
   private static final float PART_SCALE = 0.9375F;
   private static final BonePart[] SLOTS_HEAD = new BonePart[]{BonePart.HEAD};
   private static final BonePart[] SLOTS_CHEST = new BonePart[]{BonePart.TORSO, BonePart.ARM_LEFT, BonePart.ARM_RIGHT};
   private static final BonePart[] SLOTS_LEGS = new BonePart[]{BonePart.TORSO, BonePart.LEG_LEFT, BonePart.LEG_RIGHT};
   private static final BonePart[] SLOTS_FEET = new BonePart[]{BonePart.LEG_LEFT, BonePart.LEG_RIGHT};
   private static final BonePart[] SLOTS_EMPTY = new BonePart[0];
   private static final Vec3 OFFSET_HEAD = new Vec3(0.0, 0.25, 0.0);
   private static final Vec3 OFFSET_TORSO = new Vec3(0.0, -0.375, 0.0);
   private static final Vec3 OFFSET_ARM_LEFT = new Vec3(-0.0625, -0.25, 0.0);
   private static final Vec3 OFFSET_ARM_RIGHT = new Vec3(0.0625, -0.25, 0.0);
   private static final Vec3 OFFSET_LEG = new Vec3(0.0, -0.375, 0.0);
   private final RagdollModel defaultModel;
   private final RagdollModel slimModel;
   private final Map<EquipmentSlot, HumanoidModel<RagdollEntity>> innerArmorModels = new EnumMap<>(EquipmentSlot.class);
   private final Map<EquipmentSlot, HumanoidModel<RagdollEntity>> outerArmorModels = new EnumMap<>(EquipmentSlot.class);

   public RagdollRenderer(Context var1) {
      super(var1);
      this.defaultModel = new RagdollModel(FLPVPlainModels.player(false));
      this.slimModel = new RagdollModel(FLPVPlainModels.player(true));
      HumanoidModel var2 = new HumanoidModel(var1.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR));
      HumanoidModel var3 = new HumanoidModel(var1.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));

      for (EquipmentSlot var7 : EquipmentSlot.values()) {
         if (var7.getType() == Type.ARMOR) {
            this.innerArmorModels.put(var7, var2);
            this.outerArmorModels.put(var7, var3);
         }
      }
   }

   public ResourceLocation getTextureLocation(RagdollEntity var1) {
      GameProfile var2 = var1.ownerProfile();
      UUID var3 = var2 != null ? var2.getId() : null;
      String var4 = var1.getOwnerName();
      return RagdollSkinHelper.getSkin(var3, var4);
   }

   private boolean isSlim(RagdollEntity var1) {
      GameProfile var2 = var1.ownerProfile();
      UUID var3 = var2 != null ? var2.getId() : null;
      String var4 = var1.getOwnerName();
      return RagdollSkinHelper.isSlim(var3, var4);
   }

   private static Vec3 boneMeshOffset(BonePart var0) {
      if (var0 == BonePart.HEAD) {
         return OFFSET_HEAD;
      } else if (var0 == BonePart.TORSO) {
         return OFFSET_TORSO;
      } else if (var0 == BonePart.ARM_LEFT) {
         return OFFSET_ARM_LEFT;
      } else if (var0 == BonePart.ARM_RIGHT) {
         return OFFSET_ARM_RIGHT;
      } else {
         return var0 != BonePart.LEG_LEFT && var0 != BonePart.LEG_RIGHT ? Vec3.ZERO : OFFSET_LEG;
      }
   }

   public void render(RagdollEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      InterpolatedPose var7 = ClientRagdollPoses.get(var1.getId());
      if (var7 != null && !var7.isStale()) {
         float var8 = var7.alpha();
         BotDress var9 = BotDress.onBody(var1);
         RagdollModel var10 = var9 == null && this.isSlim(var1) ? this.slimModel : this.defaultModel;
         ResourceLocation var11 = var9 != null ? var9.skin() : this.getTextureLocation(var1);
         VertexConsumer var12 = var5.getBuffer(RenderType.entityCutoutNoCull(var11));
         VertexConsumer var13 = var5.getBuffer(RenderType.entityTranslucent(var11));
         Vec3 var14 = var1.position();
         int var15 = LevelRenderer.getLightColor(var1.level(), BlockPos.containing(var14.x, var14.y + 0.6, var14.z));
         int var16 = Math.max(var6, var15);
         if ((var16 & 65535) < 32 && var16 >> 16 < 32) {
            var16 = Math.max(var16, 4194368);
         }

         for (BonePart var20 : BonePart.values()) {
            Vec3 var21 = var7.position(var8, var20.index());
            Quaternionf var22 = var7.rotation(var8, var20.index());
            Vec3 var23 = boneMeshOffset(var20);
            if (var9 != null) {
               BotDress.bone(var20, var21.x - var14.x, var21.y - var14.y, var21.z - var14.z, var22, var23);
            }

            var4.pushPose();
            var4.translate(var21.x - var14.x, var21.y - var14.y, var21.z - var14.z);
            var4.mulPose(var22);
            var4.translate(var23.x, var23.y, var23.z);
            var4.scale(0.9375F, 0.9375F, 0.9375F);
            ModelPart var24 = var10.getPart(var20);
            if (var24 != null) {
               var24.setPos(0.0F, 0.0F, 0.0F);
               var24.setRotation(0.0F, 0.0F, 0.0F);
               var24.render(var4, var12, var16, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            }

            ModelPart var25 = var10.getOuterPart(var20);
            if (var25 != null && (var9 == null || var9.bare(var20))) {
               var25.setPos(0.0F, 0.0F, 0.0F);
               var25.setRotation(0.0F, 0.0F, 0.0F);
               var25.render(var4, var13, var16, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F);
            }

            var4.popPose();
         }

         this.renderArmor(var1, var7, var8, var4, var5, var16, var14);
         if (var9 != null) {
            var9.drawBody(var4, var5, var16, var1, 0.9375F);
         }

         super.render(var1, var2, var3, var4, var5, var6);
      }
   }

   private void renderHeldItems(RagdollEntity var1, InterpolatedPose var2, float var3, PoseStack var4, MultiBufferSource var5, int var6, Vec3 var7) {
      ItemStack var8 = var1.getItemBySlot(EquipmentSlot.MAINHAND);
      if (!var8.isEmpty()) {
         this.renderItemOnBone(
            var8, BonePart.ARM_RIGHT, new Vec3(0.0, -0.3, 0.1), var2, var3, var4, var5, var6, var7, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
         );
      }

      ItemStack var9 = var1.getItemBySlot(EquipmentSlot.OFFHAND);
      if (!var9.isEmpty()) {
         this.renderItemOnBone(var9, BonePart.ARM_LEFT, new Vec3(0.0, -0.3, 0.1), var2, var3, var4, var5, var6, var7, ItemDisplayContext.THIRD_PERSON_LEFT_HAND);
      }
   }

   private void renderItemOnBone(
      ItemStack var1,
      BonePart var2,
      Vec3 var3,
      InterpolatedPose var4,
      float var5,
      PoseStack var6,
      MultiBufferSource var7,
      int var8,
      Vec3 var9,
      ItemDisplayContext var10
   ) {
      Vec3 var11 = var4.position(var5, var2.index());
      Quaternionf var12 = var4.rotation(var5, var2.index());
      var6.pushPose();
      var6.translate(var11.x - var9.x, var11.y - var9.y, var11.z - var9.z);
      var6.mulPose(var12);
      var6.translate(var3.x, var3.y, var3.z);
      var6.mulPose(Axis.XP.rotationDegrees(-90.0F));
      Minecraft.getInstance().getItemRenderer().renderStatic(var1, var10, var8, OverlayTexture.NO_OVERLAY, var6, var7, this.entityLevel(var9), 0);
      var6.popPose();
   }

   private void renderArmor(RagdollEntity var1, InterpolatedPose var2, float var3, PoseStack var4, MultiBufferSource var5, int var6, Vec3 var7) {
      for (EquipmentSlot var11 : EquipmentSlot.values()) {
         if (var11.getType() == Type.ARMOR) {
            ItemStack var12 = var1.getItemBySlot(var11);
            if (!var12.isEmpty() && var12.getItem() instanceof ArmorItem var13) {
               HumanoidModel var35 = var11 == EquipmentSlot.LEGS ? this.innerArmorModels.get(var11) : this.outerArmorModels.get(var11);
               if (var35 != null) {
                  String var15 = var13.getMaterial().getName();
                  String var16 = "minecraft";
                  int var17 = var15.indexOf(58);
                  if (var17 != -1) {
                     var16 = var15.substring(0, var17);
                     var15 = var15.substring(var17 + 1);
                  }

                  int var18 = var11 == EquipmentSlot.LEGS ? 2 : 1;
                  String var19 = var16 + ":textures/models/armor/" + var15 + "_layer_" + var18 + ".png";
                  String var20 = ForgeHooksClient.getArmorTexture(var1, var12, var19, var11, null);
                  if (var20 != null) {
                     ResourceLocation var21 = ResourceLocation.tryParse(var20);
                     if (var21 == null && var20.contains(":")) {
                        String[] var22 = var20.split(":", 2);
                        String var23 = var22[1].replace(":", "/");
                        var21 = ResourceLocation.tryParse(var22[0] + ":" + var23);
                     }

                     if (var21 != null && Minecraft.getInstance().getResourceManager().getResource(var21).isPresent()) {
                        float var36 = 1.0F;
                        float var37 = 1.0F;
                        float var24 = 1.0F;
                        if (var13 instanceof DyeableLeatherItem var25) {
                           int var26 = var25.getColor(var12);
                           if (var26 != -1) {
                              var36 = (var26 >> 16 & 0xFF) / 255.0F;
                              var37 = (var26 >> 8 & 0xFF) / 255.0F;
                              var24 = (var26 & 0xFF) / 255.0F;
                           }
                        }

                        try {
                           VertexConsumer var38 = var5.getBuffer(RenderType.armorCutoutNoCull(var21));

                           for (BonePart var29 : this.bonesForSlot(var11)) {
                              Vec3 var30 = var2.position(var3, var29.index());
                              Quaternionf var31 = var2.rotation(var3, var29.index());
                              Vec3 var32 = boneMeshOffset(var29);
                              var4.pushPose();
                              var4.translate(var30.x - var7.x, var30.y - var7.y, var30.z - var7.z);
                              var4.mulPose(var31);
                              var4.translate(var32.x, var32.y, var32.z);
                              var4.scale(0.9375F, 0.9375F, 0.9375F);
                              ModelPart var33 = this.getArmorModelPart(var35, var29);
                              if (var33 != null) {
                                 var33.setPos(0.0F, 0.0F, 0.0F);
                                 var33.setRotation(0.0F, 0.0F, 0.0F);
                                 var33.render(var4, var38, var6, OverlayTexture.NO_OVERLAY, var36, var37, var24, 1.0F);
                              }

                              var4.popPose();
                           }
                        } catch (Throwable var34) {
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private BonePart[] bonesForSlot(EquipmentSlot var1) {
      if (var1 == EquipmentSlot.HEAD) {
         return SLOTS_HEAD;
      } else if (var1 == EquipmentSlot.CHEST) {
         return SLOTS_CHEST;
      } else if (var1 == EquipmentSlot.LEGS) {
         return SLOTS_LEGS;
      } else {
         return var1 == EquipmentSlot.FEET ? SLOTS_FEET : SLOTS_EMPTY;
      }
   }

   private ModelPart getArmorModelPart(HumanoidModel<?> var1, BonePart var2) {
      if (var2 == BonePart.HEAD) {
         return var1.head;
      } else if (var2 == BonePart.TORSO) {
         return var1.body;
      } else if (var2 == BonePart.ARM_LEFT) {
         return var1.leftArm;
      } else if (var2 == BonePart.ARM_RIGHT) {
         return var1.rightArm;
      } else if (var2 == BonePart.LEG_LEFT) {
         return var1.leftLeg;
      } else {
         return var2 == BonePart.LEG_RIGHT ? var1.rightLeg : null;
      }
   }

   private Level entityLevel(Vec3 var1) {
      return Minecraft.getInstance().level;
   }
}
