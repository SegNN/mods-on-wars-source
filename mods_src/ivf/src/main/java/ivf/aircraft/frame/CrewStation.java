package ivf.aircraft.frame;

import ivf.physics.math.Vec3;

public record CrewStation(String id, String body, Vec3 seat, Vec3 up, Vec3 forward, double recline, double gProtection, double timeScale) {
   public static final int MAX = 12;
   public static final double MAX_RECLINE = Math.toRadians(45.0);

   public CrewStation(String id, String body, Vec3 seat, Vec3 up, Vec3 forward, double recline, double gProtection, double timeScale) {
      if (id != null && !id.isEmpty() && body != null && seat != null) {
         up = up.normalized();
         forward = forward.normalized();
         if (Math.abs(up.dot(forward)) > 1.0E-6) {
            throw new IllegalArgumentException("crew station " + id + ": forward is not normal to up");
         } else if (recline >= 0.0 && recline <= MAX_RECLINE + 1.0E-12) {
            if (!Double.isFinite(gProtection) || Math.abs(gProtection) > 3.0) {
               throw new IllegalArgumentException("crew station " + id + ": g protection " + gProtection);
            } else if (!Double.isNaN(timeScale) && !(timeScale > 0.0)) {
               throw new IllegalArgumentException("crew station " + id + ": time scale " + timeScale);
            } else {
               this.id = id;
               this.body = body;
               this.seat = seat;
               this.up = up;
               this.forward = forward;
               this.recline = recline;
               this.gProtection = gProtection;
               this.timeScale = timeScale;
            }
         } else {
            throw new IllegalArgumentException("crew station " + id + ": recline " + Math.toDegrees(recline) + " degrees");
         }
      } else {
         throw new IllegalArgumentException("crew station");
      }
   }

   public static CrewStation seat(String id, String body, Vec3 seat) {
      return new CrewStation(id, body, seat, Vec3.Y, Vec3.Z, 0.0, 0.0, Double.NaN);
   }

   public CrewStation reclined(double degrees) {
      return new CrewStation(this.id, this.body, this.seat, this.up, this.forward, Math.toRadians(degrees), this.gProtection, this.timeScale);
   }

   public CrewStation axes(Vec3 up, Vec3 forward) {
      return new CrewStation(this.id, this.body, this.seat, up, forward, this.recline, this.gProtection, this.timeScale);
   }

   public CrewStation protection(double g) {
      return new CrewStation(this.id, this.body, this.seat, this.up, this.forward, this.recline, g, this.timeScale);
   }

   public CrewStation scaled(double k) {
      return new CrewStation(this.id, this.body, this.seat, this.up, this.forward, this.recline, this.gProtection, k);
   }

   public Vec3 spine() {
      return this.up.multiply(Math.cos(this.recline)).subtract(this.forward.multiply(Math.sin(this.recline)));
   }

   public Vec3 chest() {
      return this.forward.multiply(Math.cos(this.recline)).add(this.up.multiply(Math.sin(this.recline)));
   }

   public Vec3 across() {
      return this.up.cross(this.forward);
   }
}
