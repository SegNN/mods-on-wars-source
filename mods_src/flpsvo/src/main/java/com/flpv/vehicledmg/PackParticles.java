package com.flpv.vehicledmg;

import com.flpv.FLPV;
import com.flpv.vehicledmg.model.ParticleTaming;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.items.components.AItemPack;
import minecrafttransportsimulator.jsondefs.AJSONInteractableEntity;
import minecrafttransportsimulator.jsondefs.AJSONItem;
import minecrafttransportsimulator.jsondefs.AJSONMultiModelProvider;
import minecrafttransportsimulator.jsondefs.JSONAnimationDefinition;
import minecrafttransportsimulator.jsondefs.JSONCollisionBox;
import minecrafttransportsimulator.jsondefs.JSONCollisionGroup;
import minecrafttransportsimulator.jsondefs.JSONParticle;
import minecrafttransportsimulator.jsondefs.JSONSound;
import minecrafttransportsimulator.jsondefs.JSONParticle.JSONSubParticle;
import minecrafttransportsimulator.packloading.PackParser;

public final class PackParticles {
   private static final Set<Object> DONE = Collections.newSetFromMap(new IdentityHashMap<>());
   private static boolean applied;
   private static int lastChanged;
   private static int lastSilenced;

   private PackParticles() {
   }

   public static PackParticles.Mode mode() {
      String var0 = System.getProperty("flpv.vdmg.packParticles", "tame");
      if ("off".equalsIgnoreCase(var0)) {
         return PackParticles.Mode.OFF;
      } else {
         return "pack".equalsIgnoreCase(var0) ? PackParticles.Mode.PACK : PackParticles.Mode.TAME;
      }
   }

   public static synchronized boolean applied() {
      return applied;
   }

   public static synchronized int lastChanged() {
      return lastChanged;
   }

   public static synchronized int lastSilenced() {
      return lastSilenced;
   }

   public static boolean silencePackExplosions() {
      return !"pack".equalsIgnoreCase(System.getProperty("flpv.vdmg.packExplosionSounds", "off"));
   }

   public static synchronized void reset() {
      DONE.clear();
      applied = false;
      lastChanged = 0;
      lastSilenced = 0;
   }

   public static synchronized int apply() {
      PackParticles.Mode var0 = mode();
      boolean var1 = silencePackExplosions();
      int var2 = 0;
      int var3 = 0;

      try {
         for (AItemPack var5 : PackParser.getAllPackItems()) {
            AJSONItem var6 = var5.definition;
            if (var6 instanceof AJSONMultiModelProvider var7 && var7.rendering != null) {
               if (var0 != PackParticles.Mode.PACK && var7.rendering.particles != null) {
                  ParticleTaming.Hull var8 = null;
                  boolean var9 = false;

                  for (JSONParticle var11 : var7.rendering.particles) {
                     if (var11 != null && isDestruction(var11.activeAnimations)) {
                        if (!var9) {
                           var8 = var6 instanceof AJSONInteractableEntity ? hullOf((AJSONInteractableEntity)var6) : null;
                           var9 = true;
                        }

                        var2 += process(var11, var8, var0);
                     }
                  }
               }

               if (var1 && var7.rendering.sounds != null) {
                  for (JSONSound var14 : var7.rendering.sounds) {
                     if (var14 != null
                        && isDestruction(var14.activeAnimations)
                        && ParticleTaming.isExplosionSound(var14.name, var14.looping)
                        && DONE.add(var14)) {
                        var14.minDistanceVolume = 0.0;
                        var14.middleDistanceVolume = 0.0;
                        var14.maxDistanceVolume = 0.0;
                        var3++;
                     }
                  }
               }
            }
         }
      } catch (Throwable var12) {
         FLPV.LOGGER.warn("[VehicleDamage] adjusting the destruction effects of the packs failed", var12);
      }

      applied = true;
      lastChanged = var2;
      lastSilenced = var3;
      return var2 + var3;
   }

   public static boolean isDestruction(JSONParticle var0) {
      return isDestruction(var0.activeAnimations);
   }

   public static boolean isDestruction(List<JSONAnimationDefinition> var0) {
      if (var0 == null) {
         return false;
      } else {
         for (JSONAnimationDefinition var2 : var0) {
            if (var2 != null && "damage_totaled".equals(var2.variable)) {
               return true;
            }
         }

         return false;
      }
   }

