package ivf.humvee;

import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import java.util.Map;
import java.util.Objects;
import java.util.Map.Entry;

public final class ParkedPoseGate {
   public static final long HEARTBEAT_TICKS = 20L;
   private long sentTick = Long.MIN_VALUE;
   private Map<String, BodyState> sent;
   private Object telemetry;
   private long quietRevision = -1L;

   public long sentTick() {
      return this.sentTick;
   }

   public boolean quiet(long tick, long revision, Object currentTelemetry, boolean parked) {
      return revision == this.quietRevision
         && parked
         && this.sent != null
         && tick >= this.sentTick
         && tick - this.sentTick < 20L
         && Objects.equals(this.telemetry, currentTelemetry);
   }

   public void quiet(long revision) {
      this.quietRevision = revision;
   }

   public boolean shouldSend(long tick, Map<String, BodyState> poses, Object currentTelemetry, boolean parked) {
      boolean publish = !parked
         || this.sent == null
         || tick < this.sentTick
         || tick - this.sentTick >= 20L
         || !Objects.equals(this.telemetry, currentTelemetry)
         || !this.sent.keySet().equals(poses.keySet());
      if (!publish) {
         for (Entry<String, BodyState> item : poses.entrySet()) {
            BodyState a = this.sent.get(item.getKey());
            BodyState b = item.getValue();
            Quat x = a.rotation();
            Quat y = b.rotation();
            double dot = Math.abs(x.x() * y.x() + x.y() * y.y() + x.z() * y.z() + x.w() * y.w());
            if (b.linearVelocity().lengthSquared() > 2.5E-5
               || b.angularVelocity().lengthSquared() > 2.5E-5
               || a.position().subtract(b.position()).lengthSquared() > 1.0E-8
               || a.centerOfMass().subtract(b.centerOfMass()).lengthSquared() > 1.0E-8
               || dot < 0.99999999875) {
               publish = true;
               break;
            }
         }
      }

      if (publish) {
         this.sentTick = tick;
         this.sent = Map.copyOf(poses);
         this.telemetry = currentTelemetry;
      }

      return publish;
   }
}
