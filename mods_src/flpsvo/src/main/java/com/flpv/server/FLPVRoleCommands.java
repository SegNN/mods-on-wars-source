package com.flpv.server;

import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.network.ServerNetworkHelper;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVRoleCommands {
   static final String UNITS = "ШБ, РБ, ЛБ, ВС, ТБ, ВП";

   private FLPVRoleCommands() {
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)Commands.literal("leader").executes(var0x -> usageLeader((CommandSourceStack)var0x.getSource())))
            .then(
               Commands.argument("args", StringArgumentType.greedyString())
                  .executes(var0x -> leader((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "args")))
            )
      );
      var0.then(
         ((LiteralArgumentBuilder)Commands.literal("commander").executes(var0x -> usageCommander((CommandSourceStack)var0x.getSource())))
            .then(
               Commands.argument("args", StringArgumentType.greedyString())
                  .executes(var0x -> commander((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "args")))
            )
      );
   }

   private static List<String> tokens(String var0) {
      ArrayList var1 = new ArrayList();

      for (String var5 : var0.trim().split("\\s+")) {
         String var6 = var5.replace("\"", "").replace("'", "").trim();
         if (!var6.isEmpty()) {
            var1.add(var6);
         }
      }

      return var1;
   }

   public static FLPVTeam parseFaction(String var0) {
      if (var0 == null) {
         return FLPVTeam.NONE;
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         FLPVTeam var2 = FLPVTeam.parse(var1);
         if (var2.isPlayable()) {
            return var2;
         } else if (var1.equals("нато")
            || var1.equals("альянс")
            || var1.equals("коалиция")
            || var1.equals("коал")
            || var1.equals(FLPVTeam.BLUE.label().toLowerCase(Locale.ROOT))) {
            return FLPVTeam.BLUE;
         } else {
            return !var1.equals("россия")
                  && !var1.equals("фронт")
                  && !var1.equals("радикальный")
                  && !var1.equals("радикальный фронт")
                  && !var1.equals("рф")
                  && !var1.equals(FLPVTeam.RED.label().toLowerCase(Locale.ROOT))
               ? FLPVTeam.NONE
               : FLPVTeam.RED;
         }
      }
   }

   private static String join(List<String> var0, int var1, int var2) {
      return String.join(" ", var0.subList(var1, var2));
   }

   private static int usageLeader(CommandSourceStack var0) {
      var0.sendFailure(Component.literal("§c[FLPV] /fp leader <фракция> <ник>  |  /fp leader clear <фракция>  |  /fp leader list §7(фракция: НАТО / Россия)"));
      return 0;
   }

   private static int leader(CommandSourceStack var0, String var1) {
      List var2 = tokens(var1);
      if (var2.isEmpty()) {
         return usageLeader(var0);
      } else {
         MinecraftServer var3 = var0.getServer();
         String var4 = ((String)var2.get(0)).toLowerCase(Locale.ROOT);
         if (var4.equals("list") || var4.equals("список")) {
            var0.sendSuccess(() -> Component.literal("§e[Генералы]\n" + FLPVCommandRoles.describeGenerals()), false);
            return 1;
         } else if (!var4.equals("clear") && !var4.equals("снять")) {
            if (var2.size() < 2) {
               return usageLeader(var0);
            } else {
               FLPVTeam var8 = parseFaction(join(var2, 0, var2.size() - 1));
               if (!var8.isPlayable()) {
                  var0.sendFailure(Component.literal("§c[FLPV] Неизвестная фракция «" + join(var2, 0, var2.size() - 1) + "». НАТО или Россия."));
                  return 0;
               } else {
                  ServerPlayer var9 = var3.getPlayerList().getPlayerByName((String)var2.get(var2.size() - 1));
                  if (var9 == null) {
                     var0.sendFailure(Component.literal("§c[FLPV] Игрок «" + (String)var2.get(var2.size() - 1) + "» не в сети."));
                     return 0;
                  } else {
                     String var7 = sideProblem(var9, var8);
                     if (var7 != null) {
                        var0.sendFailure(Component.literal(var7));
                        return 0;
                     } else {
                        return reply(var0, FLPVCommandRoles.giveGeneral(var3, var9));
                     }
                  }
               }
            }
         } else {
            FLPVTeam var5 = parseFaction(join(var2, 1, var2.size()));
            if (!var5.isPlayable()) {
               var0.sendFailure(Component.literal("§c[FLPV] Укажите фракцию: НАТО или Россия."));
               return 0;
            } else {
               FLPVCommandRoles.Result var6 = FLPVCommandRoles.takeGeneral(var3, var5.configName());
               return reply(var0, var6);
            }
         }
      }
   }

   private static int usageCommander(CommandSourceStack var0) {
      var0.sendFailure(
         Component.literal(
            "§c[FLPV] /fp commander <фракция> <подразделение> <ник>  |  /fp commander clear <фракция> <подразделение>  |  /fp commander list §7(подразделение: ШБ, РБ, ЛБ, ВС, ТБ, ВП)"
         )
      );
      return 0;
   }

   private static int commander(CommandSourceStack var0, String var1) {
      List var2 = tokens(var1);
      if (var2.isEmpty()) {
         return usageCommander(var0);
      } else {
         MinecraftServer var3 = var0.getServer();
         String var4 = ((String)var2.get(0)).toLowerCase(Locale.ROOT);
         if (var4.equals("list") || var4.equals("список")) {
            var0.sendSuccess(() -> Component.literal("§e[Командиры подразделений]\n" + describe(var3)), false);
            return 1;
         } else if (!var4.equals("clear") && !var4.equals("снять")) {
            if (var2.size() < 3) {
               return usageCommander(var0);
            } else {
               String var12 = (String)var2.get(var2.size() - 1);
               FLPVRanks.Subdivision var13 = FLPVRanks.Subdivision.byName((String)var2.get(var2.size() - 2));
               FLPVTeam var14 = parseFaction(join(var2, 0, var2.size() - 2));
               if (!var14.isPlayable()) {
                  var0.sendFailure(Component.literal("§c[FLPV] Неизвестная фракция «" + join(var2, 0, var2.size() - 2) + "». НАТО или Россия."));
                  return 0;
               } else if (var13 == FLPVRanks.Subdivision.NONE) {
                  var0.sendFailure(
                     Component.literal("§c[FLPV] Неизвестное подразделение «" + (String)var2.get(var2.size() - 2) + "». Доступны: ШБ, РБ, ЛБ, ВС, ТБ, ВП.")
                  );
                  return 0;
               } else {
                  ServerPlayer var8 = var3.getPlayerList().getPlayerByName(var12);
                  if (var8 == null) {
                     var0.sendFailure(Component.literal("§c[FLPV] Игрок «" + var12 + "» не в сети."));
                     return 0;
                  } else {
                     String var9 = sideProblem(var8, var14);
                     if (var9 != null) {
                        var0.sendFailure(Component.literal(var9));
                        return 0;
                     } else {
                        UUID var10 = FLPVUnits.appointCommander(var14, var13, var8.getUUID());
                        FLPVCommandRoles.raiseRank(var8, FLPVCommandRoles.COMMANDER_RANK);
                        refresh(var3, var8.getUUID());
                        if (var10 != null && !var10.equals(var8.getUUID())) {
                           refresh(var3, var10);
                        }

                        var8.sendSystemMessage(
                           Component.literal("§6[FLPV] Вы назначены командиром подразделения §a" + var13.getFullName() + " §7[Кмд." + var13.getTag() + "]")
                        );
                        FLPVActionLog.log("админ", var8.getGameProfile().getName(), "назначен командиром подразделения", var13.getTag());
                        String var11 = var10 != null && !var10.equals(var8.getUUID()) ? " §7(прежний командир снят)" : "";
                        var0.sendSuccess(
                           () -> Component.literal(
                              "§a[FLPV] §e"
                                 + var8.getGameProfile().getName()
                                 + " §aназначен командиром §6"
                                 + var13.getFullName()
                                 + " §7[Кмд."
                                 + var13.getTag()
                                 + "] ("
                                 + var14.label()
                                 + ")"
                                 + var11
                           ),
                           true
                        );
                        return 1;
                     }
                  }
               }
            }
         } else if (var2.size() < 3) {
            return usageCommander(var0);
         } else {
            FLPVTeam var5 = parseFaction(join(var2, 1, var2.size() - 1));
            FLPVRanks.Subdivision var6 = FLPVRanks.Subdivision.byName((String)var2.get(var2.size() - 1));
            if (var5.isPlayable() && var6 != FLPVRanks.Subdivision.NONE) {
               UUID var7 = FLPVUnits.getCommander(var5, var6);
               if (var7 == null) {
                  var0.sendFailure(Component.literal("§c[FLPV] У подразделения " + var6.getTag() + " (" + var5.label() + ") нет командира."));
                  return 0;
               } else {
                  FLPVUnits.clearCommander(var5, var6);
                  refresh(var3, var7);
                  var0.sendSuccess(() -> Component.literal("§a[FLPV] Командир подразделения §6" + var6.getTag() + " §7(" + var5.label() + ") §aснят."), true);
                  return 1;
               }
            } else {
               var0.sendFailure(Component.literal("§c[FLPV] Укажите фракцию и подразделение (ШБ, РБ, ЛБ, ВС, ТБ, ВП)."));
               return 0;
            }
         }
      }
   }

   private static String sideProblem(ServerPlayer var0, FLPVTeam var1) {
      String var2 = FLPVCommandRoles.pmcRefusal(var0);
      if (var2 != null) {
         return "§c[FLPV] " + var2;
      } else {
         FLPVTeam var3 = FLPVTeams.teamOf(var0);
         if (var3 == var1) {
            return null;
         } else {
            String var4 = var0.getGameProfile().getName();
            return var3.isPlayable()
               ? "§c[FLPV] "
                  + var4
                  + " состоит в стороне «"
                  + var3.label()
                  + "», а не «"
                  + var1.label()
                  + "». Сначала переведите его: /fp team set "
                  + var4
                  + " "
                  + var1.configName()
               : "§c[FLPV] " + var4 + " не состоит ни в одной стороне. Сначала: /fp team set " + var4 + " " + var1.configName();
         }
      }
   }

   private static int reply(CommandSourceStack var0, FLPVCommandRoles.Result var1) {
      if (var1.ok()) {
         var0.sendSuccess(() -> Component.literal("§a[FLPV] " + var1.message()), true);
         return 1;
      } else {
         var0.sendFailure(Component.literal("§c[FLPV] " + var1.message()));
         return 0;
      }
   }

   private static void refresh(MinecraftServer var0, UUID var1) {
      ServerNetworkHelper.sendUnitsToAll(var0);
      ServerPlayer var2 = var1 == null ? null : var0.getPlayerList().getPlayer(var1);
      if (var2 != null) {
         var2.refreshTabListName();
      }
   }

   private static String describe(MinecraftServer var0) {
      Map<String, UUID> var1 = FLPVUnits.getAllCommanders();
      if (var1.isEmpty()) {
         return "§8Командиров подразделений нет.";
      } else {
         StringBuilder var2 = new StringBuilder();

         for (Entry var4 : var1.entrySet()) {
            String var5 = (String)var4.getKey();
            int var6 = var5.indexOf(58);
            FLPVTeam var7 = FLPVTeam.parse(var6 < 0 ? var5 : var5.substring(0, var6));
            String var8 = var6 < 0 ? "" : var5.substring(var6 + 1);
            FLPVRanks.Subdivision var9 = FLPVRanks.Subdivision.NONE;

            for (FLPVRanks.Subdivision var13 : FLPVRanks.Subdivision.values()) {
               if (var13.name().equals(var8)) {
                  var9 = var13;
               }
            }

            ServerPlayer var14 = var0.getPlayerList().getPlayer((UUID)var4.getValue());
            String var15 = var14 != null
               ? var14.getGameProfile().getName()
               : (
                  var0.getProfileCache() == null
                     ? ((UUID)var4.getValue()).toString()
                     : var0.getProfileCache().get((UUID)var4.getValue()).map(var0x -> var0x.getName()).orElse(((UUID)var4.getValue()).toString())
               );
            var2.append("§7- §f").append(var15).append(" §7— ").append(var9.getTag()).append(" (").append(var7.label()).append(")\n");
         }

         return var2.toString().trim();
      }
   }
}
