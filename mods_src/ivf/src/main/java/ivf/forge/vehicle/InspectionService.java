package ivf.forge.vehicle;

import ivf.forge.ForgeGeometry;
import ivf.forge.IvfServerConfig;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeInspectionLayout;
import ivf.humvee.HumveePicker;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.Map.Entry;
import java.util.function.BiConsumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "ivf"
)
public final class InspectionService {
   public static final int INSPECT_TICKS = 50;
   public static final int REPAIR_TICKS = 60;
   public static final int REPLACE_TICKS = 140;
   private static final Map<UUID, InspectionService.Session> SESSIONS = new HashMap<>();
   private static final Map<UUID, InspectionService.Grant> GRANTS = new HashMap<>();
   private static final Map<InspectionService.TraceKey, InspectionService.Trace> TRACES = new LinkedHashMap<>();
   private static final Map<InspectionService.TraceKey, InspectionService.TrackedTrace> TRACKED = new LinkedHashMap<>();
   public static BiConsumer<ServerPlayer, Object> replays = (player, message) -> {};
   private static final Map<HumveeEntity, InspectionService.Crew> CREW = new WeakHashMap<>();
   public static final int ITEM_TAG_BUDGET = 1024;
   public static final int ITEM_ENTRY_BUDGET = 384;

   private InspectionService() {
   }

   public static InspectionNetwork.View view(HumveeEntity v) {
      InspectionService.Crew cached = CREW.get(v);
      long now = v.level().getGameTime();
      if (cached != null && cached.tick() == now) {
         return new InspectionNetwork.View(
            VehicleWorld.get(v.level()).inspectionState(v), v.damageState().snapshot(), WeaponPersistence.save(v.weaponSystem()), cached.crew(), 0
         );
      } else {
         LinkedHashMap<Integer, CompoundTag> crew = new LinkedHashMap<>();

         for (Entity passenger : v.getPassengers()) {
            if (passenger instanceof Player p) {
               Integer seat = v.seatMap().get(p.getUUID());
               if (seat != null) {
                  CompoundTag tag = NbtUtils.writeGameProfile(new CompoundTag(), p.getGameProfile());
                  tag.putUUID("UUID", p.getUUID());
                  tag.putFloat("BodyYaw", p.yBodyRot - v.getYRot());
                  tag.putFloat("HeadYaw", p.yHeadRot - v.getYRot());
                  tag.putFloat("Pitch", p.getXRot());
                  tag.putInt("Age", p.tickCount);
                  tag.putBoolean("LeftHanded", p.getMainArm() == HumanoidArm.LEFT);
                  tag.putBoolean("Standing", seat == v.variant().gunnerSeat() && !v.variant().seatedGunner());
                  int parts = 0;

                  for (PlayerModelPart part : PlayerModelPart.values()) {
                     if (p.isModelPartShown(part)) {
                        parts |= part.getMask();
                     }
                  }

                  tag.putInt("ModelParts", parts);
                  ListTag equipment = new ListTag();

                  for (EquipmentSlot slot : EquipmentSlot.values()) {
                     CompoundTag item = appearance(p.getItemBySlot(slot));
                     item.putString("Slot", slot.getName());
                     equipment.add(item);
                  }

                  tag.put("Equipment", equipment);
                  crew.put(seat, tag);
               }
            }
         }

         CREW.put(v, new InspectionService.Crew(now, crew));
         return new InspectionNetwork.View(
            VehicleWorld.get(v.level()).inspectionState(v), v.damageState().snapshot(), WeaponPersistence.save(v.weaponSystem()), crew, 0
         );
      }
   }

   public static CompoundTag appearance(ItemStack stack) {
      CompoundTag item = new CompoundTag();
      if (stack.isEmpty()) {
         return stack.save(item);
      } else {
         item.putString("id", ForgeRegistries.ITEMS.getKey(stack.getItem()).toString());
         item.putByte("Count", (byte)1);
         CompoundTag tag = stack.getTag();
         if (tag == null) {
            return item;
         } else if (bytes(tag) <= 1024) {
            item.put("tag", tag.copy());
            return item;
         } else {
            CompoundTag slim = new CompoundTag();
            int total = 0;

            for (String key : tag.getAllKeys()) {
               Tag entry = tag.get(key);
               int size = bytes(entry) + key.length() + 3;
               if (size <= 384 && total + size <= 1024) {
                  slim.put(key, entry.copy());
                  total += size;
               }
            }

            if (!slim.isEmpty()) {
               item.put("tag", slim);
            }

            return item;
         }
      }
   }

