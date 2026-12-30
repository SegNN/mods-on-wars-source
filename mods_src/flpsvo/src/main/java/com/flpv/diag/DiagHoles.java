package com.flpv.diag;

import com.flpv.apps.FLPVBank;
import com.flpv.data.FLPVRanks;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVMaterials;
import com.flpv.economy.FLPVResearch;
import com.flpv.economy.FLPVTreasury;
import com.flpv.economy.FLPVUnitTreasury;
import com.flpv.hangar.FLPVHangarStore;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVUserDataManager;
import com.flpv.server.FLPVWipe;
import com.flpv.server.admin.FLPVActionLog;
import com.flpv.server.admin.FLPVLogTypes;
import com.flpv.server.admin.FLPVSuspicion;
import com.fpsvo.campaign.SvoPhases;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map.Entry;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.LevelResource;

final class DiagHoles {
   private List<FLPVActionLog.Entry> journal = List.of();
   private List<FLPVActionLog.Entry> suspicion = List.of();
   private Map<String, List<FLPVBank.Tx>> bank = Map.of();
   private final Map<String, List<FLPVHangarStore.Vehicle>> hangars = new HashMap<>();
   private final List<String> treasuries = new ArrayList<>();
   private long treasuryDollars;
   private long treasuryTrophies;
   private final Map<String, FLPVResearch.Node> nodes = new HashMap<>();
   private Path profiles;
   private Path playerFiles;
   private long wipeStart;
   private int today;
   private Map<UUID, String> names = Map.of();
   long[] sums;
   private static final int FILES = 700;

   private DiagHoles() {
   }

   static DiagHoles collect(MinecraftServer var0) {
      DiagHoles var1 = new DiagHoles();
      part("journal", () -> var1.journal = FLPVActionLog.all());
      part("suspicion", () -> var1.suspicion = FLPVSuspicion.latest(3000));
      part("bank", () -> var1.bank = FLPVBank.allHistory());
      part("treasuries", var1::treasuries);
      part("hangars", var1::hangars);
      part("research", () -> {
         for (FLPVTeam var4 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
            for (FLPVResearch.Node var6 : FLPVResearch.nodes(var4)) {
               var1.nodes.putIfAbsent(var6.key(), var6);
            }
         }
      });
      part("wipe", () -> {
         FLPVWipe.Snapshot var1x = FLPVWipe.snapshot();
         var1.wipeStart = var1x.active() ? var1x.startMs() : 0L;
         var1.today = SvoPhases.wipeDay(System.currentTimeMillis());
      });
      part("folders", () -> {
         var1.profiles = FLPVUserDataManager.dataDir();
         var1.playerFiles = var0.getWorldPath(LevelResource.PLAYER_DATA_DIR);
         var1.names = FLPVUserDataManager.knownPlayers();
      });
      return var1;
   }

   static DiagHoles purses() {
      DiagHoles var0 = new DiagHoles();
      part("treasuries", var0::treasuries);
      part("folders", () -> var0.profiles = FLPVUserDataManager.dataDir());
      return var0;
   }

   void count() {
      this.money(new StringBuilder(), new ArrayList<>());
      if (this.sums == null) {
         this.sums = new long[4];
      }
   }

   private static void part(String var0, Runnable var1) {
      try {
         var1.run();
      } catch (Throwable var3) {
         DiagFaults.note("holes " + var0, var3);
      }
   }

   private void treasuries() {
      for (FLPVTeam var4 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         long var5 = FLPVTreasury.dollars(var4);
         long var7 = FLPVMaterials.faction(var4);
         this.treasury(var4.label(), var5, var7);

         for (FLPVRanks.Subdivision var12 : FLPVRanks.Subdivision.values()) {
            if (var12 != FLPVRanks.Subdivision.NONE) {
               this.treasury(var4.label() + ", " + var12.name(), FLPVUnitTreasury.dollars(var4, var12), FLPVUnitTreasury.materials(var4, var12));
            }
         }
      }

      for (FLPVOrgs.Org var14 : FLPVOrgs.all()) {
         this.treasury(
            (var14.isPmc() ? "ЧВК " : "ССО ") + var14.name + " (бойцов " + var14.members.size() + ", трофеев на прокачку " + (long)var14.points + ")",
            var14.dollars,
            var14.materials
         );
      }
   }

   private void treasury(String var1, long var2, long var4) {
      this.treasuryDollars += var2;
      this.treasuryTrophies += var4;
      if (var2 != 0L || var4 != 0L) {
         this.treasuries.add(String.format(Locale.ROOT, "%12d $ %10d троф  %s", var2, var4, var1));
      }
   }

