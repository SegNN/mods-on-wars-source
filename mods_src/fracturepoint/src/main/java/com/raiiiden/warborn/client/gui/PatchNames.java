package com.raiiiden.warborn.client.gui;

import java.util.Locale;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

public final class PatchNames {
   private PatchNames() {
   }

   public static Component displayName(String patchId) {
      if (patchId != null && !patchId.isEmpty()) {
         String key = nameKey(patchId);
         return Language.getInstance().has(key) ? Component.translatable(key) : Component.literal(formatId(patchId));
      } else {
         return Component.empty();
      }
   }

   public static String displayNamePlain(String patchId) {
      return localizedPlain(patchId);
   }

   public static boolean matchesSearch(String patchId, String normalizedQuery) {
      if (normalizedQuery.isEmpty()) {
         return true;
      } else if (patchId.toLowerCase(Locale.ROOT).contains(normalizedQuery)) {
         return true;
      } else {
         String localized = localizedPlain(patchId);
         String localizedLower = localized.toLowerCase(Locale.ROOT);
         if (localizedLower.contains(normalizedQuery)) {
            return true;
         } else {
            for (String word : localizedLower.split("\\s+")) {
               if (word.startsWith(normalizedQuery)) {
                  return true;
               }
            }

            return formatId(patchId).toLowerCase(Locale.ROOT).contains(normalizedQuery);
         }
      }
   }

   private static String localizedPlain(String patchId) {
      if (patchId != null && !patchId.isEmpty()) {
         String key = nameKey(patchId);
         String translated = I18n.get(key, new Object[0]);
         return !translated.equals(key) ? translated : formatId(patchId);
      } else {
         return "";
      }
   }

   private static String nameKey(String patchId) {
      return "warborn.patch.name." + patchId;
   }

   private static String formatId(String id) {
      if (id.endsWith("_patch")) {
         id = id.substring(0, id.length() - 6);
      }

      return id.replace('_', ' ');
   }
}
