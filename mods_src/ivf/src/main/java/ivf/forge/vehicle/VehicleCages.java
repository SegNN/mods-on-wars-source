package ivf.forge.vehicle;

import ivf.humvee.KitCoverage;
import ivf.humvee.VehicleKit;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "ivf"
)
public final class VehicleCages {
   public static final int MAX = 12;
   public static final String TAG = "IvfCages";
   public static final double REACH = 16.0;
   public static final long TICKET_TICKS = 18000L;
   public static final float MIN_SIZE = 0.25F;
   public static final float MAX_SIZE = 3.5F;
   public static final float MIN_OFFSET = 0.03F;
   public static final float MAX_OFFSET = 0.8F;
   public static final float DEFAULT_OFFSET = 0.12F;
   public static final float SIDE = 0.3F;
   public static final float TOP = 0.9F;
   public static final float FLOOR = 0.05F;
   public static final float REACH_POINT = 12.0F;
   public static final float SANE = 1.2F;
   private List<VehicleCages.Panel> panels = List.of();
   private VehicleCages.Layers layers;
   public static final double MAX_KG = 500.0;
   public static volatile BiFunction<ServerPlayer, Entity, String> gate = null;
   public static volatile BiConsumer<Entity, CompoundTag> listener = null;
   public static volatile BiFunction<ServerPlayer, Integer, String> charge = null;
   private static final Map<UUID, VehicleCages.Ticket> TICKETS = new HashMap<>();
   private static final Map<UUID, Long> LAST_SET = new HashMap<>();

   public List<VehicleCages.Panel> panels() {
      return this.panels;
   }

   public boolean isEmpty() {
      return this.panels.isEmpty();
   }

   public boolean replace(List<VehicleCages.Panel> list) {
      ArrayList<VehicleCages.Panel> kept = new ArrayList<>();

      for (VehicleCages.Panel p : list) {
         if (p != null && kept.size() < 12) {
            kept.add(p);
         }
      }

      List<VehicleCages.Panel> next = List.copyOf(kept);
      if (next.equals(this.panels)) {
         return false;
      } else {
         this.panels = next;
         return true;
      }
   }

   public static VehicleCages.Frame frame(VehicleCages.Panel p) {
      float nx = p.nx();
      float ny = p.ny();
      float nz = p.nz();
      float fx;
      float fy;
      float fz;
      if (Math.abs(ny) < 0.85F) {
         fx = 0.0F;
         fy = 1.0F;
         fz = 0.0F;
      } else {
         fx = 0.0F;
         fy = 0.0F;
         fz = -1.0F;
      }

      float d = fx * nx + fy * ny + fz * nz;
      float ux = fx - nx * d;
      float uy = fy - ny * d;
      float uz = fz - nz * d;
      float ul = (float)Math.sqrt(ux * ux + uy * uy + uz * uz);
      ux /= ul;
      uy /= ul;
      uz /= ul;
      if (p.rot() != 0.0F) {
         double a = -Math.toRadians(p.rot());
         double c = Math.cos(a);
         double s = Math.sin(a);
         float cx = ny * uz - nz * uy;
         float cy = nz * ux - nx * uz;
         float cz = nx * uy - ny * ux;
         ux = (float)(ux * c + cx * s);
         uy = (float)(uy * c + cy * s);
         uz = (float)(uz * c + cz * s);
      }

      float rx = uy * nz - uz * ny;
      float ry = uz * nx - ux * nz;
      float rz = ux * ny - uy * nx;
      float rl = (float)Math.sqrt(rx * rx + ry * ry + rz * rz);
      rx /= rl;
      ry /= rl;
      rz /= rl;
      return new VehicleCages.Frame(
         p.x() + nx * p.offset(), p.y() + ny * p.offset(), p.z() + nz * p.offset(), rx, ry, rz, ux, uy, uz, nx, ny, nz, p.width() / 2.0F, p.height() / 2.0F
      );
   }

