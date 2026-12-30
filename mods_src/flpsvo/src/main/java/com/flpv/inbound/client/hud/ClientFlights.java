package com.flpv.inbound.client.hud;

import com.flpv.inbound.client.ClientWeaponSpec;
import com.flpv.inbound.client.far.FarFlightView;
import com.flpv.inbound.client.flight.FlightTrack;
import com.flpv.inbound.client.flight.FlightTracks;
import com.flpv.inbound.entity.BomberEntity;
import com.flpv.inbound.entity.FlightPhase;
import com.flpv.inbound.entity.StrikeProjectile;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.strike.WeaponType;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.level.LevelEvent.Unload;
import org.jetbrains.annotations.Nullable;

public final class ClientFlights {
   private static final int TRAIL = 480;
   private static final List<ClientFlights.Tracked> FLIGHTS = new ArrayList<>();
   private static final double[] AT = new double[3];
   private static final Map<UUID, StrikeProjectile> VISIBLE = new HashMap<>();
   private static long tick;
   private static int nextNumber = 1;

   private ClientFlights() {
   }

   public static double kmh(double var0) {
      return var0 * 20.0 * 3.6;
   }

   public static void update(S2C.Flights var0) {
      ArrayList var1 = new ArrayList();

      for (int var2 = 0; var2 < var0.flights().size(); var2++) {
         S2C.Flight var3 = var0.flights().get(var2);
         ClientFlights.Tracked var4 = find(var3.id());
         if (var4 == null) {
            var4 = new ClientFlights.Tracked(var3, nextNumber++);
         } else {
            var4.accept(var3);
         }

         var4.targetEntity = var0.target(var2);
         var1.add(var4);
      }

      FLIGHTS.clear();
      FLIGHTS.addAll(var1);
      FLIGHTS.sort(Comparator.comparingInt(var0x -> var0x.data.eta()));
      if (FLIGHTS.isEmpty()) {
         nextNumber = 1;
      }
   }

   public static void tick() {
      tick++;
   }

   public static void onJoin(EntityJoinLevelEvent var0) {
      if (var0.getLevel().isClientSide() && var0.getEntity() instanceof StrikeProjectile var2) {
         VISIBLE.put(var2.getUUID(), var2);
      }
   }

   public static void onLeave(EntityLeaveLevelEvent var0) {
      if (var0.getLevel().isClientSide() && var0.getEntity() instanceof StrikeProjectile var2) {
         VISIBLE.remove(var2.getUUID(), var2);
      }
   }

   public static void onLevelUnload(Unload var0) {
      if (var0.getLevel() instanceof ClientLevel var2) {
         VISIBLE.values().removeIf(var1 -> var1.level() == var2);
      }
   }

   public static void reset() {
      FLIGHTS.clear();
      VISIBLE.clear();
      nextNumber = 1;
   }

   public static List<ClientFlights.Tracked> all() {
      return FLIGHTS;
   }

   @Nullable
   public static ClientFlights.Tracked find(UUID var0) {
      for (ClientFlights.Tracked var2 : FLIGHTS) {
         if (var2.id.equals(var0)) {
            return var2;
         }
      }

      return null;
   }

   public static final class Tracked {
      public final UUID id;
      public final int number;
      S2C.Flight data;
      int targetEntity = -1;
      private Vec3 prevPos;
      private long prevAt;
      private long at;
      private final ArrayDeque<Vec3> trail = new ArrayDeque<>();

      Tracked(S2C.Flight var1, int var2) {
         this.id = var1.id();
         this.data = var1;
         this.number = var2;
         this.prevPos = var1.pos();
         this.at = ClientFlights.tick;
         this.prevAt = ClientFlights.tick - 1L;
         this.trail.add(var1.pos());
      }

      void accept(S2C.Flight var1) {
         this.prevPos = this.data.pos();
         this.prevAt = this.at;
         this.at = ClientFlights.tick;
         this.data = var1;
         if (this.trail.getLast().distanceToSqr(var1.pos()) > 1.0) {
            this.trail.addLast(var1.pos());
         }

         while (this.trail.size() > 480) {
            this.trail.removeFirst();
         }
      }

      public WeaponType weapon() {
         WeaponType[] var1 = WeaponType.values();
         return var1[Math.max(0, Math.min(var1.length - 1, this.data.weapon()))];
      }

      public FlightPhase phase() {
         return FlightPhase.byId(this.data.phase());
      }

      public Component displayName() {
         return (Component)(this.weapon() == WeaponType.NUKE && !this.nuclear() ? Component.translatable("inbound.pda.he_missile") : this.weapon().displayName());
      }

      public boolean nuclear() {
         return this.data.nuclear();
      }

      public double etaSeconds(float var1) {
         return Math.max(0.0F, (float)(this.data.eta() - (ClientFlights.tick - this.at)) - var1) / 20.0;
      }

      public Vec3 target() {
         return this.data.target();
      }

      @Nullable
      public Entity targetEntity() {
         if (this.targetEntity != -1 && !this.targetLost()) {
            ClientLevel var1 = Minecraft.getInstance().level;
            return var1 == null ? null : var1.getEntity(this.targetEntity);
         } else {
            return null;
         }
      }

      public boolean targetLost() {
         return this.data.targetLost();
      }

      @Nullable
      public Component targetLabel() {
         String var1 = this.data.targetName();

         return switch (this.data.targetKind()) {
            case 1 -> Component.literal(var1);
            case 2 -> Component.translatable(var1);
            case 3 -> var1.isBlank()
               ? Component.translatable("inbound.target.aircraft")
               : Component.translatable("inbound.target.aircraft.named", new Object[]{var1});
            default -> null;
         };
      }

      @Nullable
      public StrikeProjectile entity() {
         StrikeProjectile var1 = ClientFlights.VISIBLE.get(this.id);
         return var1 != null && !var1.isRemoved() && var1.level() == Minecraft.getInstance().level ? var1 : null;
      }

      public Vec3 position(float var1) {
         StrikeProjectile var2 = this.entity();
         if (var2 != null) {
            return var2.getPosition(var1);
         } else if (FarFlightView.drawnAt(this.id, var1, ClientFlights.AT)) {
            return new Vec3(ClientFlights.AT[0], ClientFlights.AT[1], ClientFlights.AT[2]);
         } else {
            double var3 = ((float)(ClientFlights.tick - this.at) + var1) / (float)Math.max(1L, this.at - this.prevAt);
            return this.prevPos.lerp(this.data.pos(), Math.min(1.0, var3));
         }
      }

      public double bodySize() {
         StrikeProjectile var1 = this.entity();
         FlightTrack var2 = var1 == null ? FlightTracks.get(this.id) : null;
         boolean var3 = var1 != null ? var1 instanceof BomberEntity : var2 != null && var2.bomber;
         return ClientWeaponSpec.of(this.weapon()).airframe(!var3).far().size();
      }

      public Vec3 velocity() {
         StrikeProjectile var1 = this.entity();
         return var1 != null
            ? var1.position().subtract(var1.xo, var1.yo, var1.zo)
            : this.data.pos().subtract(this.prevPos).scale(1.0 / Math.max(1L, this.at - this.prevAt));
      }

      public Collection<Vec3> trail() {
         return Collections.unmodifiableCollection(this.trail);
      }
   }
}
