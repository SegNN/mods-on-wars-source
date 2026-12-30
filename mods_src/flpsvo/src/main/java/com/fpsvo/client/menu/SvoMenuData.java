package com.fpsvo.client.menu;

import com.fpsvo.FPSVO;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.loading.FMLPaths;

public final class SvoMenuData {
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static SvoMenuData.Config cfg;
   public static volatile SvoMenuData.Launcher launcher;
   public static volatile List<SvoMenuData.News> news = List.of();
   public static volatile int online = -1;
   public static volatile int max = -1;
   public static volatile boolean loading;
   private static HttpClient http;

   private SvoMenuData() {
   }

   public static synchronized SvoMenuData.Config config() {
      if (cfg != null) {
         return cfg;
      } else {
         Path var0 = FMLPaths.CONFIGDIR.get().resolve("fpsvo").resolve("menu.json");

         try {
            if (Files.exists(var0)) {
               cfg = (SvoMenuData.Config)GSON.fromJson(Files.readString(var0, StandardCharsets.UTF_8), SvoMenuData.Config.class);
            }

            if (cfg == null) {
               cfg = new SvoMenuData.Config();
               Files.createDirectories(var0.getParent());
               Files.writeString(var0, GSON.toJson(cfg), StandardCharsets.UTF_8);
            }
         } catch (Throwable var2) {
            FPSVO.LOGGER.warn("fpsvo: config/fpsvo/menu.json could not be read: {}", var2.toString());
            cfg = new SvoMenuData.Config();
         }

         // Keep custom endpoints, migrate only the previous defaults.
         if ("playru.frontpole.ru".equalsIgnoreCase(cfg.serverAddress)
               || "play.frontpole.ru".equalsIgnoreCase(cfg.serverAddress)) {
            Config defaults = new Config();
            cfg.serverAddress = defaults.serverAddress;
            cfg.title = defaults.title;
            cfg.serverName = defaults.serverName;
            cfg.statusUrl = defaults.statusUrl;
            cfg.newsUrl = defaults.newsUrl;
         }

         if (cfg.fights == null) {
            cfg.fights = "";
         }

         return cfg;
      }
   }

   public static boolean launcherPresent() {
      return launcher != null;
   }

   public static String accountName() {
      SvoMenuData.Launcher var0 = launcher;
      return var0 != null && var0.account != null && var0.account.name != null && !var0.account.name.isBlank()
         ? var0.account.name
         : Minecraft.getInstance().getUser().getName();
   }

   public static String serverAddress() {
      SvoMenuData.Launcher var0 = launcher;
      return var0 != null && var0.server != null && var0.server.address != null && !var0.server.address.isBlank()
         ? var0.server.address
         : config().serverAddress;
   }

   public static void refresh() {
      SvoMenuData.Config var0 = config();
      SvoMenuData.Launcher var1 = null;

      try {
         Path var2 = FMLPaths.GAMEDIR.get().resolve("fpsvo_launcher.json");
         if (Files.exists(var2)) {
            var1 = (SvoMenuData.Launcher)GSON.fromJson(Files.readString(var2, StandardCharsets.UTF_8), SvoMenuData.Launcher.class);
         }
      } catch (Throwable var4) {
         FPSVO.LOGGER.warn("fpsvo: fpsvo_launcher.json could not be read: {}", var4.toString());
      }

      launcher = var1;
      if (news.isEmpty()) {
         news = own();
      }

      if (var1 != null && var1.news != null && !var1.news.isEmpty()) {
         news = clean(var1.news);
      }

      if (var1 != null && var1.server != null && var1.server.online >= 0) {
         online = var1.server.online;
         max = var1.server.max;
      }

      String var5 = var1 != null && var1.newsUrl != null && !var1.newsUrl.isBlank() ? var1.newsUrl : var0.newsUrl;
      String var3 = var1 != null && var1.statusUrl != null && !var1.statusUrl.isBlank() ? var1.statusUrl : var0.statusUrl;
      if (ok(var5)) {
         get(var5, var0x -> {
            SvoMenuData.NewsReply var1x = (SvoMenuData.NewsReply)GSON.fromJson(var0x, SvoMenuData.NewsReply.class);
            if (var1x != null && var1x.news != null && !var1x.news.isEmpty()) {
               news = clean(var1x.news);
            }
         });
      }

      if (ok(var3)) {
         get(var3, var0x -> {
            SvoMenuData.Server var1x = (SvoMenuData.Server)GSON.fromJson(var0x, SvoMenuData.Server.class);
            if (var1x != null && var1x.online >= 0) {
               online = var1x.online;
               max = var1x.max;
            }
         });
      }
   }

