package com.flpv.ragdoll.client;

import com.flpv.client.FLPVClientData;
import com.flpv.client.FLPVClientForgeEvents;
import com.flpv.knock.FLPVKnockState;
import com.flpv.ragdoll.api.BonePart;
import com.flpv.ragdoll.entity.RagdollEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.client.event.ViewportEvent.ComputeCameraAngles;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class RagdollCamera {
   private static CameraType restore;

   private RagdollCamera() {
   }

   public static RagdollEntity ridden() {
      Minecraft var0 = Minecraft.getInstance();
      return var0.player != null && var0.player.getVehicle() instanceof RagdollEntity var2 ? var2 : null;
   }

   public static Vec3 safeHeadCamera(RagdollEntity var0, Vec3 var1) {
      if (cameraClear(var0, var1)) {
         return var1;
      } else {
         Vec3 var2 = var0.pose().bonePos(BonePart.TORSO);
         Vec3 var3 = var1.subtract(var2);
         var3 = var3.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 1.0, 0.0) : var3.normalize();
         Vec3[] var4 = new Vec3[]{
            var3, new Vec3(0.0, 1.0, 0.0), new Vec3(1.0, 0.0, 0.0), new Vec3(-1.0, 0.0, 0.0), new Vec3(0.0, 0.0, 1.0), new Vec3(0.0, 0.0, -1.0)
         };

         for (double var5 = 0.08; var5 <= 0.72; var5 += 0.08) {
            for (Vec3 var10 : var4) {
               Vec3 var11 = var1.add(var10.scale(var5));
               if (cameraClear(var0, var11)) {
                  return var11;
               }
            }
         }

         return var1;
      }
   }

   private static boolean cameraClear(RagdollEntity var0, Vec3 var1) {
      double var2 = 0.075;
      AABB var4 = new AABB(var1.x - var2, var1.y - var2, var1.z - var2, var1.x + var2, var1.y + var2, var1.z + var2);
      return var0.level().noCollision(var0, var4);
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var0.player == var1.player) {
            boolean var2 = FLPVClientData.isKnocked(var1.player.getUUID()) || FLPVKnockState.isKnocked(var1.player.getUUID()) || ridden() != null;
            if (var2) {
               if (restore == null) {
                  restore = var1.options.getCameraType();
                  var1.options.setCameraType(CameraType.FIRST_PERSON);
               } else if (var1.options.getCameraType() != CameraType.FIRST_PERSON) {
                  var1.options.setCameraType(CameraType.FIRST_PERSON);
               }
            } else if (restore != null) {
               var1.options.setCameraType(FLPVClientForgeEvents.ridingIvfVehicle(var1) ? restore : CameraType.FIRST_PERSON);
               restore = null;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderPlayer(Pre var0) {
      if (var0.getEntity().getVehicle() instanceof RagdollEntity) {
         var0.setCanceled(true);
      }
   }

   public static boolean hasRagdollBody(Player var0) {
      return false;
   }

   @SubscribeEvent
   public static void onRenderHand(RenderHandEvent var0) {
      Minecraft var1 = Minecraft.getInstance();
      if (var1.player != null
         && (ridden() != null || FLPVClientData.isKnocked(var1.player.getUUID()) || FLPVKnockState.isKnocked(var1.player.getUUID()))) {
         var0.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onComputeCameraAngles(ComputeCameraAngles var0) {
      RagdollEntity var1 = ridden();
      if (var1 != null) {
         InterpolatedPose var2 = ClientRagdollPoses.get(var1.getId());
         Quaternionf var3 = null;
         if (var2 != null) {
            var3 = var2.rotation(var2.alpha(), BonePart.HEAD.index());
         }

         if (var3 == null) {
            var3 = var1.pose().boneRot(BonePart.HEAD);
         }

         if (var3 != null) {
            Vector3f var4 = var3.transform(new Vector3f(0.0F, 0.0F, 1.0F));
            Vector3f var5 = var3.transform(new Vector3f(0.0F, 1.0F, 0.0F));
            float var6 = (float)Math.toDegrees(Math.asin(-clamp(var4.y)));
            float var7 = (float)Math.toDegrees(Math.atan2(-var4.x, var4.z));
            Vector3f var8 = new Vector3f(0.0F, 1.0F, 0.0F).cross(var4, new Vector3f());
            if (var8.lengthSquared() < 1.0E-6F) {
               var8.set(1.0F, 0.0F, 0.0F);
            }

            var8.normalize();
            Vector3f var9 = var4.cross(var8, new Vector3f()).normalize();
            float var10 = (float)Math.toDegrees(Math.atan2(var5.dot(var8), var5.dot(var9)));
            var0.setPitch(var6);
            var0.setYaw(var7);
            var0.setRoll(-var10);
         }
      }
   }

   private static float clamp(float var0) {
      return Math.max(-1.0F, Math.min(1.0F, var0));
   }
}