   private void hangars() {
      for (UUID var2 : FLPVHangarStore.owners()) {
         this.hangars.put(var2.toString(), List.copyOf(FLPVHangarStore.personal(var2)));
      }

      for (FLPVTeam var4 : new FLPVTeam[]{FLPVTeam.RED, FLPVTeam.BLUE}) {
         this.hangars.put("фракция " + var4.label(), List.copyOf(FLPVHangarStore.faction(var4).stored));

         for (FLPVRanks.Subdivision var8 : FLPVRanks.Subdivision.values()) {
            if (var8 != FLPVRanks.Subdivision.NONE) {
               this.hangars.put(var4.label() + ", " + var8.name(), List.copyOf(FLPVHangarStore.unitStored(var4, var8)));
            }
         }
      }
   }

   long[] treasurySums() {
      return new long[]{this.treasuryDollars, this.treasuryTrophies};
   }

   private static String num(long var0) {
      return String.format(Locale.ROOT, "%,d", var0).replace(',', ' ');
   }

   private static String at(long var0) {
      return DiagLoad.CLOCK.format(Instant.ofEpochMilli(var0));
   }

   private String owner(String var1) {
      try {
         String var2 = this.names.get(UUID.fromString(var1));
         return var2 == null ? var1.substring(0, 8) : var2;
      } catch (Exception var3) {
         return var1;
      }
   }

   private static DiagHoles.Profile read(Path var0) {
      DiagHoles.Profile var1 = new DiagHoles.Profile();
      String var2 = var0.getFileName().toString();
      var1.name = var2.substring(0, var2.length() - 5);

      try {
         DiagHoles.Profile var15;
         try (BufferedReader var3 = Files.newBufferedReader(var0, StandardCharsets.UTF_8)) {
            JsonReader var4 = new JsonReader(var3);

            try {
               var4.setLenient(true);
               var4.beginObject();

               while (var4.hasNext()) {
                  String var5 = var4.nextName();
                  if (var4.peek() != JsonToken.NUMBER) {
                     var4.skipValue();
                  } else {
                     double var6 = var4.nextDouble();
                     switch (var5) {
                        case "dollars":
                           var1.dollars = (long)var6;
                           break;
                        case "materials":
                           var1.trophies = (long)var6;
                           break;
                        case "coins":
                           var1.fp = (long)var6;
                           break;
                        case "battleCoins":
                           var1.coins = (long)var6;
                           break;
                        case "kills":
                           var1.kills = (long)var6;
                           break;
                        case "deaths":
                           var1.deaths = (long)var6;
                           break;
                        case "level":
                           var1.level = (long)var6;
                           break;
                        case "playtimeSeconds":
                           var1.seconds = (long)var6;
                           break;
                        case "lastSeenAt":
                           var1.seen = (long)var6;
                     }
                  }
               }

               var15 = var1;
            } catch (Throwable var12) {
               try {
                  var4.close();
               } catch (Throwable var11) {
                  var12.addSuppressed(var11);
               }

               throw var12;
            }

            var4.close();
         }

         return var15;
      } catch (Exception var14) {
         return null;
      }
   }

