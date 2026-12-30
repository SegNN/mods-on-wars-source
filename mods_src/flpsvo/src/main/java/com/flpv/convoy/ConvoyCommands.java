package com.flpv.convoy;

import com.flpv.ivf.IvfFleet;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class ConvoyCommands {
   private static final String P = "§6[Конвои] §f";

   private ConvoyCommands() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void register(RegisterCommandsEvent var0) {
      var0.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2))).then(root()));
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> side() {
      return Commands.argument("side", StringArgumentType.word()).suggests((var0, var1) -> SharedSuggestionProvider.suggest(List.of("usa", "isil"), var1));
   }

   private static RequiredArgumentBuilder<CommandSourceStack, String> name(String var0, boolean var1) {
      return Commands.argument(var0, StringArgumentType.string()).suggests((var1x, var2) -> {
         try {
            ConvoySide var3 = ConvoySide.byId(StringArgumentType.getString(var1x, "side"));
            ArrayList var4 = new ArrayList();
            if (var3 != null) {
               synchronized (FLPVConvoys.class) {
                  if (var1) {
                     for (FLPVConvoys.Spawn var12 : FLPVConvoys.side(var3).spawns) {
                        var4.add(quoted(var12.name));
                     }
                  } else {
                     for (FLPVConvoys.ConvoyClass var7 : FLPVConvoys.side(var3).classes) {
                        var4.add(quoted(var7.name));
                     }
                  }
               }
            }

            return SharedSuggestionProvider.suggest(var4, var2);
         } catch (Exception var10) {
            return var2.buildFuture();
         }
      });
   }

   private static String quoted(String var0) {
      return var0.matches("[A-Za-z0-9_.+-]+") ? var0 : "\"" + var0 + "\"";
   }

   private static LiteralArgumentBuilder<CommandSourceStack> root() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                          "convoy"
                                       )
                                       .executes(var0 -> list((CommandSourceStack)var0.getSource())))
                                    .then(Commands.literal("list").executes(var0 -> list((CommandSourceStack)var0.getSource()))))
                                 .then(Commands.literal("reload").executes(var0 -> reload((CommandSourceStack)var0.getSource()))))
                              .then(
                                 ((LiteralArgumentBuilder)Commands.literal("on").executes(var0 -> enable((CommandSourceStack)var0.getSource(), null, true)))
                                    .then(side().executes(var0 -> enable((CommandSourceStack)var0.getSource(), sideOf(var0), true)))
                              ))
                           .then(
                              ((LiteralArgumentBuilder)Commands.literal("off").executes(var0 -> enable((CommandSourceStack)var0.getSource(), null, false)))
                                 .then(side().executes(var0 -> enable((CommandSourceStack)var0.getSource(), sideOf(var0), false)))
                           ))
                        .then(
                           Commands.literal("interval")
                              .then(
                                 side()
                                    .then(
                                       Commands.argument("hours", DoubleArgumentType.doubleArg(0.05, 720.0))
                                          .executes(
                                             var0 -> interval((CommandSourceStack)var0.getSource(), sideOf(var0), DoubleArgumentType.getDouble(var0, "hours"))
                                          )
                                    )
                              )
                        ))
                     .then(
                        Commands.literal("start")
                           .then(
                              ((RequiredArgumentBuilder)side().executes(var0 -> start((CommandSourceStack)var0.getSource(), sideOf(var0), null)))
                                 .then(
                                    name("spawn", true)
                                       .executes(var0 -> start((CommandSourceStack)var0.getSource(), sideOf(var0), StringArgumentType.getString(var0, "spawn")))
                                 )
                           )
                     ))
                  .then(Commands.literal("stop").then(Commands.argument("id", StringArgumentType.word()).suggests((var0, var1) -> {
                     ArrayList var2 = new ArrayList<>(List.of("all", "usa", "isil"));

                     for (ConvoyRuntime.Active var6 : ConvoyRuntime.snapshot()) {
                        var2.add(var6.shortId());
                     }

                     return SharedSuggestionProvider.suggest(var2, var1);
                  }).executes(var0 -> stop((CommandSourceStack)var0.getSource(), StringArgumentType.getString(var0, "id"))))))
               .then(classTree()))
            .then(spawnTree()))
         .then(routeTree());
   }

   private static LiteralArgumentBuilder<CommandSourceStack> classTree() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                        "class"
                     )
                     .then(Commands.literal("list").then(side().executes(var0 -> classList((CommandSourceStack)var0.getSource(), sideOf(var0))))))
                  .then(
                     Commands.literal("add")
                        .then(
                           side()
                              .then(
                                 Commands.argument("name", StringArgumentType.string())
                                    .executes(
                                       var0 -> done(
                                          (CommandSourceStack)var0.getSource(),
                                          FLPVConvoys.addClass(sideOf(var0), StringArgumentType.getString(var0, "name")),
                                          "Класс создан: добавьте машины (/fp convoy class vehicle add|grab)."
                                       )
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("remove")
                     .then(
                        side()
                           .then(
                              name("name", false)
                                 .executes(
                                    var0 -> done(
                                       (CommandSourceStack)var0.getSource(),
                                       FLPVConvoys.removeClass(sideOf(var0), StringArgumentType.getString(var0, "name")),
                                       "Класс удалён."
                                    )
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("edit")
                  .then(
                     side()
                        .then(
                           ((RequiredArgumentBuilder)name("name", false)
                                 .then(
                                    Commands.literal("hp")
                                       .then(
                                          Commands.argument("value", DoubleArgumentType.doubleArg(1.0, 1000.0))
                                             .executes(
                                                var0 -> done(
                                                   (CommandSourceStack)var0.getSource(),
                                                   FLPVConvoys.setClassHp(
                                                      sideOf(var0), StringArgumentType.getString(var0, "name"), DoubleArgumentType.getDouble(var0, "value")
                                                   ),
                                                   "HP ботов класса изменён."
                                                )
                                             )
                                       )
                                 ))
                              .then(
                                 Commands.literal("crate")
                                    .then(
                                       Commands.argument("on", BoolArgumentType.bool())
                                          .executes(
                                             var0 -> done(
                                                (CommandSourceStack)var0.getSource(),
                                                FLPVConvoys.setClassCrate(
                                                   sideOf(var0), StringArgumentType.getString(var0, "name"), BoolArgumentType.getBool(var0, "on")
                                                ),
                                                "Ящик конвоя в классе: настройка изменена."
                                             )
                                          )
                                    )
                              )
                        )
                  )
            ))
         .then(
            ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("vehicle")
                     .then(
                        Commands.literal("add")
                           .then(
                              side()
                                 .then(
                                    name("class", false)
                                       .then(
                                          Commands.argument("slot", IntegerArgumentType.integer(1, 99))
                                             .then(
                                                Commands.argument("bots", IntegerArgumentType.integer(1, 8))
                                                   .then(
                                                      Commands.argument("model", StringArgumentType.greedyString())
                                                         .suggests((var0, var1) -> SharedSuggestionProvider.suggest(IvfFleet.modelIds(), var1))
                                                         .executes(var0 -> vehicleAdd(var0))
                                                   )
                                             )
                                       )
                                 )
                           )
                     ))
                  .then(
                     Commands.literal("grab")
                        .then(
                           side()
                              .then(
                                 name("class", false)
                                    .then(
                                       Commands.argument("slot", IntegerArgumentType.integer(1, 99))
                                          .then(Commands.argument("bots", IntegerArgumentType.integer(1, 8)).executes(var0 -> vehicleGrab(var0)))
                                    )
                              )
                        )
                  ))
               .then(
                  Commands.literal("remove")
                     .then(
                        side()
                           .then(
                              name("class", false)
                                 .then(
                                    Commands.argument("slot", IntegerArgumentType.integer(1, 99))
                                       .executes(
                                          var0 -> done(
                                             (CommandSourceStack)var0.getSource(),
                                             FLPVConvoys.removeVehicle(
                                                sideOf(var0), StringArgumentType.getString(var0, "class"), IntegerArgumentType.getInteger(var0, "slot")
                                             ),
                                             "Машина убрана из класса."
                                          )
                                       )
                                 )
                           )
                     )
               )
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> spawnTree() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                           "spawn"
                        )
                        .then(Commands.literal("list").then(side().executes(var0 -> spawnList((CommandSourceStack)var0.getSource(), sideOf(var0))))))
                     .then(Commands.literal("add").then(side().then(Commands.argument("name", StringArgumentType.string()).executes(var0 -> spawnAdd(var0))))))
                  .then(Commands.literal("remove").then(side().then(name("name", true).executes(var0 -> {
                     ConvoySide var1 = sideOf(var0);
                     String var2 = StringArgumentType.getString(var0, "name");
                     ConvoyRuntime.Active var3 = ConvoyRuntime.aliveOf(var1, var2);
                     if (var3 != null) {
                        ConvoyScheduler.stop(((CommandSourceStack)var0.getSource()).getServer(), var3.shortId(), var1);
                     }

                     return done((CommandSourceStack)var0.getSource(), FLPVConvoys.removeSpawn(var1, var2), "Точка спавна удалена.");
                  })))))
               .then(
                  Commands.literal("class")
                     .then(
                        side()
                           .then(
                              name("name", true)
                                 .then(
                                    Commands.argument("class", StringArgumentType.string())
                                       .suggests((var0, var1) -> SharedSuggestionProvider.suggest(List.of("auto"), var1))
                                       .executes(
                                          var0 -> done(
                                             (CommandSourceStack)var0.getSource(),
                                             FLPVConvoys.setSpawnClass(
                                                sideOf(var0), StringArgumentType.getString(var0, "name"), StringArgumentType.getString(var0, "class")
                                             ),
                                             "Класс точки изменён."
                                          )
                                       )
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("on")
                  .then(
                     side()
                        .then(
                           name("name", true)
                              .executes(
                                 var0 -> done(
                                    (CommandSourceStack)var0.getSource(),
                                    FLPVConvoys.setSpawnEnabled(sideOf(var0), StringArgumentType.getString(var0, "name"), true),
                                    "Точка включена."
                                 )
                              )
                        )
                  )
            ))
         .then(
            Commands.literal("off")
               .then(
                  side()
                     .then(
                        name("name", true)
                           .executes(
                              var0 -> done(
                                 (CommandSourceStack)var0.getSource(),
                                 FLPVConvoys.setSpawnEnabled(sideOf(var0), StringArgumentType.getString(var0, "name"), false),
                                 "Точка выключена."
                              )
                           )
                     )
               )
         );
   }

   private static LiteralArgumentBuilder<CommandSourceStack> routeTree() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("route")
               .then(Commands.literal("add").then(side().then(name("spawn", true).executes(var0 -> routeAdd(var0))))))
            .then(
               Commands.literal("clear")
                  .then(
                     side()
                        .then(
                           name("spawn", true)
                              .executes(
                                 var0 -> done(
                                    (CommandSourceStack)var0.getSource(),
                                    FLPVConvoys.routeClear(sideOf(var0), StringArgumentType.getString(var0, "spawn")),
                                    "Маршрут очищен."
                                 )
                              )
                        )
                  )
            ))
         .then(
            Commands.literal("show")
               .then(
                  side()
                     .then(
                        name("spawn", true)
                           .executes(var0 -> routeShow((CommandSourceStack)var0.getSource(), sideOf(var0), StringArgumentType.getString(var0, "spawn")))
                     )
               )
         );
   }

   private static ConvoySide sideOf(CommandContext<CommandSourceStack> var0) throws CommandSyntaxException {
      String var1 = StringArgumentType.getString(var0, "side");
      ConvoySide var2 = ConvoySide.byId(var1);
      if (var2 == null) {
         throw new SimpleCommandExceptionType(Component.literal("Сторона «" + var1 + "»: usa или isil.")).create();
      } else {
         return var2;
      }
   }

   private static int done(CommandSourceStack var0, String var1, String var2) {
      if (var1 != null) {
         var0.sendFailure(Component.literal("§c[Конвои] " + var1));
         return 0;
      } else {
         var0.sendSuccess(() -> Component.literal("§6[Конвои] §f" + var2), true);
         return 1;
      }
   }

   private static String minutes(long var0) {
      long var2 = Math.max(0L, var0) / 60000L;
      return var2 >= 60L ? var2 / 60L + " ч " + String.format(Locale.ROOT, "%02d", var2 % 60L) + " мин" : var2 + " мин";
   }

   private static ServerPlayer player(CommandSourceStack var0) {
      try {
         return var0.getPlayerOrException();
      } catch (CommandSyntaxException var2) {
         var0.sendFailure(Component.literal("§c[Конвои] Команду выполняет игрок: позиция берётся у него."));
         return null;
      }
   }

   private static int list(CommandSourceStack var0) {
      long var1 = System.currentTimeMillis();
      FLPVConvoys.Config var3 = FLPVConvoys.config();
      StringBuilder var4 = new StringBuilder("§6[Конвои] §f")
         .append("Конвои ")
         .append(var3.enabled ? "§aвключены" : "§cВЫКЛЮЧЕНЫ")
         .append("§f, на дороге: ")
         .append(ConvoyRuntime.snapshot().length)
         .append(". TTL ")
         .append(var3.ttlMinutes)
         .append(" мин, конвой появляется в мире ближе ")
         .append((int)ConvoyScheduler.materializeRadius(var0.getServer(), var3))
         .append(" м к игроку, исчезает из мира дальше ")
         .append((int)ConvoyScheduler.dematerializeRadius(var0.getServer(), var3))
         .append(" м (")
         .append(var3.dematerializeSeconds)
         .append(" с), в виртуале идёт ")
         .append(var3.virtualSpeed)
         .append(" м/с.");
      synchronized (FLPVConvoys.class) {
         for (ConvoySide var9 : ConvoySide.values()) {
            FLPVConvoys.Side var10 = FLPVConvoys.side(var9);
            var4.append("\n§e")
               .append(var9.title())
               .append("§f: ")
               .append(var10.enabled ? "вкл" : "§cвыкл§f")
               .append(", раз в ")
               .append(var10.intervalHours)
               .append(" ч, классов ")
               .append(var10.classes.size())
               .append(", точек ")
               .append(var10.spawns.size());

            for (FLPVConvoys.Spawn var12 : var10.spawns) {
               ConvoyRuntime.Active var13 = ConvoyRuntime.aliveOf(var9, var12.name);
               var4.append("\n  §7«")
                  .append(var12.name)
                  .append("»§f маршрут ")
                  .append(var12.route.size())
                  .append(" т., класс ")
                  .append(var12.className.isEmpty() ? "по кругу" : var12.className)
                  .append(": ");
               if (!var12.enabled) {
                  var4.append("§cвыкл");
               } else if (var13 != null) {
                  var4.append("§aидёт ").append(var13.shortId());
               } else {
                  var4.append("следующий через ").append(minutes(ConvoyScheduler.nextDueMs(var9, var12) - var1));
               }
            }
         }
      }

      for (ConvoyRuntime.Active var19 : ConvoyRuntime.snapshot()) {
         var4.append("\n§a")
            .append(var19.shortId())
            .append("§f ")
            .append(var19.side.title())
            .append(" «")
            .append(var19.className)
            .append("» с «")
            .append(var19.spawnName)
            .append("», ")
            .append((var0.getServer().getTickCount() - var19.bornTick) / 1200L)
            .append(" мин, ")
            .append(var19.virtual ? "§bв пути (виртуально)§f" : "в пути (в мире)")
            .append(var19.virt == null ? "" : ", пройдено " + (int)var19.virt.headS + " из " + (int)var19.virt.total + " м")
            .append(", машин ")
            .append(var19.vehiclesAlive)
            .append("/")
            .append(var19.vehicleTotal())
            .append(", ботов ")
            .append(var19.botsAlive)
            .append("/")
            .append(var19.botTotal())
            .append(
               var19.stalled ? " §c(стоит)" : (var19.drive != null && var19.drive.blockedTicks() > 0 ? " §6(у помехи: " + var19.drive.phaseName() + ")" : "")
            );
      }

      var4.append("\n§7/fp help convoy — все команды");
      var0.sendSuccess(() -> Component.literal(var4.toString()), false);
      return 1;
   }

   private static int reload(CommandSourceStack var0) {
      FLPVConvoys.load();
      ConvoyScheduler.clearFailures();
      var0.sendSuccess(
         () -> Component.literal("§6[Конвои] §fconvoys.json прочитан заново (конвои на дороге не тронуты, точки, выключенные сбоями, пробуются снова)."),
         true
      );
      return 1;
   }

   private static int enable(CommandSourceStack var0, ConvoySide var1, boolean var2) {
      if (var1 == null) {
         FLPVConvoys.setEnabled(var2);
         if (!var2) {
            ConvoyScheduler.stop(var0.getServer(), "all", null);
         }
      } else {
         FLPVConvoys.setSideEnabled(var1, var2);
         if (!var2) {
            ConvoyScheduler.stop(var0.getServer(), "all", var1);
         }
      }

      return done(var0, null, (var1 == null ? "Все конвои" : "Конвои стороны " + var1.title()) + (var2 ? " включены." : " выключены, идущие убраны."));
   }

   private static int interval(CommandSourceStack var0, ConvoySide var1, double var2) {
      return done(var0, FLPVConvoys.setInterval(var1, var2), "Конвой " + var1.title() + " раз в " + var2 + " ч (считается от последнего спавна каждой точки).");
   }

   private static int start(CommandSourceStack var0, ConvoySide var1, String var2) {
      ConvoyScheduler.Reply var3 = ConvoyScheduler.startNow(var0.getServer(), var1, var2);
      if (var3.ok()) {
         var0.sendSuccess(() -> Component.literal("§6[Конвои] §f" + var3.text()), true);
      } else {
         var0.sendFailure(Component.literal("§c[Конвои] " + var3.text()));
      }

      return var3.ok() ? 1 : 0;
   }

   private static int stop(CommandSourceStack var0, String var1) {
      ConvoySide var2 = ConvoySide.byId(var1);
      int var3 = var2 != null ? ConvoyScheduler.stop(var0.getServer(), "all", var2) : ConvoyScheduler.stop(var0.getServer(), var1, null);
      if (var3 == 0) {
         var0.sendFailure(Component.literal("§c[Конвои] Нет такого конвоя (/fp convoy list показывает id)."));
         return 0;
      } else {
         var0.sendSuccess(() -> Component.literal("§6[Конвои] §fУбрано конвоев: " + var3 + "."), true);
         return var3;
      }
   }

   private static int classList(CommandSourceStack var0, ConvoySide var1) {
      StringBuilder var2 = new StringBuilder("§6[Конвои] §f").append("Классы ").append(var1.title()).append(":");
      synchronized (FLPVConvoys.class) {
         List<FLPVConvoys.ConvoyClass> var4 = FLPVConvoys.side(var1).classes;
         if (var4.isEmpty()) {
            var2.append(" нет (/fp convoy class add ").append(var1.id()).append(" <имя>)");
         }

         for (FLPVConvoys.ConvoyClass var6 : var4) {
            var2.append("\n  ").append(FLPVConvoys.describe(var6));
         }
      }

      var0.sendSuccess(() -> Component.literal(var2.toString()), false);
      return 1;
   }

   private static int vehicleAdd(CommandContext<CommandSourceStack> var0) throws CommandSyntaxException {
      String var1 = StringArgumentType.getString(var0, "model").trim();
      return done(
         (CommandSourceStack)var0.getSource(),
         FLPVConvoys.addVehicle(
            sideOf(var0),
            StringArgumentType.getString(var0, "class"),
            var1,
            IntegerArgumentType.getInteger(var0, "slot"),
            IntegerArgumentType.getInteger(var0, "bots"),
            null,
            null,
            null
         ),
         "Машина «" + var1 + "» добавлена в класс."
      );
   }

   private static Entity vehicleOfOperator(ServerPlayer var0) {
      Entity var1 = IvfFleet.ridden(var0);
      if (var1 != null) {
         return var1;
      } else {
         Vec3 var2 = var0.getEyePosition().add(var0.getLookAngle().scale(4.0));
         return IvfFleet.nearest(var0.serverLevel(), var2, 5.0);
      }
   }

   private static int vehicleGrab(CommandContext<CommandSourceStack> var0) throws CommandSyntaxException {
      CommandSourceStack var1 = (CommandSourceStack)var0.getSource();
      ServerPlayer var2 = player(var1);
      if (var2 == null) {
         return 0;
      } else {
         Entity var3 = vehicleOfOperator(var2);
         if (var3 == null) {
            return done(var1, "Смотрите на машину IVF (или сядьте в неё): она в радиусе 8 блоков не найдена.", null);
         } else {
            String var4 = IvfFleet.modelId(var3);
            CompoundTag var5 = IvfFleet.save(var3);
            if (var5 != null) {
               var5.remove("IvfTrunk");
            }

            String var6 = var5 == null ? "" : var5.toString();
            String var7 = FLPVConvoys.addVehicle(
               sideOf(var0),
               StringArgumentType.getString(var0, "class"),
               var4,
               IntegerArgumentType.getInteger(var0, "slot"),
               IntegerArgumentType.getInteger(var0, "bots"),
               IvfFleet.paintId(var3),
               new ArrayList<>(IvfFleet.kitIds(var3)),
               var6
            );
            return done(var1, var7, "Машина «" + var4 + "» (цвет, комплекты и состояние сняты с неё) добавлена в класс.");
         }
      }
   }

   private static int spawnList(CommandSourceStack var0, ConvoySide var1) {
      StringBuilder var2 = new StringBuilder("§6[Конвои] §f").append("Точки спавна ").append(var1.title()).append(" (до ").append(4).append("):");
      long var3 = System.currentTimeMillis();
      synchronized (FLPVConvoys.class) {
         List<FLPVConvoys.Spawn> var6 = FLPVConvoys.side(var1).spawns;
         if (var6.isEmpty()) {
            var2.append(" нет (/fp convoy spawn add ").append(var1.id()).append(" <имя>)");
         }

         for (FLPVConvoys.Spawn var8 : var6) {
            var2.append(
               String.format(
                  Locale.ROOT,
                  "\n  «%s» %s %.0f %.0f %.0f, маршрут %d т., класс %s, ",
                  var8.name,
                  var8.dim,
                  var8.x,
                  var8.y,
                  var8.z,
                  var8.route.size(),
                  var8.className.isEmpty() ? "по кругу" : var8.className
               )
            );
            var2.append(
               !var8.enabled
                  ? "выкл"
                  : (ConvoyRuntime.aliveOf(var1, var8.name) != null ? "идёт" : "следующий через " + minutes(ConvoyScheduler.nextDueMs(var1, var8) - var3))
            );
         }
      }

      var0.sendSuccess(() -> Component.literal(var2.toString()), false);
      return 1;
   }

   private static int spawnAdd(CommandContext<CommandSourceStack> var0) throws CommandSyntaxException {
      CommandSourceStack var1 = (CommandSourceStack)var0.getSource();
      ServerPlayer var2 = player(var1);
      if (var2 == null) {
         return 0;
      } else {
         ConvoySide var3 = sideOf(var0);
         String var4 = FLPVConvoys.addSpawn(
            var3,
            StringArgumentType.getString(var0, "name"),
            var2.level().dimension().location().toString(),
            var2.getX(),
            var2.getY(),
            var2.getZ(),
            var2.getYRot()
         );
         return done(
            var1,
            var4,
            "Точка спавна поставлена здесь. Задайте маршрут: /fp convoy route add "
               + var3.id()
               + " <имя> (ставьте точки по пути). Первый конвой через "
               + FLPVConvoys.side(var3).intervalHours
               + " ч, раньше: /fp convoy start."
         );
      }
   }

   private static int routeAdd(CommandContext<CommandSourceStack> var0) throws CommandSyntaxException {
      CommandSourceStack var1 = (CommandSourceStack)var0.getSource();
      ServerPlayer var2 = player(var1);
      if (var2 == null) {
         return 0;
      } else {
         ConvoySide var3 = sideOf(var0);
         String var4 = StringArgumentType.getString(var0, "spawn");
         FLPVConvoys.Spawn var5 = FLPVConvoys.findSpawn(var3, var4);
         if (var5 != null && !var5.dim.equals(var2.level().dimension().location().toString())) {
            return done(var1, "Маршрут идёт в том же измерении, что и точка спавна (" + var5.dim + ").", null);
         } else {
            String var6 = FLPVConvoys.routeAdd(var3, var4, var2.getX(), var2.getY(), var2.getZ());
            int var7 = var5 == null ? 0 : var5.route.size();
            return done(var1, var6, "Точка маршрута №" + var7 + " поставлена здесь.");
         }
      }
   }

   private static int routeShow(CommandSourceStack var0, ConvoySide var1, String var2) {
      FLPVConvoys.Spawn var3 = FLPVConvoys.findSpawn(var1, var2);
      if (var3 == null) {
         var0.sendFailure(Component.literal("§c[Конвои] Нет точки «" + var2 + "»."));
         return 0;
      } else {
         StringBuilder var4 = new StringBuilder("§6[Конвои] §f")
            .append("Маршрут «")
            .append(var3.name)
            .append("»: старт ")
            .append(String.format(Locale.ROOT, "%.0f %.0f %.0f", var3.x, var3.y, var3.z));
         double var5 = 0.0;
         double var7 = var3.x;
         double var9 = var3.z;
         int var11 = 0;

         for (FLPVConvoys.Pt var13 : var3.route) {
            var5 += Math.sqrt((var13.x - var7) * (var13.x - var7) + (var13.z - var9) * (var13.z - var9));
            var7 = var13.x;
            var9 = var13.z;
            var4.append(String.format(Locale.ROOT, "\n  %d: %.0f %.0f %.0f", ++var11, var13.x, var13.y, var13.z));
         }

         var4.append(String.format(Locale.ROOT, "\n§7Длина по земле %.0f м.", var5));
         var0.sendSuccess(() -> Component.literal(var4.toString()), false);
         return 1;
      }
   }
}
