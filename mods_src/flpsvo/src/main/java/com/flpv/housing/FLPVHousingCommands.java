package com.flpv.housing;

import com.flpv.entity.FLPVDummyEntity;
import com.flpv.server.interaction.FLPVDummyManager;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVHousingCommands {
   private static final Map<UUID, int[]> CORNERS = new HashMap<>();

   private FLPVHousingCommands() {
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void onCommands(RegisterCommandsEvent var0) {
      LiteralArgumentBuilder var1 = Commands.literal("housing");
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("npc").executes(var0x -> spawn((CommandSourceStack)var0x.getSource(), "")))
            .then(
               Commands.argument("name", StringArgumentType.greedyString())
                  .executes(var0x -> spawn((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
            )
      );
      var1.then(
         ((LiteralArgumentBuilder)Commands.literal("remove").executes(var0x -> remove((CommandSourceStack)var0x.getSource(), false)))
            .then(Commands.literal("all").executes(var0x -> remove((CommandSourceStack)var0x.getSource(), true)))
      );
      var1.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("area")
                        .then(
                           Commands.literal("add")
                              .then(
                                 Commands.argument("args", StringArgumentType.greedyString())
                                    .executes(var0x -> areaAdd((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "args")))
                              )
                        ))
                     .then(
                        Commands.literal("remove")
                           .then(
                              Commands.argument("name", StringArgumentType.greedyString())
                                 .executes(var0x -> areaRemove((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
                           )
                     ))
                  .then(Commands.literal("list").executes(var0x -> areaList((CommandSourceStack)var0x.getSource()))))
               .then(
                  Commands.literal("create")
                     .then(
                        Commands.argument("args", StringArgumentType.greedyString())
                           .executes(var0x -> areaCreate((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "args")))
                     )
               ))
            .then(
               Commands.literal("side")
                  .then(
                     Commands.argument("args", StringArgumentType.greedyString())
                        .executes(var0x -> areaSide((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "args")))
                  )
            )
      );
      var1.then(Commands.literal("pos1").executes(var0x -> pos((CommandSourceStack)var0x.getSource(), 0)));
      var1.then(Commands.literal("pos2").executes(var0x -> pos((CommandSourceStack)var0x.getSource(), 1)));
      var1.then(
         ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("plot")
                     .then(Commands.literal("add").executes(var0x -> plot((CommandSourceStack)var0x.getSource(), true))))
                  .then(Commands.literal("remove").executes(var0x -> plot((CommandSourceStack)var0x.getSource(), false))))
               .then(Commands.literal("list").executes(var0x -> plotList((CommandSourceStack)var0x.getSource()))))
            .then(
               Commands.literal("clear")
                  .then(
                     Commands.argument("name", StringArgumentType.greedyString())
                        .executes(var0x -> plotClear((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "name")))
                  )
            )
      );
      var1.then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource())));
      var1.then(Commands.literal("info").executes(var0x -> info((CommandSourceStack)var0x.getSource())));
      var1.then(
         Commands.literal("evict")
            .then(
               Commands.argument("player", StringArgumentType.greedyString())
                  .executes(var0x -> evict((CommandSourceStack)var0x.getSource(), StringArgumentType.getString(var0x, "player")))
            )
      );
      var1.then(
         Commands.literal("extend")
            .then(
               Commands.argument("player", StringArgumentType.word())
                  .then(
                     Commands.argument("days", IntegerArgumentType.integer(1, 365))
                        .executes(
                           var0x -> extend(
                              (CommandSourceStack)var0x.getSource(),
                              StringArgumentType.getString(var0x, "player"),
                              IntegerArgumentType.getInteger(var0x, "days")
                           )
                        )
                  )
            )
      );
      var1.then(
         Commands.literal("price")
            .then(
               ((RequiredArgumentBuilder)Commands.argument("dollars", IntegerArgumentType.integer(0, 10000000))
                     .executes(var0x -> price((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "dollars"), -1)))
                  .then(
                     Commands.argument("days", IntegerArgumentType.integer(1, 60))
                        .executes(
                           var0x -> price(
                              (CommandSourceStack)var0x.getSource(),
                              IntegerArgumentType.getInteger(var0x, "dollars"),
                              IntegerArgumentType.getInteger(var0x, "days")
                           )
                        )
                  )
            )
      );
      var1.then(Commands.literal("reload").executes(var0x -> {
         FLPVHousingConfig.reload();
         return ok((CommandSourceStack)var0x.getSource(), "config/flpv/housing.json перечитан.");
      }));
      var0.getDispatcher().register((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2))).then(var1));
   }

   private static int fail(CommandSourceStack var0, String var1) {
      var0.sendFailure(Component.literal("§c[Жильё] " + var1));
      return 0;
   }

   private static int ok(CommandSourceStack var0, String var1) {
      var0.sendSuccess(() -> Component.literal("§a[Жильё] " + var1), true);
      return 1;
   }

   private static int spawn(CommandSourceStack var0, String var1) {
      String var2 = var1 == null ? "" : var1.trim();
      String var3 = "none";
      String var4 = var2.contains(" ") ? var2.substring(0, var2.indexOf(32)) : var2;
      String var5 = var4.toLowerCase(Locale.ROOT);
      if (var5.equals("red") || var5.equals("blue") || var5.equals("any")) {
         var3 = var5.equals("any") ? "none" : var5;
         var2 = var2.substring(var4.length()).trim();
      }

      return var2.length() > 24 ? fail(var0, "Имя длиннее 24 знаков.") : FLPVDummyManager.spawnHousing(var0, var2, var3);
   }

   public static List<FLPVDummyEntity> all(MinecraftServer var0) {
      ArrayList var1 = new ArrayList();

      for (ServerLevel var3 : var0.getAllLevels()) {
         for (Entity var5 : var3.getAllEntities()) {
            if (var5 instanceof FLPVDummyEntity var6 && var6.npcRole() == 12 && var6.isAlive()) {
               var1.add(var6);
            }
         }
      }

      return var1;
   }

   private static int remove(CommandSourceStack var0, boolean var1) {
      List<FLPVDummyEntity> var2 = all(var0.getServer());
      ArrayList<FLPVDummyEntity> var3 = new ArrayList<>();
      if (var1) {
         var3.addAll(var2);
      } else {
         if (!var0.isPlayer()) {
            return fail(var0, "Только игроком: убирается ближайший (8 блоков). Все: /fp housing remove all");
         }

         ServerPlayer var4 = var0.getPlayer();
         FLPVDummyEntity var5 = null;
         double var6 = 64.0;

         for (FLPVDummyEntity var9 : var2) {
            double var10 = var9.distanceToSqr(var4);
            if (var9.level() == var4.level() && var10 < var6) {
               var5 = var9;
               var6 = var10;
            }
         }

         if (var5 != null) {
            var3.add(var5);
         }
      }

      if (var3.isEmpty()) {
         return fail(var0, var1 ? "Управляющих нет." : "Рядом (8 блоков) нет управляющего.");
      } else {
         for (FLPVDummyEntity var13 : var3) {
            var13.discard();
         }

         return ok(var0, "Убрано управляющих: " + var3.size());
      }
   }

   private static int areaAdd(CommandSourceStack var0, String var1) {
      if (!var0.isPlayer()) {
         return fail(var0, "Только игроком: зона строится вокруг вашего чанка.");
      } else {
         String var2 = var1 == null ? "" : var1.trim();
         int var3 = var2.lastIndexOf(32);
         if (var3 <= 0) {
            return fail(var0, "Формат: /fp housing area add <имя> <радиус в чанках>");
         } else {
            String var4 = "any";
            String var5 = var2.substring(var3 + 1).trim().toLowerCase(Locale.ROOT);
            if (sideOf(var5) != null) {
               var4 = sideOf(var5);
               var2 = var2.substring(0, var3).trim();
               var3 = var2.lastIndexOf(32);
               if (var3 <= 0) {
                  return fail(var0, "Формат: /fp housing area add <имя> <радиус> [red|blue|any]");
               }
            }

            String var6 = var2.substring(0, var3).trim();

            int var7;
            try {
               var7 = Integer.parseInt(var2.substring(var3 + 1).trim());
            } catch (NumberFormatException var14) {
               return fail(var0, "Радиус — число чанков (0-32).");
            }

            if (var7 >= 0 && var7 <= 32) {
               if (!var6.isEmpty() && var6.length() <= 32) {
                  ServerPlayer var8 = var0.getPlayer();
                  int var9 = var8.blockPosition().getX() >> 4;
                  int var10 = var8.blockPosition().getZ() >> 4;
                  FLPVHousingConfig.Data var11 = FLPVHousingConfig.get();
                  var11.areas.removeIf(var1x -> var1x.name.equalsIgnoreCase(var6));
                  FLPVHousingConfig.Area var12 = new FLPVHousingConfig.Area(
                     var6, FLPVHousing.dimOf(var8.level()), var9 - var7, var10 - var7, var9 + var7, var10 + var7
                  );
                  var12.side = var4;
                  var11.areas.add(var12);
                  FLPVHousingConfig.save();
                  int var13 = (2 * var7 + 1) * (2 * var7 + 1);
                  return ok(
                     var0,
                     "Жилая зона «"
                        + var6
                        + "» ("
                        + sideLabel(var4)
                        + "): чанки "
                        + (var9 - var7)
                        + ".."
                        + (var9 + var7)
                        + " × "
                        + (var10 - var7)
                        + ".."
                        + (var10 + var7)
                        + " ("
                        + var13
                        + " участков, блоки "
                        + (var9 - var7 << 4)
                        + ".."
                        + ((var9 + var7 << 4) + 15)
                        + ", "
                        + (var10 - var7 << 4)
                        + ".."
                        + ((var10 + var7 << 4) + 15)
                        + ")."
                  );
               } else {
                  return fail(var0, "Имя зоны от 1 до 32 знаков.");
               }
            } else {
               return fail(var0, "Радиус — от 0 до 32 чанков.");
            }
         }
      }
   }

   static String sideOf(String var0) {
      return switch (var0) {
         case "red", "красные", "рф", "россия" -> "red";
         case "blue", "синие", "нато", "коалиция" -> "blue";
         case "any", "все", "общая" -> "any";
         default -> null;
      };
   }

   static String sideLabel(String var0) {
      return switch (var0) {
         case "red" -> "§cRED§7";
         case "blue" -> "§9BLUE§7";
         default -> "общая";
      };
   }

   private static int pos(CommandSourceStack var0, int var1) {
      if (!var0.isPlayer()) {
         return fail(var0, "Только игроком.");
      } else {
         ServerPlayer var2 = var0.getPlayer();
         int var3 = var2.blockPosition().getX() >> 4;
         int var4 = var2.blockPosition().getZ() >> 4;
         int[] var5 = CORNERS.computeIfAbsent(var2.getUUID(), var0x -> new int[]{Integer.MIN_VALUE, 0, Integer.MIN_VALUE, 0});
         var5[var1 * 2] = var3;
         var5[var1 * 2 + 1] = var4;
         return ok(var0, "Угол " + (var1 + 1) + ": чанк " + var3 + " " + var4 + ".");
      }
   }

   private static int[] rect(ServerPlayer var0) {
      int[] var1 = CORNERS.get(var0.getUUID());
      if (var1 != null && var1[0] != Integer.MIN_VALUE && var1[2] != Integer.MIN_VALUE) {
         return new int[]{Math.min(var1[0], var1[2]), Math.min(var1[1], var1[3]), Math.max(var1[0], var1[2]), Math.max(var1[1], var1[3])};
      } else {
         int var2 = var0.blockPosition().getX() >> 4;
         int var3 = var0.blockPosition().getZ() >> 4;
         return new int[]{var2, var3, var2, var3};
      }
   }

   private static int areaCreate(CommandSourceStack var0, String var1) {
      if (!var0.isPlayer()) {
         return fail(var0, "Только игроком.");
      } else {
         ServerPlayer var2 = var0.getPlayer();
         int[] var3 = CORNERS.get(var2.getUUID());
         if (var3 != null && var3[0] != Integer.MIN_VALUE && var3[2] != Integer.MIN_VALUE) {
            String var4 = var1.trim();
            String var5 = "any";
            int var6 = var4.lastIndexOf(32);
            if (var6 > 0 && sideOf(var4.substring(var6 + 1).toLowerCase(Locale.ROOT)) != null) {
               var5 = sideOf(var4.substring(var6 + 1).toLowerCase(Locale.ROOT));
               var4 = var4.substring(0, var6).trim();
            }

            String var7 = var4;
            if (!var7.isEmpty() && var7.length() <= 32) {
               int[] var8 = rect(var2);
               if ((long)(var8[2] - var8[0] + 1) * (var8[3] - var8[1] + 1) > 4225L) {
                  return fail(var0, "Слишком большая зона (до 65×65 чанков).");
               } else {
                  FLPVHousingConfig.Data var9 = FLPVHousingConfig.get();
                  var9.areas.removeIf(var1x -> var1x.name.equalsIgnoreCase(var7));
                  FLPVHousingConfig.Area var10 = new FLPVHousingConfig.Area(var7, FLPVHousing.dimOf(var2.level()), var8[0], var8[1], var8[2], var8[3]);
                  var10.side = var5;
                  var9.areas.add(var10);
                  FLPVHousingConfig.save();
                  return ok(
                     var0,
                     "Жилая зона «"
                        + var7
                        + "» ("
                        + sideLabel(var5)
                        + "): чанки "
                        + var8[0]
                        + ".."
                        + var8[2]
                        + " × "
                        + var8[1]
                        + ".."
                        + var8[3]
                        + ". Участки под сдачу: /fp housing plot add (пока не отмечены, сдаётся вся зона)."
                  );
               }
            } else {
               return fail(var0, "Имя зоны от 1 до 32 знаков.");
            }
         } else {
            return fail(var0, "Сначала отметьте углы: /fp housing pos1 и pos2.");
         }
      }
   }

   private static int areaSide(CommandSourceStack var0, String var1) {
      String var2 = var1.trim();
      int var3 = var2.lastIndexOf(32);
      String var4 = var3 > 0 ? sideOf(var2.substring(var3 + 1).toLowerCase(Locale.ROOT)) : null;
      if (var4 == null) {
         return fail(var0, "Формат: /fp housing area side <имя> red|blue|any");
      } else {
         String var5 = var2.substring(0, var3).trim();

         for (FLPVHousingConfig.Area var7 : FLPVHousingConfig.get().areas) {
            if (var7.name.equalsIgnoreCase(var5)) {
               var7.side = var4;
               FLPVHousingConfig.save();
               return ok(var0, "Зона «" + var7.name + "» теперь " + sideLabel(var4) + ". Уже сданные квартиры живут до конца срока.");
            }
         }

         return fail(var0, "Зоны «" + var5 + "» нет.");
      }
   }

   private static int plot(CommandSourceStack var0, boolean var1) {
      if (!var0.isPlayer()) {
         return fail(var0, "Только игроком.");
      } else {
         ServerPlayer var2 = var0.getPlayer();
         String var3 = FLPVHousing.dimOf(var2.level());
         int[] var4 = rect(var2);
         int var5 = 0;
         int var6 = 0;

         for (int var7 = var4[0]; var7 <= var4[2]; var7++) {
            for (int var8 = var4[1]; var8 <= var4[3]; var8++) {
               FLPVHousingConfig.Area var9 = FLPVHousingConfig.areaAt(var3, var7, var8);
               if (var9 == null) {
                  var6++;
               } else if (var9.setPlot(var7, var8, var1)) {
                  var5++;
               }
            }
         }

         if (var5 > 0) {
            FLPVHousingConfig.save();
         }

         CORNERS.remove(var2.getUUID());
         String var10 = var6 > 0 ? " Вне жилых зон пропущено: " + var6 + "." : "";
         return var5 == 0
            ? fail(var0, (var1 ? "Новых участков нет." : "Снимать нечего.") + var10)
            : ok(
               var0,
               (var1 ? "Отмечено участков под сдачу: " : "Снято участков: ")
                  + var5
                  + " (чанки "
                  + var4[0]
                  + ".."
                  + var4[2]
                  + " × "
                  + var4[1]
                  + ".."
                  + var4[3]
                  + ")."
                  + var10
            );
      }
   }

   private static int plotList(CommandSourceStack var0) {
      List<FLPVHousingConfig.Area> var1 = FLPVHousingConfig.get().areas;
      if (var1.isEmpty()) {
         return fail(var0, "Жилых зон нет.");
      } else {
         for (FLPVHousingConfig.Area var3 : var1) {
            String var4 = var3.plots.isEmpty()
               ? "участки не отмечены, сдаётся вся зона (" + var3.plotCount() + ")"
               : var3.plots.size() + ": " + String.join("; ", var3.plots.subList(0, Math.min(40, var3.plots.size()))) + (var3.plots.size() > 40 ? " …" : "");
            var0.sendSuccess(() -> Component.literal("§e" + var3.name + " §7" + var4), false);
         }

         return var1.size();
      }
   }

   private static int plotClear(CommandSourceStack var0, String var1) {
      for (FLPVHousingConfig.Area var3 : FLPVHousingConfig.get().areas) {
         if (var3.name.equalsIgnoreCase(var1.trim())) {
            var3.plots.clear();
            var3.plotSet = null;
            FLPVHousingConfig.save();
            return ok(var0, "Участки зоны «" + var3.name + "» сброшены: сдаётся вся зона.");
         }
      }

      return fail(var0, "Зоны «" + var1 + "» нет.");
   }

   private static int areaRemove(CommandSourceStack var0, String var1) {
      FLPVHousingConfig.Data var2 = FLPVHousingConfig.get();
      boolean var3 = var2.areas.removeIf(var1x -> var1x.name.equalsIgnoreCase(var1.trim()));
      if (!var3) {
         return fail(var0, "Зоны «" + var1 + "» нет.");
      } else {
         FLPVHousingConfig.save();
         return ok(var0, "Зона «" + var1 + "» убрана. Сданные в ней квартиры живут до конца срока.");
      }
   }

   private static int areaList(CommandSourceStack var0) {
      List<FLPVHousingConfig.Area> var1 = FLPVHousingConfig.get().areas;
      if (var1.isEmpty()) {
         return fail(var0, "Жилых зон нет: /fp housing area add <имя> <радиус>");
      } else {
         for (FLPVHousingConfig.Area var3 : var1) {
            var0.sendSuccess(
               () -> Component.literal(
                  "§e"
                     + var3.name
                     + " §7"
                     + sideLabel(var3.sideKey())
                     + ", "
                     + var3.dim
                     + " чанки "
                     + var3.minCx
                     + ".."
                     + var3.maxCx
                     + " × "
                     + var3.minCz
                     + ".."
                     + var3.maxCz
                     + ", участков "
                     + (var3.plots.isEmpty() ? "все " + var3.plotCount() : var3.plots.size())
               ),
               false
            );
         }

         return var1.size();
      }
   }

   private static int list(CommandSourceStack var0) {
      List<FLPVHousing.Apt> var1 = FLPVHousing.all();
      if (var1.isEmpty()) {
         return fail(var0, "Квартир нет.");
      } else {
         for (FLPVHousing.Apt var3 : var1) {
            var0.sendSuccess(() -> Component.literal("§e" + FLPVHousing.describe(var3)), false);
         }

         return var1.size();
      }
   }

   private static int info(CommandSourceStack var0) {
      FLPVHousingConfig.Data var1 = FLPVHousingConfig.get();
      var0.sendSuccess(
         () -> Component.literal(
            "§6[Жильё] §f"
               + (var1.enabled ? "открыто" : "§cзакрыто")
               + "§f: "
               + var1.price
               + " $ за "
               + var1.days
               + " дн., вперёд до "
               + var1.maxPrepaidDays
               + " дн., после срока "
               + var1.graceHours
               + " ч на продление; доверенных до "
               + var1.maxTrusted
               + "; ломать здание: "
               + (var1.breakMapBlocks ? "да" : "нет")
               + "; товаров в магазине "
               + var1.shop.size()
         ),
         false
      );
      var0.sendSuccess(
         () -> Component.literal("§7Зон: " + var1.areas.size() + ", управляющих: " + all(var0.getServer()).size() + ", квартир: " + FLPVHousing.all().size()),
         false
      );
      if (var0.isPlayer()) {
         ServerPlayer var2 = var0.getPlayer();
         FLPVHousing.Apt var3 = FLPVHousing.at(var2.level(), var2.blockPosition());
         FLPVHousingConfig.Area var4 = FLPVHousingConfig.areaAt(
            FLPVHousing.dimOf(var2.level()), var2.blockPosition().getX() >> 4, var2.blockPosition().getZ() >> 4
         );
         String var5 = var3 != null
            ? "квартира " + FLPVHousing.describe(var3)
            : (var4 != null ? "жилая зона «" + var4.name + "», участок свободен" : "вне жилых зон");
         var0.sendSuccess(() -> Component.literal("§7Под вами: " + var5), false);
      }

      return 1;
   }

   private static FLPVHousing.Apt aptOfName(CommandSourceStack var0, String var1) {
      String var2 = var1 == null ? "" : var1.trim();

      for (FLPVHousing.Apt var4 : FLPVHousing.all()) {
         if (var4.ownerName.equalsIgnoreCase(var2)) {
            return var4;
         }
      }

      ServerPlayer var5 = var0.getServer().getPlayerList().getPlayerByName(var2);
      return var5 == null ? null : FLPVHousing.ofOwner(var5.getUUID());
   }

   private static int evict(CommandSourceStack var0, String var1) {
      FLPVHousing.Apt var2 = aptOfName(var0, var1);
      if (var2 == null) {
         return fail(var0, "У " + var1 + " нет квартиры.");
      } else {
         FLPVHousing.release(var0.getServer(), var2, "выселен оператором");
         return ok(var0, "Квартира " + var2.ownerName + " освобождена, поставленные блоки будут убраны.");
      }
   }

   private static int extend(CommandSourceStack var0, String var1, int var2) {
      FLPVHousing.Apt var3 = aptOfName(var0, var1);
      if (var3 == null) {
         return fail(var0, "У " + var1 + " нет квартиры.");
      } else {
         FLPVHousing.addDays(var3, var2);
         ServerPlayer var4 = var0.getServer().getPlayerList().getPlayer(UUID.fromString(var3.owner));
         if (var4 != null) {
            var4.sendSystemMessage(Component.literal("§6[Жильё] §fОператор продлил вашу аренду на " + var2 + " дн."));
         }

         return ok(var0, FLPVHousing.describe(var3));
      }
   }

   private static int price(CommandSourceStack var0, int var1, int var2) {
      FLPVHousingConfig.Data var3 = FLPVHousingConfig.get();
      var3.price = var1;
      if (var2 > 0) {
         var3.days = var2;
      }

      FLPVHousingConfig.save();
      return ok(var0, "Аренда: " + var3.price + " $ за " + var3.days + " дн.");
   }
}
