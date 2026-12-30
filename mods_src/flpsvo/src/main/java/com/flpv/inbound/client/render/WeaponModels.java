package com.flpv.inbound.client.render;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.entity.BomberEntity;
import com.flpv.inbound.entity.FlightPhase;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.event.ModelEvent.BakingCompleted;
import net.minecraftforge.client.event.ModelEvent.RegisterAdditional;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public final class WeaponModels {
   static final RenderType SOLID = RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS);
   static final RenderType TRANSLUCENT = RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS);
   private static final float WING_PIVOT_X = 0.21F;
   private static final float WING_PIVOT_Z = 0.45F;
   private static final float DOOR_HINGE_IN = 0.4F;
   private static final float DOOR_HINGE_OUT = 3.0F;
   private static final float DOOR_Y_IN = -0.93F;
   private static final float DOOR_Y_OUT = -0.68F;
   private static final double DOORS_OPEN_AHEAD = 120.0;

   private WeaponModels() {
   }

   public static void register(RegisterAdditional var0) {
      for (WeaponModels.Mesh var4 : WeaponModels.Mesh.values()) {
         var0.register(var4.location);
         if (var4.lod) {
            var0.register(var4.lodLocation);
         }
      }
   }

   public static void baked(BakingCompleted var0) {
      QuadMesh.Cached.invalidateAll();
   }

   private static boolean boosterAttached(ProjectilePose var0) {
      return var0.phase.ordinal() <= FlightPhase.BOOST.ordinal();
   }

   private static float deployed(ProjectilePose var0, float var1, float var2) {
      FlightPhase var3 = var0.phase;
      if (var3.ordinal() < FlightPhase.CLIMB.ordinal()) {
         return 0.0F;
      } else if (var3 != FlightPhase.CLIMB) {
         return 1.0F;
      } else {
         float var4 = Mth.clamp((var0.phaseAge - var1) / var2, 0.0F, 1.0F);
         return var4 * var4 * (3.0F - 2.0F * var4);
      }
   }

   public static void drone(ProjectilePose var0, PoseStack var1, WeaponModels.Parts var2) {
      var2.part(WeaponModels.Mesh.DRONE_BODY, var1, var0.coarse);
      if (boosterAttached(var0)) {
         var2.part(WeaponModels.Mesh.DRONE_BOOSTER, var1, var0.coarse);
      }

      FlightPhase var3 = var0.phase;
      float var4 = var3.onLauncher() ? 0.9F : (var3 == FlightPhase.TERMINAL ? 2.6F : 2.0F);
      var1.pushPose();
      var1.mulPose(new Quaternionf().rotationZ(var0.age * var4));
      var2.part(WeaponModels.Mesh.DRONE_PROP, var1, var0.coarse);
      var1.popPose();
      var2.part(WeaponModels.Mesh.DRONE_DISC, var1, var0.coarse, Mth.clamp((var4 - 0.6F) / 1.6F, 0.0F, 1.0F));
   }

   public static void missile(ProjectilePose var0, PoseStack var1, WeaponModels.Parts var2) {
      var2.part(WeaponModels.Mesh.MISSILE_BODY, var1, var0.coarse);
      if (boosterAttached(var0)) {
         var2.part(WeaponModels.Mesh.MISSILE_BOOSTER, var1, var0.coarse);
      }

      float var3 = deployed(var0, 2.0F, 10.0F);

      for (byte var4 = -1; var4 <= 1; var4 += 2) {
         var1.pushPose();
         var1.translate(var4 * 0.21F, 0.0F, 0.45F);
         var1.mulPose(new Quaternionf().rotationY(var4 * (float) (Math.PI / 2) * (1.0F - var3)));
         var1.translate(-var4 * 0.21F, 0.0F, -0.45F);
         var2.part(var4 > 0 ? WeaponModels.Mesh.MISSILE_WING_L : WeaponModels.Mesh.MISSILE_WING_R, var1, var0.coarse);
         var1.popPose();
      }

      float var5 = deployed(var0, 8.0F, 6.0F);
      var1.pushPose();
      var1.translate(0.0F, 0.16F * (1.0F - var5), 0.0F);
      var2.part(WeaponModels.Mesh.MISSILE_INTAKE, var1, var0.coarse);
      var1.popPose();
   }

   public static void bomber(ProjectilePose var0, PoseStack var1, WeaponModels.Parts var2) {
      var2.part(WeaponModels.Mesh.BOMBER_BODY, var1, var0.coarse);
      float var3 = bayOpen(var0);
      door(var1, var2, WeaponModels.Mesh.BOMBER_DOOR_L_IN, 0.4F, -0.93F, -var3);
      door(var1, var2, WeaponModels.Mesh.BOMBER_DOOR_L_OUT, 3.0F, -0.68F, var3);
      door(var1, var2, WeaponModels.Mesh.BOMBER_DOOR_R_IN, -0.4F, -0.93F, var3);
      door(var1, var2, WeaponModels.Mesh.BOMBER_DOOR_R_OUT, -3.0F, -0.68F, -var3);
   }

   private static float bayOpen(ProjectilePose var0) {
      if (var0.phase == FlightPhase.EGRESS) {
         return 1.0F - Mth.clamp((var0.phaseAge - 20.0F) / 20.0F, 0.0F, 1.0F);
      } else {
         double var1 = Math.hypot(var0.aimX - var0.x, var0.aimZ - var0.z) - BomberEntity.releaseLine(var0.y - var0.aimY);
         return (float)Mth.clamp(1.0 - var1 / 120.0, 0.0, 1.0);
      }
   }

   private static void door(PoseStack var0, WeaponModels.Parts var1, WeaponModels.Mesh var2, float var3, float var4, float var5) {
      var0.pushPose();
      var0.translate(var3, var4, 0.0F);
      var0.mulPose(new Quaternionf().rotationZ(var5 * 1.45F));
      var0.translate(-var3, -var4, 0.0F);
      var1.part(var2, var0, false);
      var0.popPose();
   }

   public static void bomb(ProjectilePose var0, PoseStack var1, WeaponModels.Parts var2) {
      var1.pushPose();
      var1.mulPose(new Quaternionf().rotationZ(var0.age * 0.05F));
      var2.part(WeaponModels.Mesh.BOMB_BODY, var1, var0.coarse);
      var1.popPose();
   }

   public static void rocket(ProjectilePose var0, PoseStack var1, WeaponModels.Parts var2) {
      var1.pushPose();
      if (!var0.phase.onLauncher()) {
         var1.mulPose(new Quaternionf().rotationZ(var0.age * 0.5F));
      }

      var2.part(WeaponModels.Mesh.ROCKET_BODY, var1, var0.coarse);
      var1.popPose();
   }

   public static void loiter(ProjectilePose var0, PoseStack var1, WeaponModels.Parts var2) {
      var2.part(WeaponModels.Mesh.LOITER_BODY, var1, var0.coarse);
      FlightPhase var3 = var0.phase;
      float var4 = var3.onLauncher() ? 0.0F : (var3 == FlightPhase.BOOST ? Mth.clamp((var0.phaseAge - 2.0F) / 6.0F, 0.0F, 1.0F) : 1.0F);
      float var5 = 0.15F + 0.85F * var4 * var4 * (3.0F - 2.0F * var4);
      var1.pushPose();
      var1.scale(var5, var5, 1.0F);
      var2.part(WeaponModels.Mesh.LOITER_WINGS, var1, var0.coarse);
      var1.popPose();
      float var6 = var3 == FlightPhase.READY ? 0.0F : (var3 == FlightPhase.TERMINAL ? 3.0F : 2.2F);
      var1.pushPose();
      var1.mulPose(new Quaternionf().rotationZ(var0.age * var6));
      var2.part(WeaponModels.Mesh.LOITER_PROP, var1, var0.coarse);
      var1.popPose();
      if (var6 > 0.0F) {
         var2.part(WeaponModels.Mesh.LOITER_DISC, var1, var0.coarse, Mth.clamp((var6 - 0.6F) / 1.6F, 0.0F, 1.0F));
      }
   }

   public static void interceptor(ProjectilePose var0, PoseStack var1, WeaponModels.Parts var2) {
      var2.part(WeaponModels.Mesh.INTERCEPTOR_BODY, var1, var0.coarse);
   }

   public static void icbm(ProjectilePose var0, PoseStack var1, WeaponModels.Parts var2) {
      var2.part(WeaponModels.Mesh.ICBM_BODY, var1, var0.coarse);
   }

   public static final class Buffers implements WeaponModels.Parts {
      private MultiBufferSource buffers;
      private int light;

      public WeaponModels.Buffers into(MultiBufferSource var1, int var2) {
         this.buffers = var1;
         this.light = var2;
         return this;
      }

      @Override
      public void part(WeaponModels.Mesh var1, PoseStack var2, boolean var3, float var4) {
         var1.draw(var2, this.buffers.getBuffer(var1.translucent ? WeaponModels.TRANSLUCENT : WeaponModels.SOLID), this.light, var4, var3);
      }
   }

   @FunctionalInterface
   public interface Look {
      void render(ProjectilePose var1, PoseStack var2, WeaponModels.Parts var3);
   }

   public static enum Mesh {
      DRONE_BODY("drone_body", true),
      DRONE_PROP("drone_prop", true),
      DRONE_DISC("drone_disc", false, true),
      DRONE_BOOSTER("drone_booster", true),
      MISSILE_BODY("missile_body", true),
      MISSILE_WING_L("missile_wing_l", true),
      MISSILE_WING_R("missile_wing_r", true),
      MISSILE_INTAKE("missile_intake", true),
      MISSILE_BOOSTER("missile_booster", true),
      BOMBER_BODY("bomber_body", true),
      BOMBER_DOOR_L_IN("bomber_door_l_in", false),
      BOMBER_DOOR_L_OUT("bomber_door_l_out", false),
      BOMBER_DOOR_R_IN("bomber_door_r_in", false),
      BOMBER_DOOR_R_OUT("bomber_door_r_out", false),
      BOMB_BODY("bomb_body", true),
      ICBM_BODY("icbm_body", true),
      ROCKET_BODY("rocket_body", true),
      ROCKET_RACK("rocket_rack_body", false),
      LOITER_BODY("loiter_body", true),
      LOITER_WINGS("loiter_wings", true),
      LOITER_PROP("loiter_prop", true),
      LOITER_DISC("loiter_disc", false, true),
      INTERCEPTOR_BODY("interceptor_body", false),
      SAM_PACK("sam_pack", false);

      public final String file;
      public final boolean lod;
      public final boolean translucent;
      private final ResourceLocation location;
      private final ResourceLocation lodLocation;
      private final QuadMesh.Cached<QuadMesh> mesh;
      private final QuadMesh.Cached<QuadMesh> coarse;

      private Mesh(String var3, boolean var4) {
         this(var3, var4, false);
      }

      private Mesh(String var3, boolean var4, boolean var5) {
         this.file = var3;
         this.lod = var4;
         this.translucent = var5;
         this.location = location(var3);
         this.lodLocation = var4 ? location(var3 + "_lod1") : this.location;
         this.mesh = new QuadMesh.Cached<>(() -> compile(this.location));
         this.coarse = var4 ? new QuadMesh.Cached<>(() -> compile(this.lodLocation)) : this.mesh;
      }

      private static ResourceLocation location(String var0) {
         return Inbound.id("weapon/" + var0);
      }

      private static QuadMesh compile(ResourceLocation var0) {
         List var1 = Minecraft.getInstance()
            .getModelManager()
            .getModel(var0)
            .getQuads((BlockState)null, (Direction)null, RandomSource.create(0L), ModelData.EMPTY, (RenderType)null);
         return QuadMesh.builder().add(var1, new Matrix4f()).build();
      }

      QuadMesh mesh(boolean var1) {
         return (var1 ? this.coarse : this.mesh).get();
      }

      public void draw(PoseStack var1, VertexConsumer var2, int var3, float var4, boolean var5) {
         this.mesh(var5).draw(var1.last(), var2, QuadMesh.white(var4), var3, OverlayTexture.NO_OVERLAY);
      }

      public void draw(PoseStack var1, MultiBufferSource var2, int var3) {
         this.draw(var1, var2.getBuffer(WeaponModels.SOLID), var3, 1.0F, false);
      }
   }

   @FunctionalInterface
   public interface Parts {
      void part(WeaponModels.Mesh var1, PoseStack var2, boolean var3, float var4);

      default void part(WeaponModels.Mesh var1, PoseStack var2, boolean var3) {
         this.part(var1, var2, var3, 1.0F);
      }
   }
}
