package ivf.forge.wreck;

import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HitMarks;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.IvfSettings;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.humvee.VehicleCatalog;
import ivf.physics.body.BodyHandle;
import ivf.physics.body.BodyState;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.Bmp2Rig;
import ivf.physics.tracks.QmpBmp2Geometry;
import ivf.physics.tracks.QmpTread;
import ivf.physics.tracks.TrackedSpec;
import ivf.physics.vehicle.WheeledVehicle;
import ivf.physics.world.PhysicsWorld;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType.Builder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item.Properties;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VehicleWrecks {
   public static final int LIMIT = 48;
   public static final String BOOK = "ivf_wrecks";
   static final double SAG = 0.14;
   static final double LIGHT_SAG = 0.05;
   static final double TRACKED_SAG = 0.05;
   static final double WHEEL_GONE_SAG = 0.08;
   private static final Logger LOG = LoggerFactory.getLogger("ivf-wrecks");
   private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, "ivf");
   public static final RegistryObject<EntityType<VehicleWreckEntity>> WRECK = ENTITIES.register(
      "vehicle_wreck",
      () -> Builder.of(VehicleWreckEntity::new, MobCategory.MISC)
         .sized(3.0F, 2.0F)
         .fireImmune()
         .clientTrackingRange(10)
         .updateInterval(Integer.MAX_VALUE)
         .build("ivf:vehicle_wreck")
   );
   public static Consumer<VehicleWreckEntity> clientTick = wreck -> {};
   private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, "ivf");
   public static final String ITEM_TAG = "IvfWreckState";
   public static final RegistryObject<Item> WRECK_ITEM = ITEMS.register(
      "vehicle_wreck",
      () -> new Item(new Properties().stacksTo(1)) {
         public Component getName(ItemStack stack) {
            CompoundTag t = stack.getTag() == null ? new CompoundTag() : stack.getTag().getCompound("IvfWreckState").getCompound("IvfWreck");
            String model = t.getString("Model");
            String item = null;
            if (t.getByte("Kind") == 1) {
               for (TrackedSpec s : TrackedSpec.all()) {
                  if (s.entityId().equals(model)) {
                     item = s.itemId();
                  }
               }
            } else {
               for (HumveeVariant v : HumveeVariant.values()) {
                  if (v.id().equals(model)) {
                     item = v.id();
                  }
               }
            }

            return item == null
               ? Component.translatable("item.ivf.vehicle_wreck.unknown")
               : Component.translatable("item.ivf.vehicle_wreck", new Object[]{Component.translatable("item.ivf." + item)});
         }

         public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("item.ivf.vehicle_wreck.help").withStyle(ChatFormatting.GRAY));
         }

         public InteractionResult useOn(UseOnContext c) {
            if (c.getLevel().isClientSide()) {
               return InteractionResult.SUCCESS;
            } else {
               return VehicleWrecks.putDown(c) ? InteractionResult.CONSUME : InteractionResult.FAIL;
            }
         }
      }
   );
   private static final double TOSS_CLEAR = 2.2;
   private static final double TOSS_SPREAD = 2.5;
   private static final double TOSS_DROP = 3.0;

   private VehicleWrecks() {
   }

   public static void register(IEventBus bus) {
      ENTITIES.register(bus);
      ITEMS.register(bus);
   }

   static boolean pickUp(VehicleWreckEntity wreck, Player player) {
      if (!wreck.isRemoved() && wreck.level() instanceof ServerLevel) {
         ItemStack item = new ItemStack((ItemLike)WRECK_ITEM.get());
         item.getOrCreateTag().put("IvfWreckState", wreck.state());
         wreck.discard();
         if (!player.getInventory().add(item)) {
            player.drop(item, false);
         }

         LOG.info("{} took the wreck {} ({}) at {}", new Object[]{player.getGameProfile().getName(), wreck.getUUID(), wreck.model(), wreck.blockPosition()});
         return true;
      } else {
         return false;
      }
   }

   private static boolean putDown(UseOnContext c) {
      if (c.getLevel() instanceof ServerLevel level) {
         ItemStack stack = c.getItemInHand();
         CompoundTag tag = stack.getTag() == null ? null : stack.getTag().getCompound("IvfWreckState");
         VehicleWreckEntity wreck = (VehicleWreckEntity)((EntityType)WRECK.get()).create(level);
         if (tag != null && !tag.isEmpty() && wreck != null && wreck.restore(tag)) {
            double ground = c.getClickedFace() == Direction.UP ? c.getClickLocation().y : c.getClickedPos().relative(c.getClickedFace()).getY();
            wreck.placeAt(c.getClickLocation().x, ground, c.getClickLocation().z, c.getRotation());
            AABB box = wreck.getBoundingBox().deflate(0.05);
            if (level.noCollision(wreck, box) && level.getEntities(wreck, box, e -> e.isAlive() && !(e instanceof ItemEntity) && !e.isSpectator()).isEmpty()) {
               if (place(level, wreck) == null) {
                  return false;
               } else {
                  if (c.getPlayer() == null || !c.getPlayer().getAbilities().instabuild) {
                     stack.shrink(1);
                  }

                  return true;
               }
            } else {
               if (c.getPlayer() != null) {
                  c.getPlayer().displayClientMessage(Component.translatable("message.ivf.wreck_no_room"), true);
               }

               return false;
            }
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public static boolean enabled(Level level) {
      return level instanceof ServerLevel server && IvfSettings.get(server.getServer()).wrecks();
   }

   public static VehicleWreckEntity leave(HumveeEntity vehicle) {
      if (vehicle.level() instanceof ServerLevel level && enabled(level)) {
         try {
            return place(level, wheeled(level, vehicle));
         } catch (RuntimeException var3) {
            LOG.warn("IVF left no wreck of {}: {}", new Object[]{vehicle, var3.toString(), var3});
            return null;
         }
      } else {
         return null;
      }
   }

   public static VehicleWreckEntity leave(Bmp2Entity vehicle) {
      if (vehicle.level() instanceof ServerLevel level && enabled(level)) {
         try {
            return place(level, tracked(level, vehicle));
         } catch (RuntimeException var3) {
            LOG.warn("IVF left no wreck of {}: {}", new Object[]{vehicle, var3.toString(), var3});
            return null;
         }
      } else {
         return null;
      }
   }

   private static VehicleWreckEntity place(ServerLevel level, VehicleWreckEntity wreck) {
      if (!level.addFreshEntity(wreck)) {
         return null;
      } else {
         VehicleWrecks.Book.of(level).add(level, wreck);
         return wreck;
      }
   }

   private static VehicleWreckEntity.Part fallen(ServerLevel level, HumveeEntity v, String key, BodyState s) {
      Vec3 at = s.position();
      if (level.getChunkSource().getChunkNow((int)Math.floor(at.x()) >> 4, (int)Math.floor(at.z()) >> 4) != null) {
         net.minecraft.world.phys.Vec3 from = new net.minecraft.world.phys.Vec3(at.x(), at.y() + 0.2, at.z());
         BlockHitResult hit = level.clip(new ClipContext(from, from.subtract(0.0, 24.0, 0.0), Block.COLLIDER, Fluid.NONE, v));
         if (hit.getType() != Type.MISS && !hit.isInside() && at.y() - hit.getLocation().y > 0.9) {
            at = new Vec3(at.x(), hit.getLocation().y + 0.35, at.z());
         }
      }

      return new VehicleWreckEntity.Part(key, at, s.rotation());
   }

   private static VehicleWreckEntity wheeled(ServerLevel level, HumveeEntity v) {
      VehicleWorld world = VehicleWorld.get(level);
      PhysicsWorld physics = world.physics();
      HumveeRig rig = v.rig();
      WheeledVehicle car = rig.car();
      HumveeVariant variant = v.variant();
      BodyState root = world.root(v);
      ArrayList<VehicleWreckEntity.Part> grounded = new ArrayList<>();
      ArrayList<VehicleWreckEntity.Part> carried = new ArrayList<>();
      double hubZ = 0.0;
      double goneX = 0.0;
      double goneZ = 0.0;
      int hubs = 0;
      int gone = 0;

      for (WheeledVehicle.Wheel wheel : car.wheels()) {
         Vec3 hub = wheel.definition().hub();
         hubZ += hub.z();
         hubs++;
         if (!car.attached(wheel)) {
            goneX += hub.x();
            goneZ += hub.z();
            gone++;
            grounded.add(fallen(level, v, "wheel/" + wheel.definition().id(), physics.state(wheel.body())));
         } else {
            BodyState s = physics.state(wheel.body());
            grounded.add(new VehicleWreckEntity.Part("wheel/" + wheel.definition().id(), s.position(), s.rotation()));
         }
      }

      for (HumveeRig.Door door : rig.doors()) {
         if (!rig.detached(door.spec().mesh())) {
            carried.add(new VehicleWreckEntity.Part("panel/" + door.spec().mesh(), door.spec().pivot(), Quat.IDENTITY));
         } else {
            grounded.add(fallen(level, v, "panel/" + door.spec().mesh(), physics.state(door.body())));
         }
      }

      int damage = 0;
      HumveeWeaponSystem.Weapon weapon = null;
      float yaw = 0.0F;
      if (variant.armed()) {
         if (rig.detachedWeapon(HumveeDamage.Part.GUN) != null) {
            damage |= 1;
         }

         if (rig.detachedWeapon(HumveeDamage.Part.TURRET) != null) {
            damage |= 2;
         }

         for (HumveeDamage.Part part : List.of(HumveeDamage.Part.GUN, HumveeDamage.Part.TURRET)) {
            BodyHandle body = rig.detachedWeapon(part);
            if (body != null) {
               grounded.add(fallen(level, v, "loose/" + part.id, physics.state(body)));
            }
         }

         weapon = v.weaponSystem().installed();
         yaw = v.weaponSystem().snapshot().yaw();
      }

      double sag = (variant.light() ? 0.05 : 0.14) + 0.08 * Math.min(3, gone);
      Quat tilt = tilt(v.getUUID(), variant.light() ? 1.5 : 3.0, 1.2, gone > 0 ? goneX / gone : 0.0, gone > 0 ? goneZ / gone : 0.0);
      double[] size = VehicleCatalog.size(variant.modelId());
      double ground = -variant.rootGround();
      double centre = hubs > 0 ? hubZ / hubs : 0.0;
      float[] box = new float[]{
         (float)(-size[0] / 2.0),
         (float)(ground + sag),
         (float)(centre - size[2] / 2.0),
         (float)(size[0] / 2.0),
         (float)(ground + size[1]),
         (float)(centre + size[2] / 2.0)
      };
      VehicleWreckEntity wreck = new VehicleWreckEntity((EntityType<? extends VehicleWreckEntity>)WRECK.get(), level);
      build(
         wreck, 0, variant.id(), v.livery(), v.kitMask(), damage, weapon, yaw, level, root, "chassis", sag, tilt, grounded, carried, box, v.hitMarks().marks()
      );
      wreck.markings().replace(v.markings().signs());
      return wreck;
   }

   private static VehicleWreckEntity tracked(ServerLevel level, Bmp2Entity v) {
      PhysicsWorld physics = v.assembly().owner().physics();
      Bmp2Rig rig = v.rig();
      TrackedSpec spec = v.spec();
      TrackedSpec.Turret t = spec.turret();
      BodyState hull = physics.state(rig.hull());
      Quat inverse = hull.rotation().conjugate();
      BodyState turret = physics.state(rig.turret());
      Vec3 turretAt = inverse.rotate(turret.position().subtract(hull.position()));
      Quat turretTurn = inverse.multiply(turret.rotation());
      Vec3 gunAt = turretAt.add(turretTurn.rotate(t.pivot()));
      Quat gunTurn = turretTurn.multiply(Quat.axisAngle(Vec3.X, Math.toRadians(-t.depression())));
      ArrayList<VehicleWreckEntity.Part> carried = new ArrayList<>(
         List.of(
            new VehicleWreckEntity.Part("turret", turretAt, turretTurn),
            new VehicleWreckEntity.Part("gun", gunAt, gunTurn),
            new VehicleWreckEntity.Part("barrel", gunAt, gunTurn)
         )
      );
      ArrayList<VehicleWreckEntity.Part> grounded = new ArrayList<>();
      List<VehicleWreckEntity.Part> thrown = v.turretTossed() ? tossed(level, v, hull) : null;
      if (thrown != null) {
         carried.clear();
         grounded.addAll(thrown);
         carried.add(new VehicleWreckEntity.Part("tossed", turretAt, turretTurn));
      }

      QmpTread.Spec tread = spec.gear().tread();
      double ground = Double.MAX_VALUE;
      double front = -Double.MAX_VALUE;
      double back = Double.MAX_VALUE;

      for (Bmp2Rig.Roller r : rig.rollers()) {
         BodyState s = physics.state(r.body());
         grounded.add(new VehicleWreckEntity.Part("roller/" + r.side() + "/" + r.index(), s.position(), s.rotation()));
         Vec3 local = inverse.rotate(s.position().subtract(hull.position()));
         front = Math.max(front, local.z());
         back = Math.min(back, local.z());
         if (r.index() < tread.roadWheels()) {
            ground = Math.min(ground, local.y() - tread.radius()[r.index()] - tread.thickness());
         }
      }

      if (ground == Double.MAX_VALUE) {
         ground = -1.0;
         back = 0.0;
         front = 0.0;
      }

      Quat tilt = tilt(v.getUUID(), 1.4, 0.8, 0.0, 0.0);
      double[] size = spec.size();
      double centre = (front + back) / 2.0;
      double top = thrown != null ? Math.min(ground + size[1], t.ring().y() + 0.2) : ground + size[1];
      float[] box = new float[]{
         (float)(-size[0] / 2.0), (float)(ground + 0.05), (float)(centre - size[2] / 2.0), (float)(size[0] / 2.0), (float)top, (float)(centre + size[2] / 2.0)
      };
      VehicleWreckEntity wreck = new VehicleWreckEntity((EntityType<? extends VehicleWreckEntity>)WRECK.get(), level);
      build(
         wreck,
         1,
         spec.entityId(),
         v.livery(),
         v.kitMask(),
         v.damageMask() & 3,
         null,
         0.0F,
         level,
         hull,
         "hull",
         0.05,
         tilt,
         grounded,
         carried,
         box,
         v.hitMarks().marks()
      );
      wreck.markings().replace(v.markings().signs());
      return wreck;
   }

   private static List<VehicleWreckEntity.Part> tossed(ServerLevel level, Bmp2Entity v, BodyState hull) {
      TrackedSpec spec = v.spec();
      Random random = new Random(v.getUUID().getLeastSignificantBits() ^ v.getUUID().getMostSignificantBits());
      double aside = spec.size()[0] / 2.0 + 2.2 + 2.5 * random.nextDouble();
      double along = 3.0 * random.nextDouble() - 1.5;
      int side = random.nextBoolean() ? 1 : -1;
      Quat turn = Quat.axisAngle(Vec3.Y, (Math.PI * 2) * random.nextDouble())
         .multiply(Quat.axisAngle(Vec3.Z, Math.toRadians((random.nextInt(3) == 0 ? 0 : 180) + 12.0 * random.nextDouble() - 6.0)));
      double low = 0.0;

      for (QmpBmp2Geometry.Solid s : spec.solids()) {
         if (s.group().equals("turret") && s.shape().volume() > 0.02) {
            for (Vec3 p : s.shape().vertices()) {
               low = Math.min(low, turn.rotate(p).y());
            }
         }
      }

      for (int i = 0; i < 2; side = -side) {
         Vec3 at = hull.worldPoint(new Vec3(side * aside, 0.0, along));
         if (level.getChunkSource().getChunkNow((int)Math.floor(at.x()) >> 4, (int)Math.floor(at.z()) >> 4) != null) {
            net.minecraft.world.phys.Vec3 from = new net.minecraft.world.phys.Vec3(at.x(), hull.position().y() + 3.0, at.z());
            BlockHitResult hit = level.clip(new ClipContext(from, from.subtract(0.0, 6.0, 0.0), Block.COLLIDER, Fluid.NONE, v));
            if (hit.getType() != Type.MISS && !hit.isInside()) {
               Vec3 rest = new Vec3(at.x(), hit.getLocation().y - low - 0.05, at.z());
               Vec3 gun = rest.add(turn.rotate(spec.turret().pivot()));
               return List.of(
                  new VehicleWreckEntity.Part("turret", rest, turn),
                  new VehicleWreckEntity.Part("gun", gun, turn),
                  new VehicleWreckEntity.Part("barrel", gun, turn)
               );
            }
         }

         i++;
      }

      return null;
   }

   private static void build(
      VehicleWreckEntity wreck,
      int kind,
      String model,
      HumveeLivery livery,
      int kits,
      int damage,
      HumveeWeaponSystem.Weapon weapon,
      float yaw,
      ServerLevel level,
      BodyState root,
      String rootKey,
      double sag,
      Quat tilt,
      List<VehicleWreckEntity.Part> grounded,
      List<VehicleWreckEntity.Part> carried,
      float[] box,
      List<HitMarks.Mark> marks
   ) {
      Quat rotation = root.rotation().multiply(tilt);
      Vec3 position = root.position().subtract(new Vec3(0.0, sag, 0.0));
      Quat inverse = rotation.conjugate();
      ArrayList<VehicleWreckEntity.Part> parts = new ArrayList<>();
      parts.add(new VehicleWreckEntity.Part(rootKey, Vec3.ZERO, Quat.IDENTITY));

      for (VehicleWreckEntity.Part p : grounded) {
         parts.add(new VehicleWreckEntity.Part(p.key(), inverse.rotate(p.position().subtract(position)), inverse.multiply(p.rotation())));
      }

      parts.addAll(carried);
      wreck.set(kind, model, livery, kits, damage, weapon, yaw, level.getGameTime(), position.x(), position.y(), position.z(), rotation, box, parts, marks);
   }

   static Quat tilt(UUID id, double roll, double pitch, double goneX, double goneZ) {
      long bits = id.getLeastSignificantBits() ^ id.getMostSignificantBits();
      double r = roll * (0.5 + 0.5 * ((bits & 1023L) / 1023.0));
      double p = pitch * (0.4 + 0.6 * ((bits >>> 10 & 1023L) / 1023.0));
      double rollSign = goneX != 0.0 ? -Math.signum(goneX) : ((bits >>> 20 & 1L) == 0L ? 1.0 : -1.0);
      double pitchSign = goneZ != 0.0 ? Math.signum(goneZ) : ((bits >>> 21 & 1L) == 0L ? 1.0 : -1.0);
      return Quat.axisAngle(Vec3.Z, Math.toRadians(r * rollSign)).multiply(Quat.axisAngle(Vec3.X, Math.toRadians(p * pitchSign)));
   }

   static boolean loaded(VehicleWreckEntity wreck) {
      if (!(wreck.level() instanceof ServerLevel level)) {
         return true;
      } else if (wreck.tracked() ? wreck.spec() != null : wreck.variant() != null) {
         return VehicleWrecks.Book.of(level).loaded(level, wreck);
      } else {
         LOG.warn("IVF removes the wreck {} of a model it does not have: {}", wreck.getUUID(), wreck.model());
         return false;
      }
   }

   static void forget(VehicleWreckEntity wreck) {
      if (wreck.level() instanceof ServerLevel level) {
         VehicleWrecks.Book.of(level).forget(wreck.getUUID());
      }
   }

   public static List<UUID> listed(ServerLevel level) {
      return List.copyOf(VehicleWrecks.Book.of(level).order);
   }

   static final class Book extends SavedData {
      static final int EXPIRED_KEPT = 1024;
      final ArrayDeque<UUID> order = new ArrayDeque<>();
      final LinkedHashSet<UUID> expired = new LinkedHashSet<>();

      static VehicleWrecks.Book of(ServerLevel level) {
         return (VehicleWrecks.Book)level.getDataStorage().computeIfAbsent(VehicleWrecks.Book::load, VehicleWrecks.Book::new, "ivf_wrecks");
      }

      static VehicleWrecks.Book load(CompoundTag tag) {
         VehicleWrecks.Book book = new VehicleWrecks.Book();

         for (Tag t : tag.getList("Order", 11)) {
            book.order.add(NbtUtils.loadUUID(t));
         }

         for (Tag t : tag.getList("Expired", 11)) {
            book.expired.add(NbtUtils.loadUUID(t));
         }

         return book;
      }

      public CompoundTag save(CompoundTag tag) {
         ListTag order = new ListTag();

         for (UUID id : this.order) {
            order.add(NbtUtils.createUUID(id));
         }

         tag.put("Order", order);
         ListTag expired = new ListTag();

         for (UUID id : this.expired) {
            expired.add(NbtUtils.createUUID(id));
         }

         tag.put("Expired", expired);
         return tag;
      }

      void add(ServerLevel level, VehicleWreckEntity wreck) {
         this.order.remove(wreck.getUUID());
         this.order.addLast(wreck.getUUID());

         while (this.order.size() > 48) {
            UUID old = this.order.pollFirst();
            if (level.getEntity(old) instanceof VehicleWreckEntity w) {
               level.getServer().tell(new TickTask(level.getServer().getTickCount(), () -> {
                  if (!w.isRemoved()) {
                     w.discard();
                  }
               }));
            } else {
               this.expired.add(old);

               while (this.expired.size() > 1024) {
                  this.expired.remove(this.expired.iterator().next());
               }
            }
         }

         this.setDirty();
      }

      boolean loaded(ServerLevel level, VehicleWreckEntity wreck) {
         if (this.expired.remove(wreck.getUUID())) {
            this.setDirty();
            return false;
         } else {
            if (!this.order.contains(wreck.getUUID())) {
               this.add(level, wreck);
            }

            return true;
         }
      }

      void forget(UUID id) {
         if (this.order.remove(id) | this.expired.remove(id)) {
            this.setDirty();
         }
      }
   }
}