   public static int bytes(Tag tag) {
      DataOutputStream out = new DataOutputStream(OutputStream.nullOutputStream());

      try {
         tag.write(out);
      } catch (IOException var3) {
         throw new UncheckedIOException(var3);
      }

      return out.size();
   }

   public static void beginHit(LivingEntity shooter, long shot, HumveeEntity v) {
      InspectionService.Trace t = trace(shooter, shot, v);
      if (t != null && t.before == null) {
         t.before = v.damageState().snapshot();
         t.lastView = view(v);
         t.crew.putAll(t.lastView.crew());
      }
   }

   private static ServerPlayer reported(LivingEntity shooter, Entity v) {
      return shooter instanceof ServerPlayer p && p.getRootVehicle() != v && !v.getPassengers().stream().anyMatch(p::isAlliedTo) ? p : null;
   }

   private static InspectionService.Trace trace(LivingEntity shooter, long shot, HumveeEntity v) {
      ServerPlayer p = reported(shooter, v);
      if (p == null) {
         return null;
      } else {
         InspectionService.TraceKey key = new InspectionService.TraceKey(p.getUUID(), shot, v.getUUID());
         return !TRACES.containsKey(key) && TRACES.size() >= 128 ? null : TRACES.computeIfAbsent(key, k -> new InspectionService.Trace(p, v, shot));
      }
   }

   private static InspectionService.TrackedTrace trace(LivingEntity shooter, long shot, Bmp2Entity v) {
      ServerPlayer p = reported(shooter, v);
      if (p == null) {
         return null;
      } else {
         InspectionService.TraceKey key = new InspectionService.TraceKey(p.getUUID(), shot, v.getUUID());
         return !TRACKED.containsKey(key) && TRACKED.size() >= 128 ? null : TRACKED.computeIfAbsent(key, k -> new InspectionService.TrackedTrace(p, v, shot));
      }
   }

   private static double[] wear(Bmp2Entity v) {
      TrackedBallistics.Module[] modules = TrackedBallistics.Module.values();
      double[] result = new double[modules.length];

      for (TrackedBallistics.Module m : modules) {
         int bit = TrackedBallistics.bit(m);
         result[m.ordinal()] = bit == 0
            ? 1.0
            : ((v.damageMask() & bit) != 0 ? 0.0 : Math.max(0.0, Math.min(1.0, 1.0 - v.moduleDamage(m) / TrackedBallistics.threshold(v.spec(), m))));
      }

      return result;
   }

   private static Vec3 hullLocal(Bmp2Entity v, Vec3 point) {
      BodyState hull = v.hullPose();
      return hull.rotation().conjugate().rotate(point.subtract(hull.position()));
   }

   public static void beginTrackedHit(LivingEntity shooter, long shot, Bmp2Entity v) {
      InspectionService.TrackedTrace t = trace(shooter, shot, v);
      if (t != null && t.damageBefore < 0) {
         t.damageBefore = v.damageMask();
         t.wearBefore = wear(v);
      }
   }

   public static void hitTracked(
      LivingEntity shooter, long shot, Bmp2Entity v, Vec3 start, Vec3 point, TrackedBallistics.Module module, ArmorBallistics.Outcome outcome
   ) {
      InspectionService.TrackedTrace t = trace(shooter, shot, v);
      if (t != null && !v.isRemoved()) {
         if (t.damageBefore < 0) {
            t.damageBefore = v.damageMask();
            t.wearBefore = wear(v);
         }

         if (t.points.isEmpty()) {
            t.points.add(new InspectionNetwork.Impact(near(hullLocal(v, start), hullLocal(v, point)), -1, -1));
         }

         if (t.points.size() < 31) {
            t.points.add(new InspectionNetwork.Impact(hullLocal(v, point), module == null ? -1 : module.ordinal(), outcome.ordinal()));
         }
      }
   }

