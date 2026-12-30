package ivf.aircraft.airfield;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class LandingGrade {
   public static final double SMOOTH_SINK = 0.6;
   public static final double NORMAL_SINK = 1.5;
   public static final double ON_SPEED_LOW = -0.05;
   public static final double ON_SPEED_HIGH = 0.08;
   public static final double FAIR_LOW = -0.1;
   public static final double FAIR_HIGH = 0.15;
   public static final double POOR_LOW = -0.15;
   public static final double POOR_HIGH = 0.25;
   public static final double CENTRE = 2.0;
   public static final double NEAR_CENTRE = 5.0;
   public static final double OFF = 10.0;
   public static final double DEFAULT_AIM = 75.0;
   public static final double ZONE = 3.0;
   public static final LandingGrade.Type SU25 = new LandingGrade.Type() {
      @Override
      public String id() {
         return "su25";
      }

      @Override
      public double sinkLimit() {
         return 3.0;
      }

      @Override
      public double reference(double mass) {
         return 66.66666666666667 * Math.sqrt(Math.max(8000.0, mass) / 13200.0);
      }
   };
   public static final LandingGrade.Type F16 = new LandingGrade.Type() {
      @Override
      public String id() {
         return "f16";
      }

      @Override
      public double sinkLimit() {
         return 3.05;
      }

      @Override
      public double reference(double mass) {
         double extraLb = Math.max(0.0, mass - 8631.0) / 0.45359237;
         return (135.0 + 4.0 * Math.max(0.0, extraLb - 3500.0) / 1000.0) * 0.514444;
      }
   };

   private LandingGrade() {
   }

   public static LandingGrade.Result grade(LandingGrade.Touchdown t) {
      ArrayList<LandingGrade.Remark> remarks = new ArrayList<>();
      LandingGrade.Grade g = LandingGrade.Grade.EXCELLENT;
      double s = Math.max(0.0, t.sink());
      if (s <= 0.6) {
         remarks.add(LandingGrade.Remark.SMOOTH);
      } else if (s <= 1.5) {
         g = LandingGrade.Grade.max(g, LandingGrade.Grade.GOOD);
      } else if (s <= t.sinkLimit()) {
         g = LandingGrade.Grade.max(g, LandingGrade.Grade.FIRM);
         remarks.add(LandingGrade.Remark.FIRM_SINK);
      } else {
         g = LandingGrade.Grade.max(g, LandingGrade.Grade.HARD);
         remarks.add(LandingGrade.Remark.OVER_LIMIT);
      }

      double dv = t.airspeed() / t.reference() - 1.0;
      if (dv >= -0.05 && dv <= 0.08) {
         remarks.add(LandingGrade.Remark.ON_SPEED);
      } else if (dv >= -0.1 && dv <= 0.15) {
         g = LandingGrade.Grade.max(g, LandingGrade.Grade.GOOD);
         remarks.add(dv > 0.0 ? LandingGrade.Remark.FAST : LandingGrade.Remark.SLOW);
      } else if (dv >= -0.15 && dv <= 0.25) {
         g = LandingGrade.Grade.max(g, LandingGrade.Grade.FIRM);
         remarks.add(dv > 0.0 ? LandingGrade.Remark.FAST : LandingGrade.Remark.SLOW);
      } else {
         g = LandingGrade.Grade.max(g, LandingGrade.Grade.HARD);
         remarks.add(dv > 0.0 ? LandingGrade.Remark.VERY_FAST : LandingGrade.Remark.VERY_SLOW);
      }

      LandingGrade.Position p = t.position();
      if (p != null) {
         double d = p.along();
         double a = p.aim();
         if (d < 0.0) {
            g = LandingGrade.Grade.max(g, LandingGrade.Grade.HARD);
            remarks.add(LandingGrade.Remark.SHORT);
         } else if (d < 0.5 * a) {
            g = LandingGrade.Grade.max(g, LandingGrade.Grade.GOOD);
            remarks.add(LandingGrade.Remark.EARLY);
         } else if (d <= 2.0 * a) {
            remarks.add(LandingGrade.Remark.ON_POINT);
         } else if (d <= 3.0 * a) {
            g = LandingGrade.Grade.max(g, LandingGrade.Grade.GOOD);
            remarks.add(LandingGrade.Remark.LONG);
         } else {
            g = LandingGrade.Grade.max(g, LandingGrade.Grade.WAVE_OFF);
            remarks.add(LandingGrade.Remark.PAST_ZONE);
         }

         double y = Math.abs(p.lateral());
         if (Double.isFinite(y)) {
            if (y <= 2.0) {
               remarks.add(LandingGrade.Remark.ON_CENTRE);
            } else if (y <= 5.0) {
               g = LandingGrade.Grade.max(g, LandingGrade.Grade.GOOD);
               remarks.add(LandingGrade.Remark.OFF_CENTRE);
            } else if (y <= 10.0) {
               g = LandingGrade.Grade.max(g, LandingGrade.Grade.FIRM);
               remarks.add(LandingGrade.Remark.OFF_CENTRE);
            } else {
               g = LandingGrade.Grade.max(g, LandingGrade.Grade.HARD);
               remarks.add(LandingGrade.Remark.FAR_OFF_CENTRE);
            }
         }
      }

      if (t.bounced()) {
         g = LandingGrade.Grade.max(g, LandingGrade.Grade.WAVE_OFF);
         remarks.add(LandingGrade.Remark.BOUNCE);
      }

      return new LandingGrade.Result(g, List.copyOf(remarks), t);
   }

   public static List<LandingGrade.Remark> faults(LandingGrade.Result r) {
      Set<LandingGrade.Remark> good = EnumSet.of(
         LandingGrade.Remark.SMOOTH, LandingGrade.Remark.ON_SPEED, LandingGrade.Remark.ON_POINT, LandingGrade.Remark.ON_CENTRE
      );
      return r.remarks().stream().filter(x -> !good.contains(x)).toList();
   }

   public static enum Grade {
      EXCELLENT,
      GOOD,
      FIRM,
      HARD,
      WAVE_OFF;

      public String key() {
         return this.name().toLowerCase(Locale.ROOT);
      }

      static LandingGrade.Grade max(LandingGrade.Grade a, LandingGrade.Grade b) {
         return a.ordinal() >= b.ordinal() ? a : b;
      }
   }

   public record Position(double along, double aim, double lateral) {
   }

   public static enum Remark {
      SMOOTH,
      FIRM_SINK,
      HARD_SINK,
      OVER_LIMIT,
      ON_SPEED,
      FAST,
      SLOW,
      VERY_FAST,
      VERY_SLOW,
      SHORT,
      EARLY,
      ON_POINT,
      LONG,
      PAST_ZONE,
      ON_CENTRE,
      OFF_CENTRE,
      FAR_OFF_CENTRE,
      BOUNCE;

      public String key() {
         return this.name().toLowerCase(Locale.ROOT);
      }
   }

   public record Result(LandingGrade.Grade grade, List<LandingGrade.Remark> remarks, LandingGrade.Touchdown touchdown) {
      public double speedError() {
         return this.touchdown.airspeed() / this.touchdown.reference() - 1.0;
      }
   }

   public record Touchdown(double sink, double sinkLimit, double airspeed, double reference, LandingGrade.Position position, boolean bounced) {
   }

   public interface Type {
      String id();

      double sinkLimit();

      double reference(double var1);
   }
}
