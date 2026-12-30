package com.flpv.diag;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DiagClean {
   private static final Pattern IP4 = Pattern.compile("(?<![\\d.])(?:\\d{1,3}\\.){3}\\d{1,3}(?::\\d{1,5})?(?![\\d.])");
   private static final Pattern IP6 = Pattern.compile("(?<![0-9A-Fa-f:.])\\[?(?:[0-9A-Fa-f]{1,4}:){3,7}[0-9A-Fa-f:]{0,20}]?(?::\\d{1,5})?");
   private static final Pattern HOME = Pattern.compile("(?i)((?:[a-z]:)?[\\\\/]+(?:users|home|documents and settings)[\\\\/]+)[^\\\\/\\r\\n\"'<>|]+");
   private static final Pattern SECRET = Pattern.compile(
      "(?i)(access_?token|token|secret|password|passwd|parol|пароль|api_?key|authorization|bearer|session_?id|session)(\"?\\s*[=:]\\s*\"?|(?<=bearer)\\s+)[^\\s\"',;]+"
   );
   private static final Pattern LONG = Pattern.compile("(?=[A-Za-z_\\-]*\\d)[A-Za-z0-9_\\-]{44,}(?:\\.[A-Za-z0-9_\\-]{8,})*");
   private static final Pattern ADDRESS = Pattern.compile("0x[0-9a-fA-F]{6,}");
   private static final Pattern COMPILED = Pattern.compile("^[Jj] .*?([\\w.$/]+\\.[\\w$<>]+)\\(");
   private static final Pattern CONTROL = Pattern.compile("[\\p{Cntrl}&&[^\\n\\t]]|§.");

   private DiagClean() {
   }

   public static String clean(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         if (var0.length() > var1 * 4L + 4000L) {
            var0 = var0.substring(0, var1 * 4 + 4000);
         }

         var0 = CONTROL.matcher(var0).replaceAll("");
         var0 = HOME.matcher(var0).replaceAll("$1*");
         var0 = SECRET.matcher(var0).replaceAll("$1=<скрыто>");
         var0 = IP4.matcher(var0).replaceAll("<адрес>");
         if (var0.indexOf(58) >= 0) {
            var0 = IP6.matcher(var0).replaceAll("<адрес>");
         }

         var0 = LONG.matcher(var0).replaceAll("<длинное>");
         return var0.length() > var1 ? var0.substring(0, var1) + "…" : var0;
      }
   }

   static String address(String var0) {
      var0 = HOME.matcher(var0).replaceAll("$1*");
      var0 = SECRET.matcher(var0).replaceAll("$1=<скрыто>");
      var0 = IP4.matcher(var0).replaceAll("<адрес>");
      return var0.indexOf(58) >= 0 ? IP6.matcher(var0).replaceAll("<адрес>") : var0;
   }

   private static String after(String var0, String var1) {
      int var2 = var0.indexOf(var1);
      return var2 < 0 ? null : var0.substring(var2 + var1.length()).trim();
   }

   public static DiagClean.Digest game(List<String> var0) {
      DiagClean.Digest var1 = new DiagClean.Digest();
      var1.kind = "crash";
      StringBuilder var2 = new StringBuilder();
      StringBuilder var3 = new StringBuilder();
      StringBuilder var4 = new StringBuilder();
      byte var5 = 0;
      int var6 = 0;

      for (String var8 : var0) {
         if (var5 == 0) {
            String var21;
            if ((var21 = after(var8, "Description:")) != null) {
               var1.title = var21;
               var5 = 1;
            }
         } else if (var5 == 1) {
            if (!var8.isBlank()) {
               var1.error = var8.trim();
               var5 = 2;
            }
         } else {
            if (var5 == 2) {
               if (var8.startsWith("A detailed walkthrough") || var8.startsWith("-- ")) {
                  var5 = 3;
               } else if (!var8.isBlank() && var6 < 60) {
                  var2.append(var8.trim()).append('\n');
                  var6++;
               }

               if (var5 == 2) {
                  continue;
               }
            }

            String var9;
            if ((var9 = after(var8, "Screen name:")) != null && var1.screen.isEmpty()) {
               var1.screen = var9;
            } else if ((var9 = after(var8, "Overlay name:")) != null && !var9.equals("~~NONE~~") && var1.screen.isEmpty()) {
               var1.screen = "overlay " + var9;
            } else if ((var9 = after(var8, "Graphics card #0 name:")) != null) {
               var4.append(var9).append("; ");
            } else if ((var9 = after(var8, "Graphics card #1 name:")) != null) {
               var4.append(var9).append("; ");
            } else if ((var9 = after(var8, "Backend API:")) != null) {
               var4.append(var9).append("; ");
            } else if ((var9 = after(var8, "Memory:")) != null) {
               var3.append("память ").append(var9).append("; ");
            } else if ((var9 = after(var8, "Operating System:")) != null) {
               var3.append(var9).append("; ");
            } else if ((var9 = after(var8, "Java Version:")) != null) {
               var3.append("java ").append(var9).append("; ");
            } else if ((var9 = after(var8, "Virtual memory max (MB):")) != null) {
               var3.append("вирт. память ").append(var9).append(" МБ; ");
            } else if ((var9 = after(var8, "Virtual memory used (MB):")) != null) {
               var3.append("занято ").append(var9).append(" МБ; ");
            } else if ((var9 = after(var8, "Memory slots total (MB):")) != null) {
               var3.append("ОЗУ ").append(var9).append(" МБ; ");
            } else if ((var9 = after(var8, "Window size:")) != null) {
               var3.append("окно ").append(var9).append("; ");
            }
         }
      }

      var1.stack = var2.toString();
      var1.gpu = var4.toString();
      var1.info = var3.toString();
      return var1;
   }

   public static DiagClean.Digest jvm(List<String> var0) {
      DiagClean.Digest var1 = new DiagClean.Digest();
      var1.kind = "jvm";
      StringBuilder var2 = new StringBuilder();
      StringBuilder var3 = new StringBuilder();
      StringBuilder var4 = new StringBuilder();
      boolean var5 = false;
      boolean var6 = false;
      int var7 = 0;

      for (String var9 : var0) {
         String var10 = var9.trim();
         if (var10.startsWith("VM Arguments")
            || var10.startsWith("Environment Variables")
            || var10.startsWith("java_command")
            || var10.startsWith("jvm_args")
            || var10.startsWith("Command Line")) {
            var5 = false;
         } else if (var10.startsWith("#")) {
            String var11 = var10.substring(1).trim();
            if (var6 && !var11.isEmpty()) {
               var1.error = var11;
               var6 = false;
            } else if (var11.startsWith("Problematic frame")) {
               var6 = true;
            } else if (!var1.title.isEmpty()
               || !var11.startsWith("EXCEPTION")
                  && !var11.startsWith("SIG")
                  && !var11.startsWith("Internal Error")
                  && !var11.startsWith("There is insufficient memory")
                  && !var11.contains("Out of Memory Error")) {
               if (var11.startsWith("Native memory allocation") || var11.startsWith("JRE version") || var11.startsWith("Java VM:")) {
                  var4.append(var11).append("; ");
               }
            } else {
               var1.title = var11;
            }
         } else if (var10.startsWith("Current thread")) {
            var3.append(var10).append("; ");
         } else if (var10.startsWith("Native frames") || var10.startsWith("Java frames") || var10.startsWith("Stack:")) {
            var5 = true;
            var2.append(var10).append('\n');
         } else if (var10.isEmpty()) {
            var5 = false;
         } else if (var5 && var7 < 60) {
            var2.append(var10).append('\n');
            var7++;
         } else if (var10.startsWith("Memory:") || var10.startsWith("CPU:") || var10.startsWith("TotalPageFile")) {
            var3.append(var10).append("; ");
         }
      }

      var1.stack = var2.toString();
      var1.info = var4 + var3.toString();
      return var1;
   }

   public static DiagClean.Digest checked(DiagClean.Digest var0) {
      var0.kind = var0.kind != null && List.of("crash", "jvm", "fault", "gone").contains(var0.kind) ? var0.kind : "crash";
      var0.ago = Math.max(0L, Math.min(var0.ago, 2592000L));
      var0.title = clean(var0.title, 200);
      var0.error = clean(var0.error, 400);
      var0.stack = clean(var0.stack, 5200);
      var0.screen = clean(var0.screen, 160);
      var0.gpu = clean(var0.gpu, 300);
      var0.info = clean(var0.info, 500);
      return var0;
   }

   public static String key(String var0, String var1) {
      var0 = ADDRESS.matcher(var0).replaceAll("0x");
      int var2 = var0.indexOf(58);
      StringBuilder var3 = new StringBuilder(var2 > 0 ? var0.substring(0, var2) : var0);
      ArrayList var4 = new ArrayList();
      int var5 = 0;

      for (String var9 : var1.split("\n")) {
         String var10 = var9.trim();
         if (var10.startsWith("Caused by")) {
            var3.append(" <- ").append(var10.length() > 90 ? var10.substring(0, 90) : var10);
         } else if (var10.startsWith("at ") || var10.startsWith("C ") || var10.startsWith("C  ") || var10.startsWith("j ") || var10.startsWith("J ")) {
            String var11 = var10.replaceAll("\\[([^]+]+)\\+0x[0-9a-f]+]", "$1")
               .replaceAll("~?\\[[^]]*]", "")
               .replaceAll("\\{[^}]*}", "")
               .replaceAll("\\+0x[0-9a-f]+", "")
               .replaceAll(":\\d+\\)", ")")
               .trim();
            if (var11.length() >= 4 && (!var11.startsWith("C") || !var11.contains("  0x"))) {
               Matcher var12 = COMPILED.matcher(var11);
               if (var12.find()) {
                  var11 = "J " + var12.group(1);
               }

               if (var5 < 2 && ourCode(var11)) {
                  var3.append(" | ").append(var11);
                  var5++;
               } else if (var4.size() < 2) {
                  var4.add(var11);
               }
            }
         }
      }

      if (var5 == 0) {
         for (String var15 : (List<String>)var4) {
            var3.append(" | ").append(var15);
         }
      }

      return var3.length() > 420 ? var3.substring(0, 420) : var3.toString();
   }

   static boolean ourCode(String var0) {
      String var1 = var0.toLowerCase(Locale.ROOT);
      return var1.contains("com.flpv") || var1.contains("com.fpsvo") || var1.contains("ivf.") || var1.contains("fullfud") || var1.contains("liptonpivo");
   }

   public static final class Digest {
      public String kind = "";
      public long ago;
      public String title = "";
      public String error = "";
      public String stack = "";
      public String screen = "";
      public String gpu = "";
      public String info = "";
   }
}
