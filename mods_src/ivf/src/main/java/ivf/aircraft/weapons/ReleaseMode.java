package ivf.aircraft.weapons;

public enum ReleaseMode {
   SINGLE,
   PAIR,
   SALVO;

   public ReleaseMode next() {
      return values()[(this.ordinal() + 1) % values().length];
   }

   public static ReleaseMode byId(int id) {
      return id >= 0 && id < values().length ? values()[id] : PAIR;
   }
}
