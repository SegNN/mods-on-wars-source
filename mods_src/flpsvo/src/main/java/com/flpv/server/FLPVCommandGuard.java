package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.group.FLPVGroupCommands;
import com.flpv.ivf.IvfFuelShop;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVSuspicion;
import com.flpv.ugon.FLPVUgonkaCommands;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVCommandGuard {
   public static final List<String> DEFAULT_ALLOWED = List.of(
      "report",
      "ticket",
      "pay",
      "paymat",
      "donatemat",
      "donatemoney",
      "myid",
      "podpis",
      "otchet",
      "reportbook",
      "unitfund",
      "orgfund",
      "hidesc",
      "showsc",
      "sc",
      "helper",
      "skills",
      "навыки",
      "заправка",
      "fuel",
      "zapravka",
      "changeteam",
      "me",
      "do",
      "try",
      "looc",
      "exitexam",
      "pbr",
      "pvd",
      "lumber",
      "rent",
      "marry",
      "ignore",
      "игнор",
      "kits",
      "bp",
      "бп",
      "battlepass",
      "батлпасс"
   );
   private static FLPVCommandGuard.Config config;
   private static final Set<String> ALLOWED = new LinkedHashSet<>();
   private static int restricted;
   private static boolean reflectionFailed;

   private FLPVCommandGuard() {
   }

   private static FLPVCommandGuard.Config cfg() {
      if (config == null) {
         FLPVCommandGuard.Config var0 = FLPVJson.read(FLPVJson.dir().resolve("command_guard.json"), FLPVCommandGuard.Config.class);
         if (var0 == null) {
            var0 = new FLPVCommandGuard.Config();
            var0.version = 14;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.allowedRoots == null) {
            var0.allowedRoots = new ArrayList<>(DEFAULT_ALLOWED);
         }

         if (var0.version < 2) {
            if (!var0.allowedRoots.contains("helper")) {
               var0.allowedRoots.add("helper");
            }

            var0.version = 2;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 3) {
            if (!var0.allowedRoots.contains("n")) {
               var0.allowedRoots.add("n");
            }

            var0.version = 3;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 4) {
            for (String var4 : new String[]{"skills", "навыки"}) {
               if (!var0.allowedRoots.contains(var4)) {
                  var0.allowedRoots.add(var4);
               }
            }

            var0.version = 4;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 5) {
            for (String var25 : IvfFuelShop.ROOTS) {
               if (!var0.allowedRoots.contains(var25)) {
                  var0.allowedRoots.add(var25);
               }
            }

            var0.version = 5;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 6) {
            for (String var26 : new String[]{"changeteam", "me", "do", "try"}) {
               if (!var0.allowedRoots.contains(var26)) {
                  var0.allowedRoots.add(var26);
               }
            }

            var0.version = 6;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 7) {
            if (!var0.allowedRoots.contains("looc")) {
               var0.allowedRoots.add("looc");
            }

            var0.allowedRoots.remove("n");
            var0.version = 7;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 8) {
            for (String var27 : FLPVUgonkaCommands.REPAINT_ROOTS) {
               if (!var0.allowedRoots.contains(var27)) {
                  var0.allowedRoots.add(var27);
               }
            }

            var0.version = 8;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 9) {
            for (String var28 : FLPVUgonkaCommands.REPAINT_ROOTS) {
               var0.allowedRoots.remove(var28);
            }

            var0.version = 9;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 10) {
            if (!var0.allowedRoots.contains("votevaip")) {
               var0.allowedRoots.add("votevaip");
            }

            var0.version = 10;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 11) {
            var0.allowedRoots.remove("votevaip");
            var0.version = 11;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 12) {
            if (!var0.allowedRoots.contains("exitexam")) {
               var0.allowedRoots.add("exitexam");
            }

            var0.version = 12;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 13) {
            if (!var0.allowedRoots.contains("pbr")) {
               var0.allowedRoots.add("pbr");
            }

            var0.version = 13;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 14) {
            if (!var0.allowedRoots.contains("pvd")) {
               var0.allowedRoots.add("pvd");
            }

            var0.version = 14;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 15) {
            if (!var0.allowedRoots.contains("lumber")) {
               var0.allowedRoots.add("lumber");
            }

            var0.version = 15;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 16) {
            if (!var0.allowedRoots.contains("rent")) {
               var0.allowedRoots.add("rent");
            }

            var0.version = 16;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 17) {
            if (!var0.allowedRoots.contains("marry")) {
               var0.allowedRoots.add("marry");
            }

            var0.version = 17;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 18) {
            for (String var29 : new String[]{"ignore", "игнор"}) {
               if (!var0.allowedRoots.contains(var29)) {
                  var0.allowedRoots.add(var29);
               }
            }

            var0.version = 18;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 19) {
            for (String var17 : FLPVGroupCommands.ROOTS) {
               if (!var0.allowedRoots.contains(var17)) {
                  var0.allowedRoots.add(var17);
               }
            }

            var0.version = 19;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 20) {
            if (!var0.allowedRoots.contains("kits")) {
               var0.allowedRoots.add("kits");
            }

            var0.version = 20;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         if (var0.version < 21) {
            for (String var30 : FLPVBroadcast.PASS_COMMANDS) {
               if (!var0.allowedRoots.contains(var30)) {
                  var0.allowedRoots.add(var30);
               }
            }

            var0.version = 21;
            FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), var0, true);
         }

         config = var0;
         load();
      }

      return config;
   }

   private static void load() {
      ALLOWED.clear();

      for (String var1 : config.allowedRoots) {
         if (var1 != null && !var1.isBlank()) {
            ALLOWED.add(var1.trim().toLowerCase(Locale.ROOT));
         }
      }
   }

   private static void save() {
      config.allowedRoots = new ArrayList<>(ALLOWED);
      FLPVJson.write(FLPVJson.dir().resolve("command_guard.json"), config, true);
   }

   public static synchronized void resetForTests() {
      config = new FLPVCommandGuard.Config();
      config.version = 5;
      load();
   }

   public static synchronized boolean allowed(String var0) {
      cfg();
      return var0 != null && ALLOWED.contains(var0.toLowerCase(Locale.ROOT));
   }

   public static synchronized boolean enabled() {
      return cfg().enabled;
   }

   public static synchronized List<String> allowedList() {
      cfg();
      return new ArrayList<>(ALLOWED);
   }

   public static int restrictedCount() {
      return restricted;
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void register(RegisterCommandsEvent var0) {
      restrict(var0.getDispatcher());
   }

   public static int restrict(CommandDispatcher<CommandSourceStack> var0) {
      int var1 = 0;

      try {
         Field var2 = CommandNode.class.getDeclaredField("requirement");
         var2.setAccessible(true);

         for (CommandNode var4 : var0.getRoot().getChildren()) {
            Predicate var5 = var4.getRequirement();
            if (!(var5 instanceof FLPVCommandGuard.Guarded)) {
               var2.set(var4, new FLPVCommandGuard.Guarded(var4.getName(), var5));
               if (!allowed(var4.getName())) {
                  var1++;
               }
            }
         }
      } catch (RuntimeException | ReflectiveOperationException var6) {
         reflectionFailed = true;
         FLPV.LOGGER.error("Command guard: the command tree could not be restricted (the commands stay visible, the execution check still works)", var6);
      }

      restricted = var1;
      if (!reflectionFailed) {
         FLPV.LOGGER.info("Command guard: {} root commands are closed to players without operator rights, {} are allowed", var1, ALLOWED.size());
      }

      return var1;
   }

   public static boolean treeRestricted() {
      return !reflectionFailed;
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onCommand(CommandEvent var0) {
      CommandSourceStack var1 = (CommandSourceStack)var0.getParseResults().getContext().getSource();
      if (var1.getEntity() instanceof ServerPlayer var2) {
         if (enabled() && !var1.hasPermission(2)) {
            List var5 = var0.getParseResults().getContext().getNodes();
            String var4 = var5.isEmpty() ? firstWord(var0.getParseResults().getReader().getString()) : ((ParsedCommandNode)var5.get(0)).getNode().getName();
            if (!allowed(var4) && !FLPVMedia.allowsRoot(var1, var4)) {
               var0.setCanceled(true);
               var2.sendSystemMessage(Component.literal("§cНеизвестная или недоступная команда."));
               FLPVActionLog.log(var2.getGameProfile().getName(), "-", "команда без прав", "/" + var0.getParseResults().getReader().getString());
               FLPVSuspicion.report(var2, "команды", "команда без прав", "/" + var0.getParseResults().getReader().getString());
            }
         }
      }
   }

   private static String firstWord(String var0) {
      String var1 = var0 == null ? "" : var0.trim();
      if (var1.startsWith("/")) {
         var1 = var1.substring(1);
      }

      int var2 = var1.indexOf(32);
      return var2 < 0 ? var1 : var1.substring(0, var2);
   }

   public static void attach(LiteralArgumentBuilder<CommandSourceStack> var0) {
      var0.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("guard")
                        .executes(
                           var0x -> {
                              ((CommandSourceStack)var0x.getSource())
                                 .sendSuccess(
                                    () -> Component.literal(
                                       "§6[Защита команд] §f"
                                          + (enabled() ? "включена" : "ВЫКЛЮЧЕНА")
                                          + ". Закрыто для игроков без опки: "
                                          + restricted
                                          + " корневых команд. Разрешено: §a"
                                          + String.join(", ", allowedList())
                                          + (
                                             treeRestricted()
                                                ? ""
                                                : "\n§cДерево команд закрыть не удалось: действует только проверка при выполнении (см. журнал сервера)."
                                          )
                                    ),
                                    false
                                 );
                              return 1;
                           }
                        ))
                     .then(
                        Commands.literal("allow")
                           .then(
                              Commands.argument("root", StringArgumentType.word())
                                 .executes(var0x -> change((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "root"), true))
                           )
                     ))
                  .then(
                     Commands.literal("deny")
                        .then(
                           Commands.argument("root", StringArgumentType.word())
                              .executes(var0x -> change((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "root"), false))
                        )
                  ))
               .then(Commands.literal("on").executes(var0x -> toggle((CommandSourceStack)var0x.getSource(), true))))
            .then(Commands.literal("off").executes(var0x -> toggle((CommandSourceStack)var0x.getSource(), false)))
      );
   }

   private static synchronized int change(CommandSourceStack var0, String var1, boolean var2) {
      cfg();
      String var3 = var1.toLowerCase(Locale.ROOT);
      boolean var4 = var2 ? ALLOWED.add(var3) : ALLOWED.remove(var3);
      if (var4) {
         save();
      }

      var0.sendSuccess(
         () -> Component.literal(
            "§a[Защита команд] /" + var3 + (var2 ? " разрешена всем игрокам." : " закрыта для игроков без опки.") + (var4 ? "" : " (уже так и было)")
         ),
         true
      );
      return 1;
   }

   private static synchronized int toggle(CommandSourceStack var0, boolean var1) {
      cfg().enabled = var1;
      save();
      var0.sendSuccess(() -> Component.literal(var1 ? "§a[Защита команд] Включена." : "§c[Защита команд] ВЫКЛЮЧЕНА: игроки снова видят все команды."), true);
      return 1;
   }

   public static final class Config {
      public int version = 0;
      public boolean enabled = true;
      public List<String> allowedRoots = new ArrayList<>(FLPVCommandGuard.DEFAULT_ALLOWED);
   }

   private static final class Guarded implements Predicate<CommandSourceStack> {
      private final String root;
      private final Predicate<CommandSourceStack> before;

      Guarded(String var1, Predicate<CommandSourceStack> var2) {
         this.root = var1;
         this.before = var2;
      }

      public boolean test(CommandSourceStack var1) {
         return this.before.test(var1)
            && (!FLPVCommandGuard.enabled() || FLPVCommandGuard.allowed(this.root) || var1.hasPermission(2) || FLPVMedia.allowsRoot(var1, this.root));
      }
   }
}
