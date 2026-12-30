package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVServiceRecord;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.network.ServerNetworkHelper;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.loading.FMLPaths;

public final class FLPVCommandRoles {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static FLPVCommandRoles.FileState state = new FLPVCommandRoles.FileState();
   private static boolean loaded = false;
   public static final FLPVRanks.Rank COMMANDER_RANK = FLPVRanks.Rank.CAPTAIN;
   public static final FLPVRanks.Rank GENERAL_RANK = FLPVRanks.Rank.COLONEL;

   private FLPVCommandRoles() {
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("flpv").resolve("command_roles.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;

         try {
            Path var0 = file();
            Files.createDirectories(var0.getParent());
            if (!Files.exists(var0)) {
               return;
            }

            try (BufferedReader var1 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
               FLPVCommandRoles.FileState var2 = (FLPVCommandRoles.FileState)GSON.fromJson(var1, FLPVCommandRoles.FileState.class);
               if (var2 != null) {
                  if (var2.commanders == null) {
                     var2.commanders = new ArrayList<>();
                  }

                  if (var2.redDeputies == null) {
                     var2.redDeputies = new ArrayList<>();
                  }

                  if (var2.blueDeputies == null) {
                     var2.blueDeputies = new ArrayList<>();
                  }

                  if (var2.redDeputy != null) {
                     var2.redDeputies.add(var2.redDeputy);
                     var2.redDeputy = null;
                  }

                  if (var2.blueDeputy != null) {
                     var2.blueDeputies.add(var2.blueDeputy);
                     var2.blueDeputy = null;
                  }

                  state = var2;
               }
            }
         } catch (Exception var6) {
            FLPV.LOGGER.error("Failed to load command_roles.json", var6);
         }
      }
   }

