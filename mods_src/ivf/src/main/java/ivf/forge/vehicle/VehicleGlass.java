package ivf.forge.vehicle;

import ivf.humvee.GlassState;
import ivf.humvee.GlassWindows;
import ivf.humvee.HumveePicker;
import ivf.humvee.ModuleRules;
import ivf.humvee.VehicleArmor;
import ivf.physics.math.Vec3;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.network.PacketDistributor;

public final class VehicleGlass {
   public static final int SEND_TICKS = 2;
   private static final BlockParticleOption SPLINTERS = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.GLASS.defaultBlockState());
   private static final BlockParticleOption FROST = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
   private int sent;
   private long sentAt = -2L;
   private long heardAt = -2L;

   static boolean window(HumveeEntity v, HumveePicker.BallisticHit layer) {
      return layer.glassPane() >= 0 && layer.layer().startsWith("glass/") && layer.glassPane() < GlassWindows.of(v.variant()).size();
   }

   static void struck(HumveeEntity v, HumveePicker.BallisticHit layer, int points, boolean through, double calibre) {
      if (!(layer.thicknessMm() <= 0.0) && !v.displayMode() && v.level() instanceof ServerLevel level) {
         GlassWindows.Window var12 = GlassWindows.of(v.variant()).get(layer.glassPane());
         double[] place = VehicleWorld.get(level).windowPlace(v, var12, layer.point());
         if (place != null) {
            boolean out = v.damageState().glass().hit(var12, place[0], place[1], points, through, calibre, VehicleArmor.glassMm(v.variant()));
            if (out) {
               fallen(v, level, var12);
            } else {
               Vec3 p = layer.point();
               Vec3 n = layer.normal().multiply(0.04);
               level.sendParticles(through ? SPLINTERS : FROST, p.x() + n.x(), p.y() + n.y(), p.z() + n.z(), through ? 7 : 4, 0.03, 0.03, 0.03, 0.02);
               v.glass().sound(level, p, through ? SoundEvents.GLASS_BREAK : SoundEvents.GLASS_HIT, through ? 0.45F : 0.9F, through ? 1.55F : 0.75F);
            }
         }
      }
   }

   private static void fallen(HumveeEntity v, ServerLevel level, GlassWindows.Window w) {
      VehicleWorld world = VehicleWorld.get(level);
      int n = w.area() > 0.35 ? 9 : 5;

      for (int k = 0; k < n; k++) {
         double a = (k % 3 - 1) * 0.6 * w.halfWidth();
         double b = (k / 3 - (n > 5 ? 1.0 : 0.5)) * 0.6 * w.halfHeight();
         Vec3 p = world.windowPoint(v, w, w.at(a, b));
         if (p != null) {
            level.sendParticles(SPLINTERS, p.x(), p.y(), p.z(), 8, w.halfWidth() * 0.25, w.halfHeight() * 0.25, w.halfWidth() * 0.25, 0.05);
         }
      }

      Vec3 p = world.windowPoint(v, w, w.centre());
      if (p != null) {
         v.glass().heardAt = -2L;
         v.glass().sound(level, p, SoundEvents.GLASS_BREAK, 1.3F, GlassWindows.armoured(v.variant()) ? 0.7F : 0.95F);
      }
   }

   private void sound(ServerLevel level, Vec3 p, SoundEvent sound, float volume, float pitch) {
      long now = level.getGameTime();
      if (now - this.heardAt >= 2L || now < this.heardAt) {
         this.heardAt = now;
         level.playSound(null, p.x(), p.y(), p.z(), sound, SoundSource.BLOCKS, volume, pitch * (0.94F + level.random.nextFloat() * 0.12F));
      }
   }

   static void blast(HumveeEntity v, Vec3 centre, double power, boolean inside) {
      List<GlassWindows.Window> windows = GlassWindows.of(v.variant());
      if (!windows.isEmpty() && !v.displayMode() && v.level() instanceof ServerLevel level && power > 0.0) {
         VehicleWorld world = VehicleWorld.get(level);
         double mm = VehicleArmor.glassMm(v.variant());
         boolean armoured = mm > 20.0;
         GlassState glass = v.damageState().glass();
         double reach = ModuleRules.blastReach(power);

         for (GlassWindows.Window w : windows) {
            if (!glass.out(w.index())) {
               Vec3 at = world.windowPoint(v, w, w.centre());
               Vec3 ahead = world.windowPoint(v, w, w.centre().add(w.normal()));
               if (at != null && ahead != null) {
                  Vec3 to = centre.subtract(at);
                  double d = Math.max(0.05, to.length() - Math.min(w.halfWidth(), w.halfHeight()));
                  boolean facing = inside || to.dot(ahead.subtract(at)) > -0.15 * d;
                  double full = reach * (armoured ? 0.16 : 0.6) * (facing ? 1.0 : 0.5);
                  if ((!(d <= full) || armoured && !(power >= 2.0)) && (!inside || armoured && (!(power >= 2.0) || !(d < 1.6)))) {
                     if (d <= full * (armoured ? 4.0 : 1.6)) {
                        glass.crack(w, armoured ? 0.45 * (1.0 - d / (full * 4.0)) + 0.08 : 0.55 * (1.0 - (d - full) / (full * 0.6)) + 0.1, mm);
                     }
                  } else {
                     glass.shatter(w.index());
                     fallen(v, level, w);
                  }
               }
            }
         }
      }
   }

   static void all(HumveeEntity v) {
      if (v.level() instanceof ServerLevel level) {
         for (GlassWindows.Window w : GlassWindows.of(v.variant())) {
            if (v.damageState().glass().shatter(w.index())) {
               fallen(v, level, w);
            }
         }
      }
   }

   static void nearest(HumveeEntity v, int side, Vec3 place) {
      if (v.level() instanceof ServerLevel level) {
         GlassWindows.Window var7 = null;

         for (GlassWindows.Window w : GlassWindows.of(v.variant())) {
            if (w.side() == side && (var7 == null || w.centre().subtract(place).length() < var7.centre().subtract(place).length())) {
               var7 = w;
            }
         }

         if (var7 != null && v.damageState().glass().shatter(var7.index())) {
            fallen(v, level, var7);
         }
      }
   }

   void flush(HumveeEntity v) {
      int now = v.damageState().glass().version();
      if (now != this.sent) {
         long tick = v.level().getGameTime();
         if (tick - this.sentAt >= 2L || tick < this.sentAt) {
            this.sent = now;
            this.sentAt = tick;
            WeaponNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> v), new WeaponNetwork.Glass(v.getId(), v.damageState().glass().write()));
         }
      }
   }

   static void track(ServerPlayer player, Entity e) {
      if (e instanceof HumveeEntity v && !v.damageState().glass().whole()) {
         WeaponNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new WeaponNetwork.Glass(v.getId(), v.damageState().glass().write()));
      }
   }
}
