package com.flpv.diag;

import com.flpv.economy.FLPVGunTimes;
import com.tacz.guns.api.entity.ShootResult;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import net.minecraft.server.level.ServerPlayer;

public final class DiagShots {
   private static final ShootResult[] KINDS = ShootResult.values();
   private static final LongAdder[] COUNT = new LongAdder[KINDS.length];
   private static final LongAdder LATE = new LongAdder();
   private static final LongAdder SYNCS = new LongAdder();
   private static final Map<UUID, DiagShots.Shooter> SHOOTERS = new ConcurrentHashMap<>();
   private static final MethodHandle CLOCK = clock();

   private DiagShots() {
   }

   private static MethodHandle clock() {
      try {
         return MethodHandles.publicLookup().findStatic(Class.forName("com.tacz.guns.util.time.GunTime"), "nowMillis", MethodType.methodType(long.class));
      } catch (ReflectiveOperationException var1) {
         return null;
      }
   }

   public static void shot(ServerPlayer var0, ShootResult var1, long var2) {
      if (var1 != null) {
         COUNT[var1.ordinal()].increment();
         DiagShots.Shooter var4 = SHOOTERS.get(var0.getUUID());
         if (var4 == null) {
            SHOOTERS.put(var0.getUUID(), var4 = new DiagShots.Shooter(var0.getGameProfile().getName()));
         }

         var4.all.increment();
         if (var1 != ShootResult.SUCCESS) {
            var4.refused.increment();
            if (var1 == ShootResult.NETWORK_FAIL) {
               var4.net.increment();
            }
         } else if (CLOCK != null) {
            try {
               long var5 = (long)CLOCK.invokeExact() - var2;
               if (var5 < -300L || var5 > 400L) {
                  LATE.increment();
               }
            } catch (Throwable var7) {
            }
         }
      }
   }

   public static void sync() {
      SYNCS.increment();
   }

   static void write(StringBuilder var0) {
      long var1 = 0L;
      long var3 = COUNT[ShootResult.SUCCESS.ordinal()].sum();

      for (LongAdder var8 : COUNT) {
         var1 += var8.sum();
      }

      var0.append("-- Выстрелы игроков с запуска: принято ")
         .append(var3)
         .append(", отказано ")
         .append(var1 - var3)
         .append(String.format(Locale.ROOT, " (%.1f%%)", 100.0 * (var1 - var3) / Math.max(1L, var1)));

      for (int var9 = 0; var9 < KINDS.length; var9++) {
         if (KINDS[var9] != ShootResult.SUCCESS && COUNT[var9].sum() > 0L) {
            var0.append("; ").append(word(KINDS[var9].name())).append(' ').append(COUNT[var9].sum());
         }
      }

      var0.append(".\n   Приняты с разницей часов больше 0.3 с (раньше пропадали): ")
         .append(LATE.sum())
         .append(". Часы сверены ")
         .append(SYNCS.sum())
         .append(" раз. Перезарядка укорочена до анимации игроков: ")
         .append(FLPVGunTimes.shortened())
         .append(" ств.\n");
      ArrayList<DiagShots.Shooter> var10 = new ArrayList<>(SHOOTERS.values());
      var10.removeIf(var0x -> var0x.net.sum() == 0L);
      var10.sort((var0x, var1x) -> Long.compare(var1x.net.sum(), var0x.net.sum()));
      if (!var10.isEmpty()) {
         var0.append("   Больше всего отказов «сеть»: ");
      }

      for (int var11 = 0; var11 < Math.min(8, var10.size()); var11++) {
         DiagShots.Shooter var12 = (DiagShots.Shooter)var10.get(var11);
         var0.append(var11 == 0 ? "" : ", ").append(var12.name).append(' ').append(var12.net.sum()).append(" из ").append(var12.all.sum());
      }

      var0.append(var10.isEmpty() ? "\n" : "\n\n");
   }

   private static String word(String var0) {
      return switch (var0) {
         case "COOL_DOWN" -> "пауза между выстрелами";
         case "NETWORK_FAIL" -> "сеть (часы разошлись)";
         case "IS_RELOADING" -> "перезарядка";
         case "IS_DRAWING", "NOT_DRAW" -> "достаёт";
         case "IS_BOLTING", "NEED_BOLT" -> "затвор";
         case "IS_SPRINTING" -> "бежит";
         case "IS_MELEE" -> "удар";
         case "NO_AMMO" -> "нет патронов";
         case "OVERHEATED" -> "перегрев";
         case "FORGE_EVENT_CANCEL" -> "запрет наших правил";
         default -> var0;
      };
   }

   static {
      for (int var0 = 0; var0 < COUNT.length; var0++) {
         COUNT[var0] = new LongAdder();
      }
   }

   private static final class Shooter {
      final String name;
      final LongAdder all = new LongAdder();
      final LongAdder refused = new LongAdder();
      final LongAdder net = new LongAdder();

      Shooter(String var1) {
         this.name = var1;
      }
   }
}