   public static void hitTrackedCrew(LivingEntity shooter, long shot, Bmp2Entity v, int seat, Vec3 start, Vec3 point) {
      InspectionService.TrackedTrace t = trace(shooter, shot, v);
      if (t != null && !v.isRemoved() && seat >= 0 && seat < 64) {
         if (t.points.isEmpty()) {
            t.points.add(new InspectionNetwork.Impact(near(hullLocal(v, start), hullLocal(v, point)), -1, -1));
         }

         if (t.points.size() < 31) {
            t.points.add(new InspectionNetwork.Impact(hullLocal(v, point), -1, ArmorBallistics.Outcome.PENETRATE.ordinal(), seat));
         }
      }
   }

   static InspectionNetwork.TrackedReplay trackedReplay(Bmp2Entity v, long shot, List<InspectionNetwork.Impact> path, int damageBefore, double[] wearBefore) {
      double[] now = wear(v);
      ArrayList<Float> integrity = new ArrayList<>();
      int affected = 0;

      for (TrackedBallistics.Module m : TrackedBallistics.Module.values()) {
         float value = v.isRemoved() ? 0.0F : (float)now[m.ordinal()];
         integrity.add(value);
         if (wearBefore != null && value < wearBefore[m.ordinal()] - 1.0E-6) {
            affected |= TrackedBallistics.bit(m);
         }
      }

      int damage = v.isRemoved() ? 63 : v.damageMask();
      if (damageBefore >= 0) {
         affected |= damage & ~damageBefore;
      }

      int seats = 0;

      for (int s : v.seatMap().values()) {
         if (s >= 0 && s < 31) {
            seats |= 1 << s;
         }
      }

      return new InspectionNetwork.TrackedReplay(
         v.spec().entityId(), (float)v.aimYaw(), (float)v.aimElevation(), damage, integrity, seats, affected & 63, shot, path
      );
   }

