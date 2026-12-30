package com.flpv.diag;

import com.google.gson.Gson;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

final class DiagMoney {
   static final String[] CURRENCY = new String[]{"$", "троф", "FP"};
   private static final int HOURS = 336;
   private static final int PLAYER_HOURS = 30;
   private static final int MAX_SOURCES = 400;
   private static final int MAX_PLAYER_ROWS = 40000;
   private DiagMoney.State state = new DiagMoney.State();
   private final Map<String, long[]> seen = new ConcurrentHashMap<>();
   private boolean dirty;
   private long trimmed;
   private static final StackWalker WALK = StackWalker.getInstance();
   private static final Gson GSON = new Gson();

   private static long hour() {
      return System.currentTimeMillis() / 3600000L;
   }

   synchronized DiagMoney view() {
      DiagMoney var1 = new DiagMoney();
      DiagMoney.State var2 = var1.state;
      this.state.sources.forEach((var1x, var2x) -> {
         TreeMap var3 = new TreeMap();
         var2x.forEach((var1xx, var2xx) -> var3.put(var1xx, var2xx.copy()));
         var2.sources.put(var1x, var3);
      });
      this.state.players.forEach((var1x, var2x) -> {
         HashMap var3 = new HashMap(var2x.size() * 2);
         var2x.forEach((var1xx, var2xx) -> var3.put(var1xx, var2xx.copy()));
         var2.players.put(var1x, var3);
      });
      this.state.pairs.forEach((var1x, var2x) -> {
         HashMap var3 = new HashMap(var2x.size() * 2);
         var2x.forEach((var1xx, var2xx) -> var3.put(var1xx, (long[])var2xx.clone()));
         var2.pairs.put(var1x, var3);
      });
      var2.totals.putAll(this.state.totals);
      return var1;
   }

   void seed(String var1, long var2, long var4, long var6) {
      this.seen.putIfAbsent(var1, new long[]{var2, var4, var6});
   }

   void observe(String var1, long var2, long var4, long var6) {
      long[] var8 = new long[]{var2, var4, var6};
      long[] var9 = this.seen.get(var1);
      if (var9 == null || var9[0] != var2 || var9[1] != var4 || var9[2] != var6) {
         this.seen.put(var1, var8);
         if (var9 != null) {
            this.book(var1, caller(), hour(), var8[0] - var9[0], var8[1] - var9[1], var8[2] - var9[2]);
         }
      }
   }

   synchronized void book(String var1, String var2, long var3, long... var5) {
      TreeMap<Long, DiagMoney.Sum> var6 = this.state.sources.get(var2);
      if (var6 == null) {
         if (this.state.sources.size() >= 400) {
            var2 = "прочее";
         }

         var6 = this.state.sources.computeIfAbsent(var2, var0 -> new TreeMap<>());
      }

      DiagMoney.Sum var7 = var6.computeIfAbsent(var3, var0 -> new DiagMoney.Sum());
      Map<String, DiagMoney.Sum> var8 = this.state.players.computeIfAbsent(var3, var0 -> new HashMap<>());
      DiagMoney.Sum var9 = null;
      if (var8.size() < 3999) {
         var9 = var8.computeIfAbsent(var1 + "\t" + var2, var0 -> new DiagMoney.Sum());
      }

      for (int var10 = 0; var10 < 3; var10++) {
         if (var5[var10] != 0L) {
            var7.add(var10, var5[var10]);
            if (var9 != null) {
               var9.add(var10, var5[var10]);
            }
         }
      }

      this.dirty = true;
      this.trim(var3);
   }

   synchronized void kill(String var1, String var2) {
      long var3 = System.currentTimeMillis() / 86400000L;
      Map<String, long[]> var5 = this.state.pairs.computeIfAbsent(var3, var0 -> new HashMap<>());
      long[] var6 = var5.get(var1 + "\t" + var2);
      if (var6 == null) {
         if (var5.size() > 6000) {
            return;
         }

         var5.put(var1 + "\t" + var2, var6 = new long[2]);
      }

      var6[0]++;
      var6[1] = System.currentTimeMillis() / 60000L;

      while (this.state.pairs.size() > 3) {
         this.state.pairs.pollFirstEntry();
      }

      this.dirty = true;
   }

