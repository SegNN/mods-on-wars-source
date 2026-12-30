package ivf.aircraft.stores;

import ivf.physics.math.Vec3;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class StoreCatalog {
   private static final Map<String, StoreType> BY_ID = new LinkedHashMap<>();
   public static final StoreType FAB_250 = add(
      new StoreType(
         "fab250",
         "ФАБ-250М-62",
         StoreType.Kind.BOMB,
         "fab250_l",
         "bomb_fab250",
         0.0,
         1,
         227.0,
         0.0,
         1.924,
         0.3,
         0.55,
         0.49,
         0.24,
         at(-0.205, -0.479),
         at(-0.205, -0.479),
         true,
         "227 kg, L 1924 mm, D 300 mm: ru/en wiki (V2, one origin); fin span model; base ratio EST (M-62 boat-tail); pack model is the M-62 shape"
      )
   );
   public static final StoreType FAB_500 = add(
      new StoreType(
         "fab500",
         "ФАБ-500М-62",
         StoreType.Kind.BOMB,
         "fab500_l",
         "bomb_fab500",
         0.0,
         1,
         500.0,
         0.0,
         2.425,
         0.4,
         0.55,
         0.55,
         0.32,
         at(-0.225, -0.483),
         at(-0.225, -0.483),
         true,
         "500 kg (497 without fuze), L 2425 mm (2470 ru.wiki), D 400 mm: ru.wiki, vpk.name (V2); fin span model; base EST"
      )
   );
   public static final StoreType KAB_500KR = add(
      new StoreType(
         "kab500kr",
         "КАБ-500Кр",
         StoreType.Kind.BOMB,
         "kab500_l",
         "bomb_kab500",
         0.0,
         1,
         520.0,
         0.0,
         3.05,
         0.35,
         0.6,
         0.75,
         0.28,
         at(-0.211, -0.057),
         at(-0.211, -0.057),
         true,
         "520 kg, L 3050, D 350, span 750 mm: ru.wiki + roe page (V2); Su-25T weapon (on SM variants only in the pack)"
      )
   );
   public static final StoreType KAB_500L = add(
      new StoreType(
         "kab500l",
         "КАБ-500Л",
         StoreType.Kind.BOMB,
         "kab500l_l",
         "bomb_kab500",
         0.0,
         1,
         534.0,
         0.0,
         3.05,
         0.4,
         0.6,
         0.75,
         0.32,
         at(-0.211, -0.016),
         at(-0.211, -0.016),
         true,
         "534 kg (525 en.wiki), L 3050, D 400, span 750 mm: sources differ"
      )
   );
   public static final StoreType KAB_500S = add(
      new StoreType(
         "kab500s",
         "КАБ-500С-Э",
         StoreType.Kind.BOMB,
         "kab500g_l",
         "bomb_kab500",
         0.0,
         1,
         560.0,
         0.0,
         3.0,
         0.4,
         0.6,
         0.75,
         0.32,
         at(-0.211, -0.152),
         at(-0.211, -0.152),
         true,
         "560 kg, L 3000, D 400, span 750 mm: ru.wiki, Korotchenko (V2); Su-25SM3 (S1)"
      )
   );
   public static final StoreType B_8M1 = add(
      new StoreType(
         "b8m1",
         "Б-8М1 (20 × С-8КОМ)",
         StoreType.Kind.ROCKET_POD,
         "s8",
         "missile_antiman_s8",
         160.0,
         20,
         11.3,
         0.0,
         2.76,
         0.52,
         1.0,
         0.0,
         0.0,
         at(-0.38, 0.035),
         at(-0.38, 0.035),
         true,
         "pod 160 kg empty (150 Vympel), L 2760, D 520 mm (V2 dims); S-8KOM 11.3 kg (V2); loaded 386 kg here vs 450 kg Vympel (heavier S-8 variants). The pack names its pod B-8V20A (helicopter pod, 123 kg empty): the Su-25 carries the B-8M1"
      )
   );
   public static final StoreType B_13L = add(
      new StoreType(
         "b13l",
         "Б-13Л (5 × С-13ОФ)",
         StoreType.Kind.ROCKET_POD,
         "s13",
         "missile_antiman_s13",
         160.0,
         5,
         69.0,
         0.0,
         3.558,
         0.41,
         1.0,
         0.0,
         0.0,
         at(-0.296, -0.047),
         at(-0.296, -0.047),
         true,
         "pod 160 kg empty, L 3558, D 410 mm (V2: aviaros, Vympel, DCS); S-13OF 69 kg (V2); loaded 505 kg (535 / 510 in sources)"
      )
   );
   public static final StoreType S_24B = add(
      new StoreType(
         "s24b",
         "С-24Б на АПУ-68УМ2",
         StoreType.Kind.ROCKET,
         "s24_pylon",
         "missile_antitank_s24_25",
         40.0,
         1,
         235.0,
         0.0,
         2.33,
         0.24,
         1.0,
         0.6,
         0.19,
         at(-0.394, 0.048),
         at(-0.065, -0.192),
         true,
         "S-24B 235 kg, L 2330, D 240, fin span 600 mm (V2: ru.wiki, DCS); APU-68UM2 40 kg (S1 [D])"
      )
   );
   public static final StoreType S_25OF = add(
      new StoreType(
         "s25of",
         "С-25-ОФ в О-25",
         StoreType.Kind.ROCKET,
         "s25_pylon",
         "missile_antitank_s24_25",
         100.0,
         1,
         410.0,
         0.0,
         3.56,
         0.34,
         0.78,
         0.6,
         0.27,
         at(-0.267, 0.421),
         at(-0.227, -0.449),
         true,
         "S-25-OF 410 kg, L 3560, D 340/266 mm (ru.wiki; aviaros/DCS give 381-480 kg: sources differ); O-25 tube 100 kg EST (not found)"
      )
   );
   public static final StoreType KH_25ML = add(
      new StoreType(
         "kh25ml",
         "Х-25МЛ на АПУ-68УМ2",
         StoreType.Kind.MISSILE,
         "x25ml_l",
         "missile_antitank_x25ml",
         40.0,
         1,
         299.0,
         0.0,
         3.705,
         0.275,
         0.9,
         0.755,
         0.22,
         at(-0.164, 0.022),
         at(-0.05, 0.0),
         true,
         "299 kg, L 3705, D 275, span 755 mm (V2: ru/en wiki, KTRV); APU-68UM2 40 kg (S1 [D]); launcher position EST"
      )
   );
   public static final StoreType KH_29L = add(
      new StoreType(
         "kh29l",
         "Х-29Л на АКУ-58",
         StoreType.Kind.MISSILE,
         "x29l_pylon",
         "missile_antitank_x29l",
         185.0,
         1,
         657.0,
         0.0,
         3.875,
         0.38,
         0.9,
         1.1,
         0.3,
         at(-0.413, 0.122),
         at(-0.068, -0.508),
         true,
         "657-660 kg, L 3875-3900, D 380, span 1100 mm (V2); AKU-58 ~185 kg (S1, sovetarmy forum)"
      )
   );
   public static final StoreType KH_29T = add(
      new StoreType(
         "kh29t",
         "Х-29Т на АКУ-58",
         StoreType.Kind.MISSILE,
         "x29t_pylon",
         "missile_antitank_x29t",
         185.0,
         1,
         685.0,
         0.0,
         3.875,
         0.38,
         0.9,
         1.1,
         0.3,
         at(-0.405, 0.003),
         at(-0.068, -0.508),
         true,
         "680-685 kg (V2), same airframe as Kh-29L; AKU-58 ~185 kg (S1)"
      )
   );
   public static final StoreType KH_38MT = add(
      new StoreType(
         "kh38mt",
         "Х-38МТ",
         StoreType.Kind.MISSILE,
         "x38_pylon",
         "missile_antitank_x38mt",
         185.0,
         1,
         520.0,
         0.0,
         4.2,
         0.31,
         0.9,
         0.46,
         0.25,
         at(-0.443, 0.574),
         at(-0.079, 0.002),
         true,
         "520 kg, L 4.2 m, D 0.31 m (S1 ru.wiki); span model; launcher mass EST as AKU-58 (not found); Su-25SM3 carrier per ru.wiki (S1)"
      )
   );
   public static final StoreType R_60M = add(
      new StoreType(
         "r60m",
         "Р-60М на АПУ-60-1",
         StoreType.Kind.AIR_TO_AIR,
         "r60_l",
         "missile_antiair_r60",
         32.0,
         1,
         44.0,
         0.0,
         2.138,
         0.12,
         0.9,
         0.39,
         0.1,
         at(-0.292, 0.579),
         at(-0.066, 0.048),
         true,
         "44-45 kg, L 2138, D 120, span 390 mm (V2); APU-60-1 32 kg (S1 ru.wiki R-60)"
      )
   );
   public static final StoreType R_73 = add(
      new StoreType(
         "r73",
         "Р-73",
         StoreType.Kind.AIR_TO_AIR,
         "r73_l",
         "missile_antiair_r73",
         40.0,
         1,
         105.0,
         0.0,
         2.9,
         0.17,
         0.9,
         0.51,
         0.14,
         at(-0.138, -0.002),
         at(-0.05, 0.0),
         true,
         "105 kg, L 2900-2930, D 170, fin span 510 mm (V2); launcher P-72-1D mass not found: 40 kg EST; on SM/SM3 at points 2 and 10 ([D], ru.wiki)"
      )
   );
   public static final StoreType R_27R = add(
      new StoreType(
         "r27r",
         "Р-27Р (только пак)",
         StoreType.Kind.AIR_TO_AIR,
         "r27r_pylon",
         "missile_antiair_r27",
         40.0,
         1,
         253.0,
         0.0,
         4.08,
         0.23,
         0.9,
         0.972,
         0.3,
         at(-0.327, -0.236),
         at(-0.079, 0.002),
         false,
         "253 kg, L 4080, D 230, rudders 972 mm (V2); launcher mass EST. NOT a Su-25 weapon (absent from every carrier list): the pack's SM1/SM3 take it"
      )
   );
   public static final StoreType R_27T = add(
      new StoreType(
         "r27t",
         "Р-27Т (только пак)",
         StoreType.Kind.AIR_TO_AIR,
         "r27t_pylon",
         "missile_antiair_r27",
         40.0,
         1,
         245.0,
         0.0,
         3.795,
         0.23,
         0.9,
         0.972,
         0.3,
         at(-0.327, -0.341),
         at(-0.079, 0.002),
         false,
         "245-253 kg, L 3795 (S1), D 230 mm; launcher mass EST. NOT a Su-25 weapon: kept because the pack hangs it"
      )
   );
   public static final StoreType SPPU_22 = add(
      new StoreType(
         "sppu22",
         "СППУ-22-01 (ГШ-23Л, 260 патронов)",
         StoreType.Kind.GUN_POD,
         "gsh_23",
         "missile_antiman_gsh_23",
         235.5,
         260,
         0.325,
         0.0,
         3.8,
         0.43,
         1.0,
         0.0,
         0.0,
         at(-0.222, -0.13),
         at(-0.222, -0.13),
         true,
         "loaded ~320 kg (705 lb, V2), 260 rounds (V2; 250 in one source), 23x115 round 0.32-0.325 kg (V2); empty 235.5 kg = 320 - 260 x 0.325 (derived); L ~3.8 m (V2), D 0.43 m EST (pack model)"
      )
   );
   public static final StoreType PTB_800 = add(
      new StoreType(
         "ptb800",
         "ПТБ-800",
         StoreType.Kind.DROP_TANK,
         null,
         null,
         110.0,
         0,
         0.0,
         820.0,
         4.3,
         0.56,
         0.3,
         0.9,
         0.35,
         at(-0.4, 0.0),
         at(-0.4, 0.0),
         true,
         "nominal 800 l, 820 l usable ([B], armedconflicts; 840 l ru.wiki); 110 kg empty with its pylon unit ([D], S1); D ~560 mm (forum measure, EST); L 4.3 m EST (not found); on points 3, 5, 7, 9 ([B], S1)"
      )
   );

   private StoreCatalog() {
   }

   private static Vec3 at(double y, double z) {
      return new Vec3(0.0, y, z);
   }

   private static StoreType add(StoreType type) {
      if (BY_ID.put(type.id(), type) != null) {
         throw new IllegalStateException(type.id());
      } else {
         return type;
      }
   }

   public static List<StoreType> all() {
      return List.copyOf(BY_ID.values());
   }

   public static StoreType byId(String id) {
      StoreType type = BY_ID.get(id);
      if (type == null) {
         throw new IllegalArgumentException("Unknown store: " + id);
      } else {
         return type;
      }
   }

   public static boolean exists(String id) {
      return BY_ID.containsKey(id);
   }
}
