package com.flpv.data;

import java.util.Locale;

public class FLPVRanks {
   public static enum Rank {
      RECRUIT(0, "Новобранец", "REC"),
      PRIVATE(1, "Рядовой", "PVT"),
      PRIVATE_FIRST_CLASS(2, "Рядовой первого класса", "PFC"),
      SPECIALIST(3, "Специалист", "SPC"),
      CORPORAL(4, "Капрал", "CPL"),
      JUNIOR_SERGEANT(5, "Младший сержант", "SGT"),
      SERGEANT(6, "Сержант", "SFC"),
      MASTER_SERGEANT(7, "Мастер-сержант", "MSG"),
      FIRST_SERGEANT(8, "Первый сержант", "1SG"),
      JUNIOR_LIEUTENANT(9, "Младший лейтенант", "2LT"),
      LIEUTENANT(10, "Лейтенант", "1LT"),
      CAPTAIN(11, "Капитан", "CPT"),
      MAJOR(12, "Майор", "MAJ"),
      LIEUTENANT_COLONEL(13, "Подполковник", "LTC"),
      COLONEL(14, "Полковник", "COL");

      private final int level;
      private final String displayName;
      private final String shortTag;

      private Rank(int var3, String var4, String var5) {
         this.level = var3;
         this.displayName = var4;
         this.shortTag = var5;
      }

      public int level() {
         return this.level;
      }

      public int getId() {
         return this.level;
      }

      public String getDisplayName() {
         return this.displayName;
      }

      public String getShortTag() {
         return this.shortTag;
      }

      public boolean isOfficer() {
         return this.level >= JUNIOR_LIEUTENANT.level;
      }

      public boolean isNco() {
         return this.level >= CORPORAL.level && this.level <= FIRST_SERGEANT.level;
      }

      public boolean isHigherThan(FLPVRanks.Rank var1) {
         return var1 == null ? true : this.level > var1.level;
      }

      public boolean isAtLeast(FLPVRanks.Rank var1) {
         return var1 == null ? true : this.level >= var1.level;
      }

      public static FLPVRanks.Rank byLevel(int var0) {
         for (FLPVRanks.Rank var4 : values()) {
            if (var4.level == var0) {
               return var4;
            }
         }

         return var0 < 0 ? RECRUIT : COLONEL;
      }

      public static FLPVRanks.Rank byId(int var0) {
         return byLevel(var0);
      }

      public static FLPVRanks.Rank byName(String var0) {
         FLPVRanks.Rank var1 = parse(var0);
         return var1 == null ? RECRUIT : var1;
      }

      public static FLPVRanks.Rank parse(String var0) {
         if (var0 != null && !var0.isBlank()) {
            String var1 = var0.trim().toLowerCase(Locale.ROOT).replace('ё', 'е').replace('_', ' ').replaceAll("\\s+", " ");
            if (var1.length() > 1 && var1.startsWith("\"") && var1.endsWith("\"")) {
               var1 = var1.substring(1, var1.length() - 1).trim();
            }

            for (FLPVRanks.Rank var5 : values()) {
               if (var5.name().toLowerCase(Locale.ROOT).replace('_', ' ').equals(var1)
                  || var5.displayName.toLowerCase(Locale.ROOT).equals(var1)
                  || var5.shortTag.toLowerCase(Locale.ROOT).equals(var1)) {
                  return var5;
               }
            }

            try {
               int var7 = Integer.parseInt(var1);
               return var7 >= 0 && var7 <= COLONEL.level ? byLevel(var7) : null;
            } catch (NumberFormatException var6) {
               switch (var1) {
                  case "rec":
                  case "recruit":
                  case "новобранец":
                     return RECRUIT;
                  case "pvt":
                  case "private":
                  case "рядовой":
                     return PRIVATE;
                  case "pfc":
                     return PRIVATE_FIRST_CLASS;
                  case "spc":
                  case "specialist":
                  case "специалист":
                     return SPECIALIST;
                  case "cpl":
                  case "corporal":
                  case "капрал":
                     return CORPORAL;
                  case "sgt":
                     return JUNIOR_SERGEANT;
                  case "sfc":
                     return SERGEANT;
                  case "msg":
                     return MASTER_SERGEANT;
                  case "1sg":
                     return FIRST_SERGEANT;
                  case "2lt":
                     return JUNIOR_LIEUTENANT;
                  case "1lt":
                  case "lt":
                     return LIEUTENANT;
                  case "cpt":
                  case "capt":
                  case "captain":
                  case "капитан":
                     return CAPTAIN;
                  case "maj":
                  case "major":
                  case "майор":
                     return MAJOR;
                  case "ltc":
                  case "подполковник":
                     return LIEUTENANT_COLONEL;
                  case "col":
                  case "colonel":
                  case "полковник":
                     return COLONEL;
                  default:
                     if (var1.contains("новобр") || var1.contains("recruit")) {
                        return RECRUIT;
                     } else if (var1.contains("первого класса") || var1.contains("pfc")) {
                        return PRIVATE_FIRST_CLASS;
                     } else if (var1.contains("специал")) {
                        return SPECIALIST;
                     } else if (var1.contains("рядов") || var1.contains("private")) {
                        return PRIVATE;
                     } else if (var1.contains("капрал") || var1.contains("corporal")) {
                        return CORPORAL;
                     } else if (var1.contains("младш") && var1.contains("серж")) {
                        return JUNIOR_SERGEANT;
                     } else if (var1.contains("мастер")) {
                        return MASTER_SERGEANT;
                     } else if (var1.contains("первый серж")) {
                        return FIRST_SERGEANT;
                     } else if (var1.contains("серж")) {
                        return SERGEANT;
                     } else if (var1.contains("младш") && var1.contains("лейт")) {
                        return JUNIOR_LIEUTENANT;
                     } else if (var1.contains("лейт")) {
                        return LIEUTENANT;
                     } else if (var1.contains("кап")) {
                        return CAPTAIN;
                     } else if (var1.contains("май")) {
                        return MAJOR;
                     } else if (var1.contains("подполк")) {
                        return LIEUTENANT_COLONEL;
                     } else {
                        return var1.contains("полк") ? COLONEL : null;
                     }
               }
            }
         } else {
            return null;
         }
      }
   }

