package ivf.forge.vehicle;

import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeRig;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.PacketDistributor;

public final class HitMarks {
   public static final int LIMIT = 32;
   public static final int SMALL_LIMIT = 96;
   public static final int BUDGET = 128;
   public static final double SMALL_RADIUS = 0.045;
   public static final int SEND_TICKS = 5;
   public static final int HOLE = 0;
   public static final int SCORCH = 1;
   public static final int DENT = 2;
   public static final int HULL = 0;
   public static final int TURRET = 1;
   public static final int PANEL = 2;
   public static final int BODIES = 16;
   public static final String TAG = "IvfHitMarks";
   public static final double MIN_CALIBRE = 12.0;
   public static final double BULLET_CALIBRE = 20.0;
   public static final double BLAST_MIN = 2000.0;
   public static final double BLAST_REACH = 1.0;
   private final ArrayList<HitMarks.Mark> marks = new ArrayList<>();
   private List<HitMarks.Mark> view = List.of();
   private boolean dirty;
   private long sentAt = -5L;
   private int sends;

   public List<HitMarks.Mark> marks() {
      List<HitMarks.Mark> v = this.view;
      if (v == null) {
         this.view = v = List.copyOf(this.marks);
      }

      return v;
   }

   public boolean isEmpty() {
      return this.marks.isEmpty();
   }

   public int size() {
      return this.marks.size();
   }

   public int smallCount() {
      int n = 0;

      for (HitMarks.Mark m : this.marks) {
         if (small(m)) {
            n++;
         }
      }

      return n;
   }

   public int sends() {
      return this.sends;
   }

   public static boolean small(HitMarks.Mark m) {
      return m.kind() == 2 || m.radius() < 0.045;
   }

   public void replace(List<HitMarks.Mark> list) {
      this.marks.clear();

      for (int i = Math.max(0, list.size() - 128); i < list.size(); i++) {
         this.marks.add(list.get(i));
      }

      this.view = null;
   }

   boolean add(HitMarks.Mark mark) {
      for (int i = 0; i < this.marks.size(); i++) {
         HitMarks.Mark o = this.marks.get(i);
         if (o.body() == mark.body() && o.kind() == mark.kind()) {
            double dx = o.x() - mark.x();
            double dy = o.y() - mark.y();
            double dz = o.z() - mark.z();
            double near = (o.radius() + mark.radius()) * 0.5;
            if (dx * dx + dy * dy + dz * dz < near * near) {
               if (mark.radius() <= o.radius()) {
                  return false;
               }

               this.marks.remove(i);
               break;
            }
         }
      }

      boolean small = small(mark);
      int count = 0;

      for (HitMarks.Mark m : this.marks) {
         if (small(m) == small) {
            count++;
         }
      }

      if (count >= (small ? 96 : 32)) {
         for (int ix = 0; ix < this.marks.size(); ix++) {
            if (small(this.marks.get(ix)) == small) {
               this.marks.remove(ix);
               break;
            }
         }
      }

      this.marks.add(mark);
      this.view = null;
      return true;
   }

   private boolean clearAll() {
      if (this.marks.isEmpty()) {
         return false;
      } else {
         this.marks.clear();
         this.view = null;
         return true;
      }
   }

   public static double hole(double diameterMm) {
      return Math.max(0.05, Math.min(0.2, 0.03 + diameterMm * 0.0012));
   }

   public static double bullet(double diameterMm) {
      return Math.max(0.014, Math.min(0.044, 0.004 + 0.0025 * diameterMm));
   }

   public static double dent(double diameterMm) {
      return Math.min(0.055, bullet(diameterMm) * 1.25);
   }

   public static double scorch(double joules) {
      return Math.max(0.14, Math.min(0.6, 0.18 * Math.cbrt(joules / 10000.0)));
   }

   public static void tracked(Bmp2Entity v, BodyHandle body, Vec3 point, Vec3 normal, int kind, double radius) {
      if (!v.level().isClientSide && !v.isRemoved()) {
         Bmp2Rig rig = v.rig();
         int index = body.equals(rig.hull()) ? 0 : (body.equals(rig.turret()) ? 1 : -1);
         if (index >= 0) {
            mark(v, index, v.assembly().owner().physics().state(body), point, normal, kind, radius);
         }
      }
   }

   public static void wheeled(HumveeEntity v, HumveeDamage.Part part, Vec3 point, Vec3 normal, int kind, double radius) {
      if (!v.level().isClientSide && !v.isRemoved()) {
         VehicleWorld world = VehicleWorld.get(v.level());
         if (part == null) {
            mark(v, 0, world.root(v), point, normal, kind, radius);
         } else if (part.panel()) {
            List<HumveeRig.Door> doors = v.rig().doors();

            for (int k = 0; k < doors.size() && 2 + k < 16; k++) {
               if (doors.get(k).spec().mesh().equals(part.id)) {
                  mark(v, 2 + k, world.physics().state(doors.get(k).body()), point, normal, kind, radius);
                  return;
               }
            }
         }
      }
   }

