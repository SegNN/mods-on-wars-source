package com.fullfud.fullfud.client.vfx;

import com.fullfud.fullfud.client.particle.Fp5ClientVfx;
import com.fullfud.fullfud.common.entity.Fp5FlamingoEntity;
import com.fullfud.fullfud.core.config.FullfudClientConfig;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class VfxTrailManager {
   public static final int MAX_SAMPLES = 1024;
   public static final float DEFAULT_MAX_LIFETIME_SECONDS = 30.0F;
   private static final float MIN_SAMPLE_DISTANCE = 0.1F;
   private static final float MAX_SAMPLE_DISTANCE = 0.8F;
   private static final float TELEPORT_DISTANCE = 32.0F;
   private static final long INACTIVE_HEAD_TICKS = 100L;
   private static final Map<UUID, VfxTrailManager.TrailState> TRAILS = new LinkedHashMap<>();
   private static long clientTick;

   private VfxTrailManager() {
   }

   public static void tick() {
      clientTick++;
      Iterator<Entry<UUID, VfxTrailManager.TrailState>> iterator = TRAILS.entrySet().iterator();

      while (iterator.hasNext()) {
         VfxTrailManager.TrailState state = iterator.next().getValue();
         state.ageAndPrune(clientTick);
         if (!state.detached && state.headTick != Long.MIN_VALUE && clientTick - state.headTick > 100L) {
            Fp5ClientVfx.remove(state.id);
         }

         if (state.detached && state.samples.isEmpty()) {
            iterator.remove();
         }
      }
   }

   public static void sampleEntity(Fp5FlamingoEntity entity) {
      if (entity != null && entity.isAlive() && entity.isLaunched()) {
         sampleEntity(entity, Fp5ClientVfx.computeNozzleAnchor(entity, entity.isBoosterActive(), 1.0F));
      }
   }

   public static void sampleEntity(Fp5FlamingoEntity entity, Vec3 anchor) {
      if (entity != null && anchor != null && VfxTrailManager.TrailState.isFinite(anchor) && entity.isAlive() && entity.isLaunched()) {
         VfxTrailManager.TrailState state = TRAILS.computeIfAbsent(entity.getUUID(), VfxTrailManager.TrailState::new);
         state.detached = false;
         state.renderEntity = entity;
         state.boosterScale = entity.getExhaustScale(true);
         state.jetScale = entity.getExhaustScale(false);
         float speed = (float)entity.getDeltaMovement().length();
         state.add(anchor, entity.isBoosterActive() ? 1.0F : 0.16F, speed, clientTick);
         state.headSpeed = speed;
         Vec3 forward = Fp5ClientVfx.computeExhaustDirection(entity, 1.0F);
         state.markHead(anchor, forward, entity.isBoosterActive(), clientTick);
         VfxLightingRegistry.updateRocket(entity.getUUID(), anchor, forward, entity.isBoosterActive(), speed, entity.getExhaustScale(entity.isBoosterActive()));
      }
   }

   public static void detach(UUID id) {
      if (id != null) {
         VfxTrailManager.TrailState state = TRAILS.get(id);
         if (state != null) {
            state.detached = true;
            state.renderEntity = null;
         }

         VfxLightingRegistry.removeRocket(id);
      }
   }

   public static void clear() {
      TRAILS.clear();
      clientTick = 0L;
   }

   public static Collection<VfxTrailManager.TrailState> states() {
      return TRAILS.values();
   }

   public static int activeTrailCount() {
      int count = 0;

      for (VfxTrailManager.TrailState state : TRAILS.values()) {
         if (state.hasGeometry()) {
            count++;
         }
      }

      return count;
   }

   public static float ageSeconds(VfxTrailManager.Sample sample, float partialTick) {
      return sample == null ? 0.0F : Math.max(0.0F, ((float)(clientTick - sample.createdTick) + partialTick) / 20.0F);
   }

   public static float maxLifetimeSeconds() {
      return (float)configuredLifetimeTicks() / 20.0F;
   }

   private static long configuredLifetimeTicks() {
      return ((Integer)FullfudClientConfig.CLIENT.vfxTrailLifetimeTicks.get()).intValue();
   }

   public static long currentTick() {
      return clientTick;
   }

   public static void prepareRocketLights(float partialTick) {
      for (VfxTrailManager.TrailState state : TRAILS.values()) {
         if (state.hasHead()) {
            boolean booster = state.isBoosterActive();
            VfxLightingRegistry.updateRocket(
               state.id,
               state.interpolatedHead(partialTick),
               state.interpolatedForward(partialTick),
               booster,
               state.headSpeed,
               booster ? state.boosterScale : state.jetScale
            );
         }
      }
   }

   public static final class Sample {
      public final double x;
      public final double y;
      public final double z;
      public final float heat;
      public final float width;
      public final long createdTick;

      private Sample(double x, double y, double z, float heat, float width, long createdTick) {
         this.x = x;
         this.y = y;
         this.z = z;
         this.heat = VfxTrailManager.TrailState.clamp(heat, 0.0F, 1.0F);
         this.width = width;
         this.createdTick = createdTick;
      }
   }

   public static final class TrailState {
      private final UUID id;
      private final BoundedHistory<VfxTrailManager.Sample> samples = new BoundedHistory<>(1024);
      private VfxTrailManager.Sample lastSample;
      private boolean detached;
      private Vec3 prevHead;
      private Vec3 head;
      private Vec3 forward = Vec3.ZERO;
      private long headTick = Long.MIN_VALUE;
      private boolean boosterActive;
      private float boosterBlend;
      private float boosterScale = 1.0F;
      private float jetScale = 1.0F;
      private float headSpeed;
      private Fp5FlamingoEntity renderEntity;

      public float exhaustScale() {
         return this.jetScale + (this.boosterScale - this.jetScale) * this.boosterBlend;
      }

      public float boosterScale() {
         return this.boosterScale;
      }

      private TrailState(UUID id) {
         this.id = id;
      }

      public UUID id() {
         return this.id;
      }

      public List<VfxTrailManager.Sample> samples() {
         return this.samples;
      }

      private void markHead(Vec3 anchor, Vec3 direction, boolean booster, long tick) {
         if (this.head == null || this.head.distanceToSqr(anchor) > 1024.0) {
            this.prevHead = anchor;
            this.boosterBlend = booster ? 1.0F : 0.0F;
         } else if (tick != this.headTick) {
            this.prevHead = this.head;
            this.boosterBlend = NozzleFlareProfile.advanceBoosterBlend(this.boosterBlend, booster);
         }

         this.head = anchor;
         this.forward = isFinite(direction) && direction.lengthSqr() > 1.0E-6 ? direction.normalize() : Vec3.ZERO;
         this.headTick = tick;
         this.boosterActive = booster;
      }

      public boolean hasHead() {
         return !this.detached && this.head != null && this.prevHead != null;
      }

      public Vec3 prevHead() {
         return this.prevHead;
      }

      public Vec3 head() {
         return this.head;
      }

      public Vec3 forward() {
         return this.forward;
      }

      public Vec3 interpolatedForward(float partialTick) {
         return this.renderEntity != null && !this.renderEntity.isRemoved()
            ? Fp5ClientVfx.computeExhaustDirection(this.renderEntity, partialTick)
            : this.forward;
      }

      public long headTick() {
         return this.headTick;
      }

      public boolean isBoosterActive() {
         return this.renderEntity != null && !this.renderEntity.isRemoved() ? this.renderEntity.isBoosterActive() : this.boosterActive;
      }

      public float boosterBlend() {
         return this.boosterBlend;
      }

      public Vec3 interpolatedHead(float partialTick) {
         if (this.renderEntity != null && !this.renderEntity.isRemoved()) {
            return Fp5ClientVfx.computeNozzleAnchor(this.renderEntity, this.isBoosterActive(), partialTick);
         } else if (this.head != null && this.prevHead != null) {
            double t = Math.max(0.0, Math.min(1.0, (double)partialTick));
            return new Vec3(
               this.prevHead.x + (this.head.x - this.prevHead.x) * t,
               this.prevHead.y + (this.head.y - this.prevHead.y) * t,
               this.prevHead.z + (this.head.z - this.prevHead.z) * t
            );
         } else {
            return this.head;
         }
      }

      public boolean isDetached() {
         return this.detached;
      }

      public boolean hasGeometry() {
         return this.samples.size() >= 2;
      }

      private void add(Vec3 position, float heat, float speed, long tick) {
         if (isFinite(position)) {
            if (this.lastSample != null) {
               double dx = position.x - this.lastSample.x;
               double dy = position.y - this.lastSample.y;
               double dz = position.z - this.lastSample.z;
               double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
               if (!Double.isFinite(distance)) {
                  return;
               }

               if (distance > 32.0) {
                  this.samples.clear();
                  this.lastSample = null;
               } else {
                  if (distance < 0.1F && tick == this.lastSample.createdTick) {
                     return;
                  }

                  if (distance > 0.8F) {
                     int steps = Math.min(8, Math.max(1, (int)Math.ceil(distance / 0.8F)));

                     for (int i = 1; i <= steps; i++) {
                        double t = (double)i / steps;
                        this.addSample(this.lastSample.x + dx * t, this.lastSample.y + dy * t, this.lastSample.z + dz * t, heat, speed, tick);
                     }

                     this.lastSample = this.samples.get(this.samples.size() - 1);
                     return;
                  }
               }
            }

            this.addSample(position.x, position.y, position.z, heat, speed, tick);
            this.lastSample = this.samples.get(this.samples.size() - 1);
         }
      }

      private void addSample(double x, double y, double z, float heat, float speed, long tick) {
         float width = clamp(0.42F + speed * 0.085F, 0.42F, 1.35F);
         this.samples.add(new VfxTrailManager.Sample(x, y, z, heat, width, tick));
      }

      private void ageAndPrune(long tick) {
         long lifetime = VfxTrailManager.configuredLifetimeTicks();
         int expired = 0;

         while (expired < this.samples.size() && tick - this.samples.get(expired).createdTick > lifetime) {
            expired++;
         }

         this.samples.discardFirst(expired);
         if (this.samples.isEmpty()) {
            this.lastSample = null;
         }
      }

      private static boolean isFinite(Vec3 value) {
         return value != null && Double.isFinite(value.x) && Double.isFinite(value.y) && Double.isFinite(value.z);
      }

      private static float clamp(float value, float min, float max) {
         return Math.max(min, Math.min(max, value));
      }
   }
}
