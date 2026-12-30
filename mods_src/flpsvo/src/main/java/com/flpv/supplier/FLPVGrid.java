package com.flpv.supplier;

import com.flpv.FLPV;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVSettings;
import com.flpv.data.FLPVTeam;
import com.flpv.server.FLPVServerData;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;

public final class FLPVGrid {
   public static final double DEFAULT_CELL = 1326.0;
   private static final int FILE_VERSION = 10;
   public static final double GROW_V7 = 1.7;
   private static final Map<String, FLPVTeam> OWNERS = new HashMap<>();
   private static boolean loaded;
   private static double cell = 1326.0;
   private static boolean exact;
   private static double migratedFrom;
   private static double[] override;

   private FLPVGrid() {
   }

   private static double[] bounds() {
      if (override != null) {
         return override;
      } else {
         FLPVSettings var0 = FLPVServerData.settings();
         return new double[]{
            Math.min(var0.minX(), var0.maxX()), Math.min(var0.minZ(), var0.maxZ()), Math.max(var0.minX(), var0.maxX()), Math.max(var0.minZ(), var0.maxZ())
         };
      }
   }

   public static void setBoundsForTests(double var0, double var2, double var4, double var6) {
      override = new double[]{var0, var2, var4, var6};
   }

   public static void clearForTests() {
      override = null;
      synchronized (FLPVGrid.class) {
         OWNERS.clear();
         cell = 1326.0;
         exact = false;
         loaded = true;
      }
   }

   public static synchronized double cellSize() {
      ensureLoaded();
      return cell;
   }

   public static synchronized boolean isFitted() {
      ensureLoaded();
      return !exact;
   }

   public static synchronized double cellWire() {
      ensureLoaded();
      return exact ? cell : -cell;
   }

   public static int fittedCount(double var0, double var2) {
      return Math.max(1, (int)Math.round(var0 / var2));
   }

   private static double side(double var0) {
      double var2 = cellSize();
      return exact ? var2 : var0 / fittedCount(var0, var2);
   }

   public static double cellWidth() {
      double[] var0 = bounds();
      return side(var0[2] - var0[0]);
   }

   public static double cellHeight() {
      double[] var0 = bounds();
      return side(var0[3] - var0[1]);
   }

   public static synchronized boolean setCellSize(double var0) {
      ensureLoaded();
      if (var0 >= 50.0 && var0 <= 5000.0) {
         cell = var0;
         exact = true;
         save();
         return true;
      } else {
         return false;
      }
   }

   public static synchronized void setCellAuto() {
      ensureLoaded();
      cell = 1326.0;
      exact = false;
      save();
   }

   public static double[] area() {
      return (double[])bounds().clone();
   }

   private static int squares(double var0) {
      return Math.max(1, (int)Math.ceil(var0 / side(var0) - 1.0E-9));
   }

   public static int columns() {
      double[] var0 = bounds();
      return squares(var0[2] - var0[0]);
   }

   public static int rows() {
      double[] var0 = bounds();
      return squares(var0[3] - var0[1]);
   }

   public static String columnName(int var0) {
      StringBuilder var1 = new StringBuilder();

      for (int var2 = var0 + 1; var2 > 0; var2 = (var2 - 1) / 26) {
         var1.insert(0, (char)(65 + (var2 - 1) % 26));
      }

      return var1.toString();
   }

   public static int[] parse(String var0) {
      if (var0 == null) {
         return null;
      } else {
         String var1 = var0.trim().toUpperCase(Locale.ROOT);
         int var2 = 0;

         while (var2 < var1.length() && var1.charAt(var2) >= 'A' && var1.charAt(var2) <= 'Z') {
            var2++;
         }

         if (var2 != 0 && var2 != var1.length() && var2 <= 3) {
            try {
               int var3 = Integer.parseInt(var1.substring(var2)) - 1;
               int var4 = 0;

               for (int var5 = 0; var5 < var2; var5++) {
                  var4 = var4 * 26 + var1.charAt(var5) - 'A' + 1;
               }

               return var3 >= 0 && var4 >= 1 ? new int[]{var4 - 1, var3} : null;
            } catch (NumberFormatException var6) {
               return null;
            }
         } else {
            return null;
         }
      }
   }

   public static boolean inside(double var0, double var2) {
      double[] var4 = bounds();
      return var0 >= var4[0] && var0 <= var4[2] && var2 >= var4[1] && var2 <= var4[3];
   }

