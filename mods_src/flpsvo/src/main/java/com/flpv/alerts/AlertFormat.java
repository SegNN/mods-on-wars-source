package com.flpv.alerts;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.regex.Pattern;

public final class AlertFormat {
   public static final int TYPE_MAX = 40;
   public static final int NOTE_MAX = 200;
   private static final Pattern NICK = Pattern.compile("^[A-Za-z0-9_]{3,16}$");
   private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss dd.MM");
   private static final ZoneId MSK = ZoneId.of("Europe/Moscow");
   private static final Map<String, String> TYPES = Map.ofEntries(
      Map.entry("NATIVE_DLL_INJECTION", "в процесс игры внедрена посторонняя нативная DLL"),
      Map.entry("SPOOFED_DRIVER_INJECTION", "внедрение через подменённый драйвер"),
      Map.entry("CHEAT_INJECTOR_RUNNING", "запущена программа-инжектор читов"),
      Map.entry("CHEAT_INJECTOR_WINDOW", "найдено окно инжектора читов"),
      Map.entry("DEBUGGER_ATTACH_DETECTED", "к игре подключён отладчик"),
      Map.entry("ILLEGAL_BYTECODE_TRANSFORM", "посторонняя правка байт-кода классов"),
      Map.entry("RUNTIME_CLASS_RETRANSFORM", "классы изменены на лету (retransform)"),
      Map.entry("CHEAT_INJECTION", "внедрение чита в клиент"),
      Map.entry("UNAUTHORIZED_LAUNCHER_ENTRY", "запуск не через лаунчер"),
      Map.entry("GUARD_TAMPERED", "защита клиента отключена или изменена"),
      Map.entry("CHEAT_SIGNATURE_DETECTED", "найдена сигнатура чита"),
      Map.entry("HOOK_CHEAT_SIGNATURE_DETECTED", "найден хук с сигнатурой чита"),
      Map.entry("UNTRUSTED_CLASS_LOADER_INJECTION", "классы загружены недоверенным загрузчиком")
   );

   private AlertFormat() {
   }

   public static boolean validNick(String var0) {
      return var0 != null && NICK.matcher(var0).matches();
   }

   public static String clean(String var0, int var1) {
      if (var0 == null) {
         return "";
      } else {
         StringBuilder var2 = new StringBuilder(Math.min(var0.length(), var1 + 2));
         boolean var3 = false;
         int var4 = 0;

         while (var4 < var0.length() && var2.length() < var1) {
            int var5 = var0.codePointAt(var4);
            var4 += Character.charCount(var5);
            int var6 = Character.getType(var5);
            if (var5 != 167 && var6 != 15 && var6 != 16 && var6 != 19 && var6 != 0 && var6 != 18 && var6 != 13 && var6 != 14) {
               if (!Character.isWhitespace(var5) && var6 != 12) {
                  if (var2.length() + (var3 ? 1 : 0) + Character.charCount(var5) > var1) {
                     break;
                  }

                  if (var3) {
                     var2.append(' ');
                     var3 = false;
                  }

                  var2.appendCodePoint(var5);
               } else {
                  var3 = var2.length() > 0;
               }
            } else if (var5 == 10 || var5 == 13 || var5 == 9) {
               var3 = var2.length() > 0;
            }
         }

         return var2.toString().trim();
      }
   }

   public static String describe(String var0) {
      return TYPES.get(var0);
   }

   public static String time(long var0) {
      return TIME.format(Instant.ofEpochMilli(var0).atZone(MSK)) + " МСК";
   }
}