   void money(StringBuilder var1, List<String> var2) {
      var1.append("-- Казны\n");

      for (String var4 : this.treasuries) {
         var1.append(var4).append('\n');
      }

      if (this.profiles != null) {
         ArrayList<DiagHoles.Profile> var17 = new ArrayList<>();
         int var18 = 0;

         try (Stream<Path> var5 = Files.list(this.profiles)) {
            for (Path var7 : (Iterable<Path>)var5.filter(var0 -> var0.getFileName().toString().endsWith(".json")).limit(8000L)::iterator) {
               DiagHoles.Profile var8 = read(var7);
               if (var8 == null) {
                  var18++;
                  var2.add("Профиль " + var7.getFileName() + " не разбирается");
               } else {
                  var17.add(var8);
               }
            }
         } catch (Exception var16) {
            DiagFaults.note("profiles", var16);
         }

         long var19 = 0L;
         long var20 = 0L;
         long var9 = 0L;

         for (DiagHoles.Profile var12 : var17) {
            var19 += var12.dollars;
            var20 += var12.trophies;
            var9 += var12.fp;
            if (var12.dollars < 0L || var12.trophies < 0L || var12.fp < 0L || var12.dollars > 2000000000L || var12.trophies > 10000L) {
               var2.add("Невозможный баланс: " + var12.name + " " + var12.dollars + " $, " + var12.trophies + " троф, " + var12.fp + " FP");
            }
         }

         this.sums = new long[]{var17.size(), var19, var20, var9};
         var1.append("\n-- Профилей ")
            .append(var17.size())
            .append(", не читается ")
            .append(var18)
            .append(". У игроков всего ")
            .append(num(var19))
            .append(" $, ")
            .append(num(var20))
            .append(" трофеев, ")
            .append(num(var9))
            .append(" FP. В казнах ")
            .append(num(this.treasuryDollars))
            .append(" $, ")
            .append(num(this.treasuryTrophies))
            .append(" трофеев.\n");
         long[] var21 = var17.stream().filter(var0 -> var0.seconds > 3600L).mapToLong(var0 -> var0.dollars).sorted().toArray();
         long var22 = var21.length == 0 ? 0L : var21[var21.length / 2];
         var1.append("Медиана долларов у тех, кто играл больше часа (").append(var21.length).append("): ").append(num(var22)).append(" $.\n");
         rich(var1, "25 самых богатых по долларам", var17, 0);
         rich(var1, "25 по трофеям", var17, 1);
         rich(var1, "15 по FP", var17, 2);
         var1.append("\n-- 25 по долларам на час игры (на руках / наиграно; от 2 часов)\n");
         var17.stream()
            .filter(var0 -> var0.seconds >= 7200L)
            .sorted((var0, var1x) -> Double.compare((double)var1x.dollars / var1x.seconds, (double)var0.dollars / var0.seconds))
            .limit(25L)
            .forEach(
               var1x -> var1.append(
                  String.format(
                     Locale.ROOT,
                     "%10.0f $/ч  %s (%s $ за %.1f ч)\n",
                     var1x.dollars * 3600.0 / var1x.seconds,
                     var1x.name,
                     num(var1x.dollars),
                     var1x.seconds / 3600.0
                  )
               )
            );
      }
   }

   private static void rich(StringBuilder var0, String var1, List<DiagHoles.Profile> var2, int var3) {
      var0.append("\n-- ").append(var1).append(" ($ | троф | FP | убийств/смертей | уровень | часов | последний раз | кто)\n");
      var2.stream()
         .sorted((var1x, var2x) -> Long.compare(of(var2x, var3), of(var1x, var3)))
         .limit(var3 == 2 ? 15L : 25L)
         .filter(var1x -> of(var1x, var3) > 0L)
         .forEach(
            var1x -> var0.append(
               String.format(
                  Locale.ROOT,
                  "%12s | %7s | %6s | %4d/%-4d | %3d | %6.1f | %s | %s\n",
                  num(var1x.dollars),
                  num(var1x.trophies),
                  num(var1x.fp),
                  var1x.kills,
                  var1x.deaths,
                  var1x.level,
                  var1x.seconds / 3600.0,
                  var1x.seen <= 0L ? "-" : at(var1x.seen),
                  var1x.name
               )
            )
         );
   }

   private static long of(DiagHoles.Profile var0, int var1) {
      return var1 == 0 ? var0.dollars : (var1 == 1 ? var0.trophies : var0.fp);
   }