   private static void send(ServerPlayer p, InspectionNetwork.Message m) {
      if (m.mode() == 3) {
         replays.accept(p, m);
      }

      InspectionNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), m);
   }

   private static void send(ServerPlayer p, InspectionNetwork.TrackedReplay m) {
      replays.accept(p, m);
      InspectionNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), m);
   }

   private static void cancel(ServerPlayer p) {
      SESSIONS.remove(p.getUUID());
      send(p, new InspectionNetwork.Message(5, null, 0, 0, -1, 0L, List.of()));
   }

   public static void intent(ServerPlayer p, InspectionNetwork.Action a) {
      if (a.kind() == 3) {
         cancel(p);
      } else if (p.level().getEntity(a.entity()) instanceof HumveeEntity v && v.getUUID().equals(a.uuid()) && valid(p, v, a.kind(), a.part())) {
         long now = p.level().getGameTime();
         if (a.kind() == 2) {
            InspectionService.Grant g = GRANTS.get(p.getUUID());
            if (g != null && g.level() == p.level() && g.vehicle().equals(v.getUUID()) && g.until() >= now) {
               send(p, new InspectionNetwork.Message(2, view(v), 0, 0, -1, 0L, List.of()));
            }
         } else {
            InspectionService.Session s = SESSIONS.get(p.getUUID());
            if (s == null || s.vehicle != v || s.kind != a.kind() || s.part != a.part()) {
               s = new InspectionService.Session(p, v, a.kind(), a.part(), now);
               SESSIONS.put(p.getUUID(), s);
            }

            s.pulse = now;
         }
      } else {
         cancel(p);
      }
   }

   public static boolean valid(ServerPlayer p, HumveeEntity v, int kind, int part) {
      if (!p.isAlive() || p.isSpectator() || p.isPassenger() || v.isRemoved() || p.level() != v.level() || !VehicleRegistry.isWrench(p.getMainHandItem())) {
         return false;
      } else if (kind == 2) {
         return p.distanceToSqr(v) < 100.0;
      } else if (kind == 0) {
         return VehicleInteraction.target(v, p, false) != null;
      } else if (part >= 0 && part < HumveeDamage.Part.values().length && !(Math.abs(v.rig().speed()) > 0.3)) {
         HumveeDamage.Part module = HumveeDamage.Part.values()[part];
         if (!ru.front.field.Service.can(p, v, module)) return false;
         Vec3 anchor = HumveeInspectionLayout.anchor(v.variant(), module);
         InspectionService.Grant grant = GRANTS.get(p.getUUID());
         if (anchor != null
            && grant != null
            && grant.level() == p.level()
            && grant.vehicle().equals(v.getUUID())
            && grant.until() >= p.level().getGameTime()
            && (!(v.damageState().integrity(module) >= 1.0) || (v.damageState().puncturedMask() & module.bit()) != 0)) {
            if (module == HumveeDamage.Part.GUN && v.damageState().broken(HumveeDamage.Part.TURRET)) {
               return false;
            } else {
               Vec3 point = VehicleWorld.get(v.level()).root(v).worldPoint(anchor);
               Vec3 eye = ForgeGeometry.physics(p.getEyePosition());
               Vec3 look = ForgeGeometry.physics(p.getLookAngle());
               Vec3 delta = point.subtract(eye);
               double along = delta.dot(look);
               if (!(along < 0.0) && !(along > Math.min(4.5, p.getEntityReach())) && !(delta.subtract(look.multiply(along)).length() > 0.85)) {
                  net.minecraft.world.phys.Vec3 end = p.getEyePosition().add(p.getLookAngle().scale(along));
                  BlockHitResult block = p.level().clip(new ClipContext(p.getEyePosition(), end, Block.COLLIDER, Fluid.NONE, p));
                  if (block.getType() != Type.MISS && p.getEyePosition().distanceTo(block.getLocation()) < along - 0.05) {
                     return false;
                  } else {
                     for (HumveeEntity other : p.level()
                        .getEntitiesOfClass(HumveeEntity.class, new AABB(p.getEyePosition(), end).inflate(1.0), e -> e != v && !e.isRemoved())) {
                        HumveePicker.Hit hit = VehicleWorld.get(p.level()).pick(other, eye, point, false);
                        if (hit != null) {
                           return false;
                        }
                     }

                     return true;
                  }
               } else {
                  return false;
               }
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static int cost(HumveeEntity v, HumveeDamage.Part part) {
      return (int)Math.ceil((v.damageState().broken(part) ? 6 : 2) * IvfServerConfig.get(IvfServerConfig.REPAIR_COST_SCALE));
   }

   private static int iron(ServerPlayer p) {
      int count = 0;

      for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
         if (p.getInventory().getItem(i).is(Items.IRON_INGOT)) {
            count += p.getInventory().getItem(i).getCount();
         }
      }

      return count;
   }

   private static void consume(ServerPlayer p, int count) {
      for (int i = 0; i < p.getInventory().getContainerSize() && count > 0; i++) {
         ItemStack stack = p.getInventory().getItem(i);
         if (stack.is(Items.IRON_INGOT)) {
            int used = Math.min(count, stack.getCount());
            stack.shrink(used);
            count -= used;
         }
      }

      p.getInventory().setChanged();
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void tick(LevelTickEvent event) {
      if (event.phase == Phase.END && event.level instanceof ServerLevel level) {
         long var15 = level.getGameTime();

         for (InspectionService.Session s : List.copyOf(SESSIONS.values())) {
            if (s.player.level() == level) {
               if (var15 - s.pulse <= 8L && valid(s.player, s.vehicle, s.kind, s.part)) {
                  HumveeDamage.Part part = s.part < 0 ? null : HumveeDamage.Part.values()[s.part];
                  int total = s.kind == 0 ? 50 : (s.vehicle.damageState().broken(part) ? 140 : 60);
                  int elapsed = (int)Math.min((long)total, var15 - s.start);
                  if (elapsed >= total) {
                     SESSIONS.remove(s.player.getUUID());
                     if (s.kind == 0) {
                        GRANTS.put(s.player.getUUID(), new InspectionService.Grant(level, s.vehicle.getUUID(), var15 + 6000L));
                        send(s.player, new InspectionNetwork.Message(1, view(s.vehicle), total, total, -1, 0L, List.of()));
                     } else {
                        int cost = cost(s.vehicle, part);
                        if (!s.player.getAbilities().instabuild && iron(s.player) < cost) {
                           cancel(s.player);
                           s.player.displayClientMessage(Component.translatable("message.ivf.repair_materials", new Object[]{cost}), true);
                        } else {
                           net.minecraft.world.item.Item replacement = ru.front.field.Service.replacement(s.vehicle, part);
                           ru.front.field.ScrapWheel.preserve(s.vehicle, part);
                           VehicleWorld.get(level).repair(s.vehicle, part);
                           ru.front.field.Service.consume(s.player, replacement);
                           ru.front.field.Fleet.serviced(s.vehicle, part, 1.0);
                           if (!s.player.getAbilities().instabuild) {
                              consume(s.player, cost);
                           }

                           send(s.player, new InspectionNetwork.Message(4, view(s.vehicle), total, total, s.part, 0L, List.of()));
                        }
                     }
                  } else if (elapsed % 5 == 0) {
                     send(s.player, new InspectionNetwork.Message(0, null, elapsed, total, s.part, 0L, List.of()));
                  }
               } else {
                  cancel(s.player);
               }
            }
         }

         for (Entry<InspectionService.TraceKey, InspectionService.Trace> entry : List.copyOf(TRACES.entrySet())) {
            InspectionService.Trace trace = entry.getValue();
            if (trace.vehicle.level() == level) {
               TRACES.remove(entry.getKey());
               if (trace.player.isAlive() && trace.player.level() == level && !trace.points.isEmpty()) {
                  InspectionNetwork.View data = trace.vehicle.isRemoved() ? trace.lastView : view(trace.vehicle);
                  int affected = 0;
                  if (trace.before != null) {
                     double[] a = trace.before.energy();
                     double[] b = data.damage().energy();

                     for (HumveeDamage.Part part : HumveeDamage.Part.values()) {
                        if (b[part.ordinal()] > a[part.ordinal()]
                           || ((data.damage().broken() & ~trace.before.broken() | data.damage().punctured() & ~trace.before.punctured()) & part.bit()) != 0) {
                           affected |= part.bit();
                        }
                     }
                  }

                  LinkedHashMap<Integer, CompoundTag> crew = new LinkedHashMap<>(data.crew());
                  trace.crew.forEach(crew::putIfAbsent);
                  send(
                     trace.player,
                     new InspectionNetwork.Message(
                        3, new InspectionNetwork.View(data.state(), data.damage(), data.ammunition(), crew, affected), 0, 0, -1, trace.shot, trace.points
                     )
                  );
               }
            }
         }

         for (Entry<InspectionService.TraceKey, InspectionService.TrackedTrace> entryx : List.copyOf(TRACKED.entrySet())) {
            InspectionService.TrackedTrace trace = entryx.getValue();
            if (trace.vehicle.level() == level) {
               TRACKED.remove(entryx.getKey());
               if (trace.player.isAlive() && trace.player.level() == level && !trace.points.isEmpty()) {
                  send(trace.player, trackedReplay(trace.vehicle, trace.shot, trace.points, trace.damageBefore, trace.wearBefore));
               }
            }
         }

         GRANTS.entrySet().removeIf(e -> e.getValue().level() == level && e.getValue().until() < var15);
      }
   }

   public static void hit(LivingEntity shooter, long shot, HumveeEntity v, Vec3 start, Vec3 point, HumveeDamage.Part part, ArmorBallistics.Outcome outcome) {
      InspectionService.Trace trace = trace(shooter, shot, v);
      if (trace != null) {
         BodyState root = VehicleWorld.get(v.level()).root(v);
         trace.lastView = view(v);
         if (trace.points.isEmpty()) {
            trace.points
               .add(
                  new InspectionNetwork.Impact(
                     near(
                        root.rotation().conjugate().rotate(start.subtract(root.position())),
                        root.rotation().conjugate().rotate(point.subtract(root.position()))
                     ),
                     -1,
                     -1
                  )
               );
         }

         if (trace.points.size() < 31) {
            trace.points
               .add(
                  new InspectionNetwork.Impact(
                     root.rotation().conjugate().rotate(point.subtract(root.position())), part == null ? -1 : part.ordinal(), outcome.ordinal()
                  )
               );
         }
      }
   }

   public static void hitCrew(LivingEntity shooter, long shot, HumveeEntity v, int seat, Vec3 start, Vec3 point) {
      InspectionService.Trace trace = trace(shooter, shot, v);
      if (trace != null) {
         BodyState root = VehicleWorld.get(v.level()).root(v);
         Quat inverse = root.rotation().conjugate();
         if (trace.lastView == null) {
            trace.lastView = view(v);
         }

         trace.lastView.crew().forEach(trace.crew::putIfAbsent);
         if (trace.points.isEmpty()) {
            trace.points
               .add(
                  new InspectionNetwork.Impact(near(inverse.rotate(start.subtract(root.position())), inverse.rotate(point.subtract(root.position()))), -1, -1)
               );
         }

         if (trace.points.size() < 31 && seat >= 0 && seat < 64) {
            trace.points
               .add(new InspectionNetwork.Impact(inverse.rotate(point.subtract(root.position())), -1, ArmorBallistics.Outcome.PENETRATE.ordinal(), seat));
         }
      }
   }

   public static void endShot(LivingEntity shooter, long shot, Vec3 point) {
      for (InspectionService.Trace t : TRACES.values()) {
         if (t.shot == shot && t.player == shooter && !t.vehicle.isRemoved() && !t.points.isEmpty() && t.points.size() < 32) {
            BodyState root = VehicleWorld.get(t.vehicle.level()).root(t.vehicle);
            Vec3 local = root.rotation().conjugate().rotate(point.subtract(root.position()));
            t.points.add(new InspectionNetwork.Impact(near(local, t.points.get(t.points.size() - 1).point()), -1, -1));
         }
      }

      for (InspectionService.TrackedTrace tx : TRACKED.values()) {
         if (tx.shot == shot && tx.player == shooter && !tx.vehicle.isRemoved() && !tx.points.isEmpty() && tx.points.size() < 32) {
            tx.points.add(new InspectionNetwork.Impact(near(hullLocal(tx.vehicle, point), tx.points.get(tx.points.size() - 1).point()), -1, -1));
         }
      }
   }

   private static Vec3 near(Vec3 point, Vec3 anchor) {
      Vec3 delta = point.subtract(anchor);
      double length = delta.length();
      return length > 8.0 ? anchor.add(delta.multiply(8.0 / length)) : point;
   }

   @SubscribeEvent
   public static void unload(Unload event) {
      SESSIONS.values().removeIf(s -> s.vehicle.level() == event.getLevel());
      TRACES.values().removeIf(s -> s.vehicle.level() == event.getLevel());
      TRACKED.values().removeIf(s -> s.vehicle.level() == event.getLevel());
      GRANTS.values().removeIf(g -> g.level() == event.getLevel());
   }

   @SubscribeEvent
   public static void logout(PlayerLoggedOutEvent e) {
      SESSIONS.remove(e.getEntity().getUUID());
      GRANTS.remove(e.getEntity().getUUID());
      TRACES.values().removeIf(t -> t.player == e.getEntity());
      TRACKED.values().removeIf(t -> t.player == e.getEntity());
   }

   private record Crew(long tick, Map<Integer, CompoundTag> crew) {
   }

   private record Grant(ServerLevel level, UUID vehicle, long until) {
   }

   private static final class Session {
      final ServerPlayer player;
      final HumveeEntity vehicle;
      final int kind;
      final int part;
      final long start;
      long pulse;

      Session(ServerPlayer p, HumveeEntity v, int k, int part, long tick) {
         this.player = p;
         this.vehicle = v;
         this.kind = k;
         this.part = part;
         this.start = this.pulse = tick;
      }
   }

   private static final class Trace {
      final ServerPlayer player;
      final HumveeEntity vehicle;
      final long shot;
      final List<InspectionNetwork.Impact> points = new ArrayList<>();
      InspectionNetwork.View lastView;
      HumveeDamage.Snapshot before;
      final Map<Integer, CompoundTag> crew = new LinkedHashMap<>();

      Trace(ServerPlayer p, HumveeEntity v, long s) {
         this.player = p;
         this.vehicle = v;
         this.shot = s;
      }
   }

   private record TraceKey(UUID player, long shot, UUID vehicle) {
   }

   private static final class TrackedTrace {
      final ServerPlayer player;
      final Bmp2Entity vehicle;
      final long shot;
      final List<InspectionNetwork.Impact> points = new ArrayList<>();
      int damageBefore = -1;
      double[] wearBefore;

      TrackedTrace(ServerPlayer p, Bmp2Entity v, long s) {
         this.player = p;
         this.vehicle = v;
         this.shot = s;
      }
   }
}
