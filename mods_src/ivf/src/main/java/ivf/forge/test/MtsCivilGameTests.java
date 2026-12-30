package ivf.forge.test;

import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.VehicleNetwork;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeRig;
import ivf.humvee.HumveeSpec;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehiclePaints;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.arguments.EntityAnchorArgument.Anchor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import net.minecraftforge.registries.ForgeRegistries;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class MtsCivilGameTests {
   private static final List<HumveeVariant> CARS = List.of(
      HumveeVariant.SCOUT,
      HumveeVariant.MERC230,
      HumveeVariant.FORDMUSTANG69,
      HumveeVariant.QUAD,
      HumveeVariant.UAZ469,
      HumveeVariant.UAZ452,
      HumveeVariant.VAZ2107
   );
   private static final Map<HumveeVariant, String> FACTORY_PAINT = Map.of(
      HumveeVariant.SCOUT,
      "blue",
      HumveeVariant.MERC230,
      "blue",
      HumveeVariant.FORDMUSTANG69,
      "red",
      HumveeVariant.QUAD,
      "white",
      HumveeVariant.UAZ469,
      "green",
      HumveeVariant.UAZ452,
      "green",
      HumveeVariant.VAZ2107,
      "gray"
   );
   private static final Map<HumveeVariant, Integer> SEATS = Map.of(
      HumveeVariant.SCOUT,
      2,
      HumveeVariant.MERC230,
      4,
      HumveeVariant.FORDMUSTANG69,
      2,
      HumveeVariant.QUAD,
      1,
      HumveeVariant.UAZ469,
      5,
      HumveeVariant.UAZ452,
      6,
      HumveeVariant.VAZ2107,
      4
   );

   private MtsCivilGameTests() {
   }

   private static HumveeEntity spawn(GameTestHelper h, HumveeVariant variant, BlockPos p, double dz) {
      HumveeEntity e = HumveeEntity.spawn(
         h.getLevel(),
         p.getX() + 0.5,
         p.getY() + variant.rootGround() + 0.1,
         p.getZ() + dz,
         0.0F,
         variant,
         VehiclePaints.of(variant.family()).get(0).slot()
      );
      h.assertTrue(e != null, variant + " must spawn on a clear floor");
      return e;
   }

   private static void aim(HumveeEntity entity, VehicleWorld manager, Player player, Vec3 target, Vec3 from) {
      BodyState root = manager.root(entity);
      Vec3 t = root.worldPoint(target);
      Vec3 f = root.worldPoint(from);
      player.setPos(f.x(), f.y() - player.getEyeHeight(), f.z());
      player.lookAt(Anchor.EYES, new net.minecraft.world.phys.Vec3(t.x(), t.y(), t.z()));
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 400,
      batch = "ivf-mtscivil"
   )
   public static void theMtsCarsAreRegisteredComeInTheirFactoryPaintSeatClickAndDriveOnRealBlocks(GameTestHelper h) {
      BlockPos p = VehicleTestTerrain.track(h, 130, 0, false);
      VehicleTestTerrain.whenReady(h, () -> {
         try {
            registeredAndSeated(h, p);
            doorAndSeatClicks(h, p);
            driveStraight(h, p);
            h.succeed();
         } finally {
            VehicleTestTerrain.release();
         }
      });
   }

   private static void registeredAndSeated(GameTestHelper h, BlockPos p) {
      ServerLevel level = h.getLevel();

      for (HumveeVariant variant : CARS) {
         ResourceLocation item = ForgeRegistries.ITEMS.getKey(VehicleRegistry.vehicleItem(variant));
         h.assertTrue(item != null && item.toString().equals("ivf:" + variant.id()), variant + ": the item is ivf:" + variant.id() + ": " + item);
         h.assertTrue(
            IvfFleetApi.modelIds().contains(variant.modelId())
               && !IvfFleetApi.paintIds(variant.modelId()).isEmpty()
               && IvfFleetApi.paintIds(variant.modelId()).get(0).equals(FACTORY_PAINT.get(variant)),
            variant + ": the factory paint is the first of the list: " + IvfFleetApi.paintIds(variant.modelId())
         );
         Player player = h.makeMockPlayer();
         player.getAbilities().instabuild = true;
         BlockPos useAt = p.below();
         ItemStack stack = new ItemStack(VehicleRegistry.vehicleItem(variant));
         UseOnContext context = new UseOnContext(
            level,
            player,
            InteractionHand.MAIN_HAND,
            stack,
            new BlockHitResult(
               new net.minecraft.world.phys.Vec3(useAt.getX() + 0.5, useAt.getY() + 1, useAt.getZ() + 0.5), Direction.UP, useAt, false
            )
         );
         InteractionResult result = stack.useOn(context);
         List<HumveeEntity> placed = level.getEntitiesOfClass(HumveeEntity.class, new AABB(useAt).inflate(6.0), e -> !e.isRemoved());
         h.assertTrue(
            result.consumesAction()
               && placed.size() == 1
               && placed.get(0).variant() == variant
               && FACTORY_PAINT.get(variant).equals(IvfFleetApi.paintId(placed.get(0))),
            variant + ": the item spawns it in its factory paint: " + placed
         );
         placed.forEach(Entity::discard);
         HumveeEntity entity = spawn(h, variant, p, 0.0);

         try {
            VehicleWorld manager = VehicleWorld.get(level);
            HumveeRig rig = entity.rig();
            h.assertTrue(entity.variant() == variant && rig.variant() == variant, variant + ": variant");
            int doors = variant.panels().size();
            h.assertTrue(
               rig.car().wheels().size() == 4 && rig.bodies().size() == 9 + doors && rig.doors().size() == doors,
               variant + ": four wheels, " + (9 + doors) + " bodies: " + rig.bodies().size()
            );
            double mass = rig.bodies().stream().mapToDouble(b -> manager.physics().definition(b).mass().mass()).sum();
            h.assertTrue(
               Math.abs(mass - variant.curbMass()) < 1.0E-6, variant + ": all physical bodies sum to the curb mass: " + mass + " vs " + variant.curbMass()
            );
            h.assertTrue(
               variant.liveries().size() >= 4 && variant.seats().size() == SEATS.get(variant),
               variant + ": paints " + variant.liveries().size() + " seats " + variant.seats().size()
            );

            for (HumveeSpec.Panel panel : variant.panels()) {
               rig.setDoor(panel.mesh(), true);
               h.assertTrue(rig.open(panel.mesh()), variant + ": " + panel.mesh() + " opens");
            }

            for (int i = 0; i < 60; i++) {
               manager.tick();
            }

            for (HumveeSpec.Panel panel : variant.panels()) {
               rig.setDoor(panel.mesh(), false);
            }

            for (int i = 0; i < 90; i++) {
               manager.tick();
            }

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

            h.assertTrue(
               entity.getControllingPassenger() == riders.get(0) && entity.seatMap().size() == variant.seats().size(), variant + ": only seat 0 drives, every seat is taken"
            );
            Player extra = h.makeMockPlayer();
            h.assertTrue(
               !entity.mount(extra, variant.seats().size()) && !entity.mount(extra, -1) && !entity.mount(extra, 0),
               variant + ": no seat beyond the last, the driver's is taken"
            );
            h.assertTrue(variant.saddleSeat(0) == (variant == HumveeVariant.QUAD), variant + ": only the quad's seat is a saddle");

            for (int sx = 0; sx < riders.size(); sx++) {
               net.minecraft.world.phys.Vec3 dismount = entity.getDismountLocationForPassenger((LivingEntity)riders.get(sx));
               h.assertTrue(
                  dismount != null && Double.isFinite(dismount.x) && dismount.subtract(entity.position()).length() > 1.0,
                  variant + " rider " + sx + " steps out beside the car: " + dismount
               );
            }

            riders.forEach(Entity::stopRiding);
            h.assertTrue(entity.getPassengers().isEmpty(), variant + ": everyone is out");
         } finally {
            entity.getPassengers().forEach(Entity::stopRiding);
            entity.discard();
         }
      }
   }

   private static void doorAndSeatClicks(GameTestHelper h, BlockPos p) {
      ServerLevel level = h.getLevel();

      for (HumveeVariant variant : CARS) {
         HumveeEntity entity = spawn(h, variant, p, 0.0);

         try {
            VehicleWorld manager = VehicleWorld.get(level);

            for (int i = 0; i < 30; i++) {
               manager.tick();
            }

            Player player = h.makeMockPlayer();
            Player second = h.makeMockPlayer();
            Vec3 seat = entity.seatAnchor(0);
            double side = Math.signum(seat.x());
            String door = variant.seatPanel(0);
            if (door != null) {
               HumveeSpec.Panel panel = variant.panels().stream().filter(d -> d.mesh().equals(door)).findFirst().orElseThrow();
               double outside = panel.pivot().x();
               double doorY = variant == HumveeVariant.VAZ2107 ? panel.pivot().y() : seat.y() + 0.1;
               aim(entity, manager, player, new Vec3(outside, doorY, seat.z()), new Vec3(outside + side * 1.6, doorY, seat.z()));
               h.assertTrue(
                  entity.interact(player, InteractionHand.MAIN_HAND).consumesAction() && entity.rig().open(door) && entity.seat(player) < 0,
                  variant + ": a click on the shut " + door + " opens it and seats nobody (seat " + entity.seat(player) + ")"
               );

               for (int i = 0; i < 40; i++) {
                  manager.tick();
               }
            }

            Vec3 target = seat.add(new Vec3(0.0, 0.4, 0.0));
            aim(entity, manager, player, target, new Vec3(side * 2.6, target.y() + 0.1, target.z()));
            h.assertTrue(
               entity.interact(player, InteractionHand.MAIN_HAND).consumesAction() && entity.seat(player) == 0,
               variant + ": a click on the driver's seat seats the player there: seat " + entity.seat(player)
            );
            if (variant == HumveeVariant.MERC230) {
               aim(entity, manager, second, target, new Vec3(side * 2.6, target.y() + 0.1, target.z()));
               h.assertTrue(
                  entity.interact(second, InteractionHand.MAIN_HAND).consumesAction()
                     && entity.seat(second) >= 2
                     && entity.seat(second) == entity.variant().freeSeatFor(0, List.of(0)),
                  variant + ": a click on the taken driver's seat passes on to the rear seat of its door: seat " + entity.seat(second)
               );
            }

            player.stopRiding();
            second.stopRiding();
         } finally {
            entity.getPassengers().forEach(Entity::stopRiding);
            entity.discard();
         }
      }
   }

   private static void driveStraight(GameTestHelper h, BlockPos p) {
      ServerLevel level = h.getLevel();

      for (HumveeVariant variant : CARS) {
         HumveeEntity entity = spawn(h, variant, p, -10.0);

         try {
            VehicleWorld manager = VehicleWorld.get(level);
            HumveeRig rig = entity.rig();
            Player driver = h.makeMockPlayer();
            h.assertTrue(entity.mount(driver, 0), variant + ": driver");

            for (int i = 0; i < 40; i++) {
               entity.control(driver, new VehicleNetwork.Controls(entity.getId(), i + 1, 0.0F, 0.0F, 0.0F, false, false, false));
               manager.tick();
            }

            double startZ = entity.getZ();
            double peak = 0.0;

            for (int i = 0; i < 150; i++) {
               entity.control(driver, new VehicleNetwork.Controls(entity.getId(), 100 + i, 1.0F, 0.0F, 0.0F, false, false, false));
               manager.tick();
               peak = Math.max(peak, rig.speed());
            }

            h.assertTrue(!manager.held(entity), variant + ": terrain was available all the way");
            h.assertTrue(entity.getZ() - startZ > 10.0 && peak > 3.0, variant + ": it drove: " + (entity.getZ() - startZ) + " m, peak " + peak + " m/s");
            h.assertTrue(
               Math.abs(entity.getX() - (p.getX() + 0.5)) < 0.6, variant + ": straight, x offset " + (entity.getX() - (p.getX() + 0.5))
            );
            BodyState root = manager.physics().state(rig.car().chassis());
            h.assertTrue(root.rotation().rotate(Vec3.Y).y() > 0.99, variant + ": upright");
            h.assertTrue(
               entity.getBoundingBox().getXsize() > 1.0 && entity.getBoundingBox().getZsize() > variant.bodyMax().z() - variant.bodyMin().z() - 0.5,
               variant + ": the entity box covers the hull: " + entity.getBoundingBox()
            );
            driver.stopRiding();

            for (int i = 0; i < 200; i++) {
               manager.tick();
            }

            h.assertTrue(rig.speed() < 0.2, variant + ": the departure brake stops it: " + rig.speed());

            for (int i = 0; i < 120 && !manager.physics().sleeping(rig.car().chassis()); i++) {
               manager.tick();
            }

            h.assertTrue(manager.physics().sleeping(rig.car().chassis()), variant + ": the parked car sleeps");
         } finally {
            entity.getPassengers().forEach(Entity::stopRiding);
            entity.discard();
         }
      }
   }
}
