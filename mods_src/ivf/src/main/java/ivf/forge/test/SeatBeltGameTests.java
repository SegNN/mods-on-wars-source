package ivf.forge.test;

import com.mojang.authlib.GameProfile;
import ivf.forge.vehicle.HumveeEntity;
import ivf.forge.vehicle.RiderKnockdown;
import ivf.forge.vehicle.SeatBelts;
import ivf.humvee.HumveeLivery;
import ivf.humvee.HumveeVariant;
import ivf.humvee.RiderCrash;
import ivf.physics.math.Vec3;
import java.lang.reflect.Method;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("ivf")
@PrefixGameTestTemplate(false)
public final class SeatBeltGameTests {
   private SeatBeltGameTests() {
   }

   private static ServerPlayer rider(GameTestHelper h, String name, BlockPos p) {
      FakePlayer rider = FakePlayerFactory.get(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
      rider.moveTo(p.getX() + 2.5, p.getY() + 1, p.getZ() + 0.5);
      return rider;
   }

   @GameTest(
      template = "empty",
      templateNamespace = "ivf",
      timeoutTicks = 120,
      batch = "ivf-seatbelt"
   )
   public static void aBeltedRiderIsNotThrownOutAndTheBeltComesOffWithTheSeat(GameTestHelper h) {
      h.assertTrue(
         SeatBelts.damage(5.0) == 0.5F && SeatBelts.damage(14.0) == 1.0F && SeatBelts.damage(9.5) < RiderKnockdown.damage(9.5) / 2.0F,
         "A belted rider takes a quarter of the 2..4 HP: " + SeatBelts.damage(5.0) + ".." + SeatBelts.damage(14.0)
      );
      BlockPos p = h.absolutePos(new BlockPos(6, 5, 6));
      ServerPlayer belted = rider(h, "ivf-belt-a", p);
      ServerPlayer loose = rider(h, "ivf-belt-b", p);
      HumveeEntity car = HumveeEntity.spawn(
         h.getLevel(),
         p.getX() + 0.5,
         p.getY() + HumveeVariant.M1167.rootGround() + 0.1,
         p.getZ() + 0.5,
         0.0F,
         HumveeVariant.M1167,
         HumveeLivery.GREEN
      );
      h.assertTrue(car != null, "The car is there");
      h.runAtTickTime(6L, () -> {
         try {
            h.assertTrue(car.mount(belted, 0) && car.mount(loose, 1), "Both sit in the front");
            SeatBelts.toggle(belted);
            h.assertTrue(SeatBelts.belted(belted) && !SeatBelts.belted(loose), "The first is belted, the second is not");
            SeatBelts.toggle(belted);
            h.assertTrue(SeatBelts.belted(belted), "A second press at once is ignored");
            Method method = HumveeEntity.class.getDeclaredMethod("riderCrash", RiderCrash.class);
            method.setAccessible(true);
            method.invoke(car, new RiderCrash(RiderCrash.Kind.CAR_FRONTAL, 12.0, 10.0, new Vec3(0.0, 0.0, 12.0)));
            h.assertTrue(belted.getVehicle() == car && car.seat(belted) == 0 && SeatBelts.belted(belted), "The belted rider stays in his seat");
            h.assertTrue(loose.getVehicle() == null, "The rider with no belt is thrown out through the windscreen");
         } catch (ReflectiveOperationException var5) {
            car.discard();
            throw new IllegalStateException(var5);
         } catch (RuntimeException var6) {
            car.discard();
            throw var6;
         }
      });
      h.runAtTickTime(14L, () -> {
         try {
            SeatBelts.toggle(belted);
            h.assertTrue(!SeatBelts.belted(belted), "The key unfastens it");
         } catch (RuntimeException var4x) {
            car.discard();
            throw var4x;
         }
      });
      h.runAtTickTime(20L, () -> {
         try {
            SeatBelts.toggle(belted);
            h.assertTrue(SeatBelts.belted(belted), "... and fastens it");
            belted.stopRiding();
            h.assertTrue(!SeatBelts.belted(belted), "Out of the seat the belt is off");
            h.assertTrue(car.restoreRider(belted, 0) && !SeatBelts.belted(belted), "Back in the same seat he is not belted");
         } catch (RuntimeException var4x) {
            car.discard();
            throw var4x;
         }
      });
      h.runAtTickTime(28L, () -> {
         try {
            SeatBelts.toggle(belted);
            h.assertTrue(SeatBelts.belted(belted), "Belted again");
            h.assertTrue(car.moveToSeat(belted, 1), "He moves to the free seat");
            h.assertTrue(!SeatBelts.belted(belted), "A new seat, no belt");
         } catch (RuntimeException var4x) {
            car.discard();
            throw var4x;
         }
      });
      h.runAtTickTime(
         34L,
         () -> {
            try {
               SeatBelts.toggle(belted);
               h.assertTrue(SeatBelts.belted(belted), "Belted in the new seat");
               belted.stopRiding();
               car.discard();
               HumveeEntity bike = HumveeEntity.spawn(
                  h.getLevel(),
                  p.getX() + 0.5,
                  p.getY() + HumveeVariant.PITBIKE.rootGround() + 0.1,
                  p.getZ() + 0.5,
                  0.0F,
                  HumveeVariant.PITBIKE,
                  HumveeLivery.GREEN
               );
               h.assertTrue(bike != null && bike.restoreRider(belted, 0), "On the pit bike");

               try {
                  h.runAfterDelay(6L, () -> {
                     try {
                        SeatBelts.toggle(belted);
                        h.assertTrue(!SeatBelts.belted(belted), "A bike has no belt");
                     } finally {
                        belted.stopRiding();
                        bike.discard();
                     }

                     h.succeed();
                  });
               } catch (RuntimeException var6) {
                  bike.discard();
                  throw var6;
               }
            } catch (RuntimeException var7) {
               car.discard();
               throw var7;
            }
         }
      );
   }
}
