package ivf.physics.world;

public record NativeStepCounters(
   long contacts,
   long contactPoints,
   long islands,
   long largestIslandBodies,
   long largestIslandContacts,
   long maxVelocityIterations,
   long maxPositionIterations,
   long temporaryPeakBytes,
   long temporaryAllocations,
   long ccdSweeps
) {
   static NativeStepCounters from(long[] values) {
      if (values.length != 10) {
         throw new IllegalStateException("Unexpected native diagnostic ABI");
      } else {
         return new NativeStepCounters(values[0], values[1], values[2], values[3], values[4], values[5], values[6], values[7], values[8], values[9]);
      }
   }

   NativeStepCounters peak(NativeStepCounters other) {
      return new NativeStepCounters(
         Math.max(this.contacts, other.contacts),
         Math.max(this.contactPoints, other.contactPoints),
         Math.max(this.islands, other.islands),
         Math.max(this.largestIslandBodies, other.largestIslandBodies),
         Math.max(this.largestIslandContacts, other.largestIslandContacts),
         Math.max(this.maxVelocityIterations, other.maxVelocityIterations),
         Math.max(this.maxPositionIterations, other.maxPositionIterations),
         Math.max(this.temporaryPeakBytes, other.temporaryPeakBytes),
         Math.max(this.temporaryAllocations, other.temporaryAllocations),
         Math.max(this.ccdSweeps, other.ccdSweeps)
      );
   }
}
