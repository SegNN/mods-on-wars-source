package ivf.forge.wreck;

import ivf.forge.vehicle.HitMarks;
import ivf.forge.vehicle.VehicleMarkings;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeSpec;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.math.Quat;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;

public final class VehicleWreckEntity extends Entity implements IEntityAdditionalSpawnData, VehicleMarkings.Carrier {
   public static final int WHEELED = 0;
   public static final int TRACKED = 1;
   public static final int GUN_GONE = 1;
   public static final int TURRET_GONE = 2;
   public static final String RIG = "w";
   static final String TAG = "IvfWreck";
   public static final String TOSSED = "tossed";
   private Boolean tossed;
   private int kind;
   private String model = "";
   private HumveeLivery livery = HumveeLivery.GREEN;
   private int kits;
   private int damage;
   private HumveeWeaponSystem.Weapon weapon;
   private float weaponYaw;
   private long born;
   private long brokeAt;
   private Quat rotation = Quat.IDENTITY;
   private float[] box;
   private List<VehicleWreckEntity.Part> parts = List.of();
   private final HitMarks marks = new HitMarks();
   private boolean checked;
   private String[] markBodies;
   private final VehicleMarkings signs = new VehicleMarkings();
   private List<VehicleWreckEntity.Part> spreadOf;
   private double spread;

   public boolean turretTossed() {
      if (this.tossed == null) {
         this.tossed = this.parts.stream().anyMatch(p -> p.key().equals("tossed"));
      }

      return this.tossed;
   }

   public VehicleWreckEntity(EntityType<? extends VehicleWreckEntity> type, Level level) {
      super(type, level);
      this.noPhysics = true;
      this.setNoGravity(true);
   }

   void set(
      int kind,
      String model,
      HumveeLivery livery,
      int kits,
      int damage,
      HumveeWeaponSystem.Weapon weapon,
      float weaponYaw,
      long born,
      double x,
      double y,
      double z,
      Quat rotation,
      float[] box,
      List<VehicleWreckEntity.Part> parts,
      List<HitMarks.Mark> marks
   ) {
      this.kind = kind;
      this.model = model;
      this.livery = livery;
      this.kits = kits;
      this.damage = damage;
      this.weapon = weapon;
      this.weaponYaw = weaponYaw;
      this.born = born;
      this.brokeAt = WreckExpiry.now();
      this.rotation = quat((float)rotation.x(), (float)rotation.y(), (float)rotation.z(), (float)rotation.w());
      this.box = (float[])box.clone();
      ArrayList<VehicleWreckEntity.Part> held = new ArrayList<>(parts.size());

      for (VehicleWreckEntity.Part p : parts) {
         held.add(
            new VehicleWreckEntity.Part(
               p.key(),
               new Vec3((float)p.position().x(), (float)p.position().y(), (float)p.position().z()),
               quat((float)p.rotation().x(), (float)p.rotation().y(), (float)p.rotation().z(), (float)p.rotation().w())
            )
         );
      }

      this.parts = List.copyOf(held);
      this.tossed = null;
      this.marks.replace(marks);
      Vec3 heading = this.rotation.rotate(Vec3.Z);
      this.setYRot((float)Math.toDegrees(Math.atan2(-heading.x(), heading.z())));
      this.setPos(x, y, z);
      this.xo = this.xOld = x;
      this.yo = this.yOld = y;
      this.zo = this.zOld = z;
   }

   public int kind() {
      return this.kind;
   }

   public boolean tracked() {
      return this.kind == 1;
   }

   public String model() {
      return this.model;
   }

   public HumveeVariant variant() {
      for (HumveeVariant v : HumveeVariant.values()) {
         if (v.id().equals(this.model)) {
            return v;
         }
      }

      return null;
   }

   public TrackedSpec spec() {
      for (TrackedSpec s : TrackedSpec.all()) {
         if (s.entityId().equals(this.model)) {
            return s;
         }
      }

      return null;
   }

   public HumveeLivery livery() {
      return this.livery;
   }

   public int kitMask() {
      return this.kits;
   }

   public int damage() {
      return this.damage;
   }

   public HumveeWeaponSystem.Weapon weapon() {
      return this.weapon;
   }

   public float weaponYaw() {
      return this.weaponYaw;
   }

   public long born() {
      return this.born;
   }

   public long brokeAt() {
      return this.brokeAt;
   }

   public Quat rootRotation() {
      return this.rotation;
   }

