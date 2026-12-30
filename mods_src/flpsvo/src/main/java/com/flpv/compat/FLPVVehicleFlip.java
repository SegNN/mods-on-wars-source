package com.flpv.compat;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.ivf.IvfTrackedRighting;
import com.flpv.keys.FLPVVehicleKeys;
import com.flpv.server.admin.FLPVActionLog;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;

public final class FLPVVehicleFlip {
   public static final int TICKS = 200;
   private static final int REPORT_EVERY = 4;
   private static final int BEAT_TIMEOUT = 14;
   private static final double START_REACH = 6.5;
   private static final double KEEP_REACH = 9.0;
   public static final int OP_HOLD = 1;
   public static final int OP_RELEASE = 2;
   public static final int S_PROGRESS = 1;
   public static final int STATE_RUNNING = 0;
   public static final int STATE_DONE = 1;
   public static final int STATE_STOPPED = 2;
   public static final int STATE_REFUSED = 3;
   private static final Map<UUID, FLPVVehicleFlip.Job> JOBS = new ConcurrentHashMap<>();

   private FLPVVehicleFlip() {
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 2) {
         stop(var0, 2, "");
      } else if (var1 == 1) {
         int var3 = var2.readInt();
         long var4 = var0.server.getTickCount();
         FLPVVehicleFlip.Job var6 = JOBS.get(var0.getUUID());
         if (var6 != null) {
            if (var6.entityId == var3) {
               var6.lastBeat = var4;
               return;
            }

            stop(var0, 2, "");
         }

         start(var0, var3, var4);
      }
   }

   private static void start(ServerPlayer var0, int var1, long var2) {
      if (var0.isAlive() && !var0.isSpectator() && !var0.isPassenger()) {
         Entity var4 = var0.serverLevel().getEntity(var1);
         if (var4 != null) {
            if (!var0.hasPermissions(2) && FLPVVehicleKeys.isLocked(var4)) {
               refuse(var0, var1, "Техника заперта ключом");
            } else if (IvfTrackedRighting.isTracked(var4)) {
               if (!IvfTrackedRighting.overturned(var4)) {
                  refuse(var0, var1, "Техника не перевёрнута");
               } else if (!var4.getPassengers().isEmpty()) {
                  refuse(var0, var1, "В технике кто-то сидит");
               } else if (var4.getBoundingBox().distanceToSqr(var0.getEyePosition()) > 42.25) {
                  refuse(var0, var1, "Подойдите ближе");
               } else {
                  FLPVVehicleFlip.Job var7 = new FLPVVehicleFlip.Job(var1, var4, null, var2);
                  JOBS.put(var0.getUUID(), var7);
                  report(var0, var7, 0, "");
               }
            } else if (ModList.get().isLoaded("mts")) {
               Object var5 = FLPVVehicleFlipIv.vehicleOfEntity(var4);
               if (var5 != null) {
                  if (!FLPVVehicleFlipIv.overturned(var5)) {
                     refuse(var0, var1, "Техника не перевёрнута");
                  } else if (FLPVVehicleFlipIv.occupied(var5)) {
                     refuse(var0, var1, "В технике кто-то сидит");
                  } else if (var4.getBoundingBox().distanceToSqr(var0.getEyePosition()) > 42.25) {
                     refuse(var0, var1, "Подойдите ближе");
                  } else {
                     FLPVVehicleFlip.Job var6 = new FLPVVehicleFlip.Job(var1, var5, FLPVVehicleFlipIv.begin(var5), var2);
                     JOBS.put(var0.getUUID(), var6);
                     report(var0, var6, 0, "");
                  }
               }
            }
         }
      }
   }

   private static void refuse(ServerPlayer var0, int var1, String var2) {
      send(var0, var1, 0, 3, var2);
   }

   private static void stop(ServerPlayer var0, int var1, String var2) {
      FLPVVehicleFlip.Job var3 = JOBS.remove(var0.getUUID());
      if (var3 != null) {
         send(var0, var3.entityId, progress(var3), var1, var2);
      }
   }

   private static int progress(FLPVVehicleFlip.Job var0) {
      return Math.min(1000, var0.ticks * 1000 / 200);
   }

   private static void report(ServerPlayer var0, FLPVVehicleFlip.Job var1, int var2, String var3) {
      send(var0, var1.entityId, progress(var1), var2, var3);
   }

   private static void send(ServerPlayer var0, int var1, int var2, int var3, String var4) {
      FLPVApps.send(var0, "flip", 1, var4x -> {
         var4x.writeInt(var1);
         var4x.writeShort(var2);
         var4x.writeByte(var3);
         var4x.writeUtf(var4, 80);
      });
   }

   public static void testFinish(ServerPlayer var0) {
      FLPVVehicleFlip.Job var1 = JOBS.get(var0.getUUID());
      if (var1 != null) {
         var1.ticks = 200;
         if (var1.vehicle instanceof Entity var2) {
            IvfTrackedRighting.rightUp(var2);
         } else {
            FLPVVehicleFlipIv.apply(var1.vehicle, (FLPVVehicleFlipIv.Frame)var1.frame, 1.0);
         }

         JOBS.remove(var0.getUUID());
      }
   }

   public static boolean testHasJob(ServerPlayer var0) {
      return JOBS.containsKey(var0.getUUID());
   }

   @SubscribeEvent
   public static void tick(ServerTickEvent var0) {
      if (var0.phase == Phase.START && !JOBS.isEmpty()) {
         long var1 = var0.getServer().getTickCount();
         Iterator var3 = JOBS.entrySet().iterator();

         while (var3.hasNext()) {
            Entry var4 = (Entry)var3.next();
            FLPVVehicleFlip.Job var5 = (FLPVVehicleFlip.Job)var4.getValue();
            ServerPlayer var6 = var0.getServer().getPlayerList().getPlayer((UUID)var4.getKey());
            if (var6 == null) {
               var3.remove();
            } else {
               try {
                  String var7 = null;
                  Entity var8 = var6.serverLevel().getEntity(var5.entityId);
                  if (!var6.isAlive() || var6.isPassenger()) {
                     var7 = "";
                  } else if (var8 != null && !var8.isRemoved()) {
                     if (var1 - var5.lastBeat > 14L) {
                        var7 = "";
                     } else if (var8.getBoundingBox().distanceToSqr(var6.getEyePosition()) > 81.0) {
                        var7 = "Вы отошли от техники";
                     } else if (var5.vehicle instanceof Entity var9 ? !var9.getPassengers().isEmpty() : FLPVVehicleFlipIv.occupied(var5.vehicle)) {
                        var7 = "В технике кто-то сидит";
                     } else if (!(
                        var5.vehicle instanceof Entity var10
                           ? IvfTrackedRighting.overturned(var10)
                           : FLPVVehicleFlipIv.overturned(var5.vehicle) || var5.ticks != 0
                     )) {
                        var7 = "Техника не перевёрнута";
                     }
                  } else {
                     var7 = "Техника исчезла";
                  }

                  if (var7 != null) {
                     FLPV.LOGGER
                        .debug(
                           "Vehicle flip of {} stopped after {} ticks: {}",
                           new Object[]{var6.getGameProfile().getName(), var5.ticks, var7.isEmpty() ? "released or timed out" : var7}
                        );
                     var3.remove();
                     send(var6, var5.entityId, progress(var5), 2, var7);
                  } else {
                     var5.ticks++;
                     if (var5.vehicle instanceof Entity var13) {
                        if (var5.ticks < 200) {
                           if (var5.ticks % 4 == 0) {
                              report(var6, var5, 0, "");
                           }
                        } else {
                           var3.remove();
                           String var15 = IvfTrackedRighting.rightUp(var13);
                           if (var15 != null) {
                              send(var6, var5.entityId, progress(var5), 2, var15);
                           } else {
                              send(var6, var5.entityId, 1000, 1, "Техника поставлена на гусеницы");
                              FLPVActionLog.log(
                                 var6.getGameProfile().getName(), var6.getGameProfile().getName(), "техника: поставил на гусеницы, " + var8.blockPosition().toShortString()
                              );
                           }
                        }
                     } else if (!FLPVVehicleFlipIv.apply(var5.vehicle, (FLPVVehicleFlipIv.Frame)var5.frame, Math.min(1.0, var5.ticks / 200.0))) {
                        var3.remove();
                        FLPV.LOGGER.warn("Vehicle flip of {} stopped: the turn gave numbers that are not finite", var6.getGameProfile().getName());
                        send(var6, var5.entityId, progress(var5), 2, "Не получилось повернуть технику");
                     } else if (var5.ticks >= 200) {
                        var3.remove();
                        send(var6, var5.entityId, 1000, 1, "Техника поставлена на колёса");
                        FLPVActionLog.log(var6.getGameProfile().getName(), var6.getGameProfile().getName(), "техника: поставил на колёса, " + var8.blockPosition().toShortString());
                     } else if (var5.ticks % 4 == 0) {
                        report(var6, var5, 0, "");
                     }
                  }
               } catch (Throwable var12) {
                  var3.remove();
                  FLPV.LOGGER.warn("Vehicle flip job failed and was dropped: {}", var12.toString());
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void loggedOut(PlayerLoggedOutEvent var0) {
      JOBS.remove(var0.getEntity().getUUID());
   }

   private static final class Job {
      final int entityId;
      final Object vehicle;
      final Object frame;
      int ticks;
      long lastBeat;

      Job(int var1, Object var2, Object var3, long var4) {
         this.entityId = var1;
         this.vehicle = var2;
         this.frame = var3;
         this.lastBeat = var4;
      }
   }
}
