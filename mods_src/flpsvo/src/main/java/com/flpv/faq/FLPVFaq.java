package com.flpv.faq;

import com.flpv.FLPV;
import com.flpv.util.FLPVSite;
import com.google.gson.Gson;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class FLPVFaq {
   public static final String RESOURCE = "/assets/flpv/faq/faq_ru.json";
   public static final String DEFAULT_RULES_URL = "https://frontpole.ru/rules";
   private static FLPVFaq.Data data;
   private static final Set<String> STOP = Set.of(
      "как",
      "что",
      "где",
      "это",
      "мне",
      "мой",
      "моя",
      "мое",
      "мою",
      "мои",
      "для",
      "или",
      "при",
      "почему",
      "зачем",
      "когда",
      "куда",
      "откуда",
      "какой",
      "какая",
      "какие",
      "какое",
      "можно",
      "нужно",
      "надо",
      "есть",
      "нет",
      "все",
      "всё",
      "так",
      "его",
      "она",
      "они",
      "оно",
      "вас",
      "нас",
      "вам",
      "нам",
      "тут",
      "там",
      "уже",
      "еще",
      "ещё",
      "был",
      "была",
      "было",
      "чтобы",
      "если",
      "сделать",
      "делать"
   );

   private FLPVFaq() {
   }

   public static synchronized FLPVFaq.Data get() {
      if (data == null) {
         data = load();
      }

      return data;
   }

   public static synchronized void reload() {
      data = null;
   }

   private static FLPVFaq.Data load() {
      try {
         FLPVFaq.Data var3;
         try (InputStream var0 = FLPVFaq.class.getResourceAsStream("/assets/flpv/faq/faq_ru.json")) {
            if (var0 == null) {
               FLPV.LOGGER.warn("FAQ: {} is missing", "/assets/flpv/faq/faq_ru.json");
               return new FLPVFaq.Data();
            }

            try (InputStreamReader var1 = new InputStreamReader(var0, StandardCharsets.UTF_8)) {
               FLPVFaq.Data var2 = (FLPVFaq.Data)new Gson().fromJson(var1, FLPVFaq.Data.class);
               var3 = clean(var2);
            }
         }

         return var3;
      } catch (Exception var8) {
         FLPV.LOGGER.error("FAQ: cannot read {}", "/assets/flpv/faq/faq_ru.json", var8);
         return new FLPVFaq.Data();
      }
   }

   private static FLPVFaq.Data clean(FLPVFaq.Data var0) {
      if (var0 == null) {
         var0 = new FLPVFaq.Data();
      }

      var0.rulesUrl = FLPVSite.fix(var0.rulesUrl);
      if (var0.rulesUrl == null || !safeUrl(var0.rulesUrl)) {
         var0.rulesUrl = "https://frontpole.ru/rules";
      }

      if (var0.categories == null) {
         var0.categories = new ArrayList<>();
      }

      var0.categories.removeIf(var0x -> var0x == null || var0x.title == null || var0x.title.isBlank());

      for (FLPVFaq.Category var2 : var0.categories) {
         if (var2.id == null) {
            var2.id = "";
         }

         if (var2.icon == null) {
            var2.icon = "";
         }

         if (var2.pic == null) {
            var2.pic = "";
         }

         if (var2.items == null) {
            var2.items = new ArrayList<>();
         }

         var2.items.removeIf(var0x -> var0x == null || var0x.q == null || var0x.q.isBlank() || var0x.a == null);

         for (FLPVFaq.Item var4 : var2.items) {
            if (var4.pic == null) {
               var4.pic = "";
            }

            if (var4.steps == null) {
               var4.steps = new ArrayList<>();
            }

            var4.steps.removeIf(var0x -> var0x == null || var0x.pic == null || !var0x.pic.matches("[a-z0-9_]+") || var0x.t == null || var0x.d == null);
         }
      }

      return var0;
   }

   public static boolean safeUrl(String var0) {
      try {
         URI var1 = URI.create(var0);
         return "https".equalsIgnoreCase(var1.getScheme())
            && ("docs.google.com".equalsIgnoreCase(var1.getHost()) || "frontpole.ru".equalsIgnoreCase(var1.getHost()));
      } catch (Exception var2) {
         return false;
      }
   }

   public static FLPVFaq.Category category(String var0) {
      for (FLPVFaq.Category var2 : get().categories) {
         if (var2.id.equals(var0)) {
            return var2;
         }
      }

      return null;
   }

   private static String norm(String var0) {
      return var0 == null ? "" : var0.toLowerCase(Locale.ROOT).replace('ё', 'е');
   }

   public static List<FLPVFaq.Hit> ranked(String var0, int var1) {
      ArrayList var2 = new ArrayList();

      for (String var6 : norm(var0).split("[^\\p{L}\\p{N}]+")) {
         if (var6.length() >= 3 && !STOP.contains(var6)) {
            var2.add(var6.length() <= 4 ? var6 : var6.substring(0, Math.max(4, var6.length() - 2)));
         }
      }

      ArrayList var15 = new ArrayList();
      if (var2.isEmpty()) {
         return var15;
      } else {
         ArrayList var16 = new ArrayList();

         for (FLPVFaq.Category var19 : get().categories) {
            String var7 = norm(var19.title);

            for (FLPVFaq.Item var9 : var19.items) {
               String var10 = norm(var9.q);
               String var11 = norm(var9.a);
               int var12 = 0;

               for (String var14 : (List<String>)var2) {
                  var12 += (var10.contains(var14) ? 3 : 0) + (var11.contains(var14) ? 1 : 0) + (var7.contains(var14) ? 1 : 0);
               }

               if (var12 >= 3) {
                  var15.add(new FLPVFaq.Hit(var19, var9));
                  var16.add(new int[]{var12});
               }
            }
         }

         Integer[] var18 = new Integer[var15.size()];

         for (int var20 = 0; var20 < var18.length; var20++) {
            var18[var20] = var20;
         }

         Arrays.sort(var18, (var1x, var2x) -> Integer.compare(((int[])var16.get(var2x))[0], ((int[])var16.get(var1x))[0]));
         ArrayList var21 = new ArrayList();

         for (int var22 = 0; var22 < var18.length && var21.size() < var1; var22++) {
            var21.add((FLPVFaq.Hit)var15.get(var18[var22]));
         }

         return var21;
      }
   }

   public static List<FLPVFaq.Hit> search(String var0) {
      ArrayList<FLPVFaq.Hit> var1 = new ArrayList<>();
      String[] var2 = norm(var0).trim().split("\\s+");
      if (var2.length != 0 && !var2[0].isEmpty()) {
         for (FLPVFaq.Category var4 : get().categories) {
            for (FLPVFaq.Item var6 : var4.items) {
               String var7 = norm(var6.q);
               String var8 = var7 + " " + norm(var6.a) + " " + norm(var4.title);
               boolean var9 = true;

               for (String var13 : var2) {
                  if (!var8.contains(var13)) {
                     var9 = false;
                     break;
                  }
               }

               if (var9) {
                  var1.add(new FLPVFaq.Hit(var4, var6));
               }
            }
         }

         var1.sort((var1x, var2x) -> Boolean.compare(!norm(var1x.item().q).contains(var2[0]), !norm(var2x.item().q).contains(var2[0])));
         return var1;
      } else {
         return var1;
      }
   }

   public static final class Category {
      public String id = "";
      public String title = "";
      public String icon = "";
      public String pic = "";
      public List<FLPVFaq.Item> items = new ArrayList<>();
   }

   public static final class Data {
      public String rulesUrl = "https://frontpole.ru/rules";
      public List<FLPVFaq.Category> categories = new ArrayList<>();
   }

   public record Hit(FLPVFaq.Category category, FLPVFaq.Item item) {
   }

   public static final class Item {
      public String q = "";
      public String a = "";
      public String pic = "";
      public List<FLPVFaq.Step> steps = new ArrayList<>();
   }

   public static final class Step {
      public String pic = "";
      public String t = "";
      public String d = "";
   }
}