   public static FLPVGrid.Cell cellAt(double var0, double var2) {
      double[] var4 = bounds();
      int var5 = columns();
      int var6 = rows();
      double var7 = side(var4[2] - var4[0]);
      double var9 = side(var4[3] - var4[1]);
      int var11 = Math.max(0, Math.min(var5 - 1, (int)Math.floor((var0 - var4[0]) / var7)));
      int var12 = Math.max(0, Math.min(var6 - 1, (int)Math.floor((var2 - var4[1]) / var9)));
      return new FLPVGrid.Cell(var11, var12);
   }

   public static double[] area(FLPVGrid.Cell var0) {
      double[] var1 = bounds();
      double var2 = side(var1[2] - var1[0]);
      double var4 = side(var1[3] - var1[1]);
      return new double[]{
         var1[0] + var0.col * var2, var1[1] + var0.row * var4, edge(var1[0], var1[2], var0.col + 1, var2), edge(var1[1], var1[3], var0.row + 1, var4)
      };
   }

   private static double edge(double var0, double var2, int var4, double var5) {
      double var7 = var0 + var4 * var5;
      return var7 >= var2 - 1.0E-6 ? var2 : var7;
   }

   private static Path file() {
      return FLPVJson.dir().resolve("grid.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVGrid.FileState var0 = FLPVJson.read(file(), FLPVGrid.FileState.class);
         if (var0 != null) {
            boolean var1 = var0.cell >= 50.0 && var0.cell <= 5000.0;
            double var2 = var0.version < 2
               ? 450.0
               : (
                  var1 && !(Math.abs(var0.cell - 400.0) < 0.5)
                     ? (
                        Math.abs(var0.cell - 800.0) < 0.5
                           ? 800.0
                           : (Math.abs(var0.cell - 1200.0) < 0.5 ? 1200.0 : (Math.abs(var0.cell - 600.0) < 0.5 ? 600.0 : 0.0))
                     )
                     : 400.0
               );
            boolean var4 = var0.version < 10;
            boolean var5 = var4 && var2 > 0.0;
            if (!var5 && var1 && var0.version >= 2) {
               cell = var0.cell;
               exact = var0.version < 6 || var0.exact;
            }

            HashMap var6 = new HashMap();
            if (var0.owners != null) {
               for (Entry var8 : var0.owners.entrySet()) {
                  FLPVTeam var9 = FLPVTeam.parse((String)var8.getValue());
                  if (var9.isPlayable() && parse((String)var8.getKey()) != null) {
                     var6.put(((String)var8.getKey()).toUpperCase(Locale.ROOT), var9);
                  }
               }
            }

            if (var5) {
               cell = 1326.0;
               exact = false;
               OWNERS.putAll(remap(var6, var2, cellWidth(), cellHeight()));
               migratedFrom = var2;
               FLPV.LOGGER
                  .info(
                     "The squares of the map are {} x {} blocks now (they were {}): {} owners became {}",
                     new Object[]{(int)cellWidth(), (int)cellHeight(), (int)var2, var6.size(), OWNERS.size()}
                  );
            } else if (var0.version >= 2 && var0.version < 7 && var1) {
               exact = var0.version < 6 || var0.exact;
               double var11 = var0.cell;
               cell = Math.min(5000.0, var11 * 1.7);
               OWNERS.putAll(remap(var6, var11, cellWidth(), cellHeight()));
               migratedFrom = var11;
               FLPV.LOGGER
                  .info(
                     "FPSVO: the squares of the map grew x{}: {} -> {} blocks, {} owners became {}",
                     new Object[]{1.7, (int)var11, (int)cell, var6.size(), OWNERS.size()}
                  );
            } else {
               OWNERS.putAll(var6);
            }

            if (var0.version < 8) {
               fillLocked(new int[]{0, 0}, new int[]{7, 3}, FLPVTeam.BLUE);
               fillLocked(new int[]{0, 4}, new int[]{7, 7}, FLPVTeam.RED);
               FLPV.LOGGER.info("FPSVO: start territories set: A1..H4 blue, A5..H8 red");
            }

            if (var0.version < 9) {
               OWNERS.clear();

               for (String var10 : new String[]{"F7", "G7", "G6"}) {
                  fillLocked(parse(var10), parse(var10), FLPVTeam.RED);
               }

               for (String var18 : new String[]{"A1", "B1", "C1"}) {
                  fillLocked(parse(var18), parse(var18), FLPVTeam.BLUE);
               }

               FLPV.LOGGER.info("FPSVO: start territories set: F7 G7 G6 red, A1 B1 C1 blue, the rest neutral");
            }

            if (var0.version < 10) {
               OWNERS.clear();
               startMapLocked();
               FLPV.LOGGER.info("FPSVO: start territories set: A1..H4 blue, A5..H8 red");
            }

            if (var4) {
               save();
            }
         }
      }
   }

