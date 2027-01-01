package ivf.forge.vehicle;

import ivf.humvee.HumveeRig;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.geometry.ConvexPolyhedron;
import ivf.physics.geometry.ShapeChild;
import ivf.physics.geometry.ShapeSpec;
import ivf.physics.math.Vec3;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.StartTracking;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@EventBusSubscriber(
   modid = "ivf"
)
public final class TowRopes {
   public static final double LENGTH = 5.5;
   public static final double BREAK = 8.0;
   static final double FREQUENCY = 1.2;
   static final double DAMPING = 0.5;
   static final double REACH = 5.0;
   static final int HOOK_TICKS = 2400;
   static final int MISSING_TICKS = 1200;
   static final double SLACK = 0.6;
   public static final double HEAVIER = 2.2;
   private static final Logger LOG = LoggerFactory.getLogger(TowRopes.class);
   private static final Map<Level, TowRopes.Store> STORES = new WeakHashMap<>();
   private static long warned;
   private static final Map<UUID, TowRopes.Pending> PENDING = new HashMap<>();
   private static final Map<UUID, Long> LAST_USE = new HashMap<>();
   private static final Map<Long, TowNetwork.Sync> CLIENT = new HashMap<>();
   private static TowNetwork.First myFirst;

   private TowRopes() {
   }

   static TowRopes.Store store(ServerLevel level) {
      return STORES.computeIfAbsent(level, l -> (TowRopes.Store)level.getDataStorage().computeIfAbsent(TowRopes.Store::load, TowRopes.Store::new, "ivf_tow_ropes"));
   }

   public static boolean towable(Entity e) {
      return (
            e instanceof ru.front.field.CometRig || e instanceof HumveeEntity h && !h.variant().bike() && !h.displayMode() && !h.exhibit()
               || e instanceof Bmp2Entity b && !b.displayMode() && !b.exhibit()
         )
         && !e.isRemoved();
   }

   static boolean wrecked(Entity e) {
      return e instanceof HumveeEntity h ? h.hullHealth() <= 0.0F : e instanceof Bmp2Entity b && b.hullHealth() <= 0.0F;
   }

   static BodyHandle hull(VehicleWorld world, Entity e) {
      if(e instanceof ru.front.field.CometRig c)return c.chassis!=null && world.hasAuxiliary(c)?c.chassis.car.chassis():null;
      if (e instanceof HumveeEntity h) {
         return world.contains(h) ? h.rig().car().chassis() : null;
      } else if (e instanceof Bmp2Entity b) {
         return world.hasAuxiliary(b) ? b.rig().hull() : null;
      } else {
         return null;
      }
   }

   public static double mass(Entity e) {
      if(e instanceof ru.front.field.CometRig c && c.chassis!=null)return c.chassis.mass;
      return e instanceof HumveeEntity h ? h.variant().curbMass() : (e instanceof Bmp2Entity b ? b.spec().mass() : 0.0);
   }

   public static boolean tooHeavy(Entity towed, Entity lead) {
      return mass(towed) > 2.2 * mass(lead);
   }

   public static double[] box(Entity e) {
      VehicleWorld world = e == null ? null : VehicleWorld.find(e.level());
      BodyHandle hull = world == null ? null : hull(world, e);
      return hull == null ? null : bounds(world.physics(), hull);
   }

   static double[] bounds(PhysicsWorld physics, BodyHandle hull) {
      double[] box = new double[]{Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};

      for (ShapeChild child : physics.definition(hull).shapes()) {
         ArrayList<Vec3> points = new ArrayList<>();
         if (child.shape() instanceof ConvexPolyhedron p) {
            points.addAll(p.vertices());
         } else {
            Vec3 h = child.shape() instanceof ShapeSpec.Box b
               ? b.halfExtents()
               : (
                  child.shape() instanceof ShapeSpec.Sphere s
                     ? new Vec3(s.radius(), s.radius(), s.radius())
                     : (child.shape() instanceof ShapeSpec.Cylinder c ? new Vec3(c.radius(), c.halfHeight(), c.radius()) : Vec3.ZERO)
               );

            for (int i = 0; i < 8; i++) {
               points.add(new Vec3((i & 1) == 0 ? -h.x() : h.x(), (i & 2) == 0 ? -h.y() : h.y(), (i & 4) == 0 ? -h.z() : h.z()));
            }
         }

         for (Vec3 p : points) {
            Vec3 q = child.position().add(child.rotation().rotate(p));
            box[0] = Math.min(box[0], q.x());
            box[1] = Math.min(box[1], q.y());
            box[2] = Math.min(box[2], q.z());
            box[3] = Math.max(box[3], q.x());
            box[4] = Math.max(box[4], q.y());
            box[5] = Math.max(box[5], q.z());
         }
      }

      return box;
   }

