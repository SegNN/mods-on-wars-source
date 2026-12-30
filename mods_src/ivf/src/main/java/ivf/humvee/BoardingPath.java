package ivf.humvee;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class BoardingPath {
   static final double LEG = 0.703125;
   static final double BACK = 0.703125;
   static final double EYE = 0.2132500000000001;
   static final double JOINT = 0.123046875;
   static final double FOOT = 0.12;
   static final double CROUCH = 0.62;
   static final double STAND = 0.685;
   private static final double RISE = 0.55;
   private static final double HEAD = 0.5;
   private static final double HURRY = 1.5;
   private final BoardingPath.Curve hip = new BoardingPath.Curve(3);
   private final BoardingPath.Curve turn = new BoardingPath.Curve(1);
   private final BoardingPath.Curve bend = new BoardingPath.Curve(2);
   private final BoardingPath.Curve look = new BoardingPath.Curve(2);
   private final BoardingPath.Curve size = new BoardingPath.Curve(1);
   private final List<BoardingPath.Move> left = new ArrayList<>();
   private final List<BoardingPath.Move> right = new ArrayList<>();
   private final List<BoardingPath.Move> leftHand = new ArrayList<>();
   private final List<BoardingPath.Move> rightHand = new ArrayList<>();
   private final Vec3 startLeft;
   private final Vec3 startRight;
   private final BoardingPath.Seat seat;
   private double seconds;
   private double settle;
   private double rate = 1.0;

   public BoardingPath(BoardingPath.Way way, BoardingPath.Seat seat, Vec3 start, double startYaw) {
      this.seat = seat;
      Vec3 side = side(startYaw).multiply(0.12);
      this.startLeft = start.add(side);
      this.startRight = start.subtract(side);
      this.hip.key(0.0, start.add(new Vec3(0.0, 0.703125, 0.0)));
      this.turn.key(0.0, startYaw);
      this.bend.key(0.0, 0.0, 0.0);
      this.size.key(0.0, 1.0);
      double facing = near(yawOf(way.out().multiply(-1.0)), startYaw);
      this.look.key(0.0, startYaw, 0.05);
      switch (way.kind()) {
         case DOOR:
            this.door(way, start, facing);
            break;
         case CLIMB:
            this.climb(way, start, facing);
            break;
         case HATCH:
            this.hatch(way, start, facing);
            break;
         case REAR:
            this.rear(way, start, facing);
            break;
         case SADDLE:
            this.saddle(way, start);
      }
      this.rate = Math.max(1.15, Math.min(1.5, this.seconds / switch (way.kind()) {
         case DOOR -> way.floor() - start.y() > 0.5 ? 2.1 : 1.75;
         case CLIMB -> 2.6;
         case HATCH -> 3.0;
         case REAR -> 2.4;
         case SADDLE -> 1.15;
      }));
   }

   public BoardingPath(BoardingPath.Seat from, BoardingPath.Seat to) {
      this.seat = to;
      this.startLeft = from.left();
      this.startRight = from.right();
      double d = to.hip().subtract(from.hip()).length();
      double t = Math.max(0.5, Math.min(0.95, 0.38 + 0.38 * d));
      this.seconds = t;
      this.settle = t * 0.66;
      double yaw = near(to.yaw(), from.yaw());
      Vec3 mid = from.hip().lerp(to.hip(), 0.5).add(new Vec3(0.0, 0.13, 0.0));
      this.hip.key(0.0, from.hip());
      this.hip.key(t * 0.4, mid);
      this.hip.key(t * 0.72, to.hip().add(new Vec3(0.0, 0.02, 0.0)));
      this.hip.key(t, to.hip());
      this.turn.key(0.0, from.yaw());
      this.turn.key(this.settle, yaw);
      this.bend.key(0.0, -from.recline(), 0.0);
      this.bend.key(t * 0.38, 0.62, 0.0);
      this.bend.key(t * 0.8, 0.05, 0.0);
      this.bend.key(t, -to.recline(), 0.0);
      this.look.key(0.0, from.yaw(), 0.1);
      this.look.key(t * 0.4, yawTo(from.hip(), to.hip(), yaw), 0.4);
      this.look.key(t * 0.8, yaw, 0.1);
      this.look.key(t, yaw, 0.0);
      this.size.key(0.0, to.scale());
      boolean leftFirst = side(from.yaw()).dot(to.hip().subtract(from.hip())) > 0.0;
      (leftFirst ? this.left : this.right).add(new BoardingPath.Move(t * 0.08, t * 0.48, leftFirst ? to.left() : to.right(), 0.16));
      (leftFirst ? this.right : this.left).add(new BoardingPath.Move(t * 0.42, t * 0.84, leftFirst ? to.right() : to.left(), 0.16));
      Vec3 hold = mid.add(new Vec3(0.0, 0.32, 0.0)).add(ahead(yaw).multiply(0.38));
      (leftFirst ? this.leftHand : this.rightHand).add(new BoardingPath.Move(0.0, t * 0.3, hold, 0.0));
   }

   public double seconds() {
      return this.seconds / this.rate;
   }

   public boolean standing() {
      return this.seat.standing();
   }

   public List<BoardingPath.Contact> contacts() {
      ArrayList<BoardingPath.Contact> result = new ArrayList<>();

      for (List<BoardingPath.Move> foot : List.of(this.left, this.right)) {
         for (BoardingPath.Move m : foot) {
            result.add(new BoardingPath.Contact(m.t1() / this.rate, m.to(), Math.abs(m.to().y() - this.startLeft.y()) < 0.08, false));
         }
      }

      if (!this.seat.standing()) {
         result.add(new BoardingPath.Contact((this.settle + (this.seconds - this.settle) * 0.6) / this.rate, this.seat.hip(), false, true));
      }

      result.sort(Comparator.comparingDouble(BoardingPath.Contact::t));
      return result;
   }

   private void door(BoardingPath.Way w, Vec3 start, double inward) {
      double g = start.y();
      double high = w.floor() - g;
      double s = Math.signum(w.out().dot(Vec3.X));
      double ahead = near(0.0, inward);
      double yaw = ahead + (near(inward, ahead) - ahead) * 0.42;
      boolean step = high > 0.5;
      double t0 = this.approach(w, start, step ? 0.4 : 0.34, yaw);
      double t = step ? (high > 0.95 ? 1.95 : 1.65) : 1.2;
      double far = this.reach(w) - 0.75;
      if (far > 0.0) {
         t += Math.min(1.0, far * 0.42);
      }

      boolean innerRight = s > 0.0;
      Vec3 in = this.seat.hip();
      double e = w.point(0.0, 0.0, 0.0).dot(w.along());
      if (!(Math.abs(in.dot(w.along()) - e) > 1.0) && !(far > 0.35)) {
         double passA = (in.dot(w.along()) - e) * 0.5;
         double passY = Math.max(in.y() + 0.13, w.floor() + 0.52);
         double duck = duck(passY, w.top());
         Vec3 through = w.point(-0.16, passA, passY);
         Vec3 on = w.point(0.05, 0.0, g + high * 0.5);
         double up = step ? 0.24 : 0.0;
         this.hip.key(t0 + t * 0.1, w.point(0.3, 0.0, g + 0.685 - 0.02));
         if (step) {
            this.hip.key(t0 + t * 0.2, w.point(0.29, 0.0, g + 0.685 + 0.05));
            this.hip.key(t0 + t * 0.42, w.point(0.2, passA * 0.3, on.y() + 0.685 - 0.05));
         } else {
            this.hip.key(t0 + t * 0.32, w.point(0.16, passA * 0.3, g + (passY - g) * 0.35 + 0.44525000000000003 - 0.03));
         }

         this.hip.key(t0 + t * (step ? 0.66 : 0.56), through);
         double last = step ? 0.88 : 0.84;
         if (far > 0.0) {
            this.hip.key(t0 + t * (step ? 0.78 : 0.71), this.inside(w, in, passY));
         }

         this.hip.key(t0 + t * last, in.add(new Vec3(0.0, 0.025, 0.0)));
         this.hip.key(t0 + t, in);
         this.settle = t0 + t * (last - 0.02);
         this.turn.key(t0 + t * 0.45, yaw);
         this.turn.key(this.settle, near(this.seat.yaw(), yaw));
         this.bend.key(t0, 0.05, 0.0);
         this.bend.key(t0 + t * 0.26, 0.24, 0.0);
         this.bend.key(t0 + t * (step ? 0.6 : 0.54), duck, -s * 0.16);
         this.bend.key(this.settle, 0.12, 0.0);
         this.bend.key(t0 + t, -this.seat.recline(), 0.0);
         this.look.key(t0 + t * 0.12, near(inward, yaw) * 0.6 + yaw * 0.4, 0.3);
         this.look.key(t0 + t * 0.5, yaw, 0.42);
         this.look.key(this.settle, near(this.seat.yaw(), yaw), 0.14);
         this.look.key(t0 + t, near(this.seat.yaw(), yaw), 0.0);
         List<BoardingPath.Move> inner = innerRight ? this.right : this.left;
         List<BoardingPath.Move> outer = innerRight ? this.left : this.right;
         double sill = w.floor() + 0.14;
         if (step) {
            this.over(outer, t0 + t * 0.1, t0 + t * 0.27, on.add(w.along().multiply(0.02)), on.y() + 0.08);
            this.over(inner, t0 + t * 0.36, t0 + t * 0.6, innerRight ? this.seat.right() : this.seat.left(), sill);
            this.over(outer, t0 + t * 0.66, t0 + t * 0.9, innerRight ? this.seat.left() : this.seat.right(), sill);
         } else {
            this.over(inner, t0 + t * 0.12, t0 + t * 0.46, innerRight ? this.seat.right() : this.seat.left(), sill);
            this.over(outer, t0 + t * 0.6, t0 + t * 0.92, innerRight ? this.seat.left() : this.seat.right(), sill);
         }

         List<BoardingPath.Move> innerHand = innerRight ? this.rightHand : this.leftHand;
         List<BoardingPath.Move> outerHand = innerRight ? this.leftHand : this.rightHand;
         double rail = Math.min(w.top() - 0.12, step ? w.floor() + 0.98 : g + 1.38);
         Vec3 dash = in.add(ahead(near(this.seat.yaw(), yaw)).multiply(0.42)).add(new Vec3(0.0, 0.4, 0.0));
         outerHand.add(new BoardingPath.Move(t0 * 0.4, t0 + t * 0.14, w.point(0.02, 0.42, rail), 0.04));
         if (step) {
            innerHand.add(new BoardingPath.Move(t0 + t * 0.02, t0 + t * 0.18, w.point(0.03, -0.36, Math.min(w.top() - 0.2, w.floor() + 0.72)), 0.04));
         }

         innerHand.add(new BoardingPath.Move(t0 + t * (step ? 0.44 : 0.28), t0 + t * (step ? 0.6 : 0.48), dash, 0.05));
         this.seconds = t0 + t;
         this.size.key(t0 + t * 0.55, 1.0);
         this.size.key(this.settle, this.seat.scale());
      } else {
         this.aisle(w, start, inward, t0, step);
      }
   }

   private void aisle(BoardingPath.Way w, Vec3 start, double inward, double t0, boolean step) {
      double g = start.y();
      double pass = w.floor() + Math.min(0.62, Math.max(0.34, w.top() - w.floor() - 0.62));
      double duck = duck(pass, w.top());
      double t = t0;
      Vec3 on = w.point(0.05, 0.0, g + (w.floor() - g) * 0.5);
      if (step) {
         this.over(this.right, t0 + 0.02, t0 + 0.34, on.subtract(side(inward).multiply(0.12)), on.y() + 0.06);
         this.hip.key(t0 + 0.1, w.point(0.32, 0.0, g + 0.685));
         this.hip.key(t0 + 0.44, w.point(0.22, 0.0, on.y() + 0.685 - 0.03));
         t = t0 + 0.36;
      } else {
         this.hip.key(t0 + 0.1, w.point(0.3, 0.0, g + 0.685 - 0.02));
      }

      Vec3 stand = w.point(-0.42, 0.0, pass);
      this.hip.key(t + 0.5, w.point(-0.02, 0.0, pass));
      this.hip.key(t + 0.9, stand);
      this.hold(w, t0 * 0.5, t + 0.56, Math.min(w.top() - 0.12, w.floor() + 0.98), 0.36);
      this.bend.key(t, 0.2, 0.0);
      this.bend.key(t + 0.46, duck, 0.0);
      this.bend.key(t + 0.9, Math.max(0.45, duck * 0.8), 0.0);
      this.over(this.left, t - 0.02, t + 0.5, w.point(-0.2, 0.0, w.floor()).add(side(inward).multiply(0.12)), w.floor() + 0.06);
      this.over(this.right, t + 0.44, t + 0.88, w.point(-0.42, 0.0, w.floor()).subtract(side(inward).multiply(0.12)), w.floor() + 0.06);
      this.turn.key(t + 0.55, inward);
      this.look.key(t + 0.2, inward, 0.4);
      this.look.key(t + 0.7, inward, 0.25);
      this.sit(t + 0.9, stand, inward, this.seat.hip(), w.floor(), w.top());
   }

   private void climb(BoardingPath.Way w, Vec3 start, double inward) {
      double g = start.y();
      double t0 = this.approach(w, start, 0.36, inward);
      double t = this.ladder(w, g, w.top(), t0, inward);
      Vec3 in = this.seat.hip();
      this.hold(w, t0, t + 0.62, w.top() + 0.03, 0.26);
      this.hip.key(t + 0.26, w.point(0.1, 0.0, w.top() + 0.34));
      this.hip.key(t + 0.55, w.point(-0.24, 0.0, w.top() + 0.36));
      Vec3 stand = new Vec3(w.point(-0.52, 0.0, 0.0).x(), w.floor() + 0.62, w.point(-0.52, 0.0, 0.0).z());
      this.hip.key(t + 0.9, stand);
      this.bend.key(t, 0.3, 0.0);
      this.bend.key(t + 0.3, 0.95, 0.0);
      this.bend.key(t + 0.6, 0.8, 0.0);
      this.bend.key(t + 0.95, 0.35, 0.0);
      this.look.key(t + 0.2, inward, 0.75);
      this.look.key(t + 0.7, inward, 0.55);
      this.over(this.right, t + 0.1, t + 0.55, stand.add(side(inward).multiply(-0.12)).subtract(new Vec3(0.0, 0.62, 0.0)), w.top() + 0.1);
      this.over(this.left, t + 0.46, t + 0.88, stand.add(side(inward).multiply(0.12)).subtract(new Vec3(0.0, 0.62, 0.0)), w.top() + 0.1);
      this.turn.key(t + 0.62, inward);
      this.sit(t + 0.9, stand, inward, in, w.floor(), Double.POSITIVE_INFINITY);
   }

   private void hatch(BoardingPath.Way w, Vec3 start, double inward) {
      double g = start.y();
      double roof = w.hatch().y();
      double yaw = inward;
      double t;
      Vec3 at;
      if (g > w.top() - 0.45) {
         t = 0.0;
         at = start;
         this.hip.key(0.01, start.add(new Vec3(0.0, 0.693125, 0.0)));
      } else {
         double t0 = this.approach(w, start, 0.38, inward);
         t = this.ladder(w, g, w.top(), t0, inward);
         this.hold(w, t0, t + 0.5, w.top() + 0.02, 0.27);
         at = w.point(-0.42, 0.0, w.top());
         this.hip.key(t + 0.24, w.point(0.06, 0.0, w.top() + 0.3));
         this.hip.key(t + 0.62, at.add(new Vec3(0.0, 0.58, 0.0)));
         this.bend.key(t, 0.35, 0.0);
         this.bend.key(t + 0.26, 1.05, 0.0);
         this.bend.key(t + 0.62, 0.7, 0.0);
         this.look.key(t + 0.25, inward, 0.55);
         this.over(this.right, t + 0.06, t + 0.36, at.add(side(inward).multiply(-0.12)), w.top() + 0.1);
         this.over(this.left, t + 0.36, t + 0.64, at.add(side(inward).multiply(0.12)), w.top() + 0.1);
         t += 0.62;
      }

      Vec3 hole = w.hatch();
      Vec3 to = new Vec3(hole.x() - at.x(), 0.0, hole.z() - at.z());
      double d = to.length();
      double stop = w.rim() + 0.16;
      if (d > stop + 0.12) {
         yaw = near(yawOf(to), inward);
         Vec3 rim = new Vec3(hole.x(), roof, hole.z()).subtract(to.multiply(stop / d));
         double pace = Math.min(1.15, 0.3 + (d - stop) * 0.42);
         this.gait(t, t + pace, at, rim, yaw, 0.62);
         this.turn.key(t + pace * 0.5, yaw);
         this.bend.key(t + pace * 0.4, 0.55, 0.0);
         this.bend.key(t + pace, 0.6, 0.0);
         this.look.key(t + pace * 0.7, yaw, 0.7);
         t += pace;
         at = rim;
      }

      Vec3 down = new Vec3(hole.x(), roof, hole.z());
      Vec3 across = side(yaw).multiply(w.rim() + 0.06);
      double seatYaw = near(this.seat.yaw(), yaw);
      this.hip.key(t + 0.34, down.add(new Vec3(0.0, 0.46, 0.0)).lerp(at.add(new Vec3(0.0, 0.56, 0.0)), 0.35));
      this.hip.key(t + 0.62, down.add(new Vec3(0.0, 0.04, 0.0)));
      double sink = Math.max(0.0, this.seat.hip().subtract(down).length() - 0.8) * 0.34;
      this.hip.key(t + 1.02 + sink, this.seat.hip().add(new Vec3(0.0, 0.03, 0.0)));
      this.hip.key(t + 1.25 + sink, this.seat.hip());
      this.over(this.right, t + 0.06, t + 0.36, down.add(side(yaw).multiply(-0.09)).add(new Vec3(0.0, -0.45, 0.0)), roof + 0.1);
      this.over(this.left, t + 0.3, t + 0.6, down.add(side(yaw).multiply(0.09)).add(new Vec3(0.0, -0.55, 0.0)), roof + 0.1);
      this.over(this.right, t + 0.62, t + 0.98 + sink, this.seat.right(), 0.0);
      this.over(this.left, t + 0.64, t + 1.0 + sink, this.seat.left(), 0.0);
      this.leftHand.add(new BoardingPath.Move(t + 0.22, t + 0.42, down.add(across).add(new Vec3(0.0, 0.03, 0.0)), 0.05));
      this.rightHand.add(new BoardingPath.Move(t + 0.18, t + 0.38, down.subtract(across).add(new Vec3(0.0, 0.03, 0.0)), 0.05));
      this.bend.key(t + 0.34, 0.55, 0.0);
      this.bend.key(t + 0.62, 0.12, 0.0);
      this.bend.key(t + 1.0 + sink, 0.05, 0.0);
      this.bend.key(t + 1.25 + sink, -this.seat.recline(), 0.0);
      this.look.key(t + 0.34, yaw, 0.8);
      this.look.key(t + 0.7, yaw, 0.3);
      this.look.key(t + 1.0 + sink, seatYaw, 0.08);
      this.look.key(t + 1.25 + sink, seatYaw, 0.0);
      this.settle = t + 0.98 + sink;
      this.turn.key(t + 0.5, yaw);
      this.turn.key(this.settle, seatYaw);
      this.size.key(t + 0.4, 1.0);
      this.size.key(this.settle, this.seat.scale());
      this.seconds = t + 1.25 + sink;
   }

   private void rear(BoardingPath.Way w, Vec3 start, double inward) {
      double g = start.y();
      double high = w.floor() - g;
      double t0 = this.approach(w, start, 0.42, inward);
      double pass = w.floor() + Math.min(0.62, Math.max(0.34, w.top() - w.floor() - 0.62));
      boolean step = high > 0.62;
      double t = t0;
      if (step) {
         Vec3 on = w.point(0.04, 0.0, g + high * 0.5);
         this.over(this.right, t0 + 0.02, t0 + 0.34, on.subtract(side(inward).multiply(0.12)), on.y() + 0.06);
         this.hip.key(t0 + 0.12, w.point(0.36, 0.0, g + 0.685));
         this.hip.key(t0 + 0.46, w.point(0.24, 0.0, on.y() + 0.685 - 0.03));
         t = t0 + 0.36;
      }

      double duck = duck(pass, w.top());
      this.hip.key(t + 0.1, w.point(0.3, 0.0, step ? g + high * 0.5 + 0.685 - 0.12 : g + 0.685 - 0.03));
      this.hip.key(t + 0.48, w.point(-0.02, 0.0, pass));
      Vec3 stand = w.point(-0.5, 0.0, pass);
      this.hip.key(t + 0.8, stand);
      this.hold(w, t0 * 0.5, t + 0.55, Math.min(w.top() - 0.15, g + 1.35), 0.42);
      this.bend.key(t, 0.2, 0.0);
      this.bend.key(t + 0.42, duck, 0.0);
      this.bend.key(t + 0.8, Math.max(0.45, duck * 0.8), 0.0);
      this.over(this.left, t - 0.02, t + 0.48, w.point(-0.24, 0.0, w.floor()).add(side(inward).multiply(0.12)), w.floor() + 0.06);
      this.over(this.right, t + 0.4, t + 0.8, w.point(-0.5, 0.0, w.floor()).subtract(side(inward).multiply(0.12)), w.floor() + 0.06);
      this.turn.key(t + 0.6, inward);
      this.look.key(t + 0.2, inward, 0.45);
      this.look.key(t + 0.7, inward, 0.25);
      this.sit(t + 0.8, stand, inward, this.seat.hip(), w.floor(), w.top());
   }

   private void saddle(BoardingPath.Way w, Vec3 start) {
      double s = Math.signum(w.out().dot(Vec3.X));
      double yaw = near(this.seat.yaw(), this.turn.last(0));
      double t0 = this.approach(w, start, 0.3, yaw);
      double t = 1.05;
      boolean far = s > 0.0;
      Vec3 in = this.seat.hip();
      this.hip.key(t0 + t * 0.14, w.point(0.26, 0.0, start.y() + 0.685));
      this.hip.key(t0 + t * 0.52, in.add(w.out().multiply(0.12)).add(new Vec3(0.0, 0.1, 0.0)));
      this.hip.key(t0 + t * 0.78, in.add(new Vec3(0.0, 0.02, 0.0)));
      this.hip.key(t0 + t, in);
      this.over(far ? this.right : this.left, t0 + t * 0.12, t0 + t * 0.62, far ? this.seat.right() : this.seat.left(), in.y() + 0.16);
      this.over(far ? this.left : this.right, t0 + t * 0.7, t0 + t * 0.95, far ? this.seat.left() : this.seat.right(), 0.0);
      Vec3 bars = in.add(ahead(yaw).multiply(0.62)).add(new Vec3(0.0, 0.34, 0.0));
      this.leftHand.add(new BoardingPath.Move(t0 * 0.3, t0 + t * 0.22, bars.add(side(yaw).multiply(0.26)), 0.03));
      this.rightHand.add(new BoardingPath.Move(t0 + t * 0.05, t0 + t * 0.34, bars.subtract(side(yaw).multiply(0.26)), 0.03));
      this.bend.key(t0 + t * 0.1, 0.12, 0.0);
      this.bend.key(t0 + t * 0.42, 0.48, 0.0);
      this.bend.key(t0 + t * 0.8, 0.12, 0.0);
      this.bend.key(t0 + t, -this.seat.recline(), 0.0);
      this.settle = t0 + t * 0.7;
      this.turn.key(this.settle, yaw);
      this.look.key(t0 + t * 0.3, yaw, 0.55);
      this.look.key(this.settle, yaw, 0.15);
      this.look.key(t0 + t, yaw, 0.0);
      this.seconds = t0 + t;
      this.size.key(this.settle, this.seat.scale());
   }

   private double approach(BoardingPath.Way w, Vec3 start, double away, double yaw) {
      Vec3 to = w.point(away, 0.0, start.y());
      double d = to.subtract(start).length();
      double t = d < 0.12 ? 0.0 : Math.min(0.85, 0.14 + d * 0.42);
      if (t > 0.0) {
         this.gait(0.0, t, start, to, yaw, 0.685);
      }

      this.turn.key(Math.max(0.16, t), yaw);
      return t;
   }

   private double ladder(BoardingPath.Way w, double g, double top, double t, double yaw) {
      int n = (int)Math.max(0.0, Math.ceil((top - g - 0.8) / 0.55));
      double rise = n == 0 ? 0.0 : (top - 0.62 - g) / n;
      this.bend.key(t, 0.1, 0.0);
      this.look.key(t + 0.1, yaw, 0.1);

      for (int i = 1; i <= n; i++) {
         boolean r = i % 2 == 1;
         double y = g + rise * i;
         Vec3 on = w.point(0.07, 0.0, y).add(side(yaw).multiply(r ? -0.12 : 0.12));
         this.over(r ? this.right : this.left, t - 0.02, t + 0.33, on, y + 0.05);
         this.hip.key(t + 0.1, w.point(0.33, 0.0, y - rise + 0.685));
         this.hip.key(t + 0.34, w.point(0.27, 0.0, y + 0.685 - 0.05));
         this.bend.key(t + 0.3, 0.18, 0.0);
         t += 0.34;
      }

      return t;
   }

   private void hold(BoardingPath.Way w, double t, double until, double y, double apart) {
      boolean leftAlong = side(yawOf(w.out().multiply(-1.0))).dot(w.along()) > 0.0;
      this.leftHand.add(new BoardingPath.Move(Math.max(0.0, t - 0.12), t + 0.14, w.point(0.0, leftAlong ? apart : -apart, y), 0.05));
      this.rightHand.add(new BoardingPath.Move(Math.max(0.0, t - 0.06), t + 0.2, w.point(0.0, leftAlong ? -apart : apart, y), 0.05));
      this.leftHand.add(new BoardingPath.Move(until, until + 0.25, null, 0.0));
      this.rightHand.add(new BoardingPath.Move(until + 0.05, until + 0.3, null, 0.0));
   }

   private void sit(double t, Vec3 from, double yaw, Vec3 in, double floor, double top) {
      top = Math.max(top, head(this.seat));
      double seatYaw = near(this.seat.yaw(), yaw);
      double height = from.y() - floor;
      Vec3 front = in.add(ahead(seatYaw).multiply(this.seat.standing() ? 0.0 : 0.22));
      Vec3 place = new Vec3(front.x(), from.y(), front.z());
      double d = new Vec3(place.x() - from.x(), 0.0, place.z() - from.z()).length();
      Vec3 base = new Vec3(from.x(), floor, from.z());
      if (d > 0.35) {
         double pace = 0.16 + d * 0.4;
         double go = near(yawOf(place.subtract(from)), yaw);
         this.gait(t, t + pace, base, new Vec3(place.x(), floor, place.z()), go, height);
         this.turn.key(t + Math.min(pace * 0.4, 0.3), go);
         double low = Math.max(0.42, duck(from.y(), top));
         this.bend.key(t + Math.min(pace * 0.6, 0.3), low, 0.0);
         if (pace > 0.6) {
            this.bend.key(t + pace * 0.95, low, 0.0);
         }

         this.look.key(t + pace * 0.6, go, 0.3);
         t += pace;
         seatYaw = near(this.seat.yaw(), go);
      }

      double down = (this.seat.standing() ? 0.35 : 0.62) + Math.max(0.0, Math.abs(in.y() - from.y()) - 0.35) * 0.45;
      this.hip.key(t + down * 0.62, in.add(new Vec3(0.0, 0.03, 0.0)));
      this.hip.key(t + down, in);
      this.over(this.left, t + down * 0.1, t + down * 0.62, this.seat.left(), 0.0);
      this.over(this.right, t + down * 0.3, t + down * 0.85, this.seat.right(), 0.0);
      this.settle = t + down * 0.55;
      this.turn.key(this.settle, seatYaw);
      this.bend.key(t + down * 0.35, this.seat.standing() ? 0.1 : Math.max(0.45, duck(from.y() + (in.y() - from.y()) * 0.5, top)), 0.0);
      this.bend.key(t + down, -this.seat.recline(), 0.0);
      this.look.key(this.settle, seatYaw, 0.12);
      this.look.key(t + down, seatYaw, 0.0);
      this.seconds = t + down;
      this.size.key(t, 1.0);
      this.size.key(this.settle, this.seat.scale());
   }

   private void gait(double t0, double t1, Vec3 from, Vec3 to, double yaw, double height) {
      Vec3 d = to.subtract(from);
      int n = (int)Math.max(1L, Math.round(d.length() / 0.5));
      double beat = (t1 - t0) / (n + 1);
      boolean r = side(yaw).dot(d) <= 0.0;

      for (int i = 0; i <= n; i++) {
         double p = Math.min(1.0, (i + 1.0) / n);
         Vec3 at = from.lerp(to, p).add(side(yaw).multiply(r ? -0.12 : 0.12));
         (r ? this.right : this.left).add(new BoardingPath.Move(t0 + beat * i, t0 + beat * (i + 0.95), at, 0.09));
         r = !r;
      }

      for (int i = 1; i < n; i++) {
         double p = (double)i / n;
         this.hip.key(t0 + (t1 - t0) * p, from.lerp(to, p).add(new Vec3(0.0, height + (i % 2 == 0 ? -0.015 : 0.01), 0.0)));
      }

      this.hip.key(t1, to.add(new Vec3(0.0, height, 0.0)));
   }

   private void over(List<BoardingPath.Move> foot, double t0, double t1, Vec3 to, double clear) {
      Vec3 from = foot.isEmpty() ? (foot == this.left ? this.startLeft : this.startRight) : foot.get(foot.size() - 1).to();
      foot.add(new BoardingPath.Move(t0, t1, to, Math.max(0.07, clear - (from.y() + to.y()) / 2.0)));
   }

   private double reach(BoardingPath.Way w) {
      return w.wall() - this.seat.hip().dot(w.out());
   }

   private Vec3 inside(BoardingPath.Way w, Vec3 in, double y) {
      Vec3 a = w.along();
      double e = w.at() + (in.dot(a) - w.at()) * 0.85;
      return w.out()
         .multiply(in.dot(w.out()) + 0.12 * Math.signum(w.wall() - in.dot(w.out())))
         .add(a.multiply(e))
         .add(new Vec3(0.0, Math.max(in.y() + 0.1, y - 0.04), 0.0));
   }

   static double head(BoardingPath.Seat seat) {
      return seat.hip().y() + seat.scale() * (0.703125 * Math.cos(seat.recline()) + 0.5);
   }

   private static double duck(double y, double top) {
      double room = (top - 0.06 - 0.5 - y) / 0.703125;
      return Math.max(0.22, Math.min(1.25, Math.acos(Math.max(-1.0, Math.min(1.0, room)))));
   }

   public BoardingPath.Frame at(double t) {
      t = Math.max(0.0, Math.min(this.seconds, t * this.rate));
      double[] h = this.hip.at(t);
      double yaw = this.turn.at(t)[0];
      double s = Math.max(0.05, this.size.at(t)[0]);
      double[] b = this.bend.at(t);
      Vec3 pelvis = new Vec3(h[0], h[1], h[2]);
      double w = this.settle >= this.seconds ? 0.0 : smooth((t - this.settle) / (this.seconds - this.settle));
      boolean seated = t >= this.settle;
      if (seated) {
         yaw = this.seat.yaw();
      }

      Vec3 origin = seated ? this.seat.origin() : pelvis.subtract(new Vec3(0.0, 0.703125 * s, 0.0));
      Quat torso = body(yaw, b[0], b[1]);
      Vec3 neck = pelvis.add(torso.rotate(new Vec3(0.0, 0.703125 * s, 0.0)));
      double[] l = this.look.at(t);
      return new BoardingPath.Frame(
         origin,
         yaw,
         s,
         pelvis,
         b[0],
         b[1],
         foot(this.left, this.startLeft, t),
         foot(this.right, this.startRight, t),
         hand(this.leftHand, t, neck, torso, yaw, s, 1),
         hand(this.rightHand, t, neck, torso, yaw, s, -1),
         neck.add(new Vec3(0.0, 0.2132500000000001 * s, 0.0)),
         l[0],
         l[1],
         w
      );
   }

   private static Vec3 foot(List<BoardingPath.Move> moves, Vec3 start, double t) {
      Vec3 at = start;

      for (BoardingPath.Move m : moves) {
         if (t <= m.t0()) {
            break;
         }

         at = m.at(at, t);
      }

      return at;
   }

   private static Vec3 hand(List<BoardingPath.Move> moves, double t, Vec3 neck, Quat torso, double yaw, double s, int sign) {
      Vec3 hang = neck.add(torso.rotate(new Vec3(sign * 6.4 * 0.05859375 * s, 0.0, 0.0))).add(ahead(yaw).multiply(0.12 * s)).add(new Vec3(0.0, -0.58 * s, 0.0));
      Vec3 at = hang;

      for (BoardingPath.Move m : moves) {
         if (t <= m.t0()) {
            break;
         }

         at = (m.to() == null ? new BoardingPath.Move(m.t0(), m.t1(), hang, m.arc()) : m).at(at, t);
      }

      return at;
   }

   public static HumveeDriverPose.Pose pose(BoardingPath.Frame f, boolean slim) {
      double shoulder = slim ? 5.5 : 6.0;
      Vec3 hip = model(f, f.hip());
      Quat turn = Quat.axisAngle(Vec3.Z, f.roll()).multiply(Quat.axisAngle(Vec3.X, f.pitch()));
      Vec3 neck = hip.subtract(turn.rotate(new Vec3(0.0, 12.0, 0.0)));
      HumveeDriverPose.Bone leftArm = arm(neck.add(turn.rotate(new Vec3(shoulder, 0.0, 0.0))), model(f, f.leftHand()), true);
      HumveeDriverPose.Bone rightArm = arm(neck.add(turn.rotate(new Vec3(-shoulder, 0.0, 0.0))), model(f, f.rightHand()), false);
      HumveeDriverPose.Bone leftLeg = leg(hip, model(f, f.leftFoot()), 1);
      HumveeDriverPose.Bone rightLeg = leg(hip, model(f, f.rightFoot()), -1);
      return new HumveeDriverPose.Pose(
         new HumveeDriverPose.Grip(f.leftHand(), 0.0),
         new HumveeDriverPose.Grip(f.rightHand(), 0.0),
         leftArm,
         rightArm,
         leftLeg,
         rightLeg,
         -neck.y(),
         neck.z(),
         f.pitch(),
         1.0,
         neck.x(),
         f.roll()
      );
   }

   private static Vec3 model(BoardingPath.Frame f, Vec3 p) {
      return HumveeDriverPose.modelPoint(f.origin().add(new Vec3(0.0, 0.75, 0.0)), f.yaw(), f.origin().add(p.subtract(f.origin()).multiply(1.0 / f.scale())));
   }

   private static HumveeDriverPose.Bone arm(Vec3 shoulder, Vec3 hand, boolean left) {
      return HumveeDriverPose.solve(shoulder, hand, new Vec3(left ? 2.5 : -2.5, 5.0, 3.2), 6.0, 5.0, null);
   }

   private static HumveeDriverPose.Bone leg(Vec3 hip, Vec3 foot, int side) {
      return HumveeDriverPose.solve(hip.add(new Vec3(side * 2.1, 0.0, 0.0)), foot, new Vec3(side * 0.35, -0.15, -1.0), 6.0, 6.0, null);
   }

   public static HumveeDriverPose.Pose mix(HumveeDriverPose.Pose a, HumveeDriverPose.Pose b, double w) {
      if (w <= 0.0) {
         return a;
      } else {
         return w >= 1.0
            ? b
            : new HumveeDriverPose.Pose(
               grip(a.leftGrip(), b.leftGrip(), w),
               grip(a.rightGrip(), b.rightGrip(), w),
               bone(a.leftArm(), b.leftArm(), w),
               bone(a.rightArm(), b.rightArm(), w),
               bone(a.leftLeg(), b.leftLeg(), w),
               bone(a.rightLeg(), b.rightLeg(), w),
               mix(a.lift(), b.lift(), w),
               mix(a.torsoZ(), b.torsoZ(), w),
               mix(a.torsoPitch(), b.torsoPitch(), w),
               mix(a.torsoScale(), b.torsoScale(), w),
               mix(a.torsoX(), b.torsoX(), w),
               mix(a.torsoRoll(), b.torsoRoll(), w)
            );
      }
   }

   private static double mix(double a, double b, double w) {
      return a + (b - a) * w;
   }

   private static HumveeDriverPose.Grip grip(HumveeDriverPose.Grip a, HumveeDriverPose.Grip b, double w) {
      return new HumveeDriverPose.Grip(a.point().lerp(b.point(), w), mix(a.release(), b.release(), w));
   }

   private static HumveeDriverPose.Bone bone(HumveeDriverPose.Bone a, HumveeDriverPose.Bone b, double w) {
      Vec3 start = a.start().lerp(b.start(), w);
      Quat upper = a.upper().slerp(b.upper(), w);
      Quat lower = a.lower().slerp(b.lower(), w);
      double u = mix(a.elbow().subtract(a.start()).length(), b.elbow().subtract(b.start()).length(), w);
      double l = mix(a.end().subtract(a.elbow()).length(), b.end().subtract(b.elbow()).length(), w);
      Vec3 elbow = start.add(upper.rotate(new Vec3(0.0, u, 0.0)));
      Vec3 end = elbow.add(lower.rotate(new Vec3(0.0, l, 0.0)));
      return new HumveeDriverPose.Bone(
         start,
         elbow,
         end,
         upper,
         lower,
         elbow.add(lower.rotate(new Vec3(0.0, mix(a.wrist().subtract(a.elbow()).length(), b.wrist().subtract(b.elbow()).length(), w), 0.0))),
         a.hand().slerp(b.hand(), w)
      );
   }

   static double yawOf(Vec3 d) {
      return Math.atan2(-d.x(), d.z());
   }

   private static double yawTo(Vec3 from, Vec3 to, double near) {
      return near(yawOf(to.subtract(from)), near);
   }

   static Vec3 ahead(double yaw) {
      return new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
   }

   static Vec3 side(double yaw) {
      return new Vec3(Math.cos(yaw), 0.0, Math.sin(yaw));
   }

   static double near(double yaw, double from) {
      return from + Math.IEEEremainder(yaw - from, Math.PI * 2);
   }

   private static Quat body(double yaw, double pitch, double roll) {
      return Quat.axisAngle(Vec3.Y, -yaw).multiply(Quat.axisAngle(Vec3.Z, -roll)).multiply(Quat.axisAngle(Vec3.X, pitch));
   }

   static double smooth(double t) {
      t = Math.max(0.0, Math.min(1.0, t));
      return t * t * (3.0 - 2.0 * t);
   }

   public record Contact(double t, Vec3 at, boolean ground, boolean seat) {
   }

   private static final class Curve {
      private final int width;
      private final List<double[]> keys = new ArrayList<>();

      Curve(int width) {
         this.width = width;
      }

      void key(double t, Vec3 v) {
         this.key(t, v.x(), v.y(), v.z());
      }

      void key(double t, double... v) {
         while (!this.keys.isEmpty() && this.keys.size() > 1 && ((double[])this.keys.get(this.keys.size() - 1))[0] >= t - 0.001) {
            this.keys.remove(this.keys.size() - 1);
         }

         if (!this.keys.isEmpty() && this.keys.get(this.keys.size() - 1)[0] >= t - 0.001) {
            t = this.keys.get(this.keys.size() - 1)[0] + 0.002;
         }

         double[] k = new double[this.width + 1];
         k[0] = t;
         System.arraycopy(v, 0, k, 1, this.width);
         this.keys.add(k);
      }

      double last(int i) {
         return this.keys.get(this.keys.size() - 1)[i + 1];
      }

      double[] at(double t) {
         double[] out = new double[this.width];
         int n = this.keys.size();
         if (n == 1 || t <= this.keys.get(0)[0]) {
            System.arraycopy(this.keys.get(0), 1, out, 0, this.width);
            return out;
         } else if (t >= this.keys.get(n - 1)[0]) {
            System.arraycopy(this.keys.get(n - 1), 1, out, 0, this.width);
            return out;
         } else {
            int i = 0;

            while (i < n - 2 && t > ((double[])this.keys.get(i + 1))[0]) {
               i++;
            }

            double[] a = this.keys.get(i);
            double[] b = this.keys.get(i + 1);
            double h = b[0] - a[0];
            double s = (t - a[0]) / h;

            for (int c = 0; c < this.width; c++) {
               double m0 = this.slope(i, c + 1);
               double m1 = this.slope(i + 1, c + 1);
               double s2 = s * s;
               double s3 = s2 * s;
               out[c] = (2.0 * s3 - 3.0 * s2 + 1.0) * a[c + 1] + (s3 - 2.0 * s2 + s) * h * m0 + (-2.0 * s3 + 3.0 * s2) * b[c + 1] + (s3 - s2) * h * m1;
            }

            return out;
         }
      }

      private double slope(int i, int c) {
         int n = this.keys.size();
         if (i != 0 && i != n - 1) {
            double h0 = this.keys.get(i)[0] - this.keys.get(i - 1)[0];
            double h1 = this.keys.get(i + 1)[0] - this.keys.get(i)[0];
            double d0 = (this.keys.get(i)[c] - this.keys.get(i - 1)[c]) / h0;
            double d1 = (this.keys.get(i + 1)[c] - this.keys.get(i)[c]) / h1;
            if (d0 * d1 <= 0.0) {
               return 0.0;
            } else {
               double w0 = 2.0 * h1 + h0;
               double w1 = h1 + 2.0 * h0;
               return (w0 + w1) / (w0 / d0 + w1 / d1);
            }
         } else {
            return 0.0;
         }
      }
   }

   public record Frame(
      Vec3 origin,
      double yaw,
      double scale,
      Vec3 hip,
      double pitch,
      double roll,
      Vec3 leftFoot,
      Vec3 rightFoot,
      Vec3 leftHand,
      Vec3 rightHand,
      Vec3 eye,
      double lookYaw,
      double lookPitch,
      double settle
   ) {
   }

   public static enum Kind {
      DOOR,
      CLIMB,
      HATCH,
      REAR,
      SADDLE;
   }

   private record Move(double t0, double t1, Vec3 to, double arc) {
      Vec3 at(Vec3 from, double t) {
         double s = BoardingPath.smooth((t - this.t0) / Math.max(1.0E-6, this.t1 - this.t0));
         return from.lerp(this.to, s).add(new Vec3(0.0, this.arc * Math.sin(Math.PI * s), 0.0));
      }
   }

   public record Seat(Vec3 origin, double yaw, double scale, Vec3 hip, Vec3 left, Vec3 right, double recline, boolean standing) {
   }

   public record Way(BoardingPath.Kind kind, Vec3 out, double wall, double at, double floor, double top, Vec3 hatch, double rim) {
      public Vec3 along() {
         return new Vec3(Math.abs(this.out.z()), 0.0, Math.abs(this.out.x()));
      }

      Vec3 point(double from, double a, double y) {
         return this.out.multiply(this.wall + from).add(this.along().multiply(this.at + a)).add(new Vec3(0.0, y, 0.0));
      }
   }
}