   public List<VehicleWreckEntity.Part> parts() {
      return this.parts;
   }

   public float[] box() {
      return this.box == null ? null : (float[])this.box.clone();
   }

   @Override
   public HitMarks hitMarks() {
      return this.marks;
   }

   @Override
   public VehicleMarkings markings() {
      return this.signs;
   }

   @Override
   public String hitMarkBody(int body) {
      if (this.markBodies == null) {
         ArrayList<String> list = new ArrayList<>();
         if (this.tracked()) {
            list.add("w/hull");
            list.add("w/turret");
         } else {
            HumveeVariant v = this.variant();
            list.add("w/chassis");
            list.add("w/chassis");
            if (v != null) {
               for (HumveeSpec.Panel p : v.panels()) {
                  list.add("w/panel/" + p.mesh());
               }
            }
         }

         this.markBodies = list.toArray(String[]::new);
      }

      return body >= 0 && body < this.markBodies.length ? this.markBodies[body] : null;
   }

   protected void defineSynchedData() {
   }

   public void tick() {
      if (this.level().isClientSide) {
         VehicleWrecks.clientTick.accept(this);
      } else if (!this.checked) {
         this.checked = true;
         if (!VehicleWrecks.loaded(this)) {
            this.discard();
         } else {
            WreckExpiry.tick(this, this.brokeAt, true);
         }
      } else {
         WreckExpiry.tick(this, this.brokeAt, false);
      }
   }

   public boolean hurt(DamageSource source, float amount) {
      if (this.level().isClientSide
         || this.isRemoved()
         || !(
            source.getEntity() instanceof Player player
               && source.getDirectEntity() == player
               && source.is(DamageTypes.PLAYER_ATTACK)
               && VehicleRegistry.isWrench(player.getMainHandItem())
         )) {
         return false;
      } else if (!player.isShiftKeyDown()) {
         player.displayClientMessage(Component.translatable("message.ivf.wreck_pickup_hint"), true);
         return false;
      } else {
         return VehicleWrecks.pickUp(this, player);
      }
   }

   public boolean isPickable() {
      return !this.isRemoved();
   }

