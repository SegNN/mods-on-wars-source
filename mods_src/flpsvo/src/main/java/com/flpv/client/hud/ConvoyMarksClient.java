package com.flpv.client.hud;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class ConvoyMarksClient {
   private static volatile List<ConvoyMarksClient.Mark> marks = List.of();
   private static volatile long marksAt;

   private ConvoyMarksClient() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         int var2 = var1.readVarInt();
         ArrayList var3 = new ArrayList();

         for (int var4 = 0; var4 < var2 && var4 < 32; var4++) {
            var3.add(new ConvoyMarksClient.Mark(var1.readInt(), var1.readInt(), var1.readInt(), var1.readByte()));
         }

         marks = List.copyOf(var3);
         marksAt = System.currentTimeMillis();
      }
   }

   public static List<ConvoyMarksClient.Mark> marks() {
      return !marks.isEmpty() && System.currentTimeMillis() - marksAt <= 30000L ? marks : List.of();
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut var0) {
      marks = List.of();
   }

   public record Mark(int id, float x, float z, int side) {
   }
}
