package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.hangar.FLPVHangarStore;
import com.flpv.org.FLPVContracts;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVPromotion;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

public final class FLPVEconomyWipe {
   private static final List<String> FILES = List.of(
      "treasury.json",
      "faction_materials.json",
      "unit_treasury.json",
      "treasury_log.json",
      "orgs.json",
      "org_contracts.json",
      "hangar_players.json",
      "warehouse.json"
   );

   private FLPVEconomyWipe() {
   }

   public static FLPVEconomyWipe.Report survey(MinecraftServer var0) {
      FLPVEconomyWipe.Report var1 = new FLPVEconomyWipe.Report();
      var1.redDollars = FLPVTreasury.dollars(FLPVTeam.RED);
      var1.blueDollars = FLPVTreasury.dollars(FLPVTeam.BLUE);
      var1.redMaterials = FLPVMaterials.faction(FLPVTeam.RED);
      var1.blueMaterials = FLPVMaterials.faction(FLPVTeam.BLUE);

      for (FLPVTeam var5 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         for (FLPVRanks.Subdivision var9 : FLPVRanks.Subdivision.values()) {
            if (var9 != FLPVRanks.Subdivision.NONE && (FLPVUnitTreasury.dollars(var5, var9) > 0L || FLPVUnitTreasury.materials(var5, var9) > 0)) {
               var1.unitTreasuries++;
            }
         }
      }

      for (FLPVOrgs.Org var13 : FLPVOrgs.all()) {
         var1.orgs++;
         var1.orgMembers = var1.orgMembers + var13.members.size();
         var1.orgDollars = var1.orgDollars + var13.dollars;
         var1.orgMaterials = var1.orgMaterials + var13.materials;
      }

      var1.contracts = (int)FLPVContracts.all().stream().filter(var0x -> "OPEN".equals(var0x.status) || "TAKEN".equals(var0x.status)).count();

      for (UUID var14 : FLPVHangarStore.owners()) {
         var1.personalVehicles = var1.personalVehicles + FLPVHangarStore.personal(var14).size();
      }

      for (FLPVTeam var17 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         var1.warehousePositions = var1.warehousePositions + FLPVWarehouse.entries(var17).size();
      }

      return var1;
   }

   public static synchronized FLPVEconomyWipe.Report wipe(MinecraftServer var0, String var1) {
      FLPVEconomyWipe.Report var2 = survey(var0);
      var2.backup = backup();

      for (FLPVContracts.Contract var4 : FLPVContracts.all()) {
         if ("OPEN".equals(var4.status) || "TAKEN".equals(var4.status)) {
            FLPVContracts.cancelAdmin(var0, var4.id);
         }
      }

      FLPVOrgs.wipeAll(var0, var1);

      for (FLPVTeam var6 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         FLPVTreasury.setDollars(var6, 0L);
         FLPVMaterials.setFaction(var6, 0);
      }

      FLPVUnitTreasury.clearAll();
      FLPVWarehouse.clearAll();
      FLPVTreasuryLog.clearAll();
      int[] var9 = FLPVHangarStore.wipePersonal(var0);
      var2.entitiesRemoved = var9[1];
      if (var0 != null) {
         for (FLPVTeam var7 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
            FLPVTreasury.syncTeam(var0, var7);
         }
      }

      FLPVNewcomerBonus.newSeason();
      FLPVActionLog.log(var1, "Экономика", "очистка", var2.text(true));
      return var2;
   }

   private static String backup() {
      try {
         Path var0 = FLPVJson.dir();
         Path var1 = var0.resolve("backup").resolve("wipe_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")));
         Files.createDirectories(var1);
         int var2 = 0;

         for (String var4 : FILES) {
            Path var5 = var0.resolve(var4);
            if (Files.isRegularFile(var5)) {
               Files.copy(var5, var1.resolve(var4), StandardCopyOption.REPLACE_EXISTING);
               var2++;
            }
         }

         return var2 > 0 ? var1.toString() : "";
      } catch (Exception var6) {
         FLPV.LOGGER.warn("Economy wipe: the backup failed: {}", var6.toString());
         return "";
      }
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      FLPVNewcomerBonus.attach(var0);
      FLPVFullReset.attach(var0);
      FLPVRewipe.attach(var0);
      FLPVPlayerReset.attach(var0);
      FLPVInactiveReset.attach(var0);
      FLPVPromotion.attach(var0);
      FLPVMoneyRestore.attach(var0);
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("economyreset").requires(var0x -> var0x.hasPermission(3)))
               .executes(
                  var0x -> {
                     FLPVEconomyWipe.Report var1 = survey(((CommandSourceStack)var0x.getSource()).getServer());
                     ((CommandSourceStack)var0x.getSource())
                        .sendSuccess(
                           () -> Component.literal(
                              "§e[Очистка экономики] "
                                 + var1.text(false)
                                 + " Личные вещи, монеты и покупки доната не трогаются. Выполнить: §f/fp economyreset confirm §e(копия файлов делается сама)."
                           ),
                           false
                        );
                     return 1;
                  }
               ))
            .then(Commands.literal("confirm").executes(var0x -> {
               String var1 = ((CommandSourceStack)var0x.getSource()).getTextName();
               FLPVEconomyWipe.Report var2 = wipe(((CommandSourceStack)var0x.getSource()).getServer(), var1);
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§a[Очистка экономики] " + var2.text(true)), true);
               return 1;
            }))
      );
   }

   public static final class Report {
      public long redDollars;
      public long blueDollars;
      public int redMaterials;
      public int blueMaterials;
      public int unitTreasuries;
      public long orgs;
      public long orgMembers;
      public long orgDollars;
      public long orgMaterials;
      public int contracts;
      public int personalVehicles;
      public int entitiesRemoved;
      public int warehousePositions;
      public String backup = "";

      public String text(boolean var1) {
         return (var1 ? "Стёрто" : "Будет стёрто")
            + ": казны сторон "
            + this.redDollars
            + " $ + "
            + this.redMaterials
            + " троф. (красные), "
            + this.blueDollars
            + " $ + "
            + this.blueMaterials
            + " троф. (синие); казны подразделений: "
            + this.unitTreasuries
            + "; ЧВК/ССО: "
            + this.orgs
            + " (бойцов "
            + this.orgMembers
            + ", в казнах "
            + this.orgDollars
            + " $ и "
            + this.orgMaterials
            + " троф.); контрактов: "
            + this.contracts
            + "; позиций на складах: "
            + this.warehousePositions
            + "; личной техники: "
            + this.personalVehicles
            + (var1 ? " (с карты убрано " + this.entitiesRemoved + ")" : "")
            + "."
            + (var1 && !this.backup.isEmpty() ? " Копия файлов: " + this.backup : "");
      }
   }
}
