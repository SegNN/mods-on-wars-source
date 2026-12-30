package ivf.aircraft.stores;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public enum Su25Variant {
   SU25("su25", false, false),
   SU25K("su25k", false, false),
   SU25K1("su25k1", false, false),
   SU25SM1("su25sm1", true, false),
   SU25SM3("su25sm3", true, true);

   private final String packId;
   private final List<Set<String>> slots;
   public static final int[] POINTS = new int[]{1, 2, 3, 4, 5, 7, 8, 9, 10, 11};
   private static final Set<Integer> DROP_TANK_POINTS = Set.of(3, 5, 7, 9);

   private Su25Variant(String packId, boolean sm, boolean sm3) {
      this.packId = packId;
      Set<String> tip = Set.of("missile_antiair_r60");
      Set<String> outer = Set.of("missile_antiman_s13", "missile_antiman_s8", "bomb_fab250", "bomb_fab500", "missile_antiair_r73", "missile_antitank_s24_25");
      Set<String> middle = Set.of(
         "missile_antiman_s13", "missile_antiman_s8", "bomb_fab250", "bomb_fab500", "missile_antitank_x25ml", "missile_antitank_s24_25"
      );
      Set<String> inner = sm3
         ? Set.of(
            "missile_antiman_s13",
            "missile_antiman_s8",
            "missile_antiman_gsh_23",
            "bomb_fab250",
            "bomb_fab500",
            "missile_antitank_x38mt",
            "bomb_kab500",
            "missile_antitank_s24_25"
         )
         : (
            sm
               ? Set.of(
                  "missile_antiman_s13", "missile_antiman_s8", "missile_antiman_gsh_23", "bomb_fab250", "bomb_fab500", "bomb_kab500", "missile_antitank_s24_25"
               )
               : Set.of(
                  "missile_antiman_s13",
                  "missile_antiman_s8",
                  "missile_antiman_gsh_23",
                  "bomb_fab250",
                  "bomb_fab500",
                  "missile_antitank_x25ml",
                  "missile_antitank_s24_25"
               )
         );
      Set<String> root = sm3
         ? Set.of(
            "missile_antiman_s13",
            "missile_antiman_s8",
            "missile_antiman_gsh_23",
            "bomb_fab250",
            "bomb_fab500",
            "missile_antitank_x29l",
            "missile_antiair_r27",
            "missile_antitank_x29t",
            "missile_antitank_x38mt",
            "bomb_kab500",
            "missile_antitank_s24_25"
         )
         : (
            sm
               ? Set.of(
                  "missile_antiman_s13",
                  "missile_antiman_s8",
                  "missile_antiman_gsh_23",
                  "bomb_fab250",
                  "bomb_fab500",
                  "missile_antitank_x29l",
                  "missile_antiair_r27",
                  "missile_antitank_x29t",
                  "bomb_kab500",
                  "missile_antitank_s24_25"
               )
               : Set.of(
                  "missile_antiman_s13",
                  "missile_antiman_s8",
                  "missile_antiman_gsh_23",
                  "bomb_fab250",
                  "bomb_fab500",
                  "missile_antitank_x29l",
                  "missile_antitank_s24_25"
               )
         );
      List<Set<String>> left = List.of(tip, outer, middle, inner, root);
      ArrayList<Set<String>> all = new ArrayList<>(left);

      for (int i = left.size() - 1; i >= 0; i--) {
         all.add(left.get(i));
      }

      this.slots = List.copyOf(all);
   }

   public String packId() {
      return this.packId;
   }

   public boolean accepts(int station, StoreType store) {
      return store.kind() == StoreType.Kind.DROP_TANK
         ? DROP_TANK_POINTS.contains(POINTS[station])
         : store.packSlot() != null && this.slots.get(station).contains(store.packSlot());
   }

   public List<StoreType> accepted(int station) {
      return StoreCatalog.all().stream().filter(s -> this.accepts(station, s)).toList();
   }

   public static Su25Variant byPackId(String id) {
      for (Su25Variant v : values()) {
         if (v.packId.equals(id)) {
            return v;
         }
      }

      throw new IllegalArgumentException("Unknown Su-25 variant: " + id);
   }
}
