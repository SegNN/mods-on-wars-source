package ivf.render;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

public enum QmpHandheldPose {
   RPG18("rpg18", 0.4, 0.12259, 0.5),
   RPG26("rpg26", 0.4, 0.12259, 0.5),
   RPG27("rpg27", 0.4, 0.0, 0.1),
   RPO("rpo_a", 0.4, 0.12259, 0.5),
   M72("m72", 0.4, 0.12259, 0.5),
   AT4("at4", 0.4, 0.12259, 0.5),
   RPG29("rpg29", 0.2, 0.0, 0.1),
   SMAW("mk153", 0.2, 0.0, 0.1),
   JAVELIN("javelin", 0.23, 0.0, 0.1),
   IGLA("igla_s", 0.2, 0.0, 0.1),
   STINGER("stinger", 0.2, 0.0, 0.1);

   public static final double SCALE = 1.05;
   public static final double PLAYER_RENDER_SCALE = 0.9375;
   public final String id;
   public final Vec3 normal;
   public final Vec3 aimed;
   public final Vec3 camera;
   private static final Map<String, QmpHandheldPose> BY_ID = Arrays.stream(values()).collect(Collectors.toUnmodifiableMap(p -> p.id, p -> (QmpHandheldPose)p));

   private QmpHandheldPose(String id, double normalZ, double aimedX, double aimedZ) {
      this.id = id;
      this.normal = new Vec3(0.0, -0.03125, normalZ);
      this.aimed = new Vec3(aimedX, 0.0, aimedZ);
      this.camera = id.equals("javelin") ? new Vec3(0.1593, 0.28998, 0.55654) : Vec3.ZERO;
   }

   public static QmpHandheldPose of(String id) {
      return BY_ID.getOrDefault(id, RPG26);
   }

   public Vec3 offset(double aim) {
      double a = Math.max(0.0, Math.min(1.0, aim));
      return this.normal.multiply(1.0 - a).add(this.aimed.multiply(a));
   }

   public QmpHandheldPose.Arms arms(double aim, double pitch, double headYaw, boolean left) {
      Vec3 held = this.offset(aim);
      Vec3 off = new Vec3(0.625 - held.x(), held.y(), held.z());
      double mainYaw = -Math.atan2(held.x(), held.z());
      double offYaw = -Math.atan2(off.x(), off.z());
      return new QmpHandheldPose.Arms(
         (-Math.PI / 2) + pitch - Math.asin(held.y() / held.length()),
         headYaw + (left ? -mainYaw : mainYaw),
         (-Math.PI / 2) + pitch - Math.asin(off.y() / off.length()),
         headYaw + (left ? offYaw : -offYaw)
      );
   }

   public Vec3 bodyOrigin(double aim, double pitch, double headYaw, boolean left, double eyeHeight) {
      Vec3 held = this.offset(aim);
      held = new Vec3(left ? -held.x() : held.x(), held.y(), held.z());
      Vec3 relative = Quat.axisAngle(Vec3.X, pitch).rotate(held).add(new Vec3(left ? 0.3125 : -0.3125, -0.375, 0.0));
      Vec3 model = new Vec3(relative.x() / 0.9375, 1.501 - (eyeHeight + relative.y()) / 0.9375, -relative.z() / 0.9375);
      return Quat.axisAngle(Vec3.Y, headYaw).rotate(model).multiply(16.0);
   }

   public Vec3 viewOrigin(double aim, double pitch, boolean left) {
      Vec3 held = this.offset(aim);
      Vec3 origin = new Vec3((left ? -1 : 1) * (0.3125 - held.x()), -0.375 * Math.cos(pitch) + held.y(), -0.375 * Math.sin(pitch) - held.z());
      if (this.camera != Vec3.ZERO) {
         double a = Math.max(0.0, Math.min(1.0, aim));
         Vec3 optical = new Vec3(this.camera.x(), -this.camera.y(), this.camera.z()).multiply(1.05);
         return origin.multiply(1.0 - a).add(optical.multiply(a));
      } else {
         return origin;
      }
   }

   public static double recoil(double ticks) {
      if (Double.isFinite(ticks) && !(ticks < 0.0) && !(ticks >= 21.0)) {
         double out = Math.min(1.0, ticks / 2.0);
         double back = Math.max(0.0, Math.min(1.0, (ticks - 1.0) / 20.0));
         return 0.7 * (back * back - out);
      } else {
         return 0.0;
      }
   }

   public record Arms(double mainPitch, double mainYaw, double offPitch, double offYaw) {
   }
}
