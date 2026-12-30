package ivf.forge.test;

import ivf.aircraft.stores.StoreCatalog;
import ivf.aircraft.stores.StoreType;
import ivf.aircraft.stores.Su25Armament;
import ivf.aircraft.weapons.Blast;
import ivf.forge.ForgeGeometry;
import ivf.forge.aircraft.Su25Entity;
import ivf.forge.aircraft.weapons.AircraftBlast;
import ivf.forge.aircraft.weapons.LaunchedWeapons;
import ivf.forge.vehicle.BallisticDamage;
import ivf.forge.vehicle.Bmp2Entity;
import ivf.forge.vehicle.Bmp2Weapons;
import ivf.forge.vehicle.CrewProtection;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.MountedWeapons;
import ivf.forge.vehicle.TrackedBallistics;
import ivf.forge.vehicle.VehicleWorld;
import ivf.forge.vehicle.WeaponDamage;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.HumveeWeaponSystem;
import ivf.physics.ballistics.ArmorBallistics;
import ivf.physics.body.BodyState;
import ivf.physics.math.Vec3;
import ivf.physics.tracks.TrackedSpec;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class OnFootDamageGameTests {
   private static final float HEALTH = 1000.0F;

   private OnFootDamageGameTests() {
   }

   private static void save(String file, List<String> rows) {
      try {
         Path dir = Path.of("../build/reports/on-foot-damage");
         Files.createDirectories(dir);
         Files.write(dir.resolve(file), rows);
      } catch (IOException var3) {
         throw new UncheckedIOException(var3);
      }
   }

   private static String row(String format, Object... args) {
      return String.format(Locale.ROOT, format, args);
   }

   private static List<OnFootDamageGameTests.Gun> guns() {
      ArrayList<OnFootDamageGameTests.Gun> out = new ArrayList<>();
      out.add(new OnFootDamageGameTests.Gun("Su25 GSh30 AP", f -> f.gun(MountedWeapons.GSH30_AP)));
      out.add(new OnFootDamageGameTests.Gun("Su25 GSh30 HE", f -> f.gun(MountedWeapons.GSH30_HE)));
      out.add(new OnFootDamageGameTests.Gun("SPPU22 GSh23 AP", f -> f.gun(MountedWeapons.GSH23_AP)));
      out.add(new OnFootDamageGameTests.Gun("SPPU22 GSh23 HE", f -> f.gun(MountedWeapons.GSH23_HE)));

      for (HumveeWeaponSystem.Weapon w : List.of(
         HumveeWeaponSystem.Weapon.M2,
         HumveeWeaponSystem.Weapon.DSHK,
         HumveeWeaponSystem.Weapon.KPVT,
         HumveeWeaponSystem.Weapon.PKT,
         HumveeWeaponSystem.Weapon.MK19,
         HumveeWeaponSystem.Weapon.TOW
      )) {
         out.add(new OnFootDamageGameTests.Gun("Wheeled " + w, f -> f.wheel(w)));
      }

      for (Bmp2Weapons.Ammo a : Bmp2Weapons.Ammo.values()) {
         if (a != Bmp2Weapons.Ammo.SMOKE && a.group != Bmp2Weapons.Group.MISSILE) {
            out.add(new OnFootDamageGameTests.Gun("Tracked " + a, f -> f.track(a)));
         }
      }

      return out;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 700,
      batch = "ivf-on-foot-direct"
   )
   public static void everyGunHitsAnUnmountedPlayerWithAndWithoutArmor(GameTestHelper h) {
      OnFootDamageGameTests.Fixture f = new OnFootDamageGameTests.Fixture(h);
      List<OnFootDamageGameTests.Gun> guns = guns();
      ArrayList<String> rows = new ArrayList<>();
      rows.add("weapon,armor,hp_lost");
      int[] i = new int[]{0};
      float[] bare = new float[]{0.0F};
      Runnable[] next = new Runnable[1];
      next[0] = () -> {
         try {
            if (i[0] >= guns.size() * 2) {
               save("direct.csv", rows);
               f.close();
               h.succeed();
            } else {
               OnFootDamageGameTests.Gun gun = guns.get(i[0] / 2);
               boolean armor = i[0] % 2 != 0;
               f.drop();
               f.reset(armor);
               gun.fire().accept(f);
               h.runAfterDelay(5L, () -> {
                  try {
                     float lost = 1000.0F - f.target.getHealth();
                     h.assertTrue(lost > 0.0F && lost < 1000.0F, gun.name() + " hits a player outside a vehicle: " + lost);
                     h.assertTrue(!f.target.isPassenger(), "Target remained outside a vehicle");
                     if (!armor) {
                        bare[0] = lost;
                     } else {
                        h.assertTrue(lost < bare[0], "Diamond armor reduces " + gun.name() + ": " + lost + " / " + bare[0]);
                     }

                     String line = row("%s,%s,%.5f", gun.name(), armor ? "diamond" : "none", lost);
                     rows.add(line);
                     System.out.println("IVF-ON-FOOT " + line);
                     i[0]++;
                     next[0].run();
                  } catch (Error | RuntimeException var10) {
                     f.close();
                     throw var10;
                  }
               });
            }
         } catch (Error | RuntimeException var9) {
            f.close();
            throw var9;
         }
      };
      h.runAfterDelay(5L, () -> next[0].run());
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-on-foot-blast"
   )
   public static void everySu25WarheadHurtsPlayersByDistanceArmorAndCover(GameTestHelper h) {
      OnFootDamageGameTests.Fixture f = new OnFootDamageGameTests.Fixture(h);
      h.runAfterDelay(
         5L,
         () -> {
            OnFootDamageGameTests.Fixture var2 = f;

            try {
               ArrayList<String> rows = new ArrayList<>();
               rows.add("store,distance_m,armor,cover,hp_lost");

               for (StoreType store : StoreCatalog.all()) {
                  Blast blast = Su25Armament.blast(store);
                  if (blast != null) {
                     for (boolean armor : new boolean[]{false, true}) {
                        float previous = 1000.0F;

                        for (double distance : new double[]{1.0, 5.0, 10.0, blast.entityRadius() + 1.0}) {
                           f.reset(armor);
                           Vec3 centre = f.at.add(new Vec3(-distance, 0.0, 0.0));
                           AircraftBlast.detonate(h.getLevel(), f.aircraft, f.shooter, centre, blast, 0.0, false);
                           float lost = 1000.0F - f.target.getHealth();
                           h.assertTrue(lost <= previous + 0.001, "Blast damage falls with distance: " + store.id());
                           previous = lost;
                           h.assertTrue(
                              distance < blast.entityRadius() ? lost > 0.0F : lost == 0.0F,
                              "Blast reaches only its radius: " + store.id() + " at " + distance + ": " + lost
                           );
                           rows.add(row("%s,%.2f,%s,none,%.5f", store.id(), distance, armor ? "diamond" : "none", lost));
                        }
                     }

                     f.reset(false);
                     Vec3 centre = f.at.add(new Vec3(-5.0, 0.0, 0.0));
                     AircraftBlast.detonate(h.getLevel(), f.aircraft, f.shooter, centre, blast, 0.0, false);
                     float open = 1000.0F - f.target.getHealth();
                     BlockPos wall = BlockPos.containing(f.at.x() - 2.0, f.at.y() - 0.5, f.at.z());
                     h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
                     f.blocks.add(wall);
                     f.reset(false);
                     AircraftBlast.detonate(h.getLevel(), f.aircraft, f.shooter, centre, blast, 0.0, false);
                     float covered = 1000.0F - f.target.getHealth();
                     h.assertTrue(
                        Math.abs(covered - open * 0.2) < 0.002, "Solid cover leaves one fifth of the blast: " + store.id() + " " + covered + " / " + open
                     );
                     rows.add(row("%s,5.00,none,stone,%.5f", store.id(), covered));
                     h.getLevel().removeBlock(wall, false);
                     f.blocks.remove(wall);
                  }
               }

               save("aircraft-blasts.csv", rows);
               h.succeed();
            } catch (Throwable var20) {
               if (f != null) {
                  try {
                     var2.close();
                  } catch (Throwable var19) {
                     var20.addSuppressed(var19);
                  }
               }

               throw var20;
            }

            if (f != null) {
               f.close();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-on-foot-burst"
   )
   public static void rapidHitsAndHitsAfterTheVanillaCooldownAreMeasuredSeparately(GameTestHelper h) {
      OnFootDamageGameTests.Fixture f = new OnFootDamageGameTests.Fixture(h);
      ArrayList<String> rows = new ArrayList<>();
      rows.add("scenario,rounds,hp_lost");
      h.runAfterDelay(5L, () -> {
         f.reset(false);
         f.gun(MountedWeapons.GSH30_AP);
         h.runAfterDelay(2L, () -> {
            float single = 1000.0F - f.target.getHealth();
            rows.add(row("single,1,%.5f", single));
            h.assertTrue(single >= 89.9, "A 30 mm body hit is lethal even in wearable armour: " + single);
            f.drop();
            f.reset(false);

            for (int i = 0; i < 5; i++) {
               f.gun(MountedWeapons.GSH30_AP);
            }

            h.runAfterDelay(2L, () -> {
               float rapid = 1000.0F - f.target.getHealth();
               rows.add(row("same_tick,5,%.5f", rapid));
               h.assertTrue(Math.abs(rapid - single * 5.0F) < 0.01, "Every independent round of a burst damages: " + rapid + " / " + single);
               f.drop();
               h.runAfterDelay(11L, () -> {
                  for (int tick = 0; tick < 11; tick++) {
                     f.target.baseTick();
                  }

                  f.target.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
                  f.target.setPos(f.at.x(), f.at.y() - 0.9, f.at.z());
                  f.gun(MountedWeapons.GSH30_AP);
                  h.runAfterDelay(2L, () -> {
                     try {
                        float delayed = 1000.0F - f.target.getHealth();
                        rows.add(row("burst_then_one_after_11_ticks,6,%.5f", delayed));
                        h.assertTrue(Math.abs(delayed - rapid - single) < 0.01, "The later round also damages once: " + rows);
                        save("bursts.csv", rows);
                        rows.forEach(s -> System.out.println("IVF-ON-FOOT " + s));
                        h.succeed();
                     } finally {
                        f.close();
                     }
                  });
               });
            });
         });
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "ivf-on-foot-rocket"
   )
   public static void aLaunchedS8DetectsAndDamagesAnUnmountedPlayer(GameTestHelper h) {
      OnFootDamageGameTests.Fixture f = new OnFootDamageGameTests.Fixture(h);
      h.runAfterDelay(
         5L,
         () -> {
            f.reset(false);
            long id = LaunchedWeapons.launch(
               h.getLevel(),
               new LaunchedWeapons.Launch(
                  f.aircraft, f.shooter, Su25Armament.S8_FLIGHT, Su25Armament.S8, f.at.add(new Vec3(0.0, 0.0, -24.0)), Vec3.Z, Vec3.ZERO, null
               )
            );
            h.assertTrue(id > 0L, "The S-8 launches");
            h.runAfterDelay(12L, () -> {
               try {
                  h.assertTrue(LaunchedWeapons.fate(id) == LaunchedWeapons.Fate.CONTACT, "The rocket hits the player: " + LaunchedWeapons.fate(id));
                  float lost = 1000.0F - f.target.getHealth();
                  h.assertTrue(lost > 0.0F && !f.target.isPassenger(), "The rocket's blast takes health from a player on foot: " + lost);
                  save("rocket.csv", List.of("weapon,hp_lost", row("S8 contact,%.5f", lost)));
                  h.succeed();
               } finally {
                  f.close();
               }
            });
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 250,
      batch = "ivf-balanced-crew"
   )
   public static void armorStopsWeakRoundsAndPenetratingCannonsReachTheCrew(GameTestHelper h) {
      OnFootDamageGameTests.Fixture f = new OnFootDamageGameTests.Fixture(h);
      ArrayList<String> rows = new ArrayList<>();
      rows.add("case,crew_hp_lost,hull_hp_lost");
      List<OnFootDamageGameTests.CrewCase> cases = List.of(
         new OnFootDamageGameTests.CrewCase("M1114 PKT", HumveeVariant.M1114, null, Bmp2Weapons.Ammo.PKT, false, 0),
         new OnFootDamageGameTests.CrewCase("M1114 M2", HumveeVariant.M1114, null, null, true, 1),
         new OnFootDamageGameTests.CrewCase("M1114 30AP", HumveeVariant.M1114, null, Bmp2Weapons.Ammo.AP, false, 2),
         new OnFootDamageGameTests.CrewCase("BMP2 PKT", null, TrackedSpec.BMP2, Bmp2Weapons.Ammo.PKT, false, 0),
         new OnFootDamageGameTests.CrewCase("BMP2 NSVT", null, TrackedSpec.BMP2, Bmp2Weapons.Ammo.NSVT, false, 1),
         new OnFootDamageGameTests.CrewCase("BMP2 30AP", null, TrackedSpec.BMP2, Bmp2Weapons.Ammo.AP, false, 2),
         new OnFootDamageGameTests.CrewCase("T72A 30AP", null, TrackedSpec.T72A, Bmp2Weapons.Ammo.AP, false, 0),
         new OnFootDamageGameTests.CrewCase("T72A 125APFSDS", null, TrackedSpec.T72A, Bmp2Weapons.Ammo.APFSDS_125, false, 2),
         new OnFootDamageGameTests.CrewCase("M1A2 30AP", null, TrackedSpec.M1A2, Bmp2Weapons.Ammo.AP, false, 0),
         new OnFootDamageGameTests.CrewCase("M1A2 120APFSDS", null, TrackedSpec.M1A2, Bmp2Weapons.Ammo.APFSDS_120, false, 2),
         new OnFootDamageGameTests.CrewCase("Bradley PKT", null, TrackedSpec.M2A3, Bmp2Weapons.Ammo.PKT, false, 0),
         new OnFootDamageGameTests.CrewCase("Bradley 30AP", null, TrackedSpec.M2A3, Bmp2Weapons.Ammo.AP, false, -1),
         new OnFootDamageGameTests.CrewCase("Bradley 25APFSDS", null, TrackedSpec.M2A3, Bmp2Weapons.Ammo.AP_25, false, 2)
      );
      int[] index = new int[]{0};
      Runnable[] next = new Runnable[1];
      next[0] = () -> {
         if (index[0] == cases.size()) {
            try {
               save("crew-armor.csv", rows);
               h.succeed();
            } finally {
               f.close();
            }
         } else {
            OnFootDamageGameTests.CrewCase c = cases.get((int)(index[0]++));
            f.drop();
            f.reset(false);
            f.target.setPos(f.at.x(), f.at.y() + 15.0, f.at.z());
            Entity vehicle;
            if (c.wheel() != null) {
               HumveeEntity v = HumveeEntity.spawn(h.getLevel(), f.at.x(), f.at.y(), f.at.z(), 0.0F, c.wheel(), HumveeLivery.SAND);
               h.assertTrue(v != null, "Crew target " + c.name());
               vehicle = v;
               VehicleWorld.get(h.getLevel()).physics().freeze(v.rig().physicalBodies());
               h.assertTrue(v.mount(f.target, 1), "The passenger sits inside the Humvee");
               v.positionRider(f.target);
            } else {
               Bmp2Entity v = Bmp2Entity.spawn(h.getLevel(), f.at.x(), f.at.y(), f.at.z(), 0.0F, c.track());
               h.assertTrue(v != null, "Crew target " + c.name());
               vehicle = v;
               VehicleWorld.get(h.getLevel()).physics().freeze(v.assembly().bodies());
               h.assertTrue(v.mount(f.target, c.track() == TrackedSpec.BMP2 ? 4 : 0), "The passenger sits inside " + c.name());
               v.positionRider(f.target);
            }

            float hull = vehicle instanceof HumveeEntity v ? v.hullHealth() : ((Bmp2Entity)vehicle).hullHealth();
            Vec3 centre = ForgeGeometry.physics(f.target.getBoundingBox().getCenter());
            Vec3 from = centre.add(new Vec3(10.0, 0.0, 0.0));
            Consumer<MountedWeapons.VehicleHit> previous = MountedWeapons.vehicleHits;
            ArrayList<MountedWeapons.VehicleHit> hits = new ArrayList<>();
            MountedWeapons.vehicleHits = hit -> {
               previous.accept(hit);
               if (hit.vehicle() == vehicle) {
                  hits.add(hit);
               }
            };
            if (c.wheelGun()) {
               MountedWeapons.testRound(f.wheeled, f.shooter, HumveeWeaponSystem.Weapon.M2, from, new Vec3(-460.0, 0.0, 0.0));
            } else {
               MountedWeapons.testTrackedRound(
                  f.tracked, f.shooter, c.ammo(), from, new Vec3(-MountedWeapons.trackedProfile(c.ammo()).referenceSpeed(), 0.0, 0.0)
               );
            }

            h.runAfterDelay(
               5L,
               () -> {
                  try {
                     float hp = 1000.0F - f.target.getHealth();
                     float lost = hull - (vehicle instanceof HumveeEntity vx ? vx.hullHealth() : ((Bmp2Entity)vehicle).hullHealth());
                     rows.add(row("%s,%.5f,%.5f", c.name(), hp, lost));
                     System.out.println("IVF-BALANCE " + rows.get(rows.size() - 1));
                     if (c.expected() == 0) {
                        h.assertTrue(hp == 0.0F && lost == 0.0F, "Stopped by armour: " + rows.get(rows.size() - 1));
                     } else if (c.expected() < 0) {
                        h.assertTrue(
                           hp == 0.0F && lost > 0.0F && hits.stream().anyMatch(hit -> hit.outcome() == ArmorBallistics.Outcome.STOP),
                           "The outer plate is penetrated but a further plate still stops the round before the crew: " + rows.get(rows.size() - 1)
                        );
                     } else {
                        h.assertTrue(
                           hp >= (c.expected() == 2 ? 20.0 : 0.05) && lost > 0.0F,
                           "A penetrating round damages the hull and crew: " + rows.get(rows.size() - 1) + " hits=" + hits + " box=" + f.target.getBoundingBox()
                        );
                     }
                  } catch (Error | RuntimeException var15x) {
                     f.close();
                     throw var15x;
                  } finally {
                     MountedWeapons.vehicleHits = previous;
                     f.target.stopRiding();
                     vehicle.discard();
                  }

                  next[0].run();
               }
            );
         }
      };
      h.runAfterDelay(5L, () -> next[0].run());
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-balanced-pilot"
   )
   public static void separateRoundsFromOneCarrierCanHitTheArmoredPilotAgain(GameTestHelper h) {
      OnFootDamageGameTests.Fixture f = new OnFootDamageGameTests.Fixture(h);
      h.runAfterDelay(
         5L,
         () -> {
            OnFootDamageGameTests.Fixture var2 = f;

            try {
               f.reset(false);
               h.assertTrue(f.aircraft.mount(f.target), "The pilot sits inside the cockpit");
               BodyState root = VehicleWorld.get(h.getLevel()).physics().state(f.aircraft.assembly().fuselage());
               Vec3 a = root.worldPoint(new Vec3(-2.5, 1.9, 3.7));
               Vec3 b = root.worldPoint(new Vec3(2.5, 1.9, 3.7));
               ArmorBallistics.Projectile rifle = MountedWeapons.trackedProfile(Bmp2Weapons.Ammo.PKT);
               f.aircraft.damage().shot(a, b, 3.0, rifle, rifle.referenceSpeed(), WeaponDamage.projectile(h.getLevel(), f.wheeled, f.shooter));
               h.assertTrue(f.target.getHealth() == 1000.0F, "The closed cockpit stops rifle fire");
               ArmorBallistics.Projectile profile = BallisticDamage.profile(HumveeWeaponSystem.Weapon.M2);
               float[] losses = new float[2];

               for (int i = 0; i < 2; i++) {
                  WeaponDamage.Batch batch = WeaponDamage.batch();

                  try {
                     h.assertTrue(
                        f.aircraft.damage().shot(a, b, 12.0, profile, profile.referenceSpeed(), WeaponDamage.projectile(h.getLevel(), f.wheeled, f.shooter)),
                        "The line hits the cockpit"
                     );
                  } finally {
                     batch.close();
                  }

                  losses[i] = 1000.0F - f.target.getHealth();
               }

               h.assertTrue(
                  losses[0] > 0.0F && Math.abs(losses[1] - 2.0F * losses[0]) < 0.01,
                  "Two different rounds of one carrier hit twice through cockpit armour: " + Arrays.toString(losses)
               );
               save("pilot.csv", List.of("rounds,hp_lost", row("1,%.5f", losses[0]), row("2,%.5f", losses[1])));
               h.succeed();
            } catch (Throwable var17) {
               if (f != null) {
                  try {
                     var2.close();
                  } catch (Throwable var15) {
                     var17.addSuppressed(var15);
                  }
               }

               throw var17;
            }

            if (f != null) {
               f.close();
            }
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 40,
      batch = "ivf-balanced-attack"
   )
   public static void oneAttackCombinesContactAndBlastButOtherAttacksAndWearableArmorStillWork(GameTestHelper h) {
      OnFootDamageGameTests.Fixture f = new OnFootDamageGameTests.Fixture(h);
      h.runAfterDelay(5L, () -> {
         OnFootDamageGameTests.Fixture var2 = f;

         try {
            f.reset(true);
            WeaponDamage.Source bullet = WeaponDamage.projectile(h.getLevel(), f.wheeled, f.shooter);
            WeaponDamage.Batch batch = WeaponDamage.batch();

            try {
               CrewProtection.hurtResolved(f.target, bullet, 30.0F);
               CrewProtection.hurtResolved(f.target, WeaponDamage.explosion(h.getLevel(), f.wheeled, f.shooter, f.at, bullet), 24.0F);
            } finally {
               batch.close();
            }

            float single = 1000.0F - f.target.getHealth();
            h.assertTrue(Math.abs(single - 15.0F) < 0.01, "Contact and blast apply wearable armour once to the strongest hit: " + single);
            CrewProtection.hurtResolved(f.target, WeaponDamage.projectile(h.getLevel(), f.wheeled, f.shooter), 30.0F);
            h.assertTrue(Math.abs(1000.0F - f.target.getHealth() - 2.0F * single) < 0.01, "A different round hits during vanilla cooldown");
            f.reset(false);
            DamageSource vanilla = h.getLevel().damageSources().generic();
            CrewProtection.hurtResolved(f.target, vanilla, 10.0F);
            CrewProtection.hurtResolved(f.target, vanilla, 10.0F);
            h.assertTrue(1000.0F - f.target.getHealth() == 10.0F, "Unrelated vanilla attacks retain their own cooldown");
            f.reset(true);
            f.target.setHealth(20.0F);
            h.assertTrue(f.tracked.mount(f.target, 4), "Armoured passenger in the BMP-2");
            f.tracked.applyHullDamage(f.tracked.maxHull(), WeaponDamage.projectile(h.getLevel(), f.wheeled, f.shooter));
            h.assertTrue(!f.target.isAlive() && !f.target.isPassenger(), "A catastrophic hull loss is lethal to a normal-health passenger even in diamond armour");
            h.succeed();
         } catch (Throwable var12) {
            if (f != null) {
               try {
                  var2.close();
               } catch (Throwable var10) {
                  var12.addSuppressed(var10);
               }
            }

            throw var12;
         }

         if (f != null) {
            f.close();
         }
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 50,
      batch = "ivf-balanced-warhead"
   )
   public static void rocketJetsReachCrewOnlyAfterPenetratingAndHeCannotIgnoreTankArmor(GameTestHelper h) {
      OnFootDamageGameTests.Fixture f = new OnFootDamageGameTests.Fixture(h);
      ArrayList<String> rows = new ArrayList<>();
      rows.add("target,jet_crew_hp,jet_hull_hp,he_hull_hp");
      h.runAfterDelay(
         5L,
         () -> {
            OnFootDamageGameTests.Fixture var3 = f;

            try {
               for (TrackedSpec spec : List.of(TrackedSpec.T72A, TrackedSpec.BMP2)) {
                  f.reset(false);
                  f.target.setPos(f.at.x(), f.at.y() + 20.0, f.at.z());
                  Bmp2Entity vehicle = Bmp2Entity.spawn(h.getLevel(), f.at.x(), f.at.y(), f.at.z(), 0.0F, spec);
                  h.assertTrue(vehicle != null, "Warhead target " + spec.modelId());

                  try {
                     VehicleWorld.get(h.getLevel()).physics().freeze(vehicle.assembly().bodies());
                     vehicle.mount(f.target, spec == TrackedSpec.BMP2 ? 4 : 0);
                     vehicle.positionRider(f.target);
                     Vec3 centre = ForgeGeometry.physics(f.target.getBoundingBox().getCenter());
                     Vec3 direction = spec == TrackedSpec.BMP2 ? new Vec3(-1.0, 0.0, 0.0) : new Vec3(0.0, 0.0, -1.0);
                     Vec3 from = centre.subtract(direction.multiply(12.0));
                     TrackedBallistics.Hit plate = vehicle.assembly()
                        .ballistics()
                        .cast(from, centre)
                        .stream()
                        .filter(hit -> hit.envelope())
                        .findFirst()
                        .orElseThrow();
                     float hull = vehicle.hullHealth();
                     WeaponDamage.Source source = WeaponDamage.explosion(h.getLevel(), f.aircraft, f.shooter, plate.point());
                     WeaponDamage.Batch batch = WeaponDamage.batch();

                     try {
                        MountedWeapons.heatWarhead(f.aircraft, f.shooter, plate.point(), direction, Su25Armament.S8.jet(), source);
                     } finally {
                        batch.close();
                     }

                     float hp = 1000.0F - f.target.getHealth();
                     float jet = hull - vehicle.hullHealth();
                     float before = vehicle.hullHealth();
                     AircraftBlast.detonate(h.getLevel(), f.aircraft, f.shooter, plate.point().subtract(direction.multiply(0.2)), Su25Armament.S13, 0.0, false);
                     float he = before - vehicle.hullHealth();
                     rows.add(row("%s,%.5f,%.5f,%.5f", spec.modelId(), hp, jet, he));
                     if (spec == TrackedSpec.T72A) {
                        h.assertTrue(hp == 0.0F && jet == 0.0F && he == 0.0F, "The tank's front stops the S-8 jet and HE hull damage: " + rows);
                     } else {
                        h.assertTrue(hp >= 20.0F && jet > 0.0F, "The S-8 jet penetrates the BMP-2 side and reaches the crew: " + rows);
                     }
                  } finally {
                     f.target.stopRiding();
                     vehicle.discard();
                  }
               }

               save("warheads-armor.csv", rows);
               rows.forEach(s -> System.out.println("IVF-BALANCE " + s));
               h.succeed();
            } catch (Throwable var30) {
               if (f != null) {
                  try {
                     var3.close();
                  } catch (Throwable var27) {
                     var30.addSuppressed(var27);
                  }
               }

               throw var30;
            }

            if (f != null) {
               f.close();
            }
         }
      );
   }

   private record CrewCase(String name, HumveeVariant wheel, TrackedSpec track, Bmp2Weapons.Ammo ammo, boolean wheelGun, int expected) {
   }

   private static final class Fixture implements AutoCloseable {
      final GameTestHelper h;
      final Vec3 at;
      final Player shooter;
      final Player target;
      final HumveeEntity wheeled;
      final Bmp2Entity tracked;
      final Su25Entity aircraft;
      final List<ChunkPos> forced = new ArrayList<>();
      final List<BlockPos> blocks = new ArrayList<>();
      final Difficulty previousDifficulty;
      final boolean previousRegen;

      Fixture(GameTestHelper h) {
         this.h = h;
         this.previousDifficulty = h.getLevel().getDifficulty();
         this.previousRegen = h.getLevel().getGameRules().getBoolean(GameRules.RULE_NATURAL_REGENERATION);
         h.getLevel().getServer().setDifficulty(Difficulty.NORMAL, true);
         ((BooleanValue)h.getLevel().getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION)).set(false, h.getLevel().getServer());
         BlockPos p = h.absolutePos(BlockPos.ZERO);
         this.at = new Vec3(p.getX() + 512.5, h.getLevel().getMaxBuildHeight() - 48, p.getZ() + 512.5);

         for (int x = -3; x <= 6; x++) {
            for (int z = -3; z <= 3; z++) {
               ChunkPos c = new ChunkPos(((int)Math.floor(this.at.x()) >> 4) + x, ((int)Math.floor(this.at.z()) >> 4) + z);
               if (!h.getLevel().getForcedChunks().contains(c.toLong())) {
                  h.getLevel().setChunkForced(c.x, c.z, true);
                  this.forced.add(c);
               }

               h.getLevel().getChunk(c.x, c.z);
            }
         }

         this.shooter = h.makeMockPlayer();
         this.target = h.makeMockPlayer();
         this.target.getAbilities().invulnerable = false;
         this.target.getAbilities().instabuild = false;
         this.target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
         this.target.setNoGravity(true);
         this.reset(false);
         h.assertTrue(h.getLevel().addFreshEntity(this.target), "The target player belongs to the server level");
         this.wheeled = HumveeEntity.spawn(h.getLevel(), this.at.x() + 80.0, this.at.y(), this.at.z() - 20.0, 0.0F, HumveeVariant.M1167_M2, HumveeLivery.SAND);
         this.tracked = Bmp2Entity.spawn(h.getLevel(), this.at.x() + 80.0, this.at.y(), this.at.z(), 0.0F);
         this.aircraft = Su25Entity.spawn(h.getLevel(), this.at.x() + 80.0, this.at.y(), this.at.z() + 20.0, 0.0F);
         h.assertTrue(this.wheeled != null && this.tracked != null && this.aircraft != null, "The three launch platforms spawn");
         VehicleWorld world = VehicleWorld.get(h.getLevel());
         world.physics().freeze(this.wheeled.rig().physicalBodies());
         world.physics().freeze(this.tracked.assembly().bodies());
         world.physics().freeze(this.aircraft.assembly().bodies());
      }

      void reset(boolean armor) {
         this.target.stopRiding();
         this.target.invulnerableTime = 0;
         this.target.setHealth(1000.0F);
         this.target.setAbsorptionAmount(0.0F);
         this.target.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
         this.target.setPos(this.at.x(), this.at.y() - 0.9, this.at.z());
         this.target.setItemSlot(EquipmentSlot.HEAD, armor ? new ItemStack(Items.DIAMOND_HELMET) : ItemStack.EMPTY);
         this.target.setItemSlot(EquipmentSlot.CHEST, armor ? new ItemStack(Items.DIAMOND_CHESTPLATE) : ItemStack.EMPTY);
         this.target.setItemSlot(EquipmentSlot.LEGS, armor ? new ItemStack(Items.DIAMOND_LEGGINGS) : ItemStack.EMPTY);
         this.target.setItemSlot(EquipmentSlot.FEET, armor ? new ItemStack(Items.DIAMOND_BOOTS) : ItemStack.EMPTY);
         this.target.tick();
         this.target.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
         this.target.setPos(this.at.x(), this.at.y() - 0.9, this.at.z());
         this.h.assertTrue(!this.target.isPassenger() && !this.target.getAbilities().invulnerable, "An unmounted survival target");
      }

      Vec3 origin() {
         return this.at.add(new Vec3(0.0, 0.0, -8.0));
      }

      void gun(MountedWeapons.AircraftGun gun) {
         long id = MountedWeapons.fireAircraft(this.aircraft, this.shooter, gun, this.origin(), Vec3.Z, Vec3.ZERO, 0.0, null, 1.0F);
         this.h.assertTrue(id > 0L, "Aircraft round launched");
      }

      void wheel(HumveeWeaponSystem.Weapon weapon) {
         double speed = HumveeWeaponSystem.forVariant(this.wheeled.variant()).spec(weapon).velocity();
         MountedWeapons.testRound(this.wheeled, this.shooter, weapon, this.origin(), Vec3.Z.multiply(speed));
      }

      void track(Bmp2Weapons.Ammo ammo) {
         MountedWeapons.testTrackedRound(this.tracked, this.shooter, ammo, this.origin(), Vec3.Z.multiply(MountedWeapons.trackedProfile(ammo).referenceSpeed()));
      }

      void drop() {
         for (Entity v : List.of(this.wheeled, this.tracked, this.aircraft)) {
            MountedWeapons.dropRounds(v);
         }
      }

      @Override
      public void close() {
         this.drop();
         this.target.discard();
         this.shooter.discard();

         for (Entity v : List.of(this.wheeled, this.tracked, this.aircraft)) {
            v.discard();
         }

         for (BlockPos b : this.blocks) {
            this.h.getLevel().removeBlock(b, false);
         }

         for (ChunkPos c : this.forced) {
            this.h.getLevel().setChunkForced(c.x, c.z, false);
         }

         this.h.getLevel().getServer().setDifficulty(this.previousDifficulty, true);
         ((BooleanValue)this.h.getLevel().getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION)).set(this.previousRegen, this.h.getLevel().getServer());
      }
   }

   private record Gun(String name, Consumer<OnFootDamageGameTests.Fixture> fire) {
   }
}