   private static List<SvoMenuData.News> own() {
      try {
         List var2;
         try (InputStream var0 = SvoMenuData.class.getResourceAsStream("/assets/fpsvo/menu/news.json")) {
            SvoMenuData.NewsReply var1 = var0 == null
               ? null
               : (SvoMenuData.NewsReply)GSON.fromJson(new String(var0.readAllBytes(), StandardCharsets.UTF_8), SvoMenuData.NewsReply.class);
            var2 = var1 != null && var1.news != null ? clean(var1.news) : List.of();
         }

         return var2;
      } catch (Throwable var5) {
         FPSVO.LOGGER.warn("fpsvo: the news of the build could not be read: {}", var5.toString());
         return List.of();
      }
   }

   private static boolean ok(String var0) {
      return var0 != null && (var0.startsWith("https://") || var0.startsWith("http://"));
   }

   private static List<SvoMenuData.News> clean(List<SvoMenuData.News> var0) {
      ArrayList var1 = new ArrayList();

      for (SvoMenuData.News var3 : var0) {
         if (var3 != null && var3.title != null && !var3.title.isBlank()) {
            if (var3.text == null) {
               var3.text = "";
            }

            if (var3.date == null) {
               var3.date = "";
            }

            if (var3.title.length() > 80) {
               var3.title = var3.title.substring(0, 80);
            }

            if (var3.text.length() > 400) {
               var3.text = var3.text.substring(0, 400);
            }

            var1.add(var3);
            if (var1.size() >= 6) {
               break;
            }
         }
      }

      return List.copyOf(var1);
   }

   private static void get(String var0, SvoMenuData.Sink var1) {
      try {
         if (http == null) {
            http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(4L)).build();
         }

         loading = true;
         HttpRequest var2 = HttpRequest.newBuilder(URI.create(var0)).timeout(Duration.ofSeconds(4L)).header("User-Agent", "FrontPole-Client").GET().build();
         http.sendAsync(var2, BodyHandlers.ofString(StandardCharsets.UTF_8)).whenComplete((var1x, var2x) -> {
            loading = false;

            try {
               if (var2x == null && var1x.statusCode() == 200 && var1x.body().length() < 200000) {
                  var1.accept(var1x.body());
               }
            } catch (Throwable var4) {
               FPSVO.LOGGER.warn("fpsvo: menu backend answer not understood: {}", var4.toString());
            }
         });
      } catch (Throwable var3) {
         loading = false;
         FPSVO.LOGGER.warn("fpsvo: menu backend request failed: {}", var3.toString());
      }
   }

   public static final class Account {
      public String name = "";
      public boolean loggedIn;
   }

   public static final class Config {
      public int version = 1;
      public String title = "Example";
      public String subtitle = "ЗИМНИЙ РУБЕЖ";
      public String serverName = "Example";
      public String serverAddress = "31.77.120.180:25567";
      public String slogan = "Россия против НАТО. Зима. Один фронт.";
      public String discord = "https://discord.gg/KNNWqJr3Ta";
      public String telegram = "https://t.me/frontpole";
      public String newsUrl = "https://31-77-120-180.sslip.io/api/news";
      public String statusUrl = "https://31-77-120-180.sslip.io/api/status";
      public String fights = "13-18,19-24";
      public boolean snow = true;
      public boolean newYear = true;
   }

   public static final class Launcher {
      public SvoMenuData.Account account;
      public List<SvoMenuData.News> news;
      public SvoMenuData.Server server;
      public String newsUrl;
      public String statusUrl;
      public String launcherVersion;
   }

   public static final class News {
      public String title = "";
      public String text = "";
      public String date = "";
      public String url = "";
   }

   private static final class NewsReply {
      List<SvoMenuData.News> news;
   }

   public static final class Server {
      public int online = -1;
      public int max = -1;
      public String address = "";
   }

   private interface Sink {
      void accept(String var1) throws Exception;
   }
}
