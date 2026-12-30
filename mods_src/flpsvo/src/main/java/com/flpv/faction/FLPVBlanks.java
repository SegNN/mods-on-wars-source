package com.flpv.faction;

import com.flpv.apps.FLPVJson;
import com.flpv.data.FLPVTeam;
import com.flpv.economy.FLPVFines;
import com.flpv.entity.FLPVDummyEntity;
import com.flpv.kpz.FLPVKpz;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class FLPVBlanks {
   public static final int KIND_DETENTION = 0;
   public static final int KIND_FINE = 1;
   public static final int CAP = 500;
   public static final int MAX_NAME = 40;
   public static final int MAX_REASON = 120;
   public static final int MAX_ARTICLE = 60;
   public static final int MAX_NOTES = 200;
   private static final Map<String, List<FLPVBlanks.Blank>> BLANKS = new HashMap<>();
   private static int nextId = 1;
   private static boolean loaded;
   private static long testNow = -1L;
   public static final String APP = "blank";
   public static final int C_DETAIN = 1;
   public static final int C_FINE = 2;
   private static final double REACH_SQR = 16.0;

   private FLPVBlanks() {
   }

   public static void setNowForTests(long var0) {
      testNow = var0;
   }

   private static Path file() {
      return FLPVJson.dir().resolve("blanks.json");
   }

   private static synchronized void ensureLoaded() {
      if (!loaded) {
         loaded = true;
         FLPVBlanks.FileState var0 = FLPVJson.read(file(), FLPVBlanks.FileState.class);
         if (var0 != null) {
            nextId = Math.max(1, var0.nextId);
            if (var0.teams != null) {
               BLANKS.putAll(var0.teams);
            }
         }
      }
   }

   private static void save() {
      FLPVBlanks.FileState var0 = new FLPVBlanks.FileState();
      var0.nextId = nextId;

      for (Entry var2 : BLANKS.entrySet()) {
         var0.teams.put((String)var2.getKey(), new ArrayList<>((Collection<? extends FLPVBlanks.Blank>)var2.getValue()));
      }

      FLPVJson.write(file(), var0, false);
   }

   public static synchronized void resetForTests() {
      loaded = true;
      BLANKS.clear();
      nextId = 1;
      testNow = -1L;
      save();
   }

   public static String clean(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         String var2 = var0.replaceAll("[§&\\p{Cntrl}]", " ").replaceAll("\\s{2,}", " ").trim();
         return var2.length() > var1 ? var2.substring(0, var1).trim() : var2;
      }
   }

   public static synchronized FLPVBlanks.Blank record(FLPVTeam var0, FLPVBlanks.Blank var1) {
      if (var0 != null && var0.isPlayable() && var1 != null) {
         ensureLoaded();
         FLPVBlanks.Blank var2 = new FLPVBlanks.Blank();
         var2.id = nextId++;
         var2.ts = testNow >= 0L ? testNow : System.currentTimeMillis();
         var2.team = var0.configName();
         var2.kind = var1.kind == 1 ? 1 : 0;
         var2.subject = clean(var1.subject, 32);
         var2.subjectWritten = clean(var1.subjectWritten, 40);
         var2.officer = clean(var1.officer, 32);
         var2.officerWritten = clean(var1.officerWritten, 40);
         var2.reason = clean(var1.reason, 120);
         var2.article = clean(var1.article, 60);
         var2.notes = clean(var1.notes, 200);
         var2.minutes = Math.max(0, var1.minutes);
         var2.amount = Math.max(0, var1.amount);
         List var3 = BLANKS.computeIfAbsent(var0.configName(), var0x -> new ArrayList<>());
         var3.add(var2);

         while (var3.size() > 500) {
            var3.remove(0);
         }

         save();
         return var2;
      } else {
         return null;
      }
   }

   public static synchronized List<FLPVBlanks.Blank> latest(FLPVTeam var0, int var1, int var2) {
      ensureLoaded();
      ArrayList var3 = new ArrayList();
      if (var0 != null && var0.isPlayable()) {
         List var4 = BLANKS.get(var0.configName());
         if (var4 == null) {
            return var3;
         } else {
            for (int var5 = var4.size() - 1; var5 >= 0 && var3.size() < var1; var5--) {
               if (var2 < 0 || ((FLPVBlanks.Blank)var4.get(var5)).kind == var2) {
                  var3.add((FLPVBlanks.Blank)var4.get(var5));
               }
            }

            return var3;
         }
      } else {
         return var3;
      }
   }

   private static FLPVBlanks.Blank readForm(FriendlyByteBuf var0) {
      FLPVBlanks.Blank var1 = new FLPVBlanks.Blank();
      var1.subjectWritten = var0.readUtf(40);
      var1.reason = var0.readUtf(120);
      var1.article = var0.readUtf(60);
      var1.officerWritten = var0.readUtf(40);
      var1.notes = var0.readUtf(200);
      if (var0.isReadable()) {
         var1.partner = var0.readUtf(40);
      }

      return var1;
   }

   public static void handle(ServerPlayer var0, int var1, FriendlyByteBuf var2) {
      if (var1 == 1 || var1 == 2) {
         int var3 = var2.readInt();
         int var4 = var2.readInt();
         FLPVBlanks.Blank var5 = readForm(var2);
         if (var0.isAlive()) {
            if (FLPVKpz.isCuffed(var0.getUUID())) {
               var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Вы в наручниках: взаимодействовать нельзя."));
            } else {
               Entity var6 = var0.level().getEntity(var3);
               if (var6 != null && var6.isAlive() && var6 != var0) {
                  if (var0.distanceToSqr(var6) > 16.0) {
                     var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Игрок находится слишком далеко (макс. 3 блока)."));
                  } else if (var1 == 1) {
                     if (var6 instanceof ServerPlayer var10) {
                        String var12 = FLPVKpz.jail(var0, var10, var4, var5);
                        if (var12 != null) {
                           var0.sendSystemMessage(Component.literal("§c[КПЗ] " + var12));
                        } else {
                           var0.sendSystemMessage(
                              Component.literal("§a[КПЗ] " + var10.getGameProfile().getName() + " заключён на " + var4 + " мин. Бланк внесён в журнал фракции.")
                           );
                        }
                     } else {
                        var0.sendSystemMessage(Component.literal("§c[КПЗ] Цель не найдена."));
                     }
                  } else {
                     ServerPlayer var7 = var6 instanceof ServerPlayer var8 ? var8 : null;
                     String var11 = var7 != null
                        ? var7.getGameProfile().getName()
                        : (var6 instanceof FLPVDummyEntity var9 ? var9.getSkinName() : var6.getName().getString());
                     String var13 = FLPVFines.issue(var0, var7, var11, var4, var5);
                     if (var13 != null) {
                        var0.sendSystemMessage(Component.literal("§c[Взаимодействие] " + var13));
                     }
                  }
               } else {
                  var0.sendSystemMessage(Component.literal("§c[Взаимодействие] Цель не найдена или недоступна."));
               }
            }
         }
      }
   }

   public static String summary(FLPVBlanks.Blank var0) {
      StringBuilder var1 = new StringBuilder();
      if (var0.kind == 1) {
         var1.append(var0.amount).append("$");
      } else {
         var1.append(var0.minutes).append(" мин.");
      }

      var1.append(" - ").append(var0.reason);
      if (!var0.article.isEmpty()) {
         var1.append(" (").append(var0.article).append(")");
      }

      return var1.toString();
   }

   public static final class Blank {
      public int id;
      public long ts;
      public String team = "";
      public int kind;
      public String subject = "";
      public String subjectWritten = "";
      public String officer = "";
      public String officerWritten = "";
      public String reason = "";
      public String article = "";
      public String notes = "";
      public int minutes;
      public int amount;
      public String partner = "";
   }

   private static final class FileState {
      int nextId = 1;
      Map<String, List<FLPVBlanks.Blank>> teams = new HashMap<>();
   }
}
