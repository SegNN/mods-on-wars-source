package com.flpv.config;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Map.Entry;

public class WalkieTalkieConfig {
   private final File CONFIG_FILE;
   public static int maxCanal = 16;
   public static int speakerDistance = 32;
   public static boolean voiceDuplication = false;
   public static int walkieTalkieRange = 15000;
   public static boolean crossDimensionsEnabled = false;
   public static boolean applyDimensionScale = true;

   public WalkieTalkieConfig(Path var1) {
      this.CONFIG_FILE = new File(var1.toString(), "WalkieTalkie.properties");
   }

   public void loadModConfig() {
      Properties var1 = new Properties();
      if (this.CONFIG_FILE.exists()) {
         try {
            FileInputStream var2 = new FileInputStream(this.CONFIG_FILE);
            var1.load(var2);
            var2.close();
            maxCanal = Integer.parseInt(var1.getProperty("max-canal", "16"));
            speakerDistance = Integer.parseInt(var1.getProperty("speaker-distance", "32"));
            voiceDuplication = Boolean.parseBoolean(var1.getProperty("voice-duplication", "false"));
            walkieTalkieRange = Integer.parseInt(var1.getProperty("walkie-talkie-range", "15000"));
            crossDimensionsEnabled = Boolean.parseBoolean(var1.getProperty("cross-dimensions-enabled", "false"));
            applyDimensionScale = Boolean.parseBoolean(var1.getProperty("apply-dimension-scale", "true"));
            this.createConfig(mapConfig());
         } catch (IOException var3) {
            var3.printStackTrace();
         }
      } else {
         this.createConfig(mapConfig());
      }
   }

   private static Map<String, String> mapConfig() {
      LinkedHashMap var0 = new LinkedHashMap();
      var0.put("# Walkie-Talkie Config File", "");
      var0.put("\n# Channel settings", "");
      var0.put("max-canal", String.valueOf(maxCanal));
      var0.put("\n# Speaker setting", "");
      var0.put("speaker-distance", String.valueOf(speakerDistance));
      var0.put("voice-duplication", String.valueOf(voiceDuplication));
      var0.put("\n# Walkie-Talkie settings", "");
      var0.put("walkie-talkie-range", String.valueOf(walkieTalkieRange));
      var0.put("\n# Cross dimensions settings", "");
      var0.put("cross-dimensions-enabled", String.valueOf(crossDimensionsEnabled));
      var0.put("apply-dimension-scale", String.valueOf(applyDimensionScale));
      return var0;
   }

   private void createConfig(Map<String, String> var1) {
      try {
         FileOutputStream var2 = new FileOutputStream(this.CONFIG_FILE);

         for (Entry var4 : var1.entrySet()) {
            String var5 = (String)var4.getKey();
            String var6 = (String)var4.getValue();
            String var7;
            if (var6.matches("")) {
               var7 = String.format("%s%s\n", var5, var6);
            } else {
               var7 = String.format("%s=%s\n", var5, var6);
            }

            var2.write(var7.getBytes());
         }

         var2.close();
      } catch (IOException var8) {
         var8.printStackTrace();
      }
   }
}
