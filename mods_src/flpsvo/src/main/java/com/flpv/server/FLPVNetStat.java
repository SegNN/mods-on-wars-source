package com.flpv.server;

import com.flpv.diag.FLPVDiag;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class FLPVNetStat {
   private static Map<String, long[]> base = Map.of();
   private static volatile long since = System.currentTimeMillis();

   private FLPVNetStat() {
   }

   public static void reset() {
      base = FLPVDiag.sent();
      since = System.currentTimeMillis();
   }

   public static List<String> report(int var0) {
      double var1 = Math.max(1.0, (System.currentTimeMillis() - since) / 1000.0);
      ArrayList<Entry<String, long[]>> var3 = new ArrayList<>();
      long var4 = 0L;
      long var6 = 0L;

      for (Entry var9 : FLPVDiag.sent().entrySet()) {
         long[] var10 = base.getOrDefault(var9.getKey(), new long[2]);
         long[] var11 = new long[]{((long[])var9.getValue())[0] - var10[0], ((long[])var9.getValue())[1] - var10[1]};
         if (var11[0] > 0L) {
            var4 += var11[0];
            var6 += var11[1];
            var3.add(Map.entry((String)var9.getKey(), var11));
         }
      }

      var3.sort((var0x, var1x) -> Long.compare(var1x.getValue()[1], var0x.getValue()[1]));
      ArrayList<String> var12 = new ArrayList<>();
      var12.add(String.format(Locale.ROOT, "§6[Сеть] за %.0f с: %.0f пакетов/с всего, %.1f КБ/с до сжатия", var1, var4 / var1, var6 / 1024.0 / var1));

      for (int var13 = 0; var13 < Math.min(var0, var3.size()); var13++) {
         Entry var14 = (Entry)var3.get(var13);
         var12.add(
            String.format(
               Locale.ROOT,
               "§f%s §7%.1f пак/с, %.1f КБ/с",
               var14.getKey(),
               ((long[])var14.getValue())[0] * 1.0 / var1,
               ((long[])var14.getValue())[1] / 1024.0 / var1
            )
         );
      }

      return var12;
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("netstat").requires(var0x -> var0x.hasPermission(2))).executes(var0x -> {
         for (String var2 : report(14)) {
            ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var2), false);
         }

         return 1;
      })).then(Commands.literal("reset").executes(var0x -> {
         reset();
         ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Сеть] Счётчик сброшен."), false);
         return 1;
      })));
   }
}
