package ivf.physics.world;

public record BackendOptions(int temporaryBufferBytes, boolean removeCoveredCuboids, boolean cacheFlatContacts, boolean compactSuspension, boolean axialSweep) {
   public BackendOptions(int temporaryBufferBytes, boolean removeCoveredCuboids, boolean cacheFlatContacts) {
      this(temporaryBufferBytes, removeCoveredCuboids, cacheFlatContacts, false, false);
   }

   public BackendOptions(int temporaryBufferBytes, boolean removeCoveredCuboids, boolean cacheFlatContacts, boolean compactSuspension, boolean axialSweep) {
      if (temporaryBufferBytes >= 0 && temporaryBufferBytes <= 536870912) {
         this.temporaryBufferBytes = temporaryBufferBytes;
         this.removeCoveredCuboids = removeCoveredCuboids;
         this.cacheFlatContacts = cacheFlatContacts;
         this.compactSuspension = compactSuspension;
         this.axialSweep = axialSweep;
      } else {
         throw new IllegalArgumentException("Temporary buffer size");
      }
   }

   public static BackendOptions baseline() {
      return new BackendOptions(0, false, false);
   }

   public static BackendOptions defaults() {
      return new BackendOptions(33554432, false, false);
   }
}