   synchronized void total(long... var1) {
      this.state.totals.put(hour(), var1);

      while (this.state.totals.size() > 336) {
         this.state.totals.pollFirstEntry();
      }

      this.dirty = true;
   }

   private void trim(long var1) {
      while (!this.state.players.isEmpty() && this.state.players.firstKey() < var1 - 30L) {
         this.state.players.pollFirstEntry();
      }

      if (var1 != this.trimmed) {
         this.trimmed = var1;

         for (TreeMap<Long, DiagMoney.Sum> var4 : this.state.sources.values()) {
            while (!var4.isEmpty() && var4.firstKey() < var1 - 336L) {
               var4.pollFirstEntry();
            }
         }

         this.state.sources.values().removeIf(AbstractMap::isEmpty);
      }
   }

   static String caller() {
      return WALK.walk(
         var0 -> var0.filter(var0x -> !passes(var0x.getClassName(), var0x.getMethodName()))
            .findFirst()
            .map(var0x -> name(var0x.getClassName(), var0x.getMethodName()))
            .orElse("?")
      );
   }

   private static boolean passes(String var0, String var1) {
      if (!var0.startsWith("java.") && !var0.startsWith("jdk.")) {
         String var2 = var0.substring(var0.lastIndexOf(46) + 1);
         int var3 = var2.indexOf(36);
         if (var3 > 0) {
            var2 = var2.substring(0, var3);
         }
         return switch (var2) {
            case "DiagMoney", "FLPVDiag", "FLPVMaterials" -> true;
            case "FLPVUserDataManager" -> !var1.contains("Grant")
               && !var1.contains("refreshCoins")
               && !var1.contains("persistAfterSync")
               && !var1.contains("wipe");
            case "FLPVBank" -> var1.equals("observe");
            default -> false;
         };
      } else {
         return true;
      }
   }

   static String name(String var0, String var1) {
      String var2 = var0.startsWith("com.flpv.") ? var0.substring(9) : var0;
      if (var1.startsWith("lambda$")) {
         int var3 = var1.indexOf(36, 7);
         var1 = var3 > 0 ? var1.substring(7, var3) : var1.substring(7);
      }

      return var2.replaceAll("\\$\\d+", "") + "." + var1;
   }

   synchronized void load(Path var1) {
      if (Files.exists(var1)) {
         try (BufferedReader var2 = Files.newBufferedReader(var1, StandardCharsets.UTF_8)) {
            DiagMoney.State var3 = (DiagMoney.State)GSON.fromJson(var2, DiagMoney.State.class);
            if (var3 != null && var3.sources != null && var3.players != null && var3.pairs != null && var3.totals != null) {
               this.state = var3;
            }
         } catch (Exception var7) {
            DiagFaults.note("money.json", var7);
         }
      }
   }

   void save(Path var1) {
      synchronized (this) {
         if (!this.dirty) {
            return;
         }

         this.dirty = false;
      }

      try {
         String var2 = GSON.toJson(this.view().state);
         Files.createDirectories(var1.getParent());
         Path var3 = var1.resolveSibling(var1.getFileName() + ".tmp");
         Files.writeString(var3, var2, StandardCharsets.UTF_8);
         Files.move(var3, var1, StandardCopyOption.REPLACE_EXISTING);
      } catch (Exception var4) {
         DiagFaults.note("money.json", var4);
      }
   }

   private static String num(long var0) {
      return String.format(Locale.ROOT, "%,d", var0).replace(',', ' ');
   }

