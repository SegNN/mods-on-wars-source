package com.flpv.client;

import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.event.common.GunReloadEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVLicenceClient {
   private static volatile boolean weaponBlocked;
   private static volatile int price = -1;
   private static long toldAt;

   private FLPVLicenceClient() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         weaponBlocked = !var1.readBoolean();
         price = var1.readVarInt();
      }
   }

   public static int price() {
      return price;
   }

   public static boolean weaponBlocked() {
      return weaponBlocked;
   }

   private static void tell() {
      long var0 = System.currentTimeMillis();
      if (var0 - toldAt >= 1500L) {
         toldAt = var0;
         LocalPlayer var2 = Minecraft.getInstance().player;
         if (var2 != null) {
            var2.displayClientMessage(Component.literal("§cУ вас нет лицензии на табельное оружие — получите у сотрудника ВП"), true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onShoot(GunShootEvent var0) {
      if (weaponBlocked && var0.getLogicalSide().isClient() && var0.getShooter() == Minecraft.getInstance().player) {
         var0.setCanceled(true);
         tell();
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void onReload(GunReloadEvent var0) {
      if (weaponBlocked && var0.getLogicalSide().isClient() && var0.getEntity() == Minecraft.getInstance().player) {
         var0.setCanceled(true);
         tell();
      }
   }

   public static boolean refuseAim() {
      if (weaponBlocked) {
         tell();
      }

      return weaponBlocked;
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && weaponBlocked) {
         LocalPlayer var1 = Minecraft.getInstance().player;
         if (var1 != null) {
            try {
               IClientPlayerGunOperator var2 = IClientPlayerGunOperator.fromLocalPlayer(var1);
               if (var2 != null && var2.isAim()) {
                  var2.aim(false);
                  tell();
               }
            } catch (Throwable var3) {
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      weaponBlocked = false;
      price = -1;
   }
}
