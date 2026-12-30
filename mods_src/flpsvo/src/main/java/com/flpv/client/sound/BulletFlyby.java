package com.flpv.client.sound;

import com.tacz.guns.entity.EntityKineticBullet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "flpv",
   value = {Dist.CLIENT}
)
public final class BulletFlyby {
   private static final double SNAP = 5.0;
   private static final double HISS = 10.0;
   private static final double FAST = 210.0;
   private static final double SHOT_NEAR = 2.5;
   private static final int SHOOTER = Integer.MIN_VALUE;
   private static final List<BulletFlyby.Flight> FLIGHTS = new ArrayList<>();

   private BulletFlyby() {
   }

   @SubscribeEvent
   public static void onJoin(EntityJoinLevelEvent var0) {
      if (var0.getLevel().isClientSide() && var0.getEntity() instanceof EntityKineticBullet var1 && FLIGHTS.size() < 300) {
         FLIGHTS.add(new BulletFlyby.Flight(var1));
      }
   }

   @SubscribeEvent
   public static void onTick(ClientTickEvent var0) {
      if (var0.phase == Phase.END && !FLIGHTS.isEmpty()) {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.level != null && var1.player != null) {
            Vec3 var2 = GunSounds.ear();
            int var3 = 0;
            Iterator var4 = FLIGHTS.iterator();

            while (var4.hasNext()) {
               BulletFlyby.Flight var5 = (BulletFlyby.Flight)var4.next();
               Vec3 var6 = var5.from;
               Vec3 var7 = var5.bullet.position();
               Vec3 var8 = var7.subtract(var6);
               var5.from = var7;
               Entity var9 = var5.bullet.getOwner();
               if (var9 != var1.player && var5.bullet.level() == var1.level && (var9 != null || !(var5.start.distanceToSqr(var2) < 6.25))) {
                  boolean var10 = var5.bullet.isRemoved();
                  double var11 = var8.lengthSqr();
                  if (var11 > 0.01) {
                     double var13 = var2.subtract(var6).dot(var8) / var11;
                     if (var13 > 0.0 && var13 < 1.0) {
                        Vec3 var15 = var6.add(var8.scale(var13));
                        double var16 = var15.distanceTo(var2);
                        if (var16 < 10.0 && var3 < 3) {
                           var3++;
                           boolean var18 = var16 < 5.0 && Math.sqrt(var11) * 20.0 > 210.0;
                           float var19 = (float)(1.0 - var16 / 12.0);
                           GunSounds.play(
                              var18 ? "gun.crack" : "gun.whizz",
                              var18 ? var19 : var19 * 0.8F,
                              0.92F + var1.level.random.nextFloat() * 0.16F,
                              var15,
                              Integer.MIN_VALUE,
                              8
                           );
                        }

                        var10 = true;
                     }
                  }

                  if (var10) {
                     var4.remove();
                  }
               } else {
                  var4.remove();
               }
            }
         } else {
            FLIGHTS.clear();
         }
      }
   }

   private static final class Flight {
      final EntityKineticBullet bullet;
      Vec3 from;
      final Vec3 start;

      Flight(EntityKineticBullet var1) {
         this.bullet = var1;
         this.from = var1.position();
         this.start = this.from;
      }
   }
}
