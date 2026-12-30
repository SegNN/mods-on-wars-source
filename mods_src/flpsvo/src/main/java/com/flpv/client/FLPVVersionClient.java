package com.flpv.client;

import com.flpv.network.FLPVHelloC2SPacket;
import com.flpv.network.FLPVNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class FLPVVersionClient {
   private static volatile int serverRevision = -1;
   private static int ticksSinceJoin = 0;
   private static boolean waiting = false;
   private static boolean warned = false;

   private FLPVVersionClient() {
   }

   @SubscribeEvent
   public static void onJoin(LoggingIn var0) {
      serverRevision = -1;
      ticksSinceJoin = 0;
      waiting = true;
      warned = false;
      FLPVNetwork.sendToServerSafe(new FLPVHelloC2SPacket(20261228));
      FLPVClientReport.send();
   }

   @SubscribeEvent
   public static void onLeave(LoggingOut var0) {
      waiting = false;
      serverRevision = -1;
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && waiting) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.level != null) {
            if (++ticksSinceJoin >= 120) {
               waiting = false;
               if (serverRevision < 0 && !warned && !var1.hasSingleplayerServer()) {
                  warned = true;
                  var1.player
                     .sendSystemMessage(
                        Component.literal(
                           "§c[FLPV] Сервер не ответил на проверку версии мода: на нём, скорее всего, старая сборка (клиент r20261228). Обмен/обыск ботов, админ-панель, завод и ремонт работать не будут, пока на сервере не заменён flpv-jar."
                        )
                     );
               }
            }
         }
      }
   }

   public static void onServerRevision(int var0) {
      serverRevision = var0;
      waiting = false;
      Minecraft var1 = Minecraft.getInstance();
      if (var0 != 20261228 && !warned && var1.player != null) {
         warned = true;
         var1.player
            .sendSystemMessage(
               Component.literal(
                  "§c[FLPV] Версия мода на сервере ("
                     + var0
                     + ") не совпадает с вашей (20261228). Обновите jar на сервере или у себя, иначе часть функций не заработает."
               )
            );
      }
   }

   public static int serverRevision() {
      return serverRevision;
   }

   public static boolean mismatch() {
      return serverRevision >= 0 && serverRevision != 20261228;
   }

   public static boolean noAnswer() {
      Minecraft var0 = Minecraft.getInstance();
      return serverRevision < 0 && !waiting && var0.level != null && !var0.hasSingleplayerServer();
   }

   public static String problem() {
      if (mismatch()) {
         return "ВЕРСИЯ МОДА НА СЕРВЕРЕ ДРУГАЯ";
      } else {
         return noAnswer() ? "НА СЕРВЕРЕ СТАРАЯ СБОРКА МОДА" : "";
      }
   }
}
