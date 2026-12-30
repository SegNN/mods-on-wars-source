package com.flpv.diag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

final class DiagProfile {
   static final int LEVELS = 1;
   static final int ENTITY = 2;
   static final int BLOCK_ENTITY = 4;
   static final int IDLE = 8;
   static final int TICK = 16;
   static final int WAIT = 32;
   private static final DiagProfile.Mark[] MARKS = new DiagProfile.Mark[]{
      new DiagProfile.Mark("MinecraftServer", "m_5705_", "tickServer", null, 16),
      new DiagProfile.Mark("MinecraftServer", "m_5703_", "tickChildren", "тик: прочее", 1),
      new DiagProfile.Mark("MinecraftServer", "m_130012_", "waitUntilNextTick", "между тиками: задачи (пакеты, чанки)", 0),
      new DiagProfile.Mark("MinecraftServer", "m_195514_", "saveEverything", "автосохранение", 0),
      new DiagProfile.Mark("BlockableEventLoop", "m_5667_", "waitForTasks", null, 8),
      new DiagProfile.Mark("ServerLevel", "m_8793_", "tick", "мир: прочее", 0),
      new DiagProfile.Mark("ServerLevel", "m_8647_", "tickNonPassenger", "сущности", 2),
      new DiagProfile.Mark("ServerLevel", "m_8662_", "tickPassenger", "сущности", 2),
      new DiagProfile.Mark("ServerLevel", "m_8714_", "tickChunk", "чанки: случайные тики, снег, молнии", 0),
      new DiagProfile.Mark("ServerLevel", "m_8807_", "runBlockEvents", "события блоков", 0),
      new DiagProfile.Mark("EntityTickList", "m_156910_", "forEach", "сущности", 0),
      new DiagProfile.Mark("PersistentEntitySectionManager", "m_157506_", "tick", "загрузка и выгрузка сущностей", 0),
      new DiagProfile.Mark("Level", "m_46463_", "tickBlockEntities", "блок-сущности", 4),
      new DiagProfile.Mark("LevelTicks", "m_193225_", "tick", "отложенные тики блоков и воды", 0),
      new DiagProfile.Mark("NaturalSpawner", "m_47029_", "spawnForChunk", "спавн мобов", 0),
      new DiagProfile.Mark("ServerChunkCache", "m_201698_", "tick", "чанки: билеты, рассылка", 0),
      new DiagProfile.Mark("ServerChunkCache", "m_7587_", "getChunk", "ОЖИДАНИЕ ЧАНКА (getChunk в тике)", 32),
      new DiagProfile.Mark("ServerConnectionListener", "m_9721_", "tick", "сеть: тик соединений", 0),
      new DiagProfile.Mark("ServerPlayer", "m_9240_", "doTick", "игроки: тик", 0),
      new DiagProfile.Mark("PlayerList", "m_11288_", "tick", "список игроков", 0),
      new DiagProfile.Mark("PlayerList", "m_11302_", "saveAll", "сохранение игроков", 0),
      new DiagProfile.Mark("ServerFunctionManager", "m_136128_", "tick", "функции датапаков", 0),
      new DiagProfile.Mark("ForgeEventFactory", "onPreServerTick", "onPreServerTick", "события тика сервера (моды)", 0),
      new DiagProfile.Mark("ForgeEventFactory", "onPostServerTick", "onPostServerTick", "события тика сервера (моды)", 0),
      new DiagProfile.Mark("ForgeEventFactory", "onPreLevelTick", "onPreLevelTick", "события тика мира (моды)", 0),
      new DiagProfile.Mark("ForgeEventFactory", "onPostLevelTick", "onPostLevelTick", "события тика мира (моды)", 0),
      new DiagProfile.Mark("PacketUtils", "m_263899_", "lambda$ensureRunningOnSameThread$0", "пакеты игроков (игра)", 0)
   };
   private static final Map<String, Map<String, DiagProfile.Frame>> FRAMES = new HashMap<>();
   private static int frameCount;
   private static final int MAX_FRAMES = 80000;
   private static final DiagProfile.Frame MANY = new DiagProfile.Frame(null, "…", "…", "lib:…", null, 0);
   final String title;
   private final int maxNodes;
   private final DiagProfile.Node root = new DiagProfile.Node(null);
   private int nodes;
   private long stamp;
   private int taken;
   private int busy;
   private int waiting;
   private final Map<DiagProfile.Frame, DiagProfile.Stat> methods = new HashMap<>();
   private final Map<String, DiagProfile.Share> owners = new HashMap<>();
   private final Map<String, DiagProfile.Share> packages = new HashMap<>();
   private final Map<String, int[]> phases = new HashMap<>();
   private final Map<String, int[]> dims = new HashMap<>();
   private final Map<String, int[]> phaseOwners = new HashMap<>();
   private final Map<String, int[]> dimPhases = new HashMap<>();
   private final Map<String, int[]> dimOwners = new HashMap<>();
   private final Map<String, int[]> entities = new HashMap<>();
   private final Map<String, int[]> blockEntities = new HashMap<>();
   private final Map<String, int[]> chunkWaits = new HashMap<>();
   private final Map<String, DiagProfile.Frame> dimFrames = new HashMap<>();

