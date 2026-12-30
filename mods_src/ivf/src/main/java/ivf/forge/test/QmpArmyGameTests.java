package ivf.forge.test;

import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponNetwork;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class QmpArmyGameTests {
   private static final List<HumveeVariant> ARMY = List.of(
      HumveeVariant.BRDM2,
      HumveeVariant.URAL4320,
      HumveeVariant.BTR80UP,
      HumveeVariant.URAL4320_S60,
      HumveeVariant.BTR80A,
      HumveeVariant.SPRUTB,
      HumveeVariant.KAMAZ4350,
      HumveeVariant.BM21,
      HumveeVariant.HIMARS
   );

   private QmpArmyGameTests() {
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 600,
      batch = "ivf-qmparmy"
   )
   public static void theBrdmTheUralAndTheBtrSpawnThroughTheApiSeatTheirCrewFireTheirTurretAndClimbAOneBlockStep(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 150, 1, false);
      VehicleTestTerrain.whenReady(h, () -> {
         try {
            for (HumveeVariant variant : ARMY) {
               vehicle(h, p, variant);
            }

            h.succeed();
         } finally {
            VehicleTestTerrain.release();
         }
      });
   }

   private static void launcher(GameTestHelper h, HumveeEntity entity, List<Player> riders) {
      HumveeWeaponSystem system = entity.weaponSystem();
      HumveeWeaponSystem.Weapon weapon = HumveeWeaponSystem.Weapon.TURNTABLE;
      Player commander = riders.get(1);
      Player operator = riders.get(2);
      int[] seq = new int[]{0};
      ArrayList<MountedWeapons.Effect> shots = new ArrayList<>();
      BiConsumer<HumveeEntity, MountedWeapons.Effect> previous = MountedWeapons.effects;
      BiConsumer<Player, Float> hands = (who, yawx) -> entity.weaponControl(
         who, new WeaponNetwork.Controls(entity.getId(), (long)(seq[0]++), weapon, yawx.floatValue(), 30.0F, true, true)
      );
      MountedWeapons.effects = (v, e) -> {
         previous.accept(v, e);
         if (v == entity) {
            shots.add(e);
         }
      };

      try {
         h.assertTrue(
            system.installed() == weapon && entity.isGunner(commander) && !entity.isGunner(operator) && !entity.isGunner((Entity)riders.get(0)),
            "HIMARS: the commander has the launcher"
         );
         hands.accept(riders.get(0), 50.0F);
         hands.accept(operator, 40.0F);
         MountedWeapons.serverTick(entity, system, commander);
         h.assertTrue(
            system.snapshot().yaw() == 0.0F && system.snapshot().elevation() == 0.0F,
            "HIMARS: neither the driver nor the operator turns it beside the commander: " + system.snapshot()
         );
         hands.accept(commander, 40.0F);

         for (int i = 1; i <= 20; i++) {
            system.tick(h.getLevel().getGameTime() + i, true);
         }

         float yaw = system.snapshot().yaw();
         float up = system.snapshot().elevation();
         h.assertTrue(Math.abs(yaw - 12.0F) < 1.0F && Math.abs(up - 6.0F) < 1.0F, "HIMARS: 12 and 6 degrees in a second: " + yaw + " / " + up);
         commander.stopRiding();
         h.assertTrue(entity.isGunner(operator), "HIMARS: the operator takes over from an empty place");
         hands.accept(operator, -20.0F);

         for (int i = 21; i <= 40; i++) {
            system.tick(h.getLevel().getGameTime() + i, true);
         }

         h.assertTrue(system.snapshot().yaw() < yaw - 8.0F, "HIMARS: the operator turns it back: " + system.snapshot());
         MountedWeapons.serverTick(entity, system, operator);
         h.assertTrue(shots.isEmpty() && system.snapshot().ammo() == 0, "HIMARS: fires nothing, whatever is pressed: " + shots);
         h.assertTrue(entity.mount(commander, 1) && entity.isGunner(commander) && !entity.isGunner(operator), "HIMARS: the commander has it again");
      } finally {
         MountedWeapons.effects = previous;
      }
   }

   private static HumveeEntity spawn(GameTestHelper h, HumveeVariant variant, BlockPos p, double dz) {
      Entity spawned = IvfFleetApi.spawn(h.getLevel(), variant.modelId(), null, null, p.getX() + 0.5, p.getY(), p.getZ() + dz, 0.0F, null);
      h.assertTrue(spawned instanceof HumveeEntity, variant + " must spawn through the API on a clear floor");
      return (HumveeEntity)spawned;
   }

   private static void vehicle(GameTestHelper h, BlockPos p, HumveeVariant variant) {
      ResourceLocation item = ForgeRegistries.ITEMS.getKey(VehicleRegistry.vehicleItem(variant));
      h.assertTrue(item != null && item.toString().equals("ivf:" + variant.id()), variant + ": the item is ivf:" + variant.id() + ": " + item);
      h.assertTrue(
         IvfFleetApi.modelIds().contains(variant.modelId()) && IvfFleetApi.side(variant.modelId()).equals(variant == HumveeVariant.HIMARS ? "blue" : "red"),
         variant + ": in the catalog, on its side"
      );
      HumveeEntity entity = spawn(h, variant, p, -6.0);

      try {
         VehicleWorld manager = VehicleWorld.get(h.getLevel());
         HumveeRig rig = entity.rig();
         h.assertTrue(
            entity.variant() == variant
               && IvfFleetApi.modelId(entity).equals(variant.modelId())
               && IvfFleetApi.paintId(entity).equals(variant.paints().get(0).id()),
            variant + ": model and factory paint"
         );
         boolean sprut = variant == HumveeVariant.SPRUTB;
         int wheels = sprut
            ? 3
            : (
               variant == HumveeVariant.BRDM2 || variant == HumveeVariant.KAMAZ4350
                  ? 4
                  : (
                     variant != HumveeVariant.URAL4320
                           && variant != HumveeVariant.URAL4320_S60
                           && variant != HumveeVariant.BM21
                           && variant != HumveeVariant.HIMARS
                        ? 8
                        : 6
                  )
            );
         int steered = sprut ? 1 : (variant.family().equals("btr80") ? 4 : 2);
         int doors = variant.panels().size();
         h.assertTrue(
            rig.car().wheels().size() == wheels && rig.bodies().size() == 1 + wheels + 2 * steered + doors && rig.doors().size() == doors,
            variant + ": " + wheels + " wheels, " + (1 + wheels + 2 * steered + doors) + " bodies: " + rig.bodies().size()
         );
         double mass = rig.bodies().stream().mapToDouble(b -> manager.physics().definition(b).mass().mass()).sum();
         h.assertTrue(Math.abs(mass - variant.curbMass()) < 1.0E-6, variant + ": the bodies sum to the curb mass: " + mass);
         ArrayList<Player> riders = new ArrayList<>();

         for (int s = 0; s < variant.seats().size(); s++) {
            Player rider = h.makeMockPlayer();
            riders.add(rider);
            h.assertTrue(entity.mount(rider, s), variant + " seat " + s + " takes its rider");
            String panel = variant.seatPanel(s);
            if (panel != null) {
               h.assertTrue(rig.open(panel), variant + " seat " + s + " opens " + panel);
            }
         }

         for (int i = 0; i < 5; i++) {
            manager.tick();
         }

         for (Player rider : riders) {
            int seat = entity.seat(rider);
            Vec3 feet = manager.root(entity).worldPoint(entity.seatAnchor(seat).add(variant.riderOffset(seat)));
            h.assertTrue(
               rider.position().distanceTo(new net.minecraft.world.phys.Vec3(feet.x(), feet.y(), feet.z())) < 0.1,
               variant + " seat " + seat + ": the rider is held at his place"
            );
            h.assertTrue(
               entity.seatedBox(seat) == !variant.standingSeat(seat),
               variant + " seat " + seat + ": a sitting rider's box is his seated body (the turret's gunner too)"
            );
         }

         h.assertTrue(
            entity.getControllingPassenger() == riders.get(0) && entity.seatMap().size() == variant.seats().size(), variant + ": only seat 0 drives, every seat is taken"
         );
         Player extra = h.makeMockPlayer();
         h.assertTrue(!entity.mount(extra, variant.seats().size()) && !entity.mount(extra, 0), variant + ": no seat beyond the last");
         if (variant == HumveeVariant.BM21) {
            h.assertTrue(
               entity.isGunner((Entity)riders.get(variant.gunnerSeat()))
                  && entity.weaponSystem().installed() == HumveeWeaponSystem.Weapon.GRAD
                  && entity.weaponSystem().snapshot().ammo() == 40,
               variant + ": the commander has the loaded package"
            );
         } else if (variant == HumveeVariant.HIMARS) {
            launcher(h, entity, riders);
         } else if (variant.armed()) {
            Player gunner = riders.get(variant.gunnerSeat());
            HumveeWeaponSystem system = entity.weaponSystem();
            ArrayList<MountedWeapons.Effect> shots = new ArrayList<>();
            BiConsumer<HumveeEntity, MountedWeapons.Effect> previous = MountedWeapons.effects;
            HumveeEntity targetEntity = entity;
            MountedWeapons.effects = (v, e) -> {
               previous.accept(v, e);
               if (v == targetEntity && !e.impact() && !e.flight()) {
                  shots.add(e);
               }
            };

            try {
               HumveeWeaponSystem.Weapon main = system.installed();
               boolean gunTruck = variant == HumveeVariant.URAL4320_S60;
               HumveeWeaponSystem.Weapon second = gunTruck
                  ? HumveeWeaponSystem.Weapon.S60_AP
                  : (sprut ? HumveeWeaponSystem.Weapon.SPRUT_HE : HumveeWeaponSystem.Weapon.PKT);
               boolean bppu = variant == HumveeVariant.BTR80A;
               Set<HumveeWeaponSystem.Weapon> expectedWeapons = gunTruck
                  ? Set.of(HumveeWeaponSystem.Weapon.S60_HE, HumveeWeaponSystem.Weapon.S60_AP)
                  : (
                     bppu
                        ? Set.of(HumveeWeaponSystem.Weapon.A72_AP, HumveeWeaponSystem.Weapon.A72_HE, HumveeWeaponSystem.Weapon.PKT)
                        : (
                           sprut
                              ? Set.of(HumveeWeaponSystem.Weapon.SPRUT_AP, HumveeWeaponSystem.Weapon.SPRUT_HEAT, HumveeWeaponSystem.Weapon.SPRUT_HE)
                              : Set.of(HumveeWeaponSystem.Weapon.KPVT, HumveeWeaponSystem.Weapon.PKT)
                        )
                  );
               h.assertTrue(
                  entity.isGunner(gunner)
                     && main
                        == (
                           gunTruck
                              ? HumveeWeaponSystem.Weapon.S60_HE
                              : (bppu ? HumveeWeaponSystem.Weapon.A72_AP : (sprut ? HumveeWeaponSystem.Weapon.SPRUT_AP : HumveeWeaponSystem.Weapon.KPVT))
                        )
                     && new HashSet<>(system.available()).equals(expectedWeapons),
                  variant + ": the gunner has " + expectedWeapons + ": " + system.available()
               );
               int before = system.snapshot().ammo();
               entity.weaponControl(gunner, new WeaponNetwork.Controls(entity.getId(), 0L, main, 0.0, 0.0F, true, false));
               MountedWeapons.serverTick(entity, system, gunner);
               h.assertTrue(
                  system.snapshot().ammo() == before - 1 && shots.stream().anyMatch(e -> e.weapon() == main.ordinal()),
                  variant + ": the " + main + " fired one round: " + system.snapshot() + " " + shots
               );
               Vec3 muzzle = shots.get(0).muzzle();
               BodyState root = manager.root(entity);
               Vec3 expected = root.worldPoint(
                  HumveeWeaponSystem.muzzle(variant.weaponMount(), system.spec(main), system.snapshot().yaw(), system.snapshot().elevation())
               );
               h.assertTrue(muzzle.subtract(expected).length() < 0.05, variant + ": the round leaves the " + main + "'s muzzle: " + muzzle + " vs " + expected);
               entity.weaponControl(gunner, new WeaponNetwork.Controls(entity.getId(), 1L, second, 0.0, 0.0F, false, false));
               h.assertTrue(
                  system.snapshot().selected() == second
                     && (sprut ? system.snapshot().reloadTicks() > 0 : system.snapshot().ammo() == system.spec(second).capacity()),
                  variant + ": the " + second + " selected, full: " + system.snapshot()
               );
            } finally {
               MountedWeapons.effects = previous;
               MountedWeapons.dropRounds(entity);
            }
         }

         for (int sx = 0; sx < riders.size(); sx++) {
            net.minecraft.world.phys.Vec3 dismount = entity.getDismountLocationForPassenger((LivingEntity)riders.get(sx));
            h.assertTrue(
               dismount != null && Double.isFinite(dismount.x) && dismount.subtract(entity.position()).horizontalDistance() > 1.0,
               variant + " rider " + sx + " steps out beside the vehicle: " + dismount
            );
         }

         riders.forEach(Entity::stopRiding);
         h.assertTrue(entity.getPassengers().isEmpty(), variant + ": everyone is out");
      } finally {
         entity.getPassengers().forEach(Entity::stopRiding);
         entity.discard();
      }

      entity = spawn(h, variant, p, -6.0);

      try {
         VehicleWorld manager = VehicleWorld.get(h.getLevel());
         HumveeRig rig = entity.rig();
         Player driver = h.makeMockPlayer();
         h.assertTrue(entity.mount(driver, 0), variant + ": driver");

         for (int i = 0; i < 40; i++) {
            entity.control(driver, new VehicleNetwork.Controls(entity.getId(), i + 1, 0.0F, 0.0F, 0.0F, false, false, false));
            manager.tick();
         }

         double startZ = entity.getZ();
         double startY = manager.root(entity).position().y();
         double peak = 0.0;
         int i = 0;
         boolean sprut = variant == HumveeVariant.SPRUTB;

         for (double end = sprut ? 6.0 : 40.0; i < 700 && entity.getZ() - p.getZ() < end; i++) {
            entity.control(driver, new VehicleNetwork.Controls(entity.getId(), 100 + i, 1.0F, 0.0F, 0.0F, false, false, false));
            manager.tick();
            peak = Math.max(peak, rig.speed());
         }

         BodyState root = manager.physics().state(rig.car().chassis());
         h.assertTrue(!manager.held(entity), variant + ": terrain was available all the way");
         if (sprut) {
            h.assertTrue(
               entity.getZ() - startZ > 11.5 && peak > 2.5,
               variant + ": it drives on its own: " + (entity.getZ() - startZ) + " m in " + i + " ticks, peak " + peak + " m/s"
            );
         } else {
            h.assertTrue(
               entity.getZ() - startZ > 40.0 && peak > 4.0,
               variant + ": it drove over the step: " + (entity.getZ() - startZ) + " m in " + i + " ticks, peak " + peak + " m/s"
            );
         }

         if (!sprut) {
            h.assertTrue(root.position().y() - startY > 0.85, variant + ": it is up on the step: " + (root.position().y() - startY) + " m higher");
         }

         h.assertTrue(Math.abs(entity.getX() - (p.getX() + 0.5)) < 1.2, variant + ": straight, x offset " + (entity.getX() - (p.getX() + 0.5)));
         h.assertTrue(root.rotation().rotate(Vec3.Y).y() > 0.98, variant + ": upright");
         h.assertTrue(
            entity.getBoundingBox().getZsize() > variant.bodyMax().z() - variant.bodyMin().z() - 0.5,
            variant + ": the entity box covers the hull: " + entity.getBoundingBox()
         );
         driver.stopRiding();

         for (int t = 0; t < 240; t++) {
            manager.tick();
         }

         h.assertTrue(rig.speed() < 0.2, variant + ": the departure brake stops it: " + rig.speed());
      } finally {
         entity.getPassengers().forEach(Entity::stopRiding);
         entity.discard();
      }
   }
}