   private static void mark(Entity v, int body, BodyState pose, Vec3 point, Vec3 normal, int kind, double radius) {
      if (v instanceof HitMarks.Carrier c && pose != null && Double.isFinite(radius) && normal.lengthSquared() > 1.0E-12) {
         if (!(v instanceof Bmp2Entity b && b.displayMode()) && !(v instanceof HumveeEntity h && h.displayMode())) {
            Quat inverse = pose.rotation().conjugate();
            Vec3 local = inverse.rotate(point.subtract(pose.position()));
            Vec3 n = inverse.rotate(normal.normalized());
            if (c.hitMarks()
               .add(
                  new HitMarks.Mark(
                     body,
                     kind,
                     (float)Math.max(0.012, Math.min(0.6, radius)),
                     (float)local.x(),
                     (float)local.y(),
                     (float)local.z(),
                     (float)n.x(),
                     (float)n.y(),
                     (float)n.z()
                  )
               )) {
               changed(v);
            }
         }
      }
   }

   public static void blast(Bmp2Entity v, Vec3 origin, double joules) {
      if (joules >= 2000.0 && !v.level().isClientSide && !v.isRemoved()) {
         BodyState hull = v.assembly().owner().physics().state(v.rig().hull());
         if (hull != null) {
            TrackedBallistics.Hit first = null;

            for (TrackedBallistics.Hit hit : v.assembly().ballistics().cast(origin, hull.centerOfMass())) {
               if (first == null || hit.fraction() < first.fraction()) {
                  first = hit;
               }
            }

            if (first != null
               && !first.startedInside()
               && !first.layer().contains("kit/")
               && (first.module() == TrackedBallistics.Module.STRUCTURE || first.module() == TrackedBallistics.Module.TURRET)) {
               double distance = first.point().subtract(origin).length();
               if (!(distance > 1.0)) {
                  tracked(v, first.body(), first.point(), first.normal(), 1, scorch(joules) * (1.0 - 0.5 * distance / 1.0));
               }
            }
         }
      }
   }

   public static void blast(HumveeEntity v, Vec3 origin, double joules, double reach) {
      if (joules >= 2000.0 && !v.level().isClientSide && !v.isRemoved()) {
         VehicleWorld world = VehicleWorld.get(v.level());
         BodyState root = world.root(v);
         HumveePicker.BallisticHit first = null;

         for (HumveePicker.BallisticHit hit : world.ballistic(v, origin, root.centerOfMass())) {
            if (first == null || hit.fraction() < first.fraction()) {
               first = hit;
            }
         }

         if (first != null
            && (first.part() == null || first.part().panel())
            && !first.kit()
            && !first.internal()
            && first.glassPane() < 0
            && !first.startedInside()) {
            double limit = Math.min(1.0, reach);
            double distance = first.point().subtract(origin).length();
            if (distance <= limit) {
               wheeled(v, first.part(), first.point(), first.normal(), 1, scorch(joules) * (1.0 - 0.5 * distance / 1.0));
            }
         }
      }
   }

   public static void clear(Entity v) {
      if (v instanceof HitMarks.Carrier c && c.hitMarks().clearAll()) {
         changed(v);
      }
   }

   static void changed(Entity v) {
      if (v instanceof HitMarks.Carrier c && !v.level().isClientSide) {
         c.hitMarks().dirty = true;
      }
   }

