package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.api.IvfFleetApi;
import ivf.forge.client.particle.OilFireEffects;
import ivf.forge.fire.OilFireBurn;
import ivf.forge.fire.OilFires;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Blaze;
import net.minecraft.world.level.GameType;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class OilFireGameTests {
   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 120,
      batch = "oilfire_a"
   )
   public static void firesAreLitTimedMergedAndPutOut(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
      double x = at.getX() + 0.5;
      double y = at.getY();
      double z = at.getZ() + 0.5;
      OilFires.stopNear(level, 0.0, 0.0, -1.0);
      int a = IvfFleetApi.startFire(level, x, y, z, 9, 0, false);
      int b = IvfFleetApi.startFire(level, x + 100.0, y, z, 0, 2, false);
      h.assertTrue(a > 0 && b > 0 && a != b, "two fires: " + a + ", " + b);
      List<OilFires.Fire> list = OilFires.list(level);
      h.assertTrue(list.size() == 2, "listed: " + list);
      h.assertTrue(list.stream().anyMatch(f -> f.id() == a && f.power() == 4 && f.until() == -1L), "strength 9 is 4, time 0 burns until put out");
      h.assertTrue(list.stream().anyMatch(f -> f.id() == b && f.power() == 1 && f.until() > level.getGameTime()), "strength 0 is 1, 2 s is timed");
      int s1 = IvfFleetApi.startFire(level, x + 200.0, y, z, 1, 90, true);
      int s2 = IvfFleetApi.startFire(level, x + 206.0, y, z, 1, 120, true);
      int s3 = IvfFleetApi.startFire(level, x + 230.0, y, z, 1, 90, true);
      h.assertTrue(s1 == s2 && s3 != s1, "hits merge within 10 blocks: " + s1 + " " + s2 + " " + s3);
      OilFires.Fire fed = OilFires.list(level).stream().filter(f -> f.id() == s1).findFirst().orElseThrow();
      h.assertTrue(
         fed.weak() && fed.until() >= level.getGameTime() + 2380L, "the fed column burns as long as the later hit wants: " + OilFires.secondsLeft(level, fed)
      );
      List<double[]> api = IvfFleetApi.fires(level);
      h.assertTrue(
         api.size() == 4 && api.stream().anyMatch(f -> (int)f[0] == a && f[4] == 4.0 && f[5] == 0.0 && f[6] == -1.0),
         "the API's rows: id, x, y, z, power, weak, seconds left"
      );
      h.assertTrue(
         OilFireEffects.puffsPer(4, false, 50.0, 100) > OilFireEffects.puffsPer(1, false, 50.0, 100)
            && OilFireEffects.puffsPer(4, false, 300.0, 100) < OilFireEffects.puffsPer(4, false, 50.0, 100)
            && OilFireEffects.puffsPer(4, false, 800.0, 100) == 0,
         "stronger fires puff more, far ones less, none past 700 m"
      );
      h.runAfterDelay(
         60L,
         () -> {
            h.assertTrue(OilFires.list(level).stream().noneMatch(f -> f.id() == b), "the 2 s fire went out by itself");
            h.assertTrue(IvfFleetApi.stopFire(level, a) && !IvfFleetApi.stopFire(level, a), "put out once");
            h.assertTrue(
               IvfFleetApi.stopFiresNear(level, x + 215.0, z, 20.0) == 2 && OilFires.list(level).isEmpty(), "the two columns of hits put out around a point"
            );
            h.succeed();
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 20,
      batch = "oilfire_b"
   )
   public static void firesAreSavedWithTheLevel(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      int id = OilFires.start(level, 12.5, 70.0, -40.5, 3, 600, false);
      CompoundTag tag = new CompoundTag();
      CompoundTag saved = OilFires.saveForTests(level, tag);
      List<OilFires.Fire> back = OilFires.loadForTests(saved);
      OilFires.Fire mine = back.stream().filter(f -> f.id() == id).findFirst().orElse(null);
      h.assertTrue(
         mine != null && mine.power() == 3 && mine.x() == 12.5 && mine.z() == -40.5 && !mine.weak() && mine.until() > level.getGameTime(), "read back: " + back
      );
      OilFires.stop(level, id);
      h.succeed();
   }

   private static Cow cowAt(GameTestHelper h, double x, double y, double z) {
      Cow c = (Cow)EntityType.COW.create(h.getLevel());
      c.moveTo(x, y, z, 0.0F, 0.0F);
      c.setNoGravity(true);
      c.setNoAi(true);
      h.getLevel().addFreshEntity(c);
      return c;
   }

   private static void checkBurning(GameTestHelper h, int power, boolean weak, double[][] offsets, boolean[] burning, Runnable more) {
      ServerLevel level = h.getLevel();
      BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
      double x = at.getX() + 0.5;
      double y = at.getY();
      double z = at.getZ() + 0.5;
      int id = OilFires.start(level, x, y, z, power, 0, weak);
      ArrayList<Cow> cows = new ArrayList<>();

      for (double[] o : offsets) {
         cows.add(cowAt(h, x + o[0], y + o[1], z + o[2]));
      }

      h.runAfterDelay(
         12L,
         () -> {
            try {
               for (int i = 0; i < cows.size(); i++) {
                  double[] ox = offsets[i];
                  h.assertTrue(
                     cows.get(i).isOnFire() == burning[i],
                     "cow at "
                        + ox[0]
                        + " "
                        + ox[1]
                        + " "
                        + ox[2]
                        + " (fire strength "
                        + power
                        + (weak ? ", weak" : "")
                        + "): burns="
                        + cows.get(i).isOnFire()
                        + ", should "
                        + burning[i]
                  );
               }

               if (more != null) {
                  more.run();
               }
            } finally {
               OilFires.stop(level, id);
               cows.forEach(Entity::discard);
            }

            h.succeed();
         }
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "oilfire_c"
   )
   public static void aFireSetsAlightWhatStandsRightAtIt(GameTestHelper h) {
      checkBurning(
         h,
         2,
         false,
         new double[][]{{1.0, 0.0, 0.0}, {-2.2, 0.0, 0.0}, {0.0, 0.0, 2.8}, {0.0, 0.0, -6.0}, {1.0, 6.0, 0.0}, {0.0, -3.0, 1.0}},
         new boolean[]{true, true, false, false, false, false},
         null
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "oilfire_d"
   )
   public static void aStrongerFireBurnsFartherOut(GameTestHelper h) {
      checkBurning(
         h,
         4,
         false,
         new double[][]{{3.2, 0.0, 0.0}, {0.0, 0.0, -3.8}, {0.0, 3.9, 1.0}},
         new boolean[]{true, false, true},
         () -> h.assertTrue(
            OilFireBurn.radius(new OilFires.Fire(1, 0.0, 0.0, 0.0, 1, false, -1L)) == 2.0
               && OilFireBurn.radius(new OilFires.Fire(1, 0.0, 0.0, 0.0, 4, false, -1L)) == 3.5,
            "radius 2.0 at strength 1, 3.5 at 4"
         )
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "oilfire_e"
   )
   public static void aWeakStrengthFireBurnsCloser(GameTestHelper h) {
      checkBurning(h, 1, false, new double[][]{{1.8, 0.0, 0.0}, {0.0, 0.0, 2.4}}, new boolean[]{true, false}, null);
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "oilfire_f"
   )
   public static void aWeakFireBurnsOnlyAtTheFlames(GameTestHelper h) {
      checkBurning(
         h,
         4,
         true,
         new double[][]{{0.8, 0.0, 0.0}, {0.0, 0.0, 1.3}, {3.0, 0.0, 0.0}},
         new boolean[]{true, false, false},
         () -> h.assertTrue(OilFireBurn.radius(new OilFires.Fire(1, 0.0, 0.0, 0.0, 4, true, -1L)) == 1.0, "weak radius 1.0")
      );
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 60,
      batch = "oilfire_g"
   )
   public static void firesSpareTheOnesVanillaSpares(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
      double x = at.getX() + 0.5;
      double y = at.getY();
      double z = at.getZ() + 0.5;
      int id = OilFires.start(level, x, y, z, 3, 0, false);
      Cow resistant = cowAt(h, x + 1.0, y, z);
      resistant.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400));
      Blaze blaze = (Blaze)EntityType.BLAZE.create(level);
      blaze.moveTo(x - 1.0, y, z, 0.0F, 0.0F);
      blaze.setNoGravity(true);
      blaze.setNoAi(true);
      level.addFreshEntity(blaze);
      Cow burning = cowAt(h, x, y, z + 1.0);
      burning.setRemainingFireTicks(60);
      FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "ivf-oilfire"));
      h.runAfterDelay(12L, () -> {
         try {
            h.assertTrue(!resistant.isOnFire(), "fire resistance: not lit");
            h.assertTrue(!blaze.isOnFire(), "a blaze is fire immune: not lit");
            h.assertTrue(burning.getRemainingFireTicks() <= 60, "a burning cow is not set to 5 s again: " + burning.getRemainingFireTicks());
            player.setGameMode(GameType.SURVIVAL);
            h.assertTrue(OilFireBurn.canCatchFire(player), "a survival player can burn");
            player.setGameMode(GameType.ADVENTURE);
            h.assertTrue(OilFireBurn.canCatchFire(player), "an adventure player burns too");
            player.setGameMode(GameType.CREATIVE);
            h.assertTrue(!OilFireBurn.canCatchFire(player), "a creative player does not burn");
            player.setGameMode(GameType.SPECTATOR);
            h.assertTrue(!OilFireBurn.canCatchFire(player), "a spectator does not burn");
            player.setGameMode(GameType.SURVIVAL);
            player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400));
            h.assertTrue(!OilFireBurn.canCatchFire(player), "a player with fire resistance does not burn");
         } finally {
            OilFires.stop(level, id);
            resistant.discard();
            blaze.discard();
            burning.discard();
         }

         h.succeed();
      });
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 80,
      batch = "oilfire_h"
   )
   public static void theSwitchTurnsTheBurningOff(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos at = h.absolutePos(new BlockPos(1, 1, 1));
      double x = at.getX() + 0.5;
      double y = at.getY();
      double z = at.getZ() + 0.5;
      System.setProperty("ivf.oilFireIgnite", "false");
      int id = OilFires.start(level, x, y, z, 4, 0, false);
      Cow cow = cowAt(h, x + 0.5, y, z);
      h.runAfterDelay(25L, () -> {
         try {
            h.assertTrue(!OilFireBurn.enabled() && !cow.isOnFire(), "switched off: the cow beside the fire does not burn");
            System.setProperty("ivf.oilFireIgnite", "true");
         } catch (RuntimeException var5x) {
            System.clearProperty("ivf.oilFireIgnite");
            OilFires.stop(level, id);
            cow.discard();
            throw var5x;
         }

         h.runAfterDelay(15L, () -> {
            try {
               h.assertTrue(OilFireBurn.enabled() && cow.isOnFire(), "switched on again: the same cow catches fire");
            } finally {
               System.clearProperty("ivf.oilFireIgnite");
               OilFires.stop(level, id);
               cow.discard();
            }

            h.succeed();
         });
      });
   }
}
