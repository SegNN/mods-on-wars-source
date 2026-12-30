package com.flpv.kit.client;

import com.flpv.client.SafeLayer;
import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.gunpose.GunPoses;
import com.flpv.client.look.LookLayer;
import com.flpv.client.view.FpBody;
import com.flpv.kit.KitAnchor;
import com.flpv.kit.KitArmorItem;
import com.flpv.kit.KitData;
import com.flpv.kit.KitDonate;
import com.flpv.kit.KitModelItem;
import com.flpv.kit.KitSlot;
import com.flpv.kit.KitWearItem;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;

public class KitAttachmentLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
   private static boolean plan = !"false".equals(System.getProperty("flpv.kitPlan"));
   private static final Map<Integer, KitAttachmentLayer.Man> MEN = new HashMap<>();
   private static final KitSlot[] WORN = new KitSlot[]{
      KitSlot.JACKET, KitSlot.BELT, KitSlot.GLOVES, KitSlot.WATCH, KitSlot.FACE, KitSlot.EYES, KitSlot.BACKPACK
   };
   private static final float[] HERE = new float[]{0.0F, 0.0F, 0.0F};

   public KitAttachmentLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> var1) {
      super(var1);
   }

   public void render(
      PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, float var5, float var6, float var7, float var8, float var9, float var10
   ) {
      if (!var4.isInvisible()) {
         if (plan && var4 != Minecraft.getInstance().player && !KitBodyRender.preview && !GunPoses.gui() && !FpBody.drawing()) {
            this.planned(var1, var2, var3, var4);
         } else {
            PlayerModel var11 = (PlayerModel)this.getParentModel();
            boolean[] var12 = new boolean[]{
               var11.body.visible, var11.leftArm.visible, var11.rightArm.visible, var11.leftLeg.visible, var11.rightLeg.visible
            };
            if (KitBodyRender.preview) {
               var11.body.visible = var11.leftArm.visible = var11.rightArm.visible = var11.leftLeg.visible = var11.rightLeg.visible = true;
            }

            try {
               this.drawAll(var1, var2, var3, var4);
            } finally {
               var11.body.visible = var12[0];
               var11.leftArm.visible = var12[1];
               var11.rightArm.visible = var12[2];
               var11.leftLeg.visible = var12[3];
               var11.rightLeg.visible = var12[4];
            }
         }
      }
   }

   private void planned(PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4) {
      long var5 = var4.level().getGameTime();
      KitAttachmentLayer.Man var7 = MEN.get(var4.getId());
      if (var7 == null) {
         if (MEN.size() > 300) {
            MEN.clear();
         }

         MEN.put(var4.getId(), var7 = new KitAttachmentLayer.Man());
      }

      if (var7.tick != var5) {
         var7.parts.clear();
         var7.tick = Long.MIN_VALUE;
         look(var7.parts, var4);
         var7.tick = var5;
      }

      if (!var7.parts.isEmpty()) {
         float var8 = GunPoses.distance(var4);
         if (var7.seen < 0.0F || Math.abs(var8 - var7.seen) > 1.5F) {
            var7.seen = var8;
         }

         var8 = var7.seen;
         if (FLPVShaderPack.shadows()) {
            var8 *= 2.5F;
         }

         draw(var7.parts, var1, var2, var3, var4, (PlayerModel<AbstractClientPlayer>)this.getParentModel(), var8, FpBody.ownEyes(var4));
      }
   }

   private static int draw(
      List<KitAttachmentLayer.Hung> var0,
      PoseStack var1,
      MultiBufferSource var2,
      int var3,
      LivingEntity var4,
      PlayerModel<?> var5,
      float var6,
      boolean var7
   ) {
      int var8 = 0;

      for (int var9 = 0; var9 < var0.size(); var9++) {
         KitAttachmentLayer.Hung var10 = (KitAttachmentLayer.Hung)var0.get(var9);
         if (!(var6 > var10.far) && (!var7 || !var10.head)) {
            BakedGeoModel var11 = var10.strands == null ? null : var10.renderer.baked(var10.stack.getItem());
            if (var11 != null) {
               KitGhillieFit.lay(var11, var10.strands);
            }

            var10.renderer
               .renderAttached(var1, var2, var3, var4, var5, var10.slot, var10.stack, var10.offset, var10.mirrorX, var10.mirrorZ, var10.glass, var10.fit);
            if (var11 != null) {
               KitGhillieFit.lay(var11, KitGhillieFit.MODELLED);
            }

            var8++;
         }
      }

      return var8;
   }

   private static void look(List<KitAttachmentLayer.Hung> var0, AbstractClientPlayer var1) {
      ItemStack[] var2 = new ItemStack[WORN.length];
      Arrays.fill(var2, ItemStack.EMPTY);
      Optional var3 = CuriosApi.getCuriosInventory(var1).resolve();
      if (var3.isPresent()) {
         for (int var4 = 0; var4 < var2.length; var4++) {
            Optional var5 = ((ICuriosItemHandler)var3.get()).getStacksHandler(WORN[var4].curio);
            if (var5.isPresent() && ((ICurioStacksHandler)var5.get()).getSlots() > 0) {
               var2[var4] = ((ICurioStacksHandler)var5.get()).getStacks().getStackInSlot(0);
            }
         }
      }

      look(var0, var1.getItemBySlot(EquipmentSlot.HEAD), var1.getItemBySlot(EquipmentSlot.CHEST), var1.getItemBySlot(EquipmentSlot.LEGS), var2, LookLayer.wearsShopMask(var1));
   }

   private static void look(List<KitAttachmentLayer.Hung> var0, ItemStack var1, ItemStack var2, ItemStack var3, ItemStack[] var4, boolean var5) {
      if (KitArmorItem.takesPouches(var2)) {
         Map<KitAnchor, KitData.Part> var6 = KitData.attachments(var2);
         if (!var6.isEmpty()) {
            Map<KitAnchor, float[]> var7 = KitMounts.vest(KitMounts.geoOf(var2.getItem()));
            var6.forEach((var3x, var4x) -> {
               float[] var5x = var7.get(var3x);
               if (var5x != null) {
                  hang(var0, var2, EquipmentSlot.CHEST, var4x, var5x, var3x);
               }
            });
         }
      }

      for (int var13 = 0; var13 < WORN.length; var13++) {
         KitSlot var16 = WORN[var13];
         ItemStack var8 = var4[var13];
         if ((var16 != KitSlot.EYES || !var5 && !KitArmorItem.closed(var1))
            && (var16 != KitSlot.FACE || !hidden(var1, var8))
            && var8.getItem() instanceof KitWearItem) {
            KitArmorRenderer var9 = KitClientItems.bodyRenderer(var8.getItem());
            if (var9 != null) {
               boolean var10 = var16 == KitSlot.FACE || var16 == KitSlot.EYES;
               EquipmentSlot var11 = var10 ? EquipmentSlot.HEAD : (var16 == KitSlot.BELT ? EquipmentSlot.LEGS : EquipmentSlot.CHEST);

               float var12 = switch (var16) {
                  case WATCH -> 14.0F;
                  case EYES -> 36.0F;
                  case GLOVES, BELT -> 44.0F;
                  default -> 256.0F;
               };
               var0.add(
                  new KitAttachmentLayer.Hung(
                     var9,
                     var11,
                     var8,
                     var16 == KitSlot.EYES ? KitData.eyesAt(var8) : HERE,
                     false,
                     false,
                     var16 == KitSlot.EYES,
                     var16 == KitSlot.BACKPACK ? KitPackFit.worn(var2, var4[0]) : null,
                     null,
                     var12,
                     var10
                  )
               );
            }
         }
      }

      for (KitAnchor var21 : KitAnchor.BODY) {
         EquipmentSlot var23 = var21.carrier();
         ItemStack var25 = var23 == EquipmentSlot.CHEST ? var2 : var3;
         KitData.Part var27 = KitData.helmetPart(var25, var21);
         if (var27 != null) {
            hang(var0, var25, var23, var27, onBody(var25, var21), var21);
         }
      }

      if (var1.getItem() instanceof ArmorItem) {
         String var15 = KitMounts.geoOf(var1.getItem());
         boolean var18 = KitData.covered(var1);

         for (KitAnchor var26 : KitAnchor.HELMET) {
            if (!var18 || var26 == KitAnchor.HCOVER) {
               KitData.Part var28 = KitData.helmetPart(var1, var26);
               if (var28 != null) {
                  hang(var0, var1, EquipmentSlot.HEAD, var28, KitMounts.helmetAt(var15, var26), var26);
               }
            }
         }
      }
   }

   private static float[] onBody(ItemStack var0, KitAnchor var1) {
      return var1 == KitAnchor.NECK ? KitMounts.vest(KitMounts.geoOf(var0.getItem())).get(var1) : null;
   }

   private static boolean hidden(ItemStack var0, ItemStack var1) {
      return KitData.covered(var0) && (KitArmorItem.closed(var0) || KitDonate.is(var1.getItem()));
   }

   private static boolean glass(KitModelItem var0) {
      return "don_helmet_jaw".equals(var0.piece().geo());
   }

   private static boolean atEyes(KitAnchor var0) {
      return var0 == KitAnchor.NECK || var0 == KitAnchor.ROLL;
   }

   private static float far(KitAnchor var0) {
      return switch (var0) {
         case HGHILLIE, VGHILLIE, LGHILLIE, HCOVER -> 256.0F;
         case ROLL -> 64.0F;
         case THIGH, KNEES, NECK -> 36.0F;
         case NVG, PLACARD, BACK -> 40.0F;
         case L_FRONT, R_FRONT, BELLY, EARS, HTOP -> 32.0F;
         case L_REAR, R_REAR -> 28.0F;
         case HANG_R, HANG_L, BAND, HREAR -> 22.0F;
         default -> 18.0F;
      };
   }

   private static void hang(List<KitAttachmentLayer.Hung> var0, ItemStack var1, EquipmentSlot var2, KitData.Part var3, float[] var4, KitAnchor var5) {
      if (var3.item() instanceof KitModelItem var6) {
         KitMounts.Piece var12 = KitMounts.piece(var6.piece().geoLocation().toString());
         KitArmorRenderer var8 = KitClientItems.bodyRenderer(var3.item());
         if (var8 != null) {
            boolean var9 = var2 == EquipmentSlot.HEAD || atEyes(var5);
            if (var12 == null) {
               var0.add(
                  new KitAttachmentLayer.Hung(
                     var8,
                     var2,
                     var3.stack(),
                     HERE,
                     false,
                     false,
                     glass(var6),
                     null,
                     var2 == EquipmentSlot.CHEST ? KitMounts.ghillie(KitMounts.geoOf(var1.getItem())) : null,
                     far(var5),
                     var9
                  )
               );
            } else {
               float[] var10 = var12.mount();
               float[] var11 = var4 != null ? var4 : var10;
               var0.add(
                  new KitAttachmentLayer.Hung(
                     var8,
                     var2,
                     var3.stack(),
                     new float[]{var11[0] - var10[0], var11[1] - var10[1], var11[2] - var10[2]},
                     KitGeoModel.mirrored(var10[0], var11[0]),
                     KitGeoModel.mirrored(var10[2], var11[2]),
                     false,
                     null,
                     null,
                     far(var5),
                     var9
                  )
               );
            }
         }
      }
   }

   private void drawAll(PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4) {
      ItemStack var5 = var4.getItemBySlot(EquipmentSlot.CHEST);
      boolean var6 = FLPVShaderPack.thinShadows();
      if (!var6 && KitArmorItem.takesPouches(var5)) {
         Map<KitAnchor, KitData.Part> var7 = KitData.attachments(var5);
         if (!var7.isEmpty()) {
            Map<KitAnchor, float[]> var8 = KitMounts.vest(KitMounts.geoOf(var5.getItem()));
            var7.forEach((var6x, var7x) -> {
               float[] var8x = var8.get(var6x);
               if (var8x != null) {
                  this.draw(var1, var2, var3, var4, EquipmentSlot.CHEST, var7x, var8x);
               }
            });
         }
      }

      this.drawWorn(var1, var2, var3, var4, var6);

      for (KitAnchor var10 : KitAnchor.BODY) {
         if (var10 == KitAnchor.VGHILLIE || var10 == KitAnchor.LGHILLIE || !var6 && (!atEyes(var10) || !FpBody.ownEyes(var4))) {
            ItemStack var11 = var4.getItemBySlot(var10.carrier());
            KitData.Part var12 = KitData.helmetPart(var11, var10);
            if (var12 != null) {
               this.draw(var1, var2, var3, var4, var10.carrier(), var12, onBody(var11, var10));
            }
         }
      }

      if (!FpBody.ownEyes(var4)) {
         ItemStack var16 = var4.getItemBySlot(EquipmentSlot.HEAD);
         if (var16.getItem() instanceof ArmorItem) {
            String var18 = KitMounts.geoOf(var16.getItem());
            boolean var19 = KitData.covered(var16);

            for (KitAnchor var13 : KitAnchor.HELMET) {
               if ((!var6 || var13 == KitAnchor.HGHILLIE || var13 == KitAnchor.HCOVER) && (!var19 || var13 == KitAnchor.HCOVER)) {
                  KitData.Part var14 = KitData.helmetPart(var16, var13);
                  if (var14 != null) {
                     this.draw(var1, var2, var3, var4, EquipmentSlot.HEAD, var14, KitMounts.helmetAt(var18, var13));
                  }
               }
            }
         }
      }
   }

   private void drawWorn(PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, boolean var5) {
      Optional var6 = CuriosApi.getCuriosInventory(var4).resolve();
      if (!var6.isEmpty()) {
         boolean var7 = FpBody.drawing();
         if (var7) {
            KitArms.uniform(var1, var2, var3, var4, (HumanoidModel<?>)this.getParentModel(), (ICuriosItemHandler)var6.get());
         }

         boolean var8 = LookLayer.wearsShopMask(var4) || KitArmorItem.closed(var4.getItemBySlot(EquipmentSlot.HEAD));
         boolean var9 = FpBody.ownEyes(var4);

         for (KitSlot var13 : WORN) {
            if ((var13 != KitSlot.EYES && var13 != KitSlot.FACE || !var9)
               && (!var5 || var13 == KitSlot.JACKET || var13 == KitSlot.BACKPACK)
               && (var13 != KitSlot.EYES || !var8)
               && (!var7 || var13 != KitSlot.EYES && var13 != KitSlot.FACE && var13 != KitSlot.BACKPACK)) {
               Optional var14 = ((ICuriosItemHandler)var6.get()).getStacksHandler(var13.curio);
               if (!var14.isEmpty() && ((ICurioStacksHandler)var14.get()).getSlots() >= 1) {
                  ItemStack var15 = ((ICurioStacksHandler)var14.get()).getStacks().getStackInSlot(0);
                  if (var15.getItem() instanceof KitWearItem && (var13 != KitSlot.FACE || !hidden(var4.getItemBySlot(EquipmentSlot.HEAD), var15))) {
                     KitArmorRenderer var16 = KitClientItems.bodyRenderer(var15.getItem());
                     if (var16 != null) {
                        EquipmentSlot var17 = var13 != KitSlot.FACE && var13 != KitSlot.EYES
                           ? (var13 == KitSlot.BELT ? EquipmentSlot.LEGS : EquipmentSlot.CHEST)
                           : EquipmentSlot.HEAD;
                        var16.renderAttached(
                           var1,
                           var2,
                           var3,
                           var4,
                           (HumanoidModel<?>)this.getParentModel(),
                           var17,
                           var15,
                           var13 == KitSlot.EYES ? KitData.eyesAt(var15) : HERE,
                           false,
                           false,
                           var13 == KitSlot.EYES,
                           var13 == KitSlot.BACKPACK ? KitPackFit.worn(var4) : null
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private void draw(PoseStack var1, MultiBufferSource var2, int var3, AbstractClientPlayer var4, EquipmentSlot var5, KitData.Part var6, float[] var7) {
      if (var6.item() instanceof KitModelItem var8) {
         KitMounts.Piece var14 = KitMounts.piece(var8.piece().geoLocation().toString());
         KitArmorRenderer var10 = KitClientItems.bodyRenderer(var6.item());
         if (var10 != null) {
            if (var14 == null) {
               BakedGeoModel var15 = var5 == EquipmentSlot.CHEST ? var10.baked(var6.item()) : null;
               if (var15 != null) {
                  KitGhillieFit.lay(var15, KitMounts.ghillie(KitMounts.geoOf(var4.getItemBySlot(var5).getItem())));
               }

               var10.renderAttached(var1, var2, var3, var4, (HumanoidModel<?>)this.getParentModel(), var5, var6.stack(), HERE, false, false, glass(var8));
               if (var15 != null) {
                  KitGhillieFit.lay(var15, KitGhillieFit.MODELLED);
               }
            } else {
               float[] var11 = var14.mount();
               float[] var12 = var7 != null ? var7 : var11;
               float[] var13 = new float[]{var12[0] - var11[0], var12[1] - var11[1], var12[2] - var11[2]};
               var10.renderAttached(
                  var1,
                  var2,
                  var3,
                  var4,
                  (HumanoidModel<?>)this.getParentModel(),
                  var5,
                  var6.stack(),
                  var13,
                  KitGeoModel.mirrored(var11[0], var12[0]),
                  KitGeoModel.mirrored(var11[2], var12[2])
               );
            }
         }
      }
   }

   private record Hung(
      KitArmorRenderer<?> renderer,
      EquipmentSlot slot,
      ItemStack stack,
      float[] offset,
      boolean mirrorX,
      boolean mirrorZ,
      boolean glass,
      float[] fit,
      float[] strands,
      float far,
      boolean head
   ) {
   }

   private static final class Man {
      long tick = Long.MIN_VALUE;
      float seen = -1.0F;
      final List<KitAttachmentLayer.Hung> parts = new ArrayList<>();
   }

   public static final class OnBody {
      private final List<KitAttachmentLayer.Hung> parts = new ArrayList<>();

      public void look(ItemStack var1, ItemStack var2, ItemStack var3, Map<String, ItemStack> var4, boolean var5) {
         ItemStack[] var6 = new ItemStack[KitAttachmentLayer.WORN.length];

         for (int var7 = 0; var7 < var6.length; var7++) {
            var6[var7] = var4.getOrDefault(KitAttachmentLayer.WORN[var7].curio, ItemStack.EMPTY);
         }

         this.parts.clear();
         KitAttachmentLayer.look(this.parts, var1, var2, var3, var6, var5);
      }

      public void armor(ItemStack var1, ItemStack var2, ItemStack var3, ItemStack var4) {
         this.piece(EquipmentSlot.HEAD, var1);
         this.piece(EquipmentSlot.CHEST, var2);
         this.piece(EquipmentSlot.FEET, var4);
         this.piece(EquipmentSlot.LEGS, var3);
      }

      private void piece(EquipmentSlot var1, ItemStack var2) {
         KitArmorRenderer var3 = var2.isEmpty() ? null : KitClientItems.bodyRenderer(var2.getItem());
         if (var3 != null) {
            this.parts
               .add(
                  0,
                  new KitAttachmentLayer.Hung(var3, var1, var2, KitAttachmentLayer.HERE, false, false, false, null, null, 256.0F, var1 == EquipmentSlot.HEAD)
               );
         }
      }

      public int draw(PoseStack var1, MultiBufferSource var2, int var3, LivingEntity var4, PlayerModel<?> var5, float var6, boolean var7) {
         return KitAttachmentLayer.draw(this.parts, var1, var2, var3, var4, var5, var6, var7);
      }

      public int size() {
         return this.parts.size();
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
               SafeLayer.add(var5, new KitAttachmentLayer(var5));
            }
         }
      }
   }
}
