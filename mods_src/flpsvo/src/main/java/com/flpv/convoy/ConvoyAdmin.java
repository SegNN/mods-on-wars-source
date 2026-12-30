package com.flpv.convoy;

import com.flpv.apps.FLPVApps;
import com.flpv.server.FLPVAuthStorage;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class ConvoyAdmin {
   public static final String APP = "cvy";
   public static final int C_STATE = 1;
   public static final int C_ACT = 2;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;

   private ConvoyAdmin() {
   }

   private static boolean staff(ServerPlayer var0) {
      return var0 != null && var0.hasPermissions(2) && FLPVAuthStorage.isAuthenticated(var0.getUUID());
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (staff(var0)) {
         if (var1 == 1) {
            sendState(var0);
         } else if (var1 == 2) {
            String var3 = var2.readUtf(24);
            String var4 = var2.readUtf(8);
            String var5 = var2.readUtf(40);
            String var6 = var2.readUtf(40);
            ConvoyScheduler.Reply var7 = act(var0, var3, var4, var5, var6);
            FLPVApps.send(var0, "cvy", 2, var1x -> {
               var1x.writeBoolean(var7.ok());
               var1x.writeUtf(var7.text(), 160);
            });
            sendState(var0);
         }
      }
   }

   private static ConvoyScheduler.Reply ok(String var0) {
      return new ConvoyScheduler.Reply(true, var0);
   }

   private static ConvoyScheduler.Reply of(String var0, String var1) {
      return var0 == null ? ok(var1) : new ConvoyScheduler.Reply(false, var0);
   }

   static ConvoyScheduler.Reply act(ServerPlayer var0, String var1, String var2, String var3, String var4) {
      ConvoySide var5 = ConvoySide.byId(var2);
      MinecraftServer var6 = var0.server;
      switch (var1) {
         case "enableall":
            FLPVConvoys.setEnabled(true);
            return ok("Конвои включены.");
         case "disableall":
            FLPVConvoys.setEnabled(false);
            ConvoyScheduler.stop(var6, "all", null);
            return ok("Конвои выключены, идущие убраны.");
         case "reload":
            FLPVConvoys.load();
            return ok("convoys.json прочитан заново.");
         case "stopid":
            return ConvoyScheduler.stop(var6, var3, null) > 0 ? ok("Конвой убран.") : new ConvoyScheduler.Reply(false, "Такого конвоя уже нет.");
         case "stopall":
            int var15 = ConvoyScheduler.stop(var6, "all", var5);
            return ok("Убрано конвоев: " + var15 + ".");
         default:
            if (var5 == null) {
               return new ConvoyScheduler.Reply(false, "Сторона не задана.");
            } else {
               switch (var1) {
                  case "start":
                     return ConvoyScheduler.startNow(var6, var5, var3.isEmpty() ? null : var3);
                  case "sideon":
                     return of(FLPVConvoys.setSideEnabled(var5, true), "Конвои " + var5.title() + " включены.");
                  case "sideoff":
                     String var14 = FLPVConvoys.setSideEnabled(var5, false);
                     ConvoyScheduler.stop(var6, "all", var5);
                     return of(var14, "Конвои " + var5.title() + " выключены, идущие убраны.");
                  case "interval":
                     try {
                        return of(FLPVConvoys.setInterval(var5, Double.parseDouble(var4.replace(',', '.'))), "Интервал изменён.");
                     } catch (NumberFormatException var11) {
                        return new ConvoyScheduler.Reply(false, "Интервал: число часов.");
                     }
                  case "spawnon":
                     return of(FLPVConvoys.setSpawnEnabled(var5, var3, true), "Точка включена.");
                  case "spawnoff":
                     return of(FLPVConvoys.setSpawnEnabled(var5, var3, false), "Точка выключена.");
                  case "spawnadd":
                     return of(
                        FLPVConvoys.addSpawn(
                           var5, var3, var0.level().dimension().location().toString(), var0.getX(), var0.getY(), var0.getZ(), var0.getYRot()
                        ),
                        "Точка спавна поставлена на вашем месте. Добавьте точки маршрута."
                     );
                  case "spawnremove":
                     ConvoyRuntime.Active var13 = ConvoyRuntime.aliveOf(var5, var3);
                     if (var13 != null) {
                        ConvoyScheduler.stop(var6, var13.shortId(), var5);
                     }

                     return of(FLPVConvoys.removeSpawn(var5, var3), "Точка спавна удалена.");
                  case "spawnclass":
                     return of(FLPVConvoys.setSpawnClass(var5, var3, var4), "Класс точки изменён.");
                  case "routeadd":
                     FLPVConvoys.Spawn var9 = FLPVConvoys.findSpawn(var5, var3);
                     if (var9 != null && !var9.dim.equals(var0.level().dimension().location().toString())) {
                        return new ConvoyScheduler.Reply(false, "Маршрут идёт в измерении точки спавна (" + var9.dim + ").");
                     }

                     return of(FLPVConvoys.routeAdd(var5, var3, var0.getX(), var0.getY(), var0.getZ()), "Точка маршрута поставлена на вашем месте.");
                  case "routeclear":
                     return of(FLPVConvoys.routeClear(var5, var3), "Маршрут очищен.");
                  case "classadd":
                     return of(FLPVConvoys.addClass(var5, var3), "Класс создан: машины в него добавляются командой /fp convoy class vehicle grab.");
                  case "classremove":
                     return of(FLPVConvoys.removeClass(var5, var3), "Класс удалён.");
                  case "classhp":
                     try {
                        return of(FLPVConvoys.setClassHp(var5, var3, Double.parseDouble(var4.replace(',', '.'))), "HP ботов изменён.");
                     } catch (NumberFormatException var10) {
                        return new ConvoyScheduler.Reply(false, "HP: число.");
                     }
                  default:
                     return new ConvoyScheduler.Reply(false, "Неизвестное действие.");
               }
            }
      }
   }

   public static void sendState(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      int var3 = var0.server.getTickCount();
      FLPVApps.send(var0, "cvy", 1, var3x -> {
         synchronized (FLPVConvoys.class) {
            FLPVConvoys.Config var5 = FLPVConvoys.config();
            var3x.writeBoolean(var5.enabled);
            var3x.writeLong(var1);
            var3x.writeVarInt(var5.ttlMinutes);
            ConvoySide[] var6 = ConvoySide.values();
            var3x.writeVarInt(var6.length);

            for (ConvoySide var10 : var6) {
               FLPVConvoys.Side var11 = FLPVConvoys.side(var10);
               var3x.writeUtf(var10.id(), 8);
               var3x.writeBoolean(var11.enabled);
               var3x.writeDouble(var11.intervalHours);
               var3x.writeVarInt(var11.classes.size());

               for (FLPVConvoys.ConvoyClass var13 : var11.classes) {
                  var3x.writeUtf(var13.name, 32);
                  var3x.writeFloat(var13.botHp);
                  List<FLPVConvoys.Vehicle> var14 = FLPVConvoys.ordered(var13);
                  var3x.writeVarInt(var14.size());

                  for (FLPVConvoys.Vehicle var16 : var14) {
                     var3x.writeUtf(var16.model, 64);
                     var3x.writeVarInt(var16.slot);
                     var3x.writeVarInt(var16.bots);
                  }
               }

               var3x.writeVarInt(var11.spawns.size());

               for (FLPVConvoys.Spawn var25 : var11.spawns) {
                  ConvoyRuntime.Active var26 = ConvoyRuntime.aliveOf(var10, var25.name);
                  var3x.writeUtf(var25.name, 32);
                  var3x.writeBoolean(var25.enabled);
                  var3x.writeUtf(var25.className, 32);
                  var3x.writeVarInt(var25.route.size());
                  var3x.writeLong(ConvoyScheduler.nextDueMs(var10, var25));
                  var3x.writeUtf(var26 == null ? "" : var26.shortId(), 8);
               }
            }
         }

         ConvoyRuntime.Active[] var19 = ConvoyRuntime.snapshot();
         var3x.writeVarInt(var19.length);

         for (ConvoyRuntime.Active var23 : var19) {
            var3x.writeUtf(var23.shortId(), 8);
            var3x.writeUtf(var23.side.id(), 8);
            var3x.writeUtf(var23.className, 32);
            var3x.writeUtf(var23.spawnName, 32);
            var3x.writeVarInt((int)Math.min(100000L, (var3 - var23.bornTick) / 20L));
            var3x.writeVarInt(var23.vehiclesAlive);
            var3x.writeVarInt(var23.vehicleTotal());
            var3x.writeVarInt(var23.botsAlive);
            var3x.writeVarInt(var23.botTotal());
            var3x.writeBoolean(var23.stalled);
         }
      });
   }
}