   synchronized List<String> outliers(int var1) {
      ArrayList<Object[]> var2 = new ArrayList<>();

      for (int var3 = 0; var3 < 2; var3++) {
         HashMap<String, List<Object[]>> var4 = new HashMap<>();

         for (Entry<Long, Map<String, DiagMoney.Sum>> var6 : this.state.players.entrySet()) {
            for (Entry<String, DiagMoney.Sum> var8 : var6.getValue().entrySet()) {
               long var9 = var8.getValue().v[var3 * 2];
               if (var9 > 0L) {
                  int var11 = var8.getKey().indexOf(9);
                  var4.computeIfAbsent(var8.getKey().substring(var11 + 1), var0 -> new ArrayList<>())
                     .add(new Object[]{var8.getKey().substring(0, var11), var6.getKey(), var9, var8.getValue().n});
               }
            }
         }

         long var16 = var3 == 0 ? 400L : 60L;

         for (Entry<String, List<Object[]>> var20 : var4.entrySet()) {
            if (var20.getValue().size() >= 5) {
               long[] var21 = var20.getValue().stream().mapToLong(var0 -> (Long)var0[2]).sorted().toArray();
               long var10 = Math.max(1L, var21[var21.length / 2]);

               for (Object[] var13 : var20.getValue()) {
                  if ((Long)var13[2] > var10 * 3L && (Long)var13[2] >= var16) {
                     var2.add(new Object[]{(double)((Long)var13[2]).longValue() / var10, var3, var20.getKey(), var13, var10});
                  }
               }
            }
         }
      }

      var2.sort((var0, var1x) -> Double.compare((Double)var1x[0], (Double)var0[0]));
      ArrayList<String> var14 = new ArrayList<>();

      for (int var15 = 0; var15 < Math.min(var1, var2.size()); var15++) {
         Object[] var17 = var2.get(var15);
         Object[] var18 = (Object[])var17[3];
         var14.add(
            String.format(
               Locale.ROOT,
               "%s | %s | %s %s за час (медиана %s, в %.1f раза больше), операций %d | %s",
               hourName((Long)var18[1]),
               var18[0],
               num((Long)var18[2]),
               CURRENCY[(Integer)var17[1]],
               num((Long)var18[4]),
               (Double)var17[0],
               (Integer)var18[3],
               var17[2]
            )
         );
      }

      return var14;
   }

   synchronized List<String> pairs(int var1, int var2) {
      ArrayList<Object[]> var3 = new ArrayList<>();

      for (Entry<Long, Map<String, long[]>> var5 : this.state.pairs.entrySet()) {
         for (Entry<String, long[]> var7 : var5.getValue().entrySet()) {
            if (var7.getValue()[0] >= var1) {
               String[] var8 = var7.getKey().split("\t", 2);
               long[] var9 = var5.getValue().get(var8[1] + "\t" + var8[0]);
               if (var9 == null || var9[0] < var1 || var8[0].compareTo(var8[1]) <= 0) {
                  var3.add(new Object[]{var7.getValue()[0] + (var9 == null ? 0L : var9[0]), var5.getKey(), var8, var7.getValue(), var9});
               }
            }
         }
      }

      var3.sort((var0, var1x) -> Long.compare((Long)var1x[0], (Long)var0[0]));
      ArrayList<String> var10 = new ArrayList<>();

      for (int var11 = 0; var11 < Math.min(var2, var3.size()); var11++) {
         Object[] var12 = (Object[])var3.get(var11);
         String[] var13 = (String[])var12[2];
         long[] var14 = (long[])var12[3];
         long[] var15 = (long[])var12[4];
         var10.add(
            DiagLoad.CLOCK.format(Instant.ofEpochSecond(var14[1] * 60L))
               + " | "
               + var13[0]
               + " убил "
               + var13[1]
               + ": "
               + var14[0]
               + " раз за сутки"
               + (var15 == null ? ", обратно 0" : ", обратно " + var15[0] + (var15[0] >= var1 ? " - ОБА ДРУГ ДРУГА" : ""))
         );
      }

      return var10;
   }

   private static String hourName(long var0) {
      return DiagLoad.CLOCK.format(Instant.ofEpochSecond(var0 * 3600L));
   }