   public static Vec3 hook(double[] box, int side) {
      return new Vec3(0.0, box[1] + Math.min(0.45, (box[4] - box[1]) * 0.25), side > 0 ? box[5] : box[2]);
   }

   static int side(double[] box, BodyState hull, net.minecraft.world.phys.Vec3 player) {
      Vec3 local = hull.rotation().conjugate().rotate(new Vec3(player.x, player.y, player.z).subtract(hull.position()));
      return local.z() >= (box[2] + box[5]) * 0.5 ? 1 : -1;
   }

   static void beforeSteps(VehicleWorld world, Level level) {
      if (level instanceof ServerLevel server) {
         TowRopes.Store store = STORES.get(level);
         if (store == null) {
            store = store(server);
         }

         if (!store.ropes.isEmpty()) {
            try {
               PhysicsWorld physics = world.physics();

               for (TowRopes.Rope r : List.copyOf(store.ropes)) {
                  tick(world, physics, server, store, r);
               }
            } catch (RuntimeException var7) {
               long wall = System.currentTimeMillis();
               if (wall - warned > 30000L) {
                  warned = wall;
                  LOG.warn("IVF tow ropes: the tick failed ({}), tried again next tick", var7.toString());
               }
            }
         }
      }
   }

   static boolean goneForGood(Entity e) {
      return e != null && e.isRemoved() && (e.getRemovalReason() == null || !e.getRemovalReason().shouldSave());
   }

   private static Entity resolve(ServerLevel level, Entity cached, UUID id) {
      if (cached != null && !cached.isRemoved()) {
         return cached;
      } else {
         Entity e = level.getEntity(id);
         return e == null || e.isRemoved() || !(e instanceof HumveeEntity) && !(e instanceof Bmp2Entity) && !(e instanceof ru.front.field.CometRig) ? null : e;
      }
   }

   private static void tick(VehicleWorld world, PhysicsWorld physics, ServerLevel level, TowRopes.Store store, TowRopes.Rope r) {
      if ((r.ea == null || !wrecked(r.ea)) && (r.eb == null || !wrecked(r.eb))) {
         if (!goneForGood(r.ea) && !goneForGood(r.eb)) {
            Entity ea = resolve(level, r.ea, r.a.vehicle());
            Entity eb = resolve(level, r.eb, r.b.vehicle());
            if ((ea == null || !wrecked(ea)) && (eb == null || !wrecked(eb))) {
               BodyHandle ha = ea == null ? null : hull(world, ea);
               BodyHandle hb = eb == null ? null : hull(world, eb);
               if (ha != null && hb != null) {
                  if (r.live && (ea != r.ea || eb != r.eb)) {
                     r.live = false;
                     clear(r);
                  }

                  r.ea = ea;
                  r.eb = eb;
                  r.missing = 0;
                  Vec3 pa = physics.state(ha).worldPoint(r.a.local());
                  Vec3 pb = physics.state(hb).worldPoint(r.b.local());
                  double span = pa.subtract(pb).length();
                  boolean damaged=ru.front.field.Fleet.locked(ea)||ru.front.field.Fleet.locked(eb)
                     ||ru.front.field.Service.lostRunningGear(ea)||ru.front.field.Service.lostRunningGear(eb);
                  r.overstretched=span>8?r.overstretched+1:0;
                  if (ru.front.field.physics.Recovery.snap(span,8.0,r.overstretched,damaged)) {
                     end(world, level, store, r, TowRopes.Ending.SNAP);
                  } else {
                     r.taut = span > r.length - 0.6;
                     if (!ha.equals(r.ha) || !hb.equals(r.hb) || !physics.hasJoint(r.joint)) {
                        if (physics.hasJoint(r.joint)) {
                           physics.removeJoint(r.joint);
                        }

                        physics.addRope(r.joint, ha, r.a.local(), hb, r.b.local(), r.length, 1.2, 0.5);
                        r.ha = ha;
                        r.hb = hb;
                     }

                     if (!r.live) {
                        r.live = true;
                        send(r, null);
                     }

                     if (r.taut) {
                        if (r.frees(ea)) {
                           neutral(physics, ea);
                        }

                        if (r.frees(eb)) {
                           neutral(physics, eb);
                        }

                        strain(level, r, ea, eb);
                        strain(level, r, eb, ea);
                     }
                  }
               } else {
                  if (r.live) {
                     r.live = false;
                     clear(r);
                  }

                  r.ea = ea;
                  r.eb = eb;
                  if (ea == null && eb == null) {
                     r.missing = 0;
                  } else if (++r.missing > 1200) {
                     end(world, level, store, r, TowRopes.Ending.LOST);
                  }
               }
            } else {
               end(world, level, store, r, TowRopes.Ending.BURNT);
            }
         } else {
            end(world, level, store, r, TowRopes.Ending.GONE);
         }
      } else {
         end(world, level, store, r, TowRopes.Ending.BURNT);
      }
   }

