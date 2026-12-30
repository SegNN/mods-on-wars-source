package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.ForgeGeometry;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.mixin.ServerEntitiesAccess;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.RebMount;
import ivf.forge.vehicle.VehicleInteraction;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.vehicle.VehicleWorld;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveePicker;
import ivf.humvee.HumveeSpec;
import ivf.humvee.HumveeVariant;
import ivf.humvee.VehicleTrunks;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.level.entity.Visibility;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class InteractionGameTests {
   private InteractionGameTests() {
   }

   private static void aim(Player player, Vec3 eye, Vec3 target) {
      Vec3 direction = target.subtract(eye).normalized();
      player.setPos(eye.x(), eye.y() - player.getEyeHeight(), eye.z());
      player.setYRot((float)Math.toDegrees(Math.atan2(-direction.x(), direction.z())));
      player.setXRot((float)(-Math.toDegrees(Math.asin(direction.y()))));
   }

   private static HumveeEntity spawn(GameTestHelper h) {
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      HumveeEntity e = HumveeEntity.spawn(h.getLevel(), p.getX(), p.getY(), p.getZ(), 0.0F);
      h.assertTrue(e != null, "Spawn");
      return e;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void rightClickTargetsOnlyOneDoorAndHullNeverMounts(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h);
      Player player = h.makeMockPlayer();
      Vec3 origin = VehicleWorld.get(h.getLevel()).root(vehicle).position();
      ArrayList<Player> riders = new ArrayList<>();

      try {
         player.setShiftKeyDown(true);

         for (int i = 0; i < 4; i++) {
            double side = i != 1 && i != 2 ? 1.0 : -1.0;
            double z = i < 2 ? 0.55 : -0.55;
            aim(player, origin.add(new Vec3(side * 3.0, 1.35, z)), origin.add(new Vec3(side * 1.3, 1.35, z)));
            HumveePicker.Hit target = VehicleInteraction.target(vehicle, player, true);
            h.assertTrue(target != null && target.part().equals("hatch" + (i + 1)), "Exact door target " + i);
            h.assertTrue(vehicle.interact(player, InteractionHand.MAIN_HAND).consumesAction(), "Door consumes action");
            h.assertTrue(vehicle.rig().open("hatch" + (i + 1)), "Only requested door opens");
            h.assertTrue(!player.isPassenger(), "Opening a door must not mount");
            vehicle.interact(player, InteractionHand.MAIN_HAND);
            h.assertTrue(!vehicle.rig().open("hatch" + (i + 1)), "Second click closes that door");
         }

         aim(player, origin.add(new Vec3(0.0, 1.0, 4.0)), origin.add(new Vec3(0.0, 1.0, 2.0)));
         vehicle.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(!player.isPassenger(), "Hull click must not select a nearest seat");
         h.assertTrue(HumveeSpec.PANELS.stream().noneMatch(p -> vehicle.rig().open(p.mesh())), "Other panels remain closed");
         player.setShiftKeyDown(false);

         for (int i = 0; i < 4; i++) {
            double side = i != 1 && i != 2 ? 1.0 : -1.0;
            double z = i < 2 ? 0.55 : -0.55;
            Player rider = h.makeMockPlayer();
            riders.add(rider);
            aim(rider, origin.add(new Vec3(side * 3.0, 1.35, z)), origin.add(new Vec3(side * 1.3, 1.35, z)));
            h.assertTrue(vehicle.interact(rider, InteractionHand.MAIN_HAND).consumesAction(), "A click on door " + i + " consumes the action");
            h.assertTrue(
               vehicle.seat(rider) < 0 && !rider.isPassenger() && vehicle.rig().open("hatch" + (i + 1)),
               "A click on door " + i + " opens the door and seats nobody: seat " + vehicle.seat(rider)
            );
         }

         h.assertTrue(vehicle.getPassengers().isEmpty(), "Nobody is in the vehicle after four door clicks");
         h.succeed();
      } finally {
         player.stopRiding();
         riders.forEach(LivingEntity::stopRiding);
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void explicitOccupiedSeatNeverFallsBackToAnotherPlace(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h);
      Player player = h.makeMockPlayer();
      Player stranger = h.makeMockPlayer();
      Vec3 origin = VehicleWorld.get(h.getLevel()).root(vehicle).position();

      try {
         int index = 2;
         Vec3 anchor = HumveeSpec.SEATS.get(index);
         aim(player, origin.add(anchor.add(new Vec3(0.0, 0.65, 0.0))), origin.add(anchor));
         HumveePicker.Hit target = VehicleInteraction.target(vehicle, player, true);
         h.assertTrue(target != null && target.kind() == HumveePicker.Kind.SEAT && target.seat() == index, "Explicit rear left seat");
         vehicle.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(vehicle.seat(player) == index, "Player enters requested seat, not nearest free seat");
         aim(stranger, origin.add(anchor.add(new Vec3(0.0, 0.65, 0.0))), origin.add(anchor));
         vehicle.interact(stranger, InteractionHand.MAIN_HAND);
         h.assertTrue(!stranger.isPassenger(), "Occupied seat cannot redirect to a different place");
         h.succeed();
      } finally {
         player.stopRiding();
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void pickupRequiresSneakingWrenchRealGeometryAndReturnsOneItem(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h);
      Player player = h.makeMockPlayer();
      Vec3 origin = VehicleWorld.get(h.getLevel()).root(vehicle).position();

      try {
         player.getAbilities().instabuild = true;
         aim(player, origin.add(new Vec3(0.0, 1.0, 4.0)), origin.add(new Vec3(0.0, 1.0, 2.0)));
         DamageSource attack = h.getLevel().damageSources().playerAttack(player);
         h.assertTrue(!vehicle.hurt(attack, 1.0F) && !vehicle.isRemoved(), "Creative bare hand cannot discard the vehicle");
         player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
         h.assertTrue(!vehicle.hurt(attack, 1.0F) && !vehicle.isRemoved(), "Plain wrench attack does not remove whole vehicle");
         player.setShiftKeyDown(true);
         aim(player, origin.add(new Vec3(3.0, 0.15, 0.0)), origin.add(new Vec3(-3.0, 0.15, 0.0)));
         h.assertTrue(!vehicle.hurt(attack, 1.0F) && !vehicle.isRemoved(), "Tracking-envelope empty space is not a removal target");
         aim(player, origin.add(new Vec3(0.0, 1.0, 10.0)), origin.add(new Vec3(0.0, 1.0, 2.0)));
         h.assertTrue(!vehicle.hurt(attack, 1.0F) && !vehicle.isRemoved(), "Out-of-reach removal rejected");
         aim(player, origin.add(new Vec3(0.0, 1.0, 4.0)), origin.add(new Vec3(0.0, 1.0, 2.0)));
         h.assertTrue(vehicle.hurt(attack, 1.0F) && vehicle.isRemoved(), "Sneak attack with wrench picks up actual hull");
         int items = player.getInventory().items.stream().filter(s -> s.is((Item)VehicleRegistry.HUMVEE_ITEM.get())).mapToInt(ItemStack::getCount).sum();
         h.assertTrue(items == 1, "Exactly one vehicle item returned");
         h.assertTrue(!vehicle.hurt(attack, 1.0F), "Repeated packet cannot duplicate vehicle item");
         h.succeed();
      } finally {
         if (!vehicle.isRemoved()) {
            vehicle.discard();
         }
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void nearerVehicleOccludesTheRequestedDoor(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h);
      Player player = h.makeMockPlayer();
      Vec3 origin = VehicleWorld.get(h.getLevel()).root(vehicle).position();
      HumveeEntity other = HumveeEntity.spawn(h.getLevel(), origin.x() + 3.6, origin.y(), origin.z(), 0.0F);
      h.assertTrue(other != null, "Occluding vehicle spawn");

      try {
         player.getAbilities().instabuild = true;
         aim(player, origin.add(new Vec3(6.0, 1.35, 0.55)), origin.add(new Vec3(1.3, 1.35, 0.55)));
         h.assertTrue(
            VehicleWorld.get(h.getLevel())
                  .pick(
                     vehicle,
                     ForgeGeometry.physics(player.getEyePosition()),
                     ForgeGeometry.physics(player.getEyePosition().add(player.getLookAngle().scale(player.getEntityReach()))),
                     true
                  )
               != null,
            "Requested door lies within reach"
         );
         h.assertTrue(VehicleInteraction.target(vehicle, player, true) == null, "A nearer hull occludes the requested vehicle");
         vehicle.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(!vehicle.rig().open("hatch1"), "Door cannot be toggled through another vehicle");
         h.succeed();
      } finally {
         vehicle.discard();
         other.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void blockOcclusionReachAndForgedHitCannotOpenPanels(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h);
      Player player = h.makeMockPlayer();
      Vec3 origin = VehicleWorld.get(h.getLevel()).root(vehicle).position();
      BlockPos wall = BlockPos.containing(origin.x() + 2.0, origin.y() + 1.0, origin.z() + 0.55);

      try {
         aim(player, origin.add(new Vec3(3.0, 1.35, 0.55)), origin.add(new Vec3(1.3, 1.35, 0.55)));
         h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
         vehicle.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(!vehicle.rig().open("hatch1"), "Block before door occludes click");
         h.getLevel().setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
         vehicle.interactAt(player, new net.minecraft.world.phys.Vec3(-1.3, 1.35, -0.55), InteractionHand.MAIN_HAND);
         h.assertTrue(HumveeSpec.PANELS.stream().noneMatch(p -> vehicle.rig().open(p.mesh())), "Forged point cannot switch the opposite panel");
         aim(player, origin.add(new Vec3(8.0, 1.35, 0.55)), origin.add(new Vec3(1.3, 1.35, 0.55)));
         vehicle.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(!vehicle.rig().open("hatch1"), "Door beyond interaction reach rejected");
         h.succeed();
      } finally {
         h.getLevel().setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
         vehicle.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80
   )
   public static void anEmitterIsStoredWithTheVehicleButDestructionAndHitsConsumeIt(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      HumveeEntity vehicle = spawn(h);
      Player player = h.makeMockPlayer();
      Vec3 origin = VehicleWorld.get(level).root(vehicle).position();
      RebMount.standIn(EntityType.MARKER, Items.STICK);
      HumveeEntity[] again = new HumveeEntity[1];

      try {
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 2));
         aim(player, origin.add(new Vec3(3.0, 1.35, 0.55)), origin.add(new Vec3(1.3, 1.35, 0.55)));
         vehicle.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(vehicle.rebMount() == null && player.getMainHandItem().getCount() == 2, "A click on a door does not put the emitter on");
         aim(player, origin.add(new Vec3(0.0, 3.2, 0.5)), origin.add(new Vec3(0.0, 1.0, 0.5)));
         h.assertTrue(vehicle.interact(player, InteractionHand.MAIN_HAND).consumesAction() && vehicle.rebMount() != null, "A click on the roof puts the emitter there");
         h.assertTrue(player.getMainHandItem().getCount() == 1, "and uses one item up");
         Vec3 local = vehicle.rebMount().local();
         h.assertTrue(local.y() > 1.2 && Math.abs(local.x()) < 1.5, "on the roof: " + local);
         vehicle.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(player.getMainHandItem().getCount() == 1, "There is room for one emitter only");
         h.runAfterDelay(
            3L,
            () -> {
               try {
                  int id = vehicle.rebEntityId();
                  Entity emitter = id < 0 ? null : level.getEntity(id);
                  h.assertTrue(emitter != null && emitter.getTags().contains("ivf_roof_emitter"), "The emitter's entity stands there (entity id " + id + ")");
                  Vec3 at = VehicleWorld.get(level).root(vehicle).worldPoint(local);
                  h.assertTrue(
                     emitter.position().distanceTo(new net.minecraft.world.phys.Vec3(at.x(), at.y(), at.z())) < 0.5,
                     "at the roof's point: " + emitter.position() + " against " + at
                  );
                  CompoundTag packed = vehicle.storedState();
                  h.assertTrue(packed.contains("IvfReb"), "The state of the packed vehicle carries the emitter");
                  again[0] = HumveeEntity.spawn(level, origin.x() + 7.0, origin.y(), origin.z(), 0.0F);
                  h.assertTrue(again[0] != null, "A second vehicle spawns");
                  again[0].restoreStored(packed);
                  h.assertTrue(
                     again[0].rebMount() != null && again[0].rebMount().local().subtract(local).length() < 1.0E-9,
                     "The emitter is where it was on the roof of the vehicle that is unpacked"
                  );
                  Marker copy = (Marker)EntityType.MARKER.create(level);
                  copy.addTag("ivf_roof_emitter");
                  h.assertTrue(MinecraftForge.EVENT_BUS.post(new EntityJoinLevelEvent(copy, level, true)), "A copy from a chunk is refused");
                  h.assertTrue(!MinecraftForge.EVENT_BUS.post(new EntityJoinLevelEvent(copy, level, false)), "one made fresh is not");
                  vehicle.applyWeaponDamage(1000.0F, level.damageSources().generic());
                  h.assertTrue(vehicle.isRemoved() && emitter.isRemoved(), "The destroyed vehicle and its emitter's entity are gone");
                  AABB area = vehicle.getBoundingBox().inflate(8.0);
                  h.assertTrue(
                     level.getEntities((Entity)null, area, ex -> ex.getTags().contains("ivf_roof_emitter")).isEmpty(), "No emitter's entity stays in the air"
                  );
                  h.assertTrue(
                     level.getEntitiesOfClass(ItemEntity.class, area, i -> i.getItem().is(Items.STICK)).isEmpty(),
                     "Destroyed emitter must not become a reusable item"
                  );
                  AABB wide = vehicle.getBoundingBox().inflate(24.0);
                  int sticks = level.getEntitiesOfClass(ItemEntity.class, wide, i -> i.getItem().is(Items.STICK)).size();
                  h.runAfterDelay(
                     3L,
                     () -> {
                        try {
                           int id2 = again[0].rebEntityId();
                           Entity emitter2 = id2 < 0 ? null : level.getEntity(id2);
                           h.assertTrue(emitter2 != null, "The emitter of the unpacked vehicle stands there (entity id " + id2 + ")");
                           AttackEntityEvent blow = new AttackEntityEvent(player, emitter2);
                           h.assertTrue(MinecraftForge.EVENT_BUS.post(blow), "Mounted emitter intercepts the strike");
                           h.assertTrue(
                              emitter2.isRemoved() && again[0].rebMount() == null && again[0].rebEntityId() == -1,
                              "Hit removes entity and stored mount immediately"
                           );
                           again[0].tick();
                           h.assertTrue(
                              again[0].rebMount() == null && !again[0].storedState().contains("IvfReb"),
                              "Broken emitter never respawns or returns in the packed item"
                           );
                           again[0].applyWeaponDamage(1000.0F, level.damageSources().generic());
                           h.assertTrue(again[0].isRemoved(), "The second destroyed vehicle is gone");
                           int after = level.getEntitiesOfClass(ItemEntity.class, wide, i -> i.getItem().is(Items.STICK)).size();
                           h.assertTrue(
                              after == sticks,
                              "An emitter that dropped itself in the blast is not dropped a second time: " + sticks + " sticks before, " + after + " after"
                           );
                           h.succeed();
                        } finally {
                           cleanEmitters(h, again[0], vehicle);
                        }
                     }
                  );
               } catch (Error | RuntimeException var15) {
                  cleanEmitters(h, again[0], vehicle);
                  throw var15;
               }
            }
         );
      } catch (Error | RuntimeException var7) {
         cleanEmitters(h, again[0], vehicle);
         throw var7;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80
   )
   public static void aChunkThatStopsBeingTrackedDoesNotTripOverTheEmitter(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      HumveeEntity vehicle = spawn(h);
      Player player = h.makeMockPlayer();
      Vec3 origin = VehicleWorld.get(level).root(vehicle).position();
      RebMount.standIn(EntityType.MARKER, Items.STICK);
      Entity[] behind = new Entity[1];

      try {
         player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK, 1));
         aim(player, origin.add(new Vec3(0.0, 3.2, 0.5)), origin.add(new Vec3(0.0, 1.0, 0.5)));
         h.assertTrue(vehicle.interact(player, InteractionHand.MAIN_HAND).consumesAction() && vehicle.rebMount() != null, "The emitter is put on the roof");
         h.runAfterDelay(
            3L,
            () -> {
               try {
                  Entity emitter = level.getEntity(vehicle.rebEntityId());
                  h.assertTrue(emitter != null, "The emitter's entity stands there");
                  long section = SectionPos.asLong(vehicle.blockPosition());
                  h.assertTrue(
                     SectionPos.asLong(emitter.blockPosition()) == section,
                     "the emitter shares the vehicle's section: " + emitter.blockPosition() + " / " + vehicle.blockPosition()
                  );
                  behind[0] = EntityType.MARKER.create(level);
                  behind[0].setPos(vehicle.getX(), vehicle.getY() + 0.5, vehicle.getZ());
                  level.addFreshEntity(behind[0]);
                  PersistentEntitySectionManager<Entity> manager = ((ServerEntitiesAccess)level).ivf$entityManager();
                  ChunkPos chunk = vehicle.chunkPosition();

                  try {
                     manager.updateChunkStatus(chunk, Visibility.HIDDEN);
                  } catch (ConcurrentModificationException var10) {
                     manager.updateChunkStatus(chunk, Visibility.TICKING);
                     throw new GameTestAssertException("the untracked chunk tripped over the emitter: " + var10);
                  }

                  manager.updateChunkStatus(chunk, Visibility.TICKING);
                  h.runAfterDelay(4L, () -> {
                     try {
                        AABB area = vehicle.getBoundingBox().inflate(6.0);
                        int emitters = level.getEntities((Entity)null, area, ex -> ex.getTags().contains("ivf_roof_emitter") && !ex.isRemoved()).size();
                        h.assertTrue(!vehicle.isRemoved() && vehicle.rebMount() != null, "The vehicle keeps its emitter");
                        h.assertTrue(emitters == 1, "exactly one emitter's entity on the roof again: " + emitters);
                        h.succeed();
                     } finally {
                        if (behind[0] != null) {
                           behind[0].discard();
                        }

                        cleanEmitters(h, null, vehicle);
                     }
                  });
               } catch (Error | RuntimeException var11) {
                  if (behind[0] != null) {
                     behind[0].discard();
                  }

                  cleanEmitters(h, null, vehicle);
                  throw var11;
               }
            }
         );
      } catch (Error | RuntimeException var7) {
         cleanEmitters(h, null, vehicle);
         throw var7;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40
   )
   public static void aVehicleThatFallsOutOfTheWorldGoesWithoutACrash(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
      double below = level.getMinBuildHeight() - 200;
      ArrayList<Entity> list = new ArrayList<>();

      try {
         list.add(HumveeEntity.spawn(level, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0.0F, HumveeVariant.PITBIKE, HumveeLivery.GREEN));
         list.add(Su25Entity.spawn(level, at.getX() + 20.5, at.getY() + 1, at.getZ() + 0.5, 0.0F));
         list.add(Bmp2Entity.spawn(level, at.getX() + 40.5, at.getY() + 1, at.getZ() + 0.5, 0.0F));

         for (Entity e : list) {
            h.assertTrue(e != null, "spawned");
            e.setPos(e.getX(), below, e.getZ());

            try {
               e.tick();
            } catch (RuntimeException var14) {
               throw new GameTestAssertException(e.getClass().getSimpleName() + " below the world crashed its tick: " + var14);
            }

            h.assertTrue(e.isRemoved(), e.getClass().getSimpleName() + " below the world is removed");
         }

         h.succeed();
      } finally {
         Iterator var10 = list.iterator();

         while (true) {
            if (!var10.hasNext()) {
               ;
            } else {
               Entity e = (Entity)var10.next();
               if (e != null && !e.isRemoved()) {
                  e.discard();
               }
            }
         }
      }
   }

   private static void cleanEmitters(GameTestHelper h, HumveeEntity second, HumveeEntity first) {
      RebMount.standIn(null, null);
      if (second != null && !second.isRemoved()) {
         second.discard();
      }

      if (!first.isRemoved()) {
         first.discard();
      }

      AABB area = first.getBoundingBox().inflate(16.0);

      for (Entity e : h.getLevel().getEntities((Entity)null, area, x -> x.getTags().contains("ivf_roof_emitter") || x instanceof ItemEntity)) {
         e.discard();
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60
   )
   public static void trunkOpensBehindTheOpenRearDoorToOneManAndKeepsItsLoad(GameTestHelper h) {
      HumveeEntity vehicle = spawn(h);
      ServerLevel level = h.getLevel();
      FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("IVFTrunkA".getBytes()), "IVFTrunkA"));
      FakePlayer other = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("IVFTrunkB".getBytes()), "IVFTrunkB"));
      HumveeEntity copy = null;

      try {
         BodyState root = VehicleWorld.get(level).root(vehicle);
         VehicleTrunks.Opening opening = VehicleTrunks.opening(vehicle.variant());
         h.assertTrue(opening != null && vehicle.trunk() != null && vehicle.trunk().getContainerSize() == 27, "The Humvee has a boot of 27 slots");
         Vec3 c = opening.centre();
         Vec3 look = root.worldPoint(new Vec3(c.x(), c.y() - 0.3, c.z() + 0.5));
         BiConsumer<Player, Vec3> stand = (who, local) -> {
            Vec3 at = root.worldPoint(local);
            aim(who, new Vec3(at.x(), at.y() - who.getBbHeight() * 0.5 + who.getEyeHeight(), at.z()), look);
         };
         Vec3 behind = new Vec3(c.x(), c.y() - 0.6, c.z() - 1.2);
         stand.accept(player, behind);
         player.setShiftKeyDown(true);
         vehicle.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(player.containerMenu == player.inventoryMenu, "A sneaking use at the shut boot works its door, never the boot");
         vehicle.rig().setDoor("bagaz", false);
         vehicle.rig().setDoor("bagaz_2", true);
         vehicle.interact(player, InteractionHand.MAIN_HAND);
         h.assertTrue(player.containerMenu instanceof ChestMenu m && m.getContainer() == vehicle.trunk(), "The open rear door gives the boot");
         vehicle.trunk().setItem(0, new ItemStack(Items.IRON_INGOT, 32));
         vehicle.trunk().setItem(7, new ItemStack(Items.DIAMOND, 3));
         stand.accept(other, behind);
         other.setShiftKeyDown(true);
         vehicle.interact(other, InteractionHand.MAIN_HAND);
         h.assertTrue(other.containerMenu == other.inventoryMenu && !vehicle.trunk().stillValid(other), "One man at a time");
         stand.accept(other, new Vec3(c.x() - 3.0, c.y() - 0.6, c.z() + 2.0));
         vehicle.interact(other, InteractionHand.MAIN_HAND);
         h.assertTrue(other.containerMenu == other.inventoryMenu, "A sneaking use at the side is not the boot");
         h.assertTrue(vehicle.trunk().stillValid(player), "Open while he stands there");
         stand.accept(player, new Vec3(c.x(), c.y() - 0.6, c.z() - 5.0));
         h.assertTrue(!vehicle.trunk().stillValid(player), "Shuts when he walks away");
         stand.accept(player, behind);
         vehicle.rig().setDoor("bagaz_2", false);
         h.assertTrue(!vehicle.trunk().stillValid(player), "Shuts with its door");
         vehicle.rig().setDoor("bagaz_2", true);
         h.assertTrue(vehicle.trunk().stillValid(player), "Opens again with it");
         CompoundTag state = IvfFleetApi.save(vehicle);
         h.assertTrue(state.contains("IvfTrunk"), "The hangar's state keeps the boot");
         List<ItemStack> items = IvfFleetApi.trunkItems(vehicle);
         h.assertTrue(items.size() == 2, "Two stacks in the boot: " + items);
         Entity spawned = IvfFleetApi.spawn(
            level, vehicle.variant().modelId(), null, List.of(), root.position().x() + 8.0, root.position().y(), root.position().z(), 0.0F, state
         );
         h.assertTrue(spawned instanceof HumveeEntity, "The stored vehicle comes back");
         copy = (HumveeEntity)spawned;
         List<ItemStack> back = IvfFleetApi.trunkItems(copy);
         h.assertTrue(
            back.size() == 2 && back.get(0).is(Items.IRON_INGOT) && back.get(0).getCount() == 32 && back.get(1).getCount() == 3, "With its load: " + back
         );
         h.assertTrue(copy.trunk().getItem(7).is(Items.DIAMOND), "In the same slots");
         copy.discard();
         copy = null;
         h.assertTrue(vehicle.saveWithoutId(new CompoundTag()).getList("IvfTrunk", 10).size() == 2, "The entity's save keeps the boot");
         Player packer = h.makeMockPlayer();
         Vec3 origin = root.position();
         aim(packer, origin.add(new Vec3(0.0, 1.0, 4.0)), origin.add(new Vec3(0.0, 1.0, 2.0)));
         packer.setShiftKeyDown(true);
         packer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack((ItemLike)VehicleRegistry.WRENCH.get()));
         h.assertTrue(!vehicle.hurt(level.damageSources().playerAttack(packer), 1.0F) && !vehicle.isRemoved(), "A loaded vehicle is not packed");
         AABB area = vehicle.getBoundingBox().inflate(12.0);
         vehicle.applyWeaponDamage(vehicle.hullHealth() + 1.0F, level.damageSources().generic());
         h.assertTrue(vehicle.isRemoved() && player.containerMenu == player.inventoryMenu, "The wreck is gone and the window shut");
         int iron = 0;
         int diamonds = 0;

         for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, area)) {
            if (e.getItem().is(Items.IRON_INGOT)) {
               iron += e.getItem().getCount();
            }

            if (e.getItem().is(Items.DIAMOND)) {
               diamonds += e.getItem().getCount();
            }
         }

         h.assertTrue(iron == 32 && diamonds == 3, "Everything falls out: " + iron + " iron, " + diamonds + " diamonds");
         h.succeed();
      } finally {
         player.closeContainer();
         other.closeContainer();
         if (copy != null && !copy.isRemoved()) {
            copy.discard();
         }

         if (!vehicle.isRemoved()) {
            vehicle.discard();
         }

         for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BlockPos.ZERO)).inflate(32.0))) {
            e.discard();
         }
      }
   }
}
