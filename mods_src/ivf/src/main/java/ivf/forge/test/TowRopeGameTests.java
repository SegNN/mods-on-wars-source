package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.TowRopes;
import ivf.forge.vehicle.VehicleRegistry;
import ivf.forge.wreck.VehicleWreckEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class TowRopeGameTests {
   private TowRopeGameTests() {
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 3000,
      batch = "ivf-r182-tow"
   )
   public static void aHumveeAndABmp2TowAHumvee(GameTestHelper h) {
      run(h, "humvee:m1167", false, () -> run(h, "bmp2:bmp2", true, () -> heavy(h, h::succeed)));
   }

   private static void heavy(GameTestHelper h, Runnable then) {
      BlockPos p = VehicleTestTerrain.track(h, 150, 0, false, 24);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            double leadZ = p.getZ() + 3;
            double towZ = leadZ - IvfFleetApi.size("humvee:m1167")[2] / 2.0 - 3.2 - IvfFleetApi.size("bmp2:bmp2")[2] / 2.0;
            Entity lead = IvfFleetApi.spawn(level, "humvee:m1167", null, null, p.getX() + 0.5, p.getY(), leadZ, 0.0F, null);
            Entity towed = IvfFleetApi.spawn(level, "bmp2:bmp2", null, null, p.getX() + 0.5, p.getY(), towZ, 0.0F, null);
            if (lead != null && towed != null) {
               Mob bot = husk(h, p.getX() + 0.5, p.getY(), leadZ);
               double[] z = new double[2];
               Runnable[] step = new Runnable[1];
               int[] tick = new int[]{0};
               step[0] = () -> {
                  try {
                     int t = (int)(tick[0]++);
                     if (t == 10) {
                        h.assertTrue(
                           TowRopes.tooHeavy(towed, lead) && !TowRopes.tooHeavy(lead, towed),
                           "heavy: " + TowRopes.mass(towed) + " kg against " + TowRopes.mass(lead)
                        );
                        String no = TowRopes.link(lead, -1, towed, 1);
                        h.assertTrue(no == null, "heavy: the rope goes on: " + no);
                        IvfFleetApi.setFuel(lead, 1.0);
                        h.assertTrue(IvfFleetApi.seatBot(lead, bot, 0), "heavy: a bot at the wheel");
                     }

                     if (t == 14) {
                        z[0] = towed.getZ();
                        z[1] = lead.getZ();
                     }

                     if (t > 14 && t % 5 == 0) {
                        IvfFleetApi.driveBot(lead, 1.0, 0.0, 0.0, false);
                     }

                     if (t < 214) {
                        h.runAfterDelay(1L, () -> step[0].run());
                        return;
                     }

                     log(
                        "IVF R184 a Humvee at a BMP-2: the BMP moved {} m, the Humvee {} m, hooks {} m apart",
                        towed.getZ() - z[0],
                        lead.getZ() - z[1],
                        TowRopes.span(lead)
                     );
                     h.assertTrue(TowRopes.live(lead), "heavy: the rope holds");
                     h.assertTrue(TowRopes.span(lead) > 5.2, "heavy: the rope is taut: " + TowRopes.span(lead));
                     h.assertTrue(Math.abs(towed.getZ() - z[0]) < 0.8, "heavy: the BMP-2 stays where it is: " + (towed.getZ() - z[0]) + " m");
                  } catch (Error | RuntimeException var11x) {
                     cleanup(level, lead, towed, bot);
                     VehicleTestTerrain.release();
                     throw var11x;
                  }

                  cleanup(level, lead, towed, bot);
                  VehicleTestTerrain.release();
                  h.runAfterDelay(2L, then);
               };
               h.runAfterDelay(1L, () -> step[0].run());
            } else {
               VehicleTestTerrain.release();
               h.fail("heavy: the two vehicles spawn");
            }
         }
      );
   }

   private static void log(String format, Object... args) {
      LoggerFactory.getLogger(TowRopeGameTests.class).info(format, args);
   }

   private static Mob husk(GameTestHelper h, double x, double y, double z) {
      Husk bot = (Husk)EntityType.HUSK.create(h.getLevel());
      bot.moveTo(x, y, z, 0.0F, 0.0F);
      bot.setNoAi(true);
      bot.setPersistenceRequired();
      bot.setHealth(bot.getMaxHealth());
      h.getLevel().addFreshEntity(bot);
      return bot;
   }

   private static void run(GameTestHelper h, String leadModel, boolean destroy, Runnable then) {
      BlockPos p = VehicleTestTerrain.track(h, 150, 0, false, 24);
      ServerLevel level = h.getLevel();
      VehicleTestTerrain.whenReady(
         h,
         () -> {
            AABB sweep = new AABB(p.getX() - 12, p.getY() - 2, p.getZ() - 16, p.getX() + 12, p.getY() + 8, p.getZ() + 150);

            for (Entity old : level.getEntities((Entity)null, sweep, e -> IvfFleetApi.isIvfVehicle(e) || e instanceof Mob || e instanceof ItemEntity)) {
               old.discard();
            }

            double leadZ = p.getZ() + 3;
            double towZ = leadZ - IvfFleetApi.size(leadModel)[2] / 2.0 - 3.2 - IvfFleetApi.size("humvee:m1167")[2] / 2.0;
            Entity lead = IvfFleetApi.spawn(level, leadModel, null, null, p.getX() + 0.5, p.getY(), leadZ, 0.0F, null);
            Entity towed = IvfFleetApi.spawn(level, "humvee:m1167", null, null, p.getX() + 0.5, p.getY(), towZ, 0.0F, null);
            if (lead != null && towed != null) {
               Mob bot = husk(h, p.getX() + 0.5, p.getY(), leadZ);
               double[] start = new double[1];
               double[] worst = new double[]{0.0};
               double[] pull = new double[]{0.0, 0.0};
               List<TowRopeGameTests.Stage> stages = new ArrayList<>();
               stages.add(new TowRopeGameTests.Stage(10, i -> {}, () -> {
                  int sa = TowRopes.sideToward(lead, towed);
                  int sb = TowRopes.sideToward(towed, lead);
                  h.assertTrue(sa == -1 && sb == 1, leadModel + ": the lead's rear faces the towed one's front: " + sa + " " + sb);
                  String no = TowRopes.link(lead, sa, towed, sb);
                  h.assertTrue(no == null, leadModel + ": the rope goes on: " + no);
               }));
               stages.add(new TowRopeGameTests.Stage(4, i -> {}, () -> {
                  h.assertTrue(TowRopes.live(lead) && TowRopes.roped(towed), leadModel + ": the rope is joined in the physics");
                  double span = TowRopes.span(lead);
                  h.assertTrue(span > 2.0 && span < 5.5, leadModel + ": the hooks start " + span + " m apart, slack");
                  start[0] = towed.getZ();
                  IvfFleetApi.setFuel(lead, 1.0);
                  h.assertTrue(IvfFleetApi.seatBot(lead, bot, 0), leadModel + ": a bot at the wheel");
               }));
               stages.add(
                  new TowRopeGameTests.Stage(
                     160,
                     i -> {
                        if (i % 5 == 0) {
                           IvfFleetApi.driveBot(lead, 0.5, 0.0, 0.0, false);
                        }

                        double span = TowRopes.span(lead);
                        if (span > worst[0]) {
                           worst[0] = span;
                        }

                        if (i >= 100) {
                           pull[0] += span;
                           pull[1]++;
                        }
                     },
                     () -> {
                        double moved = towed.getZ() - start[0];
                        double held = pull[0] / Math.max(1.0, pull[1]);
                        log(
                           "IVF R182 {} tows: the towed Humvee moved {} m, at {} m/s, the lead at {} m/s; hooks at most {} m apart, {} m on average while pulling",
                           leadModel,
                           moved,
                           IvfFleetApi.speed(towed),
                           IvfFleetApi.speed(lead),
                           worst[0],
                           held
                        );
                        h.assertTrue(TowRopes.live(lead), leadModel + ": the rope holds");
                        h.assertTrue(moved > 8.0, leadModel + ": the towed Humvee is pulled along: " + moved + " m");
                        h.assertTrue(IvfFleetApi.speed(towed) > 0.8, leadModel + ": it rolls behind the lead: " + IvfFleetApi.speed(towed) + " m/s");
                        h.assertTrue(
                           worst[0] < 8.0 && held > 5.1 && held < 6.5,
                           leadModel + ": the rope is taut at its length: " + held + " m on average, " + worst[0] + " m at most"
                        );
                        h.assertTrue(lead.getZ() - towed.getZ() > 0.0, leadModel + ": the towed one stays behind");
                     }
                  )
               );
               double[] closest = new double[]{Double.MAX_VALUE};
               stages.add(new TowRopeGameTests.Stage(120, i -> {
                  IvfFleetApi.driveBot(lead, 0.0, 0.0, 1.0, false);
                  closest[0] = Math.min(closest[0], TowRopes.span(lead));
               }, () -> {
                  log("IVF R182 {} brakes: the hooks came within {} m, the towed Humvee at {} m/s", leadModel, closest[0], IvfFleetApi.speed(towed));
                  h.assertTrue(IvfFleetApi.speed(lead) < 0.5, leadModel + ": the lead brakes to a stop: " + IvfFleetApi.speed(lead));
                  h.assertTrue(closest[0] > 1.0, leadModel + ": the towed Humvee stops short of the lead: the hooks came within " + closest[0] + " m");
                  h.assertTrue(TowRopes.live(lead), leadModel + ": the rope is still on after the stop");
               }));
               stages.add(
                  new TowRopeGameTests.Stage(
                     1,
                     i -> {},
                     () -> {
                        Vec3[] hooks = TowRopes.hooks(lead);
                        h.assertTrue(hooks != null, leadModel + ": the hooks are known");
                        Vec3 mid = hooks[0].add(hooks[1]).scale(0.5);
                        FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "ivf-r182-tow"));
                        player.moveTo(mid.x, p.getY(), mid.z, 0.0F, 0.0F);
                        player.getInventory().clearContent();
                        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack((ItemLike)VehicleRegistry.TOW_ROPE.get()));
                        h.assertTrue(TowRopes.use(player, towed, true), leadModel + ": the click is the rope's");
                        h.assertTrue(!TowRopes.roped(lead) && !TowRopes.roped(towed), leadModel + ": the rope came off");
                        h.assertTrue(
                           player.getInventory().countItem((Item)VehicleRegistry.TOW_ROPE.get()) == 2,
                           leadModel + ": the rope went back to the player: " + player.getInventory().countItem((Item)VehicleRegistry.TOW_ROPE.get())
                        );
                        h.assertTrue(TowRopes.use(player, lead, true) && !TowRopes.roped(lead), leadModel + ": the first hook alone joins nothing");
                        h.assertTrue(
                           TowRopes.use(player, towed, true) && TowRopes.roped(lead) && TowRopes.roped(towed),
                           leadModel + ": the second hook joins the two again"
                        );
                        h.assertTrue(
                           player.getInventory().countItem((Item)VehicleRegistry.TOW_ROPE.get()) == 1,
                           leadModel + ": one rope was used: " + player.getInventory().countItem((Item)VehicleRegistry.TOW_ROPE.get())
                        );
                     }
                  )
               );
               stages.add(new TowRopeGameTests.Stage(3, i -> {}, () -> {
                  h.assertTrue(TowRopes.live(lead), leadModel + ": the new rope is joined in the physics");
                  if (destroy) {
                     ((HumveeEntity)towed).applyWeaponDamage(1000000.0F, level.damageSources().generic());
                  } else {
                     towed.discard();
                  }
               }));
               stages.add(new TowRopeGameTests.Stage(3, i -> {}, () -> {
                  h.assertTrue(!TowRopes.roped(lead), leadModel + ": the rope is gone with the towed Humvee");
                  AABB box = lead.getBoundingBox().inflate(12.0);
                  List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class, box, e -> VehicleRegistry.isTowRope(e.getItem()));
                  if (destroy) {
                     h.assertTrue(dropped.isEmpty(), leadModel + ": a destroyed vehicle burns the rope: " + dropped);
                  } else {
                     h.assertTrue(!dropped.isEmpty(), leadModel + ": a removed vehicle leaves the rope by the other one");
                  }

                  dropped.forEach(Entity::discard);
               }));
               int[] stage = new int[]{0, 0};
               Runnable[] step = new Runnable[1];
               step[0] = () -> {
                  TowRopeGameTests.Stage s = stages.get(stage[0]);

                  try {
                     if (stage[1] < s.ticks()) {
                        s.each().accept((int)(stage[1]++));
                     } else {
                        s.end().run();
                        stage[0]++;
                        stage[1] = 0;
                     }
                  } catch (Error | RuntimeException var11x) {
                     cleanup(level, lead, towed, bot);
                     VehicleTestTerrain.release();
                     throw var11x;
                  }

                  if (stage[0] < stages.size()) {
                     h.runAfterDelay(1L, () -> step[0].run());
                  } else {
                     cleanup(level, lead, towed, bot);
                     VehicleTestTerrain.release();
                     h.runAfterDelay(2L, then);
                  }
               };
               h.runAfterDelay(1L, () -> step[0].run());
            } else {
               if (lead != null) {
                  lead.discard();
               }

               if (towed != null) {
                  towed.discard();
               }

               h.fail(leadModel + ": the two vehicles spawn: " + lead + " " + towed);
            }
         }
      );
   }

   private static void cleanup(ServerLevel level, Entity lead, Entity towed, Entity bot) {
      TowRopes.unlink(lead);
      bot.stopRiding();
      bot.discard();
      lead.discard();
      if (!towed.isRemoved()) {
         towed.discard();
      }

      for (Entity wreck : level.getEntities((Entity)null, lead.getBoundingBox().inflate(16.0), e -> e instanceof VehicleWreckEntity)) {
         wreck.discard();
      }
   }

   private record Stage(int ticks, IntConsumer each, Runnable end) {
   }
}
