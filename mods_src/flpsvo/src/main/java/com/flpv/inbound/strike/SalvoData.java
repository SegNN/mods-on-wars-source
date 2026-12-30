package com.flpv.inbound.strike;

import com.flpv.inbound.Inbound;
import com.flpv.inbound.net.InboundNetwork;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.registry.ModTags;
import com.flpv.inbound.target.Target;
import com.flpv.inbound.util.Nbt;
import com.flpv.inbound.util.Terrain;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity.RemovalReason;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class SalvoData extends SavedData {
   private static final String NAME = "inbound_salvos";
   private final List<SalvoData.Salvo> salvos = new ArrayList<>();

   public static SalvoData get(ServerLevel var0) {
      return (SalvoData)var0.getDataStorage().computeIfAbsent(SalvoData::load, SalvoData::new, "inbound_salvos");
   }

   public void add(SalvoData.Salvo var1) {
      this.salvos.add(var1);
      this.setDirty();
   }

   public int cancel(ServerLevel var1, @Nullable UUID var2, Collection<? extends ServerPlayer> var3) {
      return this.cancel(var1, var2, var3, true);
   }

   public int cancel(ServerLevel var1, @Nullable UUID var2, Collection<? extends ServerPlayer> var3, boolean var4) {
      int var5 = 0;
      Iterator var6 = this.salvos.iterator();

      while (var6.hasNext()) {
         SalvoData.Salvo var7 = (SalvoData.Salvo)var6.next();
         if ((var2 == null || var2.equals(var7.owner)) && (var4 || !var7.nuclear())) {
            var6.remove();
            refund(var7, var3, "salvo cancelled");
            var5++;
         }
      }

      if (var5 > 0) {
         this.setDirty();
      }

      return var5;
   }

   public int size() {
      return this.salvos.size();
   }

   public static boolean busy(ServerLevel var0, LaunchOrigin var1) {
      for (SalvoData.Salvo var3 : get(var0).salvos) {
         if (var1.equals(var3.from)) {
            return true;
         }
      }

      return false;
   }

   public List<Target> centers(UUID var1) {
      ArrayList var2 = new ArrayList();

      for (SalvoData.Salvo var4 : this.salvos) {
         if (var1.equals(var4.owner)) {
            var2.add(var4.center);
         }
      }

      return var2;
   }

   public int remaining(UUID var1) {
      int var2 = 0;

      for (SalvoData.Salvo var4 : this.salvos) {
         if (var1.equals(var4.owner)) {
            var2 += var4.remaining;
         }
      }

      return var2;
   }

   private static void refund(SalvoData.Salvo var0, Collection<? extends ServerPlayer> var1, String var2) {
      if (var0.paid) {
         int var3 = var0.remaining + var0.failed;
         boolean var4 = var0.nuclear() && !var0.weapon.spec().warhead().always();
         Munitions.refund(var1, var0.owner, new Munitions.Bill(var0.weapon, var3, var4 ? var3 : 0), var2);
      }

      var0.failed = 0;
   }

   void tick(ServerLevel var1) {
      if (!this.salvos.isEmpty()) {
         this.salvos.removeIf(var1x -> {
            try {
               return !var1x.tick(var1);
            } catch (RuntimeException var3) {
               Inbound.LOG.error("Salvo failed with an exception and was cancelled", var3);
               refund(var1x, var1.getServer().getPlayerList().getPlayers(), "salvo failed with an exception");
               return true;
            }
         });
         this.setDirty();
      }
   }

   public static void start(
      ServerLevel var0,
      WeaponType var1,
      int var2,
      int var3,
      Target var4,
      Vec3 var5,
      float var6,
      @Nullable UUID var7,
      Loadout.Nuke var8,
      Waypoints var9,
      @Nullable LaunchOrigin var10,
      boolean var11
   ) {
      start(var0, var1, var2, var3, var4, var5, var6, var7, var8, var9, var10, var11, var0.random.nextLong());
   }

   public static void start(
      ServerLevel var0,
      WeaponType var1,
      int var2,
      int var3,
      Target var4,
      Vec3 var5,
      float var6,
      @Nullable UUID var7,
      Loadout.Nuke var8,
      Waypoints var9,
      @Nullable LaunchOrigin var10,
      boolean var11,
      long var12
   ) {
      SalvoData.Salvo var14 = new SalvoData.Salvo(var1, var2, var2, var3, var4, var5, var6, var7, 1, var8, var9, var10, var11, 0, var12);
      get(var0).add(var14);
      ServerPlayer var15 = var14.reporter(var0);
      if (var15 != null) {
         var15.sendSystemMessage(Component.translatable("inbound.salvo.started." + var1.getSerializedName(), new Object[]{var2, var3}).withStyle(ChatFormatting.RED));
         InboundNetwork.sendToPlayer(var15, new S2C.SalvoStatus(var1.id(), 0, var2));
      }
   }

   private static SalvoData load(CompoundTag var0) {
      SalvoData var1 = new SalvoData();

      for (Tag var3 : var0.getList("salvos", 10)) {
         SalvoData.Salvo.load((CompoundTag)var3).ifPresent(var1.salvos::add);
      }

      return var1;
   }

   public CompoundTag save(CompoundTag var1) {
      ListTag var2 = new ListTag();

      for (SalvoData.Salvo var4 : this.salvos) {
         var2.add(var4.save());
      }

      var1.put("salvos", var2);
      return var1;
   }

   public static final class Salvo {
      final WeaponType weapon;
      final int total;
      int remaining;
      final int radius;
      Target center;
      Vec3 lastCenter;
      @Nullable
      Boolean aloft;
      @Nullable
      private WeakReference<Entity> followed;
      final float yaw;
      @Nullable
      final UUID owner;
      int cooldown;
      final Loadout.Nuke nuke;
      final Waypoints via;
      @Nullable
      final LaunchOrigin from;
      final boolean paid;
      int failed;
      final UUID placeKey = UUID.randomUUID();
      int waited;
      final long seed;

      Salvo(
         WeaponType var1,
         int var2,
         int var3,
         int var4,
         Target var5,
         Vec3 var6,
         float var7,
         @Nullable UUID var8,
         int var9,
         Loadout.Nuke var10,
         Waypoints var11,
         @Nullable LaunchOrigin var12,
         boolean var13,
         int var14,
         long var15
      ) {
         this.weapon = var1;
         this.total = var2;
         this.remaining = var3;
         this.radius = var4;
         this.center = var5;
         this.lastCenter = var6;
         this.yaw = var7;
         this.owner = var8;
         this.cooldown = var9;
         this.nuke = var2 == 1 ? var10 : var10.withOnCarrier(false);
         this.via = var11;
         this.from = var12;
         this.paid = var13;
         this.failed = var14;
         this.seed = var15;
      }

      boolean nuclear() {
         return this.nuke.onCarrier() && Loadout.carriesNuke(this.weapon);
      }

      @Nullable
      ServerPlayer reporter(ServerLevel var1) {
         return this.owner != null && !(this.from instanceof LaunchOrigin.Fixed) ? var1.getServer().getPlayerList().getPlayer(this.owner) : null;
      }

      boolean tick(ServerLevel var1) {
         this.watchCenter(var1);
         if (this.from != null && LaunchPlaces.fromPad(this.weapon)) {
            LaunchPlaces.hold(var1, this.from, this.placeKey);
            if (!LaunchPlaces.ready(var1, this.from)) {
               if (this.from instanceof LaunchOrigin.Fixed || this.waited < 600) {
                  this.waited++;
                  return true;
               }

               if (this.waited++ == 600) {
                  Inbound.LOG
                     .warn(
                        "Salvo: {} — launch place {} {} not loaded in {} ticks, launching from it without a launcher",
                        new Object[]{this.weapon.getSerializedName(), Mth.floor(this.from.at().x), Mth.floor(this.from.at().z), 600}
                     );
               }
            }
         }

         if (this.from instanceof LaunchOrigin.Fixed var3 && var3.launcher(var1) == null) {
            Inbound.LOG
               .info("Salvo: {} — launcher {} is gone, remaining {} cancelled", new Object[]{this.weapon.getSerializedName(), var3.pos().toShortString(), this.remaining});
            SalvoData.refund(this, var1.getServer().getPlayerList().getPlayers(), "launcher is gone");
            return false;
         } else if (--this.cooldown > 0) {
            return true;
         } else {
            ServerPlayer var4 = this.reporter(var1);
            if (this.remaining <= 0) {
               if (var4 != null) {
                  var4.displayClientMessage(Component.translatable("inbound.salvo.done").withStyle(ChatFormatting.GRAY), true);
                  InboundNetwork.sendToPlayer(var4, new S2C.SalvoStatus(this.weapon.id(), this.total, this.total));
               }

               if (this.failed > 0) {
                  SalvoData.refund(this, var1.getServer().getPlayerList().getPlayers(), "salvo launches failed");
               }

               return false;
            } else {
               if (!this.fire(var1).ok()) {
                  this.failed++;
               }

               this.remaining--;
               this.cooldown = this.weapon.salvoGap(var1.random);
               if (var4 != null) {
                  InboundNetwork.sendToPlayer(var4, new S2C.SalvoStatus(this.weapon.id(), this.total - this.remaining, this.total));
               }

               return true;
            }
         }
      }

      private void watchCenter(ServerLevel var1) {
         if (this.center instanceof Target.OfEntity var3) {
            Entity var4 = this.followed == null ? null : this.followed.get();
            if (var4 != null && died(var4)) {
               this.center = new Target.Point(this.lastCenter);
               this.followed = null;
               Inbound.LOG
                  .info(
                     "Salvo: {} — target {} died, remaining {} go to its last position {}",
                     new Object[]{this.weapon.getSerializedName(), var3.uuid(), this.remaining, BlockPos.containing(this.lastCenter)}
                  );
            } else {
               Entity var5 = var1.getEntity(var3.uuid());
               if (var5 != null) {
                  if (var4 != var5) {
                     this.followed = new WeakReference<>(var5);
                  }

                  var3.resolve(var1, var5).ifPresent(var1x -> this.lastCenter = var1x);
               }
            }
         }
      }

      private static boolean died(Entity var0) {
         boolean var1;
         if (var0 instanceof LivingEntity var2) {
            var1 = var2.isDeadOrDying();
         } else {
            var1 = var0.getRemovalReason() == RemovalReason.KILLED;
         }

         return var1;
      }

      private StrikeService.Result fire(ServerLevel var1) {
         this.center.resolve(var1).ifPresent(var1x -> this.lastCenter = var1x);
         int var2 = 0;
         int var3 = 0;
         if (this.radius > 0) {
            for (int var4 = 0; var4 < 9; var4++) {
               var2 = var1.random.nextIntBetweenInclusive(-this.radius, this.radius);
               var3 = var1.random.nextIntBetweenInclusive(-this.radius, this.radius);
               if (var2 * var2 + var3 * var3 <= this.radius * this.radius) {
                  break;
               }
            }
         }

         Target var5;
         Vec3 var10;
         if (!(this.center instanceof Target.Point) && !(this.center instanceof Target.Sighted)) {
            var5 = this.center.offset(new Vec3(var2, 0.0, var3));
            var10 = var5.resolve(var1).orElse(this.lastCenter.add(var2, 0.0, var3));
         } else {
            Target var6 = this.around(var1, var2, var3);
            var10 = var6.resolve(var1).orElseThrow();
            Object var8;
            if (this.center instanceof Target.Sighted var9) {
               var8 = var9.at(var10);
            } else {
               var8 = var6;
            }

            var5 = (Target)var8;
         }

         float var11 = this.yaw + (var1.random.nextInt(7001) - 3500) / 100.0F;
         double var12 = this.weapon.spec().lanes().offset(this.seed, this.total - this.remaining, this.total);
         return StrikeService.launch(var1, this.weapon, var5, var10, var11, this.owner, this.remaining == this.total, this.nuke, this.via, this.from, var12);
      }

      private Target around(ServerLevel var1, int var2, int var3) {
         if (this.aloft == null) {
            this.aloft = inAir(var1, this.lastCenter);
         }

         return (Target)(
            !this.weapon.spec().penetrates() && this.radius != 0 && !this.aloft
               ? new Target.Ground(this.lastCenter.add(var2, 0.0, var3))
               : new Target.Point(this.lastCenter.add(var2, 1.0, var3))
         );
      }

      private static boolean inAir(ServerLevel var0, Vec3 var1) {
         BlockPos var2 = BlockPos.containing(var1);
         if (!Terrain.ready(var0, var2)) {
            return false;
         } else {
            for (int var3 = 1; var3 <= 3; var3++) {
               if (!var0.getBlockState(var2.below(var3)).is(ModTags.PASSABLE)) {
                  return false;
               }
            }

            return true;
         }
      }

      CompoundTag save() {
         CompoundTag var1 = new CompoundTag();
         var1.putString("weapon", this.weapon.getSerializedName());
         var1.putInt("total", this.total);
         var1.putInt("remaining", this.remaining);
         var1.putInt("radius", this.radius);
         Target.CODEC.encodeStart(NbtOps.INSTANCE, this.center).resultOrPartial(Inbound.LOG::error).ifPresent(var1x -> var1.put("center", var1x));
         Nbt.putVec(var1, "", this.lastCenter);
         var1.putFloat("yaw", this.yaw);
         if (this.owner != null) {
            var1.putUUID("owner", this.owner);
         }

         var1.putInt("cooldown", this.cooldown);
         Loadout.Nuke.CODEC.encodeStart(NbtOps.INSTANCE, this.nuke).resultOrPartial(Inbound.LOG::error).ifPresent(var1x -> var1.put("nuke", var1x));
         if (!this.via.isEmpty()) {
            Waypoints.CODEC.encodeStart(NbtOps.INSTANCE, this.via).resultOrPartial(Inbound.LOG::error).ifPresent(var1x -> var1.put("route", var1x));
         }

         LaunchOrigin.save(var1, this.from);
         if (this.paid) {
            var1.putBoolean("paid", true);
         }

         if (this.failed > 0) {
            var1.putInt("failed", this.failed);
         }

         if (this.aloft != null) {
            var1.putBoolean("aloft", this.aloft);
         }

         var1.putLong("seed", this.seed);
         return var1;
      }

      static Optional<SalvoData.Salvo> load(CompoundTag var0) {
         WeaponType var1 = WeaponType.parse(var0.getString("weapon"));
         if (var1 == null) {
            return Optional.empty();
         } else {
            Vec3 var2 = Nbt.getVec(var0, "");
            if (var2 == null) {
               var2 = Vec3.ZERO;
            }

            Target var3 = Target.CODEC.parse(NbtOps.INSTANCE, var0.get("center")).resultOrPartial(Inbound.LOG::error).orElse(new Target.Point(var2));
            Loadout.Nuke var4 = Loadout.Nuke.CODEC.parse(NbtOps.INSTANCE, var0.get("nuke")).result().orElse(Loadout.Nuke.DEFAULT);
            Waypoints var5 = var0.contains("route")
               ? Waypoints.CODEC.parse(NbtOps.INSTANCE, var0.get("route")).resultOrPartial(Inbound.LOG::error).orElse(Waypoints.NONE)
               : Waypoints.NONE;
            SalvoData.Salvo var6 = new SalvoData.Salvo(
               var1,
               var0.getInt("total"),
               var0.getInt("remaining"),
               var0.getInt("radius"),
               var3,
               var2,
               var0.getFloat("yaw"),
               var0.hasUUID("owner") ? var0.getUUID("owner") : null,
               var0.getInt("cooldown"),
               var4,
               var5,
               LaunchOrigin.load(var0),
               var0.getBoolean("paid"),
               var0.getInt("failed"),
               var0.getLong("seed")
            );
            if (var0.contains("aloft")) {
               var6.aloft = var0.getBoolean("aloft");
            }

            return Optional.of(var6);
         }
      }
   }
}