   void statements(StringBuilder var1, List<String> var2) {
      long var3 = System.currentTimeMillis();
      long var5 = var3;
      HashMap<String, long[]> var7 = new HashMap<>();
      HashMap<String, List<Object[]>> var8 = new HashMap<>();
      int var9 = 0;

      for (Entry<String, List<FLPVBank.Tx>> var11 : this.bank.entrySet()) {
         for (FLPVBank.Tx var13 : var11.getValue()) {
            if (var13 != null) {
               var9++;
               var5 = Math.min(var5, var13.ts);
               String var14 = DiagErrors.shape(String.valueOf(var13.text));
               long[] var15 = var7.computeIfAbsent(var14, var0 -> new long[6]);
               boolean var16 = var3 - var13.ts < 86400000L;
               var15[var13.delta > 0 ? 0 : 1] = var15[var13.delta > 0 ? 0 : 1] + Math.abs((long)var13.delta);
               var15[2]++;
               if (var16) {
                  var15[var13.delta > 0 ? 3 : 4] = var15[var13.delta > 0 ? 3 : 4] + Math.abs((long)var13.delta);
                  var15[5]++;
               }

               if (var13.delta > 0) {
                  var8.computeIfAbsent(var14 + "\t" + (String)var11.getKey() + "\t" + var13.ts / 3600000L, var0 -> new ArrayList<>())
                     .add(new Object[]{(long)var13.delta});
               }
            }
         }
      }

      var1.append("Операций в памяти банка ")
         .append(var9)
         .append(" у ")
         .append(this.bank.size())
         .append(" игроков, самая старая ")
         .append(at(var5))
         .append(" (у каждого хранятся только последние).\n");
      var1.append("   за 24 ч: +$        -$   раз | за всё: +$        -$    раз | причина\n");
      var7.entrySet()
         .stream()
         .sorted(
            (var0, var1x) -> Long.compare(
               ((long[])var1x.getValue())[0] + ((long[])var1x.getValue())[1], ((long[])var0.getValue())[0] + ((long[])var0.getValue())[1]
            )
         )
         .limit(90L)
         .forEach(
            var1x -> {
               long[] var2x = (long[])var1x.getValue();
               var1.append(
                  String.format(Locale.ROOT, "%14d %9d %5d | %10d %9d %6d | %s\n", var2x[3], var2x[4], var2x[5], var2x[0], var2x[1], var2x[2], var1x.getKey())
               );
            }
         );
      HashMap<String, List<Object[]>> var19 = new HashMap<>();

      for (Entry<String, List<Object[]>> var22 : var8.entrySet()) {
         String[] var25 = var22.getKey().split("\t", 3);
         long var28 = 0L;

         for (Object[] var17 : var22.getValue()) {
            var28 += (Long)var17[0];
         }

         var19.computeIfAbsent(var25[0], var0 -> new ArrayList<>())
            .add(new Object[]{var28, var25[1], Long.parseLong(var25[2]), var22.getValue().size()});
      }

      ArrayList<Object[]> var21 = new ArrayList<>();

      for (Entry<String, List<Object[]>> var26 : var19.entrySet()) {
         if (var26.getValue().size() >= 6) {
            long[] var29 = var26.getValue().stream().mapToLong(var0 -> (Long)var0[0]).sorted().toArray();
            long var31 = Math.max(1L, var29[var29.length / 2]);

            for (Object[] var18 : var26.getValue()) {
               if ((Long)var18[0] > 3L * var31 && (Long)var18[0] >= 500L) {
                  var21.add(new Object[]{(double)((Long)var18[0]).longValue() / var31, var26.getKey(), var18, var31});
               }
            }
         }
      }

      var21.sort((var0, var1x) -> Double.compare((Double)var1x[0], (Double)var0[0]));
      var1.append("\n-- Выбросы по выпискам: доход игрока за час больше трёх медиан той же причины\n");

      for (int var24 = 0; var24 < Math.min(60, var21.size()); var24++) {
         Object[] var27 = (Object[])var21.get(var24);
         Object[] var30 = (Object[])var27[2];
         String var32 = String.format(
            Locale.ROOT,
            "%s | %s | +%s $ за час, %d оп. | в %.1f раза больше медианы %s | %s",
            at((Long)var30[2] * 3600000L),
            var30[1],
            num((Long)var30[0]),
            (Integer)var30[3],
            (Double)var27[0],
            num((Long)var27[3]),
            var27[1]
         );
         var1.append(var32).append('\n');
         if (var24 < 3 && (Double)var27[0] > 6.0) {
            var2.add("Доход: " + var32);
         }
      }
   }

