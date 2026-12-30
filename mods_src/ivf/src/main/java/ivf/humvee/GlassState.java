package ivf.humvee;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class GlassState {
   public static final double PLAIN_MM = 20.0;
   public static final double WEAR_REACH = 0.14;
   public static final double WEAR_POINTS = 60.0;
   public static final int LIMIT = 24;
   private final GlassState.Pane[] panes = new GlassState.Pane[32];
   private int version;
   private int out;
   public static final int MAX_BYTES = 5569;

   public int version() {
      return this.version;
   }

   public int outMask() {
      return this.out;
   }

   public boolean whole() {
      for (GlassState.Pane p : this.panes) {
         if (p != null) {
            return false;
         }
      }

      return true;
   }

   public boolean out(int window) {
      return window >= 0 && window < this.panes.length && (this.out & 1 << window) != 0;
   }

   public List<GlassState.Impact> impacts(int window) {
      GlassState.Pane p = this.panes[window];
      return p == null ? List.of() : p.impacts;
   }

   public int version(int window) {
      GlassState.Pane p = this.panes[window];
      return p == null ? 0 : p.version;
   }

   public double spent(int window) {
      GlassState.Pane p = this.panes[window];
      return p == null ? 0.0 : p.spent;
   }

   public static double capacity(GlassWindows.Window w, double glassMm) {
      double area = Math.max(0.02, Math.min(1.2, w.area()));
      return glassMm > 20.0 ? 160.0 + 420.0 * area : (14.0 + 50.0 * area) * (w.side() == 2 ? 3 : 1);
   }

   public static int points(double damage) {
      if (Double.isFinite(damage) && !(damage <= 0.0)) {
         double factor = switch (BulletRules.Tier.of(damage)) {
            case LIGHT -> 1.0;
            case MEDIUM -> 1.5;
            case HEAVY -> 2.4;
            case ANTI_MATERIEL -> 3.0;
         };
         return Math.max(1, (int)Math.round(Math.min(damage, 200.0) * factor));
      } else {
         return 0;
      }
   }

   public double thickness(int window, double u, double v, double glassMm) {
      GlassState.Pane p = this.panes[window];
      if (p == null) {
         return glassMm;
      } else if (p.out) {
         return 0.0;
      } else {
         double worn = 0.0;
         boolean armoured = glassMm > 20.0;

         for (GlassState.Impact i : p.impacts) {
            double d = Math.hypot(i.u() - u, i.v() - v);
            if (i.through() && d < i.radius() + 0.004) {
               return 0.0;
            }

            if (armoured) {
               worn += i.points() / 60.0 * Math.max(0.0, 1.0 - d / 0.14);
            }
         }

         return glassMm * Math.max(0.05, 1.0 - worn);
      }
   }

   public boolean hit(GlassWindows.Window w, double u, double v, int points, boolean through, double calibre, double glassMm) {
      if (points > 0 && !this.out(w.index())) {
         GlassState.Pane p = this.pane(w.index());
         double radius = through ? 0.006 + Math.max(4.0, Math.min(60.0, calibre)) * 0.0011 : 0.01 + Math.max(4.0, Math.min(60.0, calibre)) * 0.0012;
         p.spent += points;
         add(p, new GlassState.Impact((float)u, (float)v, (float)radius, through, points));
         this.changed(p);
         if (p.spent < capacity(w, glassMm)) {
            return false;
         } else {
            this.shatter(w.index());
            return true;
         }
      } else {
         return false;
      }
   }

   public void crack(GlassWindows.Window w, double share, double glassMm) {
      if (!this.out(w.index()) && share > 0.0) {
         GlassState.Pane p = this.pane(w.index());
         double limit = capacity(w, glassMm);
         p.spent = Math.min(limit * 0.95, p.spent + limit * share);
         int n = share > 0.5 ? 3 : (share > 0.25 ? 2 : 1);
         long seed = w.index() * 7919L + this.version * 31L + 17L;

         for (int k = 0; k < n; k++) {
            long var17 = seed * 6364136223846793005L + 1442695040888963407L;
            double a = (var17 >>> 33 & 1023L) / 1023.0 * 2.0 - 1.0;
            seed = var17 * 6364136223846793005L + 1442695040888963407L;
            double b = (seed >>> 33 & 1023L) / 1023.0 * 2.0 - 1.0;
            add(
               p,
               new GlassState.Impact((float)(a * w.halfWidth() * 0.7), (float)(b * w.halfHeight() * 0.6), 0.03F, false, (int)Math.min(255.0, limit * share / n))
            );
         }

         this.changed(p);
      }
   }

   public boolean shatter(int window) {
      if (window >= 0 && window < this.panes.length && !this.out(window)) {
         GlassState.Pane p = this.pane(window);
         p.out = true;
         this.out |= 1 << window;
         this.changed(p);
         return true;
      } else {
         return false;
      }
   }

   public void clear() {
      if (!this.whole()) {
         Arrays.fill(this.panes, null);
         this.out = 0;
         this.version++;
      }
   }

   private GlassState.Pane pane(int i) {
      GlassState.Pane p = this.panes[i];
      if (p == null) {
         this.panes[i] = p = new GlassState.Pane();
      }

      return p;
   }

   private void changed(GlassState.Pane p) {
      p.version = ++this.version;
   }

   private static void add(GlassState.Pane p, GlassState.Impact impact) {
      ArrayList<GlassState.Impact> list = new ArrayList<>(p.impacts);

      for (int k = 0; k < list.size(); k++) {
         GlassState.Impact o = list.get(k);
         if (Math.hypot(o.u() - impact.u(), o.v() - impact.v()) < (o.radius() + impact.radius()) * 0.45) {
            impact = new GlassState.Impact(
               o.u(), o.v(), Math.min(0.05F, Math.max(o.radius(), impact.radius()) + 0.002F), o.through() || impact.through(), o.points() + impact.points()
            );
            list.remove(k);
            break;
         }
      }

      if (list.size() >= 24) {
         int gone = 0;

         for (int kx = 0; kx < list.size(); kx++) {
            if (!list.get(kx).through()) {
               gone = kx;
               break;
            }
         }

         list.remove(gone);
      }

      list.add(impact);
      p.impacts = List.copyOf(list);
   }

   public byte[] write() {
      int size = 1;

      for (GlassState.Pane p : this.panes) {
         if (p != null) {
            size += 6 + p.impacts.size() * 7;
         }
      }

      ByteBuffer b = ByteBuffer.allocate(size);
      int n = 0;

      for (GlassState.Pane px : this.panes) {
         if (px != null) {
            n++;
         }
      }

      b.put((byte)n);

      for (int i = 0; i < this.panes.length; i++) {
         GlassState.Pane pxx = this.panes[i];
         if (pxx != null) {
            b.put((byte)(i | (pxx.out ? 128 : 0)));
            b.putFloat((float)pxx.spent);
            b.put((byte)pxx.impacts.size());

            for (GlassState.Impact m : pxx.impacts) {
               b.putShort((short)Math.round(m.u() * 1024.0F));
               b.putShort((short)Math.round(m.v() * 1024.0F));
               b.put((byte)(Math.round(m.radius() * 1000.0F) | (m.through() ? 128 : 0)));
               b.putShort((short)m.points());
            }
         }
      }

      return b.array();
   }

   public void read(byte[] bytes) {
      GlassState.Pane[] fresh = new GlassState.Pane[32];
      int gone = 0;

      try {
         ByteBuffer b = ByteBuffer.wrap(bytes);
         int n = b.get() & 255;

         for (int k = 0; k < n; k++) {
            int id = b.get() & 255;
            int i = id & 127;
            GlassState.Pane p = new GlassState.Pane();
            p.out = (id & 128) != 0;
            p.spent = Math.max(0.0, Math.min(1000000.0, (double)b.getFloat()));
            int count = b.get() & 255;
            ArrayList<GlassState.Impact> list = new ArrayList<>();

            for (int m = 0; m < count; m++) {
               float u = b.getShort() / 1024.0F;
               float v = b.getShort() / 1024.0F;
               int r = b.get() & 255;
               int points = b.getShort();
               if (m < 24) {
                  list.add(new GlassState.Impact(u, v, (r & 127) / 1000.0F, (r & 128) != 0, points));
               }
            }

            p.impacts = List.copyOf(list);
            if (i < fresh.length) {
               fresh[i] = p;
               if (p.out) {
                  gone |= 1 << i;
               }
            }
         }
      } catch (RuntimeException var17) {
         fresh = new GlassState.Pane[32];
         gone = 0;
      }

      this.version++;

      for (int i = 0; i < this.panes.length; i++) {
         GlassState.Pane p = fresh[i];
         GlassState.Pane old = this.panes[i];
         if (p != null) {
            p.version = old != null && old.out == p.out && old.impacts.equals(p.impacts) ? old.version : this.version;
         }

         this.panes[i] = p;
      }

      this.out = gone;
   }

   public record Impact(float u, float v, float radius, boolean through, int points) {
      public Impact(float u, float v, float radius, boolean through, int points) {
         u = Math.max(-32768, Math.min(32767, Math.round(u * 1024.0F))) / 1024.0F;
         v = Math.max(-32768, Math.min(32767, Math.round(v * 1024.0F))) / 1024.0F;
         radius = Math.max(1, Math.min(120, Math.round(radius * 1000.0F))) / 1000.0F;
         points = Math.max(0, Math.min(255, points));
         this.u = u;
         this.v = v;
         this.radius = radius;
         this.through = through;
         this.points = points;
      }
   }

   private static final class Pane {
      double spent;
      boolean out;
      List<GlassState.Impact> impacts = List.of();
      int version;
   }
}
