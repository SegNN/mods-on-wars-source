package ivf.aircraft.frame;

import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class CockpitKeys {
   public static final String IVF_PREFIX = "key.categories.ivf";
   public static final String SHARED = "key.categories.ivf_aircraft";
   public static final String MENU = "key.ivf.menu";
   public static final Set<String> VANILLA = Set.of(
      "key.forward",
      "key.left",
      "key.back",
      "key.right",
      "key.jump",
      "key.sneak",
      "key.chat",
      "key.command",
      "key.playerlist",
      "key.screenshot",
      "key.fullscreen",
      "key.togglePerspective",
      "key.smoothCamera"
   );
   private static final Set<String> TALK = Set.of("ptt", "mic", "microphone", "talk", "whisper", "speak", "mumble", "teamspeak", "discord");

   private CockpitKeys() {
   }

   public static boolean voice(String name, String category) {
      return talks(name) || talks(category);
   }

   private static boolean talks(String text) {
      if (text != null && !text.isEmpty()) {
         String s = text.toLowerCase(Locale.ROOT);
         if (s.contains("voice")) {
            return true;
         } else {
            int from = -1;

            for (int i = 0; i <= s.length(); i++) {
               boolean word = i < s.length() && (s.charAt(i) >= 'a' && s.charAt(i) <= 'z' || s.charAt(i) >= '0' && s.charAt(i) <= '9');
               if (word) {
                  if (from < 0) {
                     from = i;
                  }
               } else if (from >= 0) {
                  if (TALK.contains(s.substring(from, i))) {
                     return true;
                  }

                  from = -1;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean listed(String name, String category, List<? extends String> allow) {
      if (allow == null) {
         return false;
      } else {
         for (String entry : allow) {
            if (entry != null && !entry.isBlank()) {
               String e = entry.strip().toLowerCase(Locale.ROOT);
               if (name != null && name.toLowerCase(Locale.ROOT).contains(e) || category != null && category.toLowerCase(Locale.ROOT).contains(e)) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   public static boolean allowed(String name, String category, Set<String> own, List<? extends String> allow) {
      if ((category == null || !category.equals("key.categories.ivf_aircraft") && (own == null || !own.contains(category))) && !"key.ivf.menu".equals(name)) {
         return name != null && VANILLA.contains(name) ? true : voice(name, category) || listed(name, category, allow);
      } else {
         return true;
      }
   }
}