   void journal(StringBuilder var1, List<String> var2) {
      long var3 = System.currentTimeMillis();
      long var5 = var3 - 86400000L;
      if (this.journal.isEmpty()) {
         var1.append("Журнал пуст.\n");
      } else {
         var1.append("Записей ")
            .append(this.journal.size())
            .append(", самая старая ")
            .append(at(this.journal.get(this.journal.size() - 1).time()))
            .append(".\n-- Действия по видам (за 24 ч | за всё время журнала; деньги со знаком)\n");
         HashMap<String, long[]> var7 = new HashMap<>();
         HashMap<String, Map<String, long[]>> var8 = new HashMap<>();

         for (FLPVActionLog.Entry var10 : this.journal) {
            FLPVLogTypes.Type var11 = var10.type();
            String var12 = var11 == FLPVLogTypes.Type.OTHER ? "прочее: " + DiagErrors.shape(String.valueOf(var10.action())) : var11.title;
            long[] var13 = var7.computeIfAbsent(var12, var0 -> new long[8]);
            boolean var14 = var10.time() >= var5;
            if (var14) {
               var13[0]++;
            }

            var13[1]++;
            int var15 = "$".equals(var10.currency())
               ? 2
               : ("FP".equals(var10.currency()) ? 6 : (var10.currency() != null && !var10.currency().isEmpty() ? 4 : -1));
            if (var15 >= 0) {
               if (var14) {
                  var13[var15] += var10.amount();
               }

               var13[var15 + 1] = var13[var15 + 1] + var10.amount();
            }

            if (var14 && !var10.auto()) {
               long[] var16 = var8.computeIfAbsent(var12, var0 -> new HashMap<>()).computeIfAbsent(String.valueOf(var10.actor()), var0 -> new long[2]);
               var16[0]++;
               var16[1] += Math.abs(var10.amount());
            }
         }

         var1.append("   раз 24ч    всего |   $ 24ч        всего | троф 24ч   всего |  FP 24ч  всего | вид\n");
         var7.entrySet()
            .stream()
            .sorted((var0, var1x) -> Long.compare(((long[])var1x.getValue())[1], ((long[])var0.getValue())[1]))
            .limit(110L)
            .forEach(
               var1x -> {
                  long[] var2x = (long[])var1x.getValue();
                  var1.append(
                     String.format(
                        Locale.ROOT,
                        "%9d %8d | %9d %10d | %8d %8d | %6d %6d | %s\n",
                        var2x[0],
                        var2x[1],
                        var2x[2],
                        var2x[3],
                        var2x[4],
                        var2x[5],
                        var2x[6],
                        var2x[7],
                        var1x.getKey()
                     )
                  );
               }
            );
         var1.append("\n-- Кто делал одно и то же чаще всех за 24 часа (вид: игрок раз, сумма)\n");
         var8.entrySet()
            .stream()
            .map(
               var0 -> {
                  List<Entry<String, long[]>> var1x = var0.getValue()
                     .entrySet()
                     .stream()
                     .sorted((var0x, var1xx) -> Long.compare(var1xx.getValue()[0], var0x.getValue()[0]))
                     .limit(4L)
                     .toList();
                  return Map.entry(var0.getKey(), var1x);
               }
            )
            .filter(var0 -> var0.getValue().get(0).getValue()[0] >= 15L)
            .sorted(
               (var0, var1x) -> Long.compare(var1x.getValue().get(0).getValue()[0], var0.getValue().get(0).getValue()[0])
            )
            .limit(40L)
            .forEach(
               var1x -> {
                  var1.append(var1x.getKey()).append(": ");

                  for (Entry<String, long[]> var3x : var1x.getValue()) {
                     var1.append(var3x.getKey())
                        .append(' ')
                        .append(var3x.getValue()[0])
                        .append(" (")
                        .append(num(var3x.getValue()[1]))
                        .append("); ");
                  }

                  var1.append('\n');
               }
            );
         this.early(var1, var2);
         var1.append("\n-- Модерация, креатив, выдачи администраторов (последние 150)\n");
         int var17 = 0;

         for (FLPVActionLog.Entry var20 : this.journal) {
            FLPVLogTypes.Cat var21 = var20.type().cat;
            if (var21 == FLPVLogTypes.Cat.MODERATION || var21 == FLPVLogTypes.Cat.CREATIVE) {
               var1.append(line(var20)).append('\n');
               if (++var17 >= 150) {
                  break;
               }
            }
         }

         var1.append("\n-- Самые крупные суммы за 7 дней\n");
         long var19 = var3 - 604800000L;
         this.journal
            .stream()
            .filter(var2x -> var2x.time() >= var19 && var2x.amount() != 0L)
            .sorted((var0, var1x) -> Long.compare(weight(var1x), weight(var0)))
            .limit(60L)
            .forEach(var1x -> var1.append(line(var1x)).append('\n'));
      }
   }

   private static long weight(FLPVActionLog.Entry var0) {
      return Math.abs(var0.amount()) * ("$".equals(var0.currency()) ? 1L : 10L);
   }

   private static String line(FLPVActionLog.Entry var0) {
      return at(var0.time())
         + " | "
         + var0.actor()
         + " -> "
         + var0.target()
         + " | "
         + var0.action()
         + (var0.amount() == 0L ? "" : " | " + var0.amount() + " " + var0.currency())
         + " | "
         + DiagClean.clean(var0.details(), 160);
   }

   private void early(StringBuilder var1, List<String> var2) {
      if (this.wipeStart > 0L) {
         HashMap<String, Integer> var3 = new HashMap<>();

         for (FLPVResearch.Node var5 : this.nodes.values()) {
            int var6 = SvoPhases.dayOf(var5);
            if (var6 > 1 && var5.name() != null && var5.name().length() >= 4) {
               var3.merge(var5.name(), var6, Math::max);
            }
         }

         var1.append("\n-- Куплено раньше своего дня вайпа (сейчас день ").append(this.today).append(")\n");
         int var14 = 0;
         TreeMap<String, Integer> var15 = new TreeMap<>();

         for (FLPVActionLog.Entry var7 : this.journal) {
            FLPVLogTypes.Type var8 = var7.type();
            if ((var8 == FLPVLogTypes.Type.FACTORY_BUY || var8 == FLPVLogTypes.Type.HANGAR_BUY) && var7.time() >= this.wipeStart) {
               int var9 = (int)((var7.time() - this.wipeStart) / 86400000L) + 1;
               String var10 = var7.action() + " " + var7.details() + " " + var7.target();
               String var11 = null;

               for (Entry<String, Integer> var13 : var3.entrySet()) {
                  if (var13.getValue() > var9
                     && var10.contains(var13.getKey())
                     && (var11 == null || var13.getKey().length() > var11.length())) {
                     var11 = var13.getKey();
                  }
               }

               if (var11 != null) {
                  if (var14++ < 80) {
                     var1.append("день ").append(var9).append(" из ").append(var3.get(var11)).append(" | ").append(line(var7)).append('\n');
                  }

                  var15.merge("«" + var11 + "» с дня " + var3.get(var11), 1, Integer::sum);
               }
            }
         }

         if (var14 == 0) {
            var1.append("нет\n");
         } else {
            var2.add("Куплено раньше своего дня: " + var14 + " раз: " + cut(var15.toString(), 300));
         }
      }
   }

