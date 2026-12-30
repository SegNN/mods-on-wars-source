package com.flpv.ragdoll.client;

import com.flpv.ragdoll.api.BonePart;
import com.flpv.ragdoll.entity.RagdollEntity;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Vector3f;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ClientRagdollPoses {
   private static final Map<Integer, InterpolatedPose> POSES = new ConcurrentHashMap<>();

   private ClientRagdollPoses() {
   }

   public static void accept(int var0, Vec3 var1, float[] var2) {
      InterpolatedPose var3 = POSES.computeIfAbsent(var0, var0x -> new InterpolatedPose(6));
      var3.push(new double[]{var1.x, var1.y, var1.z}, var2);
      Minecraft var4 = Minecraft.getInstance();
      if (var4.level != null && var4.level.getEntity(var0) instanceof RagdollEntity var6) {
         var6.acceptClientPose(var1, var2);
      }
   }

   public static InterpolatedPose get(int var0) {
      return POSES.get(var0);
   }

   public static Vec3 interpolatedBonePoint(RagdollEntity var0, BonePart var1, Vec3 var2) {
      InterpolatedPose var3 = POSES.get(var0.getId());
      if (var3 == null) {
         return var0.pose().bonePos(var1);
      } else {
         float var4 = var3.alpha();
         Vec3 var5 = var3.position(var4, var1.index());
         Vector3f var6 = var3.rotation(var4, var1.index()).transform(new Vector3f((float)var2.x, (float)var2.y, (float)var2.z));
         return var5.add(var6.x, var6.y, var6.z);
      }
   }

   public static void remove(int var0) {
      POSES.remove(var0);
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (!var1.isPaused()) {
            for (InterpolatedPose var3 : POSES.values()) {
               var3.tick();
            }

            POSES.entrySet().removeIf(var0x -> var0x.getValue().isDead());
         }
      }
   }

   @SubscribeEvent
   public static void onLevelUnload(Unload var0) {
      if (var0.getLevel().isClientSide()) {
         POSES.clear();
      }
   }

   @SubscribeEvent
   public static void onLoggingOut(LoggingOut var0) {
      POSES.clear();
   }
}
