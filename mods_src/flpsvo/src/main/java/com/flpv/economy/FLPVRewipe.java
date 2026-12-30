package com.flpv.economy;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.hangar.FLPVHangarStore;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map.Entry;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.BaseCommandBlock;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVRewipe {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
   static final List<String> DELETE = List.of(
      "treasury.json",
      "faction_materials.json",
      "unit_treasury.json",
      "treasury_log.json",
      "orgs.json",
      "org_contracts.json",
      "bank_log.json",
      "bank_pending.json",
      "messenger.json",
      "player_ids.json",
      "roster.json",
      "faction_log.json",
      "player_sides.json",
      "player_units.json",
      "unit_commanders.json",
      "player_levels.json",
      "player_ranks.json",
      "command_roles.json",
      "promotion.json",
      "skills.json",
      "licenses.json",
      "captured_vehicles.json",
      "vehicle_keys.json",
      "hangar_units.json",
      "hangar_factions.json",
      "hangar_returns.json",
      "warehouse.json",
      "supply_orders.json",
      "supplier_stock.json",
      "kpz_prisoners.json",
      "pvp_voucher_state.json",
      "hour_caps.json",
      "payday_state.json",
      "field_fires_state.json",
      "crate_earnings.json",
      "factory_orders.json",
      "onboarding_pending.json",
      "player_bases.json",
      "gunkeep_state.json"
   );
   private static final SecureRandom RANDOM = new SecureRandom();
   private static final long CODE_MS = 60000L;
   private static String code;
   private static String codeFor;
   private static long codeUntil;
   private static int codeTries;

   private FLPVRewipe() {
   }

   public static FLPVRewipe.Report apply(Path var0, Path var1, Path var2, Path var3, boolean var4, Path var5) throws IOException {
      return apply(var0, var1, var2, var3, var4, var5, null);
   }

   public static FLPVRewipe.Report apply(Path var0, Path var1, Path var2, Path var3, boolean var4, Path var5, Integer var6) throws IOException {
      FLPVRewipe.Report var7 = new FLPVRewipe.Report();
      var7.backup = var5 == null ? "" : var5.toString();

      for (String var9 : DELETE) {
         Path var10 = var0.resolve(var9);
         if (Files.isRegularFile(var10)) {
            save(var10, var5, "config");
            Files.delete(var10);
            var7.deleted.add(var9);
         }
      }

      if (var3 != null && Files.isRegularFile(var3.resolve("ural_supplies.json"))) {
         save(var3.resolve("ural_supplies.json"), var5, "world_flpv_data");
         Files.delete(var3.resolve("ural_supplies.json"));
         var7.deleted.add("world/flpv_data/ural_supplies.json");
      }

      if (var4) {
         Path var14 = var0.resolve("hangar_players.json");
         if (Files.isRegularFile(var14)) {
            save(var14, var5, "config");
            Files.delete(var14);
            var7.deleted.add("hangar_players.json");
         }
      } else {
         edit(var0, "hangar_players.json", var5, var7, FLPVRewipe::keepDonateVehicles);
      }

      edit(var0, "wallet_outbox.json", var5, var7, FLPVRewipe::dropWalletDollars);
      edit(var0, "weed_orders.json", var5, var7, var0x -> {
         var0x.add("orders", new JsonArray());
         var0x.addProperty("nextId", 1);
      });
      edit(var0, "research.json", var5, var7, var0x -> {
         var0x.add("unlocked", new JsonObject());
         var0x.add("points", new JsonObject());
      });
      edit(var0, "capture.json", var5, var7, var0x -> {
         var0x.remove("active");
         var0x.addProperty("lastLoser", "");
         var0x.addProperty("lastEndedAt", 0);
         var0x.addProperty("ownersVersion", 0);
         JsonElement var1x = var0x.get("points");
         if (var1x != null && var1x.isJsonArray()) {
            for (JsonElement var3x : var1x.getAsJsonArray()) {
               if (var3x.isJsonObject()) {
                  var3x.getAsJsonObject().addProperty("owner", "neutral");
                  var3x.getAsJsonObject().addProperty("ctl", 0);
               }
            }
         }
      });
      edit(var0, "grid.json", var5, var7, var0x -> var0x.add("owners", new JsonObject()));
      edit(var0, "recruit_path.json", var5, var7, var0x -> {
         var0x.add("players", new JsonObject());
         var0x.add("firstSeen", new JsonObject());
         var0x.addProperty("seeded", false);
      });
      edit(var0, "newcomer_bonus.json", var5, var7, var1x -> {
         var1x.add("given", new JsonObject());
         var1x.add("grants", new JsonArray());
         var1x.addProperty("nextGrant", 1);
         var1x.addProperty("season", var6 != null ? var6 : (var1x.has("season") ? var1x.get("season").getAsInt() + 1 : 1));
      });
      edit(var0, "trucker.json", var5, var7, var0x -> {
         var0x.add("orders", new JsonObject());
         var0x.add("routeCd", new JsonObject());
         var0x.add("hour", new JsonObject());
      });
      edit(var0, "perebiv.json", var5, var7, var0x -> {
         var0x.add("last", new JsonObject());
         var0x.add("purge", new JsonArray());
      });
      edit(var0, "ugonka.json", var5, var7, var0x -> {
         var0x.add("locked", new JsonArray());
         var0x.add("cars", new JsonArray());
         var0x.add("purge", new JsonArray());
      });
      edit(var0, "loader.json", var5, var7, var0x -> var0x.add("hours", new JsonObject()));
      edit(var0, "groups.json", var5, var7, var0x -> {
         if (var0x.has("groups") && var0x.get("groups").isJsonArray()) {
            for (JsonElement var2x : var0x.getAsJsonArray("groups")) {
               if (var2x.isJsonObject()) {
                  var2x.getAsJsonObject().addProperty("side", "");
               }
            }
         }
      });
      edit(var0, "pvp_data.json", var5, var7, var0x -> {
         var0x.remove("dollars");
         var0x.remove("top");
         var0x.remove("topFp");
         var0x.addProperty("houseDollars", 0);
         var0x.addProperty("rounds", 0);
         var0x.addProperty("roundsFp", 0);
         var0x.add("history", new JsonArray());
         JsonElement var1x = var0x.get("accounts");
         if (var1x != null && var1x.isJsonObject()) {
            for (Entry var3x : var1x.getAsJsonObject().entrySet()) {
               if (((JsonElement)var3x.getValue()).isJsonObject()) {
                  JsonObject var4x = ((JsonElement)var3x.getValue()).getAsJsonObject();

                  for (String var6x : List.of("balance", "bonus", "games", "gamesFp", "bestWin", "bestWinFp", "wagered", "wageredFp")) {
                     var4x.addProperty(var6x, 0);
                  }
               }
            }
         }
      });
      profiles(var1, var5, var4, var7);
      if (var2 != null && Files.isDirectory(var2)) {
         try (Stream<Path> var15 = Files.list(var2)) {
            for (Path var17 : (Iterable<Path>)var15::iterator) {
               String var11 = var17.getFileName().toString();
               if (Files.isRegularFile(var17) && (var11.endsWith(".dat") || var11.endsWith(".dat_old"))) {
                  save(var17, var5, "playerdata");
                  Files.delete(var17);
                  if (var11.endsWith(".dat")) {
                     var7.playerData++;
                  }
               }
            }
         }
      }

      return var7;
   }

   private static void profiles(Path var0, Path var1, boolean var2, FLPVRewipe.Report var3) throws IOException {
      if (var0 != null && Files.isDirectory(var0)) {
         ArrayList<Path> var4 = new ArrayList<>();

         try (Stream<Path> var5 = Files.list(var0)) {
            var5.filter(var0x -> Files.isRegularFile(var0x)).forEach(var4::add);
         }

         for (Path var6 : var4) {
            String var7 = var6.getFileName().toString();
            if (var7.endsWith("_loadouts.json")) {
               save(var6, var1, "player_inventories");
               Files.delete(var6);
               var3.loadouts++;
            } else if (var7.endsWith(".json")) {
               FLPVUserDataManager.UserData var8;
               try {
                  var8 = (FLPVUserDataManager.UserData)GSON.fromJson(Files.readString(var6, StandardCharsets.UTF_8), FLPVUserDataManager.UserData.class);
               } catch (Exception var12) {
                  FLPV.LOGGER.warn("Rewipe: the profile {} could not be read, left as it is: {}", var7, var12.toString());
                  continue;
               }

               if (var8 != null) {
                  save(var6, var1, "player_inventories");
                  FLPVUserDataManager.UserData var9 = fresh(var8, var2);
                  if (nothingToKeep(var9, var2)) {
                     Files.delete(var6);
                     var3.profilesDeleted++;
                  } else {
                     Files.writeString(var6, GSON.toJson(var9), StandardCharsets.UTF_8);
                     var3.profilesKept++;
                  }
               }
            }
         }
      }
   }

   static FLPVUserDataManager.UserData fresh(FLPVUserDataManager.UserData var0, boolean var1) {
      FLPVUserDataManager.UserData var2 = new FLPVUserDataManager.UserData();
      var2.coins = var0.coins;
      var2.lastKnownRemoteCoins = var0.lastKnownRemoteCoins;
      var2.lastKnownRemoteDollars = var0.lastKnownRemoteDollars;
      var2.remoteResetPending = true;
      if (var0.deliveredGrantIds != null) {
         var2.deliveredGrantIds = new ArrayList<>(var0.deliveredGrantIds);
      }

      var2.armoryWipedV3 = true;
      var2.profileWipedV4 = true;
      var2.profileWipedV5 = true;
      var2.profileWipedV6 = true;
      var2.playtimeWipedV73 = true;
      var2.florenkaReset = var0.florenkaReset;
      var2.lastSeenAt = var0.lastSeenAt;
      var2.profileUuid = var0.profileUuid == null ? "" : var0.profileUuid;
      var2.inactiveResetAt = var0.inactiveResetAt;
      var2.inactiveNotice = var0.inactiveNotice;
      if (!var1) {
         var2.pmc = var0.pmc;
         var2.ssoOff = var0.ssoOff;
         var2.pmcOff = var0.pmcOff;
         var2.unitFree = var0.unitFree;
         var2.pmcUntil = var0.pmcUntil;
         var2.eliteUntil = var0.eliteUntil;
         var2.elite = var0.elite;
         var2.ssoGraffitiAt = var0.ssoGraffitiAt;
         var2.equippedPatch = var0.equippedPatch == null ? "" : var0.equippedPatch;
         var2.equippedKnife = var0.equippedKnife == null ? "" : var0.equippedKnife;
         if (var0.inventory != null) {
            var2.inventory = new ArrayList<>(var0.inventory);
         }
      }

      return var2;
   }

   static boolean nothingToKeep(FLPVUserDataManager.UserData var0, boolean var1) {
      if (var0.coins > 0 || var0.lastKnownRemoteCoins > 0 || var0.lastKnownRemoteDollars > 0) {
         return false;
      } else if (var1) {
         return true;
      } else if (!var0.pmc && !var0.elite && !var0.unitFree && var0.pmcUntil <= 0L && var0.eliteUntil <= 0L) {
         if ((var0.equippedPatch == null || var0.equippedPatch.isEmpty()) && (var0.equippedKnife == null || var0.equippedKnife.isEmpty())) {
            if (var0.inventory != null) {
               for (FLPVUserDataManager.ItemData var3 : var0.inventory) {
                  if (var3 != null && var3.name != null && !var3.name.equalsIgnoreCase("Дефолтный нож")) {
                     return false;
                  }
               }
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   private static void edit(Path var0, String var1, Path var2, FLPVRewipe.Report var3, FLPVRewipe.Edit var4) throws IOException {
      Path var5 = var0.resolve(var1);
      if (Files.isRegularFile(var5)) {
         JsonElement var6;
         try {
            var6 = JsonParser.parseString(Files.readString(var5, StandardCharsets.UTF_8));
         } catch (Exception var8) {
            FLPV.LOGGER.warn("Rewipe: {} could not be read, left as it is: {}", var1, var8.toString());
            return;
         }

         if (var6.isJsonObject()) {
            save(var5, var2, "config");
            var4.run(var6.getAsJsonObject());
            Files.writeString(var5, GSON.toJson(var6), StandardCharsets.UTF_8);
            var3.cleaned.add(var1);
         }
      }
   }

   private static void keepDonateVehicles(JsonObject var0) {
      JsonElement var1 = var0.get("players");
      if (var1 != null && var1.isJsonObject()) {
         JsonObject var2 = new JsonObject();

         for (Entry var4 : var1.getAsJsonObject().entrySet()) {
            if (((JsonElement)var4.getValue()).isJsonArray()) {
               JsonArray var5 = new JsonArray();

               for (JsonElement var7 : ((JsonElement)var4.getValue()).getAsJsonArray()) {
                  if (var7.isJsonObject()) {
                     JsonObject var8 = var7.getAsJsonObject();
                     if (var8.has("donate") && var8.get("donate").getAsBoolean()) {
                        var8.addProperty("status", "IN_HANGAR");
                        var8.addProperty("outEntity", "");
                        var8.addProperty("nbt", "");
                        var8.addProperty("respawnAt", 0L);
                        var5.add(var8);
                     }
                  }
               }

               if (var5.size() > 0) {
                  var2.add((String)var4.getKey(), var5);
               }
            }
         }

         var0.add("players", var2);
      }
   }

   private static void dropWalletDollars(JsonObject var0) {
      for (String var2 : List.of("ops", "rejected")) {
         JsonElement var3 = var0.get(var2);
         if (var3 != null && var3.isJsonArray()) {
            JsonArray var4 = new JsonArray();

            for (JsonElement var6 : var3.getAsJsonArray()) {
               if (var6.isJsonObject()) {
                  JsonObject var7 = var6.getAsJsonObject();
                  var7.addProperty("dollars", 0L);
                  if (var7.has("coins") && var7.get("coins").getAsLong() != 0L) {
                     var4.add(var7);
                  }
               }
            }

            var0.add(var2, var4);
         }
      }

      JsonElement var8 = var0.get("base");
      if (var8 != null && var8.isJsonObject()) {
         for (Entry var10 : var8.getAsJsonObject().entrySet()) {
            if (((JsonElement)var10.getValue()).isJsonArray() && ((JsonElement)var10.getValue()).getAsJsonArray().size() > 1) {
               ((JsonElement)var10.getValue()).getAsJsonArray().set(1, new JsonPrimitive(0L));
            }
         }
      }
   }

   public static int walletQueue(Path var0) {
      try {
         Path var1 = var0.resolve("wallet.json");
         if (!Files.isRegularFile(var1)) {
            return 0;
         } else {
            JsonElement var2 = JsonParser.parseString(Files.readString(var1, StandardCharsets.UTF_8)).getAsJsonObject().get("enabled");
            if (var2 != null && var2.getAsBoolean()) {
               Path var3 = var0.resolve("wallet_outbox.json");
               if (!Files.isRegularFile(var3)) {
                  return 0;
               } else {
                  JsonElement var4 = JsonParser.parseString(Files.readString(var3, StandardCharsets.UTF_8)).getAsJsonObject().get("ops");
                  if (var4 != null && var4.isJsonArray()) {
                     int var5 = 0;

                     for (JsonElement var7 : var4.getAsJsonArray()) {
                        if (var7.isJsonObject() && var7.getAsJsonObject().has("coins") && var7.getAsJsonObject().get("coins").getAsLong() != 0L) {
                           var5++;
                        }
                     }

                     return var5;
                  } else {
                     return 0;
                  }
               }
            } else {
               return 0;
            }
         }
      } catch (Exception var8) {
         return 0;
      }
   }

   private static void deleteTree(Path var0, Path var1, FLPVRewipe.Report var2) throws IOException {
      if (Files.isDirectory(var0)) {
         ArrayList<Path> var3 = new ArrayList<>();

         try (Stream<Path> var4 = Files.walk(var0)) {
            var4.forEach(var3::add);
         }

         for (Path var5 : var3) {
            if (Files.isRegularFile(var5) && var1 != null) {
               Path var6 = var1.resolve(var0.getFileName().toString()).resolve(var0.relativize(var5).toString());
               if (!Files.exists(var6)) {
                  Files.createDirectories(var6.getParent());
                  Files.copy(var5, var6);
               }
            }
         }

         var3.sort(Comparator.reverseOrder());

         for (Path var11 : var3) {
            Files.delete(var11);
         }

         var2.deleted.add(var0.getFileName() + "/");
      }
   }

   private static void save(Path var0, Path var1, String var2) throws IOException {
      if (var1 != null) {
         Path var3 = var1.resolve(var2);
         Files.createDirectories(var3);
         Path var4 = var3.resolve(var0.getFileName().toString());
         if (!Files.exists(var4)) {
            Files.copy(var0, var4);
         }
      }
   }

   private static Path mark() {
      return FLPVJson.dir().resolve("rewipe_pending.json");
   }

   public static boolean pending() {
      if (!Files.isRegularFile(mark())) {
         return false;
      } else {
         try {
            JsonObject var0 = JsonParser.parseString(Files.readString(mark(), StandardCharsets.UTF_8)).getAsJsonObject();
            return !var0.has("done") || !var0.get("done").getAsBoolean();
         } catch (Exception var1) {
            return true;
         }
      }
   }

   private static void writeMark(JsonObject var0) throws IOException {
      Files.createDirectories(mark().getParent());
      Files.writeString(mark(), GSON.toJson(var0), StandardCharsets.UTF_8);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void aboutToStart(ServerAboutToStartEvent var0) {
      if (Files.isRegularFile(mark())) {
         JsonObject var1;
         try {
            var1 = JsonParser.parseString(Files.readString(mark(), StandardCharsets.UTF_8)).getAsJsonObject();
         } catch (Exception var13) {
            throw new IllegalStateException(
               "[FLPV] REWIPE: метка config/flpv/rewipe_pending.json не читается ("
                  + var13
                  + "). Сервер не запущен. Если рейвайп не нужен, удалите файл; иначе исправьте его.",
               var13
            );
         }

         if (var1.has("done") && var1.get("done").getAsBoolean()) {
            finish(var1);
         } else {
            String var2 = var1.has("by") ? var1.get("by").getAsString() : "?";
            String var3 = var1.has("backup")
               ? var1.get("backup").getAsString()
               : "rewipe_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));

            FLPVRewipe.Report var4;
            try {
               boolean var15 = var1.has("everything") && var1.get("everything").getAsBoolean();
               Path var6 = FLPVJson.dir();
               Path var7 = var6.resolve("backup").resolve(var3);
               Files.createDirectories(var7);
               boolean var8 = !var1.has("backup");
               var1.addProperty("backup", var3);
               if (!var1.has("newSeason")) {
                  int var9 = 0;
                  Path var10 = var6.resolve("newcomer_bonus.json");
                  if (Files.isRegularFile(var10)) {
                     JsonObject var11 = JsonParser.parseString(Files.readString(var10, StandardCharsets.UTF_8)).getAsJsonObject();
                     var9 = var11.has("season") ? var11.get("season").getAsInt() : 0;
                  }

                  var1.addProperty("newSeason", var9 + 1);
                  var8 = true;
               }

               if (var8) {
                  writeMark(var1);
               }

               Path var16 = var0.getServer().getWorldPath(LevelResource.ROOT);
               var4 = apply(
                  var6,
                  Path.of("player_inventories"),
                  var0.getServer().getWorldPath(LevelResource.PLAYER_DATA_DIR),
                  var16.resolve("flpv_data"),
                  var15,
                  var7,
                  var1.get("newSeason").getAsInt()
               );
            } catch (Throwable var14) {
               Throwable var5 = var14;
               FLPV.LOGGER.error("[FLPV] REWIPE failed", var14);

               try {
                  var1.addProperty("failedAt", System.currentTimeMillis());
                  var1.addProperty("error", String.valueOf(var5));
                  writeMark(var1);
               } catch (Exception var12) {
               }

               throw new IllegalStateException(
                  "[FLPV] REWIPE не завершён ("
                     + var14
                     + "). Сервер НЕ запущен, чтобы не работать на наполовину очищенных данных. Устраните причину (диск, права, файл занят другой программой) и запустите снова: чистка продолжится, первые копии файлов сохранены в config/flpv/backup/"
                     + var3
                     + ". Отказаться от рейвайпа: удалите config/flpv/rewipe_pending.json и верните файлы из этой копии.",
                  var14
               );
            }

            finish(var1);
            FLPV.LOGGER.warn("[FLPV] REWIPE done ({}): {}", var2, var4.text());
         }
      }
   }

   private static void finish(JsonObject var0) {
      try {
         Files.deleteIfExists(mark());
      } catch (Exception var3) {
         FLPV.LOGGER.warn("[FLPV] REWIPE: the mark could not be deleted: {}", var3.toString());

         try {
            var0.addProperty("done", true);
            writeMark(var0);
         } catch (Exception var2) {
            throw new IllegalStateException(
               "[FLPV] REWIPE выполнен, но метку config/flpv/rewipe_pending.json не удалось ни удалить, ни пометить ("
                  + var2
                  + "). Удалите её вручную и запустите сервер: иначе следующий запуск обнулит игроков снова.",
               var2
            );
         }
      }
   }

   public static synchronized String issueCode(String var0, long var1) {
      code = String.format("%06d", RANDOM.nextInt(1000000));
      codeFor = var0;
      codeUntil = var1 + 60000L;
      codeTries = 0;
      return code;
   }

   public static synchronized String redeemProblem(String var0, String var1, long var2) {
      if (code == null || var2 > codeUntil) {
         code = null;
         return "Код не выдан или вышло время (60 с): выполните /fp rewipe заново.";
      } else if (!var0.equals(codeFor)) {
         return "Код выдан другому оператору: выполните /fp rewipe сами.";
      } else if (!code.equals(var1 == null ? "" : var1.trim())) {
         if (++codeTries >= 3) {
            code = null;
            return "Неверный код, попытки кончились: выполните /fp rewipe заново.";
         } else {
            return "Неверный код.";
         }
      } else {
         code = null;
         return null;
      }
   }

   static synchronized void dropCode() {
      code = null;
   }

   private static boolean allowed(CommandSourceStack var0) {
      return var0.hasPermission(4) && !(var0.source instanceof BaseCommandBlock);
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("rewipe").requires(FLPVRewipe::allowed))
                  .executes(
                     var0x -> {
                        String var1 = issueCode(((CommandSourceStack)var0x.getSource()).getTextName(), System.currentTimeMillis());
                        int var2 = walletQueue(FLPVJson.dir());
                        ((CommandSourceStack)var0x.getSource())
                           .sendSuccess(
                              () -> Component.literal(
                                 "§e[Рейвайп] "
                                    + (pending() ? "§cУЖЕ ЗАПЛАНИРОВАН: применится при следующем запуске сервера (отмена: /fp rewipe cancel). §e" : "")
                                    + "Откатит всё к началу: квадраты к базам (A1 B1 C1 красные, F7 G7 G6 F6 синие), казны, счета банка, доллары, трофеи, БО, статистику, прокачку, звания, уровни, навыки, подразделения, ЧВК/ССО, контракты, лицензии, ключи, ангар и склады, вещи и позиции всех игроков, наборы экипировки, паспорта, скины оружия (они на вайп). Не трогает: FP-коины, баны, пароли, настройки и точки карты, блоки и сундуки мира, купленные в донате статусы, косметику и технику (их стирает только confirm everything). Игроки без FP-коинов и покупок исчезнут из админ-панели. Всё, кроме личной техники на карте, выполняется при запуске сервера: после команды остановите сервер, а /fp rewipe cancel до запуска отменяет всё. ЛИЧНАЯ ТЕХНИКА игроков убирается с карты сразу при подтверждении и не возвращается отменой."
                                    + (
                                       var2 > 0
                                          ? " §cВ очереди кошелька "
                                             + var2
                                             + " неотправленных операций FP-коинов: они сохранятся и уйдут на сайт после запуска (доллары в них обнулятся); лучше дождитесь, пока очередь опустеет. §e"
                                          : ""
                                    )
                                    + " Копия всех файлов делается сама. Код подтверждения на 60 с: §f"
                                    + var1
                                    + "§e. Выполнить: §f/fp rewipe confirm "
                                    + var1
                                    + " §e(ещё и купленные статусы, косметика и ангар доната: §f/fp rewipe confirm everything "
                                    + var1
                                    + "§e)."
                              ),
                              false
                           );
                        return 1;
                     }
                  ))
               .then(
                  Commands.literal("cancel")
                     .executes(
                        var0x -> {
                           try {
                              dropCode();
                              boolean var1 = Files.deleteIfExists(mark());
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       var1 ? "§a[Рейвайп] Отменён (убранная техника с карты не вернётся)." : "§7[Рейвайп] Ничего не было запланировано."
                                    ),
                                    true
                                 );
                           } catch (IOException var2) {
                              ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("§c[Рейвайп] Не удалось удалить метку: " + var2));
                           }

                           return 1;
                        }
                     )
               ))
            .then(
               ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("confirm")
                        .executes(
                           var0x -> {
                              ((CommandSourceStack)var0x.getSource())
                                 .sendFailure(Component.literal("§c[Рейвайп] Нужен код: сначала /fp rewipe, потом /fp rewipe confirm <код>."));
                              return 0;
                           }
                        ))
                     .then(
                        Commands.argument("code", StringArgumentType.word())
                           .executes(var0x -> confirm((CommandSourceStack)var0x.getSource(), false, StringArgumentType.getString(var0x, "code")))
                     ))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("everything")
                           .executes(
                              var0x -> {
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendFailure(Component.literal("§c[Рейвайп] Нужен код: сначала /fp rewipe, потом /fp rewipe confirm everything <код>."));
                                 return 0;
                              }
                           ))
                        .then(
                           Commands.argument("code", StringArgumentType.word())
                              .executes(var0x -> confirm((CommandSourceStack)var0x.getSource(), true, StringArgumentType.getString(var0x, "code")))
                        )
                  )
            )
      );
   }

   private static int confirm(CommandSourceStack var0, boolean var1, String var2) {
      String var3 = var0.getTextName();
      String var4 = redeemProblem(var3, var2, System.currentTimeMillis());
      if (var4 != null) {
         var0.sendFailure(Component.literal("§c[Рейвайп] " + var4));
         return 0;
      } else {
         try {
            Path var5 = FLPVJson.dir().resolve("hangar_players.json");
            if (Files.isRegularFile(var5)) {
               Path var6 = FLPVJson.dir()
                  .resolve("backup")
                  .resolve("rewipe_cars_" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")));
               Files.createDirectories(var6);
               Files.copy(var5, var6.resolve("hangar_players.json"), StandardCopyOption.REPLACE_EXISTING);
            }

            int[] var9 = FLPVHangarStore.wipePersonal(var0.getServer());
            JsonObject var7 = new JsonObject();
            var7.addProperty("by", var3);
            var7.addProperty("at", System.currentTimeMillis());
            var7.addProperty("everything", var1);
            writeMark(var7);
            FLPVActionLog.log(
               var3, "Экономика", "рейвайп назначен", (var1 ? "вместе с покупками; " : "") + "личной техники: " + var9[0] + ", убрано с карты: " + var9[1]
            );
            var0.sendSuccess(
               () -> Component.literal(
                  "§a[Рейвайп] Назначен"
                     + (var1 ? " (вместе с покупками)" : "")
                     + ". Личная техника с карты убрана ("
                     + var9[1]
                     + " из "
                     + var9[0]
                     + "). ОСТАНОВИТЕ СЕРВЕР (/stop): вещи, квадраты, казны и профили сбросятся при следующем запуске, копия ляжет в config/flpv/backup/rewipe_*. Отмена до запуска: /fp rewipe cancel."
               ),
               true
            );
            return 1;
         } catch (Exception var8) {
            var0.sendFailure(Component.literal("§c[Рейвайп] Не вышло: " + var8));
            return 0;
         }
      }
   }

   private interface Edit {
      void run(JsonObject var1);
   }

   public static final class Report {
      public final List<String> deleted = new ArrayList<>();
      public final List<String> cleaned = new ArrayList<>();
      public int profilesKept;
      public int profilesDeleted;
      public int playerData;
      public int loadouts;
      public String backup = "";

      public String text() {
         return "удалено файлов состояния: "
            + this.deleted.size()
            + "; очищено частично: "
            + this.cleaned.size()
            + " ("
            + String.join(", ", this.cleaned)
            + "); профилей игроков оставлено "
            + this.profilesKept
            + " (с FP-коинами или покупками), удалено "
            + this.profilesDeleted
            + "; сохранений игроков (вещи, позиции): "
            + this.playerData
            + "; наборов экипировки: "
            + this.loadouts
            + (this.backup.isEmpty() ? "" : "; копия: " + this.backup);
      }
   }
}
