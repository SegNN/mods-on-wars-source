package com.flpv.inbound.client.nuclear;

import com.flpv.inbound.client.far.FarTerrain;
import com.flpv.inbound.client.far.Sightline;
import com.flpv.inbound.client.fx.CameraShake;
import com.flpv.inbound.client.sound.SoundFilters;
import com.flpv.inbound.net.S2C;
import com.flpv.inbound.nuclear.Detonation;
import com.flpv.inbound.nuclear.radiation.RetinaScars;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.Clone;
import org.jetbrains.annotations.Nullable;

public final class ClientNuclear {
   static final int DELAY_GRACE_TICKS = 50;
   static final int TIME_SYNC_TICKS = 20;
   private static final ClientNuclear.ClockLead CLOCK = new ClientNuclear.ClockLead();
   private static final Map<Integer, ClientNuclear.Active> DETONATIONS = new LinkedHashMap<>();
   private static final Map<Integer, S2C.NukeWarning> WARNINGS = new LinkedHashMap<>();
   @Nullable
   private static S2C.Radiation radiation;

   private ClientNuclear() {
   }

   public static void warning(S2C.NukeWarning var0, boolean var1) {
   }

   public static void detonation(S2C.NukeDetonation var0, boolean var1) {
   }

   public static void sync(S2C.NukeSync var0) {
      stopAll();
      new HashMap<>(DETONATIONS);
      DETONATIONS.clear();
      WARNINGS.clear();
      ClientLevel var2 = Minecraft.getInstance().level;
      if (var2 == null) {
         long var10000 = 0L;
      } else {
         var2.getGameTime();
      }

      NukeDust.reset();
      NukePall.reset();
   }

   public static void rewound() {
      ClientLevel var0 = Minecraft.getInstance().level;
      if (var0 != null) {
         long var1 = var0.getGameTime();
         stopAll();
         NuclearMusic.reset();
         DETONATIONS.values().removeIf(var2 -> var2.d.gameTime() > var1 + 20L);
         DETONATIONS.replaceAll((var2, var3) -> new ClientNuclear.Active(var3, var1));
         WARNINGS.values().removeIf(var2 -> var2.launchTime() > var1 + 20L);
         CLOCK.reset();
         NukeFlash.reset();
         Deafness.reset();
         NukeDust.reset();
         NukePall.reset();
      }
   }

   public static void respawned(Clone var0) {
      if (var0.getOldPlayer().isDeadOrDying()) {
         Deafness.reset();
         CameraShake.reset();
         NukeFlash.respawned();
      }
   }

   public static void radiation(S2C.Radiation var0) {
   }

   public static void debris(S2C.NukeDebris var0) {
   }

   public static void warm() {
      for (boolean var3 : new boolean[]{true, false}) {
         Detonation var4 = new Detonation(-1, new Vec3(0.0, var3 ? 64.0 : 564.0, 0.0), 64.0, 15.0, var3, 0L, 0.0F, 5.0F, 20000.0F, 0L, 1.0F, false, 1.0F);
         new BlastWall(var4, false);
         new PallField(var4, 0L);
      }
   }

   public static void reset() {
      stopAll();
      DETONATIONS.clear();
      WARNINGS.clear();
      radiation = null;
      CLOCK.reset();
      NukeFlash.reset();
      NukeFlash.scars(RetinaScars.NONE);
      NukeSounds.reset();
      NuclearMusic.reset();
      NukeSky.reset();
      Deafness.reset();
      NukeDust.reset();
      NukePall.reset();
   }

   private static void stopAll() {
      for (ClientNuclear.Active var1 : DETONATIONS.values()) {
         var1.sounds.stop();
      }
   }

   @Nullable
   private static Sightline.Heights ground(ClientLevel var0) {
      if (var0.dimensionType().hasCeiling()) {
         return null;
      } else {
         Sightline.Heights var1 = FarTerrain.of(var0);
         int var2 = var0.getMinBuildHeight() + 1;
         return (var2x, var3) -> {
            double var4 = var1.at(var2x, var3);
            return var4 <= var2 ? Double.NaN : var4;
         };
      }
   }

   public static void tick() {
      Minecraft var0 = Minecraft.getInstance();
      ClientLevel var1 = var0.level;
      if (var1 != null) {
         long var2 = var1.getGameTime();
         CLOCK.tick(var2);
         Vec3 var4 = var0.gameRenderer.getMainCamera().getPosition();
         Sightline.Heights var5 = ground(var1);
         FarTerrain.Water var6 = var5 == null ? null : FarTerrain.water(var1);
         Iterator var7 = DETONATIONS.values().iterator();

         while (var7.hasNext()) {
            ClientNuclear.Active var8 = (ClientNuclear.Active)var7.next();
            var8.age++;
            var8.sounds.tick();
            var8.pall.daylight(var8.ticks(0.0F), var1.getGameTime(), var1.getDayTime());
            NukeWater.resolve(var8, var1);
            double var9 = var8.wall.reach(var8.seconds(0.0F));
            double var11 = Math.hypot(var4.x - var8.d.burst().x, var4.z - var8.d.burst().z);
            if (var8.pall.visible(var8.ticks(0.0F)) || var9 > 0.0) {
               var8.ground.survey(var8.ticks(0.0F), var9, var11, var5, var6);
            }

            if (var5 != null) {
               var8.storm.track(var8.ticks(1.0F) / 20.0, var5);
            }

            NukeWater.tick(var8, var1, var4);
            NukeDust.front(var8, var4);
            if (var8.ticks(0.0F) > lifeTicks(var8.d) && !var8.pall.visible(var8.ticks(0.0F))) {
               var8.sounds.stop();
               var7.remove();
            }
         }

         WARNINGS.values().removeIf(var2x -> var2 > var2x.detonateTime() + 600L + 100L);
         NukeSky.tick(var1);
         NuclearMusic.tick();
         NukeSounds.tick();
         NukeFlash.tick();
         Deafness.tick(var1);
         NukeDust.tick();
         NukePall.tick(var1, var4);
         SoundFilters.loops();
         Geiger.tick();
      }
   }

