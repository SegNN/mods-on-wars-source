package com.flpv.server.combat;

import com.tacz.guns.api.event.common.EntityHurtByGunEvent.Pre;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;

public final class CombatIntegrityService {
   public static final int MAX_SUPPORTED_PING_MS = 500;
   private static final int MAX_SHOTS_PER_TICK = 32;
   private static final int MAX_SHOTS_PER_SECOND = 200;
   private static final int MAX_HITS_PER_BULLET = 32;
   private static final float MAX_KINETIC_DAMAGE = 4096.0F;
   private static final long HIT_RECORD_TTL_MS = 10000L;
   private static final Map<UUID, CombatIntegrityService.ShotRate> SHOT_RATES = new HashMap<>();
   private static final Map<UUID, CombatIntegrityService.BulletState> BULLET_STATES = new HashMap<>();

   private CombatIntegrityService() {
   }

   public static boolean allowShot(ServerPlayer var0) {
      long var1 = System.currentTimeMillis();
      int var3 = var0.server.getTickCount();
      CombatIntegrityService.ShotRate var4 = SHOT_RATES.computeIfAbsent(var0.getUUID(), var2 -> new CombatIntegrityService.ShotRate(var1));
      if (var4.tick != var3) {
         var4.tick = var3;
         var4.shotsThisTick = 0;
      }

      if (var1 - var4.windowStartedAt >= 1000L) {
         var4.windowStartedAt = var1;
         var4.shotsThisSecond = 0;
      }

      return ++var4.shotsThisTick <= 32 && ++var4.shotsThisSecond <= 200;
   }

   public static boolean allowTaczHit(Pre var0) {
      if (var0.getLogicalSide().isClient()) {
         return true;
      } else {
         float var1 = var0.getBaseAmount();
         if (Float.isFinite(var1) && !(var1 <= 0.0F) && !(var1 > 4096.0F)) {
            Entity var2 = var0.getBullet();
            Entity var3 = var0.getHurtEntity();
            if (var2 instanceof Projectile && var3 != null && var3.isAlive()) {
               Projectile var4 = (Projectile)var2;
               if (var4.getOwner() != null && var0.getAttacker() != null && var4.getOwner() != var0.getAttacker()) {
                  return false;
               } else {
                  long var5 = System.currentTimeMillis();
                  CombatIntegrityService.BulletState var7 = BULLET_STATES.computeIfAbsent(
                     var2.getUUID(), var2x -> new CombatIntegrityService.BulletState(var5)
                  );
                  if (var7.hitCount < 32 && var7.targets.add(var3.getUUID())) {
                     var7.hitCount++;
                     var7.lastSeenAt = var5;
                     return true;
                  } else {
                     return false;
                  }
               }
            } else {
               return false;
            }
         } else {
            return false;
         }
      }
   }

   public static void tick() {
      long var0 = System.currentTimeMillis() - 10000L;
      Iterator var2 = BULLET_STATES.entrySet().iterator();

      while (var2.hasNext()) {
         if (((CombatIntegrityService.BulletState)((Entry)var2.next()).getValue()).lastSeenAt < var0) {
            var2.remove();
         }
      }
   }

   private static final class BulletState {
      private final Set<UUID> targets = new HashSet<>();
      private int hitCount;
      private long lastSeenAt;

      private BulletState(long var1) {
         this.lastSeenAt = var1;
      }
   }

   private static final class ShotRate {
      private int tick = Integer.MIN_VALUE;
      private int shotsThisTick;
      private int shotsThisSecond;
      private long windowStartedAt;

      private ShotRate(long var1) {
         this.windowStartedAt = var1;
      }
   }
}
