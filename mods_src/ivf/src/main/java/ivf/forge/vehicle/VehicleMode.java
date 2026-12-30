package ivf.forge.vehicle;

import java.util.Locale;
import java.util.Optional;

public enum VehicleMode {
   REALISTIC,
   ARCADE;

   public static final VehicleMode DEFAULT = ARCADE;

   public boolean climbAssist() {
      return this == ARCADE;
   }

   public String id() {
      return this.name().toLowerCase(Locale.ROOT);
   }

   public static VehicleMode ofIndex(int index) {
      VehicleMode[] all = values();
      if (index >= 0 && index < all.length) {
         return all[index];
      } else {
         throw new IllegalArgumentException("Vehicle mode");
      }
   }

   public static Optional<VehicleMode> parse(String id) {
      if (id == null) {
         return Optional.empty();
      } else {
         for (VehicleMode mode : values()) {
            if (mode.id().equals(id.toLowerCase(Locale.ROOT))) {
               return Optional.of(mode);
            }
         }

         return Optional.empty();
      }
   }
}
