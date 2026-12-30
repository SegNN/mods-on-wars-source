package ivf.physics.bridge;

import ivf.physics.world.PhysicsWorld;
import ivf.physics.world.WorldSnapshot;
import java.util.Objects;
import java.util.function.IntConsumer;

public final class PhysicsTickClock {
   private final PhysicsWorld world;
   private final int stepsPerTick;

   public PhysicsTickClock(PhysicsWorld world) {
      this.world = Objects.requireNonNull(world);
      double ratio = 0.05 / world.config().fixedStep();
      this.stepsPerTick = (int)Math.round(ratio);
      if (this.stepsPerTick < 1 || Math.abs(ratio - this.stepsPerTick) > 1.0E-10) {
         throw new IllegalArgumentException("Physics rate must divide 20 Hz ticks exactly");
      }
   }

   public int stepsPerTick() {
      return this.stepsPerTick;
   }

   public PhysicsTickClock.Frame tick(IntConsumer beforeStep) {
      return this.tick(beforeStep, i -> {});
   }

   public PhysicsTickClock.Frame tick(IntConsumer beforeStep, IntConsumer afterStep) {
      WorldSnapshot previous = this.world.snapshot();
      this.world.stepBatch(this.stepsPerTick, beforeStep, afterStep);
      return new PhysicsTickClock.Frame(previous, this.world.snapshot());
   }

   public record Frame(WorldSnapshot previous, WorldSnapshot current) {
      public Frame(WorldSnapshot previous, WorldSnapshot current) {
         previous.validateTopology(current);
         this.previous = previous;
         this.current = current;
      }

      public WorldSnapshot interpolated(double partialTick) {
         return this.previous.interpolate(this.current, partialTick);
      }
   }
}
