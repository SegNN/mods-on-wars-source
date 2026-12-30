package com.flpv.server;

import com.flpv.data.Zone;
import com.flpv.data.ZoneType;
import com.flpv.industry.FLPVIndustry;
import com.flpv.ivf.IvfFleet;
import com.flpv.server.admin.FLPVActionLog;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVSmoke {
   public static final int STRIKE_SECONDS = 90;
   public static final int MAX_SECONDS = 604800;
   private static final SimpleCommandExceptionType BAD_TIME = new SimpleCommandExceptionType(
      Component.literal("Время: 30s, 10m, 2h, число секунд или 0 (пока не потушат).")
   );
   private static final SimpleCommandExceptionType NO_IVF = new SimpleCommandExceptionType(
      Component.literal("Дым рисует мод IVF (API 9): на сервере нет нужной версии IVF.")
   );
   public static final long STRIKE_GAP_MS = 30000L;
   private static final Map<String, Long> LAST_STRIKE = new ConcurrentHashMap<>();
   public static final int[] TIER_SECONDS = new int[]{90, 150, 240, 360, 600};
   public static final int MAX_COLUMNS = 3;
   public static final double COLUMN_MERGE = 12.0;
   public static final long HEAVY_GAP_MS = 8000L;
   private static final Map<String, List<FLPVSmoke.Column>> COLUMNS = new HashMap<>();
   private static final Map<String, Long> LAST_HEAVY = new HashMap<>();

   private FLPVSmoke() {
   }

   public static int parseSeconds(String var0) {
      if (var0 == null) {
         return -1;
      } else {
         String var1 = var0.trim().toLowerCase(Locale.ROOT);
         if (var1.equals("0") || var1.equals("навсегда") || var1.equals("forever") || var1.equals("inf")) {
            return 0;
         } else if (var1.isEmpty()) {
            return -1;
         } else {
            long var2 = switch (var1.charAt(var1.length() - 1)) {
               case 'h', 'ч' -> 3600L;
               case 'm', 'м' -> 60L;
               case 's', 'с' -> 1L;
               default -> 0L;
            };
            String var4 = var2 == 0L ? var1 : var1.substring(0, var1.length() - 1);
            if (var2 == 0L) {
               var2 = 1L;
            }

            try {
               long var5 = Long.parseLong(var4) * var2;
               return var5 > 0L && var5 <= 604800L ? (int)var5 : -1;
            } catch (NumberFormatException var7) {
               return -1;
            }
         }
      }
   }

   public static String describe(long var0) {
      if (var0 < 0L) {
         return "пока не потушат";
      } else if (var0 >= 3600L) {
         return var0 / 3600L + " ч " + var0 % 3600L / 60L + " мин";
      } else {
         return var0 >= 60L ? var0 / 60L + " мин " + var0 % 60L + " с" : var0 + " с";
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOW
   )
   public static void commands(RegisterCommandsEvent var0) {
      var0.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("fp").requires(var0x -> var0x.hasPermission(2)))
               .then(
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("smoke")
                                 .executes(var0x -> list((CommandSourceStack)var0x.getSource())))
                              .then(Commands.literal("list").executes(var0x -> list((CommandSourceStack)var0x.getSource()))))
                           .then(
                              ((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("off")
                                       .executes(var0x -> off((CommandSourceStack)var0x.getSource(), 16)))
                                    .then(Commands.literal("all").executes(var0x -> off((CommandSourceStack)var0x.getSource(), -1))))
                                 .then(
                                    Commands.argument("radius", IntegerArgumentType.integer(1, 10000))
                                       .executes(var0x -> off((CommandSourceStack)var0x.getSource(), IntegerArgumentType.getInteger(var0x, "radius")))
                                 )
                           ))
                        .then(Commands.literal("remove").then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(var0x -> {
                           int var1 = IntegerArgumentType.getInteger(var0x, "id");
                           if (!IvfFleet.stopFire(((CommandSourceStack)var0x.getSource()).getLevel(), var1)) {
                              ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Пожара #" + var1 + " нет."));
                              return 0;
                           } else {
                              ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6[Дым] §fПожар #" + var1 + " потушен."), true);
                              return 1;
                           }
                        }))))
                     .then(
                        Commands.argument("time", StringArgumentType.word())
                           .then(
                              ((RequiredArgumentBuilder)Commands.argument("power", IntegerArgumentType.integer(1, 4))
                                    .executes(var0x -> start(var0x, ((CommandSourceStack)var0x.getSource()).getPosition())))
                                 .then(Commands.argument("pos", Vec3Argument.vec3()).executes(var0x -> start(var0x, Vec3Argument.getVec3(var0x, "pos"))))
                           )
                     )
               )
         );
   }

   private static int start(CommandContext<CommandSourceStack> var0, Vec3 var1) throws CommandSyntaxException {
      int var2 = parseSeconds(StringArgumentType.getString(var0, "time"));
      if (var2 < 0) {
         throw BAD_TIME.create();
      } else {
         int var3 = IntegerArgumentType.getInteger(var0, "power");
         ServerLevel var4 = ((CommandSourceStack)var0.getSource()).getLevel();
         int var5 = IvfFleet.startFire(var4, var1.x, var1.y, var1.z, var3, var2, false);
         if (var5 < 0) {
            if (IvfFleet.fires(var4) == null) {
               throw NO_IVF.create();
            } else {
               ((CommandSourceStack)var0.getSource())
                  .sendFailure(Component.literal("Слишком много пожаров в этом мире (до 64): потушите лишние — /fp smoke off."));
               return 0;
            }
         } else {
            String var6 = String.format(Locale.ROOT, "%.0f %.0f %.0f", var1.x, var1.y, var1.z);
            ((CommandSourceStack)var0.getSource())
               .sendSuccess(
                  () -> Component.literal("§6[Дым] §fПожар #" + var5 + ", сила " + var3 + ", " + var6 + ", " + describe(var2 == 0 ? -1L : var2) + "."), true
               );
            FLPVActionLog.log(
               ((CommandSourceStack)var0.getSource()).getTextName(),
               "",
               "Дым скважины",
               "#" + var5 + " сила " + var3 + " " + var6 + " " + describe(var2 == 0 ? -1L : var2)
            );
            return var5;
         }
      }
   }

   private static int list(CommandSourceStack var0) throws CommandSyntaxException {
      List<double[]> var1 = IvfFleet.fires(var0.getLevel());
      if (var1 == null) {
         throw NO_IVF.create();
      } else if (var1.isEmpty()) {
         var0.sendSuccess(() -> Component.literal("§6[Дым] §7Пожаров нет. §f/fp smoke <время> <сила 1-4> [x y z]§7 — зажечь."), false);
         return 0;
      } else {
         Vec3 var2 = var0.getPosition();
         StringBuilder var3 = new StringBuilder("§6[Дым] §fПожары (" + var1.size() + "):");

         for (double[] var5 : var1) {
            double var6 = Math.hypot(var5[1] - var2.x, var5[3] - var2.z);
            var3.append(
               String.format(
                  Locale.ROOT,
                  "\n§7#%d §f%s сила %d§7 · %.0f %.0f %.0f · %.0f м · %s",
                  (int)var5[0],
                  var5[5] > 0.0 ? "§8удар§f" : "",
                  (int)var5[4],
                  var5[1],
                  var5[2],
                  var5[3],
                  var6,
                  describe((long)var5[6])
               )
            );
         }

         var0.sendSuccess(() -> Component.literal(var3.toString()), false);
         return var1.size();
      }
   }

   private static int off(CommandSourceStack var0, int var1) throws CommandSyntaxException {
      Vec3 var2 = var0.getPosition();
      int var3 = IvfFleet.stopFiresNear(var0.getLevel(), var2.x, var2.z, var1);
      if (var3 < 0) {
         throw NO_IVF.create();
      } else {
         var0.sendSuccess(() -> Component.literal("§6[Дым] §fПотушено: " + var3 + (var1 < 0 ? " (все)." : " в радиусе " + var1 + " м.")), true);
         return var3;
      }
   }

   public static void strike(ServerLevel var0, Vec3 var1, Zone var2) {
      if (var0 != null && var1 != null && var2 != null && (var2.type == ZoneType.FACTORY || var2.type == ZoneType.OIL)) {
         int var3 = tierOf(FLPVIndustry.hpPercent(var2.id));
         if (var3 > 0) {
            heavy(var0, var1, var2, var3);
         } else {
            long var4 = System.currentTimeMillis();
            Long var6 = LAST_STRIKE.get(var2.id);
            if (var6 == null || var4 - var6 >= 30000L) {
               LAST_STRIKE.put(var2.id, var4);
               IvfFleet.startFire(var0, var1.x, var1.y, var1.z, 1, 90, true);
            }
         }
      }
   }

   public static int tierOf(int var0) {
      if (var0 >= 90) {
         return 0;
      } else if (var0 >= 60) {
         return 1;
      } else if (var0 >= 30) {
         return 2;
      } else {
         return var0 > 0 ? 3 : 4;
      }
   }

   private static synchronized void heavy(ServerLevel var0, Vec3 var1, Zone var2, int var3) {
      long var4 = System.currentTimeMillis();
      Long var6 = LAST_HEAVY.get(var2.id);
      if (var6 == null || var4 - var6 >= 8000L) {
         List<FLPVSmoke.Column> var7 = COLUMNS.computeIfAbsent(var2.id, var0x -> new ArrayList<>());
         var7.removeIf(var2x -> var2x.untilMs < var4);
         FLPVSmoke.Column var8 = null;

         for (FLPVSmoke.Column var10 : var7) {
            if (Math.hypot(var10.x - var1.x, var10.z - var1.z) <= 12.0) {
               var8 = var10;
               break;
            }
         }

         FLPVSmoke.Column var13 = var8;
         if (var8 != null) {
            if (var8.tier >= var3 && var8.untilMs - var4 > 20000L) {
               return;
            }
         } else if (var7.size() >= 3) {
            FLPVSmoke.Column var14 = null;

            for (FLPVSmoke.Column var12 : var7) {
               if (var14 == null || var12.tier < var14.tier) {
                  var14 = var12;
               }
            }

            if (var14 == null || var14.tier >= var3) {
               return;
            }

            var13 = var14;
         }

         int var15 = TIER_SECONDS[Math.max(0, Math.min(TIER_SECONDS.length - 1, var3))];
         int var16 = IvfFleet.startFire(var0, var1.x, groundY(var0, var1), var1.z, var3, var15, false);
         if (var16 >= 0) {
            if (var13 != null) {
               IvfFleet.stopFire(var0, var13.id);
               var7.remove(var13);
            }

            var7.add(new FLPVSmoke.Column(var16, var1.x, var1.z, var3, var4 + var15 * 1000L));
            LAST_HEAVY.put(var2.id, var4);
         }
      }
   }

   private static double groundY(ServerLevel var0, Vec3 var1) {
      try {
         MutableBlockPos var2 = new MutableBlockPos(Math.floor(var1.x), Math.floor(var1.y), Math.floor(var1.z));
         int var3 = var0.getMinBuildHeight();
         int var4 = 0;

         while (var4 < 24 && var2.getY() > var3) {
            if (!var0.getBlockState(var2).canBeReplaced()) {
               return var2.getY() + 1.0;
            }

            var4++;
            var2.move(0, -1, 0);
         }
      } catch (RuntimeException var5) {
      }

      return var1.y;
   }

   public static synchronized void clearGapForTests() {
      LAST_HEAVY.clear();
      LAST_STRIKE.clear();
   }

   public static synchronized void resetForTests() {
      COLUMNS.clear();
      LAST_HEAVY.clear();
      LAST_STRIKE.clear();
   }

   private static final class Column {
      final int id;
      final double x;
      final double z;
      final int tier;
      final long untilMs;

      Column(int var1, double var2, double var4, int var6, long var7) {
         this.id = var1;
         this.x = var2;
         this.z = var4;
         this.tier = var6;
         this.untilMs = var7;
      }
   }
}
