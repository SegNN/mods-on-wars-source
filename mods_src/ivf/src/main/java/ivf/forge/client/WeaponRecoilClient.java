package ivf.forge.client;

import ivf.forge.IvfClientConfig;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.humvee.HumveeRecoil;
import ivf.humvee.HumveeWeaponSystem;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

public final class WeaponRecoilClient {
   private static final Map<UUID, WeaponRecoilClient.Mount> MOUNTS = new LinkedHashMap<>();
   private static ClientLevel level;
   private static long confirmedShots;
   private static long clockNanos;
   private static double seconds;
   private static boolean drawing;

   private WeaponRecoilClient() {
   }

   private static void world() {
      ClientLevel current = Minecraft.getInstance().level;
      if (level != current) {
         level = current;
         MOUNTS.clear();
         confirmedShots = 0L;
         seconds = 0.0;
         clockNanos = Util.getNanos();
      }
   }

   private static void advance() {
      world();
      long now = Util.getNanos();
      if (clockNanos != 0L && !Minecraft.getInstance().isPaused()) {
         seconds = seconds + Math.max(0L, now - clockNanos) / 1.0E9;
      }

      clockNanos = now;
   }

   public static void frame() {
      advance();
      drawing = true;
   }

   public static void frameEnd() {
      drawing = false;
   }

   public static void receipt() {
      if (drawing) {
         world();
      } else {
         advance();
      }
   }

   public static double time() {
      return seconds;
   }

   public static void tick() {
      world();
      if (level != null) {
         MOUNTS.entrySet().removeIf(entry -> {
            entry.getValue().recoil.prune(seconds);
            return entry.getValue().recoil.empty();
         });
      }
   }

   public static void clear() {
      level = null;
      MOUNTS.clear();
      confirmedShots = 0L;
      clockNanos = 0L;
      seconds = 0.0;
      drawing = false;
   }

   public static long confirmedShots() {
      return confirmedShots;
   }

   public static void shot(MountedWeapons.Effect effect) {
      world();
      if (level != null
         && !effect.impact()
         && !effect.flight()
         && effect.weapon() != HumveeWeaponSystem.Weapon.SMOKE.ordinal()
         && effect.weapon() != HumveeWeaponSystem.Weapon.NONE.ordinal()) {
         HumveeEntity vehicle = null;

         for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof HumveeEntity h && h.getUUID().equals(effect.vehicle())) {
               vehicle = h;
               break;
            }
         }

         boolean sameGun = effect.weapon() == HumveeWeaponSystem.Weapon.A72_HE.ordinal()
            && vehicle != null
            && vehicle.weaponSystem().installed() == HumveeWeaponSystem.Weapon.A72_AP;
         if (vehicle != null && vehicle.variant().armed() && (effect.weapon() == vehicle.weaponSystem().installed().ordinal() || sameGun)) {
            WeaponRecoilClient.Mount mount = MOUNTS.computeIfAbsent(effect.vehicle(), id -> new WeaponRecoilClient.Mount());
            receipt();
            mount.recoil
               .shot(
                  HumveeRecoil.Profile.forVariant(vehicle.variant()),
                  seconds,
                  effect.vehicle().getMostSignificantBits() ^ effect.vehicle().getLeastSignificantBits() ^ level.getGameTime() ^ ++mount.sequence
               );
            confirmedShots++;

            while (MOUNTS.size() > 128) {
               MOUNTS.remove(MOUNTS.keySet().iterator().next());
            }
         }
      }
   }

   public static HumveeRecoil.Pose sample(HumveeEntity vehicle) {
      world();
      if (level != null && vehicle.level() == level) {
         WeaponRecoilClient.Mount mount = MOUNTS.get(vehicle.getUUID());
         return mount == null ? HumveeRecoil.Pose.ZERO : mount.recoil.sample(seconds);
      } else {
         return HumveeRecoil.Pose.ZERO;
      }
   }

   public static HumveeRecoil.Pose camera(HumveeEntity vehicle, boolean detached) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.player.getVehicle() == vehicle && vehicle.seat(mc.player) >= 0) {
         world();
         WeaponRecoilClient.Mount mount = MOUNTS.get(vehicle.getUUID());
         HumveeRecoil.Pose pose = mount == null
            ? HumveeRecoil.Pose.ZERO
            : (vehicle.isGunner(mc.player) ? mount.recoil.sample(seconds) : mount.recoil.sampleCrew(seconds));
         return pose.scaled((detached ? 0.25 : 1.0) * (Double)IvfClientConfig.WEAPON_SHAKE.get());
      } else {
         return HumveeRecoil.Pose.ZERO;
      }
   }

   private static final class Mount {
      private final HumveeRecoil recoil = new HumveeRecoil();
      private long sequence;
   }
}
