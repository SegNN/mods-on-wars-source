package com.flpv.client.patch;

import com.flpv.client.SafeLayer;
import com.flpv.client.face.SeatFollow;
import com.flpv.kit.KitAnchor;
import com.flpv.kit.KitArmorItem;
import com.flpv.kit.client.KitGhillieFit;
import com.flpv.kit.client.KitMounts;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import com.mojang.math.Axis;
import java.lang.reflect.Method;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;

public final class FLPVPatchLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   static final Map<String, FLPVPatchLayer.Spot> SPOTS = Map.ofEntries(
      Map.entry("armor_s32_carrier", new FLPVPatchLayer.Spot(0.0F, 21.25F, -3.24F, 2.6F, 0.0F, 3.04F)),
      Map.entry("beta7", new FLPVPatchLayer.Spot(0.0F, 21.6F, -3.6F, 2.6F, 0.0F, 3.4F)),
      Map.entry("beta7_ash", new FLPVPatchLayer.Spot(0.0F, 21.25F, -4.34F, 3.0F, 0.0F, 3.1F)),
      Map.entry("beta7_slate", new FLPVPatchLayer.Spot(0.0F, 21.25F, -4.34F, 3.0F, 0.0F, 3.1F)),
      Map.entry("elite_frontline_nato_armor", new FLPVPatchLayer.Spot(0.0F, 20.9F, -3.9F, 2.6F, 0.0F, 3.2F)),
      Map.entry("elite_frontline_russian_armor", new FLPVPatchLayer.Spot(0.0F, 21.3F, -3.6F, 2.6F, 0.0F, 3.4F)),
      Map.entry("frontline_nato_armor", new FLPVPatchLayer.Spot(0.0F, 21.35F, -3.2F, 2.6F, 0.0F, 3.0F)),
      Map.entry("frontline_nato_armor_2", new FLPVPatchLayer.Spot(0.0F, 21.6F, -3.6F, 2.6F, 0.0F, 3.4F)),
      Map.entry("frontline_nato_armor_2_maskalat", new FLPVPatchLayer.Spot(0.0F, 21.6F, -3.6F, 2.6F, 0.0F, 4.0F)),
      Map.entry("frontline_russian_armor", new FLPVPatchLayer.Spot(0.0F, 21.4F, -3.0F, 2.6F, 0.0F, 3.0F)),
      Map.entry("frontline_russian_armor_2", new FLPVPatchLayer.Spot(0.0F, 21.2F, -3.7F, 2.6F, 0.0F, 3.5F)),
      Map.entry("frontline_russian_armor_2_maskalat", new FLPVPatchLayer.Spot(0.0F, 21.2F, -3.7F, 2.6F, 0.0F, 4.1F)),
      Map.entry("fsb_soldier", new FLPVPatchLayer.Spot(0.0F, 21.25F, -2.12F, 3.0F, 0.0F, 2.12F)),
      Map.entry("fsb_uniform", new FLPVPatchLayer.Spot(0.0F, 21.25F, -2.12F, 3.0F, 0.0F, 2.12F)),
      Map.entry("ghillie_snow", new FLPVPatchLayer.Spot(0.0F, 21.5F, -2.45F, 2.6F, 0.0F, 3.0F)),
      Map.entry("ghillie_white", new FLPVPatchLayer.Spot(0.0F, 21.5F, -2.45F, 2.6F, 0.0F, 3.0F)),
      Map.entry("insurgency_commander", new FLPVPatchLayer.Spot(0.0F, 21.25F, -5.09F, 3.0F, 0.0F, 4.11F)),
      Map.entry("insurgency_shturmovik", new FLPVPatchLayer.Spot(0.0F, 21.25F, -5.09F, 3.0F, 0.0F, 4.11F)),
      Map.entry("killa", new FLPVPatchLayer.Spot(0.0F, 20.5F, -4.11F, 3.0F, 0.0F, 3.04F)),
      Map.entry("mashinegunner_ru", new FLPVPatchLayer.Spot(0.0F, 21.5F, -3.8F, 2.6F, -12.5F, 3.04F)),
      Map.entry("razvetchik", new FLPVPatchLayer.Spot(0.0F, 21.5F, -3.8F, 2.6F, -12.5F, 3.04F)),
      Map.entry("shturmovik_ru", new FLPVPatchLayer.Spot(0.0F, 21.5F, -3.78F, 2.6F, -12.5F, 3.04F)),
      Map.entry("shturmovikv2", new FLPVPatchLayer.Spot(0.0F, 21.5F, -3.75F, 2.6F, -12.5F, 3.04F)),
      Map.entry("squad_lider_ru", new FLPVPatchLayer.Spot(0.0F, 21.5F, -3.8F, 2.6F, -12.5F, 3.04F)),
      Map.entry("nato_mg", new FLPVPatchLayer.Spot(-1.0F, 20.0F, -3.04F, 3.0F, 0.0F, 3.04F)),
      Map.entry("nato_mg_woodland", new FLPVPatchLayer.Spot(-1.0F, 20.0F, -3.04F, 3.0F, 0.0F, 3.04F)),
      Map.entry("nato_shturmovik2", new FLPVPatchLayer.Spot(-1.0F, 20.0F, -3.04F, 3.0F, 0.0F, 3.04F)),
      Map.entry("nato_shturmovik2_woodland", new FLPVPatchLayer.Spot(-1.0F, 20.0F, -3.04F, 3.0F, 0.0F, 3.04F)),
      Map.entry("nato_sqad_leader", new FLPVPatchLayer.Spot(-1.0F, 20.0F, -3.04F, 3.0F, 0.0F, 3.04F)),
      Map.entry("nato_sqad_leader_woodland", new FLPVPatchLayer.Spot(-1.0F, 20.0F, -3.04F, 3.0F, 0.0F, 3.04F)),
      Map.entry("nato_ukr", new FLPVPatchLayer.Spot(-1.0F, 20.0F, -3.04F, 3.0F, 0.0F, 3.04F)),
      Map.entry("nato_ukr_woodland", new FLPVPatchLayer.Spot(-1.0F, 20.0F, -3.04F, 3.0F, 0.0F, 3.04F)),
      Map.entry("nato_shturmovik", new FLPVPatchLayer.Spot(0.0F, 20.75F, -4.19F, 3.0F, 0.0F, 3.04F)),
      Map.entry("nato_shturmovik_woodland", new FLPVPatchLayer.Spot(0.0F, 20.75F, -4.19F, 3.0F, 0.0F, 3.04F)),
      Map.entry("soviet_officer", new FLPVPatchLayer.Spot(0.0F, 21.25F, -2.34F, 3.0F, 0.0F, 2.34F)),
      Map.entry("soviet_soldier", new FLPVPatchLayer.Spot(-2.5F, 21.5F, -2.34F, 3.0F, 0.0F, 2.45F)),
      Map.entry("soviet_uniform", new FLPVPatchLayer.Spot(0.0F, 21.25F, -2.31F, 3.0F, 0.0F, 2.28F)),
      Map.entry("sso_machine_gunner", new FLPVPatchLayer.Spot(0.0F, 21.0F, -3.29F, 3.0F, 0.0F, 3.29F)),
      Map.entry("sso_sniper_lvl1", new FLPVPatchLayer.Spot(0.0F, 21.0F, -3.29F, 3.0F, 0.0F, 5.75F)),
      Map.entry("sso_soldier", new FLPVPatchLayer.Spot(0.0F, 21.0F, -4.15F, 3.0F, 5.0F, 3.29F)),
      Map.entry("sso_squad_leader", new FLPVPatchLayer.Spot(0.0F, 21.0F, -4.15F, 3.0F, 5.0F, 3.29F)),
      Map.entry("tagilla", new FLPVPatchLayer.Spot(0.0F, 21.75F, -2.84F, 2.6F, 0.0F, 2.81F)),
      Map.entry("tactical_vest", new FLPVPatchLayer.Spot(2.6F, 21.0F, -2.32F, 2.6F, 0.0F, 2.32F)),
      Map.entry("armor_6b13", new FLPVPatchLayer.Spot(0.0F, 21.4F, -2.84F, 3.4F, 5.0F, 3.06F)),
      Map.entry("armor_6b23", new FLPVPatchLayer.Spot(0.0F, 21.4F, -2.84F, 3.4F, 5.0F, 3.06F)),
      Map.entry("scpc_armor", new FLPVPatchLayer.Spot(0.0F, 21.5F, -3.1F, 2.8F, 0.0F, 4.08F)),
      Map.entry("iba_armor", new FLPVPatchLayer.Spot(0.0F, 20.8F, -3.06F, 3.0F, 0.0F, 3.08F)),
      Map.entry("iotv_armor", new FLPVPatchLayer.Spot(0.5F, 19.65F, -4.66F, 2.8F, 0.0F, 4.08F)),
      Map.entry("plate_carrier_sso", new FLPVPatchLayer.Spot(0.0F, 21.25F, -3.24F, 2.6F, 0.0F, 3.04F))
   );
   private static final Map<Item, Optional<FLPVPatchLayer.Spot>> BY_ITEM = new IdentityHashMap<>();
   private static Method armorTypeGetter;
   private static boolean armorTypeLooked;
   private static String preview;
   private static final Map<Item, Optional<String>> GEO = new IdentityHashMap<>();
   private static final float[] FORWARD = new float[]{1.0F, 0.0F, 0.0F};
   private static final float[] SIDEWAYS = new float[]{0.0F, 0.0F, 1.0F};
   private static final float[] FRONT = new float[]{0.0F, 0.0F, -1.0F};
   static final float[] BACK = new float[]{0.0F, 0.0F, 1.0F};
   private static final float[][] FACES = new float[][]{FRONT, BACK, {1.0F, 0.0F, 0.0F}, {-1.0F, 0.0F, 0.0F}};
   public static float[] previewAt;
   public static final float ARM_SIZE = 2.6F;
   public static final float ARM_OUT = 0.6F;

   public FLPVPatchLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1) {
      super(var1);
   }

   public static void setPreview(String var0) {
      preview = var0;
   }

   public static boolean wearsPatchVest(Player var0) {
      return var0 != null && spot(var0.getItemBySlot(EquipmentSlot.CHEST)) != null;
   }

   static void out(PoseStack var0, ItemStack var1, float var2, float var3, float var4, float[] var5, float var6, float var7) {
      String var8 = GEO.computeIfAbsent(var1.getItem(), var0x -> Optional.ofNullable(KitMounts.geoOf(var0x))).orElse(null);
      var0.translate(
         0.0F,
         0.0F,
         -(
               PatchFit.lift(var8, var2, var3, var4, var5, var5[0] == 0.0F ? FORWARD : SIDEWAYS, var6, var7)
                  + KitGhillieFit.over(var1, var2, var3, var5, var6, var7)
            )
            / 16.0F
      );
   }

   static float[] front(float var0) {
      return var0 == 0.0F ? FRONT : new float[]{0.0F, (float)Math.sin(Math.toRadians(var0)), -((float)Math.cos(Math.toRadians(var0)))};
   }

   static FLPVPatchLayer.Spot spot(ItemStack var0) {
      if (var0.isEmpty()) {
         return null;
      } else {
         Item var1 = var0.getItem();
         Optional var2 = BY_ITEM.get(var1);
         if (var2 == null) {
            var2 = Optional.ofNullable(lookUp(var1));
            BY_ITEM.put(var1, var2);
         }

         return (FLPVPatchLayer.Spot)var2.orElse(null);
      }
   }

   private static FLPVPatchLayer.Spot kitSpot(Item var0) {
      if (var0 instanceof KitArmorItem var1 && var1.getType() == Type.CHESTPLATE) {
         Map var2 = KitMounts.vest(KitMounts.geoOf(var0));
         float[] var3 = (float[])var2.get(KitAnchor.PATCH_CHEST);
         float[] var4 = (float[])var2.get(KitAnchor.PATCH_BACK);
         return new FLPVPatchLayer.Spot(0.0F, var3 != null ? var3[1] : 21.35F, var3 != null ? var3[2] : -3.2F, 2.6F, 0.0F, var4 != null ? var4[2] : 3.0F);
      } else {
         return null;
      }
   }

   public static float[] box(ItemStack var0) {
      FLPVPatchLayer.Spot var1 = spot(var0);
      return var1 == null ? null : new float[]{var1.z(), Math.max(2.4F, var1.back()), 4.6F};
   }

   static float[] placed(ItemStack var0) {
      CompoundTag var1 = var0.getTagElement("FlpvPatchAt");
      return var1 == null ? null : new float[]{var1.getFloat("x"), var1.getFloat("y"), var1.getFloat("z"), var1.getByte("f")};
   }

   private static FLPVPatchLayer.Spot lookUp(Item var0) {
      FLPVPatchLayer.Spot var1 = kitSpot(var0);
      if (var1 != null) {
         return var1;
      } else {
         ResourceLocation var2 = ForgeRegistries.ITEMS.getKey(var0);
         if (var2 != null && "fracturepoint".equals(var2.getNamespace())) {
            if (var0 instanceof ArmorItem var3 && var3.getType() != Type.CHESTPLATE) {
               return null;
            } else {
               String var6 = null;

               try {
                  if (!armorTypeLooked) {
                     armorTypeLooked = true;
                     armorTypeGetter = Class.forName("com.raiiiden.warborn.common.item.WBArmorItem").getMethod("getArmorType");
                  }

                  if (armorTypeGetter != null && armorTypeGetter.getDeclaringClass().isInstance(var0)) {
                     var6 = (String)armorTypeGetter.invoke(var0);
                  }
               } catch (Throwable var5) {
               }

               FLPVPatchLayer.Spot var4 = var6 == null ? null : SPOTS.get(var6);
               if (var4 == null) {
                  var4 = SPOTS.get(var2.getPath().replace("_chestplate", ""));
               }

               return var4;
            }
         } else {
            return null;
         }
      }
   }

   static String patchOf(ItemStack var0) {
      if (var0.hasTag() && var0.getTag().contains("WarbornPatches", 9)) {
         ListTag var1 = var0.getTag().getList("WarbornPatches", 8);
         return var1.isEmpty() ? null : var1.getString(0);
      } else {
         return null;
      }
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      if (!var4.isInvisible() && !var4.isSpectator()) {
         if (!(var4.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) > 4096.0)) {
            ItemStack var11 = var4.getItemBySlot(EquipmentSlot.CHEST);
            FLPVPatchLayer.Spot var12 = spot(var11);
            if (var12 != null) {
               String var13 = preview != null && var4 == Minecraft.getInstance().player ? preview : patchOf(var11);
               if (var13 != null && !var13.isBlank()) {
                  float[] var14 = var4 == Minecraft.getInstance().player && previewAt != null ? previewAt : placed(var11);
                  put(var1, var2, var3, var4, (PlayerModel<AbstractClientPlayer>)this.getParentModel(), var11, var12, var13, var14, "slim".equals(var4.getModelName()));
               }
            }
         }
      }
   }

   public static void onBody(PoseStack var0, MultiBufferSource var1, int var2, PlayerModel<AbstractClientPlayer> var3, ItemStack var4, boolean var5) {
      FLPVPatchLayer.Spot var6 = spot(var4);
      String var7 = var6 == null ? null : patchOf(var4);
      if (var7 != null && !var7.isBlank()) {
         put(var0, var1, var2, null, var3, var4, var6, var7, placed(var4), var5);
      }
   }

   private static void put(
      PoseStack var0,
      MultiBufferSource var1,
      int var2,
      AbstractClientPlayer var3,
      PlayerModel<AbstractClientPlayer> var4,
      ItemStack var5,
      FLPVPatchLayer.Spot var6,
      String var7,
      float[] var8,
      boolean var9
   ) {
      ResourceLocation var10 = FLPVPatchManager.armorTexture(var7);
      var0.pushPose();
      float var11 = var6.width() / 32.0F;
      if (var8 != null && var8[3] >= 4.0F) {
         boolean var15 = (int)var8[3] == 4;
         if (!SeatFollow.to(var3, var0, var15 ? var4.rightArm : var4.leftArm, var15 ? 0 : 1)) {
            var0.popPose();
            return;
         }

         float var13 = (var9 ? 2.0F : 3.0F) + 0.6F + KitGhillieFit.overSleeve(var5);
         float var14 = Math.max(4.2F, 22.0F - var8[1]);
         var0.translate((var15 ? -var13 : var13) / 16.0F, var14 / 16.0F, Mth.clamp(var8[2], -1.5F, 1.5F) / 16.0F);
         var0.mulPose(Axis.YP.rotationDegrees(var15 ? 90.0F : -90.0F));
         var11 = 0.08125F;
      } else {
         if (!SeatFollow.to(var3, var0, var4.body, 4)) {
            var0.popPose();
            return;
         }

         if (var8 != null) {
            var0.translate(-var8[0] / 16.0F, (24.0F - var8[1]) / 16.0F, var8[2] / 16.0F);
            int var12 = (int)var8[3];
            if (var12 == 1) {
               var0.mulPose(Axis.YP.rotationDegrees(180.0F));
            } else if (var12 == 2) {
               var0.mulPose(Axis.YP.rotationDegrees(-90.0F));
            } else if (var12 == 3) {
               var0.mulPose(Axis.YP.rotationDegrees(90.0F));
            }

            out(var0, var5, -var8[0], var8[1], var8[2], FACES[Math.max(0, Math.min(3, var12))], var6.width() / 2.0F, var6.width() * 0.34F);
         } else {
            var0.translate(-var6.x() / 16.0F, (24.0F - var6.y()) / 16.0F, var6.z() / 16.0F);
            if (var6.lean() != 0.0F) {
               var0.mulPose(Axis.XP.rotationDegrees(-var6.lean()));
            }

            out(var0, var5, -var6.x(), var6.y(), var6.z(), front(var6.lean()), var6.width() / 2.0F, var6.width() * 0.34F);
         }
      }

      VertexConsumer var16 = var1.getBuffer(RenderType.entityCutoutNoCull(var10));
      Matrix4f var17 = var0.last().pose();
      Pose var18 = var0.last();
      vertex(var16, var17, var18, -var11, -var11, 0.0F, 0.0F, var2);
      vertex(var16, var17, var18, -var11, var11, 0.0F, 1.0F, var2);
      vertex(var16, var17, var18, var11, var11, 1.0F, 1.0F, var2);
      vertex(var16, var17, var18, var11, -var11, 1.0F, 0.0F, var2);
      var0.popPose();
   }

   private static void vertex(VertexConsumer var0, Matrix4f var1, Pose var2, float var3, float var4, float var5, float var6, int var7) {
      var0.vertex(var1, var3, var4, 0.0F)
         .color(255, 255, 255, 255)
         .uv(var5, var6)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var7)
         .normal(var2.normal(), 0.0F, 0.0F, -1.0F)
         .endVertex();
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
               SafeLayer.add(var5, new FLPVPatchLayer(var5));
            }
         }
      }
   }

   record Spot(float x, float y, float z, float width, float lean, float back) {
   }
}