   private static void startMapLocked() {
      fillLocked(new int[]{0, 0}, new int[]{7, 3}, FLPVTeam.BLUE);
      fillLocked(new int[]{0, 4}, new int[]{7, 7}, FLPVTeam.RED);
   }

   public static synchronized void resetToStartMap() {
      ensureLoaded();
      OWNERS.clear();
      startMapLocked();
      save();
   }

   private static int fillLocked(int[] var0, int[] var1, FLPVTeam var2) {
      int var3 = Math.max(0, Math.min(var0[0], var1[0]));
      int var4 = Math.min(columns() - 1, Math.max(var0[0], var1[0]));
      int var5 = Math.max(0, Math.min(var0[1], var1[1]));
      int var6 = Math.min(rows() - 1, Math.max(var0[1], var1[1]));
      int var7 = 0;

      for (int var8 = var5; var8 <= var6; var8++) {
         for (int var9 = var3; var9 <= var4; var9++) {
            String var10 = new FLPVGrid.Cell(var9, var8).code();
            if (var2 != null && var2.isPlayable()) {
               OWNERS.put(var10, var2);
            } else {
               OWNERS.remove(var10);
            }

            var7++;
         }
      }

      return var7;
   }

   public static synchronized int fill(int[] var0, int[] var1, FLPVTeam var2) {
      ensureLoaded();
      int var3 = fillLocked(var0, var1, var2);
      save();
      return var3;
   }

