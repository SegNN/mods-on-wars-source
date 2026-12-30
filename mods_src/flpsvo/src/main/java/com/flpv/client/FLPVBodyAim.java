package com.flpv.client;

import com.flpv.client.gunpose.GunPoses;
import com.tacz.guns.api.item.IGun;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent.Post;
import net.minecraftforge.client.event.RenderLivingEvent.Pre;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVBodyAim {
   private static final Map<Integer, float[]> SAVED = new HashMap<>();
   private static int applied;
   private static boolean off;

   public static int pending() {
      return SAVED.size();
   }

   public static void testOff(boolean var0) {
      off = var0;
   }

   private FLPVBodyAim() {
   }

   public static int applied() {
      return applied;
   }

   private static boolean armed(Player var0) {
      ItemStack var1 = var0.getMainHandItem();
      return !var1.isEmpty() && var1.getItem() instanceof IGun;
   }

   private static boolean applies(Player var0) {
      if (!var0.isPassenger() && !var0.isSleeping() && !var0.isFallFlying() && !var0.isSwimming() && !var0.isAutoSpinAttack() && var0.isAlive()) {
         Pose var1 = var0.getPose();
         return (var1 == Pose.STANDING || var1 == Pose.CROUCHING) && armed(var0) && !GunPoses.drives(var0);
      } else {
         return false;
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void pre(Pre<?, ?> var0) {
      if (!off && var0.getEntity() instanceof Player var1 && applies(var1)) {
         Minecraft var3 = Minecraft.getInstance();
         if (var1 != var3.player || !var3.options.getCameraType().isFirstPerson()) {
            SAVED.put(var1.getId(), new float[]{var1.yBodyRot, var1.yBodyRotO});
            var1.yBodyRot = var1.yHeadRot;
            var1.yBodyRotO = var1.yHeadRotO;
            applied++;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void post(Post<?, ?> var0) {
      if (var0.getEntity() instanceof Player var1) {
         float[] var3 = SAVED.remove(var1.getId());
         if (var3 != null) {
            var1.yBodyRot = var3[0];
            var1.yBodyRotO = var3[1];
         }
      }
   }
}
