package com.flpv.client.render;

import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.haul.FLPVHaulVehicles;
import com.flpv.lumber.LumberPieceEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public class LumberPieceRenderer extends EntityRenderer<LumberPieceEntity> {
   private static final ResourceLocation CRATE_GREEN = cargo("crate_a");
   private static final ResourceLocation CRATE_PALE = cargo("crate_b");
   private static final ResourceLocation PALLET = cargo("pallet");
   private static final ResourceLocation CRATE_TIE = cargo("crate_tie");
   private static final ResourceLocation BOARDS = cargo("boards");
   private static final ResourceLocation PLYWOOD = cargo("ply");
   private static final ResourceLocation BEARERS = cargo("bearers");
   private static final ResourceLocation PACK_TIE = cargo("pack_tie");
   private static final CargoMesh[] SHEETS = new CargoMesh[]{
      new CargoMesh(new CargoMesh.Part(PLYWOOD, 0.0F, 0.0F)), new CargoMesh(new CargoMesh.Part(BOARDS, 0.0F, 0.0F))
   };
   private static final CargoMesh[] PACKS = new CargoMesh[]{pack(PLYWOOD), pack(BOARDS)};
   private static final CargoMesh[] CRATES = new CargoMesh[10];

   private static CargoMesh pack(ResourceLocation var0) {
      CargoMesh.Part[] var1 = new CargoMesh.Part[6];
      var1[0] = new CargoMesh.Part(BEARERS, 0.0F, 0.0F);

      for (int var2 = 0; var2 < 4; var2++) {
         var1[1 + var2] = new CargoMesh.Part(var0, 0.0F, 1.2F + var2 * 3.15F);
      }

      var1[5] = new CargoMesh.Part(PACK_TIE, 0.0F, 0.0F);
      return new CargoMesh(var1);
   }

   private static CargoMesh crates(int var0) {
      int var1 = (var0 & 7) == 0 ? 4 : Math.min(4, var0 & 7);
      int var2 = var1 + ((var0 & 8) != 0 ? 5 : 0);
      if (CRATES[var2] != null) {
         return CRATES[var2];
      } else {
         ArrayList<CargoMesh.Part> var3 = new ArrayList<>();
         var3.add(new CargoMesh.Part(PALLET, 0.0F, 0.0F));

         for (int var4 = 0; var4 < var1; var4++) {
            var3.add(new CargoMesh.Part((var0 & 8) != 0 ? CRATE_PALE : CRATE_GREEN, var4 % 2 == 0 ? -7.95F : 7.95F, var4 < 2 ? 2.0F : 10.8F));
         }

         if (var1 >= 4) {
            var3.add(new CargoMesh.Part(CRATE_TIE, 0.0F, 0.0F));
         }

         return CRATES[var2] = new CargoMesh(var3.toArray(new CargoMesh.Part[0]));
      }
   }

   private static ResourceLocation cargo(String var0) {
      return new ResourceLocation("flpv", "block/cargo/" + var0);
   }

   public static void registerModels(RegisterAdditional var0) {
      for (ResourceLocation var4 : new ResourceLocation[]{CRATE_GREEN, CRATE_PALE, PALLET, CRATE_TIE, BOARDS, PLYWOOD, BEARERS, PACK_TIE}) {
         var0.register(var4);
      }
   }

   public LumberPieceRenderer(Context var1) {
      super(var1);
      this.shadowRadius = 0.5F;
   }

   public ResourceLocation getTextureLocation(LumberPieceEntity var1) {
      return InventoryMenu.BLOCK_ATLAS;
   }

   public void render(LumberPieceEntity var1, float var2, float var3, PoseStack var4, MultiBufferSource var5, int var6) {
      Minecraft var7 = Minecraft.getInstance();
      this.shadowRadius = var1.getVehicleId() < 0 && var1.getCarrierId() < 0 && var1.getKind() != 3 ? 0.5F : 0.0F;
      var4.pushPose();
      Vec3 var8 = var1.getPosition(var3);
      if (var1.getCarrierId() >= 0 && var7.level != null && var7.level.getEntity(var1.getCarrierId()) instanceof LivingEntity var9) {
         boolean var18 = var9 == var7.player && var7.options.getCameraType().isFirstPerson();
         float var11 = var18 ? var7.player.getViewYRot(var3) : Mth.rotLerp(var3, var9.yBodyRotO, var9.yBodyRot);
         Vec3 var12 = Vec3.directionFromRotation(0.0F, var11);
         Vec3 var13 = var9.getPosition(var3);
         double var14 = var18 ? 1.1 : 0.65;
         double var16 = var18 ? 0.75 : 0.7;
         var4.translate(
            var13.x + var12.x * var14 - var8.x,
            var13.y + var16 - var8.y,
            var13.z + var12.z * var14 - var8.z
         );
         var4.mulPose(Axis.YP.rotationDegrees(-var11));
         this.draw(var1, var3, var4, var5, var6);
      } else if (var1.getVehicleId() >= 0 && bedPose(var1, var3, var8, var4)) {
         this.draw(var1, var3, var4, var5, var6);
      } else {
         var4.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(var3, var1.yRotO, var1.getYRot())));
         this.draw(var1, var3, var4, var5, var6);
      }

      var4.popPose();
      super.render(var1, var2, var3, var4, var5, var6);
   }

   private static boolean bedPose(LumberPieceEntity var0, float var1, Vec3 var2, PoseStack var3) {
      Vector3f var4 = var0.getBedSlot();
      if (Float.isFinite(var4.x) && var0.level() != null) {
         Entity var5 = var0.level().getEntity(var0.getVehicleId());
         double[] var6 = var5 == null ? null : FLPVHaulVehicles.renderPose(var5, var1);
         if (var6 == null) {
            return false;
         } else {
            Quaternionf var7 = new Quaternionf((float)var6[3], (float)var6[4], (float)var6[5], (float)var6[6]);
            Vector3f var8 = var7.transform(new Vector3f(var4));
            var3.translate(var6[0] + var8.x - var2.x, var6[1] + var8.y - var2.y, var6[2] + var8.z - var2.z);
            var3.mulPose(var7);
            return true;
         }
      } else {
         return false;
      }
   }

   private void draw(LumberPieceEntity var1, float var2, PoseStack var3, MultiBufferSource var4, int var5) {
      VertexConsumer var6 = var4.getBuffer(Sheets.cutoutBlockSheet());
      int var7 = var1.getLook();
      boolean var8 = FLPVShaderPack.shadows();
      switch (var1.getKind()) {
         case 0:
            if (var1.isFalling()) {
               float var9 = Mth.clamp((var1.tickCount + var2) / 20.0F, 0.0F, 1.0F);
               var3.translate(0.0, 0.0, -2.75);
               var3.mulPose(Axis.XP.rotationDegrees(-90.0F * (1.0F - var9 * var9)));
               var3.translate(0.0, 0.0, 2.75);
            }

            var3.translate(0.0F, 0.31875F, 0.0F);
            var3.mulPose(Axis.YP.rotationDegrees(90.0F));
            WoodShapes.trunk(var3, var6, -44.0F, 44.0F, var5, OverlayTexture.NO_OVERLAY);
            break;
         case 1:
         default:
            var3.mulPose(Axis.ZP.rotationDegrees(90.0F));
            WoodShapes.trunk(var3, var6, 0.0F, 13.0F, var5, OverlayTexture.NO_OVERLAY);
            break;
         case 2:
            SHEETS[var7 == 1 ? 1 : 0].draw(var3, var6, var5, var8);
            break;
         case 3:
            PACKS[var7 == 1 ? 1 : 0].draw(var3, var6, var5, var8);
            break;
         case 4:
            crates(var7).draw(var3, var6, var5, var8);
      }
   }
}
