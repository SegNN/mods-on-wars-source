package com.flpv.diag;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

final class DiagLink {
   private static final int MAX_CHARS = 4000000;
   private static final int MAX_LINES = 24000;
   private static final int CONNECT_MS = 8000;
   private static final int READ_MS = 25000;
   private static final long ONE_MS = 45000L;
   private static final Pattern WORD = Pattern.compile("[A-Za-z0-9_]{3,16}");
   private static final Pattern ID = Pattern.compile("(?i)\\b[0-9a-f]{8}-(?:[0-9a-f]{4}-){3}[0-9a-f]{12}\\b");
   private static final Pattern DIGITS = Pattern.compile("[0-9]+");
   private static final Set<String> WORDS = Set.of(
      "minecraft",
      "server",
      "thread",
      "entity",
      "player",
      "level",
      "forge",
      "world",
      "chunk",
      "main",
      "worker",
      "none",
      "null",
      "true",
      "false",
      "max",
      "min",
      "all",
      "get",
      "set",
      "run",
      "add",
      "new",
      "old",
      "tick",
      "time",
      "list",
      "name",
      "type",
      "item",
      "block",
      "give",
      "kill",
      "java",
      "red",
      "blue",
      "flpv",
      "fpsvo",
      "ivf",
      "tacz",
      "mod",
      "error",
      "warn",
      "info",
      "overworld",
      "fp",
      "donor",
      "map",
      "net",
      "com",
      "org",
      "the",
      "for",
      "and",
      "not",
      "from",
      "with",
      "memory",
      "eden",
      "space",
      "young",
      "client",
      "command"
   );

   private DiagLink() {
   }

   static Set<String> names(Collection<String> var0, Path var1) {
      HashSet<String> var2 = new HashSet<>();

      for (String var4 : var0) {
         put(var2, var4);
      }

      if (var1 != null && Files.isDirectory(var1)) {
         try (Stream<Path> var9 = Files.list(var1)) {
            var9.limit(20000L).forEach(var1x -> {
               String var2x = var1x.getFileName().toString();
               if (var2x.endsWith(".json")) {
                  put(var2, var2x.substring(0, var2x.length() - 5));
               }
            });
         } catch (Exception var8) {
            DiagFaults.note("link names", var8);
         }
      }

      return var2;
   }

   private static void put(Set<String> var0, String var1) {
      if (var1 != null) {
         String var2 = var1.toLowerCase(Locale.ROOT);
         if (WORD.matcher(var2).matches() && !DIGITS.matcher(var2).matches() && !WORDS.contains(var2)) {
            var0.add(var2);
         }
      }
   }

   static String open(String var0, Set<String> var1) {
      StringBuilder var2 = new StringBuilder(Math.min(var0.length(), 4000000) + 4096);
      HashMap var3 = new HashMap();
      HashMap var4 = new HashMap();
      int var5 = 0;

      for (int var6 = 0; var6 < var0.length() && var5 < 24000 && var2.length() < 4000000; var5++) {
         int var7 = var0.indexOf(10, var6);
         if (var7 < 0) {
            var7 = var0.length();
         }

         String var8 = DiagClean.address(var0.substring(var6, var7));
         var8 = ID.matcher(var8).replaceAll(var1x -> "id" + number(var4, var1x.group().toLowerCase(Locale.ROOT)));
         Matcher var9 = WORD.matcher(var8);
         int var10 = 0;

         while (var9.find()) {
            String var11 = var9.group().toLowerCase(Locale.ROOT);
            if (var1.contains(var11) && !code(var8, var9.start(), var9.end())) {
               var2.append(var8, var10, var9.start()).append("игрок").append(number(var3, var11));
               var10 = var9.end();
            }
         }

         var2.append(var8, var10, var8.length()).append('\n');
         var6 = var7 + 1;
      }

      return var2.toString();
   }

   private static int number(Map<String, Integer> var0, String var1) {
      Integer var2 = (Integer)var0.get(var1);
      if (var2 == null) {
         var0.put(var1, var2 = var0.size() + 1);
      }

      return var2;
   }

