package com.flpv.pbr;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.entity.FLPVCrateEntity;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.knock.FLPVKnockState;
import com.flpv.lumber.LumberPieceEntity;
import com.flpv.pvd.PvdOwner;
import com.flpv.server.FLPVTeams;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.interaction.FLPVDummyManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.ClickEvent.Action;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVPbr {
   private static FLPVPbr.Config cfg;
   private static final Map<UUID, Long> LAST_TRIP = new HashMap<>();

   private FLPVPbr() {
   }

   private static Path file() {
      return FLPVJson.dir().resolve("pbr.json");
   }

   public static synchronized FLPVPbr.Config config() {
      if (cfg == null) {
         FLPVPbr.Config var0 = FLPVJson.read(file(), FLPVPbr.Config.class);
         cfg = var0 == null ? new FLPVPbr.Config() : var0;
         if (cfg.points == null) {
            cfg.points = new ArrayList<>();
         }

         if (var0 == null) {
            save();
         }
      }

      return cfg;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), config(), true);
   }

   private static int priceOf(FLPVPbr.Point var0) {
      return var0.price > 0 ? var0.price : Math.max(0, config().price);
   }

   public static void open(ServerPlayer var0, FLPVDummyEntity var1) {
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      FLPVTeam var3 = FLPVTeam.byId(var1.getFactionId());
      if (var2.isPlayable() && (!var3.isPlayable() || var3 == var2 || var0.hasPermissions(2))) {
         List var4 = var3.isPlayable() && var3 != var2 ? pointsOf(var3.configName()) : pointsFor(var0);
         if (var4.isEmpty()) {
            var0.sendSystemMessage(
               Component.literal(
                  "§e[ПБР] Точек переброски пока нет (оператор: /fp pbr point add "
                     + (PvdOwner.of(var0).startsWith("pmc:") ? "pmc" : var2.configName())
                     + " <название>)."
               )
            );
         } else {
            var0.sendSystemMessage(Component.literal("§6§l[ПБР] §fПункт быстрого расположения: куда перебросить? §7(нажмите на точку)"));

            for (FLPVPbr.Point var6 : (List<FLPVPbr.Point>)var4) {
               int var7 = priceOf(var6);
               MutableComponent var8 = Component.literal("  §a[➤] §f" + var6.name + " §7— §e" + var7 + " $")
                  .withStyle(
                     Style.EMPTY
                        .withClickEvent(new ClickEvent(Action.RUN_COMMAND, "/pbr go " + var6.id))
                        .withHoverEvent(
                           new HoverEvent(
                              net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                              Component.literal("Переброска на «" + var6.name + "» за " + var7 + " $")
                           )
                        )
                  );
               var0.sendSystemMessage(var8);
            }
         }
      } else {
         var0.sendSystemMessage(Component.literal("§c[ПБР] Это пункт быстрого расположения другой стороны."));
      }
   }

   public static synchronized List<FLPVPbr.Point> pointsOf(String var0) {
      ArrayList var1 = new ArrayList();

      for (FLPVPbr.Point var3 : config().points) {
         if (var0.equals(var3.side)) {
            var1.add(var3);
         }
      }

      return var1;
   }

   public static synchronized List<FLPVPbr.Point> all() {
      return new ArrayList<>(config().points);
   }

   public static List<FLPVPbr.Point> pointsFor(ServerPlayer var0) {
      List var1 = pointsOf(PvdOwner.of(var0));
      FLPVTeam var2 = FLPVTeams.teamOf(var0);
      return var1.isEmpty() && var2.isPlayable() ? pointsOf(var2.configName()) : var1;
   }

   static int go(ServerPlayer var0, int var1) {
      FLPVPbr.Config var2 = config();
      FLPVTeam var3 = FLPVTeams.teamOf(var0);
      FLPVPbr.Point var4 = null;

      for (FLPVPbr.Point var6 : pointsFor(var0)) {
         if (var6.id == var1) {
            var4 = var6;
         }
      }

      if (var4 != null && var3.isPlayable()) {
         boolean var12 = !var0.serverLevel()
            .getEntitiesOfClass(
               FLPVDummyEntity.class,
               var0.getBoundingBox().inflate(var2.npcReach),
               var2x -> var2x.isAlive()
                  && var2x.npcRole() == 13
                  && var2x.pmcAllows(var0)
                  && (FLPVTeam.byId(var2x.getFactionId()) == var3 || !FLPVTeam.byId(var2x.getFactionId()).isPlayable())
            )
            .isEmpty();
         if (!var12) {
            return fail(var0, "Переброска только у NPC ПБР своей стороны.");
         } else if (var0.isPassenger()) {
            return fail(var0, "Выйдите из техники.");
         } else if (FLPVCrateEntity.carriedBy(var0)
            || !var0.level().getEntitiesOfClass(LumberPieceEntity.class, var0.getBoundingBox().inflate(3.0), var1x -> var1x.getCarrierId() == var0.getId()).isEmpty()) {
            return fail(var0, "С грузом в руках не перебрасывают.");
         } else if (FLPVKnockState.isKnocked(var0.getUUID())) {
            return fail(var0, "Вы ранены.");
         } else if (var0.getLastHurtByMob() != null && var0.tickCount - var0.getLastHurtByMobTimestamp() < var2.combatSeconds * 20) {
            return fail(var0, "Вы в бою: подождите " + var2.combatSeconds + " с после ранения.");
         } else {
            long var13 = System.currentTimeMillis();
            Long var8 = LAST_TRIP.get(var0.getUUID());
            if (var8 != null && var13 - var8 < var2.cooldownSeconds * 1000L) {
               return fail(var0, "Следующая переброска через " + ((var2.cooldownSeconds * 1000L - (var13 - var8)) / 1000L + 1L) + " с.");
            } else {
               ServerLevel var9 = var0.server.getLevel(ResourceKey.create(Registries.DIMENSION, new ResourceLocation(var4.dim)));
               if (var9 == null) {
                  return fail(var0, "Точка недоступна.");
               } else {
                  int var10 = priceOf(var4);
                  FLPVUserDataManager.UserData var11 = FLPVUserDataManager.getUserData(var0.getUUID(), var0.getGameProfile().getName());
                  if (var11 != null && var11.dollars >= var10) {
                     var11.dollars -= var10;
                     FLPVUserDataManager.saveUserData(var0.getUUID(), var11);
                     FLPVUserDataManager.triggerSync(var0);
                     LAST_TRIP.put(var0.getUUID(), var13);
                     var0.teleportTo(var9, var4.x, var4.y, var4.z, var4.yaw, var0.getXRot());
                     var9.playSound(null, var4.x, var4.y, var4.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6F, 1.2F);
                     var0.sendSystemMessage(Component.literal("§a[ПБР] Переброска на «" + var4.name + "»: -" + var10 + " $."));
                     FLPVActionLog.log(var0.getGameProfile().getName(), "ПБР", "переброска", var4.name + " за " + var10 + " $");
                     return 1;
                  } else {
                     return fail(var0, "Не хватает денег: нужно " + var10 + " $.");
                  }
               }
            }
         }
      } else {
         return fail(var0, "Такой точки у вашей стороны нет.");
      }
   }

   private static int fail(ServerPlayer var0, String var1) {
      var0.sendSystemMessage(Component.literal("§c[ПБР] " + var1));
      return 0;
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onRegisterCommands(RegisterCommandsEvent var0) {
      register(var0.getDispatcher());
      LiteralArgumentBuilder var1 = (LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2));
      attach(var1);
      var0.getDispatcher().register(var1);
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)Commands.literal("pbr")
            .then(Commands.literal("go").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(var0x -> {
               ServerPlayer var1 = ((CommandSourceStack)var0x.getSource()).getPlayerOrException();
               return go(var1, IntegerArgumentType.getInteger(var0x, "id"));
            })))
      );
   }

   static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("pbr")
                           .requires(var0x -> var0x.hasPermission(2)))
                        .then(
                           Commands.literal("npc")
                              .then(
                                 ((RequiredArgumentBuilder)sideArg()
                                       .executes(
                                          var0x -> FLPVDummyManager.spawnPbr(
                                             (CommandSourceStack)var0x.getSource(), null, StringArgumentType.getString(var0x, "side")
                                          )
                                       ))
                                    .then(
                                       Commands.argument("name", StringArgumentType.greedyString())
                                          .executes(
                                             var0x -> FLPVDummyManager.spawnPbr(
                                                (CommandSourceStack)var0x.getSource(),
                                                StringArgumentType.getString(var0x, "name"),
                                                StringArgumentType.getString(var0x, "side")
                                             )
                                          )
                                    )
                              )
                        ))
                     .then(
                        ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("point")
                                 .then(
                                    Commands.literal("add")
                                       .then(
                                          sideArg()
                                             .then(
                                                Commands.argument("name", StringArgumentType.greedyString())
                                                   .executes(
                                                      var0x -> add(
                                                         (CommandSourceStack)var0x.getSource(),
                                                         StringArgumentType.getString(var0x, "side"),
                                                         StringArgumentType.getString(var0x, "name")
                                                      )
                                                   )
                                             )
                                       )
                                 ))
                              .then(
                                 Commands.literal("remove")
                                    .then(
                                       Commands.argument("id", IntegerArgumentType.integer(1))
                                          .executes(var0x -> remove((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "id")))
                                    )
                              ))
                           .then(
                              Commands.literal("price")
                                 .then(
                                    Commands.argument("id", IntegerArgumentType.integer(1))
                                       .then(
                                          Commands.argument("dollars", IntegerArgumentType.integer(0, 100000))
                                             .executes(
                                                var0x -> pointPrice(
                                                   (CommandSourceStack)var0x.getSource(),
                                                   IntegerArgumentType.getInteger(var0x, "id"),
                                                   IntegerArgumentType.getInteger(var0x, "dollars")
                                                )
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("price")
                        .then(
                           Commands.argument("dollars", IntegerArgumentType.integer(0, 100000))
                              .executes(
                                 var0x -> {
                                    synchronized (FLPVPbr.class) {
                                       config().price = IntegerArgumentType.getInteger(var0x, "dollars");
                                       save();
                                    }

                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(
                                          () -> Component.literal("§a[ПБР] Цена переброски: " + config().price + " $ (у точек со своей ценой — своя)."), true
                                       );
                                    return 1;
                                 }
                              )
                        )
                  ))
               .then(
                  Commands.literal("cooldown")
                     .then(
                        Commands.argument("seconds", IntegerArgumentType.integer(0, 3600))
                           .executes(
                              var0x -> {
                                 synchronized (FLPVPbr.class) {
                                    config().cooldownSeconds = IntegerArgumentType.getInteger(var0x, "seconds");
                                    save();
                                 }

                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(() -> Component.literal("§a[ПБР] Пауза между перебросками: " + config().cooldownSeconds + " с."), true);
                                 return 1;
                              }
                           )
                     )
               ))
            .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource())))
      );
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> sideArg() {
      return PvdOwner.argument();
   }

   private static int add(CommandSourceStack var0, String var1, String var2) {
      String var3 = PvdOwner.parse(var1);
      ServerPlayer var4 = var0.getPlayer();
      String var5 = var2 == null ? "" : var2.trim();
      if (var3 != null && var4 != null && !var5.isEmpty() && var5.length() <= 32) {
         FLPVPbr.Point var6 = new FLPVPbr.Point();
         synchronized (FLPVPbr.class) {
            FLPVPbr.Config var10001 = config();
            int var10 = var10001.nextId;
            var10001.nextId += 1;
            var6.id = var10;
            var6.side = var3;
            var6.name = var5;
            var6.dim = var4.level().dimension().location().toString();
            var6.x = var4.getX();
            var6.y = var4.getY();
            var6.z = var4.getZ();
            var6.yaw = var4.getYRot();
            config().points.add(var6);
            save();
         }

         var0.sendSuccess(
            () -> Component.literal(
               String.format(Locale.ROOT, "§a[ПБР] Точка #%d «%s» (%s): %.0f %.0f %.0f.", var6.id, var6.name, PvdOwner.label(var3), var6.x, var6.y, var6.z)
            ),
            true
         );
         return 1;
      } else {
         var0.sendFailure(Component.literal("Формат: /fp pbr point add <чья> <название до 32 знаков>, стоя на точке. Чья: " + PvdOwner.words()));
         return 0;
      }
   }

   private static int remove(CommandSourceStack var0, int var1) {
      boolean var2;
      synchronized (FLPVPbr.class) {
         var2 = config().points.removeIf(var1x -> var1x.id == var1);
         if (var2) {
            save();
         }
      }

      if (!var2) {
         var0.sendFailure(Component.literal("Нет точки #" + var1 + " (/fp pbr list)."));
         return 0;
      } else {
         var0.sendSuccess(() -> Component.literal("§a[ПБР] Точка #" + var1 + " удалена."), true);
         return 1;
      }
   }

   private static int pointPrice(CommandSourceStack var0, int var1, int var2) {
      synchronized (FLPVPbr.class) {
         for (FLPVPbr.Point var5 : config().points) {
            if (var5.id == var1) {
               var5.price = var2;
               save();
               var0.sendSuccess(() -> Component.literal("§a[ПБР] Точка #" + var1 + ": цена " + (var2 > 0 ? var2 + " $" : "общая") + "."), true);
               return 1;
            }
         }
      }

      var0.sendFailure(Component.literal("Нет точки #" + var1 + "."));
      return 0;
   }

   private static int list(CommandSourceStack var0) {
      StringBuilder var1 = new StringBuilder("§6[ПБР] Цена " + config().price + " $, пауза " + config().cooldownSeconds + " с. Точки:");
      synchronized (FLPVPbr.class) {
         for (FLPVPbr.Point var4 : config().points) {
            var1.append(
               String.format(
                  Locale.ROOT,
                  "\n §e#%d §f%s §7(%s) %.0f %.0f %.0f%s",
                  var4.id,
                  var4.name,
                  PvdOwner.label(var4.side),
                  var4.x,
                  var4.y,
                  var4.z,
                  var4.price > 0 ? ", " + var4.price + " $" : ""
               )
            );
         }
      }

      var0.sendSuccess(() -> Component.literal(var1.toString()), false);
      return 1;
   }

   public static final class Config {
      public int version = 1;
      public int price = 150;
      public int cooldownSeconds = 120;
      public int combatSeconds = 20;
      public double npcReach = 6.0;
      public int nextId = 1;
      public List<FLPVPbr.Point> points = new ArrayList<>();
   }

   public static final class Point {
      public int id;
      public String side = "";
      public String name = "";
      public String dim = "minecraft:overworld";
      public double x;
      public double y;
      public double z;
      public float yaw;
      public int price;
   }
}