   public static FLPVGrid.Cell randomIn(String var0, String var1) {
      int[] var2 = parse(var0);
      int[] var3 = parse(var1);
      if (var2 != null && var3 != null) {
         int var4 = Math.max(0, Math.min(var2[0], var3[0]));
         int var5 = Math.min(columns() - 1, Math.max(var2[0], var3[0]));
         int var6 = Math.max(0, Math.min(var2[1], var3[1]));
         int var7 = Math.min(rows() - 1, Math.max(var2[1], var3[1]));
         if (var5 >= var4 && var7 >= var6) {
            ThreadLocalRandom var8 = ThreadLocalRandom.current();
            return new FLPVGrid.Cell(var4 + var8.nextInt(var5 - var4 + 1), var6 + var8.nextInt(var7 - var6 + 1));
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static Map<String, FLPVTeam> remap(Map<String, FLPVTeam> var0, double var1, double var3) {
      return remap(var0, var1, var3, var3);
   }

   public static Map<String, FLPVTeam> remap(Map<String, FLPVTeam> var0, double var1, double var3, double var5) {
      double[] var7 = bounds();
      HashMap<String, double[]> var8 = new HashMap<>();

      for (Entry var10 : var0.entrySet()) {
         int[] var11 = parse((String)var10.getKey());
         if (var11 != null) {
            double var12 = var7[0] + var11[0] * var1;
            double var14 = var7[1] + var11[1] * var1;
            double var16 = Math.min(var7[2], var12 + var1);
            double var18 = Math.min(var7[3], var14 + var1);
            if (!(var16 <= var12) && !(var18 <= var14)) {
               int var20 = (int)Math.floor((var12 - var7[0]) / var3);
               int var21 = (int)Math.floor((var16 - var7[0] - 1.0E-6) / var3);
               int var22 = (int)Math.floor((var14 - var7[1]) / var5);
               int var23 = (int)Math.floor((var18 - var7[1] - 1.0E-6) / var5);

               for (int var24 = var22; var24 <= var23; var24++) {
                  for (int var25 = var20; var25 <= var21; var25++) {
                     double var26 = var7[0] + var25 * var3;
                     double var28 = var7[1] + var24 * var5;
                     double var30 = Math.min(var16, edge(var7[0], var7[2], var25 + 1, var3)) - Math.max(var12, var26);
                     double var32 = Math.min(var18, edge(var7[1], var7[3], var24 + 1, var5)) - Math.max(var14, var28);
                     if (!(var30 <= 0.0) && !(var32 <= 0.0)) {
                        double[] var34 = var8.computeIfAbsent(columnName(var25) + (var24 + 1), var0x -> new double[2]);
                        var34[var10.getValue() == FLPVTeam.RED ? 0 : 1] += var30 * var32;
                     }
                  }
               }
            }
         }
      }

      HashMap<String, FLPVTeam> var35 = new HashMap<>();

      for (Entry<String, double[]> var37 : var8.entrySet()) {
         int[] var38 = parse(var37.getKey());
         double var13 = var7[0] + var38[0] * var3;
         double var15 = var7[1] + var38[1] * var5;
         double var17 = Math.max(0.0, edge(var7[0], var7[2], var38[0] + 1, var3) - var13) * Math.max(0.0, edge(var7[1], var7[3], var38[1] + 1, var5) - var15);
         if (!(var17 <= 0.0)) {
            double var19 = var37.getValue()[0];
            double var39 = var37.getValue()[1];
            if (var19 > var17 * 0.5 && var19 > var39) {
               var35.put(var37.getKey(), FLPVTeam.RED);
            } else if (var39 > var17 * 0.5 && var39 > var19) {
               var35.put(var37.getKey(), FLPVTeam.BLUE);
            }
         }
      }

      return var35;
   }

   public static synchronized double takeMigratedFrom() {
      ensureLoaded();
      double var0 = migratedFrom;
      migratedFrom = 0.0;
      return var0;
   }

   public static String codeAfterResize(String var0, double var1) {
      int[] var3 = parse(var0);
      if (var3 == null) {
         return null;
      } else {
         double[] var4 = bounds();
         double var5 = Math.min(var4[2], var4[0] + (var3[0] + 0.5) * var1);
         double var7 = Math.min(var4[3], var4[1] + (var3[1] + 0.5) * var1);
         return cellAt(var5, var7).code();
      }
   }

   private static synchronized void save() {
      FLPVGrid.FileState var0 = new FLPVGrid.FileState();
      var0.cell = cell;
      var0.exact = exact;
      var0.version = 10;

      for (Entry var2 : OWNERS.entrySet()) {
         var0.owners.put((String)var2.getKey(), ((FLPVTeam)var2.getValue()).configName());
      }

      FLPVJson.write(file(), var0, true);
   }

   public static synchronized int countOwned(FLPVTeam var0) {
      ensureLoaded();
      int var1 = 0;

      for (FLPVTeam var3 : OWNERS.values()) {
         if (var3 == var0) {
            var1++;
         }
      }

      return var1;
   }

   public static synchronized FLPVTeam ownerOf(FLPVGrid.Cell var0) {
      ensureLoaded();
      return OWNERS.getOrDefault(var0.code(), FLPVTeam.NONE);
   }

   public static FLPVTeam ownerAt(double var0, double var2) {
      return inside(var0, var2) ? ownerOf(cellAt(var0, var2)) : FLPVTeam.NONE;
   }

   public static synchronized void clearOwners() {
      ensureLoaded();
      OWNERS.clear();
      save();
   }

   public static synchronized void setOwner(FLPVGrid.Cell var0, FLPVTeam var1) {
      ensureLoaded();
      if (var1 != null && var1.isPlayable()) {
         OWNERS.put(var0.code(), var1);
      } else {
         OWNERS.remove(var0.code());
      }

      save();
   }

   public static List<FLPVGrid.Cell> neutralCells() {
      ArrayList var0 = new ArrayList();
      int var1 = columns();
      int var2 = rows();

      for (int var3 = 0; var3 < var2; var3++) {
         for (int var4 = 0; var4 < var1; var4++) {
            FLPVGrid.Cell var5 = new FLPVGrid.Cell(var4, var3);
            if (!ownerOf(var5).isPlayable()) {
               var0.add(var5);
            }
         }
      }

      return var0;
   }

   public static FLPVGrid.Cell randomNeutral() {
      List var0 = neutralCells();
      return var0.isEmpty() ? null : (FLPVGrid.Cell)var0.get(ThreadLocalRandom.current().nextInt(var0.size()));
   }

   public static void register(CommandDispatcher<CommandSourceStack> var0) {
      var0.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("grid")
                        .requires(var0x -> var0x.hasPermission(2)))
                     .then(
                        Commands.literal("info")
                           .executes(
                              var0x -> {
                                 double[] var1 = bounds();
                                 ((CommandSourceStack)var0x.getSource())
                                    .sendSuccess(
                                       () -> Component.literal(
                                          String.format(
                                             Locale.ROOT,
                                             "§6[Сетка] §fграницы X %.0f..%.0f, Z %.0f..%.0f; квадратов %d x %d, сторона квадрата %.0f x %.0f блоков (%s)",
                                             var1[0],
                                             var1[2],
                                             var1[1],
                                             var1[3],
                                             columns(),
                                             rows(),
                                             cellWidth(),
                                             cellHeight(),
                                             isFitted() ? "подогнано под карту" : "задано точно"
                                          )
                                       ),
                                       false
                                    );
                                 return 1;
                              }
                           )
                     ))
                  .then(Commands.literal("list").executes(var0x -> {
                     StringBuilder var1 = new StringBuilder("§6[Сетка] §fзанятые квадраты: ");
                     synchronized (FLPVGrid.class) {
                        ensureLoaded();
                        if (OWNERS.isEmpty()) {
                           var1.append("нет, все нейтральные");
                        }

                        OWNERS.forEach((var1x, var2) -> var1.append(var1x).append("=").append(var2.configName()).append(" "));
                     }

                     ((CommandSourceStack)var0x.getSource()).sendSuccess(() -> Component.literal(var1.toString()), false);
                     return 1;
                  })))
               .then(
                  Commands.literal("fill")
                     .then(
                        Commands.argument("from", StringArgumentType.word())
                           .then(
                              Commands.argument("to", StringArgumentType.word())
                                 .then(
                                    Commands.argument("owner", StringArgumentType.word())
                                       .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue", "neutral"}, var1))
                                       .executes(
                                          var0x -> {
                                             int[] var1 = parse(StringArgumentType.getString(var0x, "from"));
                                             int[] var2 = parse(StringArgumentType.getString(var0x, "to"));
                                             String var3 = StringArgumentType.getString(var0x, "owner");
                                             FLPVTeam var4 = var3.equalsIgnoreCase("neutral") ? FLPVTeam.NONE : FLPVTeam.parse(var3);
                                             if (var1 != null && var2 != null && (var3.equalsIgnoreCase("neutral") || var4.isPlayable())) {
                                                int var5 = fill(var1, var2, var4);
                                                ((CommandSourceStack)var0x.getSource())
                                                   .sendSuccess(
                                                      () -> Component.literal(
                                                         "§a[Сетка] " + var5 + " квадратов: " + (var4.isPlayable() ? var4.label() : "нейтральные")
                                                      ),
                                                      true
                                                   );
                                                return var5;
                                             } else {
                                                ((CommandSourceStack)var0x.getSource())
                                                   .sendFailure(Component.literal("Пример: /grid fill A1 H4 blue (владелец red, blue или neutral)"));
                                                return 0;
                                             }
                                          }
                                       )
                                 )
                           )
                     )
               ))
            .then(
               Commands.literal("set")
                  .then(
                     Commands.argument("cell", StringArgumentType.word())
                        .then(
                           Commands.argument("owner", StringArgumentType.word())
                              .suggests((var0x, var1) -> SharedSuggestionProvider.suggest(new String[]{"red", "blue", "neutral"}, var1))
                              .executes(
                                 var0x -> {
                                    int[] var1 = parse(StringArgumentType.getString(var0x, "cell"));
                                    if (var1 != null && var1[0] < columns() && var1[1] < rows()) {
                                       String var2 = StringArgumentType.getString(var0x, "owner");
                                       FLPVTeam var3 = var2.equalsIgnoreCase("neutral") ? FLPVTeam.NONE : FLPVTeam.parse(var2);
                                       if (!var2.equalsIgnoreCase("neutral") && !var3.isPlayable()) {
                                          ((CommandSourceStack)var0x.getSource()).sendFailure(Component.literal("Владелец: red, blue или neutral"));
                                          return 0;
                                       } else {
                                          FLPVGrid.Cell var4 = new FLPVGrid.Cell(var1[0], var1[1]);
                                          setOwner(var4, var3);
                                          ((CommandSourceStack)var0x.getSource())
                                             .sendSuccess(
                                                () -> Component.literal(
                                                   "§a[Сетка] Квадрат " + var4.code() + ": " + (var3.isPlayable() ? var3.label() : "нейтральный")
                                                ),
                                                true
                                             );
                                          return 1;
                                       }
                                    } else {
                                       ((CommandSourceStack)var0x.getSource())
                                          .sendFailure(
                                             Component.literal(
                                                "Нет такого квадрата. Пример: F5 (колонки A.." + columnName(columns() - 1) + ", строки 1.." + rows() + ")"
                                             )
                                          );
                                       return 0;
                                    }
                                 }
                              )
                        )
                  )
            )
      );
   }

   public record Cell(int col, int row) {
      public String code() {
         return FLPVGrid.columnName(this.col) + (this.row + 1);
      }
   }

   private static final class FileState {
      Map<String, String> owners = new HashMap<>();
      double cell;
      int version;
      boolean exact;
   }
}
