package com.flpv.client.c4;

import com.flpv.compat.c4.FLPVC4Rules;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent.Post;
import net.minecraftforge.client.event.RenderPlayerEvent.Pre;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVPhoneClient {
   private static Player rendering;
   public static volatile int posedFrames;

   private FLPVPhoneClient() {
   }

   @SubscribeEvent
   public static void drawingPlayer(Pre var0) {
      rendering = var0.getEntity();
   }

   @SubscribeEvent
   public static void drawnPlayer(Post var0) {
      rendering = null;
   }

   public static Player rendering() {
      return rendering;
   }

   public static boolean holdsPhone(LivingEntity var0) {
      return var0 instanceof Player var1 && FLPVC4Rules.isNokia(var1.getMainHandItem());
   }

   public static boolean phonePose(LivingEntity var0) {
      return var0 != null && var0.isPassenger() && holdsPhone(var0);
   }

   public static void pose(PlayerModel<?> var0, LivingEntity var1) {
      Minecraft var2 = Minecraft.getInstance();
      if (var1 != var2.player || !var2.options.getCameraType().isFirstPerson()) {
         boolean var3 = var1.getMainArm() == HumanoidArm.RIGHT;
         ModelPart var4 = var3 ? var0.rightArm : var0.leftArm;
         ModelPart var5 = var3 ? var0.rightSleeve : var0.leftSleeve;
         float var6 = Mth.clamp(var0.head.xRot, -0.8F, 0.9F);
         var4.xRot = -1.2F + var6 * 0.55F;
         var4.yRot = (var3 ? -0.42F : 0.42F) + Mth.clamp(var0.head.yRot, -0.6F, 0.6F) * 0.35F;
         var4.zRot = 0.0F;
         var5.copyFrom(var4);
         posedFrames++;
      }
   }
}
