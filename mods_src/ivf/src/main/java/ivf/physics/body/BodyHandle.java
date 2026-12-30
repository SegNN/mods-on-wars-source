package ivf.physics.body;

import java.util.Objects;
import java.util.UUID;

public class BodyHandle {
   private final UUID worldId;
   private final String id;
   private final long generation;
   private final int hash;

   public BodyHandle(UUID worldId, String id, long generation) {
      this.worldId = worldId;
      this.id = id;
      this.generation = generation;
      int r = id == null ? 0 : id.hashCode();
      r = 31 * r + (worldId == null ? 0 : worldId.hashCode());
      this.hash = 31 * r + Long.hashCode(generation);
   }

   public final UUID worldId() {
      return this.worldId;
   }

   public final String id() {
      return this.id;
   }

   public final long generation() {
      return this.generation;
   }

   @Override
   public final boolean equals(Object o) {
      if (this == o) {
         return true;
      } else {
         return !(o instanceof BodyHandle h)
            ? false
            : this.generation == h.generation && this.hash == h.hash && Objects.equals(this.id, h.id) && Objects.equals(this.worldId, h.worldId);
      }
   }

   @Override
   public final int hashCode() {
      return this.hash;
   }

   @Override
   public final String toString() {
      return "BodyHandle[worldId=" + this.worldId + ", id=" + this.id + ", generation=" + this.generation + "]";
   }
}
