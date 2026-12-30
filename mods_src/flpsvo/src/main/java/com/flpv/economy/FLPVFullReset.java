package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVBank;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVDossier;
import com.flpv.faction.FLPVServiceRecord;
import com.flpv.org.FLPVContracts;
import com.flpv.org.FLPVOrgs;
import com.flpv.pvp.FLPVPvp;
import com.flpv.server.FLPVServerEvents;
import com.flpv.server.FLPVStats;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVFullReset {
   private static final List<String> FILES = List.of(
      "treasury.json",
      "faction_materials.json",
      "unit_treasury.json",
      "treasury_log.json",
      "orgs.json",
      "org_contracts.json",
      "pvp_data.json",
      "bank_pending.json"
   );

   private FLPVFullReset() {
   }

   public static synchronized String reset(MinecraftServer var0, String var1) {
      return reset(var0, var1, false);
   }

   public static synchronized String reset(MinecraftServer var0, String var1, boolean var2) {
      String var3 = backup();
      if (var2 && var3.isEmpty()) {
         throw new IllegalStateException("the backup of the economy failed (see 'Full reset: the backup failed' above): nothing was reset");
      } else {
         long var4 = 0L;
         long var6 = 0L;

         for (FLPVContracts.Contract var9 : FLPVContracts.all()) {
            if ("OPEN".equals(var9.status) || "TAKEN".equals(var9.status)) {
               FLPVContracts.cancelAdmin(var0, var9.id);
            }
         }

         for (FLPVTeam var11 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
            var4 += FLPVTreasury.dollars(var11);
            var6 += FLPVMaterials.faction(var11);
            FLPVTreasury.setDollars(var11, 0L);
            FLPVMaterials.setFaction(var11, 0);
         }

         int var18 = FLPVUnitTreasury.clearAll();
         FLPVOrgs.clearBalances();
         FLPVTreasuryLog.clearAll();
         FLPVServiceRecord.clearAll();
         FLPVDossier.clearAll();
         long var20 = FLPVBank.clearPending();
         long[] var21 = FLPVPvp.wipeDollars();
         FLPVStats.reset();
         if (var0 != null) {
            for (ServerPlayer var13 : var0.getPlayerList().getPlayers()) {
               FLPVServerEvents.PLAYTIME_TICKS.put(var13.getUUID(), 0);
            }
         }

         long[] var22 = FLPVUserDataManager.wipeBalancesAndStats(var2);
         if (var0 != null) {
            for (FLPVTeam var16 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
               FLPVTreasury.syncTeam(var0, var16);
            }

            for (ServerPlayer var26 : var0.getPlayerList().getPlayers()) {
               FLPVUserDataManager.triggerSync(var26);
               FLPVMaterials.sync(var26);
               FLPVBattleCoins.send(var26);
            }
         }

         String var25 = "Обнулено: казны сторон "
            + var4
            + " $ и "
            + var6
            + " троф.; казны подразделений: "
            + var18
            + "; казны ЧВК/ССО; журналы казны; у "
            + var22[0]
            + " игроков "
            + var22[1]
            + " $, "
            + var22[2]
            + " троф., "
            + var22[3]
            + " БО и статистика; ожидающие переводы "
            + var20
            + " $; PvP Battle "
            + var21[0]
            + " $ + бонус "
            + var21[1]
            + " $ и статистика."
            + (var3.isEmpty() ? "" : " Копия: " + var3);
         FLPVActionLog.log(var1, "Экономика", "полный сброс", var25);
         return var25;
      }
   }

   private static String backup() {
      try {
         Path var0 = FLPVJson.dir();
         Path var1 = var0.resolve("backup").resolve("fullreset_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")));
         Files.createDirectories(var1);

         for (String var3 : FILES) {
            Path var4 = var0.resolve(var3);
            if (Files.isRegularFile(var4)) {
               Files.copy(var4, var1.resolve(var3), StandardCopyOption.REPLACE_EXISTING);
            }
         }

         Path var10 = Path.of("player_inventories");
         if (Files.isDirectory(var10)) {
            Path var11 = var1.resolve("player_inventories");
            Files.createDirectories(var11);

            try (Stream<Path> var12 = Files.list(var10)) {
               for (Path var6 : (Iterable<Path>)var12::iterator) {
                  if (Files.isRegularFile(var6) && var6.getFileName().toString().endsWith(".json")) {
                     Files.copy(var6, var11.resolve(var6.getFileName()), StandardCopyOption.REPLACE_EXISTING);
                  }
               }
            }
         }

         return var1.toString();
      } catch (Exception var9) {
         FLPV.LOGGER.warn("Full reset: the backup failed: {}", var9.toString());
         return "";
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fullreset").requires(var0x -> var0x.hasPermission(3)))
               .executes(
                  var0x -> {
                     ((CommandSourceStack)var0x.getSource())
                        .sendSuccess(
                           () -> Component.literal(
                              "§e[Полный сброс] Обнулит: казны сторон, подразделений и ЧВК/ССО (открытые контракты отменятся), журналы казны, доллары, трофеи и БО всех игроков, их статистику (убийства, смерти, часы, КПЗ), ожидающие переводы, доллары и бонус PvP Battle и всю статистику PvP Battle. Не трогает: донат-монеты и FP-баланс PvP, вещи, звания, исследования, подразделения, составы ЧВК/ССО, технику. Выполнить: §f/fp fullreset confirm §e(копия файлов делается сама)."
                           ),
                           false
                        );
                     return 1;
                  }
               ))
            .then(Commands.literal("confirm").executes(var0x -> {
               String var1 = reset(((CommandSourceStack)var0x.getSource()).getServer(), ((CommandSourceStack)var0x.getSource()).getTextName());
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Полный сброс] " + var1), true);
               return 1;
            }))
      );
   }
}