   private static double lifeTicks(Detonation var0) {
      return Math.max(CloudPuffs.lifeSeconds(var0) * 20.0 * var0.scale(), var0.arrivalTicks(var0.blocks(20000.0)) + 200.0);
   }

   static double ticksOf(int var0) {
      ClientNuclear.Active var1 = DETONATIONS.get(var0);
      return var1 == null ? Double.NaN : var1.ticks(0.0F);
   }

   public static List<ClientNuclear.Active> detonations() {
      return DETONATIONS.isEmpty() ? List.of() : Collections.unmodifiableList(new ArrayList<>(DETONATIONS.values()));
   }

   public static boolean isEmpty() {
      return DETONATIONS.isEmpty() && WARNINGS.isEmpty();
   }

   public static Iterable<S2C.NukeWarning> warnings() {
      return WARNINGS.values();
   }

   public static boolean detonationOverdue(S2C.NukeWarning var0, double var1) {
      return overdue(var1, var0.detonateTime(), CLOCK.lead());
   }

   static boolean overdue(double var0, long var2, double var4) {
      return var0 - var2 > 50.0 + var4;
   }

   @Nullable
   public static S2C.Radiation radiationState() {
      return radiation;
   }

   public static final class Active {
      public final Detonation d;
      public final boolean live;
      public final CloudPuffs puffs;
      public final BlastWall wall;
      final BurstWater water;
      public final PallField pall;
      public final FireStorm storm;
      final PallGround ground;
      private final long before;
      private long age;
      final NukeSounds.Schedule sounds;

      Active(Detonation var1, boolean var2, long var3) {
         this(var1, var2, var3, new CloudPuffs(var1), new BlastWall(var1), new BurstWater(), (PallField)null, (FireStorm)null, (PallGround)null);
      }

      Active(ClientNuclear.Active var1, long var2) {
         this(var1.d, false, var2, var1.puffs, var1.wall, var1.water, var1.pall, var1.storm, var1.ground);
      }

      private Active(
         Detonation var1,
         boolean var2,
         long var3,
         CloudPuffs var5,
         BlastWall var6,
         BurstWater var7,
         @Nullable PallField var8,
         @Nullable FireStorm var9,
         @Nullable PallGround var10
      ) {
         this.d = var1;
         this.live = var2;
         this.before = var2 ? 0L : Math.max(0L, var3 - var1.gameTime());
         this.puffs = var5;
         this.wall = var6;
         this.water = var7;
         ClientLevel var11 = Minecraft.getInstance().level;
         if (var8 != null) {
            var8.rewound();
            this.pall = var8;
         } else {
            this.pall = new PallField(var1, var1.hasDayTime() ? var1.dayTime() : (var11 == null ? 0L : var11.getDayTime() - (var11.getGameTime() - var1.gameTime())));
         }

         if (var11 != null) {
            this.pall.daylight(this.ticks(0.0F), var11.getGameTime(), var11.getDayTime());
         }

         this.storm = var9 != null ? var9 : new FireStorm(var1, this.pall);
         if (var10 == null) {
            NukeWater.resolve(this, var11);
         }

         this.ground = var10 != null ? var10 : new PallGround(var1, this.pall);
         this.sounds = new NukeSounds.Schedule(this);
      }

      long age() {
         return this.age;
      }

      public double ticks(float var1) {
         return (float)(this.before + this.age) + var1;
      }

      public double seconds(float var1) {
         return this.ticks(var1) / (20.0 * this.d.scale());
      }
   }

   static final class ClockLead {
      static final double DECAY = 0.05;
      private long last = Long.MIN_VALUE;
      private double lead;

      void tick(long var1) {
         if (this.last != Long.MIN_VALUE && var1 < this.last + 1L && this.last + 1L - var1 < 1200L) {
            this.lead = Math.max(this.lead, (double)(this.last + 1L - var1));
         } else {
            this.lead = Math.max(0.0, this.lead - 0.05);
         }

         this.last = var1;
      }

      double lead() {
         return this.lead;
      }

      void reset() {
         this.last = Long.MIN_VALUE;
         this.lead = 0.0;
      }
   }
}
