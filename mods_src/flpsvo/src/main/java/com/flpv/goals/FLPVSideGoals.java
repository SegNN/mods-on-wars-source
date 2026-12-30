package com.flpv.goals;

import com.flpv.FLPV;
import com.flpv.apps.FLPVApps;
import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.faction.FLPVFactionApp;
import com.flpv.org.FLPVOrgs;
import com.flpv.server.FLPVTeams;
import com.flpv.server.admin.FLPVActionLog;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class FLPVSideGoals {
   public static final String APP = "goal";
   public static final int C_STATE = 1;
   public static final int C_ADD = 2;
   public static final int C_REMOVE = 3;
   public static final int S_STATE = 1;
   public static final int S_RESULT = 2;
   public static final int KIND_MONEY = 0;
   public static final int KIND_MATERIALS = 1;
   public static final int MAX_GOALS = 3;
   public static final int TEXT_MAX = 60;
   public static final long LIFETIME_MS = 604800000L;
   public static final long DONE_SHOWN_MS = 43200000L;
   public static final long MONEY_MAX = 10000000L;
   public static final long MATERIALS_MAX = 1000000L;
   private static final long ACTION_PAUSE_MS = 1500L;
   private static FLPVSideGoals.Store store;
   private static final Map<UUID, Long> LAST_ACT = new HashMap<>();
   private static final List<FLPVSideGoals.Goal> REACHED = new ArrayList<>();
   private static long testNow = -1L;
   private static int ticks;

   private FLPVSideGoals() {
   }

   private static long now() {
      return testNow >= 0L ? testNow : System.currentTimeMillis();
   }

   private static Path file() {
      return FLPVJson.dir().resolve("side_goals.json");
   }

   private static synchronized FLPVSideGoals.Store store() {
      if (store == null) {
         FLPVSideGoals.Store var0 = FLPVJson.read(file(), FLPVSideGoals.Store.class);
         if (var0 == null) {
            var0 = new FLPVSideGoals.Store();
         }

         if (var0.goals == null) {
            var0.goals = new ArrayList<>();
         }

         var0.goals.removeIf(var0x -> var0x == null || var0x.side == null || var0x.side.isEmpty());

         for (FLPVSideGoals.Goal var2 : var0.goals) {
            if (var2.text == null) {
               var2.text = "";
            }

            if (var2.author == null) {
               var2.author = "";
            }

            var0.nextId = Math.max(var0.nextId, var2.id + 1);
         }

         store = var0;
      }

      return store;
   }

   private static synchronized void save() {
      FLPVJson.write(file(), store(), true);
   }

   public static String sideOf(ServerPlayer var0) {
      if (var0 == null) {
         return null;
      } else {
         FLPVOrgs.Org var1 = FLPVOrgs.of(var0.getUUID());
         if (var1 != null && var1.isPmc()) {
            return "org:" + var1.id;
         } else {
            FLPVTeam var2 = FLPVTeams.teamOf(var0);
            return var2.isPlayable() ? var2.configName() : null;
         }
      }
   }

   static String labelOf(String var0) {
      if (var0 == null) {
         return "";
      } else if (var0.startsWith("org:")) {
         FLPVOrgs.Org var5 = FLPVOrgs.byId(var0.substring(4));
         return var5 == null ? "ЧВК" : "ЧВК " + var5.name;
      } else {
         for (FLPVTeam var4 : FLPVTeam.values()) {
            if (var4.isPlayable() && var4.configName().equals(var0)) {
               return var4.label();
            }
         }

         return var0;
      }
   }

   public static boolean canManage(ServerPlayer var0) {
      String var1 = sideOf(var0);
      if (var1 == null) {
         return false;
      } else if (var0.hasPermissions(2)) {
         return true;
      } else {
         return var1.startsWith("org:") ? FLPVOrgs.commands(var0.getUUID()) : FLPVFactionApp.isLeader(var0);
      }
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      switch (var1) {
         case 1:
            send(var0);
            break;
         case 2:
            byte var3 = var2.readByte();
            long var4 = var2.readLong();
            String var6 = var2.readUtf(240);
            answer(var0, add(var0, var3, var4, var6));
            break;
         case 3:
            answer(var0, remove(var0, var2.readInt()));
      }
   }

   private static void answer(ServerPlayer var0, String var1) {
      FLPVApps.send(var0, "goal", 2, var1x -> {
         var1x.writeBoolean(var1 == null);
         var1x.writeUtf(var1 == null ? "Готово" : var1, 160);
      });
      send(var0);
   }

   public static void send(ServerPlayer var0) {
      String var1 = sideOf(var0);
      boolean var2 = canManage(var0);
      List<FLPVSideGoals.Goal> var3 = var1 == null ? List.of() : goalsOf(var1);
      long var4 = now();
      FLPVApps.send(var0, "goal", 1, var5 -> {
         var5.writeBoolean(var1 != null);
         if (var1 != null) {
            var5.writeUtf(labelOf(var1), 48);
            var5.writeBoolean(var2);
            var5.writeBoolean(var1.startsWith("org:"));
            var5.writeVarInt(var3.size());

            for (FLPVSideGoals.Goal var7 : var3) {
               var5.writeInt(var7.id);
               var5.writeUtf(var7.text, 120);
               var5.writeByte(var7.kind);
               var5.writeLong(var7.target);
               var5.writeLong(var7.progress);
               var5.writeLong(Math.max(0L, var7.expiresAt - var4));
               var5.writeBoolean(var7.doneAt > 0L);
            }
         }
      });
   }

   public static synchronized List<FLPVSideGoals.Goal> goalsOf(String var0) {
      ArrayList var1 = new ArrayList();
      ArrayList var2 = new ArrayList();
      long var3 = now();

      for (FLPVSideGoals.Goal var6 : store().goals) {
         if (var6.side.equals(var0)) {
            if (var6.doneAt > 0L) {
               if (var3 - var6.doneAt < 43200000L) {
                  var2.add(copy(var6));
               }
            } else if (var6.expiresAt > var3) {
               var1.add(copy(var6));
            }
         }
      }

      var1.addAll(var2);
      return var1;
   }

   private static FLPVSideGoals.Goal copy(FLPVSideGoals.Goal var0) {
      FLPVSideGoals.Goal var1 = new FLPVSideGoals.Goal();
      var1.id = var0.id;
      var1.side = var0.side;
      var1.text = var0.text;
      var1.kind = var0.kind;
      var1.target = var0.target;
      var1.progress = var0.progress;
      var1.createdAt = var0.createdAt;
      var1.expiresAt = var0.expiresAt;
      var1.doneAt = var0.doneAt;
      var1.author = var0.author;
      return var1;
   }

   private static synchronized boolean tooFast(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      Long var3 = LAST_ACT.get(var0.getUUID());
      if (var3 != null && var1 - var3 < 1500L) {
         return true;
      } else {
         LAST_ACT.put(var0.getUUID(), var1);
         return false;
      }
   }

   public static String cleanText(String var0) {
      if (var0 == null) {
         return "";
      } else {
         StringBuilder var1 = new StringBuilder();
         boolean var2 = false;

         for (int var3 = 0; var3 < var0.length(); var3++) {
            char var4 = var0.charAt(var3);
            if (var4 != 167 && !Character.isISOControl(var4) && !Character.isSurrogate(var4)) {
               if (Character.isWhitespace(var4)) {
                  var2 = var1.length() > 0;
               } else {
                  if (var2) {
                     var1.append(' ');
                  }

                  var2 = false;
                  var1.append(var4);
                  if (var1.length() >= 60) {
                     break;
                  }
               }
            }
         }

         return var1.toString().trim();
      }
   }

   public static String add(ServerPlayer var0, int var1, long var2, String var4) {
      String var5 = sideOf(var0);
      if (var5 == null) {
         return "Вы не состоите в стороне.";
      } else if (!canManage(var0)) {
         return "Цели ставит только лидер стороны или его заместитель.";
      } else if (tooFast(var0)) {
         return "Не так быстро.";
      } else if (var1 != 0 && var1 != 1) {
         return "Выберите: деньги или трофеи.";
      } else {
         long var6 = var1 == 0 ? 10000000L : 1000000L;
         if (var2 >= 1L && var2 <= var6) {
            String var8 = cleanText(var4);
            if (var8.length() < 3) {
               return "Напишите цель (от 3 до 60 символов).";
            } else {
               FLPVSideGoals.Goal var9;
               synchronized (FLPVSideGoals.class) {
                  long var11 = now();
                  int var13 = 0;

                  for (FLPVSideGoals.Goal var15 : store().goals) {
                     if (var15.side.equals(var5) && var15.doneAt == 0L && var15.expiresAt > var11) {
                        var13++;
                     }
                  }

                  if (var13 >= 3) {
                     return "У стороны уже 3 цели: удалите одну.";
                  }

                  var9 = new FLPVSideGoals.Goal();
                  var9.id = store().nextId++;
                  var9.side = var5;
                  var9.text = var8;
                  var9.kind = var1;
                  var9.target = var2;
                  var9.createdAt = var11;
                  var9.expiresAt = var11 + 604800000L;
                  var9.author = var0.getGameProfile().getName();
                  store().goals.add(var9);
                  save();
               }

               tellSide(
                  var0.server,
                  var5,
                  "§6[Цели стороны] §f" + var9.author + " поставил цель: §e«" + var8 + "» §7(" + var2 + (var1 == 0 ? " $" : " троф.") + ", 7 дней)",
                  false
               );
               FLPVActionLog.log(var9.author, "Цели стороны", "новая цель", labelOf(var5) + ": «" + var8 + "» " + var2 + (var1 == 0 ? " $" : " троф."));
               return null;
            }
         } else {
            return "Сумма от 1 до " + var6 + ".";
         }
      }
   }

   public static String remove(ServerPlayer var0, int var1) {
      String var2 = sideOf(var0);
      if (var2 == null || !canManage(var0)) {
         return "Удалять цели может только лидер стороны или его заместитель.";
      } else if (tooFast(var0)) {
         return "Не так быстро.";
      } else {
         FLPVSideGoals.Goal var3 = null;
         synchronized (FLPVSideGoals.class) {
            for (FLPVSideGoals.Goal var6 : store().goals) {
               if (var6.id == var1 && var6.side.equals(var2)) {
                  var3 = var6;
               }
            }

            if (var3 == null) {
               return "Цель уже снята.";
            }

            store().goals.remove(var3);
            save();
         }

         FLPVActionLog.log(var0.getGameProfile().getName(), "Цели стороны", "цель снята", labelOf(var2) + ": «" + var3.text + "»");
         return null;
      }
   }

   public static void onSideDeposit(FLPVTeam var0, long var1, long var3) {
      if (var0 != null && var0.isPlayable()) {
         progress(var0.configName(), var1, var3);
      }
   }

   public static void onSideTaken(FLPVTeam var0, long var1, long var3) {
      if (var0 != null && var0.isPlayable()) {
         taken(var0.configName(), var1, var3);
      }
   }

   public static void onOrgTaken(FLPVOrgs.Org var0, long var1, long var3) {
      if (var0 != null && var0.isPmc()) {
         taken("org:" + var0.id, var1, var3);
      }
   }

   private static synchronized void taken(String var0, long var1, long var3) {
      long var5 = now();
      boolean var7 = false;

      for (FLPVSideGoals.Goal var9 : store().goals) {
         if (var9.side.equals(var0) && var9.doneAt <= 0L && var9.expiresAt > var5 && var9.progress > 0L) {
            long var10 = Math.min(var9.progress, Math.max(0L, var9.kind == 0 ? var1 : var3));
            if (var10 > 0L) {
               var9.progress -= var10;
               var7 = true;
            }
         }
      }

      if (var7) {
         save();
      }
   }

   public static void onOrgDeposit(FLPVOrgs.Org var0, long var1, long var3) {
      if (var0 != null && var0.isPmc()) {
         progress("org:" + var0.id, var1, var3);
      }
   }

   static synchronized void progress(String var0, long var1, long var3) {
      if (var1 > 0L || var3 > 0L) {
         long var5 = now();
         boolean var7 = false;

         for (FLPVSideGoals.Goal var9 : store().goals) {
            if (var9.side.equals(var0) && var9.doneAt <= 0L && var9.expiresAt > var5) {
               long var10 = var9.kind == 0 ? var1 : var3;
               if (var10 > 0L) {
                  var9.progress = Math.min(var9.target, var9.progress + var10);
                  var7 = true;
                  if (var9.progress >= var9.target) {
                     var9.doneAt = var5;
                     REACHED.add(copy(var9));
                  }
               }
            }
         }

         if (var7) {
            save();
         }
      }
   }

   private static void tellSide(MinecraftServer var0, String var1, String var2, boolean var3) {
      if (var0 != null) {
         for (ServerPlayer var5 : var0.getPlayerList().getPlayers()) {
            if (var1.equals(sideOf(var5))) {
               var5.sendSystemMessage(Component.literal(var2));
               if (var3) {
                  var5.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 0.7F, 1.0F);
               }
            }
         }
      }
   }

   public static void process(MinecraftServer var0, boolean var1) {
      boolean var3 = false;
      ArrayList<FLPVSideGoals.Goal> var2;
      synchronized (FLPVSideGoals.class) {
         var2 = new ArrayList<>(REACHED);
         REACHED.clear();
         if (var1) {
            long var5 = now();
            var3 = store().goals.removeIf(var2x -> var2x.doneAt > 0L ? var5 - var2x.doneAt >= 43200000L : var2x.expiresAt <= var5);
            if (var3) {
               save();
            }
         }
      }

      for (FLPVSideGoals.Goal var11 : var2) {
         tellSide(
            var0,
            var11.side,
            "§6[Цели стороны] §aЦель стороны выполнена: §e«" + var11.text + "» §7(" + var11.target + (var11.kind == 0 ? " $" : " троф.") + ")",
            true
         );
         FLPVActionLog.log("сторона", "Цели стороны", "цель выполнена", labelOf(var11.side) + ": «" + var11.text + "»");
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent var0) {
      if (var0.phase == Phase.END && ++ticks % 20 == 0) {
         try {
            process(var0.getServer(), ticks % 1200 == 0);
         } catch (Throwable var2) {
            FLPV.LOGGER.warn("Side goals: tick failed: {}", var2.toString());
         }
      }
   }

   public static synchronized void testReset() {
      store = new FLPVSideGoals.Store();
      LAST_ACT.clear();
      REACHED.clear();
      testNow = -1L;
   }

   public static synchronized void testResetRate() {
      LAST_ACT.clear();
   }

   public static synchronized void testSetNow(long var0) {
      testNow = var0;
   }

   public static synchronized int reachedPendingForTests() {
      return REACHED.size();
   }

   public static String describe(FLPVSideGoals.Goal var0) {
      return String.format(Locale.ROOT, "#%d %s %d/%d %s", var0.id, var0.text, var0.progress, var0.target, var0.kind == 0 ? "$" : "троф");
   }

   public static final class Goal {
      public int id;
      public String side = "";
      public String text = "";
      public int kind;
      public long target;
      public long progress;
      public long createdAt;
      public long expiresAt;
      public long doneAt;
      public String author = "";
   }

   private static final class Store {
      int version = 1;
      int nextId = 1;
      List<FLPVSideGoals.Goal> goals = new ArrayList<>();
   }
}
