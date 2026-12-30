package com.flpv.blood.client;

import com.flpv.blood.BodyHoleS2CPacket;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class BodyHolesClient {
   public static final ResourceLocation TEXTURE = new ResourceLocation("flpv", "textures/blood/body_hole.png");
   static final double DRAW_RANGE_SQR = 1600.0;
   private static final float LIFT = 0.62F;
   private static final Map<Integer, BodyHolesClient.Hole[]> HOLES = new HashMap<>();
   private static BodyHolesClient.Hole[] ragdollHoles;
   private static int corpse = -1;
   private static int ragdollLight;
   private static int ragdollDone;
   private static final List<Pose> RAGDOLL_POSES = new ArrayList<>();
   private static final List<Integer> RAGDOLL_PARTS = new ArrayList<>();
   private static int tick;

   private BodyHolesClient() {
   }

   public static void set(BodyHoleS2CPacket var0) {
      byte[] var1 = var0.holes();
      int var2 = var1.length / 9;
      if (var2 == 0) {
         HOLES.remove(var0.entityId());
      } else {
         BodyHolesClient.Hole[] var3 = new BodyHolesClient.Hole[var2];

         for (int var4 = 0; var4 < var2; var4++) {
            int var5 = var4 * 9;
            int var6 = var1[var5 + 8] & 127;
            var3[var4] = new BodyHolesClient.Hole(
               var1[var5] & 7,
               sh(var1, var5 + 1) / 100.0F,
               sh(var1, var5 + 3) / 100.0F,
               sh(var1, var5 + 5) / 100.0F,
               var1[var5 + 7] & 7,
               var6 / 14.0F,
               (var1[var5 + 8] & 128) != 0,
               Math.floorMod(var5 * 31 + var0.entityId(), 2),
               (var1[var5 + 7] & 8) != 0,
               var1[var5 + 7] >> 4 & 3
            );
         }

         HOLES.put(var0.entityId(), var3);
      }
   }

   private static int sh(byte[] var0, int var1) {
      return (short)((var0[var1] & 0xFF) << 8 | var0[var1 + 1] & 0xFF);
   }

   static BodyHolesClient.Hole[] of(int var0) {
      return HOLES.isEmpty() ? null : HOLES.get(var0);
   }

   static ModelPart part(HumanoidModel<?> var0, int var1) {
      return switch (var1) {
         case 0 -> var0.head;
         case 1 -> var0.body;
         case 2 -> var0.rightArm;
         case 3 -> var0.leftArm;
         case 4 -> var0.rightLeg;
         default -> var0.leftLeg;
      };
   }

   static void quad(Pose var0, VertexConsumer var1, int var2, BodyHolesClient.Hole var3) {
      Matrix4f var4 = var0.pose();
      Matrix3f var5 = var0.normal();
      int var6 = var3.face() >> 1;
      float var7 = (var3.face() & 1) == 1 ? 1.0F : -1.0F;
      float var8 = var3.x();
      float var9 = var3.y();
      float var10 = var3.z();
      if (var6 == 0) {
         var8 += var7 * 0.62F;
      } else if (var6 == 1) {
         var9 += var7 * 0.62F;
      } else {
         var10 += var7 * 0.62F;
      }

      float var11 = var3.half();
      float var12 = var6 == 0 ? 0.0F : 1.0F;
      float var13 = 0.0F;
      float var14 = 0.0F;
      float var15 = 0.0F;
      float var16 = var6 == 1 ? 0.0F : 1.0F;
      float var17 = var6 == 1 ? 1.0F : 0.0F;
      if (var6 == 0) {
         var14 = 1.0F;
      }

      float var18 = (var3.cut() ? var3.variant() != 1 : !var3.exit()) ? 0.0F : 0.5F;
      float var19 = var18 + 0.5F;
      float var20 = var3.cut() ? 0.5F : 0.0F;
      float var21 = var20 + 0.5F;
      if (var3.cut() && (var3.turn() & 1) != 0) {
         float var22 = var18;
         var18 = var19;
         var19 = var22;
      }

      if (var3.cut() && (var3.turn() & 2) != 0) {
         float var25 = var20;
         var20 = var21;
         var21 = var25;
      }

      float var26 = var6 == 0 ? var7 : 0.0F;
      float var23 = var6 == 1 ? var7 : 0.0F;
      float var24 = var6 == 2 ? var7 : 0.0F;
      v(
         var1,
         var4,
         var5,
         var8 - var12 * var11 - var15 * var11,
         var9 - var13 * var11 - var16 * var11,
         var10 - var14 * var11 - var17 * var11,
         var18,
         var20,
         var2,
         var26,
         var23,
         var24
      );
      v(
         var1,
         var4,
         var5,
         var8 + var12 * var11 - var15 * var11,
         var9 + var13 * var11 - var16 * var11,
         var10 + var14 * var11 - var17 * var11,
         var19,
         var20,
         var2,
         var26,
         var23,
         var24
      );
      v(
         var1,
         var4,
         var5,
         var8 + var12 * var11 + var15 * var11,
         var9 + var13 * var11 + var16 * var11,
         var10 + var14 * var11 + var17 * var11,
         var19,
         var21,
         var2,
         var26,
         var23,
         var24
      );
      v(
         var1,
         var4,
         var5,
         var8 - var12 * var11 + var15 * var11,
         var9 - var13 * var11 + var16 * var11,
         var10 - var14 * var11 + var17 * var11,
         var18,
         var21,
         var2,
         var26,
         var23,
         var24
      );
   }

   private static void v(
      VertexConsumer var0,
      Matrix4f var1,
      Matrix3f var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      int var8,
      float var9,
      float var10,
      float var11
   ) {
      var0.vertex(var1, var3 / 16.0F, var4 / 16.0F, var5 / 16.0F)
         .color(255, 255, 255, 255)
         .uv(var6, var7)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(var8)
         .normal(var2, var9, var10, var11)
         .endVertex();
   }

   public static void corpse(int var0) {
      corpse = var0;
   }

   public static int corpse() {
      return corpse;
   }

   public static void ragdollBegin(int var0, int var1) {
      RAGDOLL_POSES.clear();
      RAGDOLL_PARTS.clear();
      ragdollDone = 0;
      ragdollHoles = var0 < 0 ? null : of(var0);
      ragdollLight = var1;
   }

   public static void ragdollPart(PoseStack var0, ModelPart var1, int var2) {
      if (ragdollHoles != null) {
         byte var3 = switch (var2) {
            case 0 -> 1;
            case 1 -> 0;
            case 2 -> 5;
            case 3 -> 4;
            case 4 -> 3;
            default -> 2;
         };
         if ((ragdollDone & 1 << var3) == 0) {
            ragdollDone |= 1 << var3;
            boolean var4 = false;

            for (BodyHolesClient.Hole var8 : ragdollHoles) {
               var4 |= var8.part() == var3;
            }

            if (var4) {
               var0.pushPose();
               var1.translateAndRotate(var0);
               RAGDOLL_POSES.add(var0.last());
               RAGDOLL_PARTS.add(Integer.valueOf(var3));
               var0.popPose();
            }
         }
      }
   }

   public static void ragdollEnd(MultiBufferSource var0) {
      BodyHolesClient.Hole[] var1 = ragdollHoles;
      ragdollHoles = null;
      if (var1 != null && !RAGDOLL_POSES.isEmpty() && var0 != null) {
         VertexConsumer var2 = var0.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));

         for (int var3 = 0; var3 < RAGDOLL_POSES.size(); var3++) {
            int var4 = RAGDOLL_PARTS.get(var3);

            for (BodyHolesClient.Hole var8 : var1) {
               if (var8.part() == var4) {
                  quad(RAGDOLL_POSES.get(var3), var2, ragdollLight, var8);
               }
            }
         }

         RAGDOLL_POSES.clear();
         RAGDOLL_PARTS.clear();
      }
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && !HOLES.isEmpty() && ++tick % 100 == 0) {
         ClientLevel var1 = Minecraft.getInstance().level;
         if (var1 == null) {
            HOLES.clear();
         } else {
            HOLES.keySet().removeIf(var1x -> var1.getEntity(var1x) == null);
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      HOLES.clear();
   }

   record Hole(int part, float x, float y, float z, int face, float half, boolean exit, int variant, boolean cut, int turn) {
   }
}
