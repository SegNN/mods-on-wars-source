package com.flpv.client;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVProneShift {
   private static final double SHIFT = 0.55;
   private static final Set<Integer> SHIFTED = ConcurrentHashMap.newKeySet();

   private FLPVProneShift() {
   }

   private static boolean prone(AbstractClientPlayer var0) {
      return var0.getPose() == Pose.SWIMMING && !var0.isInWater() && !var0.isPassenger() && !var0.isFallFlying();
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void before(Pre var0) {
      if (!var0.isCanceled() && var0.getEntity() instanceof AbstractClientPlayer var1 && prone(var1)) {
         float var3 = Mth.rotLerp(var0.getPartialTick(), var1.yBodyRotO, var1.yBodyRot) * (float) (Math.PI / 180.0);
         var0.getPoseStack().pushPose();
         var0.getPoseStack().translate(-Mth.sin(var3) * 0.55, 0.0, Mth.cos(var3) * 0.55);
         SHIFTED.add(var1.getId());
      }
   }

   @SubscribeEvent
   public static void after(Post var0) {
      if (SHIFTED.remove(var0.getEntity().getId())) {
         var0.getPoseStack().popPose();
      }
   }
}