   private static String cut(String var0, int var1) {
      return var0.length() > var1 ? var0.substring(0, var1) + "…" : var0;
   }

   void suspicion(StringBuilder var1) {
      HashMap<String, Integer> var2 = new HashMap<>();
      HashMap<String, Integer> var3 = new HashMap<>();
      long var4 = System.currentTimeMillis() - 604800000L;

      for (FLPVActionLog.Entry var7 : this.suspicion) {
         if (var7.time() >= var4) {
            var2.merge(var7.target() + ": " + var7.action(), 1, Integer::sum);
            var3.merge(String.valueOf(var7.actor()), 1, Integer::sum);
         }
      }

      var1.append("За 7 дней по видам:\n");
      var2.entrySet()
         .stream()
         .sorted((var0, var1x) -> (Integer)var1x.getValue() - (Integer)var0.getValue())
         .limit(40L)
         .forEach(var1x -> var1.append(String.format(Locale.ROOT, "%6d  %s\n", var1x.getValue(), var1x.getKey())));
      var1.append("По игрокам: ");
      var3.entrySet()
         .stream()
         .sorted((var0, var1x) -> (Integer)var1x.getValue() - (Integer)var0.getValue())
         .limit(25L)
         .forEach(var1x -> var1.append((String)var1x.getKey()).append(' ').append(var1x.getValue()).append("; "));
      var1.append("\nПоследние 80:\n");

      for (int var8 = 0; var8 < Math.min(80, this.suspicion.size()); var8++) {
         var1.append(line(this.suspicion.get(var8))).append('\n');
      }
   }

   void hangars(StringBuilder var1, List<String> var2) {
      HashMap<String, String> var3 = new HashMap<>();
      HashMap<String, String> var4 = new HashMap<>();
      HashMap<String, int[]> var5 = new HashMap<>();
      HashMap<String, Integer> var6 = new HashMap<>();
      int var7 = 0;
      int var8 = 0;
      StringBuilder var9 = new StringBuilder();
      StringBuilder var10 = new StringBuilder();

      for (Entry<String, List<FLPVHangarStore.Vehicle>> var12 : this.hangars.entrySet()) {
         String var13 = this.owner(var12.getKey());
         var6.put(var13, var12.getValue().size());

         for (FLPVHangarStore.Vehicle var15 : var12.getValue()) {
            if (var15 != null) {
               var7++;
               String var16 = var15.name + " (" + var15.key() + ")";
               int var17 = "OUT".equals(var15.status) ? 1 : ("DESTROYED".equals(var15.status) ? 2 : 0);
               var5.computeIfAbsent(var16, var0 -> new int[3])[var17]++;
               String var18 = var15.id != null && !var15.id.isEmpty() ? var3.put(var15.id, var13) : null;
               if (var18 != null) {
                  var9.append("номер ").append(var15.id).append(" у ").append(var18).append(" и у ").append(var13).append(": ").append(var16).append('\n');
               }

               String var19 = var15.outEntity != null && !var15.outEntity.isEmpty() ? var4.put(var15.outEntity, var13) : null;
               if (var19 != null) {
                  var9.append("одна машина на карте записана за ").append(var19).append(" и за ").append(var13).append(": ").append(var16).append('\n');
               }

               FLPVResearch.Node var20 = this.nodes.get(FLPVResearch.vehicleKey(var15.registry, var15.sub));
               int var21 = var20 != null && !var15.donate && !var15.plateSwapped ? SvoPhases.dayOf(var20) : 0;
               if (this.today > 0 && var21 > this.today) {
                  if (++var8 <= 60) {
                     var10.append(var13)
                        .append(": ")
                        .append(var16)
                        .append(", с дня ")
                        .append(var21)
                        .append(", завезена ")
                        .append(at(var15.since))
                        .append(var15.by != null && !var15.by.isEmpty() ? ", " + var15.by : "")
                        .append('\n');
                  }
               }
            }
         }
      }

      var1.append("Машин в ангарах ")
         .append(var7)
         .append(" у ")
         .append(this.hangars.size())
         .append(" владельцев.\n-- Дважды одна и та же\n")
         .append((CharSequence)(var9.length() == 0 ? "нет\n" : var9));
      if (var9.length() > 0) {
         var2.add("Техника записана дважды: " + cut(var9.toString().replace('\n', ';'), 300));
      }

      var1.append("-- Есть раньше своего дня вайпа (не донат): ").append(var8).append('\n').append((CharSequence)var10);
      if (var8 > 0) {
         var2.add("В ангарах " + var8 + " машин, которых по дню вайпа ещё нельзя получить (список в разделе ангаров; могут быть трофеи и выдачи)");
      }

      var1.append("-- У кого больше всего машин\n");
      var6.entrySet()
         .stream()
         .sorted((var0, var1x) -> (Integer)var1x.getValue() - (Integer)var0.getValue())
         .limit(20L)
         .forEach(var1x -> var1.append(String.format(Locale.ROOT, "%5d  %s\n", var1x.getValue(), var1x.getKey())));
      var1.append("-- По моделям (в ангаре, на карте, уничтожена)\n");
      var5.entrySet()
         .stream()
         .sorted((var0, var1x) -> Arrays.stream((int[])var1x.getValue()).sum() - Arrays.stream((int[])var0.getValue()).sum())
         .limit(90L)
         .forEach(
            var1x -> var1.append(
               String.format(
                  Locale.ROOT, "%5d %5d %5d  %s\n", ((int[])var1x.getValue())[0], ((int[])var1x.getValue())[1], ((int[])var1x.getValue())[2], var1x.getKey()
               )
            )
         );
   }

