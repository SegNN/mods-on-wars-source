package ivf.forge.vehicle;

import ivf.forge.aircraft.frame.Surface;
import ivf.forge.launcher.GunBody;
import ivf.forge.launcher.Zu23Entity;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.render.scene.RenderAssembly;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public final class GunTow {
   static final double BAR = 2.2;
   static final double WIND = 0.05;
   static final double STEP = 2.5;
   static final int MISSING_TICKS = 1200;
   private static final Map<UUID, Zu23Entity> TOWED = new HashMap<>();
   private final Zu23Entity gun;
   private UUID vehicle;
   private int side = -1;
   private int missing;
   private boolean paid;
   private Entity lead;
   private Vec3 local;
   private double bar;
   private double height = Double.NaN;
   private int leadId;
   private boolean driven;
   private net.minecraft.world.phys.Vec3 told;
   private static final Map<Entity, double[]> BOXES = new WeakHashMap<>();
   private static final double UNDER = 0.6;

   public GunTow(Zu23Entity gun) {
      this.gun = gun;
   }

   public boolean held() {
      return this.vehicle != null || this.gun.hitched();
   }

   static boolean on(Entity v, int side) {
      Zu23Entity g = TOWED.get(v.getUUID());
      if (g == null) {
         return false;
      } else if (!g.isRemoved() && v.getUUID().equals(g.tow().vehicle)) {
         return side == 0 || g.tow().side == side;
      } else {
         TOWED.remove(v.getUUID());
         return false;
      }
   }

   public void click(ServerPlayer p) {
      if (p.getVehicle() != null) {
         say(p, "§eВыйдите из техники, чтобы цеплять пушку");
      } else if (this.vehicle != null) {
         this.release(p);
         this.gun
            .level()
            .playSound(null, this.gun.getX(), this.gun.getY() + 0.5, this.gun.getZ(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
         say(p, "§aЗУ-23-2 отцеплена");
      } else if (!this.gun.getPassengers().isEmpty()) {
         say(p, "§cЗа пушкой сидит стрелок");
      } else {
         ServerLevel level = (ServerLevel)this.gun.level();
         VehicleWorld world = VehicleWorld.find(level);
         Entry<Entity, Integer> first = TowRopes.takeFirst(p);
         Entity best = null;
         int at = 0;
         double near = Double.MAX_VALUE;
         boolean taken = false;

         for (Entity v : first != null ? List.of(first.getKey()) : level.getEntitiesOfClass(Entity.class, this.gun.getBoundingBox().inflate(11.5), TowRopes::towable)) {
            if (world != null && TowRopes.towable(v) && !TowRopes.wrecked(v)) {
               BodyHandle hull = TowRopes.hull(world, v);
               if (hull != null) {
                  double[] box = TowRopes.bounds(world.physics(), hull);
                  BodyState state = world.physics().state(hull);

                  for (int s = -1; s <= 1; s += 2) {
                     if (first == null || first.getValue() == s) {
                        Vec3 h = state.worldPoint(TowRopes.hook(box, s));
                        double d = h.subtract(new Vec3(this.gun.getX(), this.gun.getY() + 0.4, this.gun.getZ())).length();
                        if (!(d > 5.5) && !(d >= near)) {
                           if (!on(v, 0) && !TowRopes.taken(level, v, s)) {
                              near = d;
                              best = v;
                              at = s;
                           } else {
                              taken = true;
                           }
                        }
                     }
                  }
               }
            }
         }

         if (best == null) {
            say(p, taken ? "§eЭтот крюк уже занят" : "§eПодгоните машину бампером к пушке, не дальше 5,5 м");
         } else {
            this.vehicle = best.getUUID();
            this.side = at;
            this.missing = 0;
            this.paid = !p.getAbilities().instabuild;
            if (this.paid) {
               p.getMainHandItem().shrink(1);
            }

            this.take(world, best);
            this.gun.lower();
            level.playSound(null, this.gun.getX(), this.gun.getY() + 0.5, this.gun.getZ(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 0.9F);
            say(p, "§aЗУ-23-2 на тросе. Отцепить: ПКМ тросом или Shift+ПКМ пустой рукой");
         }
      }
   }

   private static void say(ServerPlayer p, String s) {
      p.displayClientMessage(Component.literal(s), true);
   }

   private void take(VehicleWorld world, Entity v) {
      this.lead = v;
      this.local = TowRopes.hook(TowRopes.bounds(world.physics(), TowRopes.hull(world, v)), this.side);
      this.bar = 0.0;
      TOWED.put(this.vehicle, this.gun);
      this.gun.hitched(this.side * (v.getId() + 1));
   }

   public void drop() {
      if (this.vehicle != null) {
         this.release(null);
      }
   }

   public static List<GunBody.Obstacle> hulls(Zu23Entity gun, List<Entity> who) {
      who.clear();
      VehicleWorld world = VehicleWorld.find(gun.level());
      if (world == null) {
         return List.of();
      } else {
         List<GunBody.Obstacle> out = null;

         for (Entity v : VehicleWorld.vehicles(gun.level())) {
            double dx = v.getX() - gun.getX();
            double dz = v.getZ() - gun.getZ();
            if (!(dx * dx + dz * dz > 144.0) && !(Math.abs(v.getY() - gun.getY()) > 6.0)) {
               BodyHandle hull = TowRopes.hull(world, v);
               if (hull != null) {
                  double[] box = BOXES.get(v);
                  if (box == null) {
                     BOXES.put(v, box = TowRopes.bounds(world.physics(), hull));
                  }

                  BodyState state = world.physics().state(hull);
                  double low = box[1] - 0.6;
                  Vec3 half = new Vec3((box[3] - box[0]) * 0.5, (box[4] - low) * 0.5, (box[5] - box[2]) * 0.5);
                  Vec3 middle = state.worldPoint(new Vec3((box[0] + box[3]) * 0.5, (low + box[4]) * 0.5, (box[2] + box[5]) * 0.5));
                  if (out == null) {
                     out = new ArrayList<>(2);
                  }

                  out.add(new GunBody.Obstacle(middle, state.rotation(), half, state.pointVelocity(middle), state.angularVelocity()));
                  who.add(v);
               }
            }
         }

         return out == null ? List.of() : out;
      }
   }

   public static DamageSource blow(ServerLevel level, Entity v) {
      return VehicleRam.source(level, v, v.getControllingPassenger());
   }

   private void release(ServerPlayer to) {
      TOWED.remove(this.vehicle, this.gun);
      this.vehicle = null;
      this.lead = null;
      this.missing = 0;
      this.gun.hitched(0);
      if (this.paid) {
         this.paid = false;
         ItemStack rope = new ItemStack((ItemLike)VehicleRegistry.TOW_ROPE.get());
         if (to == null || !to.addItem(rope)) {
            ItemEntity item = new ItemEntity(this.gun.level(), this.gun.getX(), this.gun.getY() + 0.6, this.gun.getZ(), rope);
            item.setDefaultPickUpDelay();
            this.gun.level().addFreshEntity(item);
         }
      }
   }

   public boolean tick() {
      return this.gun.level() instanceof ServerLevel level ? this.server(level) : this.client();
   }

   private boolean server(ServerLevel level) {
      if (this.vehicle == null) {
         return false;
      } else {
         if (this.lead != null && this.lead.isRemoved()) {
            if (TowRopes.goneForGood(this.lead)) {
               this.release(null);
               return false;
            }

            this.lead = null;
            this.gun.hitched(0);
         }

         VehicleWorld world = VehicleWorld.find(level);
         if (this.lead == null && world != null && this.missing % 10 == 0) {
            Entity v = level.getEntity(this.vehicle);
            if (v != null && TowRopes.towable(v) && TowRopes.hull(world, v) != null) {
               if (on(v, 0) && TOWED.get(this.vehicle) != this.gun || !this.gun.getPassengers().isEmpty()) {
                  this.release(null);
                  return false;
               }

               this.take(world, v);
            }
         }

         BodyHandle hull = this.lead != null && world != null ? TowRopes.hull(world, this.lead) : null;
         if (hull == null) {
            if (++this.missing > 1200) {
               this.release(null);
            }

            return false;
         } else {
            this.missing = 0;
            if (TowRopes.wrecked(this.lead)) {
               this.release(null);
               return false;
            } else {
               Vec3 hook = world.physics().state(hull).worldPoint(this.local);
               if (hook.subtract(new Vec3(this.gun.getX(), this.gun.getY(), this.gun.getZ())).length() > 8.0) {
                  if (this.lead.getControllingPassenger() instanceof ServerPlayer p) {
                     say(p, "§cТрос лопнул: пушка отцепилась");
                  }

                  level.playSound(
                     null, this.gun.getX(), this.gun.getY() + 0.5, this.gun.getZ(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.NEUTRAL, 1.6F, 0.6F
                  );
                  this.release(null);
                  return false;
               } else {
                  this.follow(hook);
                  return true;
               }
            }
         }
      }
   }

   private boolean client() {
      int t = this.gun.hitchedTo();
      this.driven = false;
      if (t == 0) {
         this.leadId = 0;
         this.lead = null;
         this.told = null;
         return false;
      } else {
         if (t != this.leadId || this.lead == null || this.lead.isRemoved()) {
            this.leadId = t;
            this.lead = this.gun.level().getEntity(Math.abs(t) - 1);
            this.local = null;
            this.bar = 0.0;
            this.side = t > 0 ? 1 : -1;
         }

         if (this.lead == null) {
            return false;
         } else {
            if (this.local == null) {
               double[] box = TowRopes.box(this.lead);
               if (box == null) {
                  return false;
               }

               this.local = TowRopes.hook(box, this.side);
            }

            BodyState hull = drawn(this.lead);
            if (hull == null) {
               return false;
            } else {
               Vec3 hook = hull.worldPoint(this.local);
               if (this.told != null && hook.subtract(new Vec3(this.gun.getX(), this.gun.getY(), this.gun.getZ())).length() > 8.0) {
                  this.gun.setPos(this.told);
               }

               double x = this.gun.getX();
               double z = this.gun.getZ();
               this.follow(hook);
               this.driven = true;
               if (this.told != null && Math.hypot(this.gun.getX() - x, this.gun.getZ() - z) < 0.01) {
                  net.minecraft.world.phys.Vec3 d = this.told.subtract(this.gun.position());
                  if (d.lengthSqr() > 4.0E-4) {
                     this.gun.setPos(this.gun.position().add(d.scale(0.15)));
                  }
               }

               return true;
            }
         }
      }
   }

   private void follow(Vec3 hook) {
      double dx = hook.x() - this.gun.getX();
      double dz = hook.z() - this.gun.getZ();
      double d = Math.hypot(dx, dz);
      if (!(d < 0.05)) {
         this.bar = Math.max(2.2, (this.bar <= 0.0 ? d : Math.min(this.bar, d)) - 0.05);
         this.gun.setYRot(Mth.approachDegrees(this.gun.getYRot(), (float)Math.toDegrees(Math.atan2(-dx, dz)) + 180.0F, 12.0F));
         this.height = hook.y();
         double go = Mth.clamp(d - this.bar, -2.5, 2.5);
         boolean stands = this.gun.onGround();
         if (Math.abs(go) < 0.004 && stands) {
            this.gun.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
         } else {
            double x = dx / d * go;
            double z = dz / d * go;
            double fall = stands ? -0.25 : Math.max(-3.0, Math.min(-0.25, this.gun.getDeltaMovement().y - 0.06));
            if (!this.gun.level().isClientSide) {
               for (int i = 0; i < 4; i++) {
                  if (Surface.chunk(
                        this.gun.level(),
                        Mth.floor(this.gun.getX() + x + ((i & 1) == 0 ? -1.5 : 1.5)),
                        Mth.floor(this.gun.getZ() + z + ((i & 2) == 0 ? -1.5 : 1.5))
                     )
                     == null) {
                     return;
                  }
               }
            }

            this.gun.move(MoverType.SELF, new net.minecraft.world.phys.Vec3(x, fall, z));
            this.gun.setDeltaMovement(0.0, this.gun.onGround() ? 0.0 : fall, 0.0);
         }
      }
   }

   public boolean told(double x, double y, double z) {
      if (this.driven && this.gun.hitched()) {
         this.told = new net.minecraft.world.phys.Vec3(x, y, z);
         return this.gun.position().distanceToSqr(this.told) < 144.0;
      } else {
         return false;
      }
   }

   public double height() {
      return this.height;
   }

   public boolean driven() {
      return this.driven;
   }

   public Entity lead() {
      return this.gun.hitched() && this.local != null ? this.lead : null;
   }

   public Vec3 hook() {
      return this.local;
   }

   private static BodyState drawn(Entity e) {
      VehicleWorld world = VehicleWorld.find(e.level());
      if (world != null && e instanceof HitMarks.Carrier c) {
         RenderAssembly.Frame frame = e instanceof HumveeEntity h
            ? (world.contains(h) ? world.rendered(h, 1.0) : null)
            : (e instanceof Bmp2Entity b && world.hasAuxiliary(b) ? b.assembly().binding().renderFrame(1.0) : null);
         return frame == null ? null : frame.snapshot().bodies().get(c.hitMarkBody(0));
      } else {
         return null;
      }
   }

   public void save(CompoundTag tag) {
      if (this.vehicle != null) {
         tag.putUUID("Tow", this.vehicle);
         tag.putInt("TowSide", this.side);
         tag.putBoolean("TowRope", this.paid);
      }
   }

   public void load(CompoundTag tag) {
      this.vehicle = tag.hasUUID("Tow") ? tag.getUUID("Tow") : null;
      this.side = tag.getInt("TowSide") > 0 ? 1 : -1;
      this.paid = this.vehicle != null && tag.getBoolean("TowRope");
      this.lead = null;
      this.missing = 0;
   }
}