   public static void flush(Entity v) {
      if (v instanceof HitMarks.Carrier c && !v.level().isClientSide) {
         HitMarks m = c.hitMarks();
         if (m.dirty) {
            long now = v.level().getGameTime();
            if (now - m.sentAt >= 5L || now < m.sentAt) {
               m.dirty = false;
               m.sentAt = now;
               m.sends++;
               WeaponNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> v), new WeaponNetwork.Marks(v.getId(), m.marks()));
            }
         }
      }
   }

   static void track(ServerPlayer player, Entity v) {
      if (v instanceof HitMarks.Carrier c && !c.hitMarks().isEmpty()) {
         WeaponNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new WeaponNetwork.Marks(v.getId(), c.hitMarks().marks()));
      }
   }

   public void save(CompoundTag tag) {
      if (this.marks.isEmpty()) {
         tag.remove("IvfHitMarks");
      } else {
         ListTag list = new ListTag();

         for (HitMarks.Mark m : this.marks) {
            CompoundTag t = new CompoundTag();
            t.putByte("b", (byte)m.body());
            t.putByte("k", (byte)m.kind());
            t.putFloat("r", m.radius());
            t.put("p", floats(m.x(), m.y(), m.z()));
            t.put("n", floats(m.nx(), m.ny(), m.nz()));
            list.add(t);
         }

         tag.put("IvfHitMarks", list);
      }
   }

   public void load(CompoundTag tag) {
      this.marks.clear();
      ListTag list = tag.getList("IvfHitMarks", 10);

      for (int i = 0; i < list.size(); i++) {
         CompoundTag t = list.getCompound(i);
         ListTag p = t.getList("p", 5);
         ListTag n = t.getList("n", 5);
         if (p.size() == 3 && n.size() == 3) {
            try {
               this.marks
                  .add(
                     new HitMarks.Mark(
                        t.getByte("b"),
                        t.getByte("k"),
                        t.getFloat("r"),
                        p.getFloat(0),
                        p.getFloat(1),
                        p.getFloat(2),
                        n.getFloat(0),
                        n.getFloat(1),
                        n.getFloat(2)
                     )
                  );
            } catch (IllegalArgumentException var8) {
            }
         }
      }

      int small = 0;
      int big = 0;

      for (int ix = this.marks.size() - 1; ix >= 0; ix--) {
         if (small(this.marks.get(ix)) ? ++small > 96 : ++big > 32) {
            this.marks.remove(ix);
         }
      }

      this.view = null;
   }

   public static void loaded(Entity v) {
      if (!v.level().isClientSide) {
         changed(v);
      }
   }

   private static ListTag floats(float a, float b, float c) {
      ListTag l = new ListTag();
      l.add(FloatTag.valueOf(a));
      l.add(FloatTag.valueOf(b));
      l.add(FloatTag.valueOf(c));
      return l;
   }

   public static void write(FriendlyByteBuf b, List<HitMarks.Mark> list) {
      b.writeVarInt(list.size());

      for (HitMarks.Mark m : list) {
         b.writeByte(m.body() << 2 | m.kind());
         b.writeShort(Math.round(m.radius() * 16384.0F));
         b.writeShort(Math.round(m.x() * 2048.0F));
         b.writeShort(Math.round(m.y() * 2048.0F));
         b.writeShort(Math.round(m.z() * 2048.0F));
         b.writeByte(Math.round(m.nx() * 127.0F));
         b.writeByte(Math.round(m.ny() * 127.0F));
         b.writeByte(Math.round(m.nz() * 127.0F));
      }
   }

   public static List<HitMarks.Mark> read(FriendlyByteBuf b) {
      int count = b.readVarInt();
      if (count >= 0 && count <= 128) {
         ArrayList<HitMarks.Mark> out = new ArrayList<>(count);

         for (int i = 0; i < count; i++) {
            int bk = b.readUnsignedByte();
            if (bk >= 64 || (bk & 3) > 2) {
               throw new IllegalArgumentException("Hit mark");
            }

            out.add(
               new HitMarks.Mark(
                  bk >> 2,
                  bk & 3,
                  b.readUnsignedShort() / 16384.0F,
                  b.readShort() / 2048.0F,
                  b.readShort() / 2048.0F,
                  b.readShort() / 2048.0F,
                  b.readByte() / 127.0F,
                  b.readByte() / 127.0F,
                  b.readByte() / 127.0F
               )
            );
         }

         return out;
      } else {
         throw new IllegalArgumentException("Hit mark budget");
      }
   }

   public interface Carrier {
      HitMarks hitMarks();

      String hitMarkBody(int var1);
   }

   public record Mark(int body, int kind, float radius, float x, float y, float z, float nx, float ny, float nz) {
      public Mark(int body, int kind, float radius, float x, float y, float z, float nx, float ny, float nz) {
         if (body >= 0 && body < 16 && kind >= 0 && kind <= 2 && radius > 0.0F && radius <= 1.0F && Float.isFinite(x + y + z + nx + ny + nz)) {
            radius = Math.max(1, Math.round(radius * 16384.0F)) / 16384.0F;
            x = at(x) / 2048.0F;
            y = at(y) / 2048.0F;
            z = at(z) / 2048.0F;
            nx = unit(nx) / 127.0F;
            ny = unit(ny) / 127.0F;
            nz = unit(nz) / 127.0F;
            this.body = body;
            this.kind = kind;
            this.radius = radius;
            this.x = x;
            this.y = y;
            this.z = z;
            this.nx = nx;
            this.ny = ny;
            this.nz = nz;
         } else {
            throw new IllegalArgumentException("Hit mark");
         }
      }

      private static int at(float v) {
         return Math.max(-32768, Math.min(32767, Math.round(v * 2048.0F)));
      }

      private static int unit(float v) {
         return Math.max(-127, Math.min(127, Math.round(v * 127.0F)));
      }
   }
}