   private static boolean code(String var0, int var1, int var2) {
      char var3 = var1 == 0 ? 32 : var0.charAt(var1 - 1);
      char var4 = var2 >= var0.length() ? 32 : var0.charAt(var2);
      char var5 = var2 + 1 >= var0.length() ? 32 : var0.charAt(var2 + 1);
      if (!part(var3) && !part(var4) && var3 != '$' && var4 != '$' && var3 != '#') {
         return var4 != '.' || !var0.startsWith(".json", var2) && !var0.startsWith(".dat", var2)
            ? var3 == '.' && var1 > 1 && part(var0.charAt(var1 - 2)) || (var4 == '.' || var4 == ':' || var4 == '/') && (part(var5) || var5 == '<')
            : false;
      } else {
         return true;
      }
   }

   private static boolean part(char var0) {
      return var0 == '_' || var0 < 128 && Character.isLetterOrDigit(var0);
   }

   static DiagLink.Sent send(String var0) {
      StringBuilder var1 = new StringBuilder();
      String var2 = one("mclo.gs", DiagLink::mclogs, var0, var1);
      if (var2 == null) {
         var2 = one("paste.rs", var0x -> post("https://paste.rs/", "text/plain; charset=utf-8", var0x), var0, var1);
      }

      if (var2 == null) {
         var2 = one("paste.c-net.org", var0x -> post("https://paste.c-net.org/", "text/plain; charset=utf-8", var0x), var0, var1);
      }

      return new DiagLink.Sent(var2, var1.toString());
   }

   private static String one(String var0, DiagLink.Post var1, String var2, StringBuilder var3) {
      try {
         String var4 = within(() -> var1.url(var2));
         if (var4 != null && var4.length() < 200 && var4.startsWith("https://") && var4.chars().noneMatch(Character::isWhitespace)) {
            return var4;
         }

         var3.append(var0).append(": непонятный ответ; ");
      } catch (Exception var6) {
         Throwable var5 = var6.getCause() == null ? var6 : var6.getCause();
         var3.append(var0)
            .append(": ")
            .append(DiagClean.clean(String.valueOf(var5.getMessage() == null ? var5.getClass().getSimpleName() : var5.getMessage()), 120))
            .append("; ");
      }

      return null;
   }

   private static String within(Callable<String> var0) throws Exception {
      FutureTask var1 = new FutureTask(var0);
      Thread var2 = new Thread(var1, "flpv-diag-link-io");
      var2.setDaemon(true);
      var2.setPriority(1);
      var2.start();

      try {
         return (String)var1.get(45000L, TimeUnit.MILLISECONDS);
      } catch (TimeoutException var4) {
         var1.cancel(true);
         throw new IOException("нет ответа 45 с");
      }
   }

   private static String mclogs(String var0) throws IOException {
      JsonObject var1 = new JsonObject();
      var1.addProperty("content", var0);
      JsonObject var2 = JsonParser.parseString(post("https://api.mclo.gs/1/log", "application/json", var1.toString())).getAsJsonObject();
      if (!var2.has("url")) {
         throw new IOException(var2.has("error") ? var2.get("error").getAsString() : "без ссылки");
      } else {
         return var2.get("url").getAsString();
      }
   }

   private static String post(String var0, String var1, String var2) throws IOException {
      byte[] var3 = var2.getBytes(StandardCharsets.UTF_8);
      HttpURLConnection var4 = (HttpURLConnection)URI.create(var0).toURL().openConnection();

      String var7;
      try {
         var4.setConnectTimeout(8000);
         var4.setReadTimeout(25000);
         var4.setInstanceFollowRedirects(false);
         var4.setUseCaches(false);
         var4.setRequestMethod("POST");
         var4.setRequestProperty("User-Agent", "diag-report/1.0");
         var4.setRequestProperty("Content-Type", var1);
         var4.setDoOutput(true);
         var4.setFixedLengthStreamingMode(var3.length);

         try (OutputStream var5 = var4.getOutputStream()) {
            var5.write(var3);
         }

         int var20 = var4.getResponseCode();
         if (var20 < 200 || var20 > 299 || var20 == 206) {
            throw new IOException("HTTP " + var20);
         }

         try (InputStream var6 = var4.getInputStream()) {
            var7 = new String(var6.readNBytes(65536), StandardCharsets.UTF_8).trim();
         }
      } finally {
         var4.disconnect();
      }

      return var7;
   }

   private interface Post {
      String url(String var1) throws IOException;
   }

   record Sent(String url, String faults) {
   }
}