   void items(StringBuilder var1, List<String> var2) {
      if (this.playerFiles != null) {
         ArrayList<Path> var3 = new ArrayList<>();
         long var4 = System.currentTimeMillis() - 1209600000L;

         try (Stream<Path> var6 = Files.list(this.playerFiles)) {
            var6.filter(var0 -> var0.getFileName().toString().matches("[0-9a-f-]{36}\\.dat"))
               .filter(var2x -> var2x.toFile().lastModified() > var4)
               .sorted((var0, var1x) -> Long.compare(var1x.toFile().lastModified(), var0.toFile().lastModified()))
               .limit(700L)
               .forEach(var3::add);
         } catch (Exception var23) {
            var1.append("Папка игроков не читается\n");
            return;
         }

         HashMap<String, int[]> var24 = new HashMap<>();
         HashMap<String, List<String>> var7 = new HashMap<>();
         TreeMap<String, List<String>> var8 = new TreeMap<>();
         ArrayList<String> var9 = new ArrayList<>();
         long var10 = System.nanoTime() + 20000000000L;
         int var12 = 0;
         int var13 = 0;

         for (Path var15 : var3) {
            if (System.nanoTime() > var10) {
               break;
            }

            String var16 = this.owner(var15.getFileName().toString().substring(0, 36));

            try {
               CompoundTag var17 = NbtIo.readCompressed(var15.toFile());
               var12++;
               walk(var17, 0, var6x -> this.look(var6x, var16, var24, var7, var8, var9));
               Thread.sleep(2L);
            } catch (InterruptedException var21) {
               break;
            } catch (Exception var22) {
               var13++;
            }
         }

         var1.append("Прочитано файлов игроков ")
            .append(var12)
            .append(" из ")
            .append(var3.size())
            .append(" (заходили за 14 дней), не читается ")
            .append(var13)
            .append(".\n-- Есть раньше своего дня вайпа (сейчас день ")
            .append(this.today)
            .append(")\n");
         if (var8.isEmpty()) {
            var1.append("нет\n");
         }

         for (Entry<String, List<String>> var27 : var8.entrySet()) {
            var1.append(var27.getKey())
               .append(": ")
               .append(var27.getValue().size())
               .append(" шт: ")
               .append(cut(String.join(", ", var27.getValue()), 500))
               .append('\n');
         }

         if (!var8.isEmpty()) {
            var2.add(
               "У игроков вещи, которых по дню вайпа ещё нельзя получить: "
                  + cut(
                     String.join("; ", var8.entrySet().stream().map(var0 -> var0.getKey() + " " + var0.getValue().size() + " шт").toList()),
                     400
                  )
            );
         }

         var1.append("-- Невыпадающее оружие (донат) в двух местах или не у владельца\n");
         int var26 = 0;

         for (Entry<String, List<String>> var30 : var7.entrySet()) {
            String[] var31 = ((String)var30.getKey()).split("\t");
            String var18 = this.owner(var31[0]);
            if (((List)var30.getValue()).size() >= 2 || !((String)((List)var30.getValue()).get(0)).equals(var18)) {
               if (++var26 <= 60) {
                  var1.append(var31[1]).append(" владельца ").append(var18).append(": ").append(var30.getValue()).append('\n');
               }

               if (((List)var30.getValue()).size() > 1) {
                  var2.add(
                     "Невыпадающее оружие "
                        + var31[1]
                        + " владельца "
                        + var18
                        + " есть "
                        + ((List)var30.getValue()).size()
                        + " раза: "
                        + cut(String.join(", ", (Iterable<? extends CharSequence>)var30.getValue()), 120)
                  );
               }
            }
         }

         if (var26 == 0) {
            var1.append("нет\n");
         }

         var1.append("-- Стопки больше возможной\n");

         for (int var29 = 0; var29 < Math.min(60, var9.size()); var29++) {
            var1.append((String)var9.get(var29)).append('\n');
         }

         if (var9.isEmpty()) {
            var1.append("нет\n");
         } else {
            var2.add("Стопки больше возможной: " + var9.size() + ", первая: " + (String)var9.get(0));
         }

         var1.append("-- Оружие на руках (штук, у скольких игроков)\n");
         var24.entrySet()
            .stream()
            .sorted((var0, var1x) -> ((int[])var1x.getValue())[0] - ((int[])var0.getValue())[0])
            .limit(80L)
            .forEach(var1x -> var1.append(String.format(Locale.ROOT, "%6d  %s\n", ((int[])var1x.getValue())[0], var1x.getKey())));
      }
   }

