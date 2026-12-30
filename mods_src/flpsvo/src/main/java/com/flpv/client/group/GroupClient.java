package com.flpv.client.group;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class GroupClient {
   private static Map<UUID, String> members = Map.of();

   private GroupClient() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         LinkedHashMap var2 = new LinkedHashMap();

         for (int var3 = var1.readVarInt(); var3 > 0; var3--) {
            var2.put(var1.readUUID(), var1.readUtf(64));
         }

         members = var2;
      }
   }

   @SubscribeEvent
   public static void onGroupLeft(LoggingOut var0) {
      members = Map.of();
   }

   public static boolean mine(UUID var0) {
      if (var0 != null && !members.isEmpty() && members.containsKey(var0)) {
         Minecraft var1 = Minecraft.getInstance();
         return var1.player == null || !var0.equals(var1.player.getUUID());
      } else {
         return false;
      }
   }

   public static int size() {
      return members.size();
   }

   public static boolean leads() {
      Minecraft var0 = Minecraft.getInstance();
      return var0.player != null && !members.isEmpty() && members.keySet().iterator().next().equals(var0.player.getUUID());
   }

   public static void test(Map<UUID, String> var0) {
      members = new LinkedHashMap<>(var0);
   }

   public static String testState() {
      return size() + "|" + leads() + "|" + String.join(",", members.values());
   }
}
