package com.flpv.client.kpk;

import com.flpv.client.kpk.app.AppsClient;
import com.flpv.data.MapMarkerType;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;

public final class KpkPlan {
   static final String[] PRESETS = new String[]{"ПУТЬ", "ШТУРМ", "ВЫСАДКА", "ОБОРОНА", "ОТХОД", "СБОР"};
   private static final String[] PRESET_WORDS = new String[]{"Путь", "Штурм", "Высадка", "Оборона", "Отход", "Сбор"};
   static final int MAX_CAPTION = 32;
   private static final long ASK_EVERY_MS = 20000L;
   private static volatile int level = -1;
   private static long askedAt;
   private static Boolean visible;

   private KpkPlan() {
   }

   public static void receive(int var0, FriendlyByteBuf var1) {
      if (var0 == 1) {
         level = Math.max(0, Math.min(3, var1.readByte()));
      }
   }

   static int level() {
      return Math.max(0, level);
   }

   static void tick() {
      long var0 = System.currentTimeMillis();
      if (askedAt == 0L || var0 - askedAt >= 20000L) {
         askedAt = var0;
         AppsClient.send("plan", 1);
      }
   }

   static boolean mayRemove(String var0, String var1) {
      return level() >= 3 || var0 != null && var0.equalsIgnoreCase(var1);
   }

   static boolean visible() {
      if (visible == null) {
         boolean var0 = true;

         try {
            Path var1 = file();
            if (Files.isRegularFile(var1)) {
               var0 = !"0".equals(Files.readString(var1, StandardCharsets.UTF_8).trim());
            }
         } catch (RuntimeException | IOException var2) {
         }

         visible = var0;
      }

      return visible;
   }

   static void toggle() {
      visible = !visible();

      try {
         Files.createDirectories(file().getParent());
         Files.writeString(file(), visible ? "1" : "0", StandardCharsets.UTF_8);
      } catch (IOException var1) {
      }
   }

   private static Path file() {
      return MapStore.directory().resolve("plan_visible.txt");
   }

   static void sendArrow(List<double[]> var0, String var1) {
      if (var0.size() >= 2) {
         AppsClient.send("plan", 2, var2 -> {
            var2.writeVarInt(var0.size());

            for (double[] var4 : var0) {
               var2.writeDouble(var4[0]);
               var2.writeDouble(var4[1]);
            }

            var2.writeUtf(var1 == null ? "" : var1, 128);
         });
      }
   }

   static void sendMark(KpkPlan.Tool var0, double var1, double var3, String var5) {
      if (var0.type != null) {
         boolean var6 = var0 == KpkPlan.Tool.LABEL;
         AppsClient.send("plan", var6 ? 3 : 4, var7 -> {
            if (!var6) {
               var7.writeByte(var0.type.ordinal());
            }

            var7.writeDouble(var1);
            var7.writeDouble(var3);
            var7.writeUtf(var5 == null ? "" : var5, 128);
         });
      }
   }

   static void remove(UUID var0) {
      AppsClient.send("plan", 5, var1 -> var1.writeUUID(var0));
   }

   static void clearMine() {
      AppsClient.send("plan", 6);
   }

   static String shown(String var0) {
      for (int var1 = 0; var1 < PRESETS.length; var1++) {
         if (PRESETS[var1].equals(var0)) {
            return PRESET_WORDS[var1];
         }
      }

      return var0;
   }

   static int color(String var0) {
      String var1 = var0 == null ? "" : var0.toUpperCase(Locale.ROOT);
      if (var1.contains("ШТУРМ") || var1.contains("АТАК") || var1.contains("УДАР") || var1.contains("ОГОНЬ") || var1.contains("ЗАСАД")) {
         return -2079172;
      } else if (var1.contains("ОБОРОН") || var1.contains("ЗАЩИТ") || var1.contains("УДЕРЖ")) {
         return -11549590;
      } else {
         return !var1.contains("ОТХОД") && !var1.contains("ОТСТУП") ? -2302756 : -13920272;
      }
   }

   static boolean isPlanMarker(MapMarkerType var0) {
      return var0 == MapMarkerType.LABEL
         || var0 == MapMarkerType.OBJECTIVE_ATTACK
         || var0 == MapMarkerType.OBJECTIVE_DEFEND
         || var0 == MapMarkerType.MOVE
         || var0 == MapMarkerType.SQUAD_RHOMBUS
         || var0 == MapMarkerType.POINT;
   }

   static enum Tool {
      NONE("", null),
      ARROW("Стрелка", null),
      LABEL("Подпись", MapMarkerType.LABEL),
      RHOMBUS("Точка", MapMarkerType.SQUAD_RHOMBUS),
      MOVE("Движение", MapMarkerType.MOVE),
      ATTACK("Атака", MapMarkerType.OBJECTIVE_ATTACK),
      DEFEND("Оборона", MapMarkerType.OBJECTIVE_DEFEND);

      final String label;
      final MapMarkerType type;

      private Tool(String var3, MapMarkerType var4) {
         this.label = var3;
         this.type = var4;
      }

      boolean factionOnly() {
         return this == ATTACK || this == DEFEND;
      }
   }
}
