package ivf.forge.aircraft.rotorwash;

import com.mojang.authlib.GameProfile;
import ivf.aircraft.rotorwash.RotorWashField;
import ivf.physics.math.Vec3;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import org.slf4j.LoggerFactory;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class RotorWashGameTests {
   private static final double R = 7.32;
   private static final double THRUST = 78453.2;
   private static final double RHO = 1.225;

   private RotorWashGameTests() {
   }

   private static void log(String format, Object... args) {
      LoggerFactory.getLogger(RotorWashGameTests.class).info(format, args);
   }

   private static void pad(ServerLevel level, int x, int y, int z, int half) {
      MutableBlockPos pos = new MutableBlockPos();

      for (int dx = -half; dx <= half; dx++) {
         for (int dz = -half; dz <= half; dz++) {
            level.setBlock(pos.set(x + dx, y - 1, z + dz), Blocks.STONE.defaultBlockState(), 18);

            for (int up = 0; up < 6; up++) {
               level.setBlock(pos.set(x + dx, y + up, z + dz), Blocks.AIR.defaultBlockState(), 18);
            }
         }
      }
   }

   private static ServerPlayer mockPlayer(ServerLevel level, String name) {
      FakePlayer p = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
      p.getAbilities().flying = false;
      level.addFreshEntity(p);
      return p;
   }

   private static ItemEntity item(ServerLevel level, double x, double y, double z) {
      ItemEntity e = new ItemEntity(level, x, y, z, new ItemStack(Items.COBBLESTONE));
      e.setNoPickUpDelay();
      e.setUnlimitedLifetime();
      e.setDeltaMovement(0.0, 0.0, 0.0);
      level.addFreshEntity(e);
      return e;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 500,
      batch = "ivf-rotorwash-a"
   )
   public static void anAh1zsWashBlowsItemsOutwardAndBuffetsAPlayerWithoutFlingingHim(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos origin = h.absolutePos(new BlockPos(6, 291, 6));
      int hx = origin.getX();
      int hz = origin.getZ();
      int gy = origin.getY();
      RotorWashGameTests.Forced forced = new RotorWashGameTests.Forced(level, hx, hz, 54);

      try {
         pad(level, hx, gy, hz, 3);
         double[] radii = new double[]{1.0, 2.0, 3.0, 4.0, 5.0, 6.5};
         ItemEntity[] items = new ItemEntity[radii.length];
         double[] start = new double[radii.length];

         for (int i = 0; i < radii.length; i++) {
            int x = hx + (int)Math.round(radii[i] * 7.32);
            pad(level, x, gy, hz, 6);
            items[i] = item(level, x + 0.5, gy, hz + 0.5);
            start[i] = Math.hypot(items[i].getX() - (hx + 0.5), items[i].getZ() - (hz + 0.5));
         }

         int cz = hz + (int)Math.round(9.516);
         int pz = hz - (int)Math.round(7.32);
         pad(level, hx, gy, cz, 6);
         pad(level, hx, gy, pz, 6);
         Cow cow = (Cow)EntityType.COW.create(level);
         cow.moveTo(hx + 0.5, gy, cz + 0.5);
         cow.removeFreeWill();
         level.addFreshEntity(cow);
         ServerPlayer player = mockPlayer(level, "rotorwash-walker");
         player.moveTo(hx + 0.5, gy, pz + 0.5);
         player.setDeltaMovement(0.0, 0.0, 0.0);
         double cowStart = Math.hypot(cow.getX() - (hx + 0.5), cow.getZ() - (hz + 0.5));
         double playerStart = Math.hypot(player.getX() - (hx + 0.5), player.getZ() - (hz + 0.5));
         double playerY = player.getY();
         double[] top = new double[]{0.0, 0.0};
         Vec3 hub = new Vec3(hx + 0.5, gy + 14, hz + 0.5);
         h.onEachTick(() -> {
            RotorWash.emit(level, hub, Vec3.Y, 7.32, 78453.2, 1.225);
            net.minecraft.world.phys.Vec3 v = player.getDeltaMovement();
            player.move(MoverType.SELF, v);
            player.setDeltaMovement(v.x * (player.onGround() ? 0.546 : 0.91), (v.y - 0.08) * 0.98, v.z * (player.onGround() ? 0.546 : 0.91));
            top[0] = Math.max(top[0], Math.hypot(v.x, v.z));
            top[1] = Math.max(top[1], player.getY() - playerY);
         });
         h.runAtTickTime(
            45L,
            () -> {
               try {
                  double[] gone = new double[radii.length];

                  for (int i = 0; i < radii.length; i++) {
                     gone[i] = Math.hypot(items[i].getX() - (hx + 0.5), items[i].getZ() - (hz + 0.5)) - start[i];
                     log(
                        "rotor wash: item at {} radii moved {} m outward, {} m/s now",
                        radii[i],
                        String.format("%.2f", gone[i]),
                        String.format("%.2f", items[i].getDeltaMovement().length() * 20.0)
                     );
                  }

                  for (int i = 0; i < 4; i++) {
                     h.assertTrue(gone[i] > 0.02, "the item at " + radii[i] + " radii is blown outward: " + gone[i]);
                  }

                  for (int i = 1; i < 4; i++) {
                     h.assertTrue(gone[i] < gone[i - 1], "the further out the less: " + radii[i] + " radii " + gone[i] + " against " + gone[i - 1]);
                  }

                  h.assertTrue(gone[0] > 1.0, "under the strongest wash an item slides metres in two seconds: " + gone[0]);
                  h.assertTrue(
                     gone[5] < 0.05 && Math.hypot(items[5].getDeltaMovement().x, items[5].getDeltaMovement().z) < 0.001,
                     "an item beyond three diameters is not touched: " + gone[5]
                  );
                  double cowGone = Math.hypot(cow.getX() - (hx + 0.5), cow.getZ() - (hz + 0.5)) - cowStart;
                  double playerGone = Math.hypot(player.getX() - (hx + 0.5), player.getZ() - (hz + 0.5)) - playerStart;
                  log(
                     "rotor wash: the cow moved {} m outward, the player {} m (his greatest speed {} m/s, rise {} m)",
                     String.format("%.2f", cowGone),
                     String.format("%.2f", playerGone),
                     String.format("%.2f", top[0] * 20.0),
                     String.format("%.3f", top[1])
                  );
                  h.assertTrue(cowGone > 0.05, "the cow is pushed outward: " + cowGone);
                  h.assertTrue(playerGone > 0.2, "the player is shoved outward: " + playerGone);
                  h.assertTrue(top[0] * 20.0 > 0.3, "and buffeted: " + top[0] * 20.0 + " m/s");
                  h.assertTrue(top[0] * 20.0 <= 3.5, "but not flung: " + top[0] * 20.0 + " m/s against a cap of 3.0");
                  h.assertTrue(top[0] * 20.0 < 4.317, "below a walk: " + top[0] * 20.0 + " m/s");
                  h.assertTrue(top[1] < 0.1, "he does not rise: " + top[1]);

                  for (int dx = -3; dx <= 3; dx++) {
                     for (int dz = -3; dz <= 3; dz++) {
                        h.assertTrue(level.getBlockState(new BlockPos(hx + dx, gy - 1, hz + dz)).is(Blocks.STONE), "the pad is untouched");
                        h.assertTrue(level.getBlockState(new BlockPos(hx + dx, gy, hz + dz)).isAir(), "nothing grows on it");
                     }
                  }

                  h.succeed();
               } finally {
                  forced.release();
               }
            }
         );
      } catch (Error | RuntimeException var22) {
         forced.release();
         throw var22;
      }
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 300,
      batch = "ivf-rotorwash-b"
   )
   public static void aRoofShelterTheHeightLimitAndAFlyingPlayerLeaveBodiesAlone(GameTestHelper h) {
      ServerLevel level = h.getLevel();
      BlockPos origin = h.absolutePos(new BlockPos(6, 291, 6));
      int hx = origin.getX();
      int hz = origin.getZ();
      int gy = origin.getY();
      RotorWashGameTests.Forced forced = new RotorWashGameTests.Forced(level, hx, hz, 29);

      try {
         int x = hx + (int)Math.round(8.784);
         pad(level, hx, gy, hz, 3);
         pad(level, x, gy, hz - 6, 3);
         pad(level, x, gy, hz + 6, 3);

         for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
               level.setBlock(new BlockPos(x + dx, gy + 3, hz + 6 + dz), Blocks.STONE.defaultBlockState(), 18);
            }
         }

         ItemEntity open = item(level, x + 0.5, gy, hz - 6 + 0.5);
         ItemEntity roofed = item(level, x + 0.5, gy, hz + 6 + 0.5);
         ServerPlayer flyer = mockPlayer(level, "rotorwash-flyer");
         flyer.moveTo(x - 2 + 0.5, gy, hz - 6 + 0.5);
         flyer.getAbilities().flying = true;
         flyer.setDeltaMovement(0.0, 0.0, 0.0);
         Vec3 low = new Vec3(hx + 0.5, gy + 14, hz + 0.5);
         h.onEachTick(() -> RotorWash.emit(level, low, Vec3.Y, 7.32, 78453.2, 1.225));
         h.runAtTickTime(
            25L,
            () -> {
               try {
                  double a = Math.hypot(open.getDeltaMovement().x, open.getDeltaMovement().z) * 20.0;
                  double b = Math.hypot(roofed.getDeltaMovement().x, roofed.getDeltaMovement().z) * 20.0;
                  log(
                     "rotor wash: the open item {} m/s, the roofed one {} m/s, the flying player {} m/s",
                     String.format("%.2f", a),
                     String.format("%.2f", b),
                     String.format("%.2f", flyer.getDeltaMovement().length() * 20.0)
                  );
                  h.assertTrue(a > 0.5, "the open item is blown: " + a);
                  h.assertTrue(b < 0.05, "the roofed one is not: " + b);
                  h.assertTrue(flyer.getDeltaMovement().lengthSqr() == 0.0, "a flying player is left to fly");
                  RotorWashField field = new RotorWashField();
                  h.assertTrue(
                     !field.set(hx + 0.5, gy + 45.384, hz + 0.5, 0.0, 1.0, 0.0, 7.32, 78453.2, 1.225, 0.0, 0.0, 0.0, gy),
                     "a rotor 3.1 diameters up blows nothing"
                  );
                  h.succeed();
               } finally {
                  forced.release();
               }
            }
         );
      } catch (Error | RuntimeException var12) {
         forced.release();
         throw var12;
      }
   }

   private static final class Forced {
      final ServerLevel level;
      final List<long[]> chunks = new ArrayList<>();

      Forced(ServerLevel level, int x, int z, int half) {
         this.level = level;

         for (int cx = x - half >> 4; cx <= x + half >> 4; cx++) {
            for (int cz = z - half >> 4; cz <= z + half >> 4; cz++) {
               level.setChunkForced(cx, cz, true);
               this.chunks.add(new long[]{cx, cz});
            }
         }
      }

      void release() {
         for (long[] c : this.chunks) {
            this.level.setChunkForced((int)c[0], (int)c[1], false);
         }
      }
   }
}
