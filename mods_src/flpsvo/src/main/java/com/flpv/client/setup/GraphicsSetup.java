package com.flpv.client.setup;

import com.flpv.FLPV;
import com.flpv.client.atmo.FLPVShaderPack;
import com.flpv.client.atmo.FLPVShaders;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Map.Entry;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.loading.FMLPaths;

public final class GraphicsSetup {
   public static final GraphicsSetup.Toggle[] TOGGLES = new GraphicsSetup.Toggle[]{
      new GraphicsSetup.Toggle("SHADOW", "Тени от солнца", "Самое дорогое: сцена рисуется ещё раз из солнца. Слабым ПК лучше без них."),
      new GraphicsSetup.Toggle("ENTITY_SHADOWS", "Тени транспорта и игроков", "Силуэты на земле и технике. Нужны тени от солнца."),
      new GraphicsSetup.Toggle("VL", "Объёмный свет", "Свет столбами в тумане и в дыму. Нужны тени."),
      new GraphicsSetup.Toggle("CREPUSCULAR_RAYS", "Лучи солнца", "Лучи через листву, окна и руины. Почти не стоит кадров."),
      new GraphicsSetup.Toggle("SHADER_AO", "Затенение углов", "Щели и углы темнее, мир выглядит объёмнее."),
      new GraphicsSetup.Toggle("BLOOM", "Свечение", "Огонь, фары, вспышки и взрывы светятся."),
      new GraphicsSetup.Toggle("RAIN_PUDDLES", "Мокрая земля", "Лужи и блеск земли в дождь и в оттепель."),
      new GraphicsSetup.Toggle("ENVIRONMENT_REFLECTIONS", "Отражения", "Вода, лёд и мокрый асфальт отражают мир."),
      new GraphicsSetup.Toggle("WAVING_PLANTS", "Колыхание травы", "Трава и листья качаются на ветру и от бойца.")
   };
   public static final int FOV_MIN = 30;
   public static final int FOV_MAX = 110;

   private GraphicsSetup() {
   }

   public static GraphicsSetup.State preset(GraphicsSetup.Preset var0) {
      GraphicsSetup.State var1 = new GraphicsSetup.State();
      var1.preset = var0;
      var1.distance = var0.distance;
      var1.fov = (Integer)Minecraft.getInstance().options.fov().get();
      var1.shaders = var0 != GraphicsSetup.Preset.POTATO;
      boolean var2 = var0 == GraphicsSetup.Preset.LOW;
      boolean var3 = var0 == GraphicsSetup.Preset.HIGH;
      var1.on.put("SHADOW", !var2 && var0 != GraphicsSetup.Preset.POTATO);
      var1.on.put("ENTITY_SHADOWS", var1.on.get("SHADOW"));
      var1.on.put("VL", var3);
      var1.on.put("CREPUSCULAR_RAYS", true);
      var1.on.put("SHADER_AO", !var2);
      var1.on.put("BLOOM", true);
      var1.on.put("RAIN_PUDDLES", !var2);
      var1.on.put("ENVIRONMENT_REFLECTIONS", var3);
      var1.on.put("WAVING_PLANTS", true);
      return var1;
   }

   private static Path file() {
      return FMLPaths.CONFIGDIR.get().resolve("fpsvo").resolve("graphics.properties");
   }

   public static GraphicsSetup.State current() {
      GraphicsSetup.State var0 = preset(GraphicsSetup.Preset.NORMAL);
      var0.shaders = FLPVShaderPack.on();
      var0.distance = (Integer)Minecraft.getInstance().options.renderDistance().get();
      var0.preset = null;

      try {
         Path var1 = file();
         if (Files.isRegularFile(var1)) {
            Properties var2 = new Properties();

            try (BufferedReader var3 = Files.newBufferedReader(var1, StandardCharsets.UTF_8)) {
               var2.load(var3);
            }

            for (GraphicsSetup.Toggle var6 : TOGGLES) {
               if (var2.containsKey(var6.key())) {
                  var0.on.put(var6.key(), Boolean.parseBoolean(var2.getProperty(var6.key())));
               }
            }

            var0.auto = Boolean.parseBoolean(var2.getProperty("auto", "false"));
            String var12 = var2.getProperty("preset");
            if (var12 != null) {
               try {
                  var0.preset = GraphicsSetup.Preset.valueOf(var12);
               } catch (IllegalArgumentException var8) {
               }
            }
         }
      } catch (Throwable var10) {
         FLPV.LOGGER.debug("[FLPV] graphics.properties not read: {}", var10.toString());
      }

      return var0;
   }

   public static Map<String, String> options(GraphicsSetup.State var0) {
      LinkedHashMap var1 = new LinkedHashMap();
      boolean var2 = var0.on.getOrDefault("SHADOW", true);
      var1.put("SHADOW", String.valueOf(var2));
      var1.put("ENTITY_SHADOWS", String.valueOf(var2 && var0.on.getOrDefault("ENTITY_SHADOWS", true)));
      var1.put("VL", String.valueOf(var2 && var0.on.getOrDefault("VL", false)));
      var1.put("CREPUSCULAR_RAYS", String.valueOf(var0.on.getOrDefault("CREPUSCULAR_RAYS", true)));
      var1.put("SHADER_AO", var0.on.getOrDefault("SHADER_AO", true) ? "SHADER_AO_GTAO" : "SHADER_AO_NONE");
      var1.put("BLOOM", String.valueOf(var0.on.getOrDefault("BLOOM", true)));
      var1.put("RAIN_PUDDLES", String.valueOf(var0.on.getOrDefault("RAIN_PUDDLES", true)));
      var1.put("ENVIRONMENT_REFLECTIONS", String.valueOf(var0.on.getOrDefault("ENVIRONMENT_REFLECTIONS", false)));
      boolean var3 = var0.on.getOrDefault("WAVING_PLANTS", true);
      var1.put("WAVING_PLANTS", String.valueOf(var3));
      var1.put("WAVING_LEAVES", String.valueOf(var3));
      if (var0.preset == GraphicsSetup.Preset.HIGH) {
         var1.put("shadowMapResolution", "2048");
         var1.put("shadowDistance", "96.0");
      } else if (var0.preset != null) {
         var1.put("shadowMapResolution", "1024");
         var1.put("shadowDistance", "64.0");
      }

      return var1;
   }