   private static int process(JSONParticle var0, ParticleTaming.Hull var1, PackParticles.Mode var2) {
      if (!DONE.add(var0)) {
         return 0;
      } else {
         int var3 = 0;
         if (var2 == PackParticles.Mode.OFF) {
            if (var0.quantity != 0) {
               var0.quantity = 0;
               var3 = 1;
            }

            return var3;
         } else {
            ParticleTaming.Params var4 = read(var0);
            ParticleTaming.tame(var4, var1, true);
            write(var0, var4);
            var3 = 1;
            if (var0.subParticles != null) {
               for (JSONSubParticle var6 : var0.subParticles) {
                  if (var6 != null && var6.particle != null && DONE.add(var6.particle)) {
                     ParticleTaming.Params var7 = read(var6.particle);
                     ParticleTaming.tame(var7, var1, false);
                     write(var6.particle, var7);
                     var3++;
                  }
               }
            }

            return var3;
         }
      }
   }

   public static ParticleTaming.Params read(JSONParticle var0) {
      ParticleTaming.Params var1 = new ParticleTaming.Params();
      var1.pos = arr(var0.pos);
      var1.spread = arr(var0.spreadRandomness);
      var1.initial = arr(var0.initialVelocity);
      var1.movement = arr(var0.movementVelocity);
      var1.terminal = arr(var0.terminalVelocity);
      var1.duration = var0.duration;
      var1.movementDuration = var0.movementDuration;
      var1.quantity = var0.quantity;
      var1.scale = var0.scale == null ? 0.0F : (float)Math.max(var0.scale.x, Math.max(var0.scale.y, var0.scale.z));
      var1.toScale = var0.toScale;
      var1.stopsOnGround = var0.stopsOnGround;
      var1.ignoreCollision = var0.ignoreCollision;
      var1.spawnEveryTick = var0.spawnEveryTick;
      String var2 = var0.texture;
      if (var2 == null && var0.textureList != null && !var0.textureList.isEmpty()) {
         var2 = (String)var0.textureList.get(0);
      }

      if (var2 == null && var0.type != null) {
         var2 = var0.type.name();
      }

      var1.texture = var2 == null ? "" : var2;
      return var1;
   }

   static void write(JSONParticle var0, ParticleTaming.Params var1) {
      var0.pos = pt(var1.pos);
      var0.spreadRandomness = pt(var1.spread);
      var0.initialVelocity = pt(var1.initial);
      var0.movementVelocity = pt(var1.movement);
      var0.terminalVelocity = pt(var1.terminal);
      var0.duration = var1.duration;
      var0.movementDuration = var1.movementDuration;
      var0.quantity = var1.quantity;
      var0.scale = var1.scale <= 0.0F
         ? null
         : (
            var0.scale == null
               ? new Point3D(var1.scale, var1.scale, var1.scale)
               : new Point3D(Math.min(var0.scale.x, var1.scale), Math.min(var0.scale.y, var1.scale), Math.min(var0.scale.z, var1.scale))
         );
      var0.toScale = var1.toScale;
      var0.stopsOnGround = var1.stopsOnGround;
   }

   private static double[] arr(Point3D var0) {
      return var0 == null ? null : new double[]{var0.x, var0.y, var0.z};
   }

   private static Point3D pt(double[] var0) {
      return var0 == null ? null : new Point3D(var0[0], var0[1], var0[2]);
   }

   static ParticleTaming.Hull hullOf(AJSONInteractableEntity var0) {
      if (var0.collisionGroups == null) {
         return null;
      } else {
         double var1 = Double.MAX_VALUE;
         double var3 = Double.MAX_VALUE;
         double var5 = Double.MAX_VALUE;
         double var7 = -Double.MAX_VALUE;
         double var9 = -Double.MAX_VALUE;
         double var11 = -Double.MAX_VALUE;
         int var13 = 0;

         for (JSONCollisionGroup var15 : var0.collisionGroups) {
            if (var15 != null && var15.collisions != null && !var15.isInterior) {
               for (JSONCollisionBox var17 : var15.collisions) {
                  if (var17 != null && var17.pos != null && !var17.isInterior) {
                     double var18 = var17.width / 2.0;
                     double var20 = var17.height / 2.0;
                     var1 = Math.min(var1, var17.pos.x - var18);
                     var7 = Math.max(var7, var17.pos.x + var18);
                     var3 = Math.min(var3, var17.pos.y - var20);
                     var9 = Math.max(var9, var17.pos.y + var20);
                     var5 = Math.min(var5, var17.pos.z - var18);
                     var11 = Math.max(var11, var17.pos.z + var18);
                     var13++;
                  }
               }
            }
         }

         return var13 == 0 ? null : new ParticleTaming.Hull(var1, var7, var3, var9, var5, var11);
      }
   }

   public static enum Mode {
      TAME,
      OFF,
      PACK;
   }
}