   public static float[] extent(VehicleCages.Panel p) {
      VehicleCages.Frame f = frame(p);
      float[] c = new float[3];
      float[] b = new float[]{Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

      for (int i = 0; i < 4; i++) {
         f.corner(i, 0.0F, 0.0F, c, 0);

         for (int k = 0; k < 3; k++) {
            b[k] = Math.min(b[k], c[k]);
            b[k + 3] = Math.max(b[k + 3], c[k]);
         }
      }

      return b;
   }

   public static VehicleCages.Panel fit(VehicleCages.Panel p, float[] bounds) {
      if (bounds == null) {
         return p;
      } else {
         float[] lo = new float[]{bounds[0] - 0.3F, bounds[1] + 0.05F, bounds[2] - 0.3F};
         float[] hi = new float[]{bounds[3] + 0.3F, bounds[4] + 0.9F, bounds[5] + 0.3F};

         for (int round = 0; round < 24; round++) {
            float[] e = extent(p);
            float[] s = new float[3];
            boolean out = false;
            int big = -1;

            for (int k = 0; k < 3; k++) {
               if (e[k + 3] - e[k] > hi[k] - lo[k] + 1.0E-4F) {
                  big = k;
               } else {
                  if (e[k] < lo[k]) {
                     s[k] = lo[k] - e[k];
                  } else if (e[k + 3] > hi[k]) {
                     s[k] = hi[k] - e[k + 3];
                  }

                  out |= s[k] != 0.0F;
               }
            }

            if (big >= 0) {
               VehicleCages.Frame f = frame(p);
               float r = Math.abs(big == 0 ? f.rx() : (big == 1 ? f.ry() : f.rz())) * p.width();
               float u = Math.abs(big == 0 ? f.ux() : (big == 1 ? f.uy() : f.uz())) * p.height();
               p = r >= u ? p.withSize(p.width() * 0.9F, p.height()) : p.withSize(p.width(), p.height() * 0.9F);
            } else {
               if (!out) {
                  return p;
               }

               float sn = s[0] * p.nx() + s[1] * p.ny() + s[2] * p.nz();
               float o = Math.max(0.03F, Math.min(0.8F, p.offset() + sn));
               float rest = sn - (o - p.offset());
               float mx = s[0] - p.nx() * sn + p.nx() * rest;
               float my = s[1] - p.ny() * sn + p.ny() * rest;
               float mz = s[2] - p.nz() * sn + p.nz() * rest;
               p = new VehicleCages.Panel(p.body(), p.kind(), p.x() + mx, p.y() + my, p.z() + mz, p.nx(), p.ny(), p.nz(), p.width(), p.height(), p.rot(), o);
            }
         }

         return p;
      }
   }

   static boolean sane(VehicleCages.Panel p, Entity e) {
      if (e instanceof HumveeEntity && p.body() != 0) {
         return false;
      } else {
         double r = Math.max(e.getBbWidth(), e.getBbHeight()) * 0.75 + 1.2F;
         VehicleCages.Frame f = frame(p);
         float[] c = new float[3];

         for (int i = 0; i < 4; i++) {
            f.corner(i, 0.0F, 0.0F, c, 0);
            if (c[0] * c[0] + c[1] * c[1] + c[2] * c[2] > r * r) {
               return false;
            }
         }

         return true;
      }
   }

   public static double mass(VehicleCages.Panel p) {
      return p.width() * p.height() * p.type().kgPerM2 + 2.0F * (p.width() + p.height()) * 0.8;
   }

   public VehicleCages.Layers layers(Vec3 ring) {
      VehicleCages.Layers l = this.layers;
      List<VehicleCages.Panel> p = this.panels;
      if (l != null && l.of() == p) {
         return l;
      } else {
         ArrayList<KitCoverage.Box> boxes = new ArrayList<>(p.size());
         ArrayList<VehicleKit.Protection> protection = new ArrayList<>(p.size());
         double kg = 0.0;
         Vec3 sum = Vec3.ZERO;
         Vec3 lo = null;
         Vec3 hi = null;

         for (VehicleCages.Panel panel : p) {
            float[] e = extent(panel);
            double t = 0.03;
            Vec3 lo1 = new Vec3(e[0], e[1], e[2]).subtract(new Vec3(Math.abs(panel.nx()) * t, Math.abs(panel.ny()) * t, Math.abs(panel.nz()) * t));
            Vec3 hi1 = new Vec3(e[3], e[4], e[5]).add(new Vec3(Math.abs(panel.nx()) * t, Math.abs(panel.ny()) * t, Math.abs(panel.nz()) * t));
            Vec3 centre = lo1.add(hi1).multiply(0.5);
            Vec3 half = hi1.subtract(lo1).multiply(0.5);
            half = new Vec3(Math.max(0.03, half.x()), Math.max(0.03, half.y()), Math.max(0.03, half.z()));
            boolean turret = panel.body() == 1;
            boxes.add(new KitCoverage.Box(centre, half, turret));
            protection.add(panel.type().protection);
            double m = mass(panel);
            Vec3 at = turret ? centre.add(ring) : centre;
            kg += m;
            sum = sum.add(at.multiply(m));
            Vec3 a = at.subtract(half);
            Vec3 b = at.add(half);
            lo = lo == null ? a : new Vec3(Math.min(lo.x(), a.x()), Math.min(lo.y(), a.y()), Math.min(lo.z(), a.z()));
            hi = hi == null ? b : new Vec3(Math.max(hi.x(), b.x()), Math.max(hi.y(), b.y()), Math.max(hi.z(), b.z()));
         }

         l = new VehicleCages.Layers(
            p,
            List.copyOf(boxes),
            List.copyOf(protection),
            Math.min(500.0, kg),
            kg > 0.0 ? sum.multiply(1.0 / kg) : Vec3.ZERO,
            kg > 0.0 ? hi.subtract(lo) : Vec3.ZERO
         );
         this.layers = l;
         return l;
      }
   }

   static BodyState[] poses(Entity vehicle) {
      if (vehicle instanceof HumveeEntity h) {
         BodyState root = VehicleWorld.get(h.level()).rootIfPresent(h);
         return root == null ? null : new BodyState[]{root, null};
      } else if (vehicle instanceof Bmp2Entity b) {
         PhysicsWorld world = b.assembly().owner().physics();
         return new BodyState[]{world.state(b.rig().hull()), b.rig().turret() == null ? null : world.state(b.rig().turret())};
      } else {
         return null;
      }
   }

   private static int taking(Entity vehicle, Vec3 centre) {
      if (vehicle instanceof VehicleCages.Carrier c && !c.cages().isEmpty() && centre != null) {
         BodyState[] poses = poses(vehicle);
         if (poses != null && poses[0] != null) {
            VehicleCages.Layers layers = c.cages().layers(KitEffects.ring(vehicle));
            Vec3 target = poses[0].centerOfMass();
            int best = -1;
            double score = -1.0;

            for (int i = 0; i < layers.boxes().size(); i++) {
               KitCoverage.Box box = layers.boxes().get(i);
               BodyState frame = box.turret() && poses[1] != null ? poses[1] : poses[0];
               Vec3 local = frame.rotation().conjugate().rotate(centre.subtract(frame.position()));
               Vec3 to = frame.rotation().conjugate().rotate(target.subtract(frame.position()));
               if (box.grow(0.5).contains(local) || box.crosses(local, to)) {
                  double s = 1.0 - layers.of().get(i).type().protection.blastFactor();
                  if (s > score) {
                     score = s;
                     best = i;
                  }
               }
            }

            return best;
         } else {
            return -1;
         }
      } else {
         return -1;
      }
   }

   public static double roll(Entity drone, Entity vehicle) {
      long h = drone.getUUID().getMostSignificantBits()
         ^ drone.getUUID().getLeastSignificantBits() * 31L
         ^ vehicle.getUUID().getLeastSignificantBits() * -7046029254386353131L;
      h ^= h >>> 33;
      h *= -49064778989728563L;
      h ^= h >>> 33;
      h *= -4265267296055464877L;
      h ^= h >>> 33;
      return (h >>> 11) * 1.110223E-16F;
   }

   public static double blastFactor(Entity vehicle, Vec3 centre) {
      int i = taking(vehicle, centre);
      return i < 0 ? 1.0 : ((VehicleCages.Carrier)vehicle).cages().panels().get(i).type().protection.blastFactor();
   }

   public CompoundTag tag() {
      CompoundTag t = new CompoundTag();
      if (this.panels.isEmpty()) {
         return t;
      } else {
         ListTag list = new ListTag();

         for (VehicleCages.Panel p : this.panels) {
            list.add(p.save());
         }

         t.put("Panels", list);
         return t;
      }
   }

   public static List<VehicleCages.Panel> fromTag(CompoundTag t) {
      if (t != null && t.contains("Panels", 9)) {
         ListTag list = t.getList("Panels", 10);
         ArrayList<VehicleCages.Panel> out = new ArrayList<>();

         for (int i = 0; i < list.size() && out.size() < 12; i++) {
            out.add(VehicleCages.Panel.load(list.getCompound(i)));
         }

         return out;
      } else {
         return List.of();
      }
   }

   public void save(CompoundTag vehicle) {
      if (this.panels.isEmpty()) {
         vehicle.remove("IvfCages");
      } else {
         vehicle.put("IvfCages", this.tag());
      }
   }

   public void load(CompoundTag vehicle) {
      this.replace(fromTag(vehicle.getCompound("IvfCages")));
   }

   public static void write(FriendlyByteBuf b, List<VehicleCages.Panel> list) {
      b.writeVarInt(Math.min(12, list.size()));

      for (int i = 0; i < list.size() && i < 12; i++) {
         VehicleCages.Panel p = list.get(i);
         b.writeByte(p.body());
         b.writeByte(p.kind());
         b.writeFloat(p.x());
         b.writeFloat(p.y());
         b.writeFloat(p.z());
         b.writeFloat(p.nx());
         b.writeFloat(p.ny());
         b.writeFloat(p.nz());
         b.writeFloat(p.width());
         b.writeFloat(p.height());
         b.writeFloat(p.rot());
         b.writeFloat(p.offset());
      }
   }

   public static List<VehicleCages.Panel> read(FriendlyByteBuf b) {
      int count = b.readVarInt();
      if (count >= 0 && count <= 12) {
         ArrayList<VehicleCages.Panel> out = new ArrayList<>(count);

         for (int i = 0; i < count; i++) {
            out.add(
               new VehicleCages.Panel(
                  b.readUnsignedByte(),
                  b.readUnsignedByte(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat(),
                  b.readFloat()
               )
            );
         }

         return out;
      } else {
         throw new IllegalArgumentException("Cage panels");
      }
   }

   public static int added(List<VehicleCages.Panel> old, List<VehicleCages.Panel> now) {
      int[] count = new int[VehicleCages.Kind.values().length];

      for (VehicleCages.Panel p : old) {
         count[p.kind()]++;
      }

      int n = 0;

      for (VehicleCages.Panel p : now) {
         if (count[p.kind()] > 0) {
            count[p.kind()]--;
         } else {
            n++;
         }
      }

      return n;
   }

   public static boolean hangable(Entity e) {
      return (e instanceof HumveeEntity h && !h.variant().light() || e instanceof Bmp2Entity) && !e.isRemoved();
   }

   public static boolean kitInHand(Player p) {
      return p.getAbilities().instabuild
         || VehicleRegistry.isCageKit(p.getItemInHand(InteractionHand.MAIN_HAND))
         || VehicleRegistry.isCageKit(p.getItemInHand(InteractionHand.OFF_HAND));
   }

   static boolean inReach(Player p, Entity e) {
      double r = 16.0 + e.getBbWidth() * 0.5;
      return p.level() == e.level() && p.distanceToSqr(e) <= r * r;
   }

   private static String refusal(ServerPlayer p, Entity e) {
      BiFunction<ServerPlayer, Entity, String> g = gate;
      if (g == null) {
         g = VehicleMarkings.gate;
      }

      if (g == null) {
         return null;
      } else {
         try {
            return g.apply(p, e);
         } catch (RuntimeException var4) {
            return null;
         }
      }
   }

   public static String open(ServerPlayer p, Entity e, boolean ticket) {
      if (hangable(e) && e instanceof VehicleCages.Carrier c) {
         if (!ticket) {
            if (p.getVehicle() != null) {
               return "message.ivf.cages.inside";
            }

            if (!kitInHand(p) || !inReach(p, e)) {
               return "message.ivf.cages.cannot";
            }
         }

         String no = refusal(p, e);
         if (no != null) {
            return no;
         } else {
            if (ticket) {
               TICKETS.put(p.getUUID(), new VehicleCages.Ticket(e.getUUID(), p.level().getGameTime() + 18000L));
            }

            if (p.connection != null) {
               CageNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new CageNetwork.Open(e.getId(), c.cages().panels()));
            }

            return null;
         }
      } else {
         return "message.ivf.cages.cannot";
      }
   }

   static void request(ServerPlayer p, int entity, List<VehicleCages.Panel> list) {
      Entity e = p.level().getEntity(entity);
      if (hangable(e) && e instanceof VehicleCages.Carrier c) {
         long now = p.level().getGameTime();
         Long last = LAST_SET.get(p.getUUID());
         if (last == null || now - last >= 10L || now < last) {
            LAST_SET.put(p.getUUID(), now);
            VehicleCages.Ticket t = TICKETS.get(p.getUUID());
            boolean ticket = t != null && t.vehicle().equals(e.getUUID()) && now <= t.until();
            if (ticket || kitInHand(p) && inReach(p, e)) {
               for (VehicleCages.Panel panel : list) {
                  if (!sane(panel, e)) {
                     p.displayClientMessage(text("message.ivf.cages.far"), true);
                     return;
                  }
               }

               String no = refusal(p, e);
               if (no != null) {
                  p.displayClientMessage(text(no), true);
               } else {
                  int fresh = added(c.cages().panels(), list);
                  BiFunction<ServerPlayer, Integer, String> cost = charge;
                  if (fresh > 0 && cost != null) {
                     no = cost.apply(p, fresh);
                     if (no != null) {
                        p.displayClientMessage(text(no), true);
                        return;
                     }
                  }

                  if (c.cages().replace(list)) {
                     changed(e);
                     BiConsumer<Entity, CompoundTag> l = listener;
                     if (l != null) {
                        try {
                           l.accept(e, c.cages().tag());
                        } catch (RuntimeException var15) {
                        }
                     }

                     p.level().playSound(null, e.getX(), e.getY() + 1.5, e.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 0.9F);
                  }
               }
            }
         }
      }
   }

   public static boolean set(Entity e, List<VehicleCages.Panel> list) {
      if (!(e instanceof VehicleCages.Carrier c && !e.level().isClientSide)) {
         return false;
      } else if (!c.cages().replace(list)) {
         return false;
      } else {
         changed(e);
         return true;
      }
   }

   public static void changed(Entity e) {
      if (e instanceof VehicleCages.Carrier c && !e.level().isClientSide && e.isAddedToWorld()) {
         CageNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> e), new CageNetwork.Sync(e.getId(), c.cages().panels()));
      }
   }

   public static void track(ServerPlayer p, Entity e) {
      if (e instanceof VehicleCages.Carrier c && !c.cages().isEmpty() && p.connection != null) {
         CageNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new CageNetwork.Sync(e.getId(), c.cages().panels()));
      }
   }

   private static Component text(String key) {
      return key.startsWith("message.") ? Component.translatable(key).withStyle(ChatFormatting.YELLOW) : Component.literal(key).withStyle(ChatFormatting.YELLOW);
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void interact(EntityInteract e) {
      if (use(e.getEntity(), e.getTarget(), e.getHand())) {
         e.setCanceled(true);
         e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
         if (!e.getLevel().isClientSide && e.getEntity() instanceof ServerPlayer p) {
            String no = open(p, e.getTarget(), false);
            if (no != null) {
               p.displayClientMessage(text(no), true);
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void interactAt(EntityInteractSpecific e) {
      if (use(e.getEntity(), e.getTarget(), e.getHand())) {
         e.setCanceled(true);
         e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
      }
   }

   private static boolean use(Player p, Entity target, InteractionHand hand) {
      return hand == InteractionHand.MAIN_HAND && VehicleRegistry.isCageKit(p.getMainHandItem()) && target instanceof VehicleCages.Carrier && hangable(target);
   }

   private static float finite(float v, float limit) {
      return Float.isFinite(v) ? Math.max(-limit, Math.min(limit, v)) : 0.0F;
   }

   private static float clamp(float v, float lo, float hi, float none) {
      return Float.isFinite(v) ? Math.max(lo, Math.min(hi, v)) : none;
   }

   private static float wrap(float deg) {
      float d = deg % 360.0F;
      if (d >= 180.0F) {
         d -= 360.0F;
      }

      if (d < -180.0F) {
         d += 360.0F;
      }

      return d;
   }

   public interface Carrier extends HitMarks.Carrier {
      VehicleCages cages();
   }

   public record Frame(
      float cx, float cy, float cz, float rx, float ry, float rz, float ux, float uy, float uz, float nx, float ny, float nz, float hw, float hh
   ) {
      public void corner(int i, float inset, float along, float[] out, int at) {
         float sr = (i != 0 && i != 3 ? 1 : -1) * (this.hw - inset);
         float su = (i < 2 ? -1 : 1) * (this.hh - inset);
         out[at] = this.cx + this.rx * sr + this.ux * su + this.nx * along;
         out[at + 1] = this.cy + this.ry * sr + this.uy * su + this.ny * along;
         out[at + 2] = this.cz + this.rz * sr + this.uz * su + this.nz * along;
      }
   }

   public static enum Kind {
      NET("net", new VehicleKit.Protection(ArmorBallistics.Material.STEEL, 0.5, 40.0, 0.85), 4.0, 0.55, 0.1, 0.25, 0.8, 1),
      SLAT("slat", VehicleKit.SLAT.protection(), 14.0, 0.35, 0.55, 0.3, 0.5, 2),
      ROOF("roof", VehicleKit.MANGAL.protection(), 6.0, 0.6, 0.3, 0.25, 0.6, 2);

      public final String id;
      public final VehicleKit.Protection protection;
      public final double kgPerM2;
      public final double fpvCatch;
      public final double rpgCatch;
      public final double left;
      private final VehicleKit.Screen screen;

      private Kind(String id, VehicleKit.Protection protection, double kgPerM2, double fpvCatch, double rpgCatch, double left, double fragments, int holds) {
         this.id = id;
         this.protection = protection;
         this.kgPerM2 = kgPerM2;
         this.fpvCatch = fpvCatch;
         this.rpgCatch = rpgCatch;
         this.left = left;
         this.screen = new VehicleKit.Screen(fpvCatch, rpgCatch, left, fragments, holds);
      }

      public VehicleKit.Screen screen() {
         return this.screen;
      }

      public static VehicleCages.Kind of(int i) {
         VehicleCages.Kind[] all = values();
         return all[Math.max(0, Math.min(all.length - 1, i))];
      }
   }

   public record Layers(
      List<VehicleCages.Panel> of, List<KitCoverage.Box> boxes, List<VehicleKit.Protection> protection, double kg, Vec3 hullCentre, Vec3 hullSize
   ) {
      public static String id(int i) {
         return "cage" + i;
      }
   }

   public record Panel(int body, int kind, float x, float y, float z, float nx, float ny, float nz, float width, float height, float rot, float offset) {
      public Panel(int body, int kind, float x, float y, float z, float nx, float ny, float nz, float width, float height, float rot, float offset) {
         body = body == 1 ? 1 : 0;
         kind = VehicleCages.Kind.of(kind).ordinal();
         x = VehicleCages.finite(x, 12.0F);
         y = VehicleCages.finite(y, 12.0F);
         z = VehicleCages.finite(z, 12.0F);
         float ax = VehicleCages.finite(nx, 1.0F);
         float ay = VehicleCages.finite(ny, 1.0F);
         float az = VehicleCages.finite(nz, 1.0F);
         float n = (float)Math.sqrt(ax * ax + ay * ay + az * az);
         if (n < 1.0E-4F) {
            nx = 0.0F;
            ny = 1.0F;
            nz = 0.0F;
         } else {
            nx = ax / n;
            ny = ay / n;
            nz = az / n;
         }

         width = VehicleCages.clamp(width, 0.25F, 3.5F, 1.0F);
         height = VehicleCages.clamp(height, 0.25F, 3.5F, 1.0F);
         offset = VehicleCages.clamp(offset, 0.03F, 0.8F, 0.12F);
         rot = Float.isFinite(rot) ? VehicleCages.wrap(rot) : 0.0F;
         this.body = body;
         this.kind = kind;
         this.x = x;
         this.y = y;
         this.z = z;
         this.nx = nx;
         this.ny = ny;
         this.nz = nz;
         this.width = width;
         this.height = height;
         this.rot = rot;
         this.offset = offset;
      }

      public VehicleCages.Kind type() {
         return VehicleCages.Kind.of(this.kind);
      }

      public VehicleCages.Panel at(int body, float x, float y, float z, float nx, float ny, float nz) {
         return new VehicleCages.Panel(body, this.kind, x, y, z, nx, ny, nz, this.width, this.height, this.rot, this.offset);
      }

      public VehicleCages.Panel withKind(int k) {
         return new VehicleCages.Panel(this.body, k, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.width, this.height, this.rot, this.offset);
      }

      public VehicleCages.Panel withSize(float w, float h) {
         return new VehicleCages.Panel(this.body, this.kind, this.x, this.y, this.z, this.nx, this.ny, this.nz, w, h, this.rot, this.offset);
      }

      public VehicleCages.Panel withRot(float r) {
         return new VehicleCages.Panel(this.body, this.kind, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.width, this.height, r, this.offset);
      }

      public VehicleCages.Panel withOffset(float o) {
         return new VehicleCages.Panel(this.body, this.kind, this.x, this.y, this.z, this.nx, this.ny, this.nz, this.width, this.height, this.rot, o);
      }

      public VehicleCages.Panel twin() {
         return new VehicleCages.Panel(
            this.body, this.kind, -this.x, this.y, this.z, -this.nx, this.ny, this.nz, this.width, this.height, -this.rot, this.offset
         );
      }

      public CompoundTag save() {
         CompoundTag t = new CompoundTag();
         if (this.body != 0) {
            t.putByte("Body", (byte)this.body);
         }

         t.putString("Kind", this.type().id);
         t.putFloat("X", this.x);
         t.putFloat("Y", this.y);
         t.putFloat("Z", this.z);
         t.putFloat("NX", this.nx);
         t.putFloat("NY", this.ny);
         t.putFloat("NZ", this.nz);
         t.putFloat("W", this.width);
         t.putFloat("H", this.height);
         if (this.rot != 0.0F) {
            t.putFloat("Rot", this.rot);
         }

         t.putFloat("Off", this.offset);
         return t;
      }

      public static VehicleCages.Panel load(CompoundTag t) {
         int k = 0;

         for (VehicleCages.Kind kind : VehicleCages.Kind.values()) {
            if (kind.id.equals(t.getString("Kind"))) {
               k = kind.ordinal();
            }
         }

         return new VehicleCages.Panel(
            t.getByte("Body"),
            k,
            t.getFloat("X"),
            t.getFloat("Y"),
            t.getFloat("Z"),
            t.getFloat("NX"),
            t.getFloat("NY"),
            t.getFloat("NZ"),
            t.getFloat("W"),
            t.getFloat("H"),
            t.getFloat("Rot"),
            t.contains("Off", 5) ? t.getFloat("Off") : 0.12F
         );
      }
   }

   private record Ticket(UUID vehicle, long until) {
   }
}
