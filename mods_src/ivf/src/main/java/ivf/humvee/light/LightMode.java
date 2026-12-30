package ivf.humvee.light;

public enum LightMode {
   OFF,
   LOW,
   HIGH;

   private static final LightMode[] VALUES = values();

   public static LightMode of(int id) {
      return id >= 0 && id < VALUES.length ? VALUES[id] : OFF;
   }

   public byte id() {
      return (byte)this.ordinal();
   }

   public LightMode next() {
      return this == OFF ? LOW : (this == LOW ? HIGH : OFF);
   }

   public boolean on() {
      return this != OFF;
   }
}
