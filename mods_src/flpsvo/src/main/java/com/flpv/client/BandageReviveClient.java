package com.flpv.client;

import com.flpv.client.kpz.CuffDownedClient;
import com.flpv.util.FLPVUtils;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import com.raiiiden.ragdollifiedpr.client.ClientDownedState;
import com.raiiiden.ragdollifiedpr.network.DownedNetwork;
import com.raiiiden.ragdollifiedpr.network.DownedNetwork.ReviveInputPacket;
import com.tacz.guns.api.item.IGun;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class BandageReviveClient {
   private static final double REACH = 2.5;
   private static int target = -1;
   private static int ticks;

   private BandageReviveClient() {
   }

   public static int target() {
      return target;
   }

   public static boolean bandageInHand() {
      LocalPlayer var0 = Minecraft.getInstance().player;
      return var0 != null && FLPVUtils.isBandage(var0.getMainHandItem());
   }

   public static boolean mayLift(int var0) {
      Minecraft var1 = Minecraft.getInstance();
      return var1.level != null && var1.level.getEntity(var0) instanceof Player var2 && !CuffDownedClient.cuffsInHand()
         ? bandageInHand() || FLPVClientData.relationOf(var2) == 1
         : false;
   }

   private static int find(Minecraft var0) {
      LocalPlayer var1 = var0.player;
      if (var1 != null
         && var0.level != null
         && !var1.isSpectator()
         && var1.isAlive()
         && ClientDownedState.localDownedEntityId() < 0
         && ClientDownedState.localDraggingEntityId() < 0) {
         boolean var2 = var1.getMainHandItem().getItem() instanceof IGun;
         Vec3 var3 = var1.getEyePosition();
         Vec3 var4 = var1.getViewVector(1.0F);
         int var5 = -1;
         double var6 = var2 ? 0.985 : 0.8;

         for (int var9 : RagdollifiedApi.getRagdollIds()) {
            if (var9 != var1.getId() && ClientDownedState.isDowned(var9) && ClientDownedState.drag(var9) == null) {
               Vec3 var10 = RagdollifiedApi.getState(var9).map(var0x -> var0x.torsoPosition()).orElse(null);
               if (var10 != null && !(var10.distanceToSqr(var1.position()) > 6.25)) {
                  double var11 = var10.subtract(var3).normalize().dot(var4);
                  if (var11 > var6) {
                     var6 = var11;
                     var5 = var9;
                  }
               }
            }
         }

         return var5;
      } else {
         return -1;
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.level != null) {
            ticks++;
            if (ticks % 2 == 0) {
               target = find(var1);
            }

            if (target >= 0 && ticks % 3 == 0 && var1.screen == null && var1.options.keyUse.isDown() && !var1.player.isShiftKeyDown() && mayLift(target)) {
               DownedNetwork.CHANNEL.sendToServer(new ReviveInputPacket(target));
            }
         } else {
            target = -1;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onUse(InteractionKeyMappingTriggered var0) {
      if (var0.isUseItem() && target >= 0 && bandageInHand()) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player == null || !var1.player.isShiftKeyDown()) {
            var0.setSwingHand(false);
            var0.setCanceled(true);
         }
      }
   }
}
