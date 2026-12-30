package com.flpv.diag;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

final class DiagCommands {
   private static final int KEEP = 4000;
   private static final int PER_MINUTE = 120;
   private static final Set<String> ROOTS = Set.of(
      "give",
      "item",
      "loot",
      "clear",
      "gamemode",
      "gm",
      "gmc",
      "gms",
      "gmsp",
      "gma",
      "effect",
      "enchant",
      "experience",
      "xp",
      "summon",
      "kit",
      "op",
      "deop",
      "data",
      "fp",
      "flpv",
      "coins",
      "givecoins",
      "givedollars",
      "givevoucher",
      "donatemat",
      "donatemoney",
      "paymat",
      "orgfund",
      "unitfund",
      "crate",
      "wipe",
      "wipecommand",
      "heal",
      "keepgun",
      "license",
      "ivf",
      "shadedwar",
      "pusk",
      "pbr",
      "convoy",
      "fill",
      "setblock",
      "clone",
      "execute",
      "general",
      "zamgen",
      "commander",
      "supplier",
      "perebiv",
      "ugonka",
      "lumber",
      "machine",
      "kill",
      "function",
      "storm",
      "rent"
   );
   private static final Pattern SECRET = Pattern.compile(
      "(?iu)(?<!\\p{L})(password|passwd|parol\\w*|парол\\p{L}*|token|secret|auth\\w*|login|register|changepass\\w*)(?!\\p{L})"
   );
   private static final Pattern TALK = Pattern.compile("(?i)^(?:fp|flpv)\\s+(?:broadcast|say|chat|report|ticket)\\b.*");
   private final ArrayDeque<DiagCommands.Line> lines = new ArrayDeque<>();
   private final Path file;
   private final Map<String, Long> last = new HashMap<>();
   private long minute;
   private int inMinute;
   private int skipped;

   DiagCommands(Path var1) {
      this.file = var1;
   }

   synchronized void load() {
      if (Files.exists(this.file)) {
         try {
            List var1 = Files.readAllLines(this.file, StandardCharsets.UTF_8);

            for (int var2 = Math.max(0, var1.size() - 4000); var2 < var1.size(); var2++) {
               String[] var3 = ((String)var1.get(var2)).split("\t", 3);
               if (var3.length >= 3) {
                  try {
                     this.lines.add(new DiagCommands.Line(Long.parseLong(var3[0]), var3[1], var3[2]));
                  } catch (NumberFormatException var5) {
                  }
               }
            }

            if (var1.size() > 8000) {
               StringBuilder var7 = new StringBuilder();

               for (DiagCommands.Line var4 : this.lines) {
                  var7.append(var4.at).append('\t').append(var4.who).append('\t').append(var4.text).append('\n');
               }

               Files.writeString(this.file, var7, StandardCharsets.UTF_8);
            }
         } catch (Exception var6) {
            DiagFaults.note("commands.log", var6);
         }
      }
   }

   synchronized String accept(String var1, String var2, long var3) {
      if (var2 == null) {
         return null;
      } else {
         String var5 = var2.startsWith("/") ? var2.substring(1) : var2;
         int var6 = var5.indexOf(32);
         String var7 = (var6 < 0 ? var5 : var5.substring(0, var6)).toLowerCase(Locale.ROOT);
         int var8 = var7.indexOf(58);
         if (var8 >= 0) {
            var7 = var7.substring(var8 + 1);
         }

         if (var6 >= 0 && ROOTS.contains(var7) && !SECRET.matcher(var5).find() && !TALK.matcher(var5).matches()) {
            String var9 = DiagClean.clean(var5, 160).replace('\n', ' ').replace('\t', ' ');
            String var10 = var1 + "|" + DiagErrors.shape(var9);
            Long var11 = this.last.put(var10, var3);
            if (this.last.size() > 500) {
               this.last.clear();
            }

            if (var11 != null
               && var3 - var11 < 10000L
               && this.lines.stream().skip(Math.max(0, this.lines.size() - 20)).anyMatch(var2x -> var2x.who.equals(var1) && var2x.text.equals(var9))) {
               return null;
            } else {
               if (var3 / 60000L != this.minute) {
                  this.minute = var3 / 60000L;
                  this.inMinute = 0;
               }

               if (++this.inMinute > 120) {
                  this.skipped++;
                  return null;
               } else {
                  String var12 = DiagClean.clean(var1, 40).replace('\t', ' ');
                  this.lines.addLast(new DiagCommands.Line(var3, var12, var9));

                  while (this.lines.size() > 4000) {
                     this.lines.pollFirst();
                  }

                  return var3 + "\t" + var12 + "\t" + var9 + "\n";
               }
            }
         } else {
            return null;
         }
      }
   }

   void append(String var1) {
      try {
         Files.createDirectories(this.file.getParent());
         Files.writeString(this.file, var1, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
      } catch (Exception var3) {
         DiagFaults.note("commands.log", var3);
      }
   }

   void write(StringBuilder var1, int var2, int var3) {
      ArrayList<DiagCommands.Line> var4;
      synchronized (this) {
         var4 = new ArrayList<>(this.lines);
      }

      long var5 = System.currentTimeMillis() - var2 * 86400000L;
      var4.removeIf(var2x -> var2x.at < var5);
      HashMap<String, Integer> var7 = new HashMap<>();

      for (DiagCommands.Line var9 : var4) {
         String[] var10 = var9.text.split(" ", 3);
         var7.merge(
            var9.who + ": " + var10[0] + (var10.length <= 2 || !var10[0].equals("fp") && !var10[0].equals("flpv") ? "" : " " + var10[1]), 1, Integer::sum
         );
      }

      var1.append("За ")
         .append(var2)
         .append(" дн. ")
         .append(var4.size())
         .append(" команд (учёт с раунда 243), пропущено по частоте ")
         .append(this.skipped)
         .append(".\nКто что: ");
      var7.entrySet()
         .stream()
         .sorted((var0, var1x) -> (Integer)var1x.getValue() - (Integer)var0.getValue())
         .limit(60L)
         .forEach(var1x -> var1.append((String)var1x.getKey()).append(' ').append(var1x.getValue()).append("; "));
      var1.append("\nПоследние, новые сверху:\n");

      for (int var12 = var4.size() - 1; var12 >= Math.max(0, var4.size() - var3); var12--) {
         var1.append(DiagWatch.STAMP.format(Instant.ofEpochMilli(((DiagCommands.Line)var4.get(var12)).at)))
            .append(" | ")
            .append(((DiagCommands.Line)var4.get(var12)).who)
            .append(" | ")
            .append(((DiagCommands.Line)var4.get(var12)).text)
            .append('\n');
      }
   }

   private record Line(long at, String who, String text) {
   }
}