   public boolean canBeCollidedWith() {
      return true;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean ignoreExplosion() {
      return true;
   }

   public boolean displayFireAnimation() {
      return false;
   }

   protected boolean canAddPassenger(Entity passenger) {
      return false;
   }

   protected boolean canRide(Entity vehicle) {
      return false;
   }

   public InteractionResult interact(Player player, InteractionHand hand) {
      return InteractionResult.PASS;
   }

   public boolean shouldRenderAtSqrDistance(double distance) {
      return distance < 36864.0;
   }

   public void remove(RemovalReason reason) {
      super.remove(reason);
      if (!this.level().isClientSide && reason.shouldDestroy()) {
         VehicleWrecks.forget(this);
      }
   }

   protected AABB makeBoundingBox() {
      if (this.box != null && this.rotation != null) {
         Vec3 c = this.rotation.rotate(new Vec3((this.box[0] + this.box[3]) / 2.0F, (this.box[1] + this.box[4]) / 2.0F, (this.box[2] + this.box[5]) / 2.0F));
         double hx = (this.box[3] - this.box[0]) / 2.0F;
         double hy = (this.box[4] - this.box[1]) / 2.0F;
         double hz = (this.box[5] - this.box[2]) / 2.0F;
         Vec3 ax = this.rotation.rotate(new Vec3(hx, 0.0, 0.0));
         Vec3 ay = this.rotation.rotate(new Vec3(0.0, hy, 0.0));
         Vec3 az = this.rotation.rotate(new Vec3(0.0, 0.0, hz));
         double ex = Math.max(Math.abs(ax.x()), Math.max(Math.abs(ay.x()), Math.abs(az.x())));
         double ez = Math.max(Math.abs(ax.z()), Math.max(Math.abs(ay.z()), Math.abs(az.z())));
         double ey = Math.abs(ax.y()) + Math.abs(ay.y()) + Math.abs(az.y());
         return new AABB(
            this.getX() + c.x() - ex,
            this.getY() + c.y() - ey,
            this.getZ() + c.z() - ez,
            this.getX() + c.x() + ex,
            this.getY() + c.y() + ey,
            this.getZ() + c.z() + ez
         );
      } else {
         return super.makeBoundingBox();
      }
   }

   public AABB getBoundingBoxForCulling() {
      if (this.spreadOf != this.parts) {
         double far = 0.0;

         for (VehicleWreckEntity.Part p : this.parts) {
            far = Math.max(far, p.position().length());
         }

         this.spread = Math.min(40.0, far);
         this.spreadOf = this.parts;
      }

      return this.getBoundingBox().inflate(Math.max(this.turretTossed() ? 9.0 : 2.5, this.spread));
   }

   protected void addAdditionalSaveData(CompoundTag tag) {
      CompoundTag t = new CompoundTag();
      t.putByte("Kind", (byte)this.kind);
      t.putString("Model", this.model);
      t.putString("Livery", this.livery.name());
      t.putInt("Kits", this.kits);
      t.putInt("Damage", this.damage);
      if (this.weapon != null) {
         t.putString("Weapon", this.weapon.name());
      }

      t.putFloat("WeaponYaw", this.weaponYaw);
      t.putLong("Born", this.born);
      t.putLong("BrokeAt", this.brokeAt);
      t.put("Rotation", floats((float)this.rotation.x(), (float)this.rotation.y(), (float)this.rotation.z(), (float)this.rotation.w()));
      if (this.box != null) {
         t.put("Box", floats(this.box));
      }

      ListTag list = new ListTag();

      for (VehicleWreckEntity.Part p : this.parts) {
         CompoundTag e = new CompoundTag();
         e.putString("Key", p.key());
         e.put(
            "Pose",
            floats(
               (float)p.position().x(),
               (float)p.position().y(),
               (float)p.position().z(),
               (float)p.rotation().x(),
               (float)p.rotation().y(),
               (float)p.rotation().z(),
               (float)p.rotation().w()
            )
         );
         list.add(e);
      }

      t.put("Parts", list);
      tag.put("IvfWreck", t);
      this.marks.save(tag);
      this.signs.save(tag);
   }

   protected void readAdditionalSaveData(CompoundTag tag) {
      CompoundTag t = tag.getCompound("IvfWreck");
      this.kind = t.getByte("Kind") == 1 ? 1 : 0;
      this.model = t.getString("Model");
      this.kits = t.getInt("Kits");
      this.damage = t.getInt("Damage");
      this.livery = HumveeLivery.GREEN;

      for (HumveeLivery l : HumveeLivery.values()) {
         if (l.name().equals(t.getString("Livery"))) {
            this.livery = l;
         }
      }

      this.weapon = null;
      if (t.contains("Weapon", 8)) {
         for (HumveeWeaponSystem.Weapon w : HumveeWeaponSystem.Weapon.values()) {
            if (w.name().equals(t.getString("Weapon"))) {
               this.weapon = w;
            }
         }
      }

      this.weaponYaw = t.getFloat("WeaponYaw");
      this.born = t.getLong("Born");
      this.brokeAt = WreckExpiry.read(t, "BrokeAt");
      ListTag q = t.getList("Rotation", 5);
      this.rotation = q.size() == 4 ? quat(q.getFloat(0), q.getFloat(1), q.getFloat(2), q.getFloat(3)) : Quat.IDENTITY;
      ListTag b = t.getList("Box", 5);
      if (b.size() == 6) {
         this.box = new float[6];

         for (int i = 0; i < 6; i++) {
            this.box[i] = b.getFloat(i);
         }
      } else {
         this.box = null;
      }

      ArrayList<VehicleWreckEntity.Part> read = new ArrayList<>();
      ListTag list = t.getList("Parts", 10);

      for (int i = 0; i < list.size(); i++) {
         CompoundTag e = list.getCompound(i);
         ListTag p = e.getList("Pose", 5);
         if (p.size() == 7 && !e.getString("Key").isEmpty()) {
            read.add(
               new VehicleWreckEntity.Part(
                  e.getString("Key"),
                  new Vec3(p.getFloat(0), p.getFloat(1), p.getFloat(2)),
                  quat(p.getFloat(3), p.getFloat(4), p.getFloat(5), p.getFloat(6))
               )
            );
         }
      }

      this.parts = List.copyOf(read);
      this.markBodies = null;
      this.tossed = null;
      this.marks.load(tag);
      this.signs.load(tag);
      this.setBoundingBox(this.makeBoundingBox());
   }

   CompoundTag state() {
      CompoundTag tag = new CompoundTag();
      this.addAdditionalSaveData(tag);
      return tag;
   }

   boolean restore(CompoundTag tag) {
      this.readAdditionalSaveData(tag);
      return this.tracked() ? this.spec() != null : this.variant() != null;
   }

   void placeAt(double x, double ground, double z, float yaw) {
      Vec3 heading = this.rotation.rotate(Vec3.Z);
      double now = Math.atan2(-heading.x(), heading.z());
      double target = Math.toRadians(yaw);
      Quat turned = Quat.axisAngle(Vec3.Y, now - target).multiply(this.rotation);
      Vec3 h = turned.rotate(Vec3.Z);
      if (Math.abs(Math.sin(Math.atan2(-h.x(), h.z()) - target)) > 0.001 || Math.cos(Math.atan2(-h.x(), h.z()) - target) < 0.0) {
         turned = Quat.axisAngle(Vec3.Y, target - now).multiply(this.rotation);
      }

      this.rotation = quat((float)turned.x(), (float)turned.y(), (float)turned.z(), (float)turned.w());
      this.setYRot(yaw);
      this.setPos(x, ground, z);
      AABB box = this.makeBoundingBox();
      this.setPos(x, ground + (ground - box.minY), z);
      this.xo = this.xOld = this.getX();
      this.yo = this.yOld = this.getY();
      this.zo = this.zOld = this.getZ();
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }

   public void writeSpawnData(FriendlyByteBuf b) {
      b.writeByte(this.kind);
      b.writeUtf(this.model);
      b.writeVarInt(this.livery.ordinal());
      b.writeVarInt(this.kits);
      b.writeVarInt(this.damage);
      b.writeVarInt(this.weapon == null ? -1 : this.weapon.ordinal());
      b.writeFloat(this.weaponYaw);
      b.writeLong(this.born);
      b.writeFloat((float)this.rotation.x());
      b.writeFloat((float)this.rotation.y());
      b.writeFloat((float)this.rotation.z());
      b.writeFloat((float)this.rotation.w());
      b.writeBoolean(this.box != null);
      if (this.box != null) {
         for (float f : this.box) {
            b.writeFloat(f);
         }
      }

      b.writeVarInt(this.parts.size());

      for (VehicleWreckEntity.Part p : this.parts) {
         b.writeUtf(p.key());
         b.writeFloat((float)p.position().x());
         b.writeFloat((float)p.position().y());
         b.writeFloat((float)p.position().z());
         b.writeFloat((float)p.rotation().x());
         b.writeFloat((float)p.rotation().y());
         b.writeFloat((float)p.rotation().z());
         b.writeFloat((float)p.rotation().w());
      }
   }

   public void readSpawnData(FriendlyByteBuf b) {
      this.kind = b.readByte() == 1 ? 1 : 0;
      this.model = b.readUtf();
      int l = b.readVarInt();
      this.livery = l >= 0 && l < HumveeLivery.values().length ? HumveeLivery.values()[l] : HumveeLivery.GREEN;
      this.kits = b.readVarInt();
      this.damage = b.readVarInt();
      int w = b.readVarInt();
      this.weapon = w >= 0 && w < HumveeWeaponSystem.Weapon.values().length ? HumveeWeaponSystem.Weapon.values()[w] : null;
      this.weaponYaw = b.readFloat();
      this.born = b.readLong();
      this.rotation = quat(b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat());
      if (b.readBoolean()) {
         this.box = new float[6];

         for (int i = 0; i < 6; i++) {
            this.box[i] = b.readFloat();
         }
      } else {
         this.box = null;
      }

      int count = b.readVarInt();
      if (count >= 0 && count <= 256) {
         ArrayList<VehicleWreckEntity.Part> read = new ArrayList<>(count);

         for (int i = 0; i < count; i++) {
            read.add(
               new VehicleWreckEntity.Part(
                  b.readUtf(), new Vec3(b.readFloat(), b.readFloat(), b.readFloat()), quat(b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat())
               )
            );
         }

         this.parts = List.copyOf(read);
         this.markBodies = null;
         this.tossed = null;
         this.setBoundingBox(this.makeBoundingBox());
      } else {
         throw new IllegalArgumentException("Wreck parts");
      }
   }

   private static Quat quat(float x, float y, float z, float w) {
      return Float.isFinite(x + y + z + w) && x * x + y * y + z * z + w * w > 1.0E-6 ? new Quat(x, y, z, w) : Quat.IDENTITY;
   }

   private static ListTag floats(float... values) {
      ListTag l = new ListTag();

      for (float v : values) {
         l.add(FloatTag.valueOf(v));
      }

      return l;
   }

   public record Part(String key, Vec3 position, Quat rotation) {
   }
}
