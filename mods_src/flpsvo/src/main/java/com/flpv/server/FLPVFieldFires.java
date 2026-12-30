package com.flpv.server;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.Zone;
import com.flpv.ivf.IvfFleet;
import com.flpv.supplier.FLPVGrid;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVFieldFires {
   private static final Random RANDOM = new Random();
   private static FLPVFieldFires.Config config;
   private static FLPVFieldFires.State state;
   private static List<double[]> searching;
   private static int triesLeft;

   private FLPVFieldFires() {
   }

   private static Path configFile() {
      return FLPVJson.dir().resolve("field_fires.json");
   }

   private static Path stateFile() {
      return FLPVJson.dir().resolve("field_fires_state.json");
   }

   public static synchronized FLPVFieldFires.Config config() {
      if (config == null) {
         FLPVFieldFires.Config var0 = FLPVJson.read(configFile(), FLPVFieldFires.Config.class);
         if (var0 == null) {
            var0 = new FLPVFieldFires.Config();
            FLPVJson.write(configFile(), var0, true);
         }

         config = var0;
      }

      return config;
   }

   private static synchronized FLPVFieldFires.State st() {
      if (state == null) {
         FLPVFieldFires.State var0 = FLPVJson.read(stateFile(), FLPVFieldFires.State.class);
         if (var0 == null) {
            var0 = new FLPVFieldFires.State();
         }

         if (var0.ids == null) {
            var0.ids = new ArrayList<>();
         }

         if (var0.places == null) {
            var0.places = new ArrayList<>();
         }

         state = var0;
      }

      return state;
   }

   private static void save() {
      FLPVJson.write(stateFile(), st(), true);
   }

   public static synchronized void setConfigForTests(FLPVFieldFires.Config var0) {
      config = var0 == null ? new FLPVFieldFires.Config() : var0;
      state = new FLPVFieldFires.State();
      searching = null;
   }

   public static boolean naturalGround(BlockState var0) {
      return var0.is(BlockTags.DIRT)
         || var0.is(BlockTags.SAND)
         || var0.is(BlockTags.TERRACOTTA)
         || var0.is(Blocks.GRAVEL)
         || var0.is(Blocks.SANDSTONE)
         || var0.is(Blocks.RED_SANDSTONE)
         || var0.is(Blocks.STONE)
         || var0.is(Blocks.CLAY)
         || var0.is(Blocks.SNOW_BLOCK)
         || var0.is(Blocks.DIRT_PATH);
   }

   public static boolean freeOfZones(String var0, double var1, double var3) {
      FLPVFieldFires.Config var5 = config();
      if (var5.skipOwnedSquares && FLPVGrid.inside(var1, var3) && FLPVGrid.ownerAt(var1, var3).isPlayable()) {
         return false;
      } else {
         double var6 = Math.max(0, var5.zoneMargin);

         for (Zone var9 : FLPVZones.all()) {
            if (var9 != null
               && var9.dimension != null
               && var9.dimension.equals(var0)
               && var1 >= var9.minX - var6
               && var1 <= var9.maxX + var6
               && var3 >= var9.minZ - var6
               && var3 <= var9.maxZ + var6) {
               return false;
            }
         }

         return true;
      }
   }

   public static int fieldHeight(ServerLevel var0, int var1, int var2) {
      FLPVFieldFires.Config var3 = config();

      for (byte var4 = -12; var4 <= 12; var4 += 24) {
         for (byte var5 = -12; var5 <= 12; var5 += 24) {
            if (var0.getChunkSource().getChunkNow(var1 + var4 >> 4, var2 + var5 >> 4) == null) {
               return Integer.MIN_VALUE;
            }
         }
      }

      int var9 = var0.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var1, var2) - 1;
      if (var9 >= var3.minY && var9 <= var3.maxY) {
         for (byte var10 = -12; var10 <= 12; var10 += 6) {
            for (byte var6 = -12; var6 <= 12; var6 += 6) {
               int var7 = var0.getHeight(Types.MOTION_BLOCKING_NO_LEAVES, var1 + var10, var2 + var6) - 1;
               if (Math.abs(var7 - var9) > 3) {
                  return Integer.MIN_VALUE;
               }

               BlockPos var8 = new BlockPos(var1 + var10, var7, var2 + var6);
               if (!var0.getFluidState(var8).isEmpty() || !naturalGround(var0.getBlockState(var8))) {
                  return Integer.MIN_VALUE;
               }
            }
         }

         return var9 + 1;
      } else {
         return Integer.MIN_VALUE;
      }
   }

   static double[] tryPlace(ServerLevel var0, List<double[]> var1) {
      FLPVFieldFires.Config var2 = config();
      double[] var3;
      if (var2.skipOwnedSquares) {
         List var4 = FLPVGrid.neutralCells();
         if (var4.isEmpty()) {
            return null;
         }

         var3 = FLPVGrid.area((FLPVGrid.Cell)var4.get(RANDOM.nextInt(var4.size())));
      } else {
         var3 = FLPVGrid.area();
      }

      double var17 = var3[2] - var3[0] - 32.0;
      double var6 = var3[3] - var3[1] - 32.0;
      if (!(var17 <= 0.0) && !(var6 <= 0.0)) {
         int var8 = (int)Math.floor(var3[0] + 16.0 + RANDOM.nextDouble() * var17);
         int var9 = (int)Math.floor(var3[1] + 16.0 + RANDOM.nextDouble() * var6);
         String var10 = var0.dimension().location().toString();
         if (!freeOfZones(var10, var8, var9)) {
            return null;
         } else {
            for (double[] var12 : var1) {
               double var13 = var12[0] - var8;
               double var15 = var12[2] - var9;
               if (var13 * var13 + var15 * var15 < (double)var2.minSpacing * var2.minSpacing) {
                  return null;
               }
            }

            int var18 = fieldHeight(var0, var8, var9);
            return var18 == Integer.MIN_VALUE ? null : new double[]{var8 + 0.5, var18, var9 + 0.5};
         }
      } else {
         return null;
      }
   }

   private static synchronized void startSearch() {
      searching = new ArrayList<>();
      triesLeft = Math.max(1, config().attempts);
   }

   private static synchronized int light(ServerLevel var0, List<double[]> var1, long var2) {
      FLPVFieldFires.Config var4 = config();
      FLPVFieldFires.State var5 = st();
      var5.ids.clear();
      var5.places.clear();
      int var6 = Math.max(60, var4.burnMinutes * 60);

      for (double[] var8 : var1) {
         int var9 = IvfFleet.startFire(var0, var8[0], var8[1], var8[2], Math.max(1, Math.min(4, var4.power)), var6, false);
         if (var9 >= 0) {
            var5.ids.add(var9);
            var5.places.add(var8);
         }
      }

      var5.burningUntilMs = var2 + var6 * 1000L;
      var5.nextMs = var5.burningUntilMs + Math.max(1, var4.cooldownMinutes) * 60000L;
      save();
      StringBuilder var10 = new StringBuilder();

      for (double[] var12 : var5.places) {
         var10.append(String.format(Locale.ROOT, " [%.0f %.0f %.0f]", var12[0], var12[1], var12[2]));
      }

      FLPV.LOGGER.info("Field fires: {} oil wells burn for {} min:{}", new Object[]{var5.ids.size(), var6 / 60, var10});
      return var5.ids.size();
   }

   public static synchronized int stop(ServerLevel var0) {
      FLPVFieldFires.State var1 = st();
      int var2 = 0;

      for (int var4 : var1.ids) {
         if (IvfFleet.stopFire(var0, var4)) {
            var2++;
         }
      }

      var1.ids.clear();
      var1.places.clear();
      var1.burningUntilMs = 0L;
      save();
      return var2;
   }

   @SubscribeEvent
   public static void onTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END) {
         MinecraftServer var1 = var0.getServer();
         if (var1 != null && !(var1 instanceof GameTestServer)) {
            try {
               tick(var1, System.currentTimeMillis());
            } catch (Throwable var6) {
               FLPV.LOGGER.warn("Field fires: {}", var6.toString());
               synchronized (FLPVFieldFires.class) {
                  searching = null;
                  st().nextMs = System.currentTimeMillis() + 300000L;
               }
            }
         }
      }
   }

   static synchronized void tick(MinecraftServer var0, long var1) {
      FLPVFieldFires.Config var3 = config();
      if (var3.enabled) {
         ServerLevel var4 = var0.overworld();
         if (var4 != null) {
            if (searching == null) {
               if (var0.getTickCount() % 20 != 0 || var1 < st().nextMs) {
                  return;
               }

               if (IvfFleet.fires(var4) == null) {
                  st().nextMs = var1 + 600000L;
                  return;
               }

               startSearch();
            }

            double[] var5 = tryPlace(var4, searching);
            if (var5 != null) {
               searching.add(var5);
            }

            if (--triesLeft <= 0 || searching.size() >= Math.max(1, var3.count)) {
               List var6 = searching;
               searching = null;
               if (var6.isEmpty()) {
                  FLPV.LOGGER.info("Field fires: no place in the fields found ({} tries), again in 5 min", var3.attempts);
                  st().nextMs = var1 + 300000L;
                  save();
               } else {
                  light(var4, var6, var1);
               }
            }
         }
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
                  ((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                       "oilfires"
                                    )
                                    .executes(var0x -> status((CommandSourceStack)var0x.getSource())))
                                 .then(Commands.literal("on").executes(var0x -> enable((CommandSourceStack)var0x.getSource(), true))))
                              .then(Commands.literal("off").executes(var0x -> enable((CommandSourceStack)var0x.getSource(), false))))
                           .then(
                              Commands.literal("now")
                                 .executes(
                                    var0x -> {
                                       synchronized (FLPVFieldFires.class) {
                                          stop(((CommandSourceStack)var0x.getSource()).getServer().overworld());
                                          st().nextMs = 0L;
                                          startSearch();
                                       }

                                       ((CommandSourceStack)var0x.getSource())
                                          .sendSuccess(
                                             () -> Component.literal(
                                                "§6[Нефть] §fИщу места в полях: пожары загорятся через несколько секунд (§e/fp oilfires§f)."
                                             ),
                                             true
                                          );
                                       return 1;
                                    }
                                 )
                           ))
                        .then(
                           Commands.literal("stop")
                              .executes(
                                 var0x -> {
                                    int var1 = stop(((CommandSourceStack)var0x.getSource()).getServer().overworld());
                                    ((CommandSourceStack)var0x.getSource())
                                       .sendSuccess(() -> Component.literal("§6[Нефть] §fПотушено: " + var1 + ". Следующие — по расписанию."), true);
                                    return var1;
                                 }
                              )
                        ))
                     .then(Commands.literal("count").then(Commands.argument("n", IntegerArgumentType.integer(1, 20)).executes(var0x -> {
                        synchronized (FLPVFieldFires.class) {
                           config().count = IntegerArgumentType.getInteger(var0x, "n");
                           FLPVJson.write(configFile(), config(), true);
                        }

                        ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal("§6[Нефть] §fПожаров за раз: " + config().count), true);
                        return 1;
                     })))
               )
         );
   }

   private static int enable(CommandSourceStack var0, boolean var1) {
      synchronized (FLPVFieldFires.class) {
         config().enabled = var1;
         FLPVJson.write(configFile(), config(), true);
         if (!var1) {
            searching = null;
            stop(var0.getServer().overworld());
         }
      }

      var0.sendSuccess(
         () -> Component.literal("§6[Нефть] §fГорящие скважины в полях " + (var1 ? "§aвключены" : "§cвыключены (текущие потушены)") + "§f."), true
      );
      return 1;
   }

   private static int status(CommandSourceStack var0) {
      FLPVFieldFires.Config var1 = config();
      FLPVFieldFires.State var2 = st();
      long var3 = System.currentTimeMillis();
      StringBuilder var5 = new StringBuilder(
         "§6[Нефть] §fГорящие скважины в полях: "
            + (var1.enabled ? "§aвкл" : "§cвыкл")
            + "§f, "
            + var1.count
            + " шт. на "
            + var1.burnMinutes
            + " мин, перерыв "
            + var1.cooldownMinutes
            + " мин, земля "
            + var1.minY
            + "-"
            + var1.maxY
            + "."
      );
      if (var2.burningUntilMs > var3 && !var2.places.isEmpty()) {
         var5.append("\n§fГорят ещё ").append((var2.burningUntilMs - var3 + 59999L) / 60000L).append(" мин:");

         for (double[] var7 : var2.places) {
            var5.append(String.format(Locale.ROOT, "\n§7  %.0f %.0f %.0f", var7[0], var7[1], var7[2]));
         }
      }

      if (var1.enabled) {
         var5.append("\n§fСледующие: ").append(var2.nextMs <= var3 ? "сейчас" : "через " + (var2.nextMs - var3 + 59999L) / 60000L + " мин").append(".");
      }

      var5.append("\n§7/fp oilfires now | stop | on | off | count <n>; настройки: config/flpv/field_fires.json");
      var0.sendSuccess(() -> Component.literal(var5.toString()), false);
      return 1;
   }

   public static final class Config {
      public int version = 1;
      public boolean enabled = true;
      public int count = 5;
      public int burnMinutes = 30;
      public int cooldownMinutes = 60;
      public int power = 4;
      public int minY = 52;
      public int maxY = 56;
      public int zoneMargin = 32;
      public int minSpacing = 200;
      public boolean skipOwnedSquares = true;
      public int attempts = 600;
   }

   static final class State {
      long nextMs;
      long burningUntilMs;
      List<Integer> ids = new ArrayList<>();
      List<double[]> places = new ArrayList<>();
   }
}