   private static synchronized void save() {
      try {
         Path var0 = file();
         Files.createDirectories(var0.getParent());
         Path var1 = var0.resolveSibling("command_roles.json.tmp");

         try (BufferedWriter var2 = Files.newBufferedWriter(var1, StandardCharsets.UTF_8)) {
            GSON.toJson(state, var2);
         }

         Files.move(var1, var0, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (Exception var7) {
         FLPV.LOGGER.error("Failed to save command_roles.json", var7);
      }
   }

   private static FLPVCommandRoles.Person person(ServerPlayer var0, FLPVTeam var1, String var2) {
      FLPVCommandRoles.Person var3 = new FLPVCommandRoles.Person();
      var3.uuid = var0.getUUID().toString();
      var3.name = var0.getGameProfile().getName();
      var3.team = var1.configName();
      var3.unit = var2 == null ? "" : var2;
      return var3;
   }

   private static FLPVCommandRoles.Person generalOf(FLPVTeam var0) {
      return var0 == FLPVTeam.RED ? state.red : (var0 == FLPVTeam.BLUE ? state.blue : null);
   }

   private static void setGeneral(FLPVTeam var0, FLPVCommandRoles.Person var1) {
      if (var0 == FLPVTeam.RED) {
         state.red = var1;
      } else if (var0 == FLPVTeam.BLUE) {
         state.blue = var1;
      }
   }

   public static void raiseRank(ServerPlayer var0, FLPVRanks.Rank var1) {
      if (var0 != null && FLPVLevels.getRankLevel(var0.getUUID()) < var1.level()) {
         FLPVLevels.setRank(var0.getUUID(), var1);
      }
   }

   public static synchronized FLPVCommandRoles.Result giveGeneral(MinecraftServer var0, ServerPlayer var1) {
      ensureLoaded();
      String var2 = pmcRefusal(var1);
      if (var2 != null) {
         return new FLPVCommandRoles.Result(false, var2);
      } else {
         FLPVTeam var3 = FLPVTeams.teamOf(var1);
         if (!var3.isPlayable()) {
            return new FLPVCommandRoles.Result(false, "Игрок не состоит в стороне. Сначала назначьте сторону.");
         } else {
            FLPVCommandRoles.Person var4 = generalOf(var3);
            if (var4 != null && var1.getUUID().toString().equals(var4.uuid)) {
               FLPVTeamLeaderManager.setAppointedLeader(var0, var3, var1.getUUID(), var1.getGameProfile().getName(), null);
               return new FLPVCommandRoles.Result(true, var1.getGameProfile().getName() + " уже генерал стороны «" + var3.label() + "».");
            } else {
               setGeneral(var3, person(var1, var3, ""));
               save();
               raiseRank(var1, GENERAL_RANK);
               FLPVTeamLeaderManager.setAppointedLeader(var0, var3, var1.getUUID(), var1.getGameProfile().getName(), var1);
               FLPVServiceRecord.add(var1.getUUID(), "Назначен генералом", "Штаб");
               String var5 = var4 == null ? "" : " (прежний генерал " + var4.name + " снят)";
               FLPVActionLog.log("админ", var1.getGameProfile().getName(), "назначен генералом", var3.label());
               ServerNetworkHelper.sendUnitsToAll(var0);
               return new FLPVCommandRoles.Result(true, var1.getGameProfile().getName() + " назначен генералом стороны «" + var3.label() + "»" + var5 + ".");
            }
         }
      }
   }

   public static synchronized FLPVCommandRoles.Result takeGeneral(MinecraftServer var0, String var1) {
      ensureLoaded();
      FLPVTeam var2 = FLPVTeam.parse(var1);
      if (!var2.isPlayable()) {
         var2 = FLPVTeam.NONE;

         for (FLPVTeam var6 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
            FLPVCommandRoles.Person var7 = generalOf(var6);
            if (var7 != null && var7.name != null && var7.name.equalsIgnoreCase(var1)) {
               var2 = var6;
            }
         }

         if (!var2.isPlayable()) {
            ServerPlayer var8 = var0.getPlayerList().getPlayerByName(var1);
            if (var8 != null) {
               for (FLPVTeam var16 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
                  if (var8.getUUID().equals(FLPVTeamLeaderManager.getLeaderUuid(var16))) {
                     var2 = var16;
                  }
               }
            }
         }
      }

      if (!var2.isPlayable()) {
         return new FLPVCommandRoles.Result(false, "Генерал «" + var1 + "» не найден. Укажите ник или сторону (red / blue).");
      } else {
         UUID var9 = FLPVTeamLeaderManager.clearLeader(var0, var2);
         FLPVCommandRoles.Person var11 = generalOf(var2);
         setGeneral(var2, null);
         save();
         if (var9 == null && var11 == null) {
            return new FLPVCommandRoles.Result(false, "У стороны «" + var2.label() + "» нет генерала.");
         } else {
            ServerPlayer var13 = var9 == null ? null : var0.getPlayerList().getPlayer(var9);
            if (var13 != null) {
               var13.sendSystemMessage(Component.literal("§6[FLPV] §cВы больше не генерал стороны."));
            }

            String var15 = var11 != null ? var11.name : (var13 != null ? var13.getGameProfile().getName() : "?");
            FLPVActionLog.log("админ", var15, "снят с генерала", var2.label());
            ServerNetworkHelper.sendUnitsToAll(var0);
            return new FLPVCommandRoles.Result(true, var15 + " снят с поста генерала стороны «" + var2.label() + "».");
         }
      }
   }

   public static synchronized String describeGenerals() {
      ensureLoaded();
      StringBuilder var0 = new StringBuilder();

      for (FLPVTeam var4 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         FLPVCommandRoles.Person var5 = generalOf(var4);
         UUID var6 = FLPVTeamLeaderManager.getLeaderUuid(var4);
         var0.append("§7")
            .append(var4.label())
            .append(": §f")
            .append(var5 != null ? var5.name + " §7(назначен)" : (var6 != null ? var6.toString().substring(0, 8) + " §7(выбран)" : "§8нет"))
            .append('\n');
      }

      return var0.toString().trim();
   }

   public static synchronized UUID generalUuid(FLPVTeam var0) {
      ensureLoaded();
      FLPVCommandRoles.Person var1 = generalOf(var0);
      if (var1 != null && var1.uuid != null) {
         try {
            return UUID.fromString(var1.uuid);
         } catch (IllegalArgumentException var3) {
            return null;
         }
      } else {
         return null;
      }
   }

   public static synchronized boolean isGeneral(UUID var0, FLPVTeam var1) {
      ensureLoaded();
      FLPVCommandRoles.Person var2 = generalOf(var1);
      return var0 != null && (var2 != null && var0.toString().equals(var2.uuid) || isDeputy(var0, var1));
   }

   private static List<FLPVCommandRoles.Person> deputiesOf(FLPVTeam var0) {
      if (var0 == FLPVTeam.RED) {
         return state.redDeputies;
      } else {
         return (List<FLPVCommandRoles.Person>)(var0 == FLPVTeam.BLUE ? state.blueDeputies : new ArrayList<>());
      }
   }

   public static synchronized boolean isDeputy(UUID var0, FLPVTeam var1) {
      ensureLoaded();
      if (var0 == null) {
         return false;
      } else {
         for (FLPVCommandRoles.Person var3 : deputiesOf(var1)) {
            if (var0.toString().equals(var3.uuid)) {
               return true;
            }
         }

         return false;
      }
   }

   public static synchronized List<UUID> deputyUuids(FLPVTeam var0) {
      ensureLoaded();
      ArrayList var1 = new ArrayList();

      for (FLPVCommandRoles.Person var3 : deputiesOf(var0)) {
         try {
            if (var3.uuid != null) {
               var1.add(UUID.fromString(var3.uuid));
            }
         } catch (IllegalArgumentException var5) {
         }
      }

      return var1;
   }

   public static synchronized FLPVCommandRoles.Result giveDeputy(MinecraftServer var0, ServerPlayer var1) {
      ensureLoaded();
      String var2 = pmcRefusal(var1);
      if (var2 != null) {
         return new FLPVCommandRoles.Result(false, var2);
      } else {
         FLPVTeam var3 = FLPVTeams.teamOf(var1);
         if (!var3.isPlayable()) {
            return new FLPVCommandRoles.Result(false, "Игрок не состоит в стороне. Сначала назначьте сторону.");
         } else {
            FLPVCommandRoles.Person var4 = generalOf(var3);
            if (var4 != null && var1.getUUID().toString().equals(var4.uuid)) {
               return new FLPVCommandRoles.Result(false, var1.getGameProfile().getName() + " — генерал этой стороны.");
            } else if (isDeputy(var1.getUUID(), var3)) {
               return new FLPVCommandRoles.Result(true, var1.getGameProfile().getName() + " уже зам. генерала стороны «" + var3.label() + "».");
            } else {
               FLPVTeam var5 = var3 == FLPVTeam.RED ? FLPVTeam.BLUE : FLPVTeam.RED;
               deputiesOf(var5).removeIf(var1x -> var1.getUUID().toString().equals(var1x.uuid));
               deputiesOf(var3).add(person(var1, var3, ""));
               save();
               raiseRank(var1, GENERAL_RANK);
               FLPVActionLog.log("админ", var1.getGameProfile().getName(), "назначен зам. генерала", var3.label());
               ServerNetworkHelper.sendUnitsToAll(var0);
               var1.refreshTabListName();
               var1.sendSystemMessage(
                  Component.literal("§6[FLPV] §fВы назначены §eзаместителем генерала§f стороны «" + var3.label() + "»: у вас все права генерала.")
               );
               return new FLPVCommandRoles.Result(
                  true,
                  var1.getGameProfile().getName() + " назначен зам. генерала стороны «" + var3.label() + "» (замов у стороны: " + deputiesOf(var3).size() + ")."
               );
            }
         }
      }
   }

   public static synchronized FLPVCommandRoles.Result takeDeputy(MinecraftServer var0, String var1) {
      ensureLoaded();
      ArrayList<FLPVCommandRoles.Person> var2 = new ArrayList<>();
      FLPVTeam var3 = FLPVTeam.parse(var1);

      for (FLPVTeam var7 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         List<FLPVCommandRoles.Person> var8 = deputiesOf(var7);
         Iterator<FLPVCommandRoles.Person> var9 = var8.iterator();

         while (var9.hasNext()) {
            FLPVCommandRoles.Person var10 = var9.next();
            if (var3 == var7 || var10.name != null && var10.name.equalsIgnoreCase(var1)) {
               var9.remove();
               var2.add(var10);
               FLPVActionLog.log("админ", var10.name, "снят с зам. генерала", var7.label());
            }
         }
      }

      if (var2.isEmpty()) {
         return new FLPVCommandRoles.Result(false, "Зам. генерала «" + var1 + "» не найден. Укажите ник или сторону (red / blue — снять всех замов стороны).");
      } else {
         save();
         ServerNetworkHelper.sendUnitsToAll(var0);
         StringBuilder var12 = new StringBuilder();

         for (FLPVCommandRoles.Person var14 : var2) {
            if (var12.length() > 0) {
               var12.append(", ");
            }

            var12.append(var14.name);

            try {
               ServerPlayer var15 = var0.getPlayerList().getPlayer(UUID.fromString(var14.uuid));
               if (var15 != null) {
                  var15.sendSystemMessage(Component.literal("§6[FLPV] §cВы больше не зам. генерала стороны."));
                  var15.refreshTabListName();
               }
            } catch (IllegalArgumentException var11) {
            }
         }

         return new FLPVCommandRoles.Result(true, "Сняты с поста зам. генерала: " + var12 + ".");
      }
   }

   public static synchronized String describeDeputies() {
      ensureLoaded();
      StringBuilder var0 = new StringBuilder();

      for (FLPVTeam var4 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         StringBuilder var5 = new StringBuilder();

         for (FLPVCommandRoles.Person var7 : deputiesOf(var4)) {
            if (var5.length() > 0) {
               var5.append(", ");
            }

            var5.append(var7.name);
         }

         var0.append("§7").append(var4.label()).append(": §f").append((CharSequence)(var5.length() > 0 ? var5 : "§8нет")).append('\n');
      }

      return var0.toString().trim();
   }

   public static synchronized String appointedCommanderUnit(UUID var0, FLPVTeam var1) {
      ensureLoaded();
      if (var0 != null && var1 != null) {
         for (FLPVCommandRoles.Person var3 : state.commanders) {
            if (var0.toString().equals(var3.uuid) && var1.configName().equals(var3.team)) {
               return var3.unit == null ? "" : var3.unit;
            }
         }

         return null;
      } else {
         return null;
      }
   }

   public static FLPVCommandRoles.Result giveVice(MinecraftServer var0, ServerPlayer var1) {
      String var2 = pmcRefusal(var1);
      if (var2 != null) {
         return new FLPVCommandRoles.Result(false, var2);
      } else {
         FLPVTeam var3 = FLPVTeams.teamOf(var1);
         String var4 = var1.getGameProfile().getName();
         if (!var3.isPlayable()) {
            return new FLPVCommandRoles.Result(false, "Игрок не состоит в стороне. Сначала назначьте сторону.");
         } else {
            FLPVRanks.Subdivision var5 = FLPVUnits.getUnit(var1.getUUID());
            if (var5 == FLPVRanks.Subdivision.NONE) {
               return new FLPVCommandRoles.Result(false, var4 + " не состоит в подразделении: сначала /fp unit set " + var4 + " <подразделение>.");
            } else if (FLPVUnits.appointVice(var3, var1.getUUID()) == FLPVRanks.Subdivision.NONE) {
               return new FLPVCommandRoles.Result(false, var4 + " уже командир подразделения " + var5.getTag() + ": заместителем он не назначается.");
            } else {
               raiseRank(var1, COMMANDER_RANK);
               ServerNetworkHelper.sendUnitsToAll(var0);
               ServerNetworkHelper.sendSquadsToAll(var0);
               var1.refreshTabListName();
               FLPVActionLog.log("админ", var4, "назначен заместителем командира подразделения", var5.getTag());
               var1.sendSystemMessage(
                  Component.literal(
                     "§6[FLPV] §fВы назначены §eзаместителем командира§f подразделения «"
                        + var5.getTag()
                        + "»: звание «"
                        + COMMANDER_RANK.getDisplayName()
                        + "» и все права командира."
                  )
               );
               return new FLPVCommandRoles.Result(
                  true,
                  var4
                     + " назначен заместителем командира подразделения "
                     + var5.getTag()
                     + " ("
                     + var3.label()
                     + "), звание «"
                     + COMMANDER_RANK.getDisplayName()
                     + "»."
               );
            }
         }
      }
   }

   public static FLPVCommandRoles.Result takeVice(MinecraftServer var0, String var1) {
      UUID var2 = null;
      ServerPlayer var3 = var0.getPlayerList().getPlayerByName(var1);
      if (var3 != null) {
         var2 = var3.getUUID();
      } else {
         Optional var4 = var0.getProfileCache() == null ? Optional.empty() : var0.getProfileCache().get(var1);
         if (var4.isPresent()) {
            var2 = ((GameProfile)var4.get()).getId();
         }
      }

      if (var2 != null && FLPVUnits.dropVice(var2)) {
         ServerNetworkHelper.sendUnitsToAll(var0);
         ServerNetworkHelper.sendSquadsToAll(var0);
         FLPVActionLog.log("админ", var1, "снят с зам. командира подразделения", "");
         if (var3 != null) {
            var3.sendSystemMessage(Component.literal("§6[FLPV] §cВы больше не заместитель командира подразделения."));
            var3.refreshTabListName();
         }

         return new FLPVCommandRoles.Result(true, var1 + " снят с поста заместителя командира (звание осталось).");
      } else {
         return new FLPVCommandRoles.Result(false, "Заместитель командира «" + var1 + "» не найден (/zamkmd list).");
      }
   }

   public static String describeVices(MinecraftServer var0) {
      Map<String, UUID> var1 = FLPVUnits.getAllVices();
      if (var1.isEmpty()) {
         return "§8Заместителей командиров нет.";
      } else {
         StringBuilder var2 = new StringBuilder();

         for (Entry<String, UUID> var4 : var1.entrySet()) {
            String var5 = var0.getProfileCache() == null ? null : var0.getProfileCache().get(var4.getValue()).map(GameProfile::getName).orElse(null);
            var2.append("§7- §f").append(var5 == null ? var4.getValue().toString() : var5).append(" §7(").append(var4.getKey()).append(")\n");
         }

         return var2.toString().trim();
      }
   }

   public static synchronized FLPVCommandRoles.Result giveCommander(MinecraftServer var0, ServerPlayer var1, String var2) {
      ensureLoaded();
      FLPVOrgs.Org var3 = FLPVOrgs.of(var1.getUUID());
      if (var3 != null && var3.isPmc()) {
         return givePmcCommander(var0, var1, var3);
      } else {
         FLPVTeam var4 = FLPVTeams.teamOf(var1);
         if (!var4.isPlayable()) {
            return new FLPVCommandRoles.Result(false, "Игрок не состоит в стороне. Сначала назначьте сторону.");
         } else if (!FLPVSquads.adminMakeLeader(var1, var2)) {
            return new FLPVCommandRoles.Result(false, "Не удалось назначить командира подразделения.");
         } else {
            state.commanders.removeIf(var1x -> var1.getUUID().toString().equals(var1x.uuid));
            state.commanders.add(person(var1, var4, var2));
            save();
            FLPVRanks.Subdivision var5 = var2 == null ? FLPVRanks.Subdivision.NONE : FLPVRanks.Subdivision.byName(var2.trim());
            if (var5 != FLPVRanks.Subdivision.NONE) {
               FLPVUnits.appointCommander(var4, var5, var1.getUUID());
            }

            raiseRank(var1, COMMANDER_RANK);
            ServerNetworkHelper.sendSquadsToAll(var0);
            FLPVActionLog.log("админ", var1.getGameProfile().getName(), "назначен командиром подразделения", var2 == null ? "" : var2);
            return new FLPVCommandRoles.Result(
               true,
               var1.getGameProfile().getName()
                  + " назначен командиром подразделения"
                  + (var2 != null && !var2.isBlank() ? " «" + var2.trim() + "»" : "")
                  + " ("
                  + var4.label()
                  + ")."
            );
         }
      }
   }

   private static FLPVCommandRoles.Result givePmcCommander(MinecraftServer var0, ServerPlayer var1, FLPVOrgs.Org var2) {
      String var3 = var1.getGameProfile().getName();
      String var4 = dropSidePosts(var0, var1) ? " Пост командира подразделения стороны снят." : "";
      if (var1.getUUID().toString().equals(var2.leader)) {
         return new FLPVCommandRoles.Result(true, var3 + " уже командир ЧВК «" + var2.name + "»: роль стороны не выдаётся." + var4);
      } else {
         FLPVOrgs.Member var5 = var2.leader == null ? null : var2.members.get(var2.leader);
         String var6 = FLPVOrgs.adminSetLeader(var0, var2, var1.getUUID(), "админ");
         if (var6 != null) {
            return new FLPVCommandRoles.Result(false, var6);
         } else {
            var1.refreshTabListName();
            return new FLPVCommandRoles.Result(
               true,
               var3
                  + " назначен командиром ЧВК «"
                  + var2.name
                  + "» (роль стороны не выдаётся)"
                  + (var5 != null && var5.name != null && !var5.name.isEmpty() ? ", прежний командир " + var5.name + " остался бойцом" : "")
                  + ". Замы командира (до 2): /fp org deputy give <ник>."
                  + var4
            );
         }
      }
   }

   public static String pmcRefusal(ServerPlayer var0) {
      FLPVOrgs.Org var1 = var0 == null ? null : FLPVOrgs.of(var0.getUUID());
      if (var1 != null && var1.isPmc()) {
         String var2 = var0.getGameProfile().getName();
         return var2
            + " — боец ЧВК «"
            + var1.name
            + "»: роли сторон ему не выдаются. Командир ЧВК: /commander give "
            + var2
            + " (или /fp org leader "
            + var2
            + "), зам: /fp org deputy give "
            + var2
            + ".";
      } else {
         return null;
      }
   }

   public static synchronized boolean dropSidePosts(MinecraftServer var0, ServerPlayer var1) {
      if (var0 != null && var1 != null) {
         ensureLoaded();
         UUID var2 = var1.getUUID();
         boolean var3 = state.commanders.removeIf(var1x -> var2.toString().equals(var1x.uuid));
         boolean var4 = FLPVUnits.isCommander(var2);
         if (!var3 && !var4) {
            return false;
         } else {
            if (var3) {
               save();
               FLPVSquads.adminRemoveLeader(var2);
               ServerNetworkHelper.sendSquadsToAll(var0);
            }

            if (var4) {
               FLPVUnits.dropCommander(var2);
            }

            ServerNetworkHelper.sendUnitsToAll(var0);
            var1.refreshTabListName();
            FLPVActionLog.log("админ", var1.getGameProfile().getName(), "снят с командира подразделения стороны (боец ЧВК)", "");
            return true;
         }
      } else {
         return false;
      }
   }

   public static synchronized FLPVCommandRoles.Result takeCommander(MinecraftServer var0, String var1) {
      ensureLoaded();
      FLPVCommandRoles.Person var2 = null;

      for (FLPVCommandRoles.Person var4 : state.commanders) {
         if (var4.name != null && var4.name.equalsIgnoreCase(var1)) {
            var2 = var4;
         }
      }

      UUID var5 = null;
      if (var2 != null) {
         var5 = UUID.fromString(var2.uuid);
      } else {
         ServerPlayer var6 = var0.getPlayerList().getPlayerByName(var1);
         if (var6 != null) {
            var5 = var6.getUUID();
         }
      }

      if (var5 != null && (var2 != null || FLPVSquads.isLeader(var5))) {
         FLPVSquads.adminRemoveLeader(var5);
         FLPVUnits.dropCommander(var5);
         if (var2 != null) {
            state.commanders.remove(var2);
         }

         save();
         ServerNetworkHelper.sendSquadsToAll(var0);
         FLPVActionLog.log("админ", var1, "снят с командира подразделения", "");
         ServerPlayer var7 = var0.getPlayerList().getPlayer(var5);
         if (var7 != null) {
            var7.sendSystemMessage(Component.literal("§6[FLPV] §cВы больше не командир подразделения."));
         }

         return new FLPVCommandRoles.Result(true, var1 + " снят с командира подразделения.");
      } else {
         return new FLPVCommandRoles.Result(false, "Командир подразделения «" + var1 + "» не найден.");
      }
   }

   public static synchronized String describeCommanders() {
      ensureLoaded();
      if (state.commanders.isEmpty()) {
         return "§8Назначенных командиров подразделений нет.";
      } else {
         StringBuilder var0 = new StringBuilder();

         for (FLPVCommandRoles.Person var2 : state.commanders) {
            var0.append("§7- §f")
               .append(var2.name)
               .append(" §7(")
               .append(var2.team)
               .append(var2.unit != null && !var2.unit.isEmpty() ? ", «" + var2.unit + "»" : "")
               .append(")\n");
         }

         return var0.toString().trim();
      }
   }

   @SubscribeEvent
   public static void onServerStarted(ServerStartedEvent var0) {
      synchronized (FLPVCommandRoles.class) {
         ensureLoaded();

         for (FLPVTeam var5 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
            FLPVCommandRoles.Person var6 = generalOf(var5);
            if (var6 != null && var6.uuid != null) {
               try {
                  FLPVTeamLeaderManager.setAppointedLeader(var0.getServer(), var5, UUID.fromString(var6.uuid), var6.name, null);
               } catch (IllegalArgumentException var9) {
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogin(PlayerLoggedInEvent var0) {
      if (var0.getEntity() instanceof ServerPlayer var1) {
         onTeamAssigned(var1);
      }
   }

   public static void onTeamAssigned(ServerPlayer var0) {
      MinecraftServer var1 = var0.getServer();
      if (var1 != null) {
         synchronized (FLPVCommandRoles.class) {
            ensureLoaded();
            if (FLPVPmcFaction.isMember(var0.getUUID())) {
               dropSidePosts(var1, var0);
            } else {
               FLPVTeam var3 = FLPVTeams.teamOf(var0);
               if (var3.isPlayable()) {
                  String var4 = var0.getUUID().toString();
                  FLPVCommandRoles.Person var5 = generalOf(var3);
                  if (var5 != null && var4.equals(var5.uuid) && !var0.getUUID().equals(FLPVTeamLeaderManager.getLeaderUuid(var3))) {
                     FLPVTeamLeaderManager.setAppointedLeader(var1, var3, var0.getUUID(), var0.getGameProfile().getName(), var0);
                  }

                  for (FLPVCommandRoles.Person var7 : state.commanders) {
                     if (var4.equals(var7.uuid) && !FLPVSquads.isInSquad(var0.getUUID()) && FLPVSquads.adminMakeLeader(var0, var7.unit)) {
                        ServerNetworkHelper.sendSquadsToAll(var1);
                     }
                  }
               }
            }
         }
      }
   }

   private static int reply(CommandSourceStack var0, FLPVCommandRoles.Result var1) {
      if (var1.ok()) {
         var0.sendSuccess(() -> Component.literal("§a[Командование] " + var1.message()), true);
         return 1;
      } else {
         var0.sendFailure(Component.literal("§c[Командование] " + var1.message()));
         return 0;
      }
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("general")
                     .requires(var0x -> var0x.hasPermission(2)))
                  .then(
                     Commands.literal("give")
                        .then(
                           Commands.argument("player", EntityArgument.player())
                              .executes(
                                 var0x -> reply(
                                    (CommandSourceStack)var0x.getSource(),
                                    giveGeneral(((CommandSourceStack)var0x.getSource()).getServer(), EntityArgument.getPlayer(var0x, "player"))
                                 )
                              )
                        )
                  ))
               .then(
                  Commands.literal("take")
                     .then(
                        Commands.argument("who", StringArgumentType.word())
                           .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(generalNames(), var1))
                           .executes(
                              var0x -> reply(
                                 (CommandSourceStack)var0x.getSource(),
                                 takeGeneral(((CommandSourceStack)var0x.getSource()).getServer(), StringArgumentType.getString(var0x, "who"))
                              )
                           )
                     )
               ))
            .then(Commands.literal("list").executes(var0x -> {
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§e[Генералы]\n" + describeGenerals()), false);
               return 1;
            }))
      );
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("zamgen")
                     .requires(var0x -> var0x.hasPermission(2)))
                  .then(
                     Commands.literal("give")
                        .then(
                           Commands.argument("player", EntityArgument.player())
                              .executes(
                                 var0x -> reply(
                                    (CommandSourceStack)var0x.getSource(),
                                    giveDeputy(((CommandSourceStack)var0x.getSource()).getServer(), EntityArgument.getPlayer(var0x, "player"))
                                 )
                              )
                        )
                  ))
               .then(
                  Commands.literal("take")
                     .then(
                        Commands.argument("who", StringArgumentType.word())
                           .executes(
                              var0x -> reply(
                                 (CommandSourceStack)var0x.getSource(),
                                 takeDeputy(((CommandSourceStack)var0x.getSource()).getServer(), StringArgumentType.getString(var0x, "who"))
                              )
                           )
                     )
               ))
            .then(Commands.literal("list").executes(var0x -> {
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§e[Зам. генералов]\n" + describeDeputies()), false);
               return 1;
            }))
      );

      for (String var4 : new String[]{"zamkmd", "zamcmd"}) {
         var0.register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(var4)
                        .requires(var0x -> var0x.hasPermission(2)))
                     .then(
                        Commands.literal("give")
                           .then(
                              Commands.argument("player", EntityArgument.player())
                                 .executes(
                                    var0x -> reply(
                                       (CommandSourceStack)var0x.getSource(),
                                       giveVice(((CommandSourceStack)var0x.getSource()).getServer(), EntityArgument.getPlayer(var0x, "player"))
                                    )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("take")
                        .then(
                           Commands.argument("who", StringArgumentType.word())
                              .executes(
                                 var0x -> reply(
                                    (CommandSourceStack)var0x.getSource(),
                                    takeVice(((CommandSourceStack)var0x.getSource()).getServer(), StringArgumentType.getString(var0x, "who"))
                                 )
                              )
                        )
                  ))
               .then(Commands.literal("list").executes(var0x -> {
                  String var1 = describeVices(((CommandSourceStack)var0x.getSource()).getServer());
                  ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§e[Заместители командиров]\n" + var1), false);
                  return 1;
               }))
         );
      }

      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("commander")
                     .requires(var0x -> var0x.hasPermission(2)))
                  .then(
                     Commands.literal("give")
                        .then(
                           ((RequiredArgumentBuilder)Commands.argument("player", EntityArgument.player())
                                 .executes(
                                    var0x -> reply(
                                       (CommandSourceStack)var0x.getSource(),
                                       giveCommander(((CommandSourceStack)var0x.getSource()).getServer(), EntityArgument.getPlayer(var0x, "player"), "")
                                    )
                                 ))
                              .then(
                                 Commands.argument("unit", StringArgumentType.greedyString())
                                    .executes(
                                       var0x -> reply(
                                          (CommandSourceStack)var0x.getSource(),
                                          giveCommander(
                                             ((CommandSourceStack)var0x.getSource()).getServer(),
                                             EntityArgument.getPlayer(var0x, "player"),
                                             StringArgumentType.getString(var0x, "unit")
                                          )
                                       )
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("take")
                     .then(
                        Commands.argument("name", StringArgumentType.word())
                           .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(commanderNames(), var1))
                           .executes(
                              var0x -> reply(
                                 (CommandSourceStack)var0x.getSource(),
                                 takeCommander(((CommandSourceStack)var0x.getSource()).getServer(), StringArgumentType.getString(var0x, "name"))
                              )
                           )
                     )
               ))
            .then(Commands.literal("list").executes(var0x -> {
               ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§e[Командиры подразделений]\n" + describeCommanders()), false);
               return 1;
            }))
      );
   }

   private static Stream<String> generalNames() {
      synchronized (FLPVCommandRoles.class) {
         ensureLoaded();
         ArrayList var1 = new ArrayList<>(List.of("red", "blue"));

         for (FLPVCommandRoles.Person var5 : new FLPVCommandRoles.Person[]{state.red, state.blue}) {
            if (var5 != null && var5.name != null) {
               var1.add(var5.name);
            }
         }

         return var1.stream();
      }
   }

   private static Stream<String> commanderNames() {
      synchronized (FLPVCommandRoles.class) {
         ensureLoaded();
         ArrayList var1 = new ArrayList();

         for (FLPVCommandRoles.Person var3 : state.commanders) {
            if (var3.name != null) {
               var1.add(var3.name);
            }
         }

         return var1.stream();
      }
   }

   private static final class FileState {
      FLPVCommandRoles.Person red;
      FLPVCommandRoles.Person blue;
      FLPVCommandRoles.Person redDeputy;
      FLPVCommandRoles.Person blueDeputy;
      List<FLPVCommandRoles.Person> redDeputies = new ArrayList<>();
      List<FLPVCommandRoles.Person> blueDeputies = new ArrayList<>();
      List<FLPVCommandRoles.Person> commanders = new ArrayList<>();
   }

   public static final class Person {
      public String uuid;
      public String name;
      public String team;
      public String unit;
   }

   public record Result(boolean ok, String message) {
   }
}
