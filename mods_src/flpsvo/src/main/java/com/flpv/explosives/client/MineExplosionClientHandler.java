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

public class MineExplosionClientHandler {
   private static List<JSONParticle> largeExplosionParticles = null;
   private static List<JSONParticle> smallExplosionParticles = null;

   public static void handle(double var0, double var2, double var4, byte var6) {
      Minecraft var7 = Minecraft.getInstance();
      if (var7.level != null && var7.player != null) {
         double var8 = var7.player.position().distanceTo(new Vec3(var0, var2, var4));
         SoundEvent var10;
         if (var8 < 20.0) {
            var10 = (SoundEvent)Explosives.EXPLOSION_CLOSE.get();
         } else if (var8 < 60.0) {
            var10 = (SoundEvent)Explosives.EXPLOSION_MEDIUM.get();
         } else if (var8 < 150.0) {
            var10 = (SoundEvent)Explosives.EXPLOSION_FAR.get();
         } else {
            var10 = (SoundEvent)Explosives.EXPLOSION_VERYFAR.get();
         }

         var7.level.playLocalSound(var0, var2, var4, var10, SoundSource.BLOCKS, 4.0F, 1.0F, false);
         if (!IvfFleet.blast(var7.level, var0, var2, var4, var6 == 0 ? 7.5 : (var6 == 2 ? 0.24 : 0.04), "he", false)) {
            WrapperWorld var11 = WrapperWorld.getWrapperFor(var7.level);
            if (var11 != null) {
               List<JSONParticle> var12 = null;
               if (var6 == 0) {
                  if (largeExplosionParticles == null) {
                     largeExplosionParticles = loadParticlesFromResource(
                        "assets/explosives/jsondefs/bullets/tm62m_explosion.json", "explosives", "tm62m_explosion"
                     );
                  }

                  var12 = largeExplosionParticles;
               } else {
                  if (smallExplosionParticles == null) {
                     smallExplosionParticles = loadParticlesFromResource(
                        "assets/explosives/jsondefs/bullets/light_mine_explosion.json", "explosives", "light_mine_explosion"
                     );
                  }

                  var12 = smallExplosionParticles;
               }

               if (var12 != null) {
                  Point3D var13 = new Point3D(var0, var2, var4);
                  AEntityC_Renderable var14 = new AEntityC_Renderable(var11, var13, new Point3D(), new Point3D()) {
                     protected void renderModel(TransformationMatrix var1, boolean var2x, float var3) {
                     }
                  };

                  for (JSONParticle var16 : var12) {
                     int var17 = var16.quantity > 0 ? var16.quantity : 1;

                     for (int var18 = 0; var18 < var17; var18++) {
                        EntityParticle var19 = new EntityParticle(var14, var16, var13, null, null);
                        var11.addEntity(var19);
                     }
                  }
               }
            }
         }
      }
   }

   private static List<JSONParticle> loadParticlesFromResource(String var0, String var1, String var2) {
      try (InputStream var3 = MineExplosionClientHandler.class.getClassLoader().getResourceAsStream(var0)) {
         if (var3 != null) {
            JSONBullet var4 = (JSONBullet)JSONParser.parseStream(var3, JSONBullet.class, var1, var2);
            if (var4 != null && var4.rendering != null && var4.rendering.particles != null) {
               return var4.rendering.particles;
            }
         }

         return new ArrayList<>();
      } catch (Exception var8) {
         Explosives.LOGGER.error("Failed to load custom particles from " + var0, var8);
         return new ArrayList<>();
      }
   }
}
