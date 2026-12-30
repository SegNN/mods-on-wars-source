package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.server.FLPVBackendClient;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVMoneyRestore {
   private static final ZoneId MSK = ZoneId.of("Europe/Moscow");
   private static final String REASON = "Операция";

   private FLPVMoneyRestore() {
   }

   private static FLPVMoneyRestore.State state() {
      FLPVMoneyRestore.State var0 = FLPVJson.read(FLPVJson.dir().resolve("money_restore.json"), FLPVMoneyRestore.State.class);
      if (var0 == null) {
         var0 = new FLPVMoneyRestore.State();
      }

      if (var0.done == null) {
         var0.done = new HashSet<>();
      }

      return var0;
   }

   static List<FLPVMoneyRestore.Loss> find(long var0, long var2) {
      Set<String> var4 = state().done;
      ArrayList<FLPVMoneyRestore.Loss> var5 = new ArrayList<>();

      for (Entry<String, List<FLPVBank.Tx>> var7 : FLPVBank.allHistory().entrySet()) {
         for (FLPVBank.Tx var9 : var7.getValue()) {
            if (var9.ts >= var0 && var9.ts <= var2 && var9.delta < 0 && "Операция".equals(var9.text)) {
               FLPVMoneyRestore.Loss var10 = new FLPVMoneyRestore.Loss((String)var7.getKey(), var9.ts, -var9.delta);
               if (!var4.contains(var10.id())) {
                  var5.add(var10);
               }
            }
         }
      }

      return var5;
   }

   public static int pendingForTests(String var0, String var1, String var2) {
      int var3 = 0;

      for (FLPVMoneyRestore.Loss var5 : find(at(var1), at(var2))) {
         if (var5.player().equals(var0)) {
            var3 += var5.dollars();
         }
      }

      return var3;
   }

   private static long at(String var0) {
      var0 = var0.replace('.', ':');
      LocalTime var1 = LocalTime.parse(var0.length() == 4 ? "0" + var0 : var0);
      return LocalDate.now(MSK).atTime(var1).atZone(MSK).toInstant().toEpochMilli();
   }

   private static int run(CommandSourceStack var0, String var1, String var2, boolean var3) {
      long var4;
      long var6;
      try {
         var4 = at(var1);
         var6 = at(var2);
      } catch (Exception var23) {
         var0.sendFailure(Component.literal("§c[Возврат] Время в виде 21.30 (сегодня, МСК)"));
         return 0;
      }

      if (var6 <= var4) {
         var0.sendFailure(Component.literal("§c[Возврат] Конец позже начала"));
         return 0;
      } else {
         List<FLPVMoneyRestore.Loss> var8 = find(var4, var6);
         long var9 = 0L;
         StringBuilder var11 = new StringBuilder();

         for (FLPVMoneyRestore.Loss var13 : var8) {
            var9 += var13.dollars();
            if (var11.length() < 1500) {
               var11.append("\n§f").append(var13.player()).append(" §c-").append(var13.dollars()).append(" $");
            }
         }

         if (!var3) {
            long var25 = var9;
            var0.sendSuccess(
               () -> Component.literal(
                  "§e[Возврат] Списания без причины с "
                     + var1
                     + " до "
                     + var2
                     + " МСК: "
                     + var8.size()
                     + ", всего "
                     + var25
                     + " $"
                     + var11
                     + "\n§eВернуть: §f/fp moneyrestore "
                     + var1
                     + " "
                     + var2
                     + " confirm"
               ),
               false
            );
            return 1;
         } else {
            MinecraftServer var24 = var0.getServer();
            FLPVMoneyRestore.State var26 = state();
            int var14 = 0;
            long var15 = 0L;

            for (FLPVMoneyRestore.Loss var18 : var8) {
               FLPVUserDataManager.UserData var19 = FLPVUserDataManager.getUserData(null, var18.player());
               if (var19 != null) {
                  FLPVBank.note(var18.player(), "Возврат после перезапуска");
                  var19.dollars = (int)Math.min(2147483647L, (long)var19.dollars + var18.dollars());
                  if (!FLPVUserDataManager.saveUserDataChecked(var18.player(), var19)) {
                     var19.dollars = var19.dollars - var18.dollars();
                  } else {
                     var26.done.add(var18.id());
                     var14++;
                     var15 += var18.dollars();
                     ServerPlayer var20 = var24.getPlayerList().getPlayerByName(var18.player());
                     if (var20 != null) {
                        FLPVUserDataManager.triggerSync(var20);
                        var20.sendSystemMessage(Component.literal("§a[Банк] Возвращено после перезапуска сервера: +" + var18.dollars() + " $"));
                     }

                     try {
                        FLPVBackendClient.syncUserDataAsync(var20 != null ? var20.getGameProfile().getName() : var18.player(), var19);
                     } catch (Throwable var22) {
                        FLPV.LOGGER.warn("Money restore: backend sync failed for {}: {}", var18.player(), var22.toString());
                     }

                     FLPVActionLog.log(
                        FLPVLogTypes.Type.MONEY_RESTORE,
                        var0.getTextName(),
                        var18.player(),
                        "Возврат денег игроку "
                           + var18.player()
                           + " после перезапуска сервера: +"
                           + var18.dollars()
                           + " $ (команда /fp moneyrestore, выдал "
                           + var0.getTextName()
                           + ").",
                        var18.dollars(),
                        "$"
                     );
                  }
               }
            }

            FLPVJson.write(FLPVJson.dir().resolve("money_restore.json"), var26, true);
            int var27 = var14;
            long var28 = var15;
            var0.sendSuccess(() -> Component.literal("§a[Возврат] Возвращено " + var27 + " игрокам, всего " + var28 + " $."), true);
            return 1;
         }
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)Commands.literal("moneyrestore").requires(var0x -> var0x.hasPermission(3)))
            .then(
               Commands.argument("from", StringArgumentType.word())
                  .then(
                     ((RequiredArgumentBuilder)Commands.argument("to", StringArgumentType.word())
                           .executes(
                              var0x -> run(
                                 (CommandSourceStack)var0x.getSource(),
                                 StringArgumentType.getString(var0x, "from"),
                                 StringArgumentType.getString(var0x, "to"),
                                 false
                              )
                           ))
                        .then(
                           Commands.literal("confirm")
                              .executes(
                                 var0x -> run(
                                    (CommandSourceStack)var0x.getSource(),
                                    StringArgumentType.getString(var0x, "from"),
                                    StringArgumentType.getString(var0x, "to"),
                                    true
                                 )
                              )
                        )
                  )
            )
      );
   }

   record Loss(String player, long ts, int dollars) {
      String id() {
         return this.player + "@" + this.ts;
      }
   }

   private static final class State {
      Set<String> done = new HashSet<>();
   }
}
