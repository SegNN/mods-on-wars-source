package ivf.humvee;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class VehiclePaints {
   private static final List<VehiclePaints.Dye> GREEN6 = List.of(new VehiclePaints.Dye("green", 6));
   private static final List<VehiclePaints.Dye> WINTER = List.of(new VehiclePaints.Dye("white", 6));
   private static final Map<String, List<VehiclePaints.Paint>> FAMILIES = new LinkedHashMap<>();

   private static VehiclePaints.Paint mi8(HumveeLivery slot, String texture, List<VehiclePaints.Dye> dyes) {
      return paint(slot, "ivf:textures/mi8/mi8_" + texture + ".png", null, dyes);
   }

   private static List<VehiclePaints.Paint> bbmodel(String vehicle, HumveeLivery... slots) {
      ArrayList<VehiclePaints.Paint> list = new ArrayList<>();

      for (HumveeLivery slot : slots) {
         list.add(paint(slot, "ivf:textures/" + vehicle + "/" + vehicle + "_" + slot.id() + ".png", null));
      }

      return List.copyOf(list);
   }

   private VehiclePaints() {
   }

   private static VehiclePaints.Paint tigr(HumveeLivery slot, String atlas, String nameRu, String nameEn, List<VehiclePaints.Dye> dyes) {
      return new VehiclePaints.Paint(slot, slot.id(), nameRu, nameEn, "ivf:textures/tigr/tigr_" + atlas + ".png", null, dyes);
   }

   private static VehiclePaints.Paint humvee(HumveeLivery slot, String atlas, String nameRu, String nameEn, List<VehiclePaints.Dye> dyes) {
      return new VehiclePaints.Paint(slot, slot.id(), nameRu, nameEn, "ivf:textures/humvee/humvee_" + atlas + ".png", null, dyes);
   }

   private static List<VehiclePaints.Paint> own(String vehicle) {
      return ownAt("ivf:textures/" + vehicle + "/" + vehicle + "_");
   }

   private static List<VehiclePaints.Paint> ownAt(String at) {
      List<VehiclePaints.Dye> six = dyes("green", 6);
      return List.of(
         own(HumveeLivery.GREEN, at + "green", "Зелёный", "Green", six),
         own(HumveeLivery.GREEN_2, at + "graygreen", "Серо-зелёный", "Gray-green", six),
         own(HumveeLivery.CAMO, at + "tricolor", "Трёхцветный камуфляж", "Three-colour camo", six),
         own(HumveeLivery.SAND, at + "desert", "Пустыня", "Desert", six),
         own(HumveeLivery.SAND_CAMO, at + "sandgreen", "Песочно-зелёный", "Sand and green", dyes("yellow", 6, "green", 3)),
         own(HumveeLivery.DIGITAL, at + "digital", "Цифра", "Digital", dyes("green", 6, "black", 1)),
         own(HumveeLivery.SNOW, at + "snow", "Зима", "Snow", dyes("white", 6))
      );
   }

   private static VehiclePaints.Paint own(HumveeLivery slot, String texture, String nameRu, String nameEn, List<VehiclePaints.Dye> dyes) {
      return new VehiclePaints.Paint(slot, slot.id(), nameRu, nameEn, texture + ".png", null, dyes);
   }

   private static VehiclePaints.Paint kamaz(HumveeLivery slot, String atlas, String nameRu, String nameEn, List<VehiclePaints.Dye> dyes) {
      return new VehiclePaints.Paint(slot, slot.id(), nameRu, nameEn, "ivf:textures/kamaz4350/kamaz4350_" + atlas + ".png", null, dyes);
   }

   private static VehiclePaints.Paint pitbike(HumveeLivery slot, String atlas, String nameRu, String nameEn, List<VehiclePaints.Dye> dyes) {
      return new VehiclePaints.Paint(slot, slot.id(), nameRu, nameEn, "ivf:textures/pitbike/pitbike_" + atlas + ".png", null, dyes);
   }

   private static VehiclePaints.Paint paint(HumveeLivery slot, String texture, String wheel) {
      return paint(slot, texture, wheel, GREEN6);
   }

   private static VehiclePaints.Paint paint(HumveeLivery slot, String texture, String wheel, List<VehiclePaints.Dye> dyes) {
      return new VehiclePaints.Paint(slot, slot.id(), slot.nameRu(), slot.displayName(), texture, wheel, dyes);
   }

   private static List<VehiclePaints.Dye> dyes(Object... pairs) {
      ArrayList<VehiclePaints.Dye> list = new ArrayList<>();

      for (int i = 0; i < pairs.length; i += 2) {
         list.add(new VehiclePaints.Dye((String)pairs[i], (Integer)pairs[i + 1]));
      }

      return List.copyOf(list);
   }

   public static List<VehiclePaints.Paint> of(String family) {
      List<VehiclePaints.Paint> list = FAMILIES.get(family);
      if (list == null) {
         throw new IllegalArgumentException("Vehicle family " + family);
      } else {
         return list;
      }
   }

   public static Set<String> families() {
      return Collections.unmodifiableSet(FAMILIES.keySet());
   }

   public static Optional<VehiclePaints.Paint> paint(String family, HumveeLivery slot) {
      return of(family).stream().filter(p -> p.slot() == slot).findFirst();
   }

   public static Optional<VehiclePaints.Paint> paint(String family, String id) {
      return id == null ? Optional.empty() : of(family).stream().filter(p -> p.id().equalsIgnoreCase(id)).findFirst();
   }

   public static HumveeLivery resolve(String family, HumveeLivery slot) {
      return paint(family, slot).isPresent() ? slot : of(family).get(0).slot();
   }

   public static HumveeLivery cycle(String family, HumveeLivery slot, int step) {
      List<VehiclePaints.Paint> list = of(family);
      int index = 0;

      for (int i = 0; i < list.size(); i++) {
         if (list.get(i).slot() == slot) {
            index = i;
         }
      }

      return list.get(Math.floorMod(index + step, list.size())).slot();
   }

   static {
      FAMILIES.put(
         "humvee",
         List.of(
            humvee(HumveeLivery.GREEN, "green", "Зелёный", "Green", GREEN6),
            humvee(HumveeLivery.GREEN_2, "graygreen", "Серо-зелёный", "Gray-green", GREEN6),
            humvee(HumveeLivery.CAMO, "tricolor", "Трёхцветный камуфляж", "Three-colour camo", GREEN6),
            humvee(HumveeLivery.SAND, "desert", "Пустыня", "Desert", GREEN6),
            humvee(HumveeLivery.SAND_CAMO, "sandgreen", "Песочно-зелёный", "Sand and green", dyes("yellow", 6, "green", 3)),
            humvee(HumveeLivery.DIGITAL, "digital", "Цифра", "Digital", dyes("green", 6, "black", 1)),
            humvee(HumveeLivery.SNOW, "snow", "Зима", "Snow", WINTER)
         )
      );
      FAMILIES.put(
         "tigr",
         List.of(
            tigr(HumveeLivery.GREEN, "green", "Зелёный", "Green", GREEN6),
            tigr(HumveeLivery.GREEN_2, "graygreen", "Серо-зелёный", "Gray-green", GREEN6),
            tigr(HumveeLivery.CAMO, "tricolor", "Трёхцветный камуфляж", "Three-colour camo", GREEN6),
            tigr(HumveeLivery.SAND, "desert", "Пустыня", "Desert", GREEN6),
            tigr(HumveeLivery.SAND_CAMO, "sandgreen", "Песочно-зелёный", "Sand and green", dyes("yellow", 6, "green", 3)),
            tigr(HumveeLivery.DIGITAL, "digital", "Цифра", "Digital", dyes("green", 6, "black", 1)),
            tigr(HumveeLivery.SNOW, "snow", "Зима", "Snow", WINTER)
         )
      );
      FAMILIES.put("maxxpro", own("maxxpro"));
      FAMILIES.put(
         "m939",
         List.of(
            paint(HumveeLivery.GREEN, "ivf:textures/m939/m939.png", null),
            paint(HumveeLivery.FOREST, "ivf:textures/m939/m939_forest.png", null),
            paint(HumveeLivery.SNOW, "ivf:textures/m939/m939_snow.png", null, dyes("white", 6)),
            paint(HumveeLivery.SAND, "ivf:textures/m939/m939_sand.png", null, dyes("yellow", 6, "white", 1))
         )
      );
      FAMILIES.put("toyota", own("toyota"));
      FAMILIES.put(
         "pitbike",
         List.of(
            pitbike(HumveeLivery.GREEN, "green", "Зелёный", "Green", GREEN6),
            pitbike(HumveeLivery.BLACK, "black", "Чёрный", "Black", dyes("black", 6)),
            pitbike(HumveeLivery.CAMO, "tricolor", "Трёхцветный камуфляж", "Three-colour camo", GREEN6),
            pitbike(HumveeLivery.SAND, "desert", "Пустыня", "Desert", dyes("yellow", 6)),
            pitbike(HumveeLivery.DIGITAL, "digital", "Цифра", "Digital", dyes("green", 6, "black", 1)),
            pitbike(HumveeLivery.SNOW, "snow", "Зима", "Snow", WINTER)
         )
      );
      List<VehiclePaints.Dye> camo = dyes("yellow", 6, "green", 6, "white", 4);
      FAMILIES.put("bmp2", ownAt("ivf:textures/bb/bmp2/bmp2_"));
      FAMILIES.put("bmp2d", ownAt("ivf:textures/bb/bmp2/bmp2_"));
      FAMILIES.put("t72", ownAt("ivf:textures/bb/t72/t72_"));
      FAMILIES.put("tos1a", ownAt("ivf:textures/bb/tos1a/tos1a_"));
      FAMILIES.put("t72av", ownAt("ivf:textures/bb/t72/t72_"));
      FAMILIES.put("bradley", ownAt("ivf:textures/bb/bradley/bradley_"));
      FAMILIES.put("abrams", ownAt("ivf:textures/bb/abrams/abrams_"));
      FAMILIES.put("t64", ownAt("ivf:textures/bb/t64/t64_"));
      FAMILIES.put("t84", ownAt("ivf:textures/bb/t84/t84_"));
      FAMILIES.put("leopard", ownAt("ivf:textures/bb/leopard/leopard_"));

      for (String[] v : new String[][]{{"cv90", "cv9035"}, {"leclerc", "leclerc"}}) {
         String t = "ivf:textures/bb/" + v[0] + "/" + v[1] + "_";
         FAMILIES.put(
            v[0],
            List.of(
               paint(HumveeLivery.CAMO, t + "nato.png", null, camo),
               paint(HumveeLivery.FOREST, t + "forest.png", null, GREEN6),
               paint(HumveeLivery.SNOW, t + "snow.png", null, dyes("white", 6)),
               paint(HumveeLivery.SAND, t + "sand.png", null, dyes("yellow", 6, "white", 1))
            )
         );
      }

      FAMILIES.put("bmd4", ownAt("ivf:textures/bb/bmd4/bmd4_"));
      FAMILIES.put("bmp2m", ownAt("ivf:textures/bb/bmp2/bmp2_"));
      FAMILIES.put(
         "scout",
         bbmodel(
            "scout",
            HumveeLivery.BLUE,
            HumveeLivery.YELLOW,
            HumveeLivery.WHITE,
            HumveeLivery.RED,
            HumveeLivery.OLIVE,
            HumveeLivery.BLACK,
            HumveeLivery.GRAY,
            HumveeLivery.GOLD,
            HumveeLivery.TAN,
            HumveeLivery.ORANGE,
            HumveeLivery.BROWN,
            HumveeLivery.YELLOWWHITE,
            HumveeLivery.SEAGREEN,
            HumveeLivery.MAROON,
            HumveeLivery.SNOW,
            HumveeLivery.CAMO
         )
      );
      FAMILIES.put(
         "merc230",
         bbmodel(
            "merc230",
            HumveeLivery.BLUE,
            HumveeLivery.WHITE,
            HumveeLivery.SEAGREEN,
            HumveeLivery.MAROON,
            HumveeLivery.BROWN,
            HumveeLivery.GREEN,
            HumveeLivery.POLICE,
            HumveeLivery.POLICE2,
            HumveeLivery.BLACK,
            HumveeLivery.RED,
            HumveeLivery.GRAY,
            HumveeLivery.EXTRAVAGANT,
            HumveeLivery.OLIVE,
            HumveeLivery.BEIGE,
            HumveeLivery.SILVER,
            HumveeLivery.YELLOW,
            HumveeLivery.SALMON,
            HumveeLivery.SNOW
         )
      );
      FAMILIES.put(
         "fordmustang69",
         bbmodel(
            "fordmustang69",
            HumveeLivery.RED,
            HumveeLivery.YELLOW,
            HumveeLivery.BLACK,
            HumveeLivery.SILVER,
            HumveeLivery.EXTRAVAGANT,
            HumveeLivery.ORANGE,
            HumveeLivery.WHITE,
            HumveeLivery.SEAGREEN,
            HumveeLivery.BLUESTRIPE,
            HumveeLivery.REDSTRIPE,
            HumveeLivery.WHITESTRIPE,
            HumveeLivery.LIME,
            HumveeLivery.POLICE,
            HumveeLivery.SNOW
         )
      );
      FAMILIES.put(
         "quad",
         bbmodel(
            "quad",
            HumveeLivery.WHITE,
            HumveeLivery.OLIVE,
            HumveeLivery.GREEN,
            HumveeLivery.RED,
            HumveeLivery.YELLOW,
            HumveeLivery.TAN,
            HumveeLivery.GRAY,
            HumveeLivery.ORANGE,
            HumveeLivery.SNOW,
            HumveeLivery.CAMO
         )
      );
      FAMILIES.put(
         "vaz2107",
         bbmodel(
            "vaz2107",
            HumveeLivery.GRAY,
            HumveeLivery.WHITE,
            HumveeLivery.RED,
            HumveeLivery.GREEN,
            HumveeLivery.BLUE,
            HumveeLivery.BEIGE,
            HumveeLivery.PURPLE,
            HumveeLivery.CAMO,
            HumveeLivery.SNOW,
            HumveeLivery.SAND_CAMO,
            HumveeLivery.URBAN,
            HumveeLivery.RUST,
            HumveeLivery.HAZARD
         )
      );
      FAMILIES.put("paz3205", bbmodel("paz3205", HumveeLivery.GRAY, HumveeLivery.YELLOW, HumveeLivery.BEIGE, HumveeLivery.ARMY, HumveeLivery.SNOW));
      FAMILIES.put(
         "gazelle",
         bbmodel(
            "gazelle",
            HumveeLivery.ORANGE,
            HumveeLivery.YELLOW,
            HumveeLivery.YELLOW_BLUE,
            HumveeLivery.YELLOW_GREEN,
            HumveeLivery.GRAY,
            HumveeLivery.BLUE,
            HumveeLivery.SNOW
         )
      );
      FAMILIES.put("landcruiser", bbmodel("landcruiser", HumveeLivery.BLACK, HumveeLivery.TINTED, HumveeLivery.SNOW, HumveeLivery.GREEN, HumveeLivery.CAMO));
      FAMILIES.put("suburban", bbmodel("suburban", HumveeLivery.BLACK, HumveeLivery.SNOW, HumveeLivery.GREEN, HumveeLivery.CAMO));
      FAMILIES.put("uaz469", bbmodel("uaz469", HumveeLivery.GREEN, HumveeLivery.SNOW, HumveeLivery.CAMO, HumveeLivery.DIGITAL));
      FAMILIES.put("uaz452", bbmodel("uaz452", HumveeLivery.GREEN, HumveeLivery.SNOW, HumveeLivery.CAMO, HumveeLivery.DIGITAL));
      FAMILIES.put("brdm2", own("brdm2"));
      FAMILIES.put("ural4320", own("ural4320"));
      FAMILIES.put("ural4320_s60", FAMILIES.get("ural4320"));
      FAMILIES.put("btr80", own("btr80"));
      FAMILIES.put("varta", own("varta"));
      FAMILIES.put("sprutb", own("sprutb"));
      FAMILIES.put(
         "kamaz4350",
         List.of(
            kamaz(HumveeLivery.GREEN, "green", "Зелёный", "Green", GREEN6),
            kamaz(HumveeLivery.GREEN_2, "graygreen", "Серо-зелёный", "Gray-green", GREEN6),
            kamaz(HumveeLivery.CAMO, "tricolor", "Трёхцветный камуфляж", "Three-colour camo", GREEN6),
            kamaz(HumveeLivery.SAND, "desert", "Пустыня", "Desert", GREEN6),
            kamaz(HumveeLivery.SAND_CAMO, "sandgreen", "Песочно-зелёный", "Sand and green", dyes("yellow", 6, "green", 3)),
            kamaz(HumveeLivery.DIGITAL, "digital", "Цифра", "Digital", dyes("green", 6, "black", 1)),
            kamaz(HumveeLivery.SNOW, "snow", "Зима", "Snow", WINTER)
         )
      );
      FAMILIES.put("bm21", own("bm21"));
      FAMILIES.put("himars", own("himars"));
      ArrayList<VehiclePaints.Paint> scorpion = new ArrayList<>(own("scorpion"));
      scorpion.add(own(HumveeLivery.FOREST, "ivf:textures/scorpion/scorpion_nato", "Лесной", "Woodland", dyes("green", 4, "brown", 3)));
      scorpion.add(own(HumveeLivery.CAMO_2, "ivf:textures/scorpion/scorpion_parade", "Зимний по зелёному", "Winter over green", dyes("green", 3, "white", 4)));
      FAMILIES.put("scorpion", List.copyOf(scorpion));
      List<VehiclePaints.Dye> mi8camo = dyes("green", 6, "brown", 4);
      FAMILIES.put(
         "mi8",
         List.of(
            mi8(HumveeLivery.CAMO, "camo", dyes("green", 6, "yellow", 4)),
            mi8(HumveeLivery.RF_CAMO, "rf_camo", mi8camo),
            mi8(HumveeLivery.RF_CAMO_2, "rf_camo2", mi8camo),
            mi8(HumveeLivery.RF_CAMO_3, "rf_camo3", mi8camo),
            mi8(HumveeLivery.GRAY_BLUE, "gray_blue", dyes("light_blue", 4, "gray", 4)),
            mi8(HumveeLivery.RF_GRAY, "rf_gray", dyes("gray", 6)),
            mi8(HumveeLivery.GRAY_BLUE_2, "gray_blue2", dyes("light_blue", 4, "light_gray", 4)),
            mi8(HumveeLivery.SAND, "sand", dyes("yellow", 6, "white", 1)),
            mi8(HumveeLivery.UKR_CAMO, "ukr_camo", mi8camo),
            mi8(HumveeLivery.UKR_GREEN, "ukr_green", dyes("green", 6, "white", 2)),
            mi8(HumveeLivery.PMR, "pmr", dyes("green", 6, "red", 2)),
            mi8(HumveeLivery.SNOW, "snow", WINTER)
         )
      );
   }

   public record Dye(String colour, int count) {
      public Dye(String colour, int count) {
         Objects.requireNonNull(colour);
         if (count < 1) {
            throw new IllegalArgumentException("Dye count");
         } else {
            this.colour = colour;
            this.count = count;
         }
      }
   }

   public record Paint(HumveeLivery slot, String id, String nameRu, String nameEn, String texture, String wheelTexture, List<VehiclePaints.Dye> dyes) {
      public Paint(HumveeLivery slot, String id, String nameRu, String nameEn, String texture, String wheelTexture, List<VehiclePaints.Dye> dyes) {
         dyes = List.copyOf(dyes);
         this.slot = slot;
         this.id = id;
         this.nameRu = nameRu;
         this.nameEn = nameEn;
         this.texture = texture;
         this.wheelTexture = wheelTexture;
         this.dyes = dyes;
      }
   }
}
