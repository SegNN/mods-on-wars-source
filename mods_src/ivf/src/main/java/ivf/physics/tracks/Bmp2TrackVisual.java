package ivf.physics.tracks;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.world.WorldSnapshot;

public final class Bmp2TrackVisual {
   private Bmp2TrackVisual() {
   }

   public static Bmp2TrackVisual.Pose sample(Bmp2Rig rig, WorldSnapshot frame, int side, int index) {
      return rig.belt().pose(frame, side, index);
   }

   public record Pose(Vec3 position, Quat rotation) {
   }
}
