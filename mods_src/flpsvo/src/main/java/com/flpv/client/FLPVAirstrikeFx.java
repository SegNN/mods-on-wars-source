package com.flpv.client;

import com.flpv.FLPV;
import com.flpv.FLPVSoundEvents;
import com.flpv.ivf.IvfFleet;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.ColorRGB;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.baseclasses.TransformationMatrix;
import minecrafttransportsimulator.entities.components.AEntityC_Renderable;
import minecrafttransportsimulator.entities.instances.EntityParticle;
import minecrafttransportsimulator.jsondefs.JSONBullet;
import minecrafttransportsimulator.jsondefs.JSONParticle;
import minecrafttransportsimulator.jsondefs.JSONParticle.ParticleRenderingOrientation;
import minecrafttransportsimulator.jsondefs.JSONParticle.ParticleSpawningOrientation;
import minecrafttransportsimulator.jsondefs.JSONParticle.ParticleType;
import minecrafttransportsimulator.packloading.JSONParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class FLPVAirstrikeFx {
   private static final List<FLPVAirstrikeFx.BallisticExplosionInstance> ACTIVE_EXPLOSIONS = new ArrayList<>();
   private static final List<FLPVAirstrikeFx.DelayedSoundInstance> PENDING_SOUNDS = new ArrayList<>();
   private static List<JSONParticle> SOLNTSEPEK_PARTICLES = null;

   private FLPVAirstrikeFx() {
   }

   private static synchronized List<JSONParticle> getSolntsepekParticles() {
      if (SOLNTSEPEK_PARTICLES == null) {
         try (InputStream var0 = FLPVAirstrikeFx.class.getClassLoader().getResourceAsStream("assets/explosives/jsondefs/bullets/solntsepek_explosion.json")) {
            if (var0 != null) {
               JSONBullet var1 = (JSONBullet)JSONParser.parseStream(var0, JSONBullet.class, "explosives", "solntsepek_explosion");
               if (var1 != null && var1.rendering != null && var1.rendering.particles != null) {
                  SOLNTSEPEK_PARTICLES = var1.rendering.particles;
               }
            }
         } catch (Exception var5) {
            FLPV.LOGGER.error("Failed to load Solntsepek explosion profile", var5);
         }

         if (SOLNTSEPEK_PARTICLES == null) {
            SOLNTSEPEK_PARTICLES = Collections.emptyList();
         }
      }

      return SOLNTSEPEK_PARTICLES;
   }

   public static void play(double var0, double var2, double var4, float var6) {
      Minecraft var7 = Minecraft.getInstance();
      if (var7.player != null && var7.level != null) {
         Vec3 var8 = new Vec3(var0, var2, var4);
         double var9 = var7.player.position().distanceTo(var8);
         FLPVConcussionFX.applyExplosionImpact((float)var9);
         FLPVConcussionFX.triggerBlastShake((float)var9);
         FLPVShockwaveRenderer.addShockwave(var0, var2, var4, Math.max(var6 * 1.8F, 75.0F));
         if (var9 <= 1000.0) {
            int var11 = (int)Math.round(var9 / 17.15);
            float var12 = (float)Mth.clamp(1.0 - var9 / 1000.0 * 0.82, 0.18, 1.0);
            if (var11 <= 0) {
               playExplosionSoundsDirect(var7.level, var0, var2, var4, var9, var12);
            } else {
               PENDING_SOUNDS.add(new FLPVAirstrikeFx.DelayedSoundInstance(var0, var2, var4, var9, var12, var11));
            }
         }

         if (!IvfFleet.blast(var7.level, var0, var2, var4, 480.0, "he", false)) {
            float var13;
            if (var9 < 80.0) {
               var13 = 0.55F;
            } else if (var9 < 200.0) {
               var13 = 0.35F;
            } else if (var9 < 500.0) {
               var13 = 0.15F;
            } else {
               var13 = 0.06F;
            }

            ACTIVE_EXPLOSIONS.add(new FLPVAirstrikeFx.BallisticExplosionInstance(var7.level, var0, var2, var4, var6, var13, var9));
         }
      }
   }

   public static void clientTick() {
      FLPVShockwaveRenderer.clientTick();
      Minecraft var0 = Minecraft.getInstance();
      if (!PENDING_SOUNDS.isEmpty() && var0.level != null) {
         Iterator var1 = PENDING_SOUNDS.iterator();

         while (var1.hasNext()) {
            FLPVAirstrikeFx.DelayedSoundInstance var2 = (FLPVAirstrikeFx.DelayedSoundInstance)var1.next();
            var2.remainingTicks--;
            if (var2.remainingTicks <= 0) {
               var1.remove();
               playExplosionSoundsDirect(var0.level, var2.x, var2.y, var2.z, var2.dist, var2.vol);
            }
         }
      }

      if (!ACTIVE_EXPLOSIONS.isEmpty()) {
         Iterator var3 = ACTIVE_EXPLOSIONS.iterator();

         while (var3.hasNext()) {
            FLPVAirstrikeFx.BallisticExplosionInstance var4 = (FLPVAirstrikeFx.BallisticExplosionInstance)var3.next();
            var4.tick();
            if (var4.isFinished()) {
               var3.remove();
            }
         }
      }
   }

   private static void playExplosionSoundsDirect(ClientLevel var0, double var1, double var3, double var5, double var7, float var9) {
      if (var0 != null) {
         if (var7 <= 150.0) {
            var0.playLocalSound(var1, var3, var5, (SoundEvent)FLPVSoundEvents.AIRSTRIKE_BOOM_MORTAR.get(), SoundSource.BLOCKS, var9 * 1.5F, 1.0F, false);
            var0.playLocalSound(var1, var3, var5, (SoundEvent)FLPVSoundEvents.AIRSTRIKE_BOOM_MAIN.get(), SoundSource.BLOCKS, var9 * 1.8F, 1.0F, false);
            var0.playLocalSound(var1, var3, var5, (SoundEvent)FLPVSoundEvents.AIRSTRIKE_BOOM_CORE.get(), SoundSource.BLOCKS, var9 * 2.0F, 0.75F, false);
         } else if (var7 <= 400.0) {
            var0.playLocalSound(var1, var3, var5, (SoundEvent)FLPVSoundEvents.AIRSTRIKE_BOOM_MAIN.get(), SoundSource.BLOCKS, var9 * 1.5F, 0.95F, false);
            var0.playLocalSound(var1, var3, var5, (SoundEvent)FLPVSoundEvents.AIRSTRIKE_BOOM_PLANE.get(), SoundSource.BLOCKS, var9 * 1.6F, 0.9F, false);
         } else {
            var0.playLocalSound(var1, var3, var5, (SoundEvent)FLPVSoundEvents.AIRSTRIKE_BOOM_DISTANT.get(), SoundSource.BLOCKS, var9 * 3.0F, 0.65F, false);
         }
      }
   }

   public static void setParticleScale(JSONParticle var0, float var1) {
      if (var0 != null) {
         try {
            Field var2 = JSONParticle.class.getField("scale");
            if (var2.getType() == float.class) {
               var2.setFloat(var0, var1);
            } else {
               var2.set(var0, new Point3D(var1, var1, var1));
            }
         } catch (Throwable var3) {
         }
      }
   }

   public static void setParticleToScale(JSONParticle var0, float var1) {
      if (var0 != null) {
         try {
            Field var2 = JSONParticle.class.getField("toScale");
            if (var2.getType() == float.class) {
               var2.setFloat(var0, var1);
            } else {
               var2.set(var0, new Point3D(var1, var1, var1));
            }
         } catch (Throwable var3) {
         }
      }
   }

   public static void spawnTrailParticle(double var0, double var2, double var4, double var6, double var8, double var10) {
      Minecraft var12 = Minecraft.getInstance();
      if (var12.level != null) {
         WrapperWorld var13 = WrapperWorld.getWrapperFor(var12.level);
         if (var13 != null) {
            try {
               JSONParticle var14 = new JSONParticle();
               var14.type = ParticleType.SMOKE;
               var14.spawningOrientation = ParticleSpawningOrientation.WORLD;
               var14.renderingOrientation = ParticleRenderingOrientation.PLAYER;
               var14.duration = 160;
               var14.transparency = 0.88F;
               var14.toTransparency = 0.0F;
               var14.fadeTransparencyTime = 160;
               var14.fadeOutTransparencyTime = 160;
               setParticleScale(var14, 1.35F);
               setParticleToScale(var14, 4.8F);
               var14.fadeScaleTime = 160;
               var14.fadeOutScaleTime = 160;
               var14.color = new ColorRGB("E8EBEF");
               var14.toColor = new ColorRGB("D8DCE0");
               var14.isBlended = true;
               var14.ignoreCollision = true;
               var14.initialVelocity = new Point3D(var6, var8, var10);
               var14.movementVelocity = new Point3D(0.0, 0.005, 0.0);
               var14.terminalVelocity = new Point3D(0.0, 0.02, 0.0);
               AEntityC_Renderable var15 = new AEntityC_Renderable(var13, new Point3D(var0, var2, var4), new Point3D(), new Point3D()) {
                  protected void renderModel(TransformationMatrix var1, boolean var2x, float var3) {
                  }
               };
               EntityParticle var16 = new EntityParticle(var15, var14, new Point3D(var0, var2, var4), null, null);
               var13.addEntity(var16);
            } catch (Throwable var17) {
            }
         }
      }
   }

   private static final class BallisticExplosionInstance {
      private final ClientLevel level;
      private final WrapperWorld world;
      private final AEntityC_Renderable dummy;
      private final double x;
      private final double y;
      private final double z;
      private final float radius;
      private final float detail;
      private final double distToPlayer;
      private int age = 0;
      private static final int MAX_AGE = 50;

      private BallisticExplosionInstance(ClientLevel var1, double var2, double var4, double var6, float var8, float var9, double var10) {
         this.level = var1;
         this.x = var2;
         this.y = var4;
         this.z = var6;
         this.radius = var8;
         this.detail = var9;
         this.distToPlayer = var10;
         this.world = WrapperWorld.getWrapperFor(var1);
         if (this.world != null) {
            this.dummy = new AEntityC_Renderable(this.world, new Point3D(var2, var4, var6), new Point3D(), new Point3D()) {
               protected void renderModel(TransformationMatrix var1, boolean var2x, float var3) {
               }
            };
         } else {
            this.dummy = null;
         }
      }

      private boolean isFinished() {
         return this.age > 50 || this.dummy == null;
      }

      private void spawnIvParticle(JSONParticle var1, double var2, double var4, double var6) {
         if (this.dummy != null && this.world != null && var1 != null) {
            if (var1.spawningOrientation == null) {
               var1.spawningOrientation = ParticleSpawningOrientation.WORLD;
            }

            if (var1.renderingOrientation == null) {
               var1.renderingOrientation = ParticleRenderingOrientation.PLAYER;
            }

            EntityParticle var8 = new EntityParticle(this.dummy, var1, new Point3D(var2, var4, var6), null, null);
            this.world.addEntity(var8);
         }
      }

      private void tick() {
         if (this.dummy != null && this.world != null) {
            try {
               this.age++;
               RandomSource var1 = this.level.random;
               if (this.age == 1) {
                  List<JSONParticle> var2 = FLPVAirstrikeFx.getSolntsepekParticles();
                  Point3D var3 = new Point3D(this.x, this.y, this.z);

                  for (JSONParticle var5 : var2) {
                     int var6 = var5.quantity > 0 ? var5.quantity : 1;
                     int var7 = Math.max(1, Math.round(var6 * this.detail));

                     for (int var8 = 0; var8 < var7; var8++) {
                        this.spawnIvParticle(var5, var3.x, var3.y, var3.z);
                     }
                  }

                  if (this.distToPlayer > 60.0 && this.distToPlayer < 550.0) {
                     JSONParticle var15 = new JSONParticle();
                     var15.type = ParticleType.GENERIC;
                     var15.isBright = true;
                     var15.spawningOrientation = ParticleSpawningOrientation.WORLD;
                     var15.renderingOrientation = ParticleRenderingOrientation.PLAYER;
                     var15.duration = 10;
                     var15.transparency = 1.0F;
                     var15.toTransparency = 0.0F;
                     float var17 = (float)Math.min(65.0, 18.0 + this.distToPlayer * 0.08);
                     FLPVAirstrikeFx.setParticleScale(var15, var17);
                     FLPVAirstrikeFx.setParticleToScale(var15, var17 * 1.5F);
                     var15.texture = "mtsofficialpack:textures/bullets/sparkbullet0_translucent.png";
                     var15.initialVelocity = new Point3D(0.0, 0.2, 0.0);
                     this.spawnIvParticle(var15, this.x, this.y + 2.0, this.z);
                  }
               }

               if (this.age >= 2 && this.age <= 20 && var1.nextFloat() < 0.7F && this.detail >= 0.3F) {
                  int var13 = Math.max(1, Math.round((this.age < 8 ? 6 : 2) * this.detail));

                  for (int var14 = 0; var14 < var13; var14++) {
                     double var16 = var1.nextDouble() * Math.PI * 2.0;
                     double var18 = var1.nextDouble() * 1.413716694115407;
                     double var19 = 1.2 + var1.nextDouble() * 2.5;
                     JSONParticle var10 = new JSONParticle();
                     var10.type = ParticleType.FLAME;
                     var10.spawningOrientation = ParticleSpawningOrientation.WORLD;
                     var10.renderingOrientation = ParticleRenderingOrientation.PLAYER;
                     var10.isBright = true;
                     var10.duration = 30 + var1.nextInt(30);
                     var10.transparency = 1.0F;
                     var10.toTransparency = 0.0F;
                     float var11 = 0.8F + var1.nextFloat() * 0.8F;
                     FLPVAirstrikeFx.setParticleScale(var10, var11);
                     FLPVAirstrikeFx.setParticleToScale(var10, 0.1F);
                     var10.stopsOnGround = true;
                     var10.color = var1.nextFloat() < 0.6F ? new ColorRGB("FFB833") : new ColorRGB("FF6010");
                     var10.initialVelocity = new Point3D(
                        Math.sin(var18) * Math.cos(var16) * var19, Math.cos(var18) * var19 + 0.3, Math.sin(var18) * Math.sin(var16) * var19
                     );
                     var10.movementVelocity = new Point3D(0.0, -0.05, 0.0);
                     this.spawnIvParticle(var10, this.x + var1.nextGaussian() * 0.8, this.y + 0.5, this.z + var1.nextGaussian() * 0.8);
                  }
               }
            } catch (Throwable var12) {
            }
         }
      }
   }

   private static final class DelayedSoundInstance {
      final double x;
      final double y;
      final double z;
      final double dist;
      final float vol;
      int remainingTicks;

      DelayedSoundInstance(double var1, double var3, double var5, double var7, float var9, int var10) {
         this.x = var1;
         this.y = var3;
         this.z = var5;
         this.dist = var7;
         this.vol = var9;
         this.remainingTicks = var10;
      }
   }
}
