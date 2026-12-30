package com.fullfud.fullfud.client.vfx;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class VfxLightingRegistry {
   public static final int MAX_LIGHTS = 48;
   public static final int SHADER_LIGHT_SLOTS = 8;
   private static final long START_NANOS = System.nanoTime();
   private static final float REFERENCE_INTENSITY = 6.0F;
   private static final Map<String, VfxLightingRegistry.Light> LIGHTS = new LinkedHashMap<>();
   private static final List<VfxLightingRegistry.Light> SNAPSHOT = new ArrayList<>(8);
   private static final Comparator<VfxLightingRegistry.Light> LIGHT_PRIORITY = Comparator.<VfxLightingRegistry.Light>comparingInt(
         light -> light.key.startsWith("rocket:") ? 2 : (light.permanent ? 1 : 0)
      )
      .reversed()
      .thenComparingDouble(light -> light.distanceScore)
      .thenComparing(Comparator.<VfxLightingRegistry.Light>comparingDouble(light -> light.intensity).reversed());
   private static long nextEphemeralId;

   private VfxLightingRegistry() {
   }

   public static void tick() {
      Iterator<Entry<String, VfxLightingRegistry.Light>> iterator = LIGHTS.entrySet().iterator();

      while (iterator.hasNext()) {
         VfxLightingRegistry.Light light = iterator.next().getValue();
         light.ageTicks++;
         if (light.blastProfile != null) {
            updateDetonation(light, 0.0F);
         } else if (light.ephemeral || light.dynamic) {
            updateEnvelope(light);
         }

         if (light.ephemeral && light.ageTicks >= light.lifetimeTicks) {
            iterator.remove();
         }
      }
   }

   private static void updateEnvelope(VfxLightingRegistry.Light light) {
      float life = Math.max(1.0F, (float)light.lifetimeTicks);
      float t = Mth.clamp(light.ageTicks / life, 0.0F, 1.0F);
      float rise = 0.4F + 0.6F * Mth.clamp((t + 0.5F / life) / 0.1F, 0.0F, 1.0F);
      float decay = (float)Math.pow(1.0F - t, 1.5);
      float envelope = rise * decay;
      light.intensity = light.envelopePeakIntensity * envelope;
      light.radius = light.envelopePeakRadius * (0.75F + 0.25F * envelope);
      light.shadowStrength = 0.95F * Math.min(1.0F, envelope * 2.0F);
   }

   public static long addDetonationLight(Vec3 position, float intensity, float radius, float chargeKg) {
      BlastFlashProfile profile = new BlastFlashProfile(chargeKg);
      long id = addTransientLight(position, 3.6F, 3.53F, 3.31F, intensity, radius, (int)Math.ceil(profile.durationSeconds() * 20.0F), false);
      VfxLightingRegistry.Light light = LIGHTS.get("ephemeral:" + id);
      if (light != null) {
         light.blastProfile = profile;
         light.worldSpace = true;
         light.emitterRadius = profile.sourceRadius(0.15F);
         light.worldShadowId = id;
         light.flicker = 0.0F;
         updateDetonation(light, 0.0F);
         WorldLightOcclusion.request(id, position, radius);
      }

      return id;
   }

   public static void prepareDetonations(float partialTick) {
      for (VfxLightingRegistry.Light light : LIGHTS.values()) {
         if (light.blastProfile != null) {
            updateDetonation(light, Mth.clamp(partialTick, 0.0F, 1.0F));
         }
      }
   }

   private static void updateDetonation(VfxLightingRegistry.Light light, float partialTick) {
      float seconds = (light.ageTicks + partialTick) * 0.05F;
      float envelope = light.blastProfile.lightEnvelope(seconds);
      light.intensity = light.envelopePeakIntensity * envelope;
      light.radius = light.envelopePeakRadius;
      light.emitterRadius = light.blastProfile.sourceRadius(seconds);
      light.red = 3.6F;
      light.green = 3.6F * light.blastProfile.green(seconds);
      light.blue = 3.6F * light.blastProfile.blue(seconds);
      light.shadowStrength = 0.92F * Math.min(1.0F, envelope * 2.0F);
   }

   public static List<VfxLightingRegistry.Light> snapshotDetonations(Vec3 cameraPosition) {
      return snapshotDetonations(cameraPosition, 8);
   }

   public static List<VfxLightingRegistry.Light> snapshotDetonations(Vec3 cameraPosition, int requestedSlots) {
      return snapshotWorldLights(cameraPosition, requestedSlots, false);
   }

   public static List<VfxLightingRegistry.Light> snapshotWorldExplosions(Vec3 cameraPosition, int requestedSlots) {
      return snapshotWorldLights(cameraPosition, requestedSlots, true);
   }

   private static List<VfxLightingRegistry.Light> snapshotWorldLights(Vec3 cameraPosition, int requestedSlots, boolean afterglow) {
      SNAPSHOT.clear();
      if (cameraPosition != null && requestedSlots > 0) {
         for (VfxLightingRegistry.Light light : LIGHTS.values()) {
            if ((afterglow ? light.worldSpace : light.blastProfile != null) && !(light.intensity <= 0.001F)) {
               double distance = cameraPosition.distanceTo(new Vec3(light.x, light.y, light.z));
               if (!(distance > light.radius + 220.0)) {
                  light.distanceScore = distance - Math.min(90.0, light.intensity * 6.0);
                  SNAPSHOT.add(light);
               }
            }
         }

         SNAPSHOT.sort(LIGHT_PRIORITY);
         int limit = Math.min(8, requestedSlots);
         if (SNAPSHOT.size() > limit) {
            SNAPSHOT.subList(limit, SNAPSHOT.size()).clear();
         }

         return SNAPSHOT;
      } else {
         return SNAPSHOT;
      }
   }

   public static long addWorldExplosionLight(
      Vec3 position, float red, float green, float blue, float intensity, float radius, int ticks, boolean dynamic, long shadowId, float emitterRadius
   ) {
      long id = addTransientLight(position, red, green, blue, intensity, radius, ticks, dynamic);
      VfxLightingRegistry.Light light = LIGHTS.get("ephemeral:" + id);
      if (light != null) {
         light.worldSpace = true;
         light.worldShadowId = shadowId;
         light.emitterRadius = emitterRadius;
      }

      return id;
   }

   public static void updateRocket(UUID id, Vec3 position, boolean booster, float speed) {
      updateRocket(id, position, Vec3.ZERO, booster, speed);
   }

   public static void updateRocket(UUID id, Vec3 position, Vec3 forward, boolean booster, float speed) {
      updateRocket(id, position, forward, booster, speed, 1.0F);
   }

   public static void updateRocket(UUID id, Vec3 position, Vec3 forward, boolean booster, float speed, float exhaustScale) {
      if (id != null && position != null && isFinite(position)) {
         Vec3 direction = isFinite(forward) && forward.lengthSqr() > 1.0E-6 ? forward.normalize() : Vec3.ZERO;
         String key = "rocket:" + id;
         VfxLightingRegistry.Light light = LIGHTS.get(key);
         if (light == null) {
            light = new VfxLightingRegistry.Light(key, false);
            LIGHTS.put(key, light);
         }

         light.permanent = true;
         light.ephemeral = false;
         light.dynamic = false;
         light.x = position.x;
         light.y = position.y;
         light.z = position.z;
         float speedBoost = Mth.clamp(speed * 0.02F, 0.0F, 0.35F);
         light.radius = booster ? 50.0F + speedBoost * 16.0F : 28.0F;
         light.intensity = booster ? 7.5F : 3.2F;
         light.red = booster ? 4.1F : 1.95F;
         light.green = booster ? 1.05F : 0.52F;
         light.blue = booster ? 0.16F : 0.2F;
         light.flicker = booster ? 0.045F : 0.018F;
         light.shadowStrength = 0.0F;
         light.shadowRadius = booster ? 6.0F : 2.6F;
         light.volumetric = false;
         light.ageTicks = 0;
         light.lifetimeTicks = Integer.MAX_VALUE;
         String glareKey = "rocketglare:" + id;
         VfxLightingRegistry.Light glare = LIGHTS.get(glareKey);
         if (glare == null) {
            glare = new VfxLightingRegistry.Light(glareKey, false);
            LIGHTS.put(glareKey, glare);
         }

         glare.permanent = true;
         glare.ephemeral = false;
         glare.dynamic = false;
         Vec3 hotExhaust = position.subtract(direction.scale((booster ? 1.1 : 0.55) * exhaustScale));
         glare.x = hotExhaust.x;
         glare.y = hotExhaust.y;
         glare.z = hotExhaust.z;
         glare.radius = booster ? 16.0F : 8.0F;
         glare.intensity = booster ? 22.0F : 8.5F;
         glare.red = booster ? 6.6F : 3.1F;
         glare.green = booster ? 4.9F : 1.8F;
         glare.blue = booster ? 3.2F : 1.1F;
         glare.flicker = 0.055F;
         glare.shadowStrength = 0.0F;
         glare.shadowRadius = 1.0F;
         glare.volumetric = false;
         glare.ageTicks = 0;
         glare.lifetimeTicks = Integer.MAX_VALUE;
         light.radius *= exhaustScale;
         light.intensity *= exhaustScale;
         glare.radius *= exhaustScale;
         glare.intensity *= exhaustScale;
         trimLights();
      }
   }

   public static void removeRocket(UUID id) {
      if (id != null) {
         LIGHTS.remove("rocket:" + id);
         LIGHTS.remove("rocketglare:" + id);
      }
   }

   public static void fadeRocket(UUID id, int fadeTicks) {
      VfxLightingRegistry.Light light = LIGHTS.get("rocket:" + id);
      if (light != null) {
         light.permanent = false;
         light.ephemeral = true;
         light.dynamic = true;
         light.envelopePeakIntensity = light.intensity;
         light.envelopePeakRadius = light.radius;
         light.ageTicks = 0;
         light.lifetimeTicks = Math.max(1, fadeTicks);
      }

      VfxLightingRegistry.Light glare = LIGHTS.get("rocketglare:" + id);
      if (glare != null) {
         glare.permanent = false;
         glare.ephemeral = true;
         glare.dynamic = true;
         glare.envelopePeakIntensity = glare.intensity;
         glare.envelopePeakRadius = glare.radius;
         glare.ageTicks = 0;
         glare.lifetimeTicks = Math.max(1, fadeTicks);
      }
   }

   public static long addTransientLight(Vec3 position, float red, float green, float blue, float intensity, float radius, int lifetimeTicks) {
      return addTransientLight(position, red, green, blue, intensity, radius, lifetimeTicks, false);
   }

   public static long addTransientLight(Vec3 position, float red, float green, float blue, float intensity, float radius, int lifetimeTicks, boolean dynamic) {
      if (position != null && isFinite(position)) {
         long id = ++nextEphemeralId;
         VfxLightingRegistry.Light light = new VfxLightingRegistry.Light("ephemeral:" + id, true);
         light.x = position.x;
         light.y = position.y;
         light.z = position.z;
         light.red = red;
         light.green = green;
         light.blue = blue;
         light.intensity = intensity;
         light.radius = radius;
         light.shadowRadius = Math.max(1.0F, radius * 0.35F);
         light.shadowStrength = 0.92F;
         light.flicker = dynamic ? 0.06F : 0.02F;
         light.lifetimeTicks = Math.max(1, lifetimeTicks);
         light.dynamic = dynamic;
         light.envelopePeakIntensity = intensity;
         light.envelopePeakRadius = radius;
         if (dynamic) {
            updateEnvelope(light);
         }

         LIGHTS.put(light.key, light);
         trimLights();
         return id;
      } else {
         return -1L;
      }
   }

   private static void trimLights() {
      while (LIGHTS.size() > 48) {
         String oldestEphemeral = null;

         for (Entry<String, VfxLightingRegistry.Light> entry : LIGHTS.entrySet()) {
            if (entry.getValue().ephemeral) {
               oldestEphemeral = entry.getKey();
               break;
            }
         }

         LIGHTS.remove(oldestEphemeral != null ? oldestEphemeral : LIGHTS.keySet().iterator().next());
      }
   }

   public static long addLaunchPadLight(Vec3 position) {
      long id = addTransientLight(position, 4.8F, 1.55F, 0.36F, 9.5F, 40.0F, 110, true);
      VfxLightingRegistry.Light light = LIGHTS.get("ephemeral:" + id);
      if (light != null) {
         light.shadowStrength = 0.0F;
         light.volumetric = false;
         light.flicker = 0.07F;
      }

      return id;
   }

   public static void remove(long id) {
      LIGHTS.remove("ephemeral:" + id);
   }

   public static boolean isEmpty() {
      return LIGHTS.isEmpty();
   }

   public static void clear() {
      LIGHTS.clear();
      SNAPSHOT.clear();
      WorldLightOcclusion.clear();
   }

   public static List<VfxLightingRegistry.Light> snapshot(Vec3 cameraPosition, int requestedSlots) {
      return snapshot(cameraPosition, requestedSlots, null);
   }

   public static List<VfxLightingRegistry.Light> snapshot(Vec3 cameraPosition, int requestedSlots, LongRangeVisibility visibility) {
      SNAPSHOT.clear();
      if (cameraPosition != null && requestedSlots > 0) {
         for (VfxLightingRegistry.Light light : LIGHTS.values()) {
            double dx = light.x - cameraPosition.x;
            double dy = light.y - cameraPosition.y;
            double dz = light.z - cameraPosition.z;
            double distance = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if ((light.permanent || !(distance > 220.0 + (light.worldSpace ? light.radius : 0.0)))
               && (!light.permanent || !(distance > 320.0))
               && (visibility == null || visibility.visible(light.x, light.y, light.z, Math.max(100.0, (double)light.radius)))) {
               light.distanceScore = distance - Math.min(90.0, light.intensity * 6.0);
               SNAPSHOT.add(light);
            }
         }

         SNAPSHOT.sort(LIGHT_PRIORITY);
         int limit = Math.min(8, Math.min(requestedSlots, SNAPSHOT.size()));
         int targetTransient = limit >= 6 ? 3 : (limit >= 3 ? 1 : 0);
         int selectedTransient = 0;

         for (int i = 0; i < limit; i++) {
            if (SNAPSHOT.get(i).ephemeral) {
               selectedTransient++;
            }
         }

         for (int candidate = limit; candidate < SNAPSHOT.size() && selectedTransient < targetTransient; candidate++) {
            if (SNAPSHOT.get(candidate).ephemeral) {
               for (int replace = limit - 1; replace >= 0; replace--) {
                  if (SNAPSHOT.get(replace).permanent) {
                     VfxLightingRegistry.Light displaced = SNAPSHOT.get(replace);
                     SNAPSHOT.set(replace, SNAPSHOT.get(candidate));
                     SNAPSHOT.set(candidate, displaced);
                     selectedTransient++;
                     break;
                  }
               }
            }
         }

         if (SNAPSHOT.size() > limit) {
            SNAPSHOT.subList(limit, SNAPSHOT.size()).clear();
         }

         return SNAPSHOT;
      } else {
         return SNAPSHOT;
      }
   }

   public static void sampleRadiance(double x, double y, double z, float nightBoost, float[] out) {
      float red = 0.0F;
      float green = 0.0F;
      float blue = 0.0F;

      for (VfxLightingRegistry.Light light : LIGHTS.values()) {
         double dx = light.x - x;
         double dy = light.y - y;
         double dz = light.z - z;
         double distanceSq = dx * dx + dy * dy + dz * dz;
         double radius = light.radius;
         if (!(radius <= 0.0) && !(distanceSq >= radius * radius)) {
            double distance = Math.sqrt(distanceSq);
            double falloff = 1.0 - distance / radius;
            double attenuation = falloff * falloff;
            float chromaPeak = Math.max(light.red, Math.max(light.green, light.blue));
            if (!(chromaPeak <= 0.0F)) {
               float energy = (float)(attenuation * nightBoost) * Mth.clamp(effectiveLightIntensity(light) / 6.0F, 0.0F, 1.75F);
               red += light.red / chromaPeak * energy;
               green += light.green / chromaPeak * energy;
               blue += light.blue / chromaPeak * energy;
            }
         }
      }

      out[0] = red / (1.0F + red * 0.55F);
      out[1] = green / (1.0F + green * 0.55F);
      out[2] = blue / (1.0F + blue * 0.55F);
   }

   public static float effectiveLightIntensity(VfxLightingRegistry.Light light) {
      if (light == null) {
         return 0.0F;
      } else if (light.flicker <= 0.0F) {
         return light.intensity;
      } else {
         float time = (float)(System.nanoTime() - START_NANOS) * 1.0E-9F;
         float phase = (light.key.hashCode() & 1023) * 0.0061F;
         float primary = (float)Math.sin(time * 11.0F + phase);
         float secondary = (float)Math.sin(time * 23.0F + phase * 2.7F);
         float amount = Mth.clamp(light.flicker, 0.0F, 0.35F);
         return Math.max(0.0F, light.intensity * (1.0F + amount * (primary * 0.6F + secondary * 0.4F)));
      }
   }

   public static int size() {
      return LIGHTS.size();
   }

   public static int activeExplosionLightCount() {
      int count = 0;

      for (VfxLightingRegistry.Light light : LIGHTS.values()) {
         if (light.ephemeral) {
            count++;
         }
      }

      return count;
   }

   private static boolean isFinite(Vec3 value) {
      return value != null && Double.isFinite(value.x) && Double.isFinite(value.y) && Double.isFinite(value.z);
   }

   public static final class Light {
      public final String key;
      public double x;
      public double y;
      public double z;
      public float red;
      public float green;
      public float blue;
      public float intensity;
      public float radius;
      public float flicker;
      public float shadowStrength;
      public float shadowRadius;
      public int ageTicks;
      public int lifetimeTicks;
      public boolean ephemeral;
      public boolean permanent;
      public boolean dynamic;
      public boolean volumetric = false;
      public float envelopePeakIntensity;
      public float envelopePeakRadius;
      public double distanceScore;
      public BlastFlashProfile blastProfile;
      public boolean worldSpace;
      public float emitterRadius;
      public long worldShadowId = -1L;

      private Light(String key, boolean ephemeral) {
         this.key = key;
         this.ephemeral = ephemeral;
         this.lifetimeTicks = ephemeral ? 20 : Integer.MAX_VALUE;
      }
   }
}