   public static enum Subdivision {
      NONE(0, "Без подразделения", "—"),
      SB(1, "ШТУРМОВОЙ БАТАЛЬОН", "ШБ"),
      RB(2, "РАЗВЕДЫВАТЕЛЬНЫЙ БАТАЛЬОН", "РБ"),
      LB(3, "ЛОГИСТИЧЕСКИЙ БАТАЛЬОН", "ЛБ"),
      VS(4, "ВОЕННО-ВОЗДУШНЫЕ СИЛЫ", "ВС"),
      TB(5, "ТАНКОВЫЙ БАТАЛЬОН", "ТБ"),
      VP(6, "ВОЕННАЯ ПОЛИЦИЯ", "ВП");

      private final int id;
      private final String fullName;
      private final String tag;

      private Subdivision(int var3, String var4, String var5) {
         this.id = var3;
         this.fullName = var4;
         this.tag = var5;
      }

      public int getId() {
         return this.id;
      }

      public String getFullName() {
         return this.fullName;
      }

      public String getTag() {
         return this.tag;
      }

      public static FLPVRanks.Subdivision byId(int var0) {
         for (FLPVRanks.Subdivision var4 : values()) {
            if (var4.id == var0) {
               return var4;
            }
         }

         return NONE;
      }

      public static FLPVRanks.Subdivision byName(String var0) {
         if (var0 != null && !var0.isBlank()) {
            String var1 = var0.trim().toLowerCase(Locale.ROOT);

            for (FLPVRanks.Subdivision var5 : values()) {
               if (var5.name().toLowerCase(Locale.ROOT).equals(var1)
                  || var5.fullName.toLowerCase(Locale.ROOT).equals(var1)
                  || var5.tag.toLowerCase(Locale.ROOT).equals(var1)) {
                  return var5;
               }
            }

            if (var1.contains("штурм") || var1.contains("шб") || var1.equals("sb")) {
               return SB;
            } else if (var1.contains("развед") || var1.contains("рб") || var1.equals("rb")) {
               return RB;
            } else if (var1.contains("логист") || var1.contains("лб") || var1.equals("lb")) {
               return LB;
            } else if (var1.contains("воздуш") || var1.contains("вс") || var1.equals("vs")) {
               return VS;
            } else if (var1.contains("танк") || var1.contains("тб") || var1.equals("tb")) {
               return TB;
            } else {
               return !var1.contains("полиц") && !var1.contains("вп") && !var1.equals("vp") && !var1.equals("mp") ? NONE : VP;
            }
         } else {
            return NONE;
         }
      }
   }
}