   synchronized void write(StringBuilder var1) {
      long var2 = hour();
      var1.append("Источник = метод нашего кода, который изменил баланс (учёт с раунда 243). Приход и расход: доллары, трофеи, FP.\n");

      for (int[] var7 : new int[][]{{1, 0}, {24, 1}, {168, 2}}) {
         HashMap<String, DiagMoney.Sum> var8 = new HashMap<>();
         DiagMoney.Sum var9 = new DiagMoney.Sum();

         for (Entry<String, TreeMap<Long, DiagMoney.Sum>> var11 : this.state.sources.entrySet()) {
            for (Entry<Long, DiagMoney.Sum> var13 : var11.getValue().tailMap(var2 - var7[0] + 1L).entrySet()) {
               var8.computeIfAbsent(var11.getKey(), var0 -> new DiagMoney.Sum()).add(var13.getValue());
               var9.add(var13.getValue());
            }
         }

         var1.append("\n-- За ")
            .append(var7[1] == 0 ? "этот час" : (var7[1] == 1 ? "24 часа" : "7 дней"))
            .append(": создано ")
            .append(num(var9.v[0]))
            .append(" $, уничтожено ")
            .append(num(var9.v[1]))
            .append(" $, трофеи +")
            .append(num(var9.v[2]))
            .append(" -")
            .append(num(var9.v[3]))
            .append(", FP +")
            .append(num(var9.v[4]))
            .append(" -")
            .append(num(var9.v[5]))
            .append('\n');
         var1.append("        +$         -$     +троф     -троф      +FP      -FP   раз | источник\n");
         var8.entrySet()
            .stream()
            .sorted((var0, var1x) -> Long.compare(weight((DiagMoney.Sum)var1x.getValue()), weight((DiagMoney.Sum)var0.getValue())))
            .limit(70L)
            .forEach(
               var1x -> {
                  long[] var2x = ((DiagMoney.Sum)var1x.getValue()).v;
                  var1.append(
                     String.format(
                        Locale.ROOT,
                        "%10d %10d %9d %9d %8d %8d %5d | %s\n",
                        var2x[0],
                        var2x[1],
                        var2x[2],
                        var2x[3],
                        var2x[4],
                        var2x[5],
                        ((DiagMoney.Sum)var1x.getValue()).n,
                        var1x.getKey()
                     )
                  );
               }
            );
      }

      var1.append("\n-- Денег всего по часам: у игроков $, трофеи, FP, профилей; в казнах $, трофеи (последние 72 часа)\n");
      this.state
         .totals
         .tailMap(var2 - 72L)
         .forEach(
            (var1x, var2x) -> var1.append(hourName(var1x))
               .append(" | ")
               .append(Arrays.toString(Arrays.stream(var2x).mapToObj(DiagMoney::num).toArray()))
               .append('\n')
         );
      var1.append("\n-- Кто заработал больше всех за час (последние ").append(30).append(" ч; источники по убыванию)\n");
      ArrayList<Object[]> var16 = new ArrayList<>();

      for (Entry<Long, Map<String, DiagMoney.Sum>> var21 : this.state.players.entrySet()) {
         HashMap<String, Map<String, DiagMoney.Sum>> var25 = new HashMap<>();

         for (Entry<String, DiagMoney.Sum> var30 : var21.getValue().entrySet()) {
            int var33 = var30.getKey().indexOf(9);
            var25.computeIfAbsent(var30.getKey().substring(0, var33), var0 -> new HashMap<>())
               .put(var30.getKey().substring(var33 + 1), var30.getValue());
         }

         for (Entry<String, Map<String, DiagMoney.Sum>> var31 : var25.entrySet()) {
            long var34 = 0L;
            long var35 = 0L;

            for (DiagMoney.Sum var15 : var31.getValue().values()) {
               var34 += var15.v[0];
               var35 += var15.v[2];
            }

            if (var34 > 0L || var35 > 0L) {
               var16.add(new Object[]{var34, var35, var21.getKey(), var31.getKey(), var31.getValue()});
            }
         }
      }

      for (int var18 = 0; var18 < 2; var18++) {
         int var22 = var18;
         var16.sort((var1x, var2x) -> Long.compare((Long)var2x[var22], (Long)var1x[var22]));
         var1.append(var18 == 0 ? "По долларам:\n" : "По трофеям:\n");

         for (int var26 = 0; var26 < Math.min(40, var16.size()); var26++) {
            Object[] var29 = var16.get(var26);
            if ((Long)var29[var18] <= 0L) {
               break;
            }

            Map<String, DiagMoney.Sum> var32 = (Map<String, DiagMoney.Sum>)var29[4];
            var1.append(hourName((Long)var29[2]))
               .append(" | ")
               .append(var29[3])
               .append(" | +")
               .append(num((Long)var29[var18]))
               .append(' ')
               .append(CURRENCY[var18])
               .append(" | ");
            var32.entrySet()
               .stream()
               .filter(var1x -> ((DiagMoney.Sum)var1x.getValue()).v[var22 * 2] > 0L)
               .sorted((var1x, var2x) -> Long.compare(((DiagMoney.Sum)var2x.getValue()).v[var22 * 2], ((DiagMoney.Sum)var1x.getValue()).v[var22 * 2]))
               .limit(4L)
               .forEach(
                  var2x -> var1.append((String)var2x.getKey())
                     .append(' ')
                     .append(num(((DiagMoney.Sum)var2x.getValue()).v[var22 * 2]))
                     .append(" (")
                     .append(((DiagMoney.Sum)var2x.getValue()).n)
                     .append(" раз); ")
               );
            var1.append('\n');
         }
      }

      var1.append("\n-- Выбросы: больше трёх медиан своего источника за час\n");

      for (String var23 : this.outliers(80)) {
         var1.append(var23).append('\n');
      }

      var1.append("\n-- Кто кого убивает снова и снова (пары от 4 убийств за сутки, три дня)\n");

      for (String var24 : this.pairs(4, 80)) {
         var1.append(var24).append('\n');
      }
   }

