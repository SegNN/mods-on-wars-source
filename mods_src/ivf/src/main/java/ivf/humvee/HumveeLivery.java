package ivf.humvee;

import java.util.Arrays;
import java.util.Optional;

public enum HumveeLivery {
   GREEN("green", "Green"),
   GREEN_2("green2", "Green 2"),
   CAMO("camo", "Camo"),
   SAND("sand", "Sand"),
   VSY("vsy", "VSY"),
   Z("z", "Z"),
   BLACK("black", "Black"),
   CHERNARUS("chernarus", "Chernarus camo"),
   CHERNARUS_2("chernarus2", "Chernarus camo 2"),
   LIGHT_GREEN("light_green", "Light green"),
   V("v", "Green V"),
   UKR_PIXEL("ukr_pixel", "Ukrainian pixel"),
   LIGHT_SAND("light_sand", "Light sand"),
   SAND_CAMO("sand_camo", "Sand camo"),
   BLUE("blue", "Blue"),
   YELLOW("yellow", "Yellow"),
   WHITE("white", "White"),
   RED("red", "Red"),
   OLIVE("olive", "Olive"),
   GRAY("gray", "Gray"),
   GOLD("gold", "Gold"),
   TAN("tan", "Tan"),
   ORANGE("orange", "Orange"),
   BROWN("brown", "Brown"),
   YELLOWWHITE("yellowwhite", "Yellow and white"),
   SEAGREEN("seagreen", "Sea green"),
   MAROON("maroon", "Maroon"),
   POLICE("police", "Police"),
   POLICE2("police2", "Police 2"),
   EXTRAVAGANT("extravagant", "Extravagant"),
   BEIGE("beige", "Beige"),
   SILVER("silver", "Silver"),
   SALMON("salmon", "Salmon"),
   BLUESTRIPE("bluestripe", "Blue stripe"),
   REDSTRIPE("redstripe", "Red stripe"),
   WHITESTRIPE("whitestripe", "White stripe"),
   LIME("lime", "Lime"),
   CAMO_2("camo2", "Camo 2"),
   CAMO_3("camo3", "Camo 3"),
   SAND_IRAQ("sand_iraq", "Iraqi sand"),
   VSY_2("vsy2", "VSY 2"),
   MULTICAM("multicam", "Multicam"),
   ARMY("army", "Army"),
   DESERT("desert", "Desert"),
   FOREST("forest", "Forest"),
   KOLHOZ("kolhoz", "Kolkhoz"),
   RUST("rust", "Rust"),
   PURPLE("purple", "Purple"),
   SNOW("snow", "Snow"),
   URBAN("urban", "Urban"),
   HAZARD("hazard", "Hazard"),
   YELLOW_BLUE("yellow_blue", "Yellow and blue"),
   YELLOW_GREEN("yellow_green", "Yellow and green"),
   TINTED("tinted", "Tinted windows"),
   GRAY_BLUE("gray_blue", "Gray-blue"),
   GRAY_BLUE_2("gray_blue2", "Gray-blue 2"),
   RF_GRAY("rf_gray", "Russian Air Force gray"),
   RF_CAMO("rf_camo", "Russian camo"),
   RF_CAMO_2("rf_camo2", "Russian camo 2"),
   RF_CAMO_3("rf_camo3", "Russian camo 3"),
   UKR_CAMO("ukr_camo", "Ukrainian camo"),
   UKR_GREEN("ukr_green", "Ukrainian green"),
   PMR("pmr", "Transnistria"),
   DIGITAL("digital", "Digital");

   private final String id;
   private final String displayName;

   private HumveeLivery(String id, String displayName) {
      this.id = id;
      this.displayName = displayName;
   }

   public String id() {
      return this.id;
   }

   public String displayName() {
      return this.displayName;
   }

   public String nameRu() {
      return switch (this) {
         case GREEN -> "Зелёный";
         case GREEN_2 -> "Зелёный 2";
         case CAMO -> "Камуфляж";
         case SAND -> "Песок";
         case VSY -> "ВСУ";
         case Z -> "Z";
         case BLACK -> "Чёрный";
         case CHERNARUS -> "Камуфляж «Чернорусь»";
         case CHERNARUS_2 -> "Камуфляж «Чернорусь» 2";
         case LIGHT_GREEN -> "Светло-зелёный";
         case V -> "Зелёный V";
         case UKR_PIXEL -> "Пиксель ВСУ";
         case LIGHT_SAND -> "Светлый песок";
         case SAND_CAMO -> "Песочный камуфляж";
         case BLUE -> "Синий";
         case YELLOW -> "Жёлтый";
         case WHITE -> "Белый";
         case RED -> "Красный";
         case OLIVE -> "Оливковый";
         case GRAY -> "Серый";
         case GOLD -> "Золотой";
         case TAN -> "Светло-коричневый";
         case ORANGE -> "Оранжевый";
         case BROWN -> "Коричневый";
         case YELLOWWHITE -> "Жёлто-белый";
         case SEAGREEN -> "Морская волна";
         case MAROON -> "Бордовый";
         case POLICE -> "Полиция";
         case POLICE2 -> "Полиция 2";
         case EXTRAVAGANT -> "Экстравагантный";
         case BEIGE -> "Бежевый";
         case SILVER -> "Серебристый";
         case SALMON -> "Лососёвый";
         case BLUESTRIPE -> "Синяя полоса";
         case REDSTRIPE -> "Красная полоса";
         case WHITESTRIPE -> "Белая полоса";
         case LIME -> "Лаймовый";
         case CAMO_2 -> "Камуфляж 2";
         case CAMO_3 -> "Камуфляж 3";
         case SAND_IRAQ -> "Иракский песок";
         case VSY_2 -> "ВСУ 2";
         case MULTICAM -> "Мультикам";
         case ARMY -> "Армейский";
         case DESERT -> "Пустыня";
         case FOREST -> "Лес";
         case KOLHOZ -> "Колхозный";
         case RUST -> "Ржавый";
         case PURPLE -> "Фиолетовый";
         case SNOW -> "Зима";
         case URBAN -> "Городской камуфляж";
         case HAZARD -> "Предупреждающий";
         case YELLOW_BLUE -> "Жёлто-синий";
         case YELLOW_GREEN -> "Жёлто-зелёный";
         case TINTED -> "Тонировка";
         case GRAY_BLUE -> "Серо-голубой";
         case GRAY_BLUE_2 -> "Серо-голубой 2";
         case RF_GRAY -> "Серый ВКС РФ";
         case RF_CAMO -> "Камуфляж ВКС РФ";
         case RF_CAMO_2 -> "Камуфляж ВКС РФ 2";
         case RF_CAMO_3 -> "Камуфляж ВКС РФ 3";
         case UKR_CAMO -> "Камуфляж ВСУ";
         case UKR_GREEN -> "Зелёный ВСУ";
         case PMR -> "ПМР";
         case DIGITAL -> "Цифра";
      };
   }

   public boolean humveeAtlas() {
      return this.ordinal() <= Z.ordinal();
   }

   public static Optional<HumveeLivery> parse(String id) {
      return Arrays.stream(values()).filter(v -> v.id.equalsIgnoreCase(id)).findFirst();
   }
}