   static synchronized DiagProfile.Frame frame(String var0, String var1, String var2) {
      Map var3 = FRAMES.computeIfAbsent(var1, var0x -> new HashMap<>(4));
      DiagProfile.Frame var4 = (DiagProfile.Frame)var3.get(var2);
      if (var4 != null) {
         return var4;
      } else if (frameCount >= 80000) {
         return MANY;
      } else {
         frameCount++;
         String var5 = null;
         int var6 = 0;
         String var7 = var1.substring(var1.lastIndexOf(46) + 1);

         for (DiagProfile.Mark var11 : MARKS) {
            if (var11.cls.equals(var7) && (var11.srg.equals(var2) || var11.name.equals(var2))) {
               var5 = var11.phase;
               var6 = var11.mark;
               break;
            }
         }

         var4 = new DiagProfile.Frame(var0, var1, var2, DiagOwner.of(var0, var1, var2), var5, var6);
         var3.put(var2, var4);
         return var4;
      }
   }

   DiagProfile(String var1, int var2) {
      this.title = var1;
      this.maxNodes = var2;
   }

   synchronized int busy() {
      return this.busy;
   }

   synchronized int taken() {
      return this.taken;
   }

   synchronized double share() {
      return this.taken == 0 ? 0.0 : (double)this.busy / this.taken;
   }

   synchronized double phase(String var1) {
      long var2 = 0L;

      for (Entry var5 : this.phases.entrySet()) {
         if (((String)var5.getKey()).startsWith(var1)) {
            var2 += ((int[])var5.getValue())[0];
         }
      }

      return this.busy == 0 ? 0.0 : (double)var2 / this.busy;
   }

   synchronized String tops(int var1) {
      StringBuilder var2 = new StringBuilder();
      this.methods
         .values()
         .stream()
         .filter(var0 -> var0.self > 0)
         .sorted((var0, var1x) -> Integer.compare(var1x.self, var0.self))
         .limit(var1)
         .forEach(
            var2x -> var2.append(var2.length() == 0 ? "" : ", ")
               .append(var2x.frame.title())
               .append(' ')
               .append(100 * var2x.self / Math.max(1, this.busy))
               .append('%')
         );
      return var2.toString();
   }

   synchronized int nodes() {
      return this.nodes;
   }

