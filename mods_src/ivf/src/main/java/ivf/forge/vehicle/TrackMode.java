package ivf.forge.vehicle;

import java.util.Locale;
import java.util.Optional;

public enum TrackMode {
   SIMPLE,
   CHAIN;

   public static final TrackMode DEFAULT = SIMPLE;
   public static final double GUARD_MILLISECONDS = 40.0;
   public static final int GUARD_TICKS = 10;
   public static final double GOVERNOR_FLOOR = 3.0;
   public static final double GOVERNOR_STEP = 0.25;
   public static final double GOVERNOR_RECOVERY = 0.1;

   public boolean chain() {
      return this == CHAIN;
   }

   public String id() {
      return this.name().toLowerCase(Locale.ROOT);
   }

   public static TrackMode ofIndex(int index) {
      TrackMode[] all = values();
      if (index >= 0 && index < all.length) {
         return all[index];
      } else {
         throw new IllegalArgumentException("Track mode");
      }
   }

   public static Optional<TrackMode> parse(String id) {
      if (id == null) {
         return Optional.empty();
      } else {
         for (TrackMode mode : values()) {
            if (mode.id().equals(id.toLowerCase(Locale.ROOT))) {
               return Optional.of(mode);
            }
         }

         return Optional.empty();
      }
   }
}
