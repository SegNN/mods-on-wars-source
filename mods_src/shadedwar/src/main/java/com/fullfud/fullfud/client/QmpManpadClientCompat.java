package com.fullfud.fullfud.client;

import com.fullfud.fullfud.client.vfx.VfxLightingRegistry;
import com.fullfud.fullfud.core.network.packet.QmpManpadStatePacket;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import minecrafttransportsimulator.entities.instances.EntityBullet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class QmpManpadClientCompat {
   private static final Map<QmpManpadClientCompat.Key, QmpManpadClientCompat.Sample> SAMPLES = new HashMap<>();
   private static Level sampleLevel;

   private QmpManpadClientCompat() {
   }

   public static void accept(QmpManpadStatePacket packet) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null) {
         expire(level);
         QmpManpadClientCompat.Key key = new QmpManpadClientCompat.Key(packet.gunId(), packet.bulletNumber());
         QmpManpadClientCompat.Sample previous = SAMPLES.get(key);
         if (previous == null || !previous.packet.impact() && previous.packet.age() <= packet.age()) {
            SAMPLES.put(key, new QmpManpadClientCompat.Sample(packet, level.getGameTime()));
            if (packet.impact()) {
               VfxLightingRegistry.addTransientLight(packet.position(), 3.5F, 1.65F, 0.55F, 10.0F, 8.0F, 14, false);
            }
         }
      }
   }

   public static Vec3 authoritativeAim(Level level, EntityBullet bullet) {
      if (sampleLevel != level) {
         return null;
      } else {
         QmpManpadClientCompat.Sample sample = SAMPLES.get(new QmpManpadClientCompat.Key(bullet.gun.uniqueUUID, bullet.bulletNumber));
         if (sample != null && !sample.packet.impact() && level.getGameTime() - sample.received <= 20L) {
            Minecraft mc = Minecraft.getInstance();
            PlayerInfo info = mc.getConnection() != null && mc.player != null ? mc.getConnection().getPlayerInfo(mc.player.getUUID()) : null;
            double latencyTicks = info == null ? 0.0 : Math.min(5.0, Math.max(0, info.getLatency()) / 100.0);
            double elapsed = Math.min(8.0, level.getGameTime() - sample.received + latencyTicks);
            Vec3 expected = sample.packet.position().add(sample.packet.motion().scale(elapsed));
            Vec3 current = new Vec3(bullet.position.x, bullet.position.y, bullet.position.z);
            Vec3 corrected = current.distanceToSqr(expected) > 400.0 ? expected : current.lerp(expected, 0.35);
            bullet.position.set(corrected.x, corrected.y, corrected.z);
            bullet.motion.set(sample.packet.motion().x, sample.packet.motion().y, sample.packet.motion().z);
            bullet.orientation.setToVector(bullet.motion, true);
            return sample.packet.aim();
         } else {
            return null;
         }
      }
   }

   public static Iterable<? extends Entity> targets(Level level) {
      return level instanceof ClientLevel ? ShahedClientHandler.manpadTargets() : List.of();
   }

   public static void expire(Level level) {
      if (sampleLevel != level) {
         SAMPLES.clear();
         sampleLevel = level;
      }

      SAMPLES.values().removeIf(sample -> level.getGameTime() - sample.received > 80L);
   }

   public static void clear() {
      SAMPLES.clear();
      sampleLevel = null;
   }

   private record Key(UUID gun, int bullet) {
   }

   private record Sample(QmpManpadStatePacket packet, long received) {
   }
}