   static boolean idle(StackTraceElement[] var0) {
      int var1 = Math.min(8, var0.length);

      for (int var2 = 0; var2 < var1; var2++) {
         if ((frame(var0[var2].getModuleName(), var0[var2].getClassName(), var0[var2].getMethodName()).mark & 8) != 0) {
            for (int var3 = var2 + 1; var3 < var0.length; var3++) {
               int var4 = frame(var0[var3].getModuleName(), var0[var3].getClassName(), var0[var3].getMethodName()).mark;
               if ((var4 & 48) != 0) {
                  return false;
               }
            }

            return true;
         }
      }

      if (var0.length != 0 && parked(var0[0])) {
         for (StackTraceElement var5 : var0) {
            if ((frame(var5.getModuleName(), var5.getClassName(), var5.getMethodName()).mark & 16) != 0) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   static boolean parked(StackTraceElement var0) {
      String var1 = var0.getMethodName();
      String var2 = var0.getClassName();

      return switch (var2) {
         case "jdk.internal.misc.Unsafe", "sun.misc.Unsafe" -> var1.equals("park");
         case "java.lang.Object" -> var1.startsWith("wait");
         case "java.lang.Thread" -> var1.startsWith("sleep") || var1.startsWith("yield");
         default -> false;
      };
   }

   synchronized void idleSample() {
      this.taken++;
   }

   synchronized String add(StackTraceElement[] var1, String var2) {
      this.taken++;
      if (var1.length == 0) {
         return "minecraft";
      } else {
         this.busy++;
         this.stamp++;
         if (parked(var1[0])) {
            this.waiting++;
         }

         DiagProfile.Node var3 = this.root;
         String var4 = null;
         String var5 = null;
         DiagProfile.Frame var6 = null;
         DiagProfile.Frame var7 = null;
         boolean var8 = false;
         int var9 = 0;
         String var10 = null;

         for (int var11 = var1.length - 1; var11 >= 0; var11--) {
            DiagProfile.Frame var12 = frame(var1[var11].getModuleName(), var1[var11].getClassName(), var1[var11].getMethodName());
            var3 = this.step(var3, var12);
            DiagProfile.Stat var13 = this.methods.computeIfAbsent(var12, DiagProfile.Stat::new);
            if (var13.stamp != this.stamp) {
               var13.stamp = this.stamp;
               var13.total++;
            }

            if (var11 == 0) {
               var13.self++;
               var13.line(var1[0].getLineNumber());
            }

            if (var12.phase != null) {
               var4 = var12.phase;
            }

            if (DiagOwner.isMod(var12.owner)) {
               var5 = var12.owner;
               var6 = var12;
               this.share(this.owners, var12.owner).any++;
               if (this.packages.size() < 4000) {
                  this.mark(this.packages, pack(var12.cls));
               }
            } else if (var12.owner.equals("minecraft")) {
               var8 = true;
            }

            if ((var9 & 2) != 0 && !var12.cls.endsWith(".ServerLevel") && !var12.cls.endsWith(".Level")) {
               count(this.entities, simple(var12));
               var9 = 0;
            } else if ((var9 & 4) != 0 && !var12.cls.contains("LevelChunk") && !var12.cls.endsWith(".Level") && !var12.cls.endsWith(".ServerLevel")) {
               count(this.blockEntities, simple(var12));
               var9 = 0;
            }

            if ((var12.mark & 6) != 0) {
               var9 = var12.mark & 6;
            }

            if ((var12.mark & 32) != 0 && var10 == null) {
               var10 = (var6 == null ? "" : var6.owner + " " + var6.title() + " > ") + (var7 == null ? "" : var7.title());
            }

            if (!var12.cls.endsWith(".ServerChunkCache")
               && !var12.cls.endsWith(".Level")
               && !var12.cls.endsWith(".ServerLevel")
               && !var12.cls.endsWith(".LevelReader")
               && !var12.cls.endsWith(".ChunkSource")) {
               var7 = var12;
            }

            if ((var12.mark & 1) != 0 && var2 != null) {
               var3 = this.step(var3, this.dimFrames.computeIfAbsent(var2, var0 -> new DiagProfile.Frame(null, "[" + var0 + "]", "", "minecraft", null, 0)));
            }
         }

         var3.self++;
         if (var5 == null) {
            var5 = var8 ? "minecraft" : "java";
         }

         this.share(this.owners, var5).own++;
         if (var6 != null) {
            DiagProfile.Share var14 = this.packages.get(pack(var6.cls));
            if (var14 != null) {
               var14.own++;
            }
         }

         if (!DiagOwner.isMod(var5)) {
            this.share(this.owners, var5).any++;
         }

         String var15 = var4 == null ? "прочее" : var4;
         count(this.phases, var15);
         count(this.phaseOwners, var15 + "\t" + var5);
         String var16 = var2 == null ? "вне миров" : var2;
         count(this.dims, var16);
         count(this.dimPhases, var16 + "\t" + var15);
         count(this.dimOwners, var16 + "\t" + var5);
         if (var10 != null && var15.startsWith("ОЖИДАНИЕ")) {
            count(this.chunkWaits, var10);
         }

         if (this.nodes > this.maxNodes) {
            this.prune();
         }

         return var5;
      }
   }

   private DiagProfile.Node step(DiagProfile.Node var1, DiagProfile.Frame var2) {
      if (var1.kids == null) {
         var1.kids = new HashMap<>(4);
      }

      DiagProfile.Node var3 = var1.kids.get(var2);
      if (var3 == null) {
         var3 = new DiagProfile.Node(var2);
         var1.kids.put(var2, var3);
         this.nodes++;
      }

      var3.total++;
      return var3;
   }

   private DiagProfile.Share share(Map<String, DiagProfile.Share> var1, String var2) {
      return var1.computeIfAbsent(var2, var0 -> new DiagProfile.Share());
   }

   private void mark(Map<String, DiagProfile.Share> var1, String var2) {
      DiagProfile.Share var3 = this.share(var1, var2);
      if (var3.stamp != this.stamp) {
         var3.stamp = this.stamp;
         var3.any++;
      }
   }

   private static void count(Map<String, int[]> var0, String var1) {
      int[] var2 = (int[])var0.get(var1);
      if (var2 == null) {
         if (var0.size() >= 3000) {
            return;
         }

         var0.put(var1, var2 = new int[1]);
      }

      var2[0]++;
   }

   private static String pack(String var0) {
      int var1 = var0.lastIndexOf(46);
      return var1 < 0 ? var0 : var0.substring(0, var1);
   }

   private static String simple(DiagProfile.Frame var0) {
      return var0.cls.substring(var0.cls.lastIndexOf(46) + 1) + (DiagOwner.isMod(var0.owner) ? " (" + var0.owner + ")" : "");
   }

   private void prune() {
      for (int var1 = Math.max(1, this.busy / 20000); this.nodes > this.maxNodes * 2 / 3; var1 *= 2) {
         this.nodes = pruned(this.root, var1);
      }
   }

   private static int pruned(DiagProfile.Node var0, int var1) {
      if (var0.kids == null) {
         return 0;
      } else {
         var0.kids.values().removeIf(var1x -> var1x.total <= var1);
         if (var0.kids.isEmpty()) {
            var0.kids = null;
            return 0;
         } else {
            int var2 = var0.kids.size();

            for (DiagProfile.Node var4 : var0.kids.values()) {
               var2 += pruned(var4, var1);
            }

            return var2;
         }
      }
   }

   synchronized String cause(double var1) {
      DiagProfile.Node var3 = this.root;
      DiagProfile.Frame var4 = null;
      DiagProfile.Frame var5 = null;
      int var6 = (int)Math.max(1.0, Math.ceil(this.busy * var1));

      while (true) {
         DiagProfile.Node var7 = null;
         if (var3.kids != null) {
            for (DiagProfile.Node var9 : var3.kids.values()) {
               if (var7 == null || var9.total > var7.total) {
                  var7 = var9;
               }
            }
         }

         if (var7 == null || var7.total < var6) {
            DiagProfile.Frame var10 = var4 != null ? var4 : var5;
            return var10 == null ? "разное" : var10.owner + " " + var10.title() + (var4 != null && var5 != null && var5 != var4 ? " > " + var5.title() : "");
         }

         var3 = var7;
         if (!var7.frame.method.isEmpty()) {
            if (!var7.frame.owner.equals("java")) {
               var5 = var7.frame;
            }

            if (DiagOwner.isMod(var7.frame.owner)) {
               var4 = var7.frame;
            }
         }
      }
   }

   synchronized List<String> topOwners(int var1) {
      ArrayList var2 = new ArrayList();
      this.owners
         .entrySet()
         .stream()
         .sorted((var0, var1x) -> Integer.compare(var1x.getValue().own, var0.getValue().own))
         .limit(var1)
         .filter(var0 -> var0.getValue().own > 0)
         .forEach(var2x -> var2.add(var2x.getKey() + " " + pct(var2x.getValue().own, this.busy)));
      return var2;
   }

   static String pct(long var0, long var2) {
      return var2 <= 0L ? "0%" : String.format(Locale.ROOT, "%.1f%%", 100.0 * var0 / var2);
   }

   private static String bar(int var0, int var1) {
      return String.format(Locale.ROOT, "%6.2f%%", var1 <= 0 ? 0.0 : 100.0 * var0 / var1);
   }

   synchronized void write(StringBuilder var1, double var2, int var4, boolean var5) {
      var1.append("Снимков: ")
         .append(this.taken)
         .append(", из них в работе ")
         .append(this.busy)
         .append(" (")
         .append(pct(this.busy, this.taken))
         .append(" времени потока), ждали внутри работы ")
         .append(this.waiting)
         .append(" (")
         .append(pct(this.waiting, this.busy))
         .append(" работы). Узлов дерева ")
         .append(this.nodes)
         .append(".\n");
      if (this.busy != 0) {
         var1.append("\n-- По модам (доля работы: свой = ближайший к вершине стека мод отвечает за время, в стеке = мод был где-то в стеке)\n");
         this.owners
            .entrySet()
            .stream()
            .sorted((var0, var1x) -> Integer.compare(var1x.getValue().own, var0.getValue().own))
            .limit(45L)
            .forEach(
               var2x -> var1.append(bar(var2x.getValue().own, this.busy))
                  .append(" свой ")
                  .append(bar(var2x.getValue().any, this.busy))
                  .append(" в стеке  ")
                  .append(var2x.getKey())
                  .append('\n')
            );
         table(var1, "По фазам тика", this.phases, this.busy, 40);
         table(var1, "Фаза и мод", this.phaseOwners, this.busy, 60);
         table(var1, "По мирам", this.dims, this.busy, 20);
         table(var1, "Мир и фаза", this.dimPhases, this.busy, 50);
         table(var1, "Мир и мод", this.dimOwners, this.busy, 40);
         table(var1, "Сущности: чей tick (класс, где он написан)", this.entities, this.busy, 45);
         table(var1, "Блок-сущности: чей tick", this.blockEntities, this.busy, 30);
         table(var1, "Кто ждал чанк в тике (getChunk с загрузкой)", this.chunkWaits, this.busy, 25);
         var1.append("\n-- По пакетам модов\n");
         this.packages
            .entrySet()
            .stream()
            .sorted((var0, var1x) -> Integer.compare(var1x.getValue().own, var0.getValue().own))
            .limit(60L)
            .forEach(
               var2x -> var1.append(bar(var2x.getValue().own, this.busy))
                  .append(" свой ")
                  .append(bar(var2x.getValue().any, this.busy))
                  .append(" в стеке  ")
                  .append(var2x.getKey())
                  .append('\n')
            );
         ArrayList<DiagProfile.Stat> var6 = new ArrayList<>(this.methods.values());
         var1.append("\n-- Методы по собственному времени (что крутится; строка = где чаще всего)\n");
         var6.sort((var0, var1x) -> Integer.compare(var1x.self, var0.self));

         for (int var7 = 0; var7 < Math.min(90, var6.size()) && ((DiagProfile.Stat)var6.get(var7)).self > 0; var7++) {
            this.method(var1, (DiagProfile.Stat)var6.get(var7));
         }

         var1.append("\n-- Методы модов по полному времени\n");
         var6.sort((var0, var1x) -> Integer.compare(var1x.total, var0.total));
         int var11 = 0;

         for (DiagProfile.Stat var9 : var6) {
            if (DiagOwner.isMod(var9.frame.owner)) {
               if (var11++ >= 120 || var9.total * 1000L < this.busy) {
                  break;
               }

               this.method(var1, var9);
            }
         }

         if (var5) {
            var1.append("\n-- Дерево вызовов (ветви от ")
               .append(String.format(Locale.ROOT, "%.1f", var2 * 100.0))
               .append("% работы; число перед именем = доля работы, s = своё время метода)\n");
            int[] var12 = new int[]{var4};

            for (DiagProfile.Node var10 : this.root.sorted()) {
               this.tree(var1, var10, 0, Math.max(2, (int)Math.ceil(this.busy * var2)), var12);
            }

            if (var12[0] <= 0) {
               var1.append("… дерево обрезано по числу строк\n");
            }
         }
      }
   }

   private void method(StringBuilder var1, DiagProfile.Stat var2) {
      var1.append(bar(var2.self, this.busy))
         .append(" своё ")
         .append(bar(var2.total, this.busy))
         .append(" всего  ")
         .append(var2.frame.owner)
         .append("  ")
         .append(var2.frame.cls)
         .append('.')
         .append(var2.frame.method);
      if (var2.self > 0 && var2.line > 0) {
         var1.append(":").append(var2.line);
      }

      var1.append('\n');
   }

   private static void table(StringBuilder var0, String var1, Map<String, int[]> var2, int var3, int var4) {
      if (!var2.isEmpty()) {
         var0.append("\n-- ").append(var1).append('\n');
         var2.entrySet()
            .stream()
            .sorted((var0x, var1x) -> Integer.compare(((int[])var1x.getValue())[0], ((int[])var0x.getValue())[0]))
            .limit(var4)
            .forEach(
               var2x -> var0.append(bar(((int[])var2x.getValue())[0], var3)).append("  ").append(((String)var2x.getKey()).replace("\t", "  /  ")).append('\n')
            );
      }
   }

   private void tree(StringBuilder var1, DiagProfile.Node var2, int var3, int var4, int[] var5) {
      while (var2.total >= var4 && var5[0]-- > 0) {
         for (int var6 = 0; var6 < var3; var6++) {
            var1.append((char)(var6 % 4 == 3 ? '|' : ' '));
         }

         var1.append(String.format(Locale.ROOT, "%.1f", 100.0 * var2.total / this.busy));
         if (var2.self * 200L >= this.busy) {
            var1.append(" s").append(String.format(Locale.ROOT, "%.1f", 100.0 * var2.self / this.busy));
         }

         var1.append(' ');
         if (var2.frame.method.isEmpty()) {
            var1.append(var2.frame.cls);
         } else {
            if (DiagOwner.isMod(var2.frame.owner)) {
               var1.append('*').append(var2.frame.owner).append(' ');
            }

            var1.append(var2.frame.title());
         }

         var1.append('\n');
         List<DiagProfile.Node> var10 = var2.sorted();
         int var7 = 0;

         for (DiagProfile.Node var9 : var10) {
            if (var9.total >= var4) {
               var7++;
            }
         }

         if (var7 != 1) {
            for (DiagProfile.Node var12 : var10) {
               this.tree(var1, var12, var3 + 1, var4, var5);
            }

            return;
         }

         var2 = (DiagProfile.Node)var10.get(0);
      }
   }

   synchronized void writeTree(StringBuilder var1, double var2, int var4) {
      int[] var5 = new int[]{var4};

      for (DiagProfile.Node var7 : this.root.sorted()) {
         this.tree(var1, var7, 1, Math.max(1, (int)Math.ceil(this.busy * var2)), var5);
      }
   }

   static final class Frame {
      final String cls;
      final String method;
      final String module;
      final String owner;
      final String phase;
      final int mark;

      Frame(String var1, String var2, String var3, String var4, String var5, int var6) {
         this.module = var1;
         this.cls = var2;
         this.method = var3;
         this.owner = var4;
         this.phase = var5;
         this.mark = var6;
      }

      String title() {
         int var1 = this.cls.lastIndexOf(46);
         return (var1 < 0 ? this.cls : this.cls.substring(var1 + 1)) + "." + this.method;
      }
   }

   private record Mark(String cls, String srg, String name, String phase, int mark) {
   }

   static final class Node {
      final DiagProfile.Frame frame;
      int total;
      int self;
      Map<DiagProfile.Frame, DiagProfile.Node> kids;

      Node(DiagProfile.Frame var1) {
         this.frame = var1;
      }

      List<DiagProfile.Node> sorted() {
         if (this.kids == null) {
            return List.of();
         } else {
            ArrayList<DiagProfile.Node> var1 = new ArrayList<>(this.kids.values());
            var1.sort((var0, var1x) -> Integer.compare(var1x.total, var0.total));
            return var1;
         }
      }
   }

   static final class Share {
      int own;
      int any;
      private long stamp;
   }

   static final class Stat {
      final DiagProfile.Frame frame;
      int self;
      int total;
      private long stamp;
      private int line;
      private int votes;

      Stat(DiagProfile.Frame var1) {
         this.frame = var1;
      }

      private void line(int var1) {
         if (var1 > 0) {
            if (var1 == this.line) {
               this.votes++;
            } else if (--this.votes < 0) {
               this.line = var1;
               this.votes = 1;
            }
         }
      }
   }
}
