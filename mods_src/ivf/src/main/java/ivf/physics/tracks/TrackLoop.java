package ivf.physics.tracks;

import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class TrackLoop {
   private static double turn(TrackLoop.Point a, TrackLoop.Point b, TrackLoop.Point c) {
      return (b.z - a.z) * (c.y - a.y) - (b.y - a.y) * (c.z - a.z);
   }

   private TrackLoop() {
   }

   private static List<TrackLoop.Roller> shifted(List<TrackLoop.Roller> source, int idler, double offset) {
      ArrayList<TrackLoop.Roller> result = new ArrayList<>(source);
      TrackLoop.Roller old = result.get(idler);
      result.set(idler, new TrackLoop.Roller(old.center.add(Vec3.Z.multiply(-offset)), old.radius));
      return result;
   }

   public static TrackLoop.Layout assemble(List<TrackLoop.Roller> source, int idler, double pitch, double padding, double travel) {
      int count = (int)Math.round((new TrackLoop.Path(source, padding, pitch)).perimeter / pitch);
      return assemble(source, idler, pitch, padding, travel, count);
   }

   public static TrackLoop.Layout assemble(List<TrackLoop.Roller> source, int idler, double pitch, double padding, double travel, int count) {
      if (source.size() >= 3 && idler >= 0 && idler < source.size() && !(pitch <= 0.0) && !(padding <= 0.0) && !(travel <= 0.0)) {
         if (count >= 12 && count <= 256) {
            double low = -travel;
            double high = travel;
            TrackLoop.Path a = new TrackLoop.Path(shifted(source, idler, low), padding, pitch);
            TrackLoop.Path b = new TrackLoop.Path(shifted(source, idler, travel), padding, pitch);
            double first = a.walk(count, pitch) - a.perimeter;
            double last = b.walk(count, pitch) - b.perimeter;
            if (first * last > 0.0) {
               throw new IllegalArgumentException("Idler cannot close " + count + " links at pitch " + pitch);
            } else {
               for (int n = 0; n < 42; n++) {
                  double mid = (low + high) * 0.5;
                  TrackLoop.Path p = new TrackLoop.Path(shifted(source, idler, mid), padding, pitch);
                  double value = p.walk(count, pitch) - p.perimeter;
                  if (value * first > 0.0) {
                     low = mid;
                     first = value;
                  } else {
                     high = mid;
                  }
               }

               double offset = (low + high) * 0.5;
               List<TrackLoop.Roller> rollers = shifted(source, idler, offset);
               TrackLoop.Path path = new TrackLoop.Path(rollers, padding, pitch);
               ArrayList<Vec3> pins = new ArrayList<>();
               double s = 0.0;

               for (int nx = 0; nx < count; nx++) {
                  pins.add(path.at(s));
                  s = path.next(s, pitch);
               }

               ArrayList<TrackLoop.Link> links = new ArrayList<>();

               for (int nx = 0; nx < count; nx++) {
                  Vec3 p = pins.get(nx);
                  Vec3 q = pins.get((nx + 1) % count);
                  if (Math.abs(q.subtract(p).length() - pitch) > 1.0E-7) {
                     throw new IllegalArgumentException("Track closure error");
                  }

                  Vec3 tangent = q.subtract(p).normalized();
                  links.add(new TrackLoop.Link(p.lerp(q, 0.5), Quat.axisAngle(Vec3.X, Math.atan2(-tangent.y(), tangent.z())), p, q));
               }

               return new TrackLoop.Layout(rollers, links, pitch, offset);
            }
         } else {
            throw new IllegalArgumentException("Track link count");
         }
      } else {
         throw new IllegalArgumentException("Track assembly");
      }
   }

   public record Layout(List<TrackLoop.Roller> rollers, List<TrackLoop.Link> links, double pitch, double idlerOffset) {
      public Layout(List<TrackLoop.Roller> rollers, List<TrackLoop.Link> links, double pitch, double idlerOffset) {
         rollers = List.copyOf(rollers);
         links = List.copyOf(links);
         this.rollers = rollers;
         this.links = links;
         this.pitch = pitch;
         this.idlerOffset = idlerOffset;
      }
   }

   public record Link(Vec3 center, Quat rotation, Vec3 first, Vec3 second) {
   }

   private static final class Path {
      final List<Vec3> vertices;
      final double[] lengths;
      final double perimeter;

      Path(List<TrackLoop.Roller> rollers, double padding, double pitch) {
         ArrayList<TrackLoop.Point> points = new ArrayList<>();

         for (TrackLoop.Roller r : rollers) {
            for (int i = 0; i < 128; i++) {
               double t = (Math.PI * 2) * i / 128.0;
               points.add(
                  new TrackLoop.Point(
                     r.center.z() + Math.hypot(r.radius + padding, pitch * 0.5) * Math.cos(t),
                     r.center.y() + Math.hypot(r.radius + padding, pitch * 0.5) * Math.sin(t)
                  )
               );
            }
         }

         points.sort(Comparator.comparingDouble(TrackLoop.Point::z).thenComparingDouble(TrackLoop.Point::y));
         ArrayList<TrackLoop.Point> lower = new ArrayList<>();
         ArrayList<TrackLoop.Point> upper = new ArrayList<>();

         for (TrackLoop.Point p : points) {
            while (lower.size() > 1 && TrackLoop.turn(lower.get(lower.size() - 2), lower.get(lower.size() - 1), p) <= 0.0) {
               lower.remove(lower.size() - 1);
            }

            lower.add(p);
         }

         for (int i = points.size() - 1; i >= 0; i--) {
            TrackLoop.Point p = points.get(i);

            while (upper.size() > 1 && TrackLoop.turn(upper.get(upper.size() - 2), upper.get(upper.size() - 1), p) <= 0.0) {
               upper.remove(upper.size() - 1);
            }

            upper.add(p);
         }

         lower.remove(lower.size() - 1);
         upper.remove(upper.size() - 1);
         lower.addAll(upper);
         Collections.reverse(lower);
         this.vertices = lower.stream().map(px -> new Vec3(0.0, px.y, px.z)).toList();
         this.lengths = new double[this.vertices.size() + 1];

         for (int i = 0; i < this.vertices.size(); i++) {
            this.lengths[i + 1] = this.lengths[i] + this.vertices.get(i).subtract(this.vertices.get((i + 1) % this.vertices.size())).length();
         }

         this.perimeter = this.lengths[this.lengths.length - 1];
      }

      Vec3 at(double s) {
         s = (s % this.perimeter + this.perimeter) % this.perimeter;
         int i = Arrays.binarySearch(this.lengths, s);
         if (i < 0) {
            i = -i - 2;
         }

         i = Math.min(this.vertices.size() - 1, i);
         return this.vertices.get(i).lerp(this.vertices.get((i + 1) % this.vertices.size()), (s - this.lengths[i]) / (this.lengths[i + 1] - this.lengths[i]));
      }

      double next(double start, double pitch) {
         Vec3 p = this.at(start);
         double lo = start;
         double hi = start + pitch * 2.0;

         for (int i = 0; i < 40; i++) {
            double mid = (lo + hi) * 0.5;
            if (this.at(mid).subtract(p).length() < pitch) {
               lo = mid;
            } else {
               hi = mid;
            }
         }

         return (lo + hi) * 0.5;
      }

      double walk(int count, double pitch) {
         double s = 0.0;

         for (int i = 0; i < count; i++) {
            s = this.next(s, pitch);
         }

         return s;
      }
   }

   private record Point(double z, double y) {
   }

   public record Roller(Vec3 center, double radius) {
   }
}
