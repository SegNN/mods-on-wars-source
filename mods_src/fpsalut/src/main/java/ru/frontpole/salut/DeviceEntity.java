package ru.frontpole.salut;

import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

public final class DeviceEntity extends Entity {
   private static final EntityDataAccessor<Byte> KIND = SynchedEntityData.defineId(DeviceEntity.class, EntityDataSerializers.BYTE);
   private static final EntityDataAccessor<Byte> PHASE = SynchedEntityData.defineId(DeviceEntity.class, EntityDataSerializers.BYTE);
   UUID owner;
   String ownerName = "";
   String serial = "";
   private int left;
   private int age;
   public float spin;
   public float spinO;
   public static Consumer<DeviceEntity> sparks = e -> {
   };

   public DeviceEntity(EntityType<? extends DeviceEntity> t, Level l) {
      super(t, l);
   }

   protected void defineSynchedData() {
      this.entityData.define(KIND, (byte)0);
      this.entityData.define(PHASE, (byte)0);
   }

   public Kind kind() {
      return Kind.of((Byte)this.entityData.get(KIND));
   }

   void kind(Kind k) {
      this.entityData.set(KIND, (byte)k.ordinal());
   }

   public int phase() {
      return (Byte)this.entityData.get(PHASE);
   }

   void light(ServerPlayer p) {
      this.left = this.kind().fuse;
      this.entityData.set(PHASE, (byte)1);
      Server.lit(p, this);
   }

   public void tick() {
      super.tick();
      this.spinO = this.spin;
      Vec3 v = this.getDeltaMovement().add(0.0, -0.04, 0.0);
      double fall = v.y;
      boolean was = this.onGround();
      this.setDeltaMovement(v);
      this.move(MoverType.SELF, this.getDeltaMovement());
      v = this.getDeltaMovement();
      if (this.onGround() && !was && fall < -0.18) {
         v = new Vec3(v.x * 0.6, -fall * 0.32, v.z * 0.6);
      }

      double f = this.onGround() ? 0.7 : 0.985;
      this.setDeltaMovement(v.x * f, v.y * 0.985, v.z * f);
      if (!this.onGround()) {
         this.spin += 23.0F;
      }

      Kind k = this.kind();
      if (this.level().isClientSide) {
         this.fx(k);
      } else {
         this.age++;
         if (this.getY() < (double)(this.level().getMinBuildHeight() - 20)) {
            this.discard();
         }

         int ph = this.phase();
         if (ph == 0) {
            if (this.age > 18000) {
               Server.back(this);
            }
         } else {
            if (ph == 2 && k == Kind.SHUT) {
               if (this.onGround() && this.age % 3 == 0) {
                  this.setDeltaMovement(this.random.nextGaussian() * 0.22, 0.22 + this.random.nextDouble() * 0.25, this.random.nextGaussian() * 0.22);
               }

               this.spin += 40.0F;
            }

            if (ph == 1 && this.isInWater()) {
               Server.wet(this);
            } else {
               if (ph == 1 && this.left % 20 == 0) {
                  this.level().playSound(null, this.getX(), this.getY(), this.getZ(), Salut.sound("fuse"), SoundSource.BLOCKS, 0.8F, 1.0F);
               }

               if (--this.left <= 0) {
                  if (ph == 1) {
                     if (!Server.mayFire(this)) {
                        this.left = 10;
                        return;
                     }

                     this.left = k.life;
                     this.entityData.set(PHASE, (byte)2);
                     Server.fire(this);
                  } else {
                     if (k == Kind.SHUT) {
                        Server.show(this, Kind.PETARD);
                     }

                     this.discard();
                  }
               }
            }
         }
      }
   }

   private void fx(Kind k) {
      int ph = this.phase();
      if (ph == 1 || ph == 2 && k == Kind.SHUT) {
         sparks.accept(this);
         if (this.tickCount % 3 == 0) {
            this.level().addParticle(ParticleTypes.SMOKE, this.getX(), this.getY() + tip(k) + 0.05, this.getZ(), 0.0, 0.02, 0.0);
         }
      }
   }

   public static double tip(Kind k) {
      return switch (k) {
         case PETARD -> 0.28;
         case SHUT -> 0.22;
         case GROM -> 0.48;
         case TSAR -> 0.64;
         case FOUNT -> 0.57;
         case ROMAN -> 1.25;
         case T30 -> 0.2;
         case T50 -> 0.6;
         case BAT -> 0.36;
         case T150 -> 1.48;
      };
   }

   public InteractionResult interact(Player p, InteractionHand hand) {
      if (hand != InteractionHand.MAIN_HAND) {
         return InteractionResult.PASS;
      } else if (p instanceof ServerPlayer sp) {
         if (this.phase() != 0) {
            return InteractionResult.CONSUME;
         } else {
            ItemStack s = p.getItemInHand(hand);
            if (!Flp.lighter(s) && !Flp.lighter(p.getOffhandItem())) {
               if (p.isShiftKeyDown() && s.isEmpty() && (p.getUUID().equals(this.owner) || p.isCreative())) {
                  ItemStack b = Server.stack(this);
                  this.discard();
                  if (!p.getInventory().add(b)) {
                     p.drop(b, false);
                  }
               } else {
                  sp.displayClientMessage(Component.literal("§fНужна зажигалка в руке. §7Забрать: пустая рука и присесть."), true);
               }
            } else {
               String no = Server.lightRefusal(sp, this);
               if (no != null) {
                  sp.displayClientMessage(Component.literal("§e" + no), true);
               } else {
                  this.light(sp);
                  p.swing(hand, true);
                  sp.displayClientMessage(Component.literal(this.kind().small ? "§6Горит! §fОтходи." : "§6Фитиль горит! §fОтойди подальше."), true);
               }
            }

            return InteractionResult.CONSUME;
         }
      } else {
         return InteractionResult.CONSUME;
      }
   }

   public boolean hurt(DamageSource s, float a) {
      return false;
   }

   public boolean skipAttackInteraction(Entity e) {
      return true;
   }

   public boolean isPickable() {
      return !this.isRemoved() && this.phase() == 0;
   }

   public boolean isPushable() {
      return false;
   }

   public boolean ignoreExplosion() {
      return true;
   }

   protected void readAdditionalSaveData(CompoundTag t) {
      Kind k = Kind.of(t.getString("Kind"));
      if (k != null) {
         this.kind(k);
      }

      if (t.hasUUID("Owner")) {
         this.owner = t.getUUID("Owner");
      }

      this.ownerName = t.getString("Name");
      this.serial = t.getString("Serial");
      this.age = t.getInt("Age");
      if (t.getByte("Phase") == 2) {
         this.discard();
      }
   }

   protected void addAdditionalSaveData(CompoundTag t) {
      t.putString("Kind", this.kind().id);
      if (this.owner != null) {
         t.putUUID("Owner", this.owner);
      }

      t.putString("Name", this.ownerName);
      t.putString("Serial", this.serial);
      t.putInt("Age", this.age);
      t.putByte("Phase", (byte)this.phase());
   }

   public Packet<ClientGamePacketListener> getAddEntityPacket() {
      return NetworkHooks.getEntitySpawningPacket(this);
   }
}