   private static void strain(ServerLevel level, TowRopes.Rope r, Entity lead, Entity towed) {
      if (lead.getControllingPassenger() instanceof ServerPlayer p && towed.getControllingPassenger() == null && tooHeavy(towed, lead) && level.getGameTime() - r.told >= 60L) {
         r.told = level.getGameTime();
         p.displayClientMessage(text("message.ivf.tow.heavy", ChatFormatting.RED, name(towed), tons(towed), tons(lead)), true);
      }
   }

   private static String tons(Entity e) {
      return String.format(Locale.ROOT, "%.1f", mass(e) / 1000.0);
   }

   private static void neutral(PhysicsWorld physics, Entity e) {
      if(e instanceof ru.front.field.CometRig c && c.driver()==null && c.chassis!=null)c.chassis.towNeutral();
      if (e instanceof HumveeEntity h && h.getControllingPassenger() == null) {
         HumveeRig rig = h.rig();
         Vec3 c = physics.state(rig.car().chassis()).centerOfMass();
         rig.push(0.0, 0.0, c.x(), c.y(), c.z(), 7);
      }
   }

   private static void end(VehicleWorld world, ServerLevel level, TowRopes.Store store, TowRopes.Rope r, TowRopes.Ending why) {
      store.ropes.remove(r);
      store.setDirty();
      if (world != null && r.ha != null) {
         try {
            PhysicsWorld physics = world.physics();
            if (physics.hasJoint(r.joint)) {
               physics.removeJoint(r.joint);
            }
         } catch (RuntimeException var14) {
         }
      }

      if (r.live) {
         clear(r);
      }

      r.live = false;
      Entity ea = r.ea != null && !r.ea.isRemoved() ? r.ea : null;
      Entity eb = r.eb != null && !r.eb.isRemoved() ? r.eb : null;
      Entity at = ea != null ? ea : eb;
      if (at != null) {
         switch (why) {
            case GONE:
            case LOST:
               if(!r.paid)break;
               ItemEntity item = new ItemEntity(
                  level, at.getX(), at.getY() + 1.0, at.getZ(), new ItemStack((ItemLike)VehicleRegistry.TOW_ROPE.get())
               );
               item.setDefaultPickUpDelay();
               level.addFreshEntity(item);
               break;
            case SNAP:
               level.playSound(null, at.getX(), at.getY() + 1.0, at.getZ(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.NEUTRAL, 1.6F, 0.6F);
               level.playSound(null, at.getX(), at.getY() + 1.0, at.getZ(), SoundEvents.ITEM_BREAK, SoundSource.NEUTRAL, 1.0F, 0.8F);

               for (Entity e : new Entity[]{ea, eb}) {
                  if (e != null && e.getControllingPassenger() instanceof ServerPlayer p) {
                     p.displayClientMessage(text("message.ivf.tow.snapped", ChatFormatting.RED), true);
                  }
               }
         }

         LOG.info("IVF tow rope {} - {} ended: {}", new Object[]{r.a.vehicle(), r.b.vehicle(), why});
      }
   }

   private static void send(TowRopes.Rope r, ServerPlayer to) {
      if (r.ea != null && r.eb != null) {
         r.ia = r.ea.getId();
         r.ib = r.eb.getId();
         TowNetwork.Sync message = new TowNetwork.Sync(
            r.ia,
            r.ib,
            (float)r.a.local().x(),
            (float)r.a.local().y(),
            (float)r.a.local().z(),
            (float)r.b.local().x(),
            (float)r.b.local().y(),
            (float)r.b.local().z(),
            (float)r.length
         );
         if (to != null) {
            if (to.connection != null) {
               TowNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> to), message);
            }
         } else {
            broadcast(r, message);
         }
      }
   }

   private static void clear(TowRopes.Rope r) {
      if (r.ia >= 0 || r.ib >= 0) {
         broadcast(r, new TowNetwork.Clear(r.ia, r.ib));
      }
   }

   private static void broadcast(TowRopes.Rope r, Object message) {
      for (Entity e : new Entity[]{r.ea, r.eb}) {
         if (e != null && !e.isRemoved() && e.isAddedToWorld()) {
            TowNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> e), message);
         }
      }
   }

   @SubscribeEvent
   public static void tracking(StartTracking e) {
      if (e.getEntity() instanceof ServerPlayer p && e.getTarget().level() instanceof ServerLevel level) {
         TowRopes.Store store = STORES.get(level);
         if (store != null) {
            for (TowRopes.Rope r : store.ropes) {
               if (r.live && (r.ea == e.getTarget() || r.eb == e.getTarget())) {
                  send(r, p);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void unloaded(Unload e) {
      if (e.getLevel().isClientSide()) {
         CLIENT.clear();
         myFirst = null;
      } else if (e.getLevel() instanceof Level level) {
         STORES.remove(level);
      }
   }

   public static boolean roped(Entity e) {
      if (e == null) {
         return false;
      } else if (!e.level().isClientSide) {
         TowRopes.Store store = STORES.get(e.level());
         if (store != null && !store.ropes.isEmpty()) {
            UUID id = e.getUUID();

            for (TowRopes.Rope r : store.ropes) {
               if (r.touches(id)) {
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      } else {
         int id = e.getId();

         for (TowNetwork.Sync s : CLIENT.values()) {
            if (s.a() == id || s.b() == id) {
               return true;
            }
         }

         return false;
      }
   }

   public static boolean pulled(Entity e) {
      if (e == null) {
         return false;
      } else if (e.level().isClientSide) {
         return roped(e);
      } else {
         TowRopes.Store store = STORES.get(e.level());
         if (store != null && !store.ropes.isEmpty()) {
            UUID id = e.getUUID();

            for (TowRopes.Rope r : store.ropes) {
               if (r.live && r.touches(id) && r.frees(e)) {
                  return true;
               }
            }

            return false;
         } else {
            return false;
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void interact(EntityInteract e) {
      click(e, e.getEntity(), e.getTarget(), e.getHand());
   }

   @SubscribeEvent(
      priority = EventPriority.HIGH
   )
   public static void interactAt(EntityInteractSpecific e) {
      click(e, e.getEntity(), e.getTarget(), e.getHand());
   }

   private static void click(PlayerInteractEvent e, Player p, Entity target, InteractionHand hand) {
      if (hand == InteractionHand.MAIN_HAND && (target instanceof HumveeEntity || target instanceof Bmp2Entity || target instanceof ru.front.field.CometRig)) {
         ItemStack held = p.getMainHandItem();
         boolean rope = VehicleRegistry.isTowRope(held);
         boolean bare = p.isShiftKeyDown() && held.isEmpty();
         if (rope || bare) {
            if (!p.level().isClientSide) {
               if (p instanceof ServerPlayer player) {
                  long now = p.level().getGameTime();
                  Long last = LAST_USE.get(p.getUUID());
                  if (last != null && last == now) {
                     cancel(e);
                  } else {
                     boolean handled = rope ? use(player, target, true) : use(player, target, false);
                     if (handled) {
                        LAST_USE.put(p.getUUID(), now);
                        cancel(e);
                     }
                  }
               }
            } else {
               if (rope || roped(target)) {
                  cancel(e);
               }
            }
         }
      }
   }

   private static void cancel(PlayerInteractEvent e) {
      e.setCanceled(true);
      if (e instanceof EntityInteract i) {
         i.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
      } else if (e instanceof EntityInteractSpecific s) {
         s.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
      }
   }

   private static Component text(String key, ChatFormatting colour, Object... args) {
      return Component.translatable(key, args).withStyle(colour);
   }

   private static Component name(Entity e) {
      return (Component)(e instanceof HumveeEntity h
         ? Component.translatable("item.ivf." + h.variant().id())
         : (e instanceof Bmp2Entity b ? Component.translatable("item.ivf." + b.spec().itemId()) : e.getName()));
   }

   private static String metres(double m) {
      return String.format(Locale.ROOT, "%.1f", m);
   }

   public static boolean use(ServerPlayer p, Entity v, boolean rope) {
      ServerLevel level = (ServerLevel)v.level();
      VehicleWorld world = VehicleWorld.find(level);
      BodyHandle hull = world != null && towable(v) ? hull(world, v) : null;
      if (hull != null && !wrecked(v)) {
         if (p.getVehicle() != null) {
            if (rope) {
               p.displayClientMessage(text("message.ivf.tow.inside", ChatFormatting.YELLOW), true);
            }

            return rope;
         } else {
            PhysicsWorld physics = world.physics();
            BodyState state = physics.state(hull);
            double[] box = bounds(physics, hull);
            int side = side(box, state, p.position());
            Vec3 local = hook(box, side);
            Vec3 at = state.worldPoint(local);
            boolean near = p.getEyePosition().distanceTo(new net.minecraft.world.phys.Vec3(at.x(), at.y(), at.z())) <= 5.0;
            TowRopes.Store store = store(level);
            TowRopes.Rope here = store.at(v.getUUID(), side);
            if (rope) {
               long now = level.getGameTime();
               TowRopes.Pending pending = PENDING.get(p.getUUID());
               if (pending != null && (pending.until() < now || !pending.level().equals(level.dimension()))) {
                  PENDING.remove(p.getUUID());
                  first(p, null, 0);
                  pending = null;
               }

               if (!near) {
                  p.displayClientMessage(text("message.ivf.tow.reach", ChatFormatting.YELLOW), true);
                  return true;
               } else if (pending != null) {
                  PENDING.remove(p.getUUID());
                  first(p, null, 0);
                  if (pending.vehicle().equals(v.getUUID())) {
                     p.displayClientMessage(text("message.ivf.tow.cleared", ChatFormatting.YELLOW), true);
                     return true;
                  } else {
                     Entity first = level.getEntity(pending.vehicle());
                     BodyHandle firstHull = first != null && towable(first) && !wrecked(first) ? hull(world, first) : null;
                     if (firstHull == null) {
                        p.displayClientMessage(text("message.ivf.tow.lost", ChatFormatting.YELLOW), true);
                        return true;
                     } else {
                        String no = link(world, level, first, pending.side(), pending.local(), v, side, local);
                        if (no != null) {
                           p.displayClientMessage(text(no, ChatFormatting.YELLOW, metres(5.5)), true);
                           return true;
                        } else {
                           if (!p.getAbilities().instabuild) {
                              p.getMainHandItem().shrink(1);
                              var attached=store.at(v.getUUID(),side);
                              if(attached!=null){attached.paid=true;store.setDirty();}
                           }

                           level.playSound(null, at.x(), at.y(), at.z(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 1.0F, 0.9F);
                           Entity light = tooHeavy(v, first) ? first : (tooHeavy(first, v) ? v : null);
                           if (light != null) {
                              p.displayClientMessage(text("message.ivf.tow.attached_heavy", ChatFormatting.GOLD, name(first), name(v), name(light)), true);
                           } else {
                              p.displayClientMessage(text("message.ivf.tow.attached", ChatFormatting.GREEN, name(first), name(v)), true);
                           }

                           return true;
                        }
                     }
                  }
               } else if (here != null) {
                  detach(world, level, store, here, p);
                  return true;
               } else {
                  PENDING.put(p.getUUID(), new TowRopes.Pending(v.getUUID(), side, local, level.dimension(), now + 2400L));
                  first(p, v, side);
                  level.playSound(null, at.x(), at.y(), at.z(), SoundEvents.CHAIN_PLACE, SoundSource.PLAYERS, 0.8F, 1.2F);
                  p.displayClientMessage(
                     text(
                        "message.ivf.tow.hooked",
                        ChatFormatting.GREEN,
                        name(v),
                        Component.translatable(side > 0 ? "message.ivf.tow.front" : "message.ivf.tow.rear"),
                        metres(5.5)
                     ),
                     true
                  );
                  return true;
               }
            } else if (here != null && near) {
               detach(world, level, store, here, p);
               return true;
            } else {
               return false;
            }
         }
      } else {
         if (rope) {
            p.displayClientMessage(text("message.ivf.tow.cannot", ChatFormatting.YELLOW), true);
         }

         return rope;
      }
   }

   private static String link(VehicleWorld world, ServerLevel level, Entity a, int sideA, Vec3 localA, Entity b, int sideB, Vec3 localB) {
      if (a == b) {
         return "message.ivf.tow.cleared";
      } else {
         TowRopes.Store store = store(level);
         if (store.at(a.getUUID(), sideA) != null || store.at(b.getUUID(), sideB) != null || GunTow.on(a, sideA) || GunTow.on(b, sideB)) {
            return "message.ivf.tow.taken";
         } else if (store.joins(a.getUUID(), b.getUUID())) {
            return "message.ivf.tow.joined";
         } else {
            PhysicsWorld physics = world.physics();
            BodyHandle ha = hull(world, a);
            BodyHandle hb = hull(world, b);
            if (ha != null && hb != null) {
               if (physics.state(ha).worldPoint(localA).subtract(physics.state(hb).worldPoint(localB)).length() > 5.5) {
                  return "message.ivf.tow.too_far";
               } else {
                  TowRopes.Rope r = new TowRopes.Rope(new TowRopes.End(a.getUUID(), sideA, localA), new TowRopes.End(b.getUUID(), sideB, localB), 5.5);
                  r.ea = a;
                  r.eb = b;
                  store.ropes.add(r);
                  store.setDirty();
                  LOG.info(
                     "IVF tow rope {} ({}) - {} ({})", new Object[]{a.getUUID(), sideA > 0 ? "front" : "rear", b.getUUID(), sideB > 0 ? "front" : "rear"}
                  );
                  return null;
               }
            } else {
               return "message.ivf.tow.cannot";
            }
         }
      }
   }

   private static void detach(VehicleWorld world, ServerLevel level, TowRopes.Store store, TowRopes.Rope r, ServerPlayer p) {
      end(world, level, store, r, TowRopes.Ending.HAND);
      level.playSound(null, p.getX(), p.getY() + 1.0, p.getZ(), SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
      if (r.paid && !p.getAbilities().instabuild) {
         ItemStack stack = new ItemStack((ItemLike)VehicleRegistry.TOW_ROPE.get());
         if (!p.addItem(stack)) {
            p.drop(stack, false);
         }
      }

      p.displayClientMessage(text("message.ivf.tow.detached", ChatFormatting.GREEN), true);
   }

   private static void first(ServerPlayer p, Entity v, int side) {
      if (p.connection != null && !(p instanceof FakePlayer)) {
         TowNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new TowNetwork.First(v == null ? -1 : v.getId(), side));
      }
   }

   static Entry<Entity, Integer> takeFirst(ServerPlayer p) {
      TowRopes.Pending had = PENDING.remove(p.getUUID());
      if (had == null) {
         return null;
      } else {
         first(p, null, 0);
         ServerLevel level = (ServerLevel)p.level();
         if (had.until() >= level.getGameTime() && had.level().equals(level.dimension())) {
            Entity v = level.getEntity(had.vehicle());
            return v == null ? null : Map.entry(v, had.side());
         } else {
            return null;
         }
      }
   }

   static boolean taken(ServerLevel level, Entity v, int side) {
      return store(level).at(v.getUUID(), side) != null;
   }

   public static boolean forget(ServerPlayer p) {
      if (PENDING.remove(p.getUUID()) == null) {
         return false;
      } else {
         first(p, null, 0);
         p.displayClientMessage(text("message.ivf.tow.cleared", ChatFormatting.YELLOW), true);
         return true;
      }
   }

   public static String link(Entity a, int sideA, Entity b, int sideB) {
      if (a.level() instanceof ServerLevel level && b.level() == level && towable(a) && towable(b)) {
         VehicleWorld world = VehicleWorld.find(level);
         if (world == null) {
            return "message.ivf.tow.cannot";
         } else {
            BodyHandle ha = hull(world, a);
            BodyHandle hb = hull(world, b);
            if (ha != null && hb != null) {
               PhysicsWorld physics = world.physics();
               return link(world, level, a, sideA, hook(bounds(physics, ha), sideA), b, sideB, hook(bounds(physics, hb), sideB));
            } else {
               return "message.ivf.tow.cannot";
            }
         }
      } else {
         return "message.ivf.tow.cannot";
      }
   }

   /** Возвращает ровно один потраченный трос при сдаче в мастерскую.
    * Служебные и творческие соединения не порождают предметов. */
   public static int dock(Entity v) {
      if(!(v.level() instanceof ServerLevel level))return 0;
      var store=STORES.get(level);
      if(store==null)return 0;
      int count=0;
      for(var rope:List.copyOf(store.ropes)){
         if(!rope.touches(v.getUUID()))continue;
         var lead=rope.ea==v?rope.eb:rope.ea;
         end(VehicleWorld.find(level),level,store,rope,Ending.HAND);
         if(rope.paid){
            ItemStack item=new ItemStack((ItemLike)VehicleRegistry.TOW_ROPE.get());
            if(lead==null||!(lead.getControllingPassenger() instanceof ServerPlayer p)||!p.addItem(item)){
               if(!item.isEmpty())v.spawnAtLocation(item,1.0F);
            }
         }
         count++;
      }
      return count;
   }

   public static int unlink(Entity v) {
      if (v.level() instanceof ServerLevel level) {
         TowRopes.Store var7 = store(level);
         VehicleWorld world = VehicleWorld.find(level);
         int n = 0;

         for (TowRopes.Rope r : List.copyOf(var7.ropes)) {
            if (r.touches(v.getUUID())) {
               end(world, level, var7, r, TowRopes.Ending.BURNT);
               n++;
            }
         }

         return n;
      } else {
         return 0;
      }
   }

   public static double span(Entity v) {
      if (v.level() instanceof ServerLevel level) {
         TowRopes.Store var7 = STORES.get(level);
         VehicleWorld world = VehicleWorld.find(level);
         if (var7 != null && world != null) {
            for (TowRopes.Rope r : var7.ropes) {
               if (r.touches(v.getUUID()) && r.live && r.ha != null && r.hb != null) {
                  PhysicsWorld physics = world.physics();
                  return physics.state(r.ha).worldPoint(r.a.local()).subtract(physics.state(r.hb).worldPoint(r.b.local())).length();
               }
            }

            return Double.NaN;
         } else {
            return Double.NaN;
         }
      } else {
         return Double.NaN;
      }
   }

   public static int sideToward(Entity v, Entity other) {
      if (v.level() instanceof ServerLevel level) {
         VehicleWorld world = VehicleWorld.find(level);
         BodyHandle hull = world == null ? null : hull(world, v);
         if (hull == null) {
            return 0;
         } else {
            PhysicsWorld physics = world.physics();
            return side(bounds(physics, hull), physics.state(hull), other.position());
         }
      } else {
         return 0;
      }
   }

   public static net.minecraft.world.phys.Vec3[] hooks(Entity v) {
      if (v.level() instanceof ServerLevel level) {
         TowRopes.Store var9 = STORES.get(level);
         VehicleWorld world = VehicleWorld.find(level);
         if (var9 != null && world != null) {
            for (TowRopes.Rope r : var9.ropes) {
               if (r.touches(v.getUUID()) && r.live && r.ha != null && r.hb != null) {
                  PhysicsWorld physics = world.physics();
                  Vec3 a = physics.state(r.ha).worldPoint(r.a.local());
                  Vec3 b = physics.state(r.hb).worldPoint(r.b.local());
                  return new net.minecraft.world.phys.Vec3[]{
                     new net.minecraft.world.phys.Vec3(a.x(), a.y(), a.z()), new net.minecraft.world.phys.Vec3(b.x(), b.y(), b.z())
                  };
               }
            }

            return null;
         } else {
            return null;
         }
      } else {
         return null;
      }
   }

   public static boolean live(Entity v) {
      if (v.level() instanceof ServerLevel level) {
         TowRopes.Store store = STORES.get(level);
         if (store == null) {
            return false;
         } else {
            VehicleWorld world = VehicleWorld.find(level);

            for (TowRopes.Rope r : store.ropes) {
               if (r.touches(v.getUUID()) && r.live && world != null && world.physics().hasJoint(r.joint)) {
                  return true;
               }
            }

            return false;
         }
      } else {
         return false;
      }
   }

   private static long key(int a, int b) {
      return (long)a << 32 | b & 4294967295L;
   }

   static void received(TowNetwork.Sync s) {
      if (finite(s.ax(), s.ay(), s.az(), s.bx(), s.by(), s.bz(), s.length())) {
         CLIENT.put(key(s.a(), s.b()), s);
      }
   }

   static void received(TowNetwork.Clear c) {
      CLIENT.remove(key(c.a(), c.b()));
   }

   public static Collection<TowNetwork.Sync> clientRopes() {
      return CLIENT.values();
   }

   static void received(TowNetwork.First f) {
      myFirst = f.vehicle() < 0 ? null : f;
   }

   public static TowNetwork.First clientFirst() {
      return myFirst;
   }

   public static void forgetClient(TowNetwork.Sync s) {
      CLIENT.remove(key(s.a(), s.b()));
   }

   private static boolean finite(Vec3 v) {
      return Double.isFinite(v.x()) && Double.isFinite(v.y()) && Double.isFinite(v.z());
   }

   private static boolean finite(float... values) {
      for (float v : values) {
         if (!Float.isFinite(v) || Math.abs(v) > 64.0F) {
            return false;
         }
      }

      return true;
   }

   public record End(UUID vehicle, int side, Vec3 local) {
   }

   static enum Ending {
      HAND,
      GONE,
      LOST,
      SNAP,
      BURNT;
   }

   private record Pending(UUID vehicle, int side, Vec3 local, ResourceKey<Level> level, long until) {
   }

   static final class Rope {
      final TowRopes.End a;
      final TowRopes.End b;
      final double length;
      final String joint;
      Entity ea;
      Entity eb;
      BodyHandle ha;
      BodyHandle hb;
      boolean live;
      boolean taut;
      int missing;
      int overstretched;
      boolean paid;
      long told;
      int ia = -1;
      int ib = -1;

      Rope(TowRopes.End a, TowRopes.End b, double length) {
         this.a = a;
         this.b = b;
         this.length = length;
         this.joint = "ivf-tow/" + a.vehicle() + "/" + a.side() + "/" + b.vehicle() + "/" + b.side();
      }

      boolean touches(UUID v) {
         return this.a.vehicle().equals(v) || this.b.vehicle().equals(v);
      }

      boolean at(UUID v, int side) {
         return this.a.vehicle().equals(v) && this.a.side() == side || this.b.vehicle().equals(v) && this.b.side() == side;
      }

      boolean frees(Entity e) {
         return this.taut && this.ea != null && this.eb != null && !TowRopes.tooHeavy(e == this.ea ? this.ea : this.eb, e == this.ea ? this.eb : this.ea);
      }

      CompoundTag write() {
         CompoundTag t = new CompoundTag();
         t.putUUID("A", this.a.vehicle());
         t.putInt("AS", this.a.side());
         t.putDouble("AX", this.a.local().x());
         t.putDouble("AY", this.a.local().y());
         t.putDouble("AZ", this.a.local().z());
         t.putUUID("B", this.b.vehicle());
         t.putInt("BS", this.b.side());
         t.putDouble("BX", this.b.local().x());
         t.putDouble("BY", this.b.local().y());
         t.putDouble("BZ", this.b.local().z());
         t.putDouble("L", this.length);
         t.putBoolean("FDConsumable",this.paid);
         return t;
      }

      static TowRopes.Rope read(CompoundTag t) {
         if (t.hasUUID("A") && t.hasUUID("B")) {
            Vec3 la = new Vec3(t.getDouble("AX"), t.getDouble("AY"), t.getDouble("AZ"));
            Vec3 lb = new Vec3(t.getDouble("BX"), t.getDouble("BY"), t.getDouble("BZ"));
            double l = t.getDouble("L");
            TowRopes.Rope result=TowRopes.finite(la) && TowRopes.finite(lb) && !(la.length() > 20.0) && !(lb.length() > 20.0) && l > 0.0 && l <= 5.5
               ? new TowRopes.Rope(
                  new TowRopes.End(t.getUUID("A"), t.getInt("AS") >= 0 ? 1 : -1, la),
                  new TowRopes.End(t.getUUID("B"), t.getInt("BS") >= 0 ? 1 : -1, lb),
                  l
               )
               : null;
            if(result!=null)result.paid=!t.contains("FDConsumable")||t.getBoolean("FDConsumable");
            return result;
         } else {
            return null;
         }
      }
   }

   static final class Store extends SavedData {
      final List<TowRopes.Rope> ropes = new ArrayList<>();

      static TowRopes.Store load(CompoundTag tag) {
         TowRopes.Store s = new TowRopes.Store();

         for (Tag t : tag.getList("Ropes", 10)) {
            TowRopes.Rope r = TowRopes.Rope.read((CompoundTag)t);
            if (r != null) {
               s.ropes.add(r);
            }
         }

         return s;
      }

      public CompoundTag save(CompoundTag tag) {
         ListTag list = new ListTag();

         for (TowRopes.Rope r : this.ropes) {
            list.add(r.write());
         }

         tag.put("Ropes", list);
         return tag;
      }

      TowRopes.Rope at(UUID v, int side) {
         for (TowRopes.Rope r : this.ropes) {
            if (r.at(v, side)) {
               return r;
            }
         }

         return null;
      }

      boolean joins(UUID x, UUID y) {
         for (TowRopes.Rope r : this.ropes) {
            if (r.touches(x) && r.touches(y)) {
               return true;
            }
         }

         return false;
      }
   }
}