   private void look(CompoundTag var1, String var2, Map<String, int[]> var3, Map<String, List<String>> var4, Map<String, List<String>> var5, List<String> var6) {
      String var7 = var1.getString("id");
      byte var8 = var1.getByte("Count");
      CompoundTag var9 = var1.contains("tag", 10) ? var1.getCompound("tag") : null;
      String var10 = var9 == null ? "" : var9.getString("GunId");
      if (!var10.isEmpty()) {
         var3.computeIfAbsent(var10, var0 -> new int[1])[0]++;
      }

      String var11 = var9 == null ? "" : var9.getString("FlpvKeep");
      if (!var11.isEmpty()) {
         var4.computeIfAbsent(var11 + "\t" + (var10.isEmpty() ? var7 : var10), var0 -> new ArrayList<>()).add(var2);
      } else {
         if (this.today > 0) {
            FLPVResearch.Node var12 = this.nodes.get("w:" + (var10.isEmpty() ? var7 : var10).toLowerCase(Locale.ROOT));
            int var13 = var12 == null ? 0 : SvoPhases.dayOf(var12);
            if (var13 > this.today) {
               var5.computeIfAbsent("«" + var12.name() + "» с дня " + var13, var0 -> new ArrayList<>()).add(var2);
            }
         }

         if (var8 > 1 && var6.size() < 500) {
            ResourceLocation var14 = ResourceLocation.tryParse(var7);
            Item var15 = var14 == null ? null : (Item)BuiltInRegistries.ITEM.getOptional(var14).orElse(null);
            if (var15 != null && var8 > Math.max(64, var15.getMaxStackSize())) {
               var6.add(var2 + ": " + var7 + " x" + var8);
            } else if (var15 != null && var15.getMaxStackSize() == 1 && !var10.isEmpty()) {
               var6.add(var2 + ": " + var10 + " x" + var8);
            }
         }
      }
   }

   private static void walk(Tag var0, int var1, Consumer<CompoundTag> var2) {
      if (var1 <= 24) {
         if (var0 instanceof CompoundTag var3) {
            if (var3.contains("id", 8) && var3.contains("Count", 99)) {
               var2.accept(var3);
            }

            for (String var6 : var3.getAllKeys()) {
               Tag var7 = var3.get(var6);
               if (var7 instanceof CompoundTag || var7 instanceof ListTag) {
                  walk(var7, var1 + 1, var2);
               }
            }
         } else if (var0 instanceof ListTag var4) {
            if (var4.getElementType() != 10 && var4.getElementType() != 9) {
               return;
            }

            for (Tag var9 : var4) {
               walk(var9, var1 + 1, var2);
            }
         }
      }
   }

   private static final class Profile {
      String name = "";
      long dollars;
      long trophies;
      long fp;
      long kills;
      long deaths;
      long level;
      long seconds;
      long seen;
      long coins;
   }
}
