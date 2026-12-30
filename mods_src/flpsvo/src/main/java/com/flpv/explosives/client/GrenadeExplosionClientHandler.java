package com.flpv.explosives.client;

import com.flpv.explosives.Explosives;
import com.flpv.ivf.IvfFleet;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import mcinterface1201.WrapperWorld;
import minecrafttransportsimulator.baseclasses.Point3D;
import minecrafttransportsimulator.baseclasses.TransformationMatrix;
import minecrafttransportsimulator.entities.components.AEntityC_Renderable;
import minecrafttransportsimulator.entities.instances.EntityParticle;
import minecrafttransportsimulator.jsondefs.JSONBullet;
import minecrafttransportsimulator.jsondefs.JSONParticle;
import minecrafttransportsimulator.packloading.JSONParser;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

public class GrenadeExplosionClientHandler {
   private static final String[] PROFILE_NAMES = new String[]{"grenade_compact_explosion", "grenade_standard_explosion", "grenade_heavy_explosion"};
   private static final List<JSONParticle>[] PROFILE_PARTICLES = new List[PROFILE_NAMES.length];

   public static void handle(double var0, double var2, double var4, byte var6) {
      Minecraft var7 = Minecraft.getInstance();
      if (var7.level != null && var7.player != null) {
         playExplosionSound(var7, var0, var2, var4);
         if (!IvfFleet.blast(var7.level, var0, var2, var4, var6 == 0 ? 0.11 : (var6 == 1 ? 0.18 : 0.15), "he", false)) {
            WrapperWorld var8 = WrapperWorld.getWrapperFor(var7.level);
            if (var8 != null) {
               List<JSONParticle> var9 = getProfileParticles(var6);
               if (!var9.isEmpty()) {
                  Point3D var10 = new Point3D(var0, var2, var4);
                  AEntityC_Renderable var11 = new AEntityC_Renderable(var8, var10, new Point3D(), new Point3D()) {
                     protected void renderModel(TransformationMatrix var1, boolean var2x, float var3) {
                     }
                  };

                  for (JSONParticle var13 : var9) {
                     int var14 = var13.quantity > 0 ? var13.quantity : 1;

                     for (int var15 = 0; var15 < var14; var15++) {
                        EntityParticle var16 = new EntityParticle(var11, var13, var10, null, null);
                        var8.addEntity(var16);
                     }
                  }
               }
            }
         }
      }
   }

   private static void playExplosionSound(Minecraft var0, double var1, double var3, double var5) {
      double var7 = var0.player.position().distanceTo(new Vec3(var1, var3, var5));
      SoundEvent var9;
      float var10;
      if (var7 < 24.0) {
         var9 = (SoundEvent)Explosives.EXPLOSION_CLOSE.get();
         var10 = 4.0F;
      } else if (var7 < 80.0) {
         var9 = (SoundEvent)Explosives.EXPLOSION_MEDIUM.get();
         var10 = 8.0F;
      } else if (var7 < 280.0) {
         var9 = (SoundEvent)Explosives.EXPLOSION_FAR.get();
         var10 = 18.0F;
      } else {
         var9 = (SoundEvent)Explosives.EXPLOSION_VERYFAR.get();
         var10 = 20.0F;
      }

      var0.level.playLocalSound(var1, var3, var5, var9, SoundSource.NEUTRAL, var10, 1.0F, false);
   }

   private static List<JSONParticle> getProfileParticles(byte var0) {
      int var1 = Math.max(0, Math.min(PROFILE_NAMES.length - 1, var0));
      if (PROFILE_PARTICLES[var1] == null) {
         PROFILE_PARTICLES[var1] = loadParticles(PROFILE_NAMES[var1]);
      }

      return PROFILE_PARTICLES[var1].isEmpty() && var1 != 0 ? getProfileParticles((byte)0) : PROFILE_PARTICLES[var1];
   }

   private static List<JSONParticle> loadParticles(String var0) {
      try (InputStream var1 = GrenadeExplosionClientHandler.class.getClassLoader().getResourceAsStream("assets/explosives/jsondefs/bullets/" + var0 + ".json")) {
         if (var1 != null) {
            JSONBullet var2 = (JSONBullet)JSONParser.parseStream(var1, JSONBullet.class, "explosives", var0);
            if (var2 != null && var2.rendering != null && var2.rendering.particles != null) {
               return var2.rendering.particles;
            }
         }

         return new ArrayList<>();
      } catch (Exception var6) {
         Explosives.LOGGER.warn("Unable to load grenade explosion profile " + var0, var6);
         return new ArrayList<>();
      }
   }
}
