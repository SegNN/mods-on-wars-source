package com.flpv.compat;

import com.flpv.FLPV;
import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

final class FLPVDroneSight {
   private static final double SEEN_SQR = 1.6777216E7;
   private static final double HEARD_SQR = 2250000.0;
   private static final String PACKETS = "com.fullfud.fullfud.core.network.packet.";
   private static boolean looked;
   private static SimpleChannel channel;
   private static Constructor<?> missilePicture;
   private static Constructor<?> shahedPicture;
   private static Constructor<?> shahedEngine;

   private FLPVDroneSight() {
   }

   private static boolean ready() {
      if (!looked) {
         looked = true;

         try {
            Class var0 = double.class;
            Class var1 = float.class;
            Class var2 = boolean.class;
            Class var3 = int.class;
            missilePicture = Class.forName("com.fullfud.fullfud.core.network.packet.Fp5GhostUpdatePacket")
               .getConstructor(UUID.class, var0, var0, var0, var1, var1, var1, var2, var2, var2, var2, var3, var2, var3);
            shahedPicture = Class.forName("com.fullfud.fullfud.core.network.packet.ShahedGhostUpdatePacket")
               .getConstructor(UUID.class, var0, var0, var0, var0, var0, var0, var1, var1, var1, var1, var3, var2, var2, var2, byte.class);
            shahedEngine = Class.forName("com.fullfud.fullfud.core.network.packet.DroneAudioLoopPacket")
               .getConstructor(byte.class, UUID.class, var0, var0, var0, var1, var1, var1, var2);
            channel = (SimpleChannel)Class.forName("com.fullfud.fullfud.core.network.FullfudNetwork").getMethod("getChannel").invoke(null);
         } catch (LinkageError | RuntimeException | ReflectiveOperationException var4) {
            channel = null;
            FLPV.LOGGER
               .warn(
                  "FrontPole: /shadedwar pusk: this Shaded War has no distant picture of a drone, a launch is seen only near loaded chunks: {}",
                  var4.toString()
               );
         }
      }

      return channel != null;
   }

   static void show(FLPVDronePusk.Launch var0, double var1, double var3, double var5) {
      int var7 = var0.pictures++;
      boolean var8 = var0.real != null ? !var0.kind.missile : (var0.kind.missile ? var7 % 5 < 2 : var7 % 4 == 0);
      boolean var9 = var0.real == null && !var0.kind.missile && var7 % 8 == 0;
      if ((var8 || var9) && ready()) {
         send(var0, var1, var3, var5, var8, var9, false);
      }
   }

   static void gone(FLPVDronePusk.Launch var0) {
      if (ready()) {
         send(var0, 0.0, 0.0, 0.0, true, !var0.kind.missile, true);
      }
   }

   private static void send(FLPVDronePusk.Launch var0, double var1, double var3, double var5, boolean var7, boolean var8, boolean var9) {
      try {
         boolean var10 = var0.kind == FLPVDronePusk.Kind.SHAHED238;
         Object var11 = null;
         Object var12 = null;

         for (ServerPlayer var14 : var0.level.players()) {
            double var15 = var14.distanceToSqr(var0.x, var0.y, var0.z);
            if (var7 && var15 <= 1.6777216E7) {
               if (var11 == null) {
                  var11 = var0.kind.missile
                     ? missilePicture.newInstance(
                        var0.id,
                        var0.x,
                        var0.y,
                        var0.z,
                        var0.yaw - 180.0F,
                        var0.pitch + (var0.kind == FLPVDronePusk.Kind.FLAMINGO ? 12.5F : 0.0F),
                        var0.roll,
                        false,
                        true,
                        false,
                        var9,
                        0,
                        var0.kind == FLPVDronePusk.Kind.GERAN,
                        0
                     )
                     : shahedPicture.newInstance(
                        var0.id, var0.x, var0.y, var0.z, var1, var3, var5, var0.yaw, var0.pitch, var0.roll, 0.65F, 0, false, var10, var9, (byte)0
                     );
               }

               channel.send(PacketDistributor.PLAYER.with(() -> var14), var11);
            }

            if (var8 && var15 <= 2250000.0) {
               if (var12 == null) {
                  var12 = shahedEngine.newInstance(
                     (byte)(var10 ? 2 : 1), var0.id, var0.x, var0.y, var0.z, var9 ? 0.0F : 0.755F, var10 ? 1.26F : 0.92F, 0.0F, !var9
                  );
               }

               channel.send(PacketDistributor.PLAYER.with(() -> var14), var12);
            }
         }
      } catch (RuntimeException | ReflectiveOperationException var18) {
         channel = null;
         FLPV.LOGGER.warn("FrontPole: /shadedwar pusk: the distant picture failed: {}", var18.toString());
      }
   }

   static void timer(MinecraftServer var0, List<FLPVDronePusk.Launch> var1) {
      LinkedHashMap<UUID, List<FLPVDronePusk.Launch>> var2 = new LinkedHashMap<>();

      for (FLPVDronePusk.Launch var4 : var1) {
         if (!var4.done) {
            var2.computeIfAbsent(var4.operator, var0x -> new ArrayList<>()).add(var4);
         }
      }

      var2.forEach((var1x, var2x) -> {
         ServerPlayer var3 = var0.getPlayerList().getPlayer(var1x);
         if (var3 != null) {
            var2x.sort(Comparator.comparingInt(var0xx -> {
               int var1xx = FLPVDronePusk.secondsLeft(var0xx);
               return var1xx < 0 ? Integer.MAX_VALUE : var1xx;
            }));
            StringBuilder var4x = new StringBuilder();

            for (int var5 = 0; var5 < Math.min(3, var2x.size()); var5++) {
               FLPVDronePusk.Launch var6 = (FLPVDronePusk.Launch)var2x.get(var5);
               int var7 = FLPVDronePusk.secondsLeft(var6);
               if (var5 > 0) {
                  var4x.append(" §8| ");
               }

               var4x.append("§6").append(var6.kind.label).append(var7 < 0 ? "§7: кружит, у цели нет игроков" : "§f: удар через §e" + clock(var7));
               if (var7 >= 0 && var2x.size() == 1) {
                  var4x.append(" §7(").append((int)var6.position().distanceTo(var6.target)).append(" бл.)");
               }
            }

            if (var2x.size() > 3) {
               var4x.append(" §8+").append(var2x.size() - 3);
            }

            var3.displayClientMessage(Component.literal(var4x.toString()), true);
         }
      });
   }

   static String clock(int var0) {
      return var0 < 60 ? var0 + " с" : var0 / 60 + (var0 % 60 < 10 ? ":0" : ":") + var0 % 60;
   }
}