   private static long weight(DiagMoney.Sum var0) {
      return var0.v[0] + var0.v[1] + 10L * (var0.v[2] + var0.v[3]) + 15L * (var0.v[4] + var0.v[5]);
   }

   synchronized long[] lastHours(int var1) {
      long[] var2 = new long[4];
      long var3 = hour() - var1 + 1L;

      for (TreeMap<Long, DiagMoney.Sum> var6 : this.state.sources.values()) {
         for (DiagMoney.Sum var8 : var6.tailMap(var3).values()) {
            for (int var9 = 0; var9 < 4; var9++) {
               var2[var9] += var8.v[var9];
            }
         }
      }

      return var2;
   }

   static final class State {
      int version = 1;
      Map<String, TreeMap<Long, DiagMoney.Sum>> sources = new HashMap<>();
      TreeMap<Long, Map<String, DiagMoney.Sum>> players = new TreeMap<>();
      TreeMap<Long, Map<String, long[]>> pairs = new TreeMap<>();
      TreeMap<Long, long[]> totals = new TreeMap<>();
   }

   static final class Sum {
      long[] v = new long[6];
      int n;

      void add(int var1, long var2) {
         this.v[var1 * 2 + (var2 > 0L ? 0 : 1)] = this.v[var1 * 2 + (var2 > 0L ? 0 : 1)] + Math.abs(var2);
         this.n++;
      }

      void add(DiagMoney.Sum var1) {
         for (int var2 = 0; var2 < 6; var2++) {
            this.v[var2] = this.v[var2] + var1.v[var2];
         }

         this.n = this.n + var1.n;
      }

      DiagMoney.Sum copy() {
         DiagMoney.Sum var1 = new DiagMoney.Sum();
         var1.add(this);
         return var1;
      }
   }
}