   private static void save(GraphicsSetup.State var0) {
      try {
         Path var1 = file();
         Files.createDirectories(var1.getParent());
         Properties var2 = new Properties();

         for (Entry var4 : var0.on.entrySet()) {
            var2.setProperty((String)var4.getKey(), String.valueOf(var4.getValue()));
         }

         var2.setProperty("auto", String.valueOf(var0.auto));
         if (var0.preset != null) {
            var2.setProperty("preset", var0.preset.name());
         }

         try (BufferedWriter var9 = Files.newBufferedWriter(var1, StandardCharsets.UTF_8)) {
            var2.store(var9, "fpsvo graphics (round 179 setup)");
         }
      } catch (Throwable var8) {
         FLPV.LOGGER.warn("[FLPV] graphics.properties not written: {}", var8.toString());
      }
   }

   // Upgrade only the old bundled setting once. Preserve all unrelated shader options.
   public static boolean migrateEntityShadows(Path options) {
      try {
         if (!Files.isRegularFile(options)) return false;
         Properties saved = new Properties();
         if (Files.isRegularFile(file())) {
            try (BufferedReader in = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) { saved.load(in); }
         }
         if (saved.containsKey("ENTITY_SHADOWS")) return false;
         Properties photon = new Properties();
         try (BufferedReader in = Files.newBufferedReader(options, StandardCharsets.UTF_8)) { photon.load(in); }
         boolean enabled = Boolean.parseBoolean(saved.getProperty("SHADOW", photon.getProperty("SHADOW","true")));
         boolean change = enabled && "false".equalsIgnoreCase(photon.getProperty("ENTITY_SHADOWS"));
         if (change) mergeInto(options, Map.of("ENTITY_SHADOWS", "true"));
         if (!saved.isEmpty()) {
            Files.writeString(file(), "\nENTITY_SHADOWS="+enabled+"\n", StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
         }
         return change;
      } catch (Exception problem) {
         FLPV.LOGGER.warn("FP-Photon shadow option unchanged",problem);
         return false;
      }
   }

   public static void overlay(Path var0) {
      try {
         if (!Files.isRegularFile(file())) {
            return;
         }

         mergeInto(var0, options(current()));
      } catch (Throwable var2) {
         FLPV.LOGGER.debug("[FLPV] graphics overlay: {}", var2.toString());
      }
   }

   private static void mergeInto(Path var0, Map<String, String> var1) throws Exception {
      LinkedHashMap var2 = new LinkedHashMap();
      if (Files.isRegularFile(var0)) {
         for (String var4 : Files.readAllLines(var0, StandardCharsets.UTF_8)) {
            int var5 = var4.indexOf(61);
            if (var5 > 0 && !var4.startsWith("#")) {
               var2.put(var4.substring(0, var5).trim(), var4.substring(var5 + 1).trim());
            }
         }
      }

      var2.putAll(var1);
      StringBuilder var6 = new StringBuilder();

      for (Entry<String, String> var8 : ((Map<String, String>)var2).entrySet()) {
         var6.append((String)var8.getKey()).append('=').append((String)var8.getValue()).append('\n');
      }

      Files.writeString(var0, var6.toString(), StandardCharsets.UTF_8);
   }

   public static void apply(GraphicsSetup.State var0, GraphicsSetup.State var1) {
      save(var0);
      Minecraft var2 = Minecraft.getInstance();
      var2.options.renderDistance().set(var0.distance);
      var2.options.fov().set(Math.max(30, Math.min(110, var0.fov)));
      if (var0.preset == GraphicsSetup.Preset.POTATO) {
         var2.options.graphicsMode().set(GraphicsStatus.FAST);
      }

      var2.options.save();
      boolean var3 = var1 == null || !options(var0).equals(options(var1));

      try {
         if (var3) {
            mergeInto(FLPVShaderPack.optionsFile(), options(var0));
         }
      } catch (Throwable var5) {
         FLPV.LOGGER.warn("[FLPV] shader options not written: {}", var5.toString());
      }

      if (var0.shaders != FLPVShaderPack.on()) {
         FLPVShaders.setPhoton(var0.shaders);
      } else if (var0.shaders && var3) {
         FLPVShaderPack.reload();
      }
   }

   public static enum Preset {
      POTATO("КАРТОШКА", 8),
      LOW("НИЗКО", 10),
      NORMAL("СРЕДНЕ", 12),
      HIGH("ВЫСОКО", 16);

      public final String title;
      public final int distance;

      private Preset(String var3, int var4) {
         this.title = var3;
         this.distance = var4;
      }
   }

   public static final class State {
      public boolean shaders;
      public final Map<String, Boolean> on = new LinkedHashMap<>();
      public int distance;
      public int fov;
      public boolean auto;
      public GraphicsSetup.Preset preset;

      GraphicsSetup.State copy() {
         GraphicsSetup.State var1 = new GraphicsSetup.State();
         var1.shaders = this.shaders;
         var1.on.putAll(this.on);
         var1.distance = this.distance;
         var1.fov = this.fov;
         var1.auto = this.auto;
         var1.preset = this.preset;
         return var1;
      }
   }

   public record Toggle(String key, String name, String about) {
   }
}
