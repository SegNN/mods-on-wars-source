package com.flpv.hangar;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVFactoryCatalog;
import com.flpv.ivf.IvfFleet;
import com.flpv.ivf.IvfFleetList;
import com.flpv.ivf.IvfRules;
import com.flpv.org.FLPVOrgs;
import com.flpv.org.FLPVPmcFaction;
import com.flpv.server.FLPVTeams;
import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class FLPVHangar {
   private static FLPVHangar.FileState state = new FLPVHangar.FileState();
   private static boolean loaded;
   public static final String PMC = "pmc";

   private FLPVHangar() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("hangar.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVHangar.FileState var0 = FLPVJson.read(file(), FLPVHangar.FileState.class);
         if (var0 != null) {
            if (var0.config == null) {
               var0.config = new FLPVHangar.Config();
            }

            if (var0.config.ivfReplaces == null) {
               var0.config.ivfReplaces = IvfRules.defaultReplaces();
            }

            int var1 = var0.config.version;
            if (var0.config.version < 2) {
               FLPVHangar.Config var2 = new FLPVHangar.Config();
               var0.config.version = 2;
               var0.config.personalPriceFactor = var2.personalPriceFactor;
               var0.config.personalMaterialsFactor = var2.personalMaterialsFactor;
               var0.config.personalMinDollars = var2.personalMinDollars;
               var0.config.personalMinMaterials = var2.personalMinMaterials;
               var0.config.skinDollars = var2.skinDollars;
               var0.config.kitPriceFactor = var2.kitPriceFactor;
               var0.config.kitMinDollars = var2.kitMinDollars;
               var0.config.graffitiCoins = var2.graffitiCoins;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 3) {
               FLPVHangar.Config var3 = new FLPVHangar.Config();
               var0.config.version = 3;
               var0.config.personalMinDollars = var3.personalMinDollars;
               var0.config.personalMinMaterials = var3.personalMinMaterials;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 4) {
               if (var1 >= 2) {
                  var0.config.kitPriceFactor = Math.round(var0.config.kitPriceFactor * 2.5 * 10000.0) / 10000.0;
                  var0.config.kitMinDollars = (int)Math.round(var0.config.kitMinDollars * 2.5);
               }

               var0.config.version = 4;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 5) {
               if (var0.config.logisticsOnly != null
                  && var0.config.logisticsOnly.contains("ural4320:ural4320")
                  && !var0.config.logisticsOnly.contains("kamaz4350:")) {
                  var0.config.logisticsOnly = new ArrayList<>(var0.config.logisticsOnly);
                  var0.config.logisticsOnly.add("kamaz4350:");
               }

               var0.config.version = 5;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 6) {
               HashMap var4 = new HashMap<>((new FLPVHangar.Config()).kitFixedDollars);
               if (var0.config.kitFixedDollars != null) {
                  var4.putAll(var0.config.kitFixedDollars);
               }

               var0.config.kitFixedDollars = var4;
               var0.config.version = 6;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.config.version < 7) {
               var0.config.logisticsOnly = new ArrayList<>();
               var0.config.version = 7;
               FLPVJson.write(file(), var0, true);
            }

            if (var0.red == null) {
               var0.red = new ArrayList<>();
            }

            if (var0.blue == null) {
               var0.blue = new ArrayList<>();
            }

            if (var0.pmc == null) {
               var0.pmc = new ArrayList<>();
            }

            state = var0;
         }
      }
   }

   private static void save() {
      FLPVJson.write(file(), state, true);
   }

   public static synchronized void resetForTests() {
      loaded = true;
      state = new FLPVHangar.FileState();
      state.config.version = 7;
      state.config.fleetVersion = 12;
      save();
   }

   public static synchronized void saveConfig() {
      ensureLoaded();
      save();
   }

   public static synchronized FLPVHangar.Config config() {
      ensureLoaded();
      return state.config;
   }

   public static String group(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         if (!var1.equals("pmc") && !var1.equals("чвк") && !var1.equals("chvk") && !var1.equals("svoboda") && !var1.equals("свобода")) {
            FLPVTeam var2 = FLPVTeam.parse(var1);
            return var2.isPlayable() ? var2.configName() : null;
         } else {
            return "pmc";
         }
      }
   }

   public static String groupLabel(String var0) {
      return "pmc".equals(var0) ? "ЧВК «Свобода»" : FLPVTeam.parse(var0).label();
   }

   public static boolean usesPmc(UUID var0) {
      return var0 != null && FLPVPmcFaction.isMember(var0) && configured("pmc");
   }

   public static String groupOf(UUID var0) {
      return usesPmc(var0) ? "pmc" : FLPVTeams.teamOf(var0).configName();
   }

   public static String groupOf(ServerPlayer var0) {
      return groupOf(var0.getUUID());
   }

   public static String storeKeyOf(UUID var0, String var1) {
      if (!"pmc".equals(var1)) {
         return var1;
      } else {
         FLPVOrgs.Org var2 = var0 == null ? null : FLPVOrgs.of(var0);
         return "pmc:" + (var2 != null && var2.isPmc() ? var2.id : "o900");
      }
   }

   public static synchronized List<FLPVHangar.Bay> bays(FLPVTeam var0) {
      ensureLoaded();
      return new ArrayList<>(var0 == FLPVTeam.BLUE ? state.blue : state.red);
   }

   public static synchronized List<FLPVHangar.Bay> bays(String var0) {
      ensureLoaded();
      List var1 = listOf(var0);
      return var1 == null ? new ArrayList<>() : new ArrayList<>(var1);
   }

   public static synchronized boolean configured(FLPVTeam var0) {
      return var0.isPlayable() && !bays(var0).isEmpty();
   }

   public static synchronized boolean configured(String var0) {
      return !bays(var0).isEmpty();
   }

   private static List<FLPVHangar.Bay> list(FLPVTeam var0) {
      return var0 == FLPVTeam.BLUE ? state.blue : state.red;
   }

   private static List<FLPVHangar.Bay> listOf(String var0) {
      if ("pmc".equals(var0)) {
         return state.pmc;
      } else {
         FLPVTeam var1 = FLPVTeam.parse(var0);
         return var1.isPlayable() ? list(var1) : null;
      }
   }

   public static synchronized FLPVHangar.Bay addBay(FLPVTeam var0, String var1, double var2, double var4, double var6, float var8) {
      return addBay(var0.configName(), var1, var2, var4, var6, var8);
   }

   public static synchronized FLPVHangar.Bay addBay(String var0, String var1, double var2, double var4, double var6, float var8) {
      ensureLoaded();
      List<FLPVHangar.Bay> var9 = listOf(var0);
      if (var9 == null) {
         return null;
      } else {
         FLPVHangar.Bay var10 = new FLPVHangar.Bay();
         int var11 = 1;

         for (FLPVHangar.Bay var13 : var9) {
            var11 = Math.max(var11, var13.id + 1);
         }

         var10.id = var11;
         var10.dim = var1;
         var10.sx = var2;
         var10.sy = var4;
         var10.sz = var6;
         var10.syaw = var8;
         double var14 = Math.toRadians(var8);
         var10.vx = var2 + Math.sin(var14) * 7.0;
         var10.vz = var6 - Math.cos(var14) * 7.0;
         var10.vy = var4;
         var9.add(var10);
         save();
         return var10;
      }
   }

   public static synchronized boolean setViewer(FLPVTeam var0, int var1, double var2, double var4, double var6) {
      return setViewer(var0.configName(), var1, var2, var4, var6);
   }

   public static synchronized boolean setViewer(String var0, int var1, double var2, double var4, double var6) {
      ensureLoaded();
      List<FLPVHangar.Bay> var8 = listOf(var0);
      if (var8 == null) {
         return false;
      } else {
         for (FLPVHangar.Bay var10 : var8) {
            if (var10.id == var1) {
               var10.vx = var2;
               var10.vy = var4;
               var10.vz = var6;
               save();
               return true;
            }
         }

         return false;
      }
   }

   public static synchronized boolean removeBay(FLPVTeam var0, int var1) {
      return removeBay(var0.configName(), var1);
   }

   public static synchronized boolean removeBay(String var0, int var1) {
      ensureLoaded();
      List<FLPVHangar.Bay> var2 = listOf(var0);
      boolean var3 = var2 != null && var2.removeIf(var1x -> var1x.id == var1);
      if (var3) {
         save();
      }

      return var3;
   }

   public static synchronized int clear(FLPVTeam var0) {
      return clear(var0.configName());
   }

   public static synchronized int clear(String var0) {
      ensureLoaded();
      List var1 = listOf(var0);
      if (var1 == null) {
         return 0;
      } else {
         int var2 = var1.size();
         var1.clear();
         if (var2 > 0) {
            save();
         }

         return var2;
      }
   }

   public static ServerLevel levelOf(MinecraftServer var0, String var1) {
      try {
         return var0.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(var1)));
      } catch (Exception var3) {
         return null;
      }
   }

   private static String side(String var0) {
      return group(var0);
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c" + var1));
      return 0;
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("hangar")
                        .then(Commands.literal("info").executes(var0x -> info((CommandSourceStack)var0x.getSource()))))
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("bay")
                                       .then(
                                          Commands.literal("add")
                                             .then(
                                                Commands.argument("side", StringArgumentType.word())
                                                   .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue", "pmc"}, var1))
                                                   .executes(var0x -> add((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side")))
                                             )
                                       ))
                                    .then(
                                       Commands.literal("view")
                                          .then(
                                             Commands.argument("side", StringArgumentType.word())
                                                .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue", "pmc"}, var1))
                                                .then(
                                                   Commands.argument("id", IntegerArgumentType.integer(1))
                                                      .executes(
                                                         var0x -> view(
                                                            (CommandSourceStack)var0x.getSource(),
                                                            StringArgumentType.getString(var0x, "side"),
                                                            IntegerArgumentType.getInteger(var0x, "id")
                                                         )
                                                      )
                                                )
                                          )
                                    ))
                                 .then(
                                    Commands.literal("remove")
                                       .then(
                                          Commands.argument("side", StringArgumentType.word())
                                             .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue", "pmc"}, var1))
                                             .then(
                                                Commands.argument("id", IntegerArgumentType.integer(1))
                                                   .executes(
                                                      var0x -> remove(
                                                         (CommandSourceStack)var0x.getSource(),
                                                         StringArgumentType.getString(var0x, "side"),
                                                         IntegerArgumentType.getInteger(var0x, "id")
                                                      )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 Commands.literal("tp")
                                    .then(
                                       Commands.argument("side", StringArgumentType.word())
                                          .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue", "pmc"}, var1))
                                          .then(
                                             Commands.argument("id", IntegerArgumentType.integer(1))
                                                .executes(
                                                   var0x -> tp(
                                                      (CommandSourceStack)var0x.getSource(),
                                                      StringArgumentType.getString(var0x, "side"),
                                                      IntegerArgumentType.getInteger(var0x, "id")
                                                   )
                                                )
                                          )
                                    )
                              ))
                           .then(
                              Commands.literal("clear")
                                 .then(
                                    Commands.argument("side", StringArgumentType.word())
                                       .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue", "pmc"}, var1))
                                       .executes(var0x -> clearCmd((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "side")))
                                 )
                           )
                     ))
                  .then(FLPVGarageCommands.zoneNode("zone")))
               .then(Commands.literal("open").executes(var0x -> openHere((CommandSourceStack)var0x.getSource()))))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("restore").requires(var0x -> var0x.hasPermission(2)))
                  .then(
                     Commands.argument("player", GameProfileArgument.gameProfile())
                        .executes(var0x -> restore((CommandSourceStack)var0x.getSource(), GameProfileArgument.getGameProfiles(var0x, "player")))
                  )
            )
      );
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("ivf")
                        .requires(var0x -> var0x.hasPermission(2)))
                     .executes(var0x -> ivfInfo((CommandSourceStack)var0x.getSource())))
                  .then(Commands.literal("info").executes(var0x -> ivfInfo((CommandSourceStack)var0x.getSource()))))
               .then(Commands.literal("sync").executes(var0x -> ivfSync((CommandSourceStack)var0x.getSource()))))
            .then(
               ((LiteralArgumentBuilder)Commands.literal("fleet").executes(var0x -> fleetInfo((CommandSourceStack)var0x.getSource())))
                  .then(
                     ((LiteralArgumentBuilder)Commands.literal("apply").requires(var0x -> var0x.hasPermission(3)))
                        .executes(var0x -> fleetApply((CommandSourceStack)var0x.getSource()))
                  )
            )
      );
   }

   private static int restore(CommandSourceStack var0, Collection<GameProfile> var1) {
      int var2 = 0;

      for (GameProfile var4 : var1) {
         int[] var5 = FLPVHangarLogic.restoreAll(var0.getServer(), var4.getId());
         var2 += var5[0] + var5[1];
         var0.sendSuccess(
            () -> Component.literal("§6[Ангар] §f" + var4.getName() + ": в ангар вернулось " + var5[0] + " с карты и " + var5[1] + " уничтоженных."), true
         );
         ServerPlayer var6 = var0.getServer().getPlayerList().getPlayer(var4.getId());
         if (var6 != null && var5[0] + var5[1] > 0) {
            var6.sendSystemMessage(Component.literal("§6[Ангар] §fВся ваша личная техника возвращена в ангар (" + (var5[0] + var5[1]) + ")."));
         }
      }

      return var2;
   }

   private static int fleetInfo(CommandSourceStack var0) {
      boolean var1 = FLPVFactoryCatalog.qmpOffSale();
      var0.sendSuccess(
         () -> Component.literal(
            "§6[IVF] §fПарк техники: "
               + (var1 ? "§aQ.M.P снята с продажи" : "§eQ.M.P ещё в продаже (IVF не загружен или ivfOnly выключен)")
               + " §7· config/flpv/factory_catalog.json, строки veh:ivf:..."
         ),
         false
      );

      for (IvfFleetList.Model var3 : IvfFleetList.all()) {
         FLPVFactoryCatalog.Entry var4 = FLPVFactoryCatalog.allUnfiltered()
            .stream()
            .filter(var1x -> IvfRules.entryId(var3.id()).equals(var1x.id))
            .findFirst()
            .orElse(null);
         boolean var5 = IvfFleet.hasModel(var3.id());
         String var6 = var4 == null
            ? "§cнет строки"
            : (
               !var4.enabled
                  ? "§cвыключена"
                  : (
                     !var5
                        ? "§8ждёт модель IVF"
                        : (FLPVFactoryCatalog.isDonate(var4) ? "§dдонат " + FLPVFactoryCatalog.donateCoins(var4) + " FP" : "§aв продаже")
                  )
            );
         String var7 = var4 == null ? "" : " · " + var4.priceDollars + " $ + " + var4.priceMaterials + " троф. · " + var4.buildSeconds + " с";
         var0.sendSuccess(
            () -> Component.literal(
               "  "
                  + ("blue".equals(var3.side()) ? "§9" : "§c")
                  + var3.side()
                  + " §e"
                  + var3.id()
                  + " §f"
                  + (var4 == null ? var3.name() : var4.name)
                  + "§7"
                  + var7
                  + " · "
                  + (var3.heavy() ? "ТБ" : "все")
                  + " · "
                  + var6
            ),
            false
         );
      }

      return 1;
   }

   private static int fleetApply(CommandSourceStack var0) {
      int var1 = FLPVFactoryCatalog.applyFleetNow();
      var0.sendSuccess(
         () -> Component.literal("§a[IVF] Парк техники применён заново, изменено строк каталога: " + var1 + ". Q.M.P снята с продажи, пока загружен IVF."),
         true
      );
      return 1;
   }

   private static int ivfInfo(CommandSourceStack var0) {
      boolean var1 = IvfFleet.available();
      FLPVHangar.Config var2 = config();
      var0.sendSuccess(
         () -> Component.literal(
            "§6[IVF] §f"
               + (var1 ? "мод найден, моделей: " + IvfFleet.modelIds().size() : "мода нет: в каталогах только Q.M.P")
               + " §7(замена Q.M.P: "
               + (var2.ivfOnly ? "только IVF" : (var2.ivfReplacesQmp ? "двойники заменены" : "выключена"))
               + ")"
         ),
         false
      );
      if (!var1) {
         return 1;
      } else {
         int var3 = 0;
         int var4 = 0;

         for (FLPVFactoryCatalog.Entry var6 : FLPVFactoryCatalog.allUnfiltered()) {
            if ("VEHICLE".equals(var6.category)) {
               if (IvfRules.isIvfRegistry(var6.vehicleRegistry)) {
                  if (IvfFleet.hasModel(var6.vehicleSub)) {
                     var3++;
                  }
               } else if (FLPVFactoryCatalog.replacedByIvf(var6.vehicleRegistry)) {
                  var4++;
               }
            }
         }

         int var10 = var3;
         int var11 = var4;
         var0.sendSuccess(
            () -> Component.literal(
               "§7В каталоге завода и ангара: моделей IVF "
                  + var10
                  + ", скрыто двойников Q.M.P "
                  + var11
                  + ". Цены: config/flpv/price_book.json, настройки: hangar.json (ivfReplacesQmp, ivfOnly, ivfReplaces)."
            ),
            false
         );

         for (String var8 : IvfFleet.modelIds()) {
            IvfFleet.Model var9 = IvfFleet.model(var8);
            if (var9 != null) {
               var0.sendSuccess(
                  () -> Component.literal(
                     "  §e"
                        + var8
                        + " §7"
                        + var9.name()
                        + " · "
                        + var9.vehicleClass()
                        + " · "
                        + var9.side()
                        + " · мест "
                        + var9.seats()
                        + " · окрасок "
                        + var9.paints().size()
                        + " · обвесов "
                        + var9.kits().size()
                  ),
                  false
               );
            }
         }

         return 1;
      }
   }

   private static int ivfSync(CommandSourceStack var0) {
      int var1 = FLPVFactoryCatalog.resyncIvf();
      var0.sendSuccess(() -> Component.literal("§a[IVF] Каталог перечитан, добавлено моделей: " + var1), true);
      return 1;
   }

   private static int add(CommandSourceStack var0, String var1) {
      String var2 = side(var1);
      if (var2 == null) {
         return fail(var0, "Сторона: red, blue или pmc (ЧВК)");
      } else {
         ServerPlayer var3 = var0.getPlayer();
         if (var3 == null) {
            return fail(var0, "Команду вызывает игрок: встаньте на место, где будет стоять машина");
         } else {
            FLPVHangar.Bay var4 = addBay(
               var2, var3.level().dimension().location().toString(), var3.getX(), var3.getY(), var3.getZ(), var3.getYRot()
            );
            var0.sendSuccess(
               () -> Component.literal(
                  String.format(
                     Locale.ROOT,
                     "§a[Ангар] Стенд №%d стороны %s: машина встанет здесь носом по вашему взгляду, зритель будет в 7 блоках позади (%.0f %.0f %.0f). Другое место зрителя: встаньте и введите §e/fp hangar bay view %s %d",
                     var4.id,
                     groupLabel(var2),
                     var4.vx,
                     var4.vy,
                     var4.vz,
                     var2,
                     var4.id
                  )
               ),
               true
            );
            return 1;
         }
      }
   }

   private static int view(CommandSourceStack var0, String var1, int var2) {
      String var3 = side(var1);
      if (var3 == null) {
         return fail(var0, "Сторона: red, blue или pmc (ЧВК)");
      } else {
         ServerPlayer var4 = var0.getPlayer();
         if (var4 == null) {
            return fail(var0, "Команду вызывает игрок");
         } else if (!setViewer(var3, var2, var4.getX(), var4.getY(), var4.getZ())) {
            return fail(var0, "Нет стенда №" + var2);
         } else {
            var0.sendSuccess(() -> Component.literal("§a[Ангар] Место зрителя стенда №" + var2 + " перенесено сюда."), true);
            return 1;
         }
      }
   }

   private static int remove(CommandSourceStack var0, String var1, int var2) {
      String var3 = side(var1);
      if (var3 == null) {
         return fail(var0, "Сторона: red, blue или pmc (ЧВК)");
      } else if (!removeBay(var3, var2)) {
         return fail(var0, "Нет стенда №" + var2);
      } else {
         var0.sendSuccess(() -> Component.literal("§a[Ангар] Стенд №" + var2 + " удалён."), true);
         return 1;
      }
   }

   private static int clearCmd(CommandSourceStack var0, String var1) {
      String var2 = side(var1);
      if (var2 == null) {
         return fail(var0, "Сторона: red, blue или pmc (ЧВК)");
      } else {
         int var3 = clear(var2);
         var0.sendSuccess(() -> Component.literal("§a[Ангар] Удалено стендов: " + var3), true);
         return var3;
      }
   }

   private static int tp(CommandSourceStack var0, String var1, int var2) {
      String var3 = side(var1);
      if (var3 == null) {
         return fail(var0, "Сторона: red, blue или pmc (ЧВК)");
      } else {
         ServerPlayer var4 = var0.getPlayer();
         if (var4 == null) {
            return fail(var0, "Команду вызывает игрок");
         } else {
            for (FLPVHangar.Bay var6 : bays(var3)) {
               if (var6.id == var2) {
                  ServerLevel var7 = levelOf(var0.getServer(), var6.dim);
                  if (var7 == null) {
                     return fail(var0, "Нет измерения " + var6.dim);
                  }

                  var4.teleportTo(var7, var6.vx, var6.vy, var6.vz, var4.getYRot(), var4.getXRot());
                  return 1;
               }
            }

            return fail(var0, "Нет стенда №" + var2);
         }
      }
   }

   private static int info(CommandSourceStack var0) {
      for (String var4 : new String[]{"red", "blue", "pmc"}) {
         List<FLPVHangar.Bay> var5 = bays(var4);
         var0.sendSuccess(() -> Component.literal("§6[Ангар] §f" + groupLabel(var4) + ": стендов " + var5.size()), false);

         for (FLPVHangar.Bay var7 : var5) {
            var0.sendSuccess(
               () -> Component.literal(
                  String.format(
                     Locale.ROOT,
                     "  §e№%d §7%s §fстенд %.0f %.0f %.0f курс %.0f, зритель %.0f %.0f %.0f",
                     var7.id,
                     var7.dim,
                     var7.sx,
                     var7.sy,
                     var7.sz,
                     var7.syaw,
                     var7.vx,
                     var7.vy,
                     var7.vz
                  )
               ),
               false
            );
         }
      }

      int var8 = FLPVGarageTerminals.count();
      var0.sendSuccess(
         () -> Component.literal(
            "§7Терминалов-блоков: §f" + var8 + " §7(выдать: /give @s flpv:garageterminal; ПКМ открывает ангар своей стороны, техника выезжает перед экраном)"
         ),
         false
      );
      FLPVHangar.Config var9 = config();
      var0.sendSuccess(
         () -> Component.literal(
            String.format(
               Locale.ROOT,
               "§7Цены: личная покупка x%.1f каталога завода (от 1000 $ и 300 троф.), изучение для фракции x%.1f; завоз техники в радиусе %.0f блоков от терминала. Настройки в config/flpv/hangar.json.",
               var9.personalPriceFactor,
               var9.researchPriceFactor,
               var9.storeRangeBlocks
            )
         ),
         false
      );
      return 1;
   }

   private static int openHere(CommandSourceStack var0) {
      ServerPlayer var1 = var0.getPlayer();
      if (var1 == null) {
         return fail(var0, "Команду вызывает игрок");
      } else {
         String var2 = FLPVHangarSessions.open(var1, null);
         return var2 != null ? fail(var0, var2) : 1;
      }
   }

   public static final class Bay {
      public int id;
      public String dim = "minecraft:overworld";
      public double sx;
      public double sy;
      public double sz;
      public float syaw;
      public double vx;
      public double vy;
      public double vz;
   }

   public static final class Config {
      public int version;
      public double personalPriceFactor = 1.5;
      public double personalMarkup = 1.3;
      public double personalFleetFactor = 1.5;
      public double personalMaterialsFactor = 1.0;
      public Map<String, Double> personalModelFactor = new HashMap<>(Map.of("humvee:m1167_m2", 1.5, "humvee:m1167_mk19", 1.75, "humvee:m1036_tow", 2.0));
      public List<String> redPersonalBanned = new ArrayList<>(List.of("humvee:", "quad:"));
      public List<String> bluePersonalBanned = new ArrayList<>(List.of("pitbike:"));
      public List<String> logisticsOnly = new ArrayList<>();
      public int personalMinDollars = 500;
      public int personalMinMaterials = 40;
      public double researchPriceFactor = 1.5;
      public int skinDollars = 200;
      public double kitPriceFactor = 0.25;
      public int kitMinDollars = 750;
      public Map<String, Integer> kitFixedDollars = new HashMap<>(Map.of("garland", 250, "toy_santa", 50, "toy_pendant", 50, "toy_dog", 50, "toy_tree", 50));
      public double factionDollarsFactor = 1.0;
      public boolean factionResearch = false;
      public int graffitiCoins = 200;
      public double storeRangeBlocks = 60.0;
      public double vehicleReachBlocks = 9.0;
      public int sessionSeconds = 900;
      public int heavyMassKg = 20000;
      public Map<String, String> classOverrides = new HashMap<>();
      public boolean ivfReplacesQmp = true;
      public boolean ivfOnly = true;
      public int fleetVersion;
      public Map<String, List<String>> ivfReplaces = IvfRules.defaultReplaces();
   }

   private static final class FileState {
      FLPVHangar.Config config = new FLPVHangar.Config();
      List<FLPVHangar.Bay> red = new ArrayList<>();
      List<FLPVHangar.Bay> blue = new ArrayList<>();
      List<FLPVHangar.Bay> pmc = new ArrayList<>();
   }
}
